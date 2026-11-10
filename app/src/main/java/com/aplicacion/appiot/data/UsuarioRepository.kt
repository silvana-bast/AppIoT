package com.aplicacion.appiot.data

import android.content.Context
import com.aplicacion.appiot.util.Validador
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistencia local simulada de usuarios (la pauta indica que en esta entrega no se evalúa
 * base de datos). Se guarda un JSON en SharedPreferences privadas de la app.
 * Las operaciones que calculan el hash PBKDF2 son `suspend` y se ejecutan fuera del hilo
 * principal para no congelar la interfaz.
 */
class UsuarioRepository(context: Context) {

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

    suspend fun registrar(nombres: String, apellidos: String, rut: String, email: String, clave: String): Usuario =
        withContext(Dispatchers.Default) { registrarSync(nombres, apellidos, rut, email, clave) }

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

    /** Devuelve el usuario si email y contraseña son correctos; null en otro caso. */
    suspend fun autenticar(email: String, clave: String): Usuario? = withContext(Dispatchers.Default) {
        buscarPorEmail(email)?.takeIf { HashClave.verificar(clave, it.sal, it.hashClave) }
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
