package com.aplicacion.appiot.data

import android.content.Context
import com.aplicacion.appiot.util.Validador
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
/**
 * Persistencia local simulada de usuarios (la pauta indica que en esta entrega no se evalúa
 * base de datos). Se guarda un JSON en SharedPreferences privadas de la app.
 * Las operaciones que calculan el hash PBKDF2 son `suspend` y se ejecutan fuera del hilo
 * principal para no congelar la interfaz.
 */
class UsuarioRepository(context: Context) {
    /** API PHP en AWS EC2 (Elastic IP fija). HTTP solo para el entorno académico de pruebas. */
    private val URL_API = "http://34.232.172.175/api/"
    private val requestQueue = Volley.newRequestQueue(context.applicationContext)
    private val prefs = context.applicationContext
        .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun listar(): List<Usuario> {
        val json = JSONArray(prefs.getString(CLAVE_USUARIOS, "[]"))
        return (0 until json.length()).map { json.getJSONObject(it).aUsuario() }
    }

    fun buscarPorId(id: Long): Usuario? = listar().firstOrNull { it.id == id }

    fun buscarPorEmail(email: String): Usuario? =
        listar().firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    fun existeEmail(email: String, excluirId: Long? = null): Boolean =
        listar().any { it.email.equals(email.trim(), ignoreCase = true) && it.id != excluirId }

    fun existeRut(rut: String, excluirId: Long? = null): Boolean {
        val buscado = Validador.normalizarRut(rut)
        return listar().any {
            it.rut.isNotEmpty() && Validador.normalizarRut(it.rut) == buscado && it.id != excluirId
        }
    }

    suspend fun registrar(
        nombres: String,
        apellidos: String,
        rut: String,
        email: String,
        clave: String
    ): Usuario {
        val datos = JSONObject()
            .put("nombres", nombres).put("apellidos", apellidos)
            .put("rut", rut).put("email", email).put("clave", clave)
        val respuesta = solicitar(Request.Method.POST, "registrar.php", datos)
        // El servidor genera el hash y la sal: no se guardan en el teléfono.
        return Usuario(respuesta.getLong("id"), nombres, apellidos, rut, email, hashClave = "", sal = "")
    }

    /** Usuarios guardados en MariaDB (AWS). La API nunca devuelve el hash ni la sal. */
    suspend fun listarRemoto(): List<Usuario> {
        val usuarios = solicitar(Request.Method.GET, "listar.php", null).getJSONArray("usuarios")
        return (0 until usuarios.length()).map { usuarios.getJSONObject(it).aUsuarioRemoto() }
    }

    /**
     * Inicio de sesión contra MySQL (AWS) mediante login.php: el servidor compara el hash PBKDF2.
     * Devuelve null si el correo o la contraseña son incorrectos; ante otros problemas
     * (sin conexión, error del servidor) lanza una excepción con el motivo.
     */
    suspend fun autenticar(email: String, clave: String): Usuario? = try {
        val datos = JSONObject().put("email", email).put("clave", clave)
        solicitar(Request.Method.POST, "login.php", datos).getJSONObject("usuario").aUsuarioRemoto()
    } catch (e: ErrorApi) {
        if (e.codigo == 401) null else throw e
    }

    /**
     * Recuperación (paso 1): el servidor genera un código aleatorio, lo envía por correo con
     * PHPMailer y bloquea la cuenta. Devuelve la vigencia del código en segundos.
     */
    suspend fun solicitarCodigo(email: String): Int =
        solicitar(Request.Method.POST, "solicitar_codigo.php", JSONObject().put("email", email))
            .optInt("vigencia", 60)

    /** Recuperación (paso 2): valida el código y devuelve un permiso temporal para cambiar la clave. */
    suspend fun verificarCodigo(email: String, codigo: String): String =
        solicitar(
            Request.Method.POST, "verificar_codigo.php",
            JSONObject().put("email", email).put("codigo", codigo)
        ).getString("token")

    /** Recuperación (paso 3): guarda la nueva contraseña en MySQL y reactiva la cuenta. */
    suspend fun cambiarClaveRemota(email: String, token: String, nuevaClave: String) {
        solicitar(
            Request.Method.POST, "cambiar_clave.php",
            JSONObject().put("email", email).put("token", token).put("clave", nuevaClave)
        )
    }

    private fun JSONObject.aUsuarioRemoto() = Usuario(
        id = getLong("id"),
        nombres = getString("nombres"),
        apellidos = getString("apellidos"),
        rut = optString("rut", ""),
        email = getString("email"),
        hashClave = "",
        sal = ""
    )

    suspend fun actualizarRemoto(id: Long, nombres: String, apellidos: String, rut: String, email: String) {
        val datos = JSONObject()
            .put("id", id).put("nombres", nombres).put("apellidos", apellidos)
            .put("rut", rut).put("email", email)
        solicitar(Request.Method.POST, "actualizar.php", datos)
    }

