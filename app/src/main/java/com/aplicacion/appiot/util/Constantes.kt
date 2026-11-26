package com.aplicacion.appiot.util

/** Valores de configuración de la app (simulación exigida por la pauta). */
object Constantes {
    /** Splash: redirección al Login exactamente a los 5 segundos. */
    const val DURACION_SPLASH_MS = 5_000L

    /**
     * Pauta 3 y 4: "DEBE UTILIZAR UN NUMERO COMO CONSTANTE PARA VALIDAR EL INGRESO CORRECTO".
     * Es un código de simulación (no se envía email), no una credencial real.
     */
    const val CODIGO_RECUPERACION = 12345
    const val LARGO_CODIGO = 5
    const val VIGENCIA_CODIGO_MS = 60_000L

    /** Login: tiempo simulado de "envío" durante el cual el botón queda bloqueado. */
    const val DEMORA_LOGIN_MS = 1_200L

    /** Sensores: temperatura (°C) desde la cual se muestra la imagen de "temperatura alta". */
    const val UMBRAL_TEMPERATURA_ALTA = 20.0

    /** Sensores: cada cuánto se vuelve a consultar la API. */
    const val INTERVALO_SENSORES_MS = 5_000L

    const val EXTRA_EMAIL = "extra_email"

    /** Permiso temporal que entrega el servidor al verificar el código de recuperación. */
    const val EXTRA_TOKEN = "extra_token"
    const val EXTRA_ID_USUARIO = "extra_id_usuario"

    /** Datos del usuario elegido en la lista (vienen de AWS) para abrir Modificar sin buscarlo en el teléfono. */
    const val EXTRA_NOMBRES = "extra_nombres"
    const val EXTRA_APELLIDOS = "extra_apellidos"
    const val EXTRA_RUT = "extra_rut"
    /** Identificador estable del usuario (copia local SQLite y servidor). */
    const val EXTRA_UUID = "extra_uuid"
    const val EXTRA_PENDIENTE = "extra_pendiente"

    /** Registro abierto desde una sesión iniciada (Gestión de usuarios), no desde el Login. */
    const val EXTRA_DESDE_SESION = "extra_desde_sesion"
}
