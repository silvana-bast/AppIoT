package com.aplicacion.appiot.ui.menu

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.aplicacion.appiot.R
import com.aplicacion.appiot.databinding.ActivityMainBinding
import com.aplicacion.appiot.ui.desarrollador.DesarrolladorActivity
import com.aplicacion.appiot.ui.sensores.SensoresActivity
import com.aplicacion.appiot.ui.usuarios.GestionUsuariosActivity
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.iniciarReloj
import com.aplicacion.appiot.util.mostrarEstadoConexion

/**
 * 6.- MENÚ PRINCIPAL: saludo personalizado, fecha/hora en vivo y tres opciones con icono y texto:
 * CRUD de Usuarios, Ver datos de sensores y Datos del desarrollador.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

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

        mostrarBienvenida()

        // Banner "Sin conexión – trabajando en modo local" / cambios pendientes de sincronizar.
        mostrarEstadoConexion(binding.banner.root)

        // Reloj: se actualiza cada segundo solo mientras la pantalla está visible.
        iniciarReloj { binding.tvFechaHora.text = getString(R.string.menu_fecha_hora, it) }
    }

    /** Saludo con el nombre real del usuario autenticado (llega desde el Login, que lo obtiene de AWS). */
    private fun mostrarBienvenida() {
        val nombre = listOfNotNull(
            intent.getStringExtra(Constantes.EXTRA_NOMBRES),
            intent.getStringExtra(Constantes.EXTRA_APELLIDOS)
        ).joinToString(" ").trim()
        binding.tvBienvenida.isVisible = nombre.isNotEmpty()
        if (nombre.isNotEmpty()) {
            binding.tvBienvenida.text = getString(R.string.menu_bienvenida, nombre)
        }
    }

    private fun abrir(destino: Class<*>) = startActivity(Intent(this, destino))
}
