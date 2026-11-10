package com.aplicacion.appiot.util

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.aplicacion.appiot.R

/** Aplica los márgenes de las barras del sistema y del teclado (edge-to-edge). */
fun View.aplicarInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        v.setPadding(b.left, b.top, b.right, b.bottom)
        insets
    }
}

val EditText.texto: String get() = text?.toString()?.trim().orEmpty()

/** Lleva el foco al campo con error, lo marca y abre el teclado. */
fun EditText.enfocarError(mensaje: String? = null) {
    // Ícono de error con la paleta de la app (turquesa/azul marino) en lugar del rojo por defecto.
    val icono = ContextCompat.getDrawable(context, R.drawable.ic_error_campo)
        ?.apply { setBounds(0, 0, intrinsicWidth, intrinsicHeight) }
    if (mensaje != null && icono != null) setError(mensaje, icono) else error = mensaje
    requestFocus()
    setSelection(text?.length ?: 0)
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    post { imm.showSoftInput(this, 0) }
}

fun Activity.ocultarTeclado() {
    val vista = currentFocus ?: return
    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(vista.windowToken, 0)
}

/** Texto con los requisitos de robustez que faltan, para mostrarlo en SweetAlert. */
fun Context.mensajeRequisitos(faltantes: List<Validador.Requisito>): String {
    val lineas = faltantes.joinToString("\n") {
        getString(
            when (it) {
                Validador.Requisito.LONGITUD -> R.string.req_longitud
                Validador.Requisito.MAYUSCULA -> R.string.req_mayuscula
                Validador.Requisito.MINUSCULA -> R.string.req_minuscula
                Validador.Requisito.NUMERO -> R.string.req_numero
                Validador.Requisito.ESPECIAL -> R.string.req_especial
            }
        )
    }
    return getString(R.string.msg_contrasena_requisitos, lineas)
}
