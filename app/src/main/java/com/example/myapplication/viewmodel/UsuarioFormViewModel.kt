package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Estado que representa los valores del formulario de registro de usuario.
 */
data class UsuarioFormState(
    val nombre: String = "",
    val correo: String = "",
    val edad: Int? = null,
    val aceptaTerminos: Boolean = false,
    val quiereNotificaciones: Boolean = false,
)

/**
 * Estado que contiene los mensajes de error para cada campo del formulario.
 */
data class UsuarioFormErrorState(
    val nombreError: String? = null,
    val correoError: String? = null,
    val edadError: String? = null,
    val terminosError: String? = null,
) {
    /**
     * Retorna `true` si existe al menos un error de validación.
     */
    val hasErrors: Boolean
        get() = (nombreError != null || correoError != null || edadError != null || terminosError != null)
}

/**
 * ViewModel que gestiona la lógica de negocio y estado del formulario de registro de usuario.
 */
class UsuarioFormViewModel : ViewModel() {

    private val _form = MutableStateFlow(UsuarioFormState())
    val form: StateFlow<UsuarioFormState> = _form.asStateFlow()

    private val _errors = MutableStateFlow(UsuarioFormErrorState())
    val errors: StateFlow<UsuarioFormErrorState> = _errors.asStateFlow()

    fun onNombreChange(nombre: String) {
        _form.update { it.copy(nombre = nombre) }
        if (_errors.value.nombreError != null) {
            _errors.update { it.copy(nombreError = null) }
        }
    }

    fun onCorreoChange(correo: String) {
        _form.update { it.copy(correo = correo) }
        if (_errors.value.correoError != null) {
            _errors.update { it.copy(correoError = null) }
        }
    }

    fun onEdadChange(edad: Int?) {
        _form.update { it.copy(edad = edad) }
        if (_errors.value.edadError != null) {
            _errors.update { it.copy(edadError = null) }
        }
    }

    fun onAceptaTerminosChange(aceptaTerminos: Boolean) {
        _form.update { it.copy(aceptaTerminos = aceptaTerminos) }
        if (_errors.value.terminosError != null) {
            _errors.update { it.copy(terminosError = null) }
        }
    }

    fun onQuiereNotificacionesChange(quiereNotificaciones: Boolean) {
        _form.update { it.copy(quiereNotificaciones = quiereNotificaciones) }
    }

    /**
     * Evalúa si el formulario es válido (nombre y correo no vacíos, edad > 0, términos aceptados),
     * actualiza el estado [_errors] y retorna un booleano indicando el resultado.
     */
    fun isFormValid(): Boolean {
        val currentForm = _form.value

        val nombreError = if (currentForm.nombre.isBlank()) {
            "El nombre no puede estar vacío"
        } else null

        val correoError = if (currentForm.correo.isBlank()) {
            "El correo no puede estar vacío"
        } else null

        val edadError = when {
            currentForm.edad == null -> "La edad es requerida"
            currentForm.edad <= 0 -> "La edad debe ser mayor a 0"
            else -> null
        }

        val terminosError = if (!currentForm.aceptaTerminos) {
            "Debe aceptar los términos y condiciones"
        } else null

        val newErrors = UsuarioFormErrorState(
            nombreError = nombreError,
            correoError = correoError,
            edadError = edadError,
            terminosError = terminosError
        )

        _errors.value = newErrors

        return !newErrors.hasErrors
    }
}
