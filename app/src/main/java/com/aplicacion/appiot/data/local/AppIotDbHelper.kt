package com.aplicacion.appiot.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base de datos local SQLite (SQLiteOpenHelper, como en la guía del curso).
 *
 * - **usuarios**: copia local de la tabla del servidor. Se refresca cada vez que hay internet y
 *   permite listar, modificar y eliminar sin conexión.
 * - **pendientes**: cola de cambios hechos sin conexión (INSERT / UPDATE / DELETE), en orden de
 *   llegada. Cada fila se borra solo cuando el servidor confirma el cambio.
 */
class AppIotDbHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_BD, null, VERSION_BD) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ${Usuarios.TABLA} (
                ${Usuarios.UUID} TEXT PRIMARY KEY NOT NULL,
                ${Usuarios.ID_REMOTO} INTEGER,
                ${Usuarios.NOMBRES} TEXT NOT NULL,
                ${Usuarios.APELLIDOS} TEXT NOT NULL,
                ${Usuarios.RUT} TEXT NOT NULL,
                ${Usuarios.EMAIL} TEXT NOT NULL,
                ${Usuarios.PENDIENTE} INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE ${Pendientes.TABLA} (
                ${Pendientes.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${Pendientes.UUID_OPERACION} TEXT NOT NULL UNIQUE,
                ${Pendientes.TIPO} TEXT NOT NULL CHECK (${Pendientes.TIPO} IN ('INSERT', 'UPDATE', 'DELETE')),
                ${Pendientes.UUID_USUARIO} TEXT NOT NULL,
                ${Pendientes.DATOS} TEXT NOT NULL,
                ${Pendientes.FECHA} INTEGER NOT NULL,
                ${Pendientes.ULTIMO_ERROR} TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, versionAnterior: Int, versionNueva: Int) {
        // Primera versión de la base: no hay migraciones todavía.
        db.execSQL("DROP TABLE IF EXISTS ${Pendientes.TABLA}")
        db.execSQL("DROP TABLE IF EXISTS ${Usuarios.TABLA}")
        onCreate(db)
    }

    /** Columnas de la copia local de usuarios. */
    object Usuarios {
        const val TABLA = "usuarios"
        const val UUID = "uuid"
        const val ID_REMOTO = "id_remoto"
        const val NOMBRES = "nombres"
        const val APELLIDOS = "apellidos"
        const val RUT = "rut"
        const val EMAIL = "email"
        /** 1 si la fila tiene cambios que aún no llegan al servidor (se muestra en la lista). */
        const val PENDIENTE = "pendiente"
    }

    /** Columnas de la cola de cambios pendientes de sincronizar. */
    object Pendientes {
        const val TABLA = "pendientes"
        const val ID = "id"
        const val UUID_OPERACION = "uuid_operacion"
        const val TIPO = "tipo"
        const val UUID_USUARIO = "uuid_usuario"
        /** JSON con los datos que se enviarán a la API (en un INSERT incluye la clave). */
        const val DATOS = "datos"
        const val FECHA = "fecha"
        /** Último motivo de rechazo del servidor (null si aún no se intenta o falló la red). */
        const val ULTIMO_ERROR = "ultimo_error"
    }

    companion object {
        private const val NOMBRE_BD = "appiot.db"
        private const val VERSION_BD = 1

        @Volatile
        private var instancia: AppIotDbHelper? = null

        /** Una sola instancia para toda la app (SQLite no admite bien varias conexiones de escritura). */
        fun obtener(context: Context): AppIotDbHelper =
            instancia ?: synchronized(this) {
                instancia ?: AppIotDbHelper(context.applicationContext).also { instancia = it }
            }
    }
}
