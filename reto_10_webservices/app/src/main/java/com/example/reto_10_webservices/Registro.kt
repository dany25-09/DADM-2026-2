package com.example.reto10

/**
 * Un registro devuelto por el servicio web.
 * - json:   el objeto JSON original (como texto), para pasarlo a la pantalla de detalle.
 * - campos: todos los pares clave/valor del objeto, en el orden en que llegaron.
 */
data class Registro(
    val json: String,
    val campos: Map<String, String>
) {
    /** Título de la tarjeta: el primer campo "tipo nombre" que exista y no esté vacío. */
    val titulo: String
        get() = TITULO_KEYS.firstNotNullOfOrNull { k -> campos[k]?.takeIf { it.isNotBlank() } }
            ?: campos.values.firstOrNull { it.isNotBlank() }
            ?: "(sin nombre)"

    /** Subtítulo: ubicación (departamento, municipio, dirección...) si existe. */
    val subtitulo: String
        get() = SUBTITULO_KEYS.mapNotNull { k -> campos[k]?.takeIf { it.isNotBlank() } }
            .joinToString(" • ")

    companion object {
        // Si tu conjunto de datos usa otros nombres de campo, agréguelos aquí.
        val TITULO_KEYS = listOf(
            "nombre", "banco", "nombre_banco", "nombre_del_banco",
            "nombre_de_la_entidad", "entidad", "razon_social", "nombre_punto"
        )
        val SUBTITULO_KEYS = listOf(
            "departamento", "municipio", "ciudad", "direccion", "direcci_n"
        )
    }
}