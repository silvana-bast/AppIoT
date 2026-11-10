package com.aplicacion.appiot.data

data class Usuario(
    val id: Long,
    val nombres: String,
    val apellidos: String,
    val email: String,
    /** Hash PBKDF2 de la contraseña: nunca se guarda la clave en texto plano. */
    val hashClave: String,
    val sal: String
) {
    val nombreCompleto: String get() = "$nombres $apellidos"
}
