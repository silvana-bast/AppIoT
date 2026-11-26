package com.aplicacion.appiot.sync

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.annotation.MainThread
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.ApiUsuarios
import com.aplicacion.appiot.data.ErrorApi
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.local.Decision
import com.aplicacion.appiot.data.local.Pendiente
import com.aplicacion.appiot.data.local.PoliticaSincronizacion
import com.aplicacion.appiot.data.local.TipoOperacion
import com.aplicacion.appiot.data.local.UsuarioLocalDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Resultado de una sincronización. */
data class ResultadoSync(
    /** Cambios que el servidor confirmó (y se borraron de la cola). */
    val confirmados: Int,
    /** Motivos de los cambios que el servidor rechazó (siguen en la cola). */
    val rechazos: List<String>,
    /** Se detuvo porque se perdió la conexión o el servidor no respondió. */
    val interrumpida: Boolean
) {
    val hayNovedades: Boolean get() = confirmados > 0 || rechazos.isNotEmpty() || interrumpida
}

/**
 * Envía al servidor los cambios hechos sin conexión, en orden de llegada.
 *
 * - Cada pendiente se borra SOLO cuando el servidor confirma ([PoliticaSincronizacion]).
 * - Si no hay respuesta, se detiene y lo que queda se reintenta en la próxima conexión.
 * - Nunca corren dos sincronizaciones a la vez: si ya hay una en curso, se devuelve esa misma.
 */
@SuppressLint("StaticFieldLeak") // Solo guarda el applicationContext.
object Sincronizador {

    private const val TAG = "AppIoT-Sync"

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var app: Context
    private var enCurso: Deferred<ResultadoSync>? = null

    private val _pendientes = MutableStateFlow(0)
    /** Cantidad de cambios guardados en el teléfono que aún no llegan al servidor. */
    val pendientes: StateFlow<Int> = _pendientes.asStateFlow()

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    private val _resultados = MutableSharedFlow<ResultadoSync>(extraBufferCapacity = 4)
    /** Aviso para las pantallas visibles (SweetAlert y recarga de la lista). */
    val resultados: SharedFlow<ResultadoSync> = _resultados.asSharedFlow()

    fun iniciar(context: Context) {
        app = context.applicationContext
        alcance.launch { actualizarConteo() }
    }

    /** Vuelve a contar los pendientes de SQLite (después de cada cambio local). */
    suspend fun actualizarConteo() {
        _pendientes.value = withContext(Dispatchers.IO) { UsuarioLocalDao(app).contarPendientes() }
    }

    /**
     * Inicia la sincronización, o devuelve la que ya está en curso (evita dos simultáneas).
     * Se llama siempre desde el hilo principal, así la comprobación no tiene carreras.
     */
    @MainThread
    fun sincronizar(): Deferred<ResultadoSync> {
        enCurso?.takeIf { it.isActive }?.let { return it }
        return alcance.async { ejecutar() }.also { enCurso = it }
    }

    /**
     * Para operar directo contra el servidor: si hay pendientes, primero los sincroniza (para
     * respetar el orden). Devuelve true si hay internet y la cola no quedó interrumpida.
     */
    suspend fun listoParaOperarEnLinea(): Boolean {
        if (!Conectividad.enLinea) return false
        if (_pendientes.value == 0) return true
        val resultado = withContext(Dispatchers.Main.immediate) { sincronizar() }.await()
        return Conectividad.enLinea && !resultado.interrumpida
    }

