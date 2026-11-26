package com.aplicacion.appiot.data

import android.content.Context
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Cliente Volley de la API PHP en AWS EC2 (Elastic IP fija). HTTP solo para el entorno académico.
 * Todas las funciones son `suspend`: Volley entrega la respuesta en el hilo principal.
 */
class ApiUsuarios(context: Context) {

    private val cola: RequestQueue = colaCompartida(context)

    /** POST registrar.php. Devuelve el JSON del servidor (incluye "id" y "uuid"). */
    suspend fun registrar(datos: JSONObject): JSONObject = solicitar(Request.Method.POST, "registrar.php", datos)

    /** GET listar.php: usuarios guardados en MariaDB (nunca trae el hash ni la sal). */
    suspend fun listar(): List<Usuario> {
        val usuarios = solicitar(Request.Method.GET, "listar.php", null).getJSONArray("usuarios")
        return (0 until usuarios.length()).map { usuarios.getJSONObject(it).aUsuario() }
    }

    /** POST login.php. Devuelve el usuario autenticado (lanza [ErrorApi] 401 si las credenciales fallan). */
    suspend fun login(email: String, clave: String): Usuario =
        solicitar(
            Request.Method.POST, "login.php", JSONObject().put("email", email).put("clave", clave)
        ).getJSONObject("usuario").aUsuario()

    /** POST actualizar.php: identifica al usuario por "id" o "uuid". */
    suspend fun actualizar(datos: JSONObject): JSONObject = solicitar(Request.Method.POST, "actualizar.php", datos)

    /** POST eliminar.php: identifica al usuario por "id" o "uuid". */
    suspend fun eliminar(datos: JSONObject): JSONObject = solicitar(Request.Method.POST, "eliminar.php", datos)

    suspend fun solicitarCodigo(email: String): JSONObject =
        solicitar(Request.Method.POST, "solicitar_codigo.php", JSONObject().put("email", email))

    suspend fun verificarCodigo(email: String, codigo: String): JSONObject =
        solicitar(Request.Method.POST, "verificar_codigo.php", JSONObject().put("email", email).put("codigo", codigo))

    suspend fun cambiarClave(email: String, token: String, clave: String): JSONObject =
        solicitar(
            Request.Method.POST, "cambiar_clave.php",
            JSONObject().put("email", email).put("token", token).put("clave", clave)
        )

    private fun JSONObject.aUsuario(): Usuario {
        val id = getLong("id")
        return Usuario(
            id = id,
            // optString devuelve "null" si el valor es JSON null: se revisa explícitamente.
            uuid = Usuario.uuidLocal(id, if (isNull("uuid")) null else optString("uuid")),
            nombres = getString("nombres"),
            apellidos = getString("apellidos"),
            rut = if (isNull("rut")) "" else optString("rut", ""),
            email = getString("email")
        )
    }

    /**
     * Envía una petición a la API y devuelve su JSON si trae "exito": true.
     * Si falla, lanza [ErrorApi] con el mensaje del servidor y su código HTTP, o con código null
     * si no hubo respuesta (sin conexión o tiempo agotado).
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
                        continuation.resumeWithException(ErrorApi(mensaje, 200))
                    }
                },
                { error ->
                    // La API responde los errores como JSON; sin respuesta es un fallo de conexión.
                    val mensaje = error.networkResponse?.data
                        ?.let { runCatching { JSONObject(String(it, Charsets.UTF_8)) }.getOrNull() }
                        ?.let { it.optString("error").ifBlank { it.optString("mensaje") } }
                        ?.ifBlank { null }
                        ?: MENSAJE_SIN_CONEXION
                    continuation.resumeWithException(ErrorApi(mensaje, error.networkResponse?.statusCode))
                }
            )
            // Sin reintentos automáticos de Volley: la app controla los reintentos con la cola de pendientes.
            solicitud.retryPolicy = DefaultRetryPolicy(15_000, 0, 1f)
            continuation.invokeOnCancellation { solicitud.cancel() }
            cola.add(solicitud)
        }

    companion object {
        private const val URL_API = "http://34.232.172.175/api/"
        const val MENSAJE_SIN_CONEXION =
            "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo."

        @Volatile
        private var colaUnica: RequestQueue? = null

        /** Una sola cola de Volley para toda la app. */
        private fun colaCompartida(context: Context): RequestQueue =
            colaUnica ?: synchronized(this) {
                colaUnica ?: Volley.newRequestQueue(context.applicationContext).also { colaUnica = it }
            }
    }
}

/** Error informado por la API (con su código HTTP) o por falta de conexión (código null). */
class ErrorApi(mensaje: String, val codigo: Int?) : Exception(mensaje)
