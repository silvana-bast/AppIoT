package com.aplicacion.appiot.ui.menu

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityMainBinding
import com.aplicacion.appiot.ui.desarrollador.DesarrolladorActivity
import com.aplicacion.appiot.ui.sensores.SensoresActivity
import com.aplicacion.appiot.ui.usuarios.GestionUsuariosActivity
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.iniciarReloj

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

        // Reloj: se actualiza cada segundo solo mientras la pantalla está visible.
        iniciarReloj { binding.tvFechaHora.text = getString(R.string.menu_fecha_hora, it) }
    }

    /** Saludo con el nombre real del usuario autenticado (llega desde el Login). */
    private fun mostrarBienvenida() {
        val id = intent.getLongExtra(Constantes.EXTRA_ID_USUARIO, -1L)
        val usuario = if (id > 0) UsuarioRepository(this).buscarPorId(id) else null
        binding.tvBienvenida.isVisible = usuario != null
        if (usuario != null) {
            binding.tvBienvenida.text = getString(R.string.menu_bienvenida, usuario.nombreCompleto.trim())
        }
    }

    private fun abrir(destino: Class<*>) = startActivity(Intent(this, destino))
}