    suspend fun eliminarRemoto(id: Long) {
        solicitar(Request.Method.POST, "eliminar.php", JSONObject().put("id", id))
    }

    /**
     * Envía una petición a la API y devuelve su JSON si trae "exito": true.
     * Si falla, lanza una excepción con el mensaje del servidor o uno de conexión.
     */
    private suspend fun solicitar(metodo: Int, archivo: String, datos: JSONObject?): JSONObject =
        suspendCancellableCoroutine { continuation ->
            val solicitud = JsonObjectRequest(
                metodo,
                URL_API + archivo,
                datos,
                { respuesta ->
                    if (respuesta.optBoolean("exito")) {
                        continuation.resume(respuesta)
                    } else {
                        val mensaje = respuesta.optString("error").ifBlank { "Respuesta inválida del servidor." }
                        continuation.resumeWithException(ErrorApi(mensaje, null))
                    }
                },
                { error ->
                    // La API responde los errores como JSON; sin respuesta es un fallo de conexión.
                    val mensaje = error.networkResponse?.data
                        ?.let { runCatching { JSONObject(String(it, Charsets.UTF_8)) }.getOrNull() }
                        ?.let { it.optString("error").ifBlank { it.optString("mensaje") } }
                        ?.ifBlank { null }
                        ?: "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo."
                    continuation.resumeWithException(ErrorApi(mensaje, error.networkResponse?.statusCode))
                }
            )
            // Sin reintentos automáticos: un POST repetido podría registrar o modificar dos veces.
            solicitud.retryPolicy = DefaultRetryPolicy(15_000, 0, 1f)
            continuation.invokeOnCancellation { solicitud.cancel() }
            requestQueue.add(solicitud)
        }

    @Synchronized
    private fun registrarSync(nombres: String, apellidos: String, rut: String, email: String, clave: String): Usuario {
        val sal = HashClave.generarSal()
        val nuevo = Usuario(
            id = prefs.getLong(CLAVE_SIGUIENTE_ID, 1L),
            nombres = Validador.formatearNombre(nombres),
            apellidos = Validador.formatearNombre(apellidos),
            rut = Validador.normalizarRut(rut),
            email = Validador.normalizarEmail(email),
            hashClave = HashClave.hash(clave, sal),
            sal = sal
        )
        guardar(listar() + nuevo, siguienteId = nuevo.id + 1)
        return nuevo
    }

    fun actualizarDatos(id: Long, nombres: String, apellidos: String, rut: String, email: String): Boolean {
        val lista = listar()
        if (lista.none { it.id == id }) return false
        guardar(lista.map {
            if (it.id == id) it.copy(
                nombres = Validador.formatearNombre(nombres),
                apellidos = Validador.formatearNombre(apellidos),
                rut = Validador.normalizarRut(rut),
                email = Validador.normalizarEmail(email)
            ) else it
        })
        return true
    }

    suspend fun cambiarClave(email: String, nuevaClave: String): Boolean =
        withContext(Dispatchers.Default) { cambiarClaveSync(email, nuevaClave) }

    @Synchronized
    private fun cambiarClaveSync(email: String, nuevaClave: String): Boolean {
        val usuario = buscarPorEmail(email) ?: return false
        val sal = HashClave.generarSal()
        val actualizado = usuario.copy(hashClave = HashClave.hash(nuevaClave, sal), sal = sal)
        guardar(listar().map { if (it.id == usuario.id) actualizado else it })
        return true
    }

    fun eliminar(id: Long): Boolean {
        val lista = listar()
        if (lista.none { it.id == id }) return false
        guardar(lista.filterNot { it.id == id })
        return true
    }

    private fun guardar(lista: List<Usuario>, siguienteId: Long? = null) {
        val json = JSONArray().apply { lista.forEach { put(it.aJson()) } }
        prefs.edit {
            putString(CLAVE_USUARIOS, json.toString())
            if (siguienteId != null) putLong(CLAVE_SIGUIENTE_ID, siguienteId)
        }
    }

    private fun Usuario.aJson() = JSONObject()
        .put("id", id).put("nombres", nombres).put("apellidos", apellidos)
        .put("rut", rut).put("email", email).put("hash", hashClave).put("sal", sal)

    private fun JSONObject.aUsuario() = Usuario(
        id = getLong("id"),
        nombres = getString("nombres"),
        apellidos = getString("apellidos"),
        rut = optString("rut", ""), // usuarios guardados antes de agregar el RUT
        email = getString("email"),
        hashClave = getString("hash"),
        sal = getString("sal")
    )

    private companion object {
        const val ARCHIVO = "appiot_usuarios"
        const val CLAVE_USUARIOS = "usuarios"
        const val CLAVE_SIGUIENTE_ID = "siguiente_id"
    }
}

/** Error informado por la API (con su código HTTP) o por falta de conexión (código null). */
class ErrorApi(mensaje: String, val codigo: Int?) : Exception(mensaje)
