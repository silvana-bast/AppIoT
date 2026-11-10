package com.aplicacion.appiot.ui.menu

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aplicacion.appiot.R
import com.aplicacion.appiot.databinding.ActivityMainBinding
import com.aplicacion.appiot.ui.desarrollador.DesarrolladorActivity
import com.aplicacion.appiot.ui.sensores.SensoresActivity
import com.aplicacion.appiot.ui.usuarios.GestionUsuariosActivity
import com.aplicacion.appiot.util.aplicarInsets
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 6.- MENÚ PRINCIPAL: fecha/hora en vivo y tres opciones con icono y texto:
 * CRUD de Usuarios, Ver datos de sensores y Datos del desarrollador.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val formato = SimpleDateFormat("dd-MM-yyyy, HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()

        binding.opcionCrud.setOnClickListener { abrir(GestionUsuariosActivity::class.java) }
        binding.opcionSensores.setOnClickListener { abrir(SensoresActivity::class.java) }
        binding.opcionDesarrollador.setOnClickListener { abrir(DesarrolladorActivity::class.java) }

        binding.opcionCrud.contentDescription = getString(R.string.menu_crud_usuario)
        binding.opcionSensores.contentDescription = getString(R.string.menu_datos_sensor)
        binding.opcionDesarrollador.contentDescription = getString(R.string.menu_desarrollador)

        // Reloj: se actualiza cada segundo solo mientras la pantalla está visible.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    binding.tvFechaHora.text = getString(R.string.menu_fecha_hora, formato.format(Date()))
                    delay(1_000L - System.currentTimeMillis() % 1_000L)
                }
            }
        }
    }

    private fun abrir(destino: Class<*>) = startActivity(Intent(this, destino))
}
