package com.aplicacion.appiot.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Detecta si hay internet (Wi-Fi o datos móviles) con ConnectivityManager.NetworkCallback.
 * Se inicia una sola vez desde la clase Application ([com.aplicacion.appiot.AppIoT]).
 */
object Conectividad {

    /** Estado de la red por defecto del teléfono. */
    data class Estado(
        /** Hay una red Wi-Fi, de datos móviles o cableada con acceso a internet. */
        val enLinea: Boolean,
        /** Android comprobó que la red realmente llega a internet. */
        val validada: Boolean
    )

    private val _estado = MutableStateFlow(Estado(enLinea = false, validada = false))
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    /** Atajo para preguntar en el momento si hay conexión. */
    val enLinea: Boolean get() = _estado.value.enLinea

    private var iniciado = false

    fun iniciar(context: Context) {
        if (iniciado) return
        iniciado = true
        val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java) ?: return

        // Estado inicial (el callback avisa solo de los cambios posteriores).
        _estado.value = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }.aEstado()

        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capacidades: NetworkCapabilities) {
                _estado.value = capacidades.aEstado()
            }

            override fun onLost(network: Network) {
                _estado.value = Estado(enLinea = false, validada = false)
            }
        })
    }

    private fun NetworkCapabilities?.aEstado(): Estado {
        if (this == null) return Estado(enLinea = false, validada = false)
        val transporte = hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val internet = transporte && hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        return Estado(
            enLinea = internet,
            validada = internet && hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        )
    }
}
