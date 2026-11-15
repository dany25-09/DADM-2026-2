package com.example.reto10

import android.os.Bundle
import android.util.TypedValue
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.reto10.databinding.ActivityDetalleBinding
import org.json.JSONException
import org.json.JSONObject

/** Muestra TODOS los campos de un registro (clave: valor), leyendo el JSONObject recibido. */
class DetalleActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TITULO = "titulo"
        const val EXTRA_JSON = "json"
    }

    private lateinit var binding: ActivityDetalleBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTituloDetalle.text = intent.getStringExtra(EXTRA_TITULO) ?: "Detalle"
        binding.btnVolver.setOnClickListener { finish() }

        try {
            val json = JSONObject(intent.getStringExtra(EXTRA_JSON) ?: "{}")
            val claves = json.keys()
            while (claves.hasNext()) {
                val clave = claves.next()
                val nombre = clave.replace("_", " ").replaceFirstChar { it.uppercase() }
                agregarCampo(nombre, json.optString(clave, ""))
            }
        } catch (e: JSONException) {
            agregarCampo("Error", "No se pudo leer el registro")
        }
    }

    private fun agregarCampo(nombre: String, valor: String) {
        val etiqueta = TextView(this).apply {
            text = nombre
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(12), 0, 0)
        }
        val contenido = TextView(this).apply {
            text = if (valor.isBlank()) "—" else valor
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextIsSelectable(true)
        }
        binding.contenedor.addView(etiqueta)
        binding.contenedor.addView(contenido)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}