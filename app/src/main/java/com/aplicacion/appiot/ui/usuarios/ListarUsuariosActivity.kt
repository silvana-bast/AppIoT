package com.aplicacion.appiot.ui.usuarios

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityListarUsuariosBinding
import com.aplicacion.appiot.sync.Conectividad
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.Validador
import com.aplicacion.appiot.util.aplicarInsets
import com.aplicacion.appiot.util.mostrarEstadoConexion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 9.- LISTAR USUARIOS: tabla con Nombre y Apellidos (+ email) y buscador que filtra por nombres o
 * apellidos sin distinguir mayúsculas ni acentos. Al tocar una fila se abre Modificar (pantalla 10).
 *
 * Con internet la lista viene de la API (listar.php) y refresca la copia SQLite; sin internet se
 * muestra la copia SQLite. Los usuarios con cambios sin sincronizar se marcan en la fila, y la
 * lista se recarga sola cuando termina una sincronización.
 */
class ListarUsuariosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListarUsuariosBinding
    private lateinit var repositorio: UsuarioRepository
    private val adaptador = UsuarioAdapter { abrirModificar(it) }
    private var todos: List<Usuario> = emptyList()
    private var carga: Job? = null
    private var errorCarga = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityListarUsuariosBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()
        repositorio = UsuarioRepository(this)

        binding.rvUsuarios.layoutManager = LinearLayoutManager(this)
        binding.rvUsuarios.adapter = adaptador
        binding.etBuscar.doAfterTextChanged { filtrar() }

        // Banner de conexión; al terminar una sincronización la lista se recarga sola.
        mostrarEstadoConexion(binding.banner.root) { cargar() }
    }

    /** Se recarga al volver de Modificar/Eliminar para reflejar los cambios. */
    override fun onResume() {
        super.onResume()
        cargar()
    }

    private fun cargar() {
        carga?.cancel()
        if (todos.isEmpty()) {
            binding.tvVacio.isVisible = true
            binding.tvVacio.setText(if (Conectividad.enLinea) R.string.listar_cargando else R.string.listar_cargando_local)
        }
        carga = lifecycleScope.launch {
            try {
                val resultado = repositorio.listar()
                todos = resultado.usuarios
                errorCarga = resultado.errorServidor != null && todos.isEmpty()
                resultado.errorServidor?.let {
                    Alertas.error(
                        this@ListarUsuariosActivity,
                        getString(R.string.listar_error_carga),
                        getString(R.string.listar_error_servidor, it)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorCarga = todos.isEmpty()
                Alertas.error(this@ListarUsuariosActivity, getString(R.string.listar_error_carga), e.message)
            }
            filtrar()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun filtrar() {
        val consulta = Validador.normalizar(binding.etBuscar.text?.toString().orEmpty())
        val resultado = if (consulta.isEmpty()) todos else todos.filter {
            Validador.normalizar(it.nombres).contains(consulta) ||
                Validador.normalizar(it.apellidos).contains(consulta) ||
                Validador.normalizar(it.nombreCompleto).contains(consulta)
        }
        // La numeración depende de la posición, por eso se fuerza el redibujado completo.
        adaptador.submitList(resultado) { adaptador.notifyDataSetChanged() }
        binding.tvVacio.isVisible = resultado.isEmpty()
        binding.tvVacio.setText(
            when {
                todos.isEmpty() && errorCarga -> R.string.listar_error_carga
                todos.isEmpty() -> R.string.listar_vacio
                else -> R.string.listar_sin_resultados
            }
        )
    }

    /** Envía los datos de la fila a Modificar (incluido el uuid, que funciona también sin conexión). */
    private fun abrirModificar(usuario: Usuario) {
        startActivity(
            Intent(this, ModificarUsuarioActivity::class.java)
                .putExtra(Constantes.EXTRA_ID_USUARIO, usuario.id)
                .putExtra(Constantes.EXTRA_UUID, usuario.uuid)
                .putExtra(Constantes.EXTRA_NOMBRES, usuario.nombres)
                .putExtra(Constantes.EXTRA_APELLIDOS, usuario.apellidos)
                .putExtra(Constantes.EXTRA_RUT, usuario.rut)
                .putExtra(Constantes.EXTRA_EMAIL, usuario.email)
                .putExtra(Constantes.EXTRA_PENDIENTE, usuario.pendiente)
        )
    }
}
