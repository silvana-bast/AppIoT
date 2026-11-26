package com.aplicacion.appiot

import android.app.Application
import com.aplicacion.appiot.sync.Conectividad
import com.aplicacion.appiot.sync.Sincronizador
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Clase Application: arranca la detección de conectividad (Wi-Fi y datos móviles) y, cada vez
 * que el teléfono recupera internet, sincroniza automáticamente los cambios pendientes.
 */
class AppIoT : Application() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        Sincronizador.iniciar(this)
        Conectividad.iniciar(this)

        // StateFlow solo emite cuando el estado cambia: al conectarse (o cuando Android termina de
        // validar la red) se intenta sincronizar. El Sincronizador evita dos ejecuciones a la vez.
        alcance.launch {
            Conectividad.estado.collect { estado ->
                if (estado.enLinea) Sincronizador.sincronizar()
            }
        }
    }
}
