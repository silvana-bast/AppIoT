package com.aplicacion.appiot.util

import android.content.res.ColorStateList
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.sync.Conectividad
import com.aplicacion.appiot.sync.ResultadoSync
import com.aplicacion.appiot.sync.Sincronizador
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Banner de estado (Menú, Gestión y Listar usuarios):
 * - "Sin conexión – trabajando en modo local"
 * - "N cambios pendientes de sincronizar" / "Sincronizando…"
 * Además muestra el SweetAlert "Sincronización completada" y ejecuta [alTerminarSincronizacion]
 * (por ejemplo, recargar la lista) cada vez que termina una sincronización.
 */
fun AppCompatActivity.mostrarEstadoConexion(
    banner: TextView,
    alTerminarSincronizacion: (() -> Unit)? = null
) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                combine(
                    Conectividad.estado,
                    Sincronizador.pendientes,
                    Sincronizador.sincronizando
                ) { estado, pendientes, sincronizando -> Triple(estado.enLinea, pendientes, sincronizando) }
                    .collect { (enLinea, pendientes, sincronizando) ->
                        pintarBanner(banner, enLinea, pendientes, sincronizando)
                    }
            }
            launch {
                Sincronizador.resultados.collect { resultado ->
                    informarResultado(resultado, alTerminarSincronizacion)
                    alTerminarSincronizacion?.invoke()
                }
            }
        }
    }
}

private fun AppCompatActivity.pintarBanner(banner: TextView, enLinea: Boolean, pendientes: Int, sincronizando: Boolean) {
    val textoPendientes = resources.getQuantityString(R.plurals.banner_pendientes, pendientes, pendientes)
    val (texto, fondo, color) = when {
        !enLinea -> Triple(
            if (pendientes > 0) getString(R.string.banner_sin_conexion) + "\n" + textoPendientes
            else getString(R.string.banner_sin_conexion),
            R.color.texto_principal, R.color.white
        )
        sincronizando -> Triple(
            resources.getQuantityString(R.plurals.banner_sincronizando, pendientes, pendientes),
            R.color.azul_principal, R.color.white
        )
        pendientes > 0 -> Triple(textoPendientes, R.color.celeste_claro, R.color.texto_principal)
        else -> Triple(null, R.color.azul_principal, R.color.white)
    }
    banner.isVisible = texto != null
    banner.text = texto
    banner.contentDescription = texto
    ViewCompat.setBackgroundTintList(banner, ColorStateList.valueOf(ContextCompat.getColor(this, fondo)))
    banner.setTextColor(ContextCompat.getColor(this, color))
}

private fun AppCompatActivity.informarResultado(resultado: ResultadoSync, alDescartar: (() -> Unit)?) {
    when {
        resultado.rechazos.isNotEmpty() -> Alertas.confirmar(
            this,
            getString(R.string.sync_rechazos_titulo),
            getString(R.string.sync_rechazos_msg, resultado.rechazos.joinToString("\n• ", prefix = "• ")),
            getString(R.string.sync_descartar)
        ) {
            lifecycleScope.launch {
                UsuarioRepository(this@informarResultado).descartarRechazados()
                alDescartar?.invoke()
            }
        }
        resultado.interrumpida && resultado.confirmados > 0 -> Alertas.advertencia(
            this,
            getString(R.string.sync_interrumpida_titulo),
            getString(R.string.sync_interrumpida_msg_parcial, resultado.confirmados)
        )
        resultado.confirmados > 0 -> Alertas.exito(
            this,
            getString(R.string.sync_completada_titulo),
            resources.getQuantityString(R.plurals.sync_completada_msg, resultado.confirmados, resultado.confirmados)
        )
    }
}
