package com.example.myapplication.repository

import com.example.myapplication.model.Usuario
import com.example.myapplication.model.UsuarioDao
import com.example.myapplication.network.ApiService
import com.example.myapplication.network.dto.LoginResponseDto
import com.example.myapplication.network.dto.UsuarioDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Pruebas unitarias para [UsuarioRepository].
 * Valida registro con contraseña propia, autenticación remota contra Spring Boot/MySQL (BCrypt)
 * y respaldo offline en Room verificando estrictamente la contraseña de cada usuario.
 */
class UsuarioRepositoryTest {

    private lateinit var usuarioDao: UsuarioDao
    private lateinit var apiService: ApiService
    private lateinit var repository: UsuarioRepository

    private val usuarioPrueba = Usuario(
        id = 1,
        nombre = "Felipe",
        apellido = "Letelier",
        nacionalidad = "Chilena",
        telefono = "987654321",
        correo = "felipe@sanjoaquin.cl",
        edad = 25,
        password = "clavePropia2026"
    )

    @Before
    fun setUp() {
        usuarioDao = mockk(relaxed = true)
        apiService = mockk()
        repository = UsuarioRepository(usuarioDao, apiService)
    }

    @Test
    fun `registrarUsuario sincroniza con servidor y conserva contrasena propia para respaldo en Room`() = runTest {
        val respuestaServidorSinPassword = UsuarioDto.fromDomain(usuarioPrueba).copy(password = null)
        coEvery { apiService.registrarUsuario(any()) } returns respuestaServidorSinPassword
        coEvery { usuarioDao.insertarUsuario(any()) } returns 1L

        val resultado = repository.registrarUsuario(usuarioPrueba.copy(id = 0))

        assertTrue(resultado.isSuccess)
        assertEquals("clavePropia2026", resultado.getOrThrow().password)
        assertEquals(1, repository.usuariosFlow.value.size)
        coVerify(exactly = 1) {
            usuarioDao.insertarUsuario(match { it.correo == "felipe@sanjoaquin.cl" && it.password == "clavePropia2026" })
        }
    }

    @Test
    fun `registrarUsuario hace fallback a Room cuando backend falla conservando contrasena`() = runTest {
        coEvery { apiService.registrarUsuario(any()) } throws IOException("Backend apagado")
        coEvery { usuarioDao.insertarUsuario(any()) } returns 7L

        val resultado = repository.registrarUsuario(usuarioPrueba.copy(id = 0)).getOrThrow()

        assertEquals(7, resultado.id)
        assertEquals("clavePropia2026", resultado.password)
        assertEquals("felipe@sanjoaquin.cl", repository.usuariosFlow.value.first().correo)
    }

    @Test
    fun `iniciarSesion respeta veredicto del backend y rechaza contrasena incorrecta remota`() = runTest {
        coEvery { apiService.iniciarSesion(any()) } returns LoginResponseDto(
            autenticado = true,
            usuario = UsuarioDto.fromDomain(usuarioPrueba).copy(password = null)
        )
        assertTrue(repository.iniciarSesion("felipe@sanjoaquin.cl", "clavePropia2026").getOrThrow())

        coEvery { apiService.iniciarSesion(any()) } returns LoginResponseDto(
            autenticado = false,
            mensaje = "Contraseña inválida"
        )
        assertFalse(repository.iniciarSesion("felipe@sanjoaquin.cl", "incorrecta").getOrThrow())
    }

    @Test
    fun `iniciarSesion en modo offline valida contrasena propia en Room y rechaza claves incorrectas`() = runTest {
        coEvery { apiService.iniciarSesion(any()) } throws IOException("Sin red")
        coEvery { usuarioDao.obtenerTodos() } returns listOf(
            UsuarioRepository.USUARIO_DEMO_INICIAL.copy(id = 1),
            usuarioPrueba.copy(id = 2)
        )

        // Login exitoso con usuario nuevo y su propia contraseña
        assertTrue(repository.iniciarSesion("felipe@sanjoaquin.cl", "clavePropia2026").getOrThrow())
        // Rechazo de contraseña incorrecta para usuario nuevo
        assertFalse(repository.iniciarSesion("felipe@sanjoaquin.cl", "123").getOrThrow())
        // Login con cuenta demo precargada y rechazo con clave errónea
        assertTrue(repository.iniciarSesion("admin", "123").getOrThrow())
        assertFalse(repository.iniciarSesion("admin", "claveErronea").getOrThrow())
    }

    @Test
    fun `buscarPorCorreo consulta Room o cache en memoria`() = runTest {
        coEvery { usuarioDao.buscarPorCorreo("felipe@sanjoaquin.cl") } returns usuarioPrueba

        val encontrado = repository.buscarPorCorreo("felipe@sanjoaquin.cl")
        assertEquals("Felipe", encontrado?.nombre)
    }
}
