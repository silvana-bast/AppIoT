package com.aplicacion.appiot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityRecuperarBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.enfocarError
import com.aplicacion.appiot.util.ocultarTeclado
import com.aplicacion.appiot.util.texto

/**
 * 3.- RECUPERAR CONTRASEÑA: valida el email (vacío/formato), simula el envío de un código de
 * 5 dígitos (NO envía email) y lo compara con la constante [Constantes.CODIGO_RECUPERACION].
 * El código tiene una vigencia de 60 s; si es correcto abre "Crear contraseña" (pantalla 4).
 */
class RecuperarActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRecuperarBinding
    private lateinit var repositorio: UsuarioRepository
    private lateinit var digitos: List<EditText>
    private var temporizador: CountDownTimer? = null
    private var emailVerificado: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRecuperarBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()
        repositorio = UsuarioRepository(this)

        digitos = with(binding) { listOf(etDigito1, etDigito2, etDigito3, etDigito4, etDigito5) }
        configurarDigitos()
        binding.btnRecuperar.setOnClickListener { solicitarCodigo() }
    }

    override fun onDestroy() {
        temporizador?.cancel()
        super.onDestroy()
    }

    private fun solicitarCodigo() {
        ocultarTeclado()
        val etEmail = binding.etEmail
        val valido = ValidacionFormulario.obligatorios(this, etEmail to getString(R.string.campo_email)) &&
            ValidacionFormulario.email(this, etEmail)
        if (!valido) return

        if (repositorio.buscarPorEmail(etEmail.texto) == null) {
            val msg = getString(R.string.recuperar_email_no_registrado)
            Alertas.error(this, getString(R.string.titulo_error), msg) { etEmail.enfocarError(msg) }
            return
        }

        emailVerificado = etEmail.texto
        binding.etEmail.isEnabled = false
        binding.btnRecuperar.isEnabled = false
        // Los 60 s comienzan cuando el usuario cierra el aviso, no mientras lo lee.
        Alertas.exito(
            this,
            getString(R.string.recuperar_codigo_enviado_titulo),
            getString(R.string.recuperar_codigo_enviado, etEmail.texto)
        ) { mostrarSeccionCodigo() }
    }

    private fun mostrarSeccionCodigo() {
        binding.seccionCodigo.isVisible = true
        digitos.forEach { it.text?.clear(); it.isEnabled = true; it.error = null }
        digitos.first().requestFocus()
        iniciarTemporizador()
    }

    private fun iniciarTemporizador() {
        temporizador?.cancel()
        val total = (Constantes.VIGENCIA_CODIGO_MS / 1_000L).toInt()
        binding.tvTemporizador.text = resources.getQuantityString(R.plurals.recuperar_segundos, total, total)
        temporizador = object : CountDownTimer(Constantes.VIGENCIA_CODIGO_MS, 1_000L) {
            override fun onTick(msRestantes: Long) {
                val segundos = (msRestantes / 1_000L).toInt()
                binding.tvTemporizador.text =
                    resources.getQuantityString(R.plurals.recuperar_segundos, segundos, segundos)
            }

            override fun onFinish() = codigoExpirado()
        }.start()
    }

    private fun codigoExpirado() {
        binding.tvTemporizador.text = getString(R.string.recuperar_codigo_expirado)
        digitos.forEach { it.isEnabled = false }
        binding.etEmail.isEnabled = true
        binding.btnRecuperar.isEnabled = true
        binding.btnRecuperar.text = getString(R.string.btn_reenviar)
        ocultarTeclado()
        Alertas.advertencia(this, getString(R.string.recuperar_codigo_expirado), getString(R.string.recuperar_expirado_msg))
    }

    /** Avance automático entre casillas, retroceso con borrar y validación al completar 5 dígitos. */
    private fun configurarDigitos() {
        digitos.forEachIndexed { i, campo ->
            campo.contentDescription = getString(R.string.cd_digito_codigo, i + 1)
            campo.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1) {
                        if (i < digitos.lastIndex) digitos[i + 1].requestFocus() else validarCodigo()
                    }
                }
            })
            campo.setOnKeyListener { _, keyCode, evento ->
                if (keyCode == KeyEvent.KEYCODE_DEL && evento.action == KeyEvent.ACTION_DOWN &&
                    campo.text.isNullOrEmpty() && i > 0
                ) {
                    digitos[i - 1].apply { text?.clear(); requestFocus() }
                    true
                } else false
            }
        }
    }

    private fun validarCodigo() {
        val codigo = digitos.joinToString("") { it.texto }
        if (codigo.length < Constantes.LARGO_CODIGO) {
            digitos.first { it.texto.isEmpty() }.requestFocus()
            return
        }
        ocultarTeclado()
        if (codigo.toIntOrNull() == Constantes.CODIGO_RECUPERACION) {
            temporizador?.cancel()
            val email = emailVerificado ?: return
            Alertas.exito(this, getString(R.string.titulo_exito), getString(R.string.recuperar_codigo_correcto)) {
                startActivity(
                    Intent(this, CrearContrasenaActivity::class.java)
                        .putExtra(Constantes.EXTRA_EMAIL, email)
                )
                finish()
            }
        } else {
            Alertas.error(
                this,
                getString(R.string.recuperar_codigo_incorrecto_titulo),
                getString(R.string.recuperar_codigo_incorrecto)
            ) {
                digitos.forEach { it.text?.clear() }
                digitos.first().enfocarError(null)
            }
        }
    }
}
