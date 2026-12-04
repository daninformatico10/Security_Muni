package com.example.myapplication.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad Room y modelo de dominio que representa un usuario registrado en Security_Muni.
 *
 * @property id Identificador único autogenerado en la base local o microservicio.
 * @property nombre Nombre del usuario.
 * @property apellido Apellido del usuario.
 * @property nacionalidad Nacionalidad del usuario (por defecto `"Chilena"`).
 * @property telefono Teléfono de contacto.
 * @property correo Correo electrónico institucional o personal (único).
 * @property edad Edad del usuario (validada entre 18 y 99 años).
 * @property password Contraseña del usuario para autenticación offline de respaldo en Room.
 * @property aceptaTerminos Indica si aceptó los términos y condiciones.
 * @property quiereNotificaciones Indica si desea recibir alertas comunales.
 */
@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String = "",
    val apellido: String = "",
    val nacionalidad: String = "Chilena",
    val telefono: String = "",
    val correo: String = "",
    val edad: Int? = null,
    val password: String = "",
    val aceptaTerminos: Boolean = true,
    val quiereNotificaciones: Boolean = false,
) {
    /**
     * Genera un resumen legible con los datos públicos del usuario (sin exponer su contraseña).
     */
    fun mostrarInfo(): String {
        val nombreCompleto = listOf(nombre, apellido).filter { it.isNotBlank() }.joinToString(" ")
        return "ID: $id\nNombre: $nombreCompleto\nNacionalidad: $nacionalidad\nTeléfono: $telefono\nCorreo: $correo"
    }
}
