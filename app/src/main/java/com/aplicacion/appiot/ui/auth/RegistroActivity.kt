package com.aplicacion.appiot.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityRegistroBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.enfocarError
import com.aplicacion.appiot.util.ocultarTeclado
import com.aplicacion.appiot.util.texto
import kotlinx.coroutines.launch

/**
 * 5.- REGISTRAR USUARIO (desde Login) y 8.- REGISTRO DE USUARIO (desde Gestión de usuarios).
 * Es la misma pantalla para no duplicar Activities. Valida vacíos, solo letras en nombres,
 * formato y unicidad del email, contraseña robusta y confirmación idéntica. Tras registrar,
 * persiste y redirige al Login sin iniciar sesión automáticamente.
 */
class RegistroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistroBinding
    private lateinit var repositorio: UsuarioRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegistroBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()
        repositorio = UsuarioRepository(this)

        binding.btnRegistrar.setOnClickListener { registrar() }
    }

    private fun registrar() {
        ocultarTeclado()
        with(binding) {
            val valido = ValidacionFormulario.obligatorios(
                this@RegistroActivity,
                etNombres to getString(R.string.campo_nombres),
                etApellidos to getString(R.string.campo_apellidos),
                etEmail to getString(R.string.campo_email),
                etClave to getString(R.string.campo_clave),
                etRepetirClave to getString(R.string.campo_repetir_clave)
            ) &&
                ValidacionFormulario.soloLetras(this@RegistroActivity, etNombres, getString(R.string.campo_nombres)) &&
                ValidacionFormulario.soloLetras(this@RegistroActivity, etApellidos, getString(R.string.campo_apellidos)) &&
                ValidacionFormulario.email(this@RegistroActivity, etEmail) &&
                emailDisponible() &&
                ValidacionFormulario.claveRobusta(this@RegistroActivity, etClave) &&
                ValidacionFormulario.coinciden(this@RegistroActivity, etClave, etRepetirClave)
            if (!valido) return

            btnRegistrar.isEnabled = false
            lifecycleScope.launch {
                repositorio.registrar(
                    etNombres.texto, etApellidos.texto, etEmail.texto, etClave.text.toString()
                )
                Alertas.exito(
                    this@RegistroActivity,
                    getString(R.string.titulo_exito),
                    getString(R.string.registro_exito)
                ) { irALogin() }
            }
        }
    }

    private fun emailDisponible(): Boolean {
        if (!repositorio.existeEmail(binding.etEmail.texto)) return true
        val msg = getString(R.string.msg_email_duplicado)
        Alertas.error(this, getString(R.string.titulo_error), msg) { binding.etEmail.enfocarError(msg) }
        return false
    }

    /** Vuelve al Login cerrando cualquier sesión/pantalla previa (no hay inicio automático). */
    private fun irALogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
