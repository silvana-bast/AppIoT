package com.aplicacion.appiot.ui.usuarios

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.data.UsuarioRepository
import com.aplicacion.appiot.databinding.ActivityListarUsuariosBinding
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.Validador
import com.aplicacion.appiot.util.aplicarInsets

/**
 * 9.- LISTAR USUARIOS: tabla con Nombre y Apellidos (+ email) y buscador que filtra por
 * nombres o apellidos sin distinguir mayúsculas ni acentos. Al tocar una fila se abre
 * la ventana de modificación (pantalla 10).
 */
class ListarUsuariosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListarUsuariosBinding
    private lateinit var repositorio: UsuarioRepository
    private val adaptador = UsuarioAdapter { abrirModificar(it) }
    private var todos: List<Usuario> = emptyList()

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
    }

    /** Se recarga al volver de Modificar/Eliminar para reflejar los cambios. */
    override fun onResume() {
        super.onResume()
        todos = repositorio.listar()
        filtrar()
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
        binding.tvVacio.setText(if (todos.isEmpty()) R.string.listar_vacio else R.string.listar_sin_resultados)
    }

    private fun abrirModificar(usuario: Usuario) {
        startActivity(
            Intent(this, ModificarUsuarioActivity::class.java)
                .putExtra(Constantes.EXTRA_ID_USUARIO, usuario.id)
        )
    }
}
