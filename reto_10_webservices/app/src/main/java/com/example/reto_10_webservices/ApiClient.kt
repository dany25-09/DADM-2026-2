package com.example.reto10

import android.net.Uri
import org.json.JSONArray
import org.json.JSONException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cliente del servicio web (API SODA de Socrata, portal datos.gov.co).
 * Usa HttpURLConnection y las clases JSON del SDK de Android (org.json).
 * IMPORTANTE: consultar() hace red, por lo que NO se puede llamar desde el hilo principal.
 */
object ApiClient {

    // ID del conjunto de datos (se ve en la URL de datos.gov.co: xxxx-xxxx).
    // kwki-6kd6 = Bancos de sangre en funcionamiento en el país.
    private const val DATASET_ID = "kwki-6kd6"
    private const val BASE_URL = "https://www.datos.gov.co/resource/$DATASET_ID.json"

    @Throws(IOException::class, JSONException::class)
    fun consultar(texto: String, limite: Int): List<Registro> {
        // Parámetros SODA: $limit (máx. de filas) y $q (búsqueda de texto en todos los campos)
        val builder = Uri.parse(BASE_URL).buildUpon()
            .appendQueryParameter("\$limit", limite.toString())
        if (texto.isNotBlank()) {
            builder.appendQueryParameter("\$q", texto.trim())
        }

        val conexion = URL(builder.build().toString()).openConnection() as HttpURLConnection
        try {
            conexion.requestMethod = "GET"
            conexion.connectTimeout = 15000
            conexion.readTimeout = 15000
            conexion.setRequestProperty("Accept", "application/json")

            val codigo = conexion.responseCode
            if (codigo != HttpURLConnection.HTTP_OK) {
                throw IOException("El servidor respondió con código $codigo")
            }
            val cuerpo = conexion.inputStream.bufferedReader().use { it.readText() }
            return parsear(cuerpo)
        } finally {
            conexion.disconnect()
        }
    }

    /** Convierte el texto JSON ( [ {...}, {...} ] ) en una lista de Registro. */
    private fun parsear(cuerpo: String): List<Registro> {
        val arreglo = JSONArray(cuerpo)
        val lista = ArrayList<Registro>()
        for (i in 0 until arreglo.length()) {
            val obj = arreglo.getJSONObject(i)
            val campos = LinkedHashMap<String, String>()
            val claves = obj.keys()
            while (claves.hasNext()) {
                val clave = claves.next()
                campos[clave] = obj.optString(clave, "")
            }
            lista.add(Registro(obj.toString(), campos))
        }
        return lista
    }
}