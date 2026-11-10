package com.aplicacion.appiot.util

import android.app.Activity
import android.content.res.ColorStateList
import android.widget.Button
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import cn.pedant.SweetAlert.SweetAlertDialog
import com.aplicacion.appiot.R

/** Envoltorio único de SweetAlert para que todos los mensajes de la app sean consistentes. */
object Alertas {

    private fun crear(
        activity: Activity,
        tipo: Int,
        titulo: String,
        mensaje: String?,
        alAceptar: (() -> Unit)?
    ): SweetAlertDialog? {
        if (activity.isFinishing || activity.isDestroyed) return null
        return SweetAlertDialog(activity, tipo)
            .setTitleText(titulo)
            // SweetAlert interpreta el contenido como HTML: los saltos de línea se convierten en <br>.
            .setContentText(mensaje?.replace("\n", "<br>"))
            .setConfirmText(activity.getString(R.string.btn_aceptar))
            .setConfirmClickListener { dialogo ->
                dialogo.dismissWithAnimation()
                alAceptar?.invoke()
            }
    }

    fun error(activity: Activity, titulo: String, mensaje: String?, alAceptar: (() -> Unit)? = null) {
        crear(activity, SweetAlertDialog.ERROR_TYPE, titulo, mensaje, alAceptar)?.show()
    }

    fun advertencia(activity: Activity, titulo: String, mensaje: String?, alAceptar: (() -> Unit)? = null) {
        crear(activity, SweetAlertDialog.WARNING_TYPE, titulo, mensaje, alAceptar)?.show()
    }

    fun exito(activity: Activity, titulo: String, mensaje: String?, alAceptar: (() -> Unit)? = null) {
        crear(activity, SweetAlertDialog.SUCCESS_TYPE, titulo, mensaje, alAceptar)?.apply {
            setCancelable(false)
            show()
        }
    }

    fun confirmar(
        activity: Activity,
        titulo: String,
        mensaje: String,
        textoConfirmar: String,
        alConfirmar: () -> Unit
    ) {
        crear(activity, SweetAlertDialog.WARNING_TYPE, titulo, mensaje, alConfirmar)?.apply {
            setConfirmText(textoConfirmar)
            setCancelText(activity.getString(R.string.btn_cancelar))
            showCancelButton(true)
            setCancelClickListener { it.dismissWithAnimation() }
            show()
            // Acción destructiva en azul marino (relleno) y cancelar en azul hielo, para distinguirlas.
            // Se aplica tras show(): el tema Material pinta los botones con colorPrimary e ignora
            // setConfirmButtonBackgroundColor/setCancelButtonBackgroundColor de la librería.
            pintarBoton(getButton(SweetAlertDialog.BUTTON_CONFIRM), activity, R.color.peligro, R.color.white)
            pintarBoton(getButton(SweetAlertDialog.BUTTON_CANCEL), activity, R.color.marca_hielo, R.color.marca_azul_oscuro)
        }
    }

    private fun pintarBoton(boton: Button?, activity: Activity, fondo: Int, texto: Int) {
        boton ?: return
        ViewCompat.setBackgroundTintList(boton, ColorStateList.valueOf(ContextCompat.getColor(activity, fondo)))
        boton.setTextColor(ContextCompat.getColor(activity, texto))
    }

    fun progreso(activity: Activity, mensaje: String): SweetAlertDialog? {
        if (activity.isFinishing || activity.isDestroyed) return null
        return SweetAlertDialog(activity, SweetAlertDialog.PROGRESS_TYPE).apply {
            progressHelper.barColor = ContextCompat.getColor(activity, R.color.marca_azul)
            titleText = mensaje
            setCancelable(false)
            show()
        }
    }
}
