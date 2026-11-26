package com.aplicacion.appiot.data

import android.content.Context
import com.aplicacion.appiot.data.local.TipoOperacion
import com.aplicacion.appiot.data.local.UsuarioLocalDao
import com.aplicacion.appiot.sync.Conectividad
import com.aplicacion.appiot.sync.Sincronizador
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.Collator
import java.util.Locale
import java.util.UUID

/** Dónde quedó guardado un cambio. */
enum class Destino {
    /** Confirmado por el servidor (MariaDB en AWS). */
    SERVIDOR,
    /** Guardado en SQLite y en la cola de pendientes: se enviará al recuperar internet. */
    LOCAL
}

/** Lista de usuarios y de dónde salió. */
data class ResultadoLista(
    val usuarios: List<Usuario>,
    val desdeServidor: Boolean,
    /** Mensaje del servidor si había internet pero la consulta falló (se muestra la copia local). */
    val errorServidor: String? = null
)

/**
 * Punto único de acceso a los usuarios:
 * - **Con internet** trabaja contra la API (MariaDB en AWS) y refresca la copia SQLite.
 * - **Sin internet** lista desde SQLite, y registrar/modificar/eliminar se guardan en SQLite +
 *   la tabla `pendientes`, que [Sincronizador] envía al servidor al volver la conexión.
 */
class UsuarioRepository(context: Context) {

    private val app = context.applicationContext
    private val api = ApiUsuarios(app)
    private val local = UsuarioLocalDao(app)

    // ------------------------------------------------------------------ CRUD

    /**
     * Con internet lista desde la API y refresca la copia local; sin internet (o si la API falla)
     * devuelve la copia local. En ambos casos se ven los cambios aún pendientes.
     */
    suspend fun listar(): ResultadoLista {
        var error: String? = null
        if (Conectividad.enLinea) {
            try {
                val remotos = api.listar()
                withContext(Dispatchers.IO) { local.reemplazarCopia(remotos) }
                return ResultadoLista(ordenar(withContext(Dispatchers.IO) { local.listar() }), desdeServidor = true)
            } catch (e: ErrorApi) {
                error = e.message
            }
        }
        return ResultadoLista(ordenar(withContext(Dispatchers.IO) { local.listar() }), false, error)
    }

    /**
     * Registra un usuario. El uuid se genera en el teléfono, así el servidor no lo duplica aunque
     * el mismo registro llegue dos veces. Si no hay internet y [permitirLocal] es true, se guarda
     * como pendiente (la clave queda solo en el pendiente y se borra al sincronizar).
     * Si el servidor rechaza el registro (409 correo/RUT duplicado) lanza [ErrorApi] con su mensaje.
     */
    suspend fun registrar(
        nombres: String,
        apellidos: String,
        rut: String,
        email: String,
        clave: String,
        permitirLocal: Boolean
    ): Destino {
        val uuid = UUID.randomUUID().toString()
        val datos = JSONObject()
            .put("uuid", uuid).put("nombres", nombres).put("apellidos", apellidos)
            .put("rut", rut).put("email", email).put("clave", clave)
        val nuevo = Usuario(0L, uuid, nombres, apellidos, rut, email)

        if (Sincronizador.listoParaOperarEnLinea()) {
            try {
                val respuesta = api.registrar(datos)
                withContext(Dispatchers.IO) { local.guardar(nuevo.copy(id = respuesta.getLong("id")), pendiente = false) }
                return Destino.SERVIDOR
            } catch (e: ErrorApi) {
                // Solo se pasa a modo local si no hubo respuesta; un rechazo del servidor se informa.
                if (e.codigo != null || !permitirLocal) throw e
            }
        } else if (!permitirLocal) {
            throw ErrorApi(ApiUsuarios.MENSAJE_SIN_CONEXION, null)
        }
        guardarPendiente(TipoOperacion.INSERT, nuevo, datos)
        return Destino.LOCAL
    }

    suspend fun actualizar(usuario: Usuario, nombres: String, apellidos: String, rut: String, email: String): Destino {
        val actualizado = usuario.copy(nombres = nombres, apellidos = apellidos, rut = rut, email = email)
        val datos = Sincronizador.identidad(usuario)
            .put("nombres", nombres).put("apellidos", apellidos).put("rut", rut).put("email", email)

        if (Sincronizador.listoParaOperarEnLinea()) {
            try {
                api.actualizar(datos)
                withContext(Dispatchers.IO) { local.guardar(actualizado, pendiente = false) }
                return Destino.SERVIDOR
            } catch (e: ErrorApi) {
                if (e.codigo != null) throw e
            }
        }
        guardarPendiente(TipoOperacion.UPDATE, actualizado, datos)
        return Destino.LOCAL
    }

    suspend fun eliminar(usuario: Usuario): Destino {
        val datos = Sincronizador.identidad(usuario)
        if (Sincronizador.listoParaOperarEnLinea()) {
            try {
                api.eliminar(datos)
                withContext(Dispatchers.IO) { local.eliminar(usuario.uuid) }
                return Destino.SERVIDOR
            } catch (e: ErrorApi) {
                if (e.codigo != null) throw e
            }
        }
        guardarPendiente(TipoOperacion.DELETE, usuario, datos)
        return Destino.LOCAL
    }

    /** Descarta los cambios que el servidor rechazó (decisión del usuario). */
    suspend fun descartarRechazados(): Int {
        val descartados = withContext(Dispatchers.IO) {
            local.descartarRechazados().also { local.recalcularMarcas() }
        }
        Sincronizador.actualizarConteo()
        return descartados
    }

    private suspend fun guardarPendiente(tipo: TipoOperacion, usuario: Usuario, datos: JSONObject) {
        withContext(Dispatchers.IO) { local.registrarCambioLocal(tipo, usuario, datos) }
        Sincronizador.actualizarConteo()
    }

    /** Orden alfabético por apellidos y nombres, sin distinguir mayúsculas ni acentos. */
    private fun ordenar(usuarios: List<Usuario>): List<Usuario> {
        val collator = Collator.getInstance(Locale.forLanguageTag("es-CL")).apply { strength = Collator.PRIMARY }
        return usuarios.sortedWith(compareBy(collator) { "${it.apellidos} ${it.nombres}" })
    }

    // ---------------------------------------------------- sesión y recuperación

    /**
     * Inicio de sesión contra MariaDB (AWS) mediante login.php: el servidor compara el hash PBKDF2.
     * Devuelve null si el correo o la contraseña son incorrectos; ante otros problemas
     * (sin conexión, error del servidor) lanza una excepción con el motivo.
     */
    suspend fun autenticar(email: String, clave: String): Usuario? = try {
        api.login(email, clave)
    } catch (e: ErrorApi) {
        if (e.codigo == 401) null else throw e
    }

    /**
     * Recuperación (paso 1): el servidor genera un código aleatorio, lo envía por correo con
     * PHPMailer y bloquea la cuenta. Devuelve la vigencia del código en segundos.
     */
    suspend fun solicitarCodigo(email: String): Int = api.solicitarCodigo(email).optInt("vigencia", 60)

    /** Recuperación (paso 2): valida el código y devuelve un permiso temporal para cambiar la clave. */
    suspend fun verificarCodigo(email: String, codigo: String): String =
        api.verificarCodigo(email, codigo).getString("token")

    /** Recuperación (paso 3): guarda la nueva contraseña en MariaDB y reactiva la cuenta. */
    suspend fun cambiarClaveRemota(email: String, token: String, nuevaClave: String) {
        api.cambiarClave(email, token, nuevaClave)
    }
}
