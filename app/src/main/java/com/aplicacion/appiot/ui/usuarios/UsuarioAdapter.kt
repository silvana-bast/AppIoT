package com.aplicacion.appiot.ui.usuarios

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.aplicacion.appiot.R
import com.aplicacion.appiot.data.Usuario
import com.aplicacion.appiot.databinding.ItemUsuarioBinding

/** Filas de la tabla de usuarios: "N° Nombres Apellidos" + email (opcional en la pauta). */
class UsuarioAdapter(
    private val alSeleccionar: (Usuario) -> Unit
) : ListAdapter<Usuario, UsuarioAdapter.Fila>(DIFF) {

    class Fila(val binding: ItemUsuarioBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Fila(
        ItemUsuarioBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(fila: Fila, posicion: Int) {
        val usuario = getItem(posicion)
        val ctx = fila.itemView.context
        fila.binding.tvNombreUsuario.text =
            ctx.getString(R.string.item_usuario, posicion + 1, usuario.nombreCompleto)
        // Los usuarios con cambios hechos sin conexión se marcan hasta que se sincronicen.
        fila.binding.tvEmailUsuario.text =
            if (usuario.pendiente) ctx.getString(R.string.item_email_pendiente, usuario.email) else usuario.email
        fila.itemView.setOnClickListener { alSeleccionar(usuario) }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Usuario>() {
            // uuid: los usuarios creados sin conexión aún no tienen id del servidor.
            override fun areItemsTheSame(a: Usuario, b: Usuario) = a.uuid == b.uuid
            override fun areContentsTheSame(a: Usuario, b: Usuario) = a == b
        }
    }
}
