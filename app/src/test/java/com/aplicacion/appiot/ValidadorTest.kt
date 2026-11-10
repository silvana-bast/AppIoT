package com.aplicacion.appiot

import com.aplicacion.appiot.data.HashClave
import com.aplicacion.appiot.data.SensoresApi
import com.aplicacion.appiot.util.Validador
import com.aplicacion.appiot.util.Validador.Requisito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorTest {

    @Test
    fun email_valido_e_invalido() {
        assertTrue(Validador.esEmailValido("usuario@correo.com"))
        assertTrue(Validador.esEmailValido("  ana.perez+iot@inacap.cl "))
        assertFalse(Validador.esEmailValido(""))
        assertFalse(Validador.esEmailValido("usuario"))
        assertFalse(Validador.esEmailValido("usuario@correo"))
        assertFalse(Validador.esEmailValido("usuario@@correo.com"))
        assertFalse(Validador.esEmailValido("usu ario@correo.com"))
    }

    @Test
    fun clave_robusta_cumple_los_cinco_requisitos() {
        assertTrue(Validador.esClaveRobusta("Segura#2025"))
        assertEquals(listOf(Requisito.LONGITUD), Validador.requisitosFaltantes("Ab1#xyz"))
        assertEquals(listOf(Requisito.MAYUSCULA), Validador.requisitosFaltantes("segura#2025"))
        assertEquals(listOf(Requisito.MINUSCULA), Validador.requisitosFaltantes("SEGURA#2025"))
        assertEquals(listOf(Requisito.NUMERO), Validador.requisitosFaltantes("Segura#Clave"))
        assertEquals(listOf(Requisito.ESPECIAL), Validador.requisitosFaltantes("Segura2025"))
        assertEquals(Requisito.entries, Validador.requisitosFaltantes(""))
    }

    @Test
    fun nombres_solo_letras_y_espacios() {
        assertTrue(Validador.esSoloLetras("José Ñuñez"))
        assertTrue(Validador.esSoloLetras("María José"))
        assertFalse(Validador.esSoloLetras("Juan2"))
        assertFalse(Validador.esSoloLetras("Ana-María"))
        assertFalse(Validador.esSoloLetras("   "))
    }

    @Test
    fun normalizar_ignora_mayusculas_y_acentos() {
        assertEquals("jose perez", Validador.normalizar("  JOSÉ Pérez "))
        assertTrue(Validador.normalizar("Cortés Gallardo").contains(Validador.normalizar("CORTES")))
    }

    @Test
    fun hash_de_clave_verifica_y_usa_sal() {
        val sal = HashClave.generarSal()
        val hash = HashClave.hash("Segura#2025", sal)
        assertTrue(HashClave.verificar("Segura#2025", sal, hash))
        assertFalse(HashClave.verificar("segura#2025", sal, hash))
        assertNotEquals(hash, HashClave.hash("Segura#2025", HashClave.generarSal()))
    }

    @Test
    fun api_sensores_interpreta_objeto_y_lista() {
        val obj = SensoresApi.interpretar("""{"temperatura":"18.5","humedad":45}""")
        assertEquals(18.5, obj.temperatura!!, 0.001)
        assertEquals(45.0, obj.humedad!!, 0.001)
        val lista = SensoresApi.interpretar("""[{"temp":10,"hum":20},{"temp":26,"hum":50}]""")
        assertEquals(26.0, lista.temperatura!!, 0.001)
        assertEquals(50.0, lista.humedad!!, 0.001)
    }

    @Test
    fun api_sensores_formato_real_pnk() {
        // Respuesta real de https://pnk.cl/muestra_datos.php (valores como texto)
        val l = SensoresApi.interpretar("""{"temperatura":"29.55","humedad":"32.02"}""")
        assertEquals(29.55, l.temperatura!!, 0.001)
        assertEquals(32.02, l.humedad!!, 0.001)
    }

    @Test
    fun nombres_con_formato_de_nombre_propio() {
        assertEquals("Juan Pablo", Validador.formatearNombre("  juan   PABLO "))
        assertEquals("María de los Ángeles", Validador.formatearNombre("MARÍA DE LOS ÁNGELES"))
        assertEquals("Del Río", Validador.formatearNombre("del río"))
        assertEquals("Ñuñoa", Validador.formatearNombre("ñuñoa"))
        assertEquals("", Validador.formatearNombre("   "))
        // El texto formateado sigue pasando la validación de solo letras
        assertTrue(Validador.esSoloLetras(Validador.formatearNombre("  ana   maría ")))
    }

    @Test
    fun email_se_normaliza_a_minusculas_sin_espacios() {
        assertEquals("ana.perez@inacap.cl", Validador.normalizarEmail("  Ana.Perez@INACAP.cl "))
    }

    @Test
    fun limpiar_espacios_deja_uno_solo_entre_palabras() {
        assertEquals("a b c", Validador.limpiarEspacios("  a   b	c  "))
    }

    @Test
    fun rut_se_normaliza_con_puntos_guion_y_k_mayuscula() {
        assertEquals("12.345.678-5", Validador.normalizarRut("123456785"))
        assertEquals("12.345.678-5", Validador.normalizarRut(" 12.345.678-5 "))
        assertEquals("10.000.013-K", Validador.normalizarRut("10000013-k"))
        assertEquals("1.234.567-4", Validador.normalizarRut("1234567 4"))
    }

    @Test
    fun rut_valida_digito_verificador() {
        assertTrue(Validador.esRutValido("11.111.111-1"))
        assertTrue(Validador.esRutValido("12345678-5"))
        assertTrue(Validador.esRutValido("10.000.013-k")) // K minuscula tambien es valida
        assertTrue(Validador.esRutValido("10.000.004-0"))
        assertFalse(Validador.esRutValido("12.345.678-9")) // digito incorrecto
        assertFalse(Validador.esRutValido("123-4"))        // muy corto
        assertFalse(Validador.esRutValido("12.345.67A-5")) // letras en el cuerpo
        assertFalse(Validador.esRutValido(""))
    }
}
