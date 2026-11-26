package com.aplicacion.appiot.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.local.AppIotDbHelper.Pendientes
import com.aplicacion.appiot.data.local.AppIotDbHelper.Usuarios
import org.json.JSONObject
import java.util.UUID

/**
 * Consultas a SQLite: copia local de usuarios y cola de pendientes.
 * Las funciones son bloqueantes: el repositorio las llama desde Dispatchers.IO.
 */
class UsuarioLocalDao(context: Context) {

    private val helper = AppIotDbHelper.obtener(context)

    // ---------------------------------------------------------------- usuarios

    fun listar(): List<Usuario> =
        helper.readableDatabase.query(Usuarios.TABLA, null, null, null, null, null, null).use { c ->
            buildList { while (c.moveToNext()) add(c.aUsuario()) }
        }

    /** Inserta o reemplaza un usuario en la copia local. */
    fun guardar(usuario: Usuario, pendiente: Boolean = usuario.pendiente) {
        guardar(helper.writableDatabase, usuario, pendiente)
    }

    fun eliminar(uuid: String) {
        helper.writableDatabase.delete(Usuarios.TABLA, "${Usuarios.UUID} = ?", arrayOf(uuid))
    }

    fun asignarIdRemoto(uuid: String, idRemoto: Long) {
        val valores = ContentValues().apply { put(Usuarios.ID_REMOTO, idRemoto) }
        helper.writableDatabase.update(Usuarios.TABLA, valores, "${Usuarios.UUID} = ?", arrayOf(uuid))
    }

