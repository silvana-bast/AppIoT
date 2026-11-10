package com.aplicacion.appiot.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityCrearContrasenaBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.ocultarTeclado
import kotlinx.coroutines.launch

/**
 * 4.- CREAR CONTRASEÑA: doble ingreso, valida que coincidan y la robustez
 * (≥8 caracteres, 1 mayúscula, 1 minúscula, 1 número y 1 carácter especial).
 */
class CrearContrasenaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCrearContrasenaBinding
    private lateinit var email: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Solo se llega aquí tras validar el código en RecuperarActivity.
        email = intent.getStringExtra(Constantes.EXTRA_EMAIL) ?: run { finish(); return }
        enableEdgeToEdge()
        binding = ActivityCrearContrasenaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()

        binding.btnCrear.setOnClickListener { crear() }
    }

    private fun crear() {
        ocultarTeclado()
        with(binding) {
            val valido = ValidacionFormulario.obligatorios(
                this@CrearContrasenaActivity,
                etClave to getString(R.string.campo_clave),
                etRepetirClave to getString(R.string.campo_repetir_clave)
            ) &&
                ValidacionFormulario.claveRobusta(this@CrearContrasenaActivity, etClave) &&
                ValidacionFormulario.coinciden(this@CrearContrasenaActivity, etClave, etRepetirClave)
            if (!valido) return

            btnCrear.isEnabled = false
            val clave = etClave.text.toString()
            lifecycleScope.launch {
                val ok = UsuarioRepository(this@CrearContrasenaActivity).cambiarClave(email, clave)
                btnCrear.isEnabled = true
                if (!ok) {
                    Alertas.error(
                        this@CrearContrasenaActivity,
                        getString(R.string.titulo_error),
                        getString(R.string.recuperar_email_no_registrado)
                    )
                    return@launch
                }
                Alertas.exito(
                    this@CrearContrasenaActivity,
                    getString(R.string.titulo_exito),
                    getString(R.string.crear_exito)
                ) {
                    startActivity(
                        Intent(this@CrearContrasenaActivity, LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    )
                    finish()
                }
            }
        }
    }
}
