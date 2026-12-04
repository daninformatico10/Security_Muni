package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.myapplication.data.SessionManager
import com.example.myapplication.data.SessionStorage
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.network.RetrofitClient
import com.example.myapplication.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado inmutable de la interfaz de usuario para la pantalla de inicio de sesión.
 *
 * @property usernameInput Texto ingresado por el usuario (nombre o correo).
 * @property passwordInput Contraseña ingresada.
 * @property usernameError Error de validación del campo usuario.
 * @property passwordError Error de validación del campo contraseña.
 * @property generalError Mensaje de error general ante credenciales inválidas.
 * @property isLoading Indica si hay una solicitud de autenticación en curso.
 * @property isLoginSuccessful Indica si la autenticación fue exitosa y la sesión está activa.
 * @property loggedInUsername Identificador del usuario con sesión activa recuperado desde [SessionStorage].
 */
data class LoginUiState(
    val usernameInput: String = "",
    val passwordInput: String = "",
    val usernameError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isLoginSuccessful: Boolean = false,
    val loggedInUsername: String? = null,
)

/**
 * ViewModel encargado de la autenticación y gestión de sesión de `Security_Muni`.
 *
 * Se comunica únicamente con [UsuarioRepository] y [SessionStorage], manteniendo
 * la vista desacoplada de reglas de negocio y persistencia.
 */
class LoginViewModel(
    private val usuarioRepository: UsuarioRepository,
    private val sessionStorage: SessionStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(
            isLoginSuccessful = sessionStorage.isLoggedIn(),
            loggedInUsername = if (sessionStorage.isLoggedIn()) sessionStorage.getUsername() else null
        )
    )

    /** Flujo reactivo observado por `LoginScreen` y `MainActivity`. */
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /** Actualiza el campo de usuario y limpia errores previos. */
    fun onUsernameChanged(newUsername: String) {
        _uiState.update { currentState ->
            currentState.copy(
                usernameInput = newUsername,
                usernameError = null,
                generalError = null,
                isLoginSuccessful = false,
            )
        }
    }

    /** Actualiza el campo de contraseña y limpia errores previos. */
    fun onPasswordChanged(newPassword: String) {
        _uiState.update { currentState ->
            currentState.copy(
                passwordInput = newPassword,
                passwordError = null,
                generalError = null,
                isLoginSuccessful = false,
            )
        }
    }

    /**
     * Valida campos obligatorios y ejecuta la autenticación mediante [UsuarioRepository].
     * Soporta el microservicio Spring Boot (`POST /api/usuarios/login`) y respaldo local.
     */
    fun login() {
        val currentUsername = _uiState.value.usernameInput.trim()
        val currentPassword = _uiState.value.passwordInput.trim()

        val usernameErr = if (currentUsername.isEmpty()) {
            "El nombre de usuario es obligatorio"
        } else null

        val passwordErr = if (currentPassword.isEmpty()) {
            "La contraseña es obligatoria"
        } else null

        if (usernameErr != null || passwordErr != null) {
            _uiState.update { currentState ->
                currentState.copy(
                    usernameError = usernameErr,
                    passwordError = passwordErr,
                    generalError = null,
                    isLoginSuccessful = false,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }

        viewModelScope.launch {
            val resultado = usuarioRepository.iniciarSesion(currentUsername, currentPassword)
            val autenticado = resultado.getOrDefault(false)

            if (autenticado) {
                sessionStorage.saveSession(currentUsername)
                val usuarioGuardado = sessionStorage.getUsername() ?: currentUsername
                _uiState.update { currentState ->
                    currentState.copy(
                        usernameError = null,
                        passwordError = null,
                        generalError = null,
                        isLoading = false,
                        isLoginSuccessful = true,
                        loggedInUsername = usuarioGuardado,
                    )
                }
            } else {
                _uiState.update { currentState ->
                    currentState.copy(
                        usernameError = null,
                        passwordError = "Verifica tu contraseña",
                        generalError = "Credenciales incorrectas. Verifica tus datos o regístrate primero.",
                        isLoading = false,
                        isLoginSuccessful = false,
                    )
                }
            }
        }
    }

    /** Cierra la sesión activa y limpia el formulario de acceso. */
    fun logout() {
        sessionStorage.clearSession()
        _uiState.value = LoginUiState()
    }

    /** Reinicia los campos y mensajes de error del formulario. */
    fun resetState() {
        _uiState.value = LoginUiState()
    }

    companion object {
        /** Factory para instanciar [LoginViewModel] con sus dependencias reales en producción. */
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
                val sessionManager = SessionManager(application)
                return LoginViewModel(repository, sessionManager) as T
            }
        }
    }
}
