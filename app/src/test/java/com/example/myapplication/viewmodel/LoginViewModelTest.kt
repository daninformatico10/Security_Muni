package com.example.myapplication.viewmodel

import com.example.myapplication.MainDispatcherRule
import com.example.myapplication.data.SessionStorage
import com.example.myapplication.repository.UsuarioRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias para [LoginViewModel].
 * Valida reglas de campos obligatorios, inicio de sesión con usuarios registrados con contraseña
 * propia, rechazo de contraseñas incorrectas y persistencia en [SessionStorage].
 */
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var sessionStorage: SessionStorage

    @Before
    fun setUp() {
        usuarioRepository = mockk(relaxed = true)
        sessionStorage = mockk(relaxed = true)
        every { sessionStorage.isLoggedIn() } returns false
        every { sessionStorage.getUsername() } returns null
    }

    @Test
    fun `estado inicial refleja sesion previa y nombre almacenado en SessionStorage`() {
        every { sessionStorage.isLoggedIn() } returns true
        every { sessionStorage.getUsername() } returns "camila@sanjoaquin.cl"
        val viewModel = LoginViewModel(usuarioRepository, sessionStorage)

        assertTrue(viewModel.uiState.value.isLoginSuccessful)
        assertEquals("camila@sanjoaquin.cl", viewModel.uiState.value.loggedInUsername)
    }

    @Test
    fun `login con campos vacios emite errores de validacion y no consulta repositorio`() {
        val viewModel = LoginViewModel(usuarioRepository, sessionStorage)

        viewModel.login()

        val state = viewModel.uiState.value
        assertEquals("El nombre de usuario es obligatorio", state.usernameError)
        assertEquals("La contraseña es obligatoria", state.passwordError)
        assertFalse(state.isLoginSuccessful)
        coVerify(exactly = 0) { usuarioRepository.iniciarSesion(any(), any()) }
    }

    @Test
    fun `login exitoso con usuario nuevo y su contrasena propia guarda sesion activa`() {
        coEvery { usuarioRepository.iniciarSesion("camila@sanjoaquin.cl", "miClave2026") } returns Result.success(true)
        every { sessionStorage.getUsername() } returns "camila@sanjoaquin.cl"
        val viewModel = LoginViewModel(usuarioRepository, sessionStorage)

        viewModel.onUsernameChanged(" camila@sanjoaquin.cl ")
        viewModel.onPasswordChanged(" miClave2026 ")
        viewModel.login()

        val state = viewModel.uiState.value
        assertTrue(state.isLoginSuccessful)
        assertEquals("camila@sanjoaquin.cl", state.loggedInUsername)
        assertFalse(state.isLoading)
        assertNull(state.usernameError)
        assertNull(state.passwordError)
        assertNull(state.generalError)
        verify(exactly = 1) { sessionStorage.saveSession("camila@sanjoaquin.cl") }
    }

    @Test
    fun `login con contrasena incorrecta rechaza acceso y muestra mensaje de error`() {
        coEvery { usuarioRepository.iniciarSesion("camila@sanjoaquin.cl", "claveErronea") } returns Result.success(false)
        val viewModel = LoginViewModel(usuarioRepository, sessionStorage)

        viewModel.onUsernameChanged("camila@sanjoaquin.cl")
        viewModel.onPasswordChanged("claveErronea")
        viewModel.login()

        val state = viewModel.uiState.value
        assertFalse(state.isLoginSuccessful)
        assertFalse(state.isLoading)
        assertEquals("Verifica tu contraseña", state.passwordError)
        assertEquals("Credenciales incorrectas. Verifica tus datos o regístrate primero.", state.generalError)
        verify(exactly = 0) { sessionStorage.saveSession(any()) }
    }

    @Test
    fun `logout y resetState limpian sesion y reinician estado del formulario`() {
        val viewModel = LoginViewModel(usuarioRepository, sessionStorage)
        viewModel.onUsernameChanged("camila@sanjoaquin.cl")
        viewModel.onPasswordChanged("miClave2026")

        viewModel.logout()
        verify(exactly = 1) { sessionStorage.clearSession() }
        assertEquals(LoginUiState(), viewModel.uiState.value)

        viewModel.onUsernameChanged("vecino")
        viewModel.resetState()
        assertEquals(LoginUiState(), viewModel.uiState.value)
    }
}
