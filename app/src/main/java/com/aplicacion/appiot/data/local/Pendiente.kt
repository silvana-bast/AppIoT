package com.aplicacion.appiot.data.local

/** Tipo de cambio guardado sin conexión. */
enum class TipoOperacion { INSERT, UPDATE, DELETE }

/** Fila de la tabla `pendientes`. */
data class Pendiente(
    val id: Long,
    val uuidOperacion: String,
    val tipo: TipoOperacion,
    val uuidUsuario: String,
    /** JSON con los datos que se envían a la API. */
    val datos: String,
    val fecha: Long,
    val ultimoError: String?
)

/** Qué hacer con un pendiente según la respuesta del servidor. */
enum class Decision {
    /** El servidor confirmó el cambio: se borra el pendiente. */
    CONFIRMADO,
    /** El servidor rechazó el cambio (por ejemplo, correo duplicado): se conserva y se informa. */
    RECHAZADO,
    /** No hubo respuesta o el servidor falló: se conserva y se detiene la sincronización. */
    REINTENTAR
}

/**
 * Reglas de la sincronización (sin dependencias de Android, para probarlas con JUnit).
 * Un pendiente se borra SOLO si el servidor confirma: `exito: true`, o 404 en un DELETE
 * (el usuario ya no existe, que es justamente lo que se quería).
 */
object PoliticaSincronizacion {

    fun decidir(tipo: TipoOperacion, exito: Boolean, codigoHttp: Int?): Decision = when {
        exito -> Decision.CONFIRMADO
        tipo == TipoOperacion.DELETE && codigoHttp == 404 -> Decision.CONFIRMADO
        // Sin respuesta (sin internet, tiempo agotado) o error del servidor: se reintenta en la próxima conexión.
        codigoHttp == null || codigoHttp >= 500 || codigoHttp == 408 || codigoHttp == 429 -> Decision.REINTENTAR
        else -> Decision.RECHAZADO
    }
}
