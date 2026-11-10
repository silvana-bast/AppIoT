package com.aplicacion.appiot.ui.sensores

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aplicacion.appiot.BuildConfig
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.LecturaSensores
import com.aplicacion.appiot.data.SensoresApi
import com.aplicacion.appiot.databinding.ActivitySensoresBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.formatearFechaHora
import com.aplicacion.appiot.util.iniciarReloj
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DecimalFormat

/**
 * 11.- DATOS DE SENSORES:
 * 1. Consume la API de sensores (Volley) y muestra humedad y temperatura.
 * 2. La imagen del termómetro cambia automáticamente entre temperatura alta y baja.
 * 3. Ampolleta: alterna imagen encendida/apagada al presionarla.
 * 4. Linterna: alterna imagen encendida/apagada al presionarla.
 * Arriba muestra la fecha/hora en vivo (reloj independiente de la API) y la de la última consulta.
 */
class SensoresActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySensoresBinding
    private var api: SensoresApi? = null
    private var ampolletaEncendida = false
    private var linternaEncendida = false
    private var errorMostrado = false
    private val formatoNumero = DecimalFormat("0.#")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySensoresBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()

        ampolletaEncendida = savedInstanceState?.getBoolean(KEY_AMPOLLETA) ?: false
        linternaEncendida = savedInstanceState?.getBoolean(KEY_LINTERNA) ?: false
        pintarAmpolleta()
        pintarLinterna()

        // Reloj en su propia corrutina: sigue avanzando aunque la API tarde o falle.
        iniciarReloj { binding.tvFechaHora.text = getString(R.string.menu_fecha_hora, it) }

        binding.controlAmpolleta.setOnClickListener {
            ampolletaEncendida = !ampolletaEncendida
            pintarAmpolleta()
        }
        binding.controlLinterna.setOnClickListener {
            linternaEncendida = !linternaEncendida
            pintarLinterna()
        }

        if (BuildConfig.SENSORES_API_URL.isBlank()) {
            Alertas.advertencia(this, getString(R.string.sensores_error_titulo), getString(R.string.sensores_sin_url))
        } else {
            api = SensoresApi(this, BuildConfig.SENSORES_API_URL)
            // Consulta periódica solo mientras la pantalla está visible.
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        consultar()
                        delay(Constantes.INTERVALO_SENSORES_MS)
                    }
                }
            }
        }
    }

    override fun onStop() {
        api?.cancelar()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_AMPOLLETA, ampolletaEncendida)
        outState.putBoolean(KEY_LINTERNA, linternaEncendida)
    }

    private fun consultar() {
        binding.progresoSensores.isVisible = true
        api?.obtener(
            alExito = { lectura ->
                binding.progresoSensores.isVisible = false
                errorMostrado = false
                mostrar(lectura)
            },
            alError = {
                binding.progresoSensores.isVisible = false
                // Se informa una sola vez para no repetir el diálogo en cada reintento.
                if (!errorMostrado) {
                    errorMostrado = true
                    Alertas.error(this, getString(R.string.sensores_error_titulo), getString(R.string.sensores_error_msg))
                }
            }
        )
    }

    private fun mostrar(lectura: LecturaSensores) {
        binding.tvHumedad.text = lectura.humedad
            ?.let { getString(R.string.sensores_valor_humedad, formatoNumero.format(it)) }
            ?: getString(R.string.sensores_sin_dato)

        val temp = lectura.temperatura
        binding.tvTemperatura.text = temp
            ?.let { getString(R.string.sensores_valor_temperatura, formatoNumero.format(it)) }
            ?: getString(R.string.sensores_sin_dato)
        if (temp != null) pintarTemperatura(temp >= Constantes.UMBRAL_TEMPERATURA_ALTA)

        binding.tvActualizado.text = getString(R.string.sensores_actualizado, formatearFechaHora())
    }

    private fun pintarTemperatura(alta: Boolean) {
        val color = ContextCompat.getColor(this, if (alta) R.color.temperatura else R.color.temperatura_baja)
        binding.imgTemperatura.setImageResource(if (alta) R.drawable.ic_temp_alta else R.drawable.ic_temp_baja)
        binding.imgTemperatura.contentDescription = getString(if (alta) R.string.cd_temp_alta else R.string.cd_temp_baja)
        binding.tvTemperatura.setTextColor(color)
        binding.tvEtiquetaTemperatura.setTextColor(color)
    }

    private fun pintarAmpolleta() {
        binding.imgAmpolleta.setImageResource(
            if (ampolletaEncendida) R.drawable.ic_ampolleta_on else R.drawable.ic_ampolleta_off
        )
        binding.tvEstadoAmpolleta.setText(if (ampolletaEncendida) R.string.estado_encendida else R.string.estado_apagada)
        binding.controlAmpolleta.contentDescription =
            getString(if (ampolletaEncendida) R.string.cd_ampolleta_on else R.string.cd_ampolleta_off)
    }

    private fun pintarLinterna() {
        binding.imgLinterna.setImageResource(
            if (linternaEncendida) R.drawable.ic_linterna_on else R.drawable.ic_linterna_off
        )
        binding.tvEstadoLinterna.setText(if (linternaEncendida) R.string.estado_encendida else R.string.estado_apagada)
        binding.controlLinterna.contentDescription =
            getString(if (linternaEncendida) R.string.cd_linterna_on else R.string.cd_linterna_off)
    }

    private companion object {
        const val KEY_AMPOLLETA = "ampolleta"
        const val KEY_LINTERNA = "linterna"
    }
}