    /**
     * Reemplaza la copia local por la lista del servidor y luego vuelve a aplicar encima los
     * cambios que siguen pendientes, para que la lista muestre lo que el usuario hizo sin conexión.
     */
    fun reemplazarCopia(remotos: List<Usuario>) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete(Usuarios.TABLA, null, null)
            remotos.forEach { guardar(db, it, pendiente = false) }
            pendientes(db).forEach { aplicarSobreCopia(db, it) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Marca como pendientes solo los usuarios que aún tienen cambios en la cola. */
    fun recalcularMarcas() {
        helper.writableDatabase.execSQL(
            "UPDATE ${Usuarios.TABLA} SET ${Usuarios.PENDIENTE} = EXISTS (" +
                "SELECT 1 FROM ${Pendientes.TABLA} WHERE ${Pendientes.UUID_USUARIO} = ${Usuarios.TABLA}.${Usuarios.UUID})"
        )
    }

    // -------------------------------------------------------------- pendientes

    /**
     * Guarda el cambio en la copia local y lo agrega a la cola, en una sola transacción
     * (o se guardan ambos, o ninguno).
     */
    fun registrarCambioLocal(tipo: TipoOperacion, usuario: Usuario, datos: JSONObject) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            when (tipo) {
                TipoOperacion.INSERT, TipoOperacion.UPDATE -> guardar(db, usuario, pendiente = true)
                TipoOperacion.DELETE -> db.delete(Usuarios.TABLA, "${Usuarios.UUID} = ?", arrayOf(usuario.uuid))
            }
            val valores = ContentValues().apply {
                put(Pendientes.UUID_OPERACION, UUID.randomUUID().toString())
                put(Pendientes.TIPO, tipo.name)
                put(Pendientes.UUID_USUARIO, usuario.uuid)
                put(Pendientes.DATOS, datos.toString())
                put(Pendientes.FECHA, System.currentTimeMillis())
            }
            db.insertOrThrow(Pendientes.TABLA, null, valores)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Pendientes en orden de llegada. */
    fun pendientes(): List<Pendiente> = pendientes(helper.readableDatabase)

    fun contarPendientes(): Int =
        helper.readableDatabase.rawQuery("SELECT COUNT(*) FROM ${Pendientes.TABLA}", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    /** Se llama SOLO cuando el servidor confirmó el cambio. En un INSERT también se borra la clave. */
    fun eliminarPendiente(id: Long) {
        helper.writableDatabase.delete(Pendientes.TABLA, "${Pendientes.ID} = ?", arrayOf(id.toString()))
    }

    fun marcarError(id: Long, mensaje: String) {
        val valores = ContentValues().apply { put(Pendientes.ULTIMO_ERROR, mensaje) }
        helper.writableDatabase.update(Pendientes.TABLA, valores, "${Pendientes.ID} = ?", arrayOf(id.toString()))
    }

    /** Descarta (por decisión del usuario) los cambios que el servidor rechazó. */
    fun descartarRechazados(): Int =
        helper.writableDatabase.delete(Pendientes.TABLA, "${Pendientes.ULTIMO_ERROR} IS NOT NULL", null)

    // ----------------------------------------------------------------- apoyo

    private fun pendientes(db: SQLiteDatabase): List<Pendiente> =
        db.query(Pendientes.TABLA, null, null, null, null, null, "${Pendientes.ID} ASC").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Pendiente(
                            id = c.getLong(c.getColumnIndexOrThrow(Pendientes.ID)),
                            uuidOperacion = c.getString(c.getColumnIndexOrThrow(Pendientes.UUID_OPERACION)),
                            tipo = TipoOperacion.valueOf(c.getString(c.getColumnIndexOrThrow(Pendientes.TIPO))),
                            uuidUsuario = c.getString(c.getColumnIndexOrThrow(Pendientes.UUID_USUARIO)),
                            datos = c.getString(c.getColumnIndexOrThrow(Pendientes.DATOS)),
                            fecha = c.getLong(c.getColumnIndexOrThrow(Pendientes.FECHA)),
                            ultimoError = c.getStringOrNull(Pendientes.ULTIMO_ERROR)
                        )
                    )
                }
            }
        }

    /** Aplica un pendiente sobre la copia local recién descargada del servidor. */
    private fun aplicarSobreCopia(db: SQLiteDatabase, p: Pendiente) {
        if (p.tipo == TipoOperacion.DELETE) {
            db.delete(Usuarios.TABLA, "${Usuarios.UUID} = ?", arrayOf(p.uuidUsuario))
            return
        }
        val datos = JSONObject(p.datos)
        // null = el usuario no está en la copia; 0 = está, pero aún sin id del servidor.
        val idActual: Long? = db.query(
            Usuarios.TABLA, arrayOf(Usuarios.ID_REMOTO), "${Usuarios.UUID} = ?", arrayOf(p.uuidUsuario),
            null, null, null
        ).use { c -> if (!c.moveToFirst()) null else if (c.isNull(0)) 0L else c.getLong(0) }
        // Un UPDATE de un usuario que ya no existe en el servidor no se vuelve a agregar a la lista.
        if (p.tipo == TipoOperacion.UPDATE && idActual == null) return
        guardar(
            db,
            Usuario(
                id = idActual ?: 0L,
                uuid = p.uuidUsuario,
                nombres = datos.optString("nombres"),
                apellidos = datos.optString("apellidos"),
                rut = datos.optString("rut"),
                email = datos.optString("email")
            ),
            pendiente = true
        )
    }

    private fun guardar(db: SQLiteDatabase, u: Usuario, pendiente: Boolean) {
        val valores = ContentValues().apply {
            put(Usuarios.UUID, u.uuid)
            if (u.id > 0) put(Usuarios.ID_REMOTO, u.id) else putNull(Usuarios.ID_REMOTO)
            put(Usuarios.NOMBRES, u.nombres)
            put(Usuarios.APELLIDOS, u.apellidos)
            put(Usuarios.RUT, u.rut)
            put(Usuarios.EMAIL, u.email)
            put(Usuarios.PENDIENTE, if (pendiente) 1 else 0)
        }
        db.insertWithOnConflict(Usuarios.TABLA, null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun Cursor.aUsuario() = Usuario(
        id = if (isNull(getColumnIndexOrThrow(Usuarios.ID_REMOTO))) 0L else getLong(getColumnIndexOrThrow(Usuarios.ID_REMOTO)),
        uuid = getString(getColumnIndexOrThrow(Usuarios.UUID)),
        nombres = getString(getColumnIndexOrThrow(Usuarios.NOMBRES)),
        apellidos = getString(getColumnIndexOrThrow(Usuarios.APELLIDOS)),
        rut = getString(getColumnIndexOrThrow(Usuarios.RUT)),
        email = getString(getColumnIndexOrThrow(Usuarios.EMAIL)),
        pendiente = getInt(getColumnIndexOrThrow(Usuarios.PENDIENTE)) == 1
    )

    private fun Cursor.getStringOrNull(columna: String): String? {
        val i = getColumnIndexOrThrow(columna)
        return if (isNull(i)) null else getString(i)
    }
}
