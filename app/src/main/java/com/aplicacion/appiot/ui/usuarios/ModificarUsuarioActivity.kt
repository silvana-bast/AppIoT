package com.aplicacion.appiot.ui.usuarios

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityModificarUsuarioBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.Validador
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.enfocarError
import com.aplicacion.appiot.util.ocultarTeclado
import com.aplicacion.appiot.util.texto

/**
 * 10.- MODIFICAR Y ELIMINAR: edita Nombres, Apellidos, RUT y Email con acciones Guardar (Modificar)
 * y Eliminar. Valida obligatorios, solo letras/espacios en nombres y formato/unicidad del email.
 * Si no hubo cambios respecto de los datos guardados, advierte y no actualiza nada.
 * Éxito, error y confirmación de eliminación se muestran con SweetAlert.
 */
class ModificarUsuarioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityModificarUsuarioBinding
    private lateinit var repositorio: UsuarioRepository
    private lateinit var usuario: Usuario

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityModificarUsuarioBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()
        repositorio = UsuarioRepository(this)

        val id = intent.getLongExtra(Constantes.EXTRA_ID_USUARIO, -1L)
        val encontrado = repositorio.buscarPorId(id)
        if (encontrado == null) {
            Alertas.error(this, getString(R.string.titulo_error), getString(R.string.usuario_no_encontrado)) { finish() }
            return
        }
        usuario = encontrado
        if (savedInstanceState == null) {
            binding.etNombres.setText(usuario.nombres)
            binding.etApellidos.setText(usuario.apellidos)
            binding.etRut.setText(usuario.rut)
            binding.etEmail.setText(usuario.email)
        }

        binding.btnModificar.setOnClickListener { guardar() }
        binding.btnEliminar.setOnClickListener { confirmarEliminacion() }
    }

    private fun guardar() {
        ocultarTeclado()
        with(binding) {
            ValidacionFormulario.normalizarDatosPersonales(etNombres, etApellidos, etRut, etEmail)
            val valido = ValidacionFormulario.obligatorios(
                this@ModificarUsuarioActivity,
                etNombres to getString(R.string.campo_nombres),
                etApellidos to getString(R.string.campo_apellidos),
                etRut to getString(R.string.campo_rut),
                etEmail to getString(R.string.campo_email)
            ) &&
                ValidacionFormulario.soloLetras(this@ModificarUsuarioActivity, etNombres, getString(R.string.campo_nombres)) &&
                ValidacionFormulario.soloLetras(this@ModificarUsuarioActivity, etApellidos, getString(R.string.campo_apellidos)) &&
                ValidacionFormulario.rut(this@ModificarUsuarioActivity, etRut) &&
                rutDisponible() &&
                ValidacionFormulario.email(this@ModificarUsuarioActivity, etEmail) &&
                emailDisponible()
            if (!valido) return

            // Sin modificaciones: se advierte y NO se ejecuta ninguna actualización.
            if (!hayCambios()) {
                Alertas.advertencia(
                    this@ModificarUsuarioActivity,
                    getString(R.string.titulo_sin_cambios),
                    getString(R.string.msg_sin_cambios)
                )
                return
            }

            val ok = repositorio.actualizarDatos(usuario.id, etNombres.texto, etApellidos.texto, etRut.texto, etEmail.texto)
            if (!ok) {
                Alertas.error(this@ModificarUsuarioActivity, getString(R.string.titulo_error), getString(R.string.usuario_no_encontrado)) { finish() }
                return
            }
            Alertas.exito(this@ModificarUsuarioActivity, getString(R.string.titulo_exito), getString(R.string.modificar_exito)) { finish() }
        }
    }

    /** Compara el formulario (ya normalizado) con los datos guardados, también normalizados. */
    private fun hayCambios(): Boolean = with(binding) {
        etNombres.texto != Validador.formatearNombre(usuario.nombres) ||
            etApellidos.texto != Validador.formatearNombre(usuario.apellidos) ||
            etRut.texto != Validador.normalizarRut(usuario.rut) ||
            etEmail.texto != Validador.normalizarEmail(usuario.email)
    }

    private fun rutDisponible(): Boolean {
        if (!repositorio.existeRut(binding.etRut.texto, excluirId = usuario.id)) return true
        val msg = getString(R.string.msg_rut_duplicado)
        Alertas.error(this, getString(R.string.titulo_error), msg) { binding.etRut.enfocarError(msg) }
        return false
    }

    private fun emailDisponible(): Boolean {
        if (!repositorio.existeEmail(binding.etEmail.texto, excluirId = usuario.id)) return true
        val msg = getString(R.string.msg_email_duplicado)
        Alertas.error(this, getString(R.string.titulo_error), msg) { binding.etEmail.enfocarError(msg) }
        return false
    }

    private fun confirmarEliminacion() {
        Alertas.confirmar(
            this,
            getString(R.string.eliminar_confirmar_titulo),
            getString(R.string.eliminar_confirmar_msg, usuario.nombreCompleto),
            getString(R.string.eliminar_si)
        ) {
            if (repositorio.eliminar(usuario.id)) {
                Alertas.exito(this, getString(R.string.titulo_exito), getString(R.string.eliminar_exito)) { finish() }
            } else {
                Alertas.error(this, getString(R.string.titulo_error), getString(R.string.usuario_no_encontrado)) { finish() }
            }
        }
    }
}