    private suspend fun ejecutar(): ResultadoSync {
        val dao = UsuarioLocalDao(app)
        val api = ApiUsuarios(app)
        val cola = withContext(Dispatchers.IO) { dao.pendientes() }
        if (cola.isEmpty() || !Conectividad.enLinea) {
            return ResultadoSync(0, emptyList(), interrumpida = cola.isNotEmpty()).also { _resultados.tryEmit(it) }
        }

        _sincronizando.value = true
        var confirmados = 0
        val rechazos = mutableListOf<String>()
        var interrumpida = false
        try {
            for (p in cola) {
                val (decision, mensaje, idRemoto) = enviar(api, p)
                Log.d(TAG, "Pendiente ${p.id} ${p.tipo} ${p.uuidUsuario}: $decision ${mensaje.orEmpty()}")
                when (decision) {
                    Decision.CONFIRMADO -> withContext(Dispatchers.IO) {
                        dao.eliminarPendiente(p.id)
                        if (p.tipo == TipoOperacion.INSERT && idRemoto > 0) dao.asignarIdRemoto(p.uuidUsuario, idRemoto)
                        dao.recalcularMarcas()
                    }.also { confirmados++ }
                    Decision.RECHAZADO -> {
                        val motivo = mensaje ?: app.getString(R.string.sync_rechazo_generico)
                        withContext(Dispatchers.IO) { dao.marcarError(p.id, motivo) }
                        rechazos += describir(p, motivo)
                    }
                    Decision.REINTENTAR -> {
                        interrumpida = true
                    }
                }
                actualizarConteo()
                if (interrumpida) break
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Error inesperado (por ejemplo, JSON dañado): se conserva todo y se reintenta después.
            Log.e(TAG, "Error al sincronizar", e)
            interrumpida = true
        } finally {
            _sincronizando.value = false
            actualizarConteo()
        }

        val resultado = ResultadoSync(confirmados, rechazos, interrumpida)
        avisar(resultado)
        return resultado
    }

    private data class Respuesta(val decision: Decision, val mensaje: String?, val idRemoto: Long)

    /** Envía un pendiente a la API correspondiente y traduce la respuesta a una [Decision]. */
    private suspend fun enviar(api: ApiUsuarios, p: Pendiente): Respuesta = try {
        val datos = JSONObject(p.datos)
        val respuesta = when (p.tipo) {
            TipoOperacion.INSERT -> api.registrar(datos)
            TipoOperacion.UPDATE -> api.actualizar(datos)
            TipoOperacion.DELETE -> api.eliminar(datos)
        }
        Respuesta(PoliticaSincronizacion.decidir(p.tipo, true, 200), null, respuesta.optLong("id"))
    } catch (e: ErrorApi) {
        Respuesta(PoliticaSincronizacion.decidir(p.tipo, false, e.codigo), e.message, 0L)
    }

    private fun describir(p: Pendiente, motivo: String): String {
        val datos = runCatching { JSONObject(p.datos) }.getOrNull()
        val nombre = listOfNotNull(datos?.optString("nombres"), datos?.optString("apellidos"))
            .joinToString(" ").trim().ifEmpty { datos?.optString("email").orEmpty() }
        val accion = app.getString(
            when (p.tipo) {
                TipoOperacion.INSERT -> R.string.sync_accion_insert
                TipoOperacion.UPDATE -> R.string.sync_accion_update
                TipoOperacion.DELETE -> R.string.sync_accion_delete
            }
        )
        return if (nombre.isEmpty()) "$accion: $motivo" else "$accion ($nombre): $motivo"
    }

    /** Avisa a la pantalla visible; si ninguna escucha (por ejemplo, en Sensores), muestra un Toast. */
    private fun avisar(resultado: ResultadoSync) {
        val alguienEscucha = _resultados.subscriptionCount.value > 0
        _resultados.tryEmit(resultado)
        if (!alguienEscucha && resultado.hayNovedades) {
            val texto = when {
                resultado.rechazos.isNotEmpty() -> app.getString(R.string.sync_toast_rechazos)
                resultado.interrumpida -> app.getString(R.string.sync_interrumpida_titulo)
                else -> app.getString(R.string.sync_completada_titulo)
            }
            Toast.makeText(app, texto, Toast.LENGTH_LONG).show()
        }
    }

    /** Identidad del usuario para la API: id si se conoce y uuid si existe en el servidor. */
    fun identidad(usuario: Usuario, datos: JSONObject = JSONObject()): JSONObject = datos.apply {
        if (usuario.id > 0) put("id", usuario.id)
        if (usuario.tieneUuidServidor) put("uuid", usuario.uuid)
    }
}
