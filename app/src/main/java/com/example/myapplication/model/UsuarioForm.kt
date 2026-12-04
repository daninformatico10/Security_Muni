package com.example.myapplication.model

/**
 * Modelo inmutable que representa los campos del formulario de registro de usuario.
 */
data class UsuarioForm(
    val nombre: String = "",
    val apellido: String = "",
    val nacionalidad: String = "",
    val telefono: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmarPassword: String = "",
    val aceptaTerminos: Boolean = false,
    val quiereNotificaciones: Boolean = false,
    val edad: Int? = null
)

/**
 * Contenedor de mensajes de error de validación asociados a [UsuarioForm].
 */
data class UsuarioFormError(
    val nombre: String? = null,
    val correo: String? = null,
    val edad: String? = null,
    val password: String? = null,
    val confirmarPassword: String? = null,
    val terminos: String? = null
)
