package com.aplicacion.appiot.util

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

/**
 * Linterna real del teléfono (flash de la cámara trasera) mediante CameraManager.setTorchMode.
 * No necesita el permiso de cámara. El estado se lee del sistema con un TorchCallback, así la
 * imagen refleja el estado real aunque la linterna se apague desde fuera de la app
 * (panel rápido, otra app que usa la cámara o batería baja).
 */
class Linterna(context: Context, private val alCambiar: (encendida: Boolean) -> Unit) {

    private val camaras = context.getSystemService(CameraManager::class.java)

    /** Cámara trasera con flash, o null si el teléfono no tiene linterna. */
    private val idCamara: String? = runCatching {
        camaras.cameraIdList.firstOrNull { id ->
            val datos = camaras.getCameraCharacteristics(id)
            datos.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                datos.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    val disponible: Boolean get() = idCamara != null

    var encendida = false
        private set

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == idCamara) actualizar(enabled)
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            // Otra app está usando la cámara: la linterna queda apagada.
            if (cameraId == idCamara) actualizar(false)
        }
    }

    /** Empieza a escuchar el estado real (el sistema informa de inmediato el estado actual). */
    fun escuchar() {
        if (disponible) camaras.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
    }

    fun dejarDeEscuchar() {
        if (disponible) camaras.unregisterTorchCallback(callback)
    }

    /** Enciende o apaga la linterna. Devuelve false si no se pudo (sin flash o cámara ocupada). */
    fun alternar(): Boolean {
        val id = idCamara ?: return false
        return try {
            camaras.setTorchMode(id, !encendida)
            true
        } catch (e: CameraAccessException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun apagar() {
        val id = idCamara ?: return
        if (encendida) runCatching { camaras.setTorchMode(id, false) }
    }

    private fun actualizar(estado: Boolean) {
        encendida = estado
        alCambiar(estado)
    }
}
