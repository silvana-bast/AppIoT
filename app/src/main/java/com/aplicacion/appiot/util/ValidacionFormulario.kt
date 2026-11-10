package com.aplicacion.appiot.util

import android.app.Activity
import android.widget.EditText
import com.aplicacion.appiot.R

/**
 * Validaciones de formulario reutilizadas en Login, Registro, Recuperar, Crear contraseña y Modificar.
 * Cada función muestra el SweetAlert correspondiente, enfoca el campo con error y devuelve false
 * si la validación falla. Así los mensajes son idénticos en toda la app.
 */
object ValidacionFormulario {

    /** campos: pares (EditText, nombre legible). */
    fun obligatorios(activity: Activity, vararg campos: Pair<EditText, String>): Boolean {
        val vacios = campos.filter { it.first.text.isNullOrBlank() }
        if (vacios.isEmpty()) return true
        val nombres = vacios.joinToString(", ") { it.second }
        Alertas.advertencia(
            activity,
            activity.getString(R.string.titulo_campos_obligatorios),
            activity.getString(R.string.msg_completar_campos, nombres)
        ) { vacios.first().first.enfocarError(activity.getString(R.string.titulo_campos_obligatorios)) }
        return false
    }

    fun email(activity: Activity, campo: EditText): Boolean {
        if (Validador.esEmailValido(campo.texto)) return true
        val msg = activity.getString(R.string.msg_email_invalido)
        Alertas.error(activity, activity.getString(R.string.titulo_formato_invalido), msg) {
            campo.enfocarError(msg)
        }
        return false
    }

    fun soloLetras(activity: Activity, campo: EditText, nombre: String): Boolean {
        if (Validador.esSoloLetras(campo.texto)) return true
        val msg = activity.getString(R.string.msg_solo_letras, nombre)
        Alertas.error(activity, activity.getString(R.string.titulo_formato_invalido), msg) {
            campo.enfocarError(msg)
        }
        return false
    }

    /** La contraseña NO se recorta (los espacios forman parte de ella). */
    fun claveRobusta(activity: Activity, campo: EditText): Boolean {
        val faltantes = Validador.requisitosFaltantes(campo.text?.toString().orEmpty())
        if (faltantes.isEmpty()) return true
        Alertas.error(
            activity,
            activity.getString(R.string.titulo_contrasena_debil),
            activity.mensajeRequisitos(faltantes)
        ) { campo.enfocarError(activity.getString(R.string.titulo_contrasena_debil)) }
        return false
    }

    fun coinciden(activity: Activity, clave: EditText, repetir: EditText): Boolean {
        if (clave.text?.toString() == repetir.text?.toString()) return true
        val msg = activity.getString(R.string.msg_no_coinciden)
        Alertas.error(activity, activity.getString(R.string.titulo_no_coinciden), msg) {
            repetir.enfocarError(msg)
        }
        return false
    }
}
