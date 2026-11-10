package com.aplicacion.appiot.ui.desarrollador

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.isVisible
import com.aplicacion.appiot.R
import com.aplicacion.appiot.databinding.ActivityDesarrolladorBinding
import com.aplicacion.appiot.databinding.ItemDesarrolladorBinding
import com.aplicacion.appiot.util.Alertas
import com.aplicacion.appiot.util.aplicarInsets

/**
 * 12.- DATOS DEL DESARROLLADOR(ES): "Nuestro equipo de desarrollo".
 * Vista de solo lectura con una tarjeta por integrante: avatar con iniciales, nombre, rol,
 * institución, correo y botones de GitHub (abre el perfil) y correo (abre la app de email).
 * Los datos están en res/values/desarrolladores.xml, no en el código.
 */
class DesarrolladorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDesarrolladorBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDesarrolladorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.aplicarInsets()

        val nombres = resources.getStringArray(R.array.dev_nombres)
        val roles = resources.getStringArray(R.array.dev_roles)
        val correos = resources.getStringArray(R.array.dev_correos)
        val instituciones = resources.getStringArray(R.array.dev_instituciones)
        val github = resources.getStringArray(R.array.dev_github)

        // Teléfonos: una tarjeta bajo otra. Pantallas anchas (sw600dp): lado a lado.
        val enFila = resources.getBoolean(R.bool.equipo_en_fila)
        binding.contenedorDesarrolladores.orientation =
            if (enFila) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL

        nombres.indices.forEach { i ->
            val nombre = nombres[i]
            val correo = correos.getOrElse(i) { "" }
            val tarjeta = ItemDesarrolladorBinding.inflate(layoutInflater, binding.contenedorDesarrolladores, true)

            tarjeta.tvIniciales.text = iniciales(nombre)
            tarjeta.tvIniciales.contentDescription = getString(R.string.cd_avatar, nombre)
            tarjeta.tvNombre.text = nombre
            tarjeta.tvRol.text = getString(R.string.dev_rol, roles.getOrElse(i) { "" })
            tarjeta.tvInstitucion.text = instituciones.getOrElse(i) { "" }
            tarjeta.tvInstitucion.isVisible = tarjeta.tvInstitucion.text.isNotBlank()
            tarjeta.tvCorreo.text = correo

            configurarGithub(tarjeta.accionGithub, github.getOrElse(i) { "" }, nombre)
            configurarCorreo(tarjeta.accionCorreo, correo, nombre)

            if (enFila) {
                tarjeta.root.layoutParams = (tarjeta.root.layoutParams as LinearLayout.LayoutParams).apply {
                    width = 0
                    weight = 1f
                    marginStart = if (i == 0) 0 else margenEntreTarjetas
                }
            }
        }

        // Regresar a la pantalla principal (el Menú queda abajo en la pila).
        binding.btnVolver.setOnClickListener { finish() }
    }

    private fun configurarGithub(vista: View, url: String, nombre: String) {
        vista.isVisible = url.startsWith("https://")
        vista.contentDescription = getString(R.string.cd_github_de, nombre)
        vista.setOnClickListener {
            abrir(Intent(Intent.ACTION_VIEW, url.toUri()), R.string.dev_sin_navegador)
        }
    }

    private fun configurarCorreo(vista: View, correo: String, nombre: String) {
        vista.isVisible = correo.contains('@')
        vista.contentDescription = getString(R.string.cd_correo_de, nombre)
        vista.setOnClickListener {
            // ACTION_SENDTO + mailto: solo ofrece aplicaciones de correo.
            abrir(Intent(Intent.ACTION_SENDTO, "mailto:$correo".toUri()), R.string.dev_sin_correo)
        }
    }

    private fun abrir(intent: Intent, mensajeSinApp: Int) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Alertas.error(this, getString(R.string.titulo_error), getString(mensajeSinApp))
        }
    }

    /** "Silvana Bastida" → "SB"; "Benjamín Caba" → "BC". */
    private fun iniciales(nombre: String): String =
        nombre.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

    private val margenEntreTarjetas get() = (16 * resources.displayMetrics.density).toInt()
}
