package com.aplicacion.appiot.data

import android.content.Context
import com.android.volley.DefaultRetryPolicy
import com.android.volley.RequestQueue
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class LecturaSensores(val temperatura: Double?, val humedad: Double?)

/**
 * Cliente HTTP (Volley) de la API de sensores. La URL viene de BuildConfig/local.properties
 * para no dejarla escrita en el código.
 *
 * API vista en clases: https://pnk.cl/muestra_datos.php
 * Responde {"temperatura":"29.55","humedad":"32.02"} (números como texto).
 * [interpretar] busca claves que contengan "temp" y "hum"; también tolera arreglos
 * (usa el último registro).
 */
class SensoresApi(context: Context, private val url: String) {

    private val cola: RequestQueue = Volley.newRequestQueue(context.applicationContext)

    fun obtener(alExito: (LecturaSensores) -> Unit, alError: (Throwable) -> Unit) {
        val solicitud = StringRequest(
            url,
            { respuesta ->
                runCatching { interpretar(respuesta) }
                    .onSuccess(alExito)
                    .onFailure(alError)
            },
            { error -> alError(error) }
        ).apply {
            tag = TAG
            setShouldCache(false)
            retryPolicy = DefaultRetryPolicy(8_000, 1, 1f)
        }
        cola.add(solicitud)
    }

    fun cancelar() = cola.cancelAll(TAG)

    companion object {
        private const val TAG = "sensores"

        fun interpretar(cuerpo: String): LecturaSensores {
            val raiz = JSONTokener(cuerpo.trim()).nextValue()
            val registro = ultimoObjeto(raiz) ?: error("Respuesta sin datos de sensores")
            return LecturaSensores(
                temperatura = buscarNumero(registro, "temp"),
                humedad = buscarNumero(registro, "hum")
            ).also { require(it.temperatura != null || it.humedad != null) { "Formato no reconocido" } }
        }

        private fun ultimoObjeto(valor: Any?): JSONObject? = when (valor) {
            is JSONObject -> valor
            is JSONArray -> (valor.length() - 1 downTo 0).firstNotNullOfOrNull { ultimoObjeto(valor.opt(it)) }
            else -> null
        }

        /** Busca (recursivamente) la primera clave que contenga [fragmento] y sea numérica. */
        private fun buscarNumero(obj: JSONObject, fragmento: String): Double? {
            for (clave in obj.keys()) {
                val v = obj.opt(clave)
                if (clave.contains(fragmento, ignoreCase = true)) {
                    val n = when (v) {
                        is Number -> v.toDouble()
                        is String -> v.replace(',', '.').trim().toDoubleOrNull()
                        else -> null
                    }
                    if (n != null) return n
                }
                val anidado = when (v) {
                    is JSONObject -> buscarNumero(v, fragmento)
                    is JSONArray -> ultimoObjeto(v)?.let { buscarNumero(it, fragmento) }
                    else -> null
                }
                if (anidado != null) return anidado
            }
            return null
        }
    }
}
