package com.example.reto10

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.reto10.databinding.ActivityMainBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: RegistroAdapter
    // Un hilo de fondo para las llamadas de red (no se permite red en el hilo principal)
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = RegistroAdapter(emptyList(), ::abrirDetalle)
        binding.rvRegistros.layoutManager = LinearLayoutManager(this)
        binding.rvRegistros.adapter = adapter

        // Parámetro 2 del servicio: cantidad máxima de resultados ($limit)
        binding.spLimite.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("10", "25", "50", "100")
        )

        binding.btnBuscar.setOnClickListener { buscar() }

        buscar() // carga inicial (sin texto de búsqueda)
    }

    private fun buscar() {
        val texto = binding.etBusqueda.text.toString()
        val limite = binding.spLimite.selectedItem.toString().toInt()

        ocultarTeclado()
        binding.progreso.visibility = View.VISIBLE
        binding.tvEstado.text = "Consultando servicio..."

        executor.execute {
            try {
                val resultado = ApiClient.consultar(texto, limite)   // hilo de fondo
                runOnUiThread {                                      // vuelve al hilo principal
                    binding.progreso.visibility = View.GONE
                    adapter.actualizar(resultado)
                    binding.tvEstado.text = if (resultado.isEmpty())
                        "Sin resultados para la búsqueda."
                    else "Resultados: ${resultado.size}"
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progreso.visibility = View.GONE
                    binding.tvEstado.text = "Error: ${e.message ?: "no se pudo consultar el servicio"}"
                }
            }
        }
    }

    private fun abrirDetalle(r: Registro) {
        val intent = Intent(this, DetalleActivity::class.java)
        intent.putExtra(DetalleActivity.EXTRA_TITULO, r.titulo)
        intent.putExtra(DetalleActivity.EXTRA_JSON, r.json)
        startActivity(intent)
    }

    private fun ocultarTeclado() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etBusqueda.windowToken, 0)
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }
}