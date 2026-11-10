package com.aplicacion.appiot.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Derivación segura de contraseñas (PBKDF2 + sal aleatoria). Compatible con minSdk 24. */
object HashClave {
    private const val ALGORITMO = "PBKDF2WithHmacSHA1"
    private const val ITERACIONES = 10_000
    private const val LARGO_BITS = 256

    fun generarSal(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.aHex()

    fun hash(clave: String, sal: String): String {
        val spec = PBEKeySpec(clave.toCharArray(), sal.deHex(), ITERACIONES, LARGO_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).encoded.aHex()
        } finally {
            spec.clearPassword()
        }
    }

    fun verificar(clave: String, sal: String, hashEsperado: String): Boolean =
        MessageDigest.isEqual(hash(clave, sal).toByteArray(), hashEsperado.toByteArray())

    private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.deHex(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
