package com.aplicacion.appiot.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.Destino
import com.aplicacion.appiot.data.ErrorApi
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityRegistroBinding
import com.aplicacion.appiot.sync.Conectividad
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.enfocarError
import com.aplicacion.appiot.util.ocultarTeclado
import com.aplicacion.appiot.util.texto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 5.- REGISTRAR USUARIO (desde Login) y 8.- REGISTRO DE USUARIO (desde Gestión de usuarios).
 * Es la misma pantalla para no duplicar Activities, pero con dos flujos de navegación:
 * - Registro público (desde Login): requiere internet y tras registrar redirige al Login sin
 *   iniciar sesión.
 * - Desde una sesión iniciada ([Constantes.EXTRA_DESDE_SESION]): confirma y vuelve a la
 *   pantalla anterior. Sin internet se guarda en modo local (SQLite + pendientes).
 * Normaliza nombres/apellidos/email y valida vacíos, solo letras en nombres, formato/dígito
 * verificador del RUT, formato del email, contraseña robusta y confirmación idéntica.
 * La unicidad del correo y del RUT la comprueba el servidor (409) y su mensaje se muestra con SweetAlert.
 */
class RegistroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistroBinding
    private lateinit var repositorio: UsuarioRepository
    private val desdeSesion: Boolean get() = intent.getBooleanExtra(Constantes.EXTRA_DESDE_SESION, false)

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
            ValidacionFormulario.normalizarDatosPersonales(etNombres, etApellidos, etRut, etEmail)
            val valido = ValidacionFormulario.obligatorios(
                this@RegistroActivity,
                etNombres to getString(R.string.campo_nombres),
                etApellidos to getString(R.string.campo_apellidos),
                etRut to getString(R.string.campo_rut),
                etEmail to getString(R.string.campo_email),
                etClave to getString(R.string.campo_clave),
                etRepetirClave to getString(R.string.campo_repetir_clave)
            ) &&
                ValidacionFormulario.soloLetras(this@RegistroActivity, etNombres, getString(R.string.campo_nombres)) &&
                ValidacionFormulario.soloLetras(this@RegistroActivity, etApellidos, getString(R.string.campo_apellidos)) &&
                ValidacionFormulario.rut(this@RegistroActivity, etRut) &&
                ValidacionFormulario.email(this@RegistroActivity, etEmail) &&
                ValidacionFormulario.claveRobusta(this@RegistroActivity, etClave) &&
                ValidacionFormulario.coinciden(this@RegistroActivity, etClave, etRepetirClave)
            if (!valido) return

            // El registro público (antes de iniciar sesión) necesita internet.
            if (!desdeSesion && !Conectividad.enLinea) {
                Alertas.advertencia(
                    this@RegistroActivity,
                    getString(R.string.titulo_sin_conexion),
                    getString(R.string.registro_sin_conexion)
                )
                return
            }

            btnRegistrar.isEnabled = false
            lifecycleScope.launch {
                val destino = try {
                    repositorio.registrar(
                        etNombres.texto, etApellidos.texto, etRut.texto, etEmail.texto, etClave.text.toString(),
                        permitirLocal = desdeSesion
                    )
                } catch (e: CancellationException) {
                    throw e // La pantalla se cerró: no es un error de registro.
                } catch (e: Exception) {
                    btnRegistrar.isEnabled = true
                    mostrarError(e)
                    return@launch
                }
                when {
                    destino == Destino.LOCAL -> Alertas.exito(
                        this@RegistroActivity,
                        getString(R.string.titulo_guardado_local),
                        getString(R.string.registro_exito_local)
                    ) { finish() }
                    desdeSesion -> Alertas.exito(
                        this@RegistroActivity,
                        getString(R.string.titulo_exito),
                        getString(R.string.registro_exito_sesion)
                    ) { finish() }
                    else -> Alertas.exito(
                        this@RegistroActivity,
                        getString(R.string.titulo_exito),
                        getString(R.string.registro_exito)
                    ) { irALogin() }
                }
            }
        }
    }

    /**
     * Muestra el motivo que devolvió el servidor. En un 409 lleva el foco al campo duplicado:
     * "Ya existe un usuario registrado con ese correo." o "...con ese RUT.".
     */
    private fun mostrarError(e: Exception) {
        val mensaje = e.message
        val campo = when {
            (e as? ErrorApi)?.codigo != 409 -> null
            mensaje == getString(R.string.msg_rut_duplicado) || mensaje?.contains("RUT") == true -> binding.etRut
            else -> binding.etEmail
        }
        Alertas.error(this, getString(R.string.titulo_error), mensaje) { campo?.enfocarError(mensaje) }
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
