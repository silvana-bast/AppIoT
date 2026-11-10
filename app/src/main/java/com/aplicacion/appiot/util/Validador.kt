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
    private val REGEX_ESPACIOS = Regex("\\s+")
    private val LOCALE_ES = java.util.Locale.forLanguageTag("es-CL")
    private val REGEX_RUT_LIMPIO = Regex("^\\d{7,8}[0-9K]$")
    private val PARTICULAS = setOf("de", "del", "la", "las", "los", "y")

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

    /** Quita espacios al inicio/final y deja un solo espacio entre palabras. */
    fun limpiarEspacios(texto: String): String = texto.trim().replace(REGEX_ESPACIOS, " ")

    /** Email normalizado: sin espacios y en minúsculas. */
    fun normalizarEmail(email: String): String = email.trim().lowercase(LOCALE_ES)

    /**
     * Formato de nombre propio: "  maría  DE LOS ángeles " -> "María de los Ángeles".
     * Las partículas (de, del, la, las, los, y) quedan en minúscula salvo al inicio.
     */
    fun formatearNombre(texto: String): String =
        limpiarEspacios(texto).split(" ").filter { it.isNotEmpty() }
            .mapIndexed { i, palabra ->
                val minus = palabra.lowercase(LOCALE_ES)
                if (i > 0 && minus in PARTICULAS) minus
                else minus.replaceFirstChar { it.titlecase(LOCALE_ES) }
            }
            .joinToString(" ")

    /**
     * RUT chileno con formato estándar: "12345678k", "12.345.678-k" o " 12 345 678 K " -> "12.345.678-K".
     * Quita puntos, guiones y espacios y usa K mayúscula. Si el texto no tiene forma de RUT
     * (letras, muy corto) se devuelve solo limpio, para que la validación lo rechace.
     */
    fun normalizarRut(rut: String): String {
        val limpio = limpiarRut(rut)
        if (!REGEX_RUT_LIMPIO.matches(limpio)) return limpio
        val cuerpo = limpio.dropLast(1)
        val conPuntos = cuerpo.reversed().chunked(3).joinToString(".").reversed()
        return "$conPuntos-${limpio.last()}"
    }

    /** RUT válido: cuerpo de 7 u 8 dígitos y dígito verificador correcto (módulo 11). */
    fun esRutValido(rut: String): Boolean {
        val limpio = limpiarRut(rut)
        if (!REGEX_RUT_LIMPIO.matches(limpio)) return false
        return digitoVerificador(limpio.dropLast(1)) == limpio.last()
    }

    /** Dígito verificador (módulo 11) de un cuerpo de RUT formado solo por dígitos: 0-9 o K. */
    fun digitoVerificador(cuerpo: String): Char {
        var suma = 0
        var factor = 2
        for (c in cuerpo.reversed()) {
            suma += c.digitToInt() * factor
            factor = if (factor == 7) 2 else factor + 1
        }
        return when (val resto = 11 - suma % 11) {
            11 -> '0'
            10 -> 'K'
            else -> '0' + resto
        }
    }

    private fun limpiarRut(rut: String): String =
        rut.filterNot { it == '.' || it == '-' || it.isWhitespace() }.uppercase(LOCALE_ES)

    /** Minúsculas y sin acentos: "José Pérez" -> "jose perez" (buscador insensible). */
    fun normalizar(texto: String): String =
        REGEX_DIACRITICOS.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "")
            .lowercase()
            .trim()
}
