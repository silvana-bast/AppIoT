package com.aplicacion.appiot.util

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aplicacion.appiot.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Aplica los márgenes de las barras del sistema y del teclado (edge-to-edge). */
fun View.aplicarInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        v.setPadding(b.left, b.top, b.right, b.bottom)
        insets
    }
}

/** Fecha y hora con el formato de la app: "dd-MM-yyyy, HH:mm:ss". */
fun formatearFechaHora(fecha: Date = Date()): String =
    SimpleDateFormat("dd-MM-yyyy, HH:mm:ss", Locale.getDefault()).format(fecha)

/**
 * Reloj en vivo (menú y sensores): ejecuta [alTick] al comienzo de cada segundo mientras la
 * pantalla está visible. Corre en su propia corrutina, así que no depende de otras tareas
 * (como la consulta a la API) y no se detiene mientras estas se ejecutan.
 */
fun LifecycleOwner.iniciarReloj(alTick: (String) -> Unit) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                alTick(formatearFechaHora())
                delay(1_000L - System.currentTimeMillis() % 1_000L)
            }
        }
    }
}

val EditText.texto: String get() = text?.toString()?.trim().orEmpty()

/** Lleva el foco al campo con error, lo marca y abre el teclado. */
fun EditText.enfocarError(mensaje: String? = null) {
    // Ícono de error con la paleta de la app (azul secundario/azul oscuro) en lugar del rojo por defecto.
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
