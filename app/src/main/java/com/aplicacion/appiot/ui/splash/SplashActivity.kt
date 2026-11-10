package com.aplicacion.appiot.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aplicacion.appiot.databinding.ActivitySplashBinding
import com.aplicacion.appiot.ui.auth.LoginActivity
import com.aplicacion.appiot.util.Constantes
import com.aplicacion.appiot.util.aplicarInsets
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 1.- SPLASH: animación Lottie de la marca y redirección automática al Login a los 5 segundos.
 * - El tiempo se mide desde que el splash es visible (STARTED) y se conserva si la pantalla se recrea
 *   (rotación), para que la redirección ocurra exactamente a los 5 s.
 * - La navegación usa repeatOnLifecycle(STARTED): se pausa en segundo plano y se cancela al destruirse.
 */
@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private var inicio = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()

        inicio = savedInstanceState?.getLong(KEY_INICIO) ?: 0L
        mostrarTextos()

        // El bloque corre solo mientras el splash está visible (STARTED): se cancela si la app
        // pasa a segundo plano y se reanuda con el tiempo restante al volver.
        // Los 5 s se cuentan desde que el splash pasa a ser visible, no desde que se crea el proceso.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                if (inicio == 0L) inicio = SystemClock.elapsedRealtime()
                val restante = Constantes.DURACION_SPLASH_MS - (SystemClock.elapsedRealtime() - inicio)
                delay(restante.coerceAtLeast(0))
                irALogin()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_INICIO, inicio)
    }

    private fun mostrarTextos() {
        listOf<View>(binding.tvNombreApp, binding.tvEslogan).forEachIndexed { i, vista ->
            vista.animate().alpha(1f).setStartDelay(900L + i * 300L).setDuration(600L).start()
        }
    }

    private fun irALogin() {
        // Evidencia en Logcat (filtro "AppIoT-Splash") del tiempo real transcurrido.
        Log.i(TAG, "Redirección al Login a los ${SystemClock.elapsedRealtime() - inicio} ms")
        startActivity(Intent(this, LoginActivity::class.java))
        finish() // el usuario no vuelve al splash con "Atrás"
    }

    private companion object {
        const val KEY_INICIO = "inicio_splash"
        const val TAG = "AppIoT-Splash"
    }
}
