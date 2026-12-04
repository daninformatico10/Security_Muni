package com.example.myapplication.network.dto

import com.example.myapplication.model.Usuario
import com.google.gson.annotations.SerializedName

/**
 * DTO para registro y consulta de usuarios en el microservicio Spring Boot (`/api/usuarios`).
 */
data class UsuarioDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("apellido") val apellido: String = "",
    @SerializedName("nacionalidad") val nacionalidad: String = "Chilena",
    @SerializedName("telefono") val telefono: String = "",
    @SerializedName("correo") val correo: String,
    @SerializedName("edad") val edad: Int? = null,
    @SerializedName("password") val password: String? = null,
    @SerializedName("aceptaTerminos") val aceptaTerminos: Boolean = true,
    @SerializedName("quiereNotificaciones") val quiereNotificaciones: Boolean = false
) {
    /**
     * Convierte el DTO remoto a entidad de dominio [Usuario].
     * Si el servidor omite la contraseña por seguridad, permite conservar la clave local de respaldo.
     */
    fun toDomain(fallbackPassword: String = ""): Usuario = Usuario(
        id = id,
        nombre = nombre,
        apellido = apellido,
        nacionalidad = nacionalidad,
        telefono = telefono,
        correo = correo,
        edad = edad,
        password = password?.takeIf { it.isNotBlank() } ?: fallbackPassword,
        aceptaTerminos = aceptaTerminos,
        quiereNotificaciones = quiereNotificaciones
    )

    companion object {
        /** Crea un [UsuarioDto] a partir de una instancia de [Usuario]. */
        fun fromDomain(usuario: Usuario): UsuarioDto = UsuarioDto(
            id = usuario.id,
            nombre = usuario.nombre,
            apellido = usuario.apellido,
            nacionalidad = usuario.nacionalidad,
            telefono = usuario.telefono,
            correo = usuario.correo,
            edad = usuario.edad,
            password = usuario.password,
            aceptaTerminos = usuario.aceptaTerminos,
            quiereNotificaciones = usuario.quiereNotificaciones
        )
    }
}

/**
 * Cuerpo de solicitud para autenticación remota (`POST /api/usuarios/login`).
 */
data class LoginRequestDto(
    @SerializedName("credencial") val credencial: String,
    @SerializedName("contrasena") val contrasena: String
)

/**
 * Respuesta devuelta por el microservicio de autenticación (`POST /api/usuarios/login`).
 */
data class LoginResponseDto(
    @SerializedName("autenticado") val autenticado: Boolean,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("usuario") val usuario: UsuarioDto? = null
)
