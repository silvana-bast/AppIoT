package com.aplicacion.appiot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.ErrorApi
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityLoginBinding
import com.aplicacion.appiot.sync.Conectividad
import com.aplicacion.appiot.ui.menu.MainActivity
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.ocultarTeclado
import com.aplicacion.appiot.util.texto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 2.- LOGIN: Usuario/Email + Contraseña, con Ingresar, Registrarse y Recuperar contraseña.
 * Valida campos en blanco, formato de email y contraseña robusta, bloquea el botón durante
 * el envío y muestra todos los mensajes con SweetAlert.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var repositorio: UsuarioRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()
        repositorio = UsuarioRepository(this)

        binding.btnIngresar.setOnClickListener { intentarIngreso() }
        binding.etClave.setOnEditorActionListener { _, accion, _ ->
            if (accion == EditorInfo.IME_ACTION_DONE) { intentarIngreso(); true } else false
        }
        binding.tvRegistrarme.setOnClickListener {
            startActivity(Intent(this, RegistroActivity::class.java))
        }
        binding.tvOlvideContrasena.setOnClickListener {
            startActivity(Intent(this, RecuperarActivity::class.java))
        }
    }

    private fun intentarIngreso() {
        if (!binding.btnIngresar.isEnabled) return
        ocultarTeclado()
        val etUsuario = binding.etUsuario
        val etClave = binding.etClave

        val valido = ValidacionFormulario.obligatorios(
            this,
            etUsuario to getString(R.string.campo_usuario),
            etClave to getString(R.string.campo_clave)
        ) && ValidacionFormulario.email(this, etUsuario) &&
            ValidacionFormulario.claveRobusta(this, etClave)
        if (!valido) return

        // Las credenciales se validan en el servidor: sin internet no se puede iniciar sesión.
        // (El modo local funciona después de iniciar sesión.)
        if (!Conectividad.enLinea) {
            Alertas.advertencia(this, getString(R.string.titulo_sin_conexion), getString(R.string.login_sin_conexion))
            return
        }

        val email = etUsuario.texto
        val clave = etClave.text.toString()

        // Se valida contra MySQL (AWS): el botón queda bloqueado mientras responde el servidor.
        binding.btnIngresar.isEnabled = false
        val progreso = Alertas.progreso(this, getString(R.string.login_validando))
        lifecycleScope.launch {
            val usuario = try {
                repositorio.autenticar(email, clave)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Cuenta bloqueada (recuperación en curso), sin conexión o error del servidor.
                progreso?.dismissWithAnimation()
                binding.btnIngresar.isEnabled = true
                val bloqueada = (e as? ErrorApi)?.codigo == 403
                Alertas.error(
                    this@LoginActivity,
                    getString(if (bloqueada) R.string.titulo_acceso_denegado else R.string.titulo_error),
                    e.message
                )
                return@launch
            }
            progreso?.dismissWithAnimation()
            binding.btnIngresar.isEnabled = true
            if (usuario == null) {
                binding.etClave.text?.clear()
                Alertas.error(
                    this@LoginActivity,
                    getString(R.string.titulo_acceso_denegado),
                    getString(R.string.login_error_credenciales)
                ) { binding.etClave.requestFocus() }
            } else {
                Alertas.exito(
                    this@LoginActivity,
                    getString(R.string.titulo_exito),
                    getString(R.string.login_exito, usuario.nombres)
                ) {
                    // Solo se llega aquí con credenciales válidas: el menú saluda por su nombre.
                    startActivity(
                        Intent(this@LoginActivity, MainActivity::class.java)
                            .putExtra(Constantes.EXTRA_ID_USUARIO, usuario.id)
                            .putExtra(Constantes.EXTRA_NOMBRES, usuario.nombres)
                            .putExtra(Constantes.EXTRA_APELLIDOS, usuario.apellidos)
                    )
                    finish()
                }
            }
        }
    }
}
