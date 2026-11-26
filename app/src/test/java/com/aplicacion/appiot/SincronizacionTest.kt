package com.aplicacion.appiot

import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.local.Decision
import com.aplicacion.appiot.data.local.PoliticaSincronizacion
import com.aplicacion.appiot.data.local.TipoOperacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas del modo sin conexión: cuándo se borra, conserva o reintenta un pendiente. */
class SincronizacionTest {

    @Test
    fun exito_del_servidor_confirma_cualquier_operacion() {
        TipoOperacion.entries.forEach {
            assertEquals(Decision.CONFIRMADO, PoliticaSincronizacion.decidir(it, true, 200))
        }
    }

    @Test
    fun delete_con_404_se_confirma_porque_el_usuario_ya_no_existe() {
        assertEquals(Decision.CONFIRMADO, PoliticaSincronizacion.decidir(TipoOperacion.DELETE, false, 404))
    }

    @Test
    fun update_con_404_no_se_borra() {
        assertEquals(Decision.RECHAZADO, PoliticaSincronizacion.decidir(TipoOperacion.UPDATE, false, 404))
    }

    @Test
    fun sin_respuesta_o_error_del_servidor_se_reintenta() {
        assertEquals(Decision.REINTENTAR, PoliticaSincronizacion.decidir(TipoOperacion.INSERT, false, null))
        assertEquals(Decision.REINTENTAR, PoliticaSincronizacion.decidir(TipoOperacion.UPDATE, false, 500))
        assertEquals(Decision.REINTENTAR, PoliticaSincronizacion.decidir(TipoOperacion.DELETE, false, 503))
    }

    @Test
    fun duplicado_409_se_conserva_como_rechazado() {
        assertEquals(Decision.RECHAZADO, PoliticaSincronizacion.decidir(TipoOperacion.INSERT, false, 409))
    }

    @Test
    fun uuid_local_para_usuarios_antiguos_sin_uuid() {
        assertEquals("srv-7", Usuario.uuidLocal(7, null))
        assertEquals("srv-7", Usuario.uuidLocal(7, " "))
        assertEquals("abc", Usuario.uuidLocal(7, "ABC"))
        assertFalse(Usuario(7, "srv-7", "A", "B", "", "a@b.cl").tieneUuidServidor)
        assertTrue(Usuario(7, "0b6f0c1e-1d2a-4c3b-9e8f-123456789abc", "A", "B", "", "a@b.cl").tieneUuidServidor)
    }
}
