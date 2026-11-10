package com.aplicacion.appiot.util

import java.text.Normalizer

/** Reglas de validación compartidas por todas las pantallas (Kotlin puro, testeable en JVM). */
object Validador {

    enum class Requisito { LONGITUD, MAYUSCULA, MINUSCULA, NUMERO, ESPECIAL }

    const val LARGO_MINIMO_CLAVE = 8

    private val REGEX_EMAIL =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")
    private val REGEX_SOLO_LETRAS = Regex("^\\p{L}+( \\p{L}+)*$")
    private val REGEX_DIACRITICOS = Regex("\\p{Mn}+")

    fun esEmailValido(email: String): Boolean = REGEX_EMAIL.matches(email.trim())

    /** Solo letras (incluye tildes y ñ) separadas por un espacio. */
    fun esSoloLetras(texto: String): Boolean = REGEX_SOLO_LETRAS.matches(texto.trim())

    /** Devuelve los requisitos de robustez que la contraseña NO cumple. */
    fun requisitosFaltantes(clave: String): List<Requisito> = buildList {
        if (clave.length < LARGO_MINIMO_CLAVE) add(Requisito.LONGITUD)
        if (clave.none { it.isUpperCase() }) add(Requisito.MAYUSCULA)
        if (clave.none { it.isLowerCase() }) add(Requisito.MINUSCULA)
        if (clave.none { it.isDigit() }) add(Requisito.NUMERO)
        if (clave.none { !it.isLetterOrDigit() && !it.isWhitespace() }) add(Requisito.ESPECIAL)
    }

    fun esClaveRobusta(clave: String): Boolean = requisitosFaltantes(clave).isEmpty()

    /** Minúsculas y sin acentos: "José Pérez" -> "jose perez" (buscador insensible). */
    fun normalizar(texto: String): String =
        REGEX_DIACRITICOS.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "")
            .lowercase()
            .trim()
}
