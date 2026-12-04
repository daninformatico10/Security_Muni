package com.example.myapplication.network.dto

import com.google.gson.annotations.SerializedName

/**
 * Respuesta de la API pública Open-Meteo (`/v1/forecast`) para condiciones climáticas
 * actuales en la comuna de San Joaquín.
 */
data class ClimaResponseDto(
    @SerializedName("latitude") val latitude: Double = 0.0,
    @SerializedName("longitude") val longitude: Double = 0.0,
    @SerializedName("current_weather") val currentWeather: CurrentWeatherDto? = null
)

/**
 * Bloque `current_weather` retornado por Open-Meteo.
 */
data class CurrentWeatherDto(
    @SerializedName("temperature") val temperature: Double = 0.0,
    @SerializedName("windspeed") val windspeed: Double = 0.0,
    @SerializedName("weathercode") val weathercode: Int = 0,
    @SerializedName("is_day") val isDay: Int = 1,
    @SerializedName("time") val time: String = ""
)

/**
 * Respuesta de la API pública Nominatim OpenStreetMap (`/reverse`) para obtener la
 * dirección legible a partir de coordenadas GPS.
 */
data class NominatimResponseDto(
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("address") val address: NominatimAddressDto? = null
) {
    /**
     * Construye una dirección corta y clara para mostrar en formularios y mapas.
     */
    fun formatearDireccionCorta(): String {
        val calle = address?.road?.takeIf { it.isNotBlank() }
        val numero = address?.houseNumber?.takeIf { it.isNotBlank() }
        val comuna = address?.suburb ?: address?.city ?: address?.town
        val partes = listOfNotNull(
            listOfNotNull(calle, numero).joinToString(" ").takeIf { it.isNotBlank() },
            comuna
        )
        return if (partes.isNotEmpty()) {
            partes.joinToString(", ")
        } else {
            displayName ?: "Ubicación detectada en San Joaquín"
        }
    }
}

/**
 * Detalle de componentes de dirección entregados por Nominatim.
 */
data class NominatimAddressDto(
    @SerializedName("road") val road: String? = null,
    @SerializedName("house_number") val houseNumber: String? = null,
    @SerializedName("suburb") val suburb: String? = null,
    @SerializedName("city") val city: String? = null,
    @SerializedName("town") val town: String? = null
)
