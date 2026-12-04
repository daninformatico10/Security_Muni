package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.Usuario
import com.example.myapplication.model.UsuarioForm
import com.example.myapplication.model.UsuarioFormError
import com.example.myapplication.network.RetrofitClient
import com.example.myapplication.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel para el registro completo de ciudadanos/inspectores con contraseña propia,
 * validación reactiva en tiempo real, prevención de correos duplicados y confirmación vía [StateFlow].
 */
class UsuarioViewModel(
    private val repository: UsuarioRepository
) : ViewModel() {

    private val _form = MutableStateFlow(UsuarioForm())

    /** Estado actual del formulario de registro. */
    val form: StateFlow<UsuarioForm> = _form.asStateFlow()

    private val _errors = MutableStateFlow(
        UsuarioFormError(
            nombre = "El nombre es obligatorio",
            correo = "El correo es obligatorio",
            edad = "La edad es obligatoria",
            password = "La contraseña es obligatoria",
            confirmarPassword = "Debes confirmar la contraseña",
            terminos = "Debes aceptar los términos"
        )
    )

    /** Errores de validación reactivos por campo del formulario. */
    val errors: StateFlow<UsuarioFormError> = _errors.asStateFlow()

    /** Lista reactiva de usuarios registrados expuesta desde [UsuarioRepository]. */
    val usuariosRegistrados: StateFlow<List<Usuario>> = repository.usuariosFlow

    private val _ultimoUsuarioRegistrado = MutableStateFlow<Usuario?>(null)

    /** Último usuario persistido con su ID definitivo (MySQL o Room) para el diálogo de éxito. */
    val ultimoUsuarioRegistrado: StateFlow<Usuario?> = _ultimoUsuarioRegistrado.asStateFlow()

    init {
        viewModelScope.launch {
            repository.obtenerTodos()
        }
    }

    /** Actualiza el nombre y reevalúa la validez del formulario. */
    fun onNombreChange(value: String) {
        _form.value = _form.value.copy(nombre = value)
        validate()
    }

    /** Actualiza el apellido. */
    fun onApellidoChange(value: String) {
        _form.value = _form.value.copy(apellido = value)
    }

    /** Actualiza la nacionalidad. */
    fun onNacionalidadChange(value: String) {
        _form.value = _form.value.copy(nacionalidad = value)
    }

    /** Actualiza el teléfono de contacto. */
    fun onTelefonoChange(value: String) {
        _form.value = _form.value.copy(telefono = value)
    }

    /** Actualiza el correo electrónico y valida su formato. */
    fun onCorreoChange(value: String) {
        _form.value = _form.value.copy(correo = value)
        validate()
    }

    /** Actualiza la edad y valida el rango permitido (18 a 99 años). */
    fun onEdadChange(value: Int?) {
        _form.value = _form.value.copy(edad = value)
        validate()
    }

    /** Actualiza la contraseña y verifica longitud mínima y coincidencia con confirmación. */
    fun onPasswordChange(value: String) {
        _form.value = _form.value.copy(password = value)
        validate()
    }

    /** Actualiza la confirmación de contraseña y verifica coincidencia exacta. */
    fun onConfirmarPasswordChange(value: String) {
        _form.value = _form.value.copy(confirmarPassword = value)
        validate()
    }

    /** Actualiza la aceptación de términos y condiciones. */
    fun onAceptaTerminosChange(value: Boolean) {
        _form.value = _form.value.copy(aceptaTerminos = value)
        validate()
    }

    /** Actualiza la preferencia de notificaciones. */
    fun onQuiereNotificacionesChange(value: Boolean) {
        _form.value = _form.value.copy(quiereNotificaciones = value)
    }

    /**
     * Evalúa todas las reglas sincrónicas del formulario y retorna `true` si es válido.
     */
    fun isFormValid(): Boolean {
        validate()
        val currentErrors = _errors.value
        return currentErrors.nombre == null &&
            currentErrors.correo == null &&
            currentErrors.edad == null &&
            currentErrors.password == null &&
            currentErrors.confirmarPassword == null &&
            currentErrors.terminos == null
    }

    private fun validate() {
        val f = _form.value
        _errors.value = UsuarioFormError(
            nombre = if (f.nombre.isBlank()) "El nombre es obligatorio" else null,
            correo = when {
                f.correo.isBlank() -> "El correo es obligatorio"
                !f.correo.trim().matches(EMAIL_REGEX) -> "Correo inválido"
                else -> null
            },
            edad = if (f.edad == null || f.edad !in 18..99) "Edad entre 18 y 99" else null,
            password = when {
                f.password.isBlank() -> "La contraseña es obligatoria"
                f.password.trim().length < MIN_PASSWORD_LENGTH -> "La contraseña debe tener al menos $MIN_PASSWORD_LENGTH caracteres"
                else -> null
            },
            confirmarPassword = when {
                f.confirmarPassword.isBlank() -> "Debes confirmar la contraseña"
                f.confirmarPassword != f.password -> "Las contraseñas no coinciden"
                else -> null
            },
            terminos = if (!f.aceptaTerminos) "Debes aceptar los términos" else null
        )
    }

    /**
     * Valida el formulario, verifica que el correo no esté duplicado mediante
     * [UsuarioRepository.buscarPorCorreo] y persiste el usuario con su contraseña propia.
     *
     * @return `true` si las reglas sincrónicas son válidas y se inició el guardado; `false` en caso contrario.
     */
    fun guardarUsuario(): Boolean {
        if (!isFormValid()) return false

        val f = _form.value
        val correoLimpio = f.correo.trim()
        val nuevoUsuario = Usuario(
            nombre = f.nombre.trim(),
            apellido = f.apellido.trim(),
            nacionalidad = f.nacionalidad.ifBlank { "Chilena" }.trim(),
            telefono = f.telefono.trim(),
            correo = correoLimpio,
            edad = f.edad,
            password = f.password.trim(),
            aceptaTerminos = f.aceptaTerminos,
            quiereNotificaciones = f.quiereNotificaciones
        )

        viewModelScope.launch {
            val existente = repository.buscarPorCorreo(correoLimpio)
            if (existente != null) {
                _errors.value = _errors.value.copy(correo = "Este correo ya está registrado")
                return@launch
            }
            repository.registrarUsuario(nuevoUsuario).onSuccess { usuarioPersistido ->
                _ultimoUsuarioRegistrado.value = usuarioPersistido
                limpiarFormulario()
            }
        }
        return true
    }

    /** Limpia el estado del diálogo de confirmación una vez leído por la vista. */
    fun consumirConfirmacionRegistro() {
        _ultimoUsuarioRegistrado.value = null
    }

    /** Restablece el formulario a sus valores iniciales. */
    fun limpiarFormulario() {
        _form.value = UsuarioForm()
        validate()
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6
        private val EMAIL_REGEX = Regex("^[\\w.-]+@[\\w.-]+\\.\\w+$")

        /** Factory para instanciar [UsuarioViewModel] con Room y Retrofit en producción. */
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val application = checkNotNull(
                    extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                )
                val database = AppDatabase.getDatabase(application)
                val repository = UsuarioRepository(
                    usuarioDao = database.usuarioDao(),
                    apiService = RetrofitClient.apiService
                )
                return UsuarioViewModel(repository) as T
            }
        }
    }
}
