package com.aplicacion.appiot.data

/**
 * Usuario tal como lo muestra la app. Las contraseñas nunca se guardan aquí: el hash y la sal
 * viven solo en el servidor (MariaDB).
 */
data class Usuario(
    /** id en MariaDB (AWS). 0 si el usuario se creó sin conexión y aún no se sincroniza. */
    val id: Long,
    /**
     * Identificador estable del usuario en el teléfono y en el servidor. Se genera en el teléfono al
     * registrar, así un registro hecho sin conexión se puede reenviar sin duplicarse.
     * Los usuarios antiguos sin uuid en el servidor usan "srv-<id>" solo dentro del teléfono.
     */
    val uuid: String,
    val nombres: String,
    val apellidos: String,
    /** RUT con formato "12.345.678-K". Vacío en usuarios creados antes de agregar el campo. */
    val rut: String,
    val email: String,
    /** true si tiene cambios hechos sin conexión que aún no llegan al servidor. */
    val pendiente: Boolean = false
) {
    val nombreCompleto: String get() = "$nombres $apellidos"

    /** true si el uuid también existe en el servidor (no es el identificador local "srv-<id>"). */
    val tieneUuidServidor: Boolean get() = !uuid.startsWith(PREFIJO_UUID_LOCAL)

    companion object {
        const val PREFIJO_UUID_LOCAL = "srv-"

        /** uuid del servidor o, si el usuario es anterior a la columna uuid, "srv-<id>". */
        fun uuidLocal(id: Long, uuidServidor: String?): String =
            uuidServidor?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: "$PREFIJO_UUID_LOCAL$id"
    }
}
