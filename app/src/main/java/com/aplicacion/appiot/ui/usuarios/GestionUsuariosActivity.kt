package com.aplicacion.appiot.ui.usuarios

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.aplicacion.appiot.databinding.ActivityGestionUsuariosBinding
import com.aplicacion.appiot.ui.auth.RegistroActivity
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.mostrarEstadoConexion

/**
 * 7.- MENÚ GESTIÓN DE USUARIO: "Ingresar usuario" abre el formulario de registro (pantalla 8)
 * y "Listar usuarios" muestra la tabla de usuarios (pantalla 9).
 */
class GestionUsuariosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGestionUsuariosBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGestionUsuariosBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()

        binding.btnIngresarUsuarios.setOnClickListener {
            // Flujo con sesión iniciada: al terminar vuelve aquí, sin pasar por el Login.
            startActivity(
                Intent(this, RegistroActivity::class.java).putExtra(Constantes.EXTRA_DESDE_SESION, true)
            )
        }
        binding.btnListarUsuarios.setOnClickListener {
            startActivity(Intent(this, ListarUsuariosActivity::class.java))
        }

        // Banner de conexión y de cambios pendientes de sincronizar.
        mostrarEstadoConexion(binding.banner.root)
    }
}
