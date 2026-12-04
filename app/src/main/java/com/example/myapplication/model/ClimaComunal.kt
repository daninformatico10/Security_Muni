package com.example.myapplication.model

/**
 * Modelo de dominio resumido para mostrar el estado climático comunal en la interfaz,
 * desacoplando la capa UI de los DTOs de red (`network.dto`).
 */
data class ClimaComunal(
    val temperaturaCelsius: Double,
    val velocidadVientoKmh: Double,
    val descripcionClima: String,
    val alertaPatrullaje: String
)
