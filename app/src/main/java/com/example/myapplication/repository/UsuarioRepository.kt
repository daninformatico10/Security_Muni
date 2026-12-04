package com.example.myapplication.repository

import com.example.myapplication.model.Usuario
import com.example.myapplication.model.UsuarioDao
import com.example.myapplication.network.ApiService
import com.example.myapplication.network.dto.LoginRequestDto
import com.example.myapplication.network.dto.UsuarioDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositorio para la gestión integral de usuarios en `Security_Muni`.
 *
 * Actúa como única fuente de verdad (Single Source of Truth) combinando:
 * - Persistencia y autenticación remota vía Retrofit ([ApiService] + MySQL / BCrypt).
 * - Respaldo local persistente en Room SQLite ([UsuarioDao]) validando la contraseña propia de cada usuario.
 * - Cuenta inicial de demostración (`admin` / `123`) sembrada únicamente cuando la base local está vacía.
 */
class UsuarioRepository(
    private val usuarioDao: UsuarioDao? = null,
    private val apiService: ApiService? = null
) {

    private val _usuariosFlow = MutableStateFlow<List<Usuario>>(emptyList())

    /** Flujo reactivo de usuarios registrados observable desde los ViewModels. */
    val usuariosFlow: StateFlow<List<Usuario>> = _usuariosFlow.asStateFlow()

    /**
     * Registra un usuario intentando sincronizar con el microservicio Spring Boot (`POST /api/usuarios`)
     * y persistiendo en Room SQLite con su contraseña para permitir acceso en modo offline.
     */
    suspend fun registrarUsuario(usuario: Usuario): Result<Usuario> {
        val usuarioSincronizado = try {
            apiService?.registrarUsuario(UsuarioDto.fromDomain(usuario))
                ?.toDomain(fallbackPassword = usuario.password)
                ?: usuario
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Si el servidor Spring Boot está apagado, se conserva el usuario localmente con su contraseña
            usuario
        }

        val idGenerado = insertarUsuario(usuarioSincronizado)
        val usuarioFinal = if (usuarioSincronizado.id == 0 && idGenerado > 0L) {
            usuarioSincronizado.copy(id = idGenerado.toInt())
        } else {
            usuarioSincronizado
        }
        return Result.success(usuarioFinal)
    }

    /**
     * Inserta un usuario en Room (si está configurado) y actualiza el flujo reactivo en memoria.
     */
    suspend fun insertarUsuario(usuario: Usuario): Long {
        val idRoom = usuarioDao?.insertarUsuario(usuario) ?: 0L
        val usuarioConId = when {
            usuario.id != 0 -> usuario
            idRoom > 0L -> usuario.copy(id = idRoom.toInt())
            else -> usuario.copy(id = (_usuariosFlow.value.maxOfOrNull { it.id } ?: 0) + 1)
        }

        _usuariosFlow.value = _usuariosFlow.value
            .filterNot { it.correo.equals(usuarioConId.correo, ignoreCase = true) && usuarioConId.correo.isNotBlank() } +
            usuarioConId

        return usuarioConId.id.toLong()
    }

    /**
     * Obtiene todos los usuarios registrados desde Room y sincroniza el flujo en memoria.
     * Si la tabla local está vacía, siembra la cuenta inicial de demostración (`admin` / `123`).
     */
    suspend fun obtenerTodos(): List<Usuario> {
        val desdeRoom = usuarioDao?.obtenerTodos().orEmpty()
        if (desdeRoom.isNotEmpty()) {
            _usuariosFlow.value = desdeRoom
            return desdeRoom
        }

        if (_usuariosFlow.value.isEmpty()) {
            insertarUsuario(USUARIO_DEMO_INICIAL)
        }
        return _usuariosFlow.value
    }

    /**
     * Busca un usuario registrado por su correo electrónico.
     */
    suspend fun buscarPorCorreo(correo: String): Usuario? {
        return usuarioDao?.buscarPorCorreo(correo)
            ?: _usuariosFlow.value.find { it.correo.equals(correo, ignoreCase = true) }
    }

    /**
     * Valida credenciales contra el microservicio remoto (`POST /api/usuarios/login`).
     * Si el servidor responde, se respeta estrictamente su veredicto BCrypt.
     * Solo ante fallo de red (modo offline) valida usuario/correo y contraseña propia contra Room.
     */
    suspend fun iniciarSesion(credencial: String, contrasena: String): Result<Boolean> {
        val credencialLimpia = credencial.trim()
        val contrasenaLimpia = contrasena.trim()

        // 1. Autenticación remota contra Spring Boot + MySQL (BCrypt)
        if (apiService != null) {
            try {
                val respuesta = apiService.iniciarSesion(
                    LoginRequestDto(credencial = credencialLimpia, contrasena = contrasenaLimpia)
                )
                if (respuesta.autenticado) {
                    respuesta.usuario?.let { dto ->
                        insertarUsuario(dto.toDomain(fallbackPassword = contrasenaLimpia))
                    }
                    return Result.success(true)
                }
                return Result.success(false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fallback transparente a Room cuando el microservicio no está disponible
            }
        }

        // 2. Respaldo offline en Room: cada usuario debe coincidir con su propia contraseña almacenada
        val usuariosLocales = obtenerTodos()
        val usuarioEncontrado = usuariosLocales.find {
            it.nombre.equals(credencialLimpia, ignoreCase = true) ||
                it.correo.equals(credencialLimpia, ignoreCase = true)
        }

        val autenticadoLocal = usuarioEncontrado != null &&
            usuarioEncontrado.password.isNotEmpty() &&
            usuarioEncontrado.password == contrasenaLimpia

        return Result.success(autenticadoLocal)
    }

    companion object {
        const val DEMO_USERNAME = "admin"
        const val DEMO_PASSWORD = "123"

        /** Cuenta inicial de demostración precargada cuando la base de datos está vacía. */
        val USUARIO_DEMO_INICIAL = Usuario(
            nombre = DEMO_USERNAME,
            apellido = "Seguridad Municipal",
            nacionalidad = "Chilena",
            telefono = "+56225550000",
            correo = "admin@sanjoaquin.cl",
            edad = 35,
            password = DEMO_PASSWORD,
            aceptaTerminos = true,
            quiereNotificaciones = true
        )
    }
}
