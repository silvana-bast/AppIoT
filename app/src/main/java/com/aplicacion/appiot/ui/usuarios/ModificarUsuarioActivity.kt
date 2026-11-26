package com.aplicacion.appiot.ui.usuarios

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.Destino
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityModificarUsuarioBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.ValidacionFormulario
import com.aplicacion.appiot.util.Validador
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.ocultarTeclado
import com.aplicacion.appiot.util.texto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 10.- MODIFICAR Y ELIMINAR: edita Nombres, Apellidos, RUT y Email con acciones Guardar (Modificar)
 * y Eliminar, sobre MySQL (AWS) mediante las API actualizar.php y eliminar.php. Sin internet el
 * cambio se guarda en SQLite + pendientes y se sincroniza automáticamente al volver la conexión.
 * Valida obligatorios, solo letras/espacios en nombres y formato del email; el servidor comprueba
 * que el correo y el RUT no pertenezcan a otro usuario e informa el motivo.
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

        // Los datos llegan desde la lista (servidor o copia local). Un usuario creado sin conexión
        // aún no tiene id del servidor (id = 0): se identifica por su uuid.
        val id = intent.getLongExtra(Constantes.EXTRA_ID_USUARIO, 0L)
        val uuid = intent.getStringExtra(Constantes.EXTRA_UUID)
        val nombres = intent.getStringExtra(Constantes.EXTRA_NOMBRES)
        val apellidos = intent.getStringExtra(Constantes.EXTRA_APELLIDOS)
        val email = intent.getStringExtra(Constantes.EXTRA_EMAIL)
        if (uuid.isNullOrBlank() || nombres == null || apellidos == null || email == null) {
            Alertas.error(this, getString(R.string.titulo_error), getString(R.string.usuario_no_encontrado)) { finish() }
            return
        }
        usuario = Usuario(
            id = id,
            uuid = uuid,
            nombres = nombres,
            apellidos = apellidos,
            rut = intent.getStringExtra(Constantes.EXTRA_RUT).orEmpty(),
            email = email,
            pendiente = intent.getBooleanExtra(Constantes.EXTRA_PENDIENTE, false)
        )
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
                ValidacionFormulario.email(this@ModificarUsuarioActivity, etEmail)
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

            val nombres = etNombres.texto
            val apellidos = etApellidos.texto
            val rut = etRut.texto
            val email = etEmail.texto
            ejecutar(getString(R.string.progreso_guardando), {
                repositorio.actualizar(usuario, nombres, apellidos, rut, email)
            }) { destino ->
                if (destino == Destino.LOCAL) {
                    Alertas.exito(this@ModificarUsuarioActivity, getString(R.string.titulo_guardado_local), getString(R.string.modificar_exito_local)) { finish() }
                } else {
                    Alertas.exito(this@ModificarUsuarioActivity, getString(R.string.titulo_exito), getString(R.string.modificar_exito)) { finish() }
                }
            }
        }
    }

    /** Compara el formulario (ya normalizado) con los datos guardados, también normalizados. */
    private fun hayCambios(): Boolean = with(binding) {
        etNombres.texto != Validador.formatearNombre(usuario.nombres) ||
            etApellidos.texto != Validador.formatearNombre(usuario.apellidos) ||
            etRut.texto != Validador.normalizarRut(usuario.rut) ||
            etEmail.texto != Validador.normalizarEmail(usuario.email)
    }

    private fun confirmarEliminacion() {
        Alertas.confirmar(
            this,
            getString(R.string.eliminar_confirmar_titulo),
            getString(R.string.eliminar_confirmar_msg, usuario.nombreCompleto),
            getString(R.string.eliminar_si)
        ) {
            ejecutar(getString(R.string.progreso_eliminando), { repositorio.eliminar(usuario) }) { destino ->
                if (destino == Destino.LOCAL) {
                    Alertas.exito(this, getString(R.string.titulo_guardado_local), getString(R.string.eliminar_exito_local)) { finish() }
                } else {
                    Alertas.exito(this, getString(R.string.titulo_exito), getString(R.string.eliminar_exito)) { finish() }
                }
            }
        }
    }

    /**
     * Ejecuta una operación contra el servidor bloqueando los botones y mostrando un progreso.
     * Si falla, informa el motivo que devolvió la API (por ejemplo, correo ya registrado).
     */
    private fun ejecutar(mensaje: String, operacion: suspend () -> Destino, alTerminar: (Destino) -> Unit) {
        binding.btnModificar.isEnabled = false
        binding.btnEliminar.isEnabled = false
        val progreso = Alertas.progreso(this, mensaje)
        lifecycleScope.launch {
            try {
                val destino = operacion()
                progreso?.dismissWithAnimation()
                alTerminar(destino)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                progreso?.dismissWithAnimation()
                binding.btnModificar.isEnabled = true
                binding.btnEliminar.isEnabled = true
                Alertas.error(this@ModificarUsuarioActivity, getString(R.string.titulo_error), e.message)
            }
        }
    }
}
