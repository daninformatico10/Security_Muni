package com.example.myapplication.viewmodel

import com.example.myapplication.MainDispatcherRule
import com.example.myapplication.model.Usuario
import com.example.myapplication.repository.UsuarioRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias exhaustivas para [UsuarioViewModel].
 * Verifican carga inicial, validación reactiva de contraseña propia y confirmación,
 * prevención de correos duplicados y emisión del usuario persistido con su ID real.
 */
class UsuarioViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: UsuarioRepository

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.usuariosFlow } returns MutableStateFlow(emptyList())
        coEvery { repository.buscarPorCorreo(any()) } returns null
        coEvery { repository.registrarUsuario(any()) } answers {
            Result.success(firstArg<Usuario>().copy(id = 15))
        }
    }

    @Test
    fun `al inicializar consulta obtenerTodos y reporta errores iniciales incluyendo contrasena`() {
        val viewModel = UsuarioViewModel(repository)

        coVerify(exactly = 1) { repository.obtenerTodos() }
        assertFalse(viewModel.isFormValid())
        assertEquals("El nombre es obligatorio", viewModel.errors.value.nombre)
        assertEquals("El correo es obligatorio", viewModel.errors.value.correo)
        assertEquals("Edad entre 18 y 99", viewModel.errors.value.edad)
        assertEquals("La contraseña es obligatoria", viewModel.errors.value.password)
        assertEquals("Debes confirmar la contraseña", viewModel.errors.value.confirmarPassword)
        assertEquals("Debes aceptar los términos", viewModel.errors.value.terminos)
    }

    @Test
    fun `validacion reactiva detecta longitud minima y contrasenas que no coinciden`() {
        val viewModel = UsuarioViewModel(repository)

        viewModel.onNombreChange("Camila")
        viewModel.onCorreoChange("camila@sanjoaquin.cl")
        viewModel.onEdadChange(27)
        viewModel.onAceptaTerminosChange(true)

        // Contraseña demasiado corta (< 6 caracteres)
        viewModel.onPasswordChange("12345")
        viewModel.onConfirmarPasswordChange("12345")
        assertFalse(viewModel.isFormValid())
        assertEquals("La contraseña debe tener al menos 6 caracteres", viewModel.errors.value.password)

        // Contraseña válida pero confirmación distinta
        viewModel.onPasswordChange("segura2026")
        viewModel.onConfirmarPasswordChange("otraClave2026")
        assertFalse(viewModel.isFormValid())
        assertNull(viewModel.errors.value.password)
        assertEquals("Las contraseñas no coinciden", viewModel.errors.value.confirmarPassword)

        // Confirmación coincidente
        viewModel.onConfirmarPasswordChange("segura2026")
        assertTrue(viewModel.isFormValid())
        assertNull(viewModel.errors.value.confirmarPassword)
    }

    @Test
    fun `guardarUsuario bloquea correos duplicados consultando buscarPorCorreo`() {
        val usuarioExistente = Usuario(
            id = 3,
            nombre = "German",
            correo = "german@sanjoaquin.cl",
            edad = 24,
            password = "claveExistente"
        )
        coEvery { repository.buscarPorCorreo("german@sanjoaquin.cl") } returns usuarioExistente

        val viewModel = UsuarioViewModel(repository)
        viewModel.onNombreChange("German Felipe")
        viewModel.onCorreoChange("german@sanjoaquin.cl")
        viewModel.onEdadChange(24)
        viewModel.onPasswordChange("nuevaClave123")
        viewModel.onConfirmarPasswordChange("nuevaClave123")
        viewModel.onAceptaTerminosChange(true)

        val iniciado = viewModel.guardarUsuario()

        assertTrue(iniciado)
        assertEquals("Este correo ya está registrado", viewModel.errors.value.correo)
        assertNull(viewModel.ultimoUsuarioRegistrado.value)
        coVerify(exactly = 0) { repository.registrarUsuario(any()) }
    }

    @Test
    fun `guardarUsuario persiste usuario con su contrasena propia y emite ID real en StateFlow`() {
        val viewModel = UsuarioViewModel(repository)
        viewModel.onNombreChange("  German Felipe  ")
        viewModel.onApellidoChange("  Letelier Muñoz  ")
        viewModel.onNacionalidadChange("   ")
        viewModel.onTelefonoChange(" +56912345678 ")
        viewModel.onCorreoChange("  german.letelier@duocuc.cl ")
        viewModel.onEdadChange(24)
        viewModel.onPasswordChange("miSecreto2026")
        viewModel.onConfirmarPasswordChange("miSecreto2026")
        viewModel.onAceptaTerminosChange(true)
        viewModel.onQuiereNotificacionesChange(true)

        val iniciado = viewModel.guardarUsuario()

        assertTrue(iniciado)
        val confirmado = viewModel.ultimoUsuarioRegistrado.value
        assertNotNull(confirmado)
        assertEquals(15, confirmado?.id)
        assertEquals("miSecreto2026", confirmado?.password)
        assertEquals("Chilena", confirmado?.nacionalidad)
        assertFalse(confirmado!!.mostrarInfo().contains("miSecreto2026"))
        coVerify(exactly = 1) {
            repository.registrarUsuario(match { it.correo == "german.letelier@duocuc.cl" && it.password == "miSecreto2026" })
        }

        viewModel.consumirConfirmacionRegistro()
        assertNull(viewModel.ultimoUsuarioRegistrado.value)
    }
}
