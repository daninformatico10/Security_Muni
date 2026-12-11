package com.example.myapplication.repository

import com.example.myapplication.model.CasoDao
import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.example.myapplication.model.ClimaComunal
import com.example.myapplication.network.ApiService
import com.example.myapplication.network.ClimaApiService
import com.example.myapplication.network.GeocodingApiService
import com.example.myapplication.network.dto.CasoDto
import kotlinx.coroutines.CancellationException

/**
 * Resultado de una operación de sincronización entre el backend externo en Docker
 * y la caché local Room.
 */
data class ResultadoOperacion<T>(
    val datos: T,
    val sincronizadoConServidor: Boolean,
    val mensaje: String
)

/**
 * Repositorio principal para la gestión CRUD de casos de seguridad comunal ([CasoSeguridad])
 * contra la API REST externa en Docker (`http://10.0.2.2:8080/`), usando Room como caché de respaldo.
 */
class CasosRepository(
    private val casoDao: CasoDao,
    private val apiService: ApiService,
    private val climaApiService: ClimaApiService,
    private val geocodingApiService: GeocodingApiService
) {

    /**
     * Lista y refresca los casos desde `GET /api/casos` en la base de datos externa.
     */
    suspend fun obtenerCasos(): Result<ResultadoOperacion<List<CasoSeguridad>>> {
        return try {
            val remotos = apiService.obtenerCasos().map { it.toDomain() }
            casoDao.eliminarTodos()
            casoDao.insertarTodos(remotos)
            Result.success(
                ResultadoOperacion(
                    datos = remotos,
                    sincronizadoConServidor = true,
                    mensaje = "Sincronizado con el servidor municipal"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            val locales = casoDao.obtenerTodos()
            val casosDisponibles = if (locales.isNotEmpty()) {
                locales
            } else {
                casoDao.insertarTodos(CASOS_INICIALES)
                CASOS_INICIALES
            }
            Result.success(
                ResultadoOperacion(
                    datos = casosDisponibles,
                    sincronizadoConServidor = false,
                    mensaje = "Modo sin conexión: mostrando reportes guardados"
                )
            )
        }
    }

    /**
     * Consulta el detalle actualizado de un incidente (`GET /api/casos/{id}`).
     */
    suspend fun obtenerDetalleCaso(id: String): Result<CasoSeguridad> {
        return try {
            val remoto = apiService.obtenerCasoPorId(id).toDomain()
            casoDao.insertarCaso(remoto)
            Result.success(remoto)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val local = casoDao.obtenerPorId(id)
            if (local != null) {
                Result.success(local)
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Crea un nuevo caso enviándolo a la base de datos externa (`POST /api/casos`)
     * y actualizando la caché local Room.
     */
    suspend fun crearCaso(caso: CasoSeguridad): Result<ResultadoOperacion<CasoSeguridad>> {
        return try {
            val creadoRemoto = apiService.crearCaso(CasoDto.fromDomain(caso)).toDomain()
            casoDao.insertarCaso(creadoRemoto)
            Result.success(
                ResultadoOperacion(
                    datos = creadoRemoto,
                    sincronizadoConServidor = true,
                    mensaje = "Caso guardado en servidor"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            casoDao.insertarCaso(caso)
            Result.success(
                ResultadoOperacion(
                    datos = caso,
                    sincronizadoConServidor = false,
                    mensaje = "Sin conexión al servidor: caso respaldado localmente"
                )
            )
        }
    }

    /**
     * Actualiza un caso existente (edición o cambio de estado) vía `PUT /api/casos/{id}`.
     */
    suspend fun actualizarCaso(
        caso: CasoSeguridad,
        esCambioDeEstado: Boolean = false
    ): Result<ResultadoOperacion<CasoSeguridad>> {
        return try {
            val actualizadoRemoto = apiService.actualizarCaso(caso.id, CasoDto.fromDomain(caso)).toDomain()
            casoDao.insertarCaso(actualizadoRemoto)
            val msg = if (esCambioDeEstado) {
                "Estado actualizado en servidor"
            } else {
                "Caso actualizado en servidor"
            }
            Result.success(
                ResultadoOperacion(
                    datos = actualizadoRemoto,
                    sincronizadoConServidor = true,
                    mensaje = msg
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            casoDao.insertarCaso(caso)
            Result.success(
                ResultadoOperacion(
                    datos = caso,
                    sincronizadoConServidor = false,
                    mensaje = "Sin conexión al servidor: cambio guardado localmente"
                )
            )
        }
    }

    /**
     * Elimina un caso de la base de datos externa (`DELETE /api/casos/{id}`) y de Room.
     */
    suspend fun eliminarCaso(id: String): Result<ResultadoOperacion<Unit>> {
        return try {
            val respuesta = apiService.eliminarCaso(id)
            casoDao.eliminarPorId(id)
            val sincronizado = respuesta.isSuccessful
            Result.success(
                ResultadoOperacion(
                    datos = Unit,
                    sincronizadoConServidor = sincronizado,
                    mensaje = if (sincronizado) {
                        "Caso eliminado de la base de datos"
                    } else {
                        "Error HTTP ${respuesta.code()}: eliminado localmente"
                    }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            casoDao.eliminarPorId(id)
            Result.success(
                ResultadoOperacion(
                    datos = Unit,
                    sincronizadoConServidor = false,
                    mensaje = "Sin conexión al servidor: eliminado en caché local"
                )
            )
        }
    }

    suspend fun obtenerClimaComunal(
        latitud: Double = LATITUD_SAN_JOAQUIN,
        longitud: Double = LONGITUD_SAN_JOAQUIN
    ): Result<ClimaComunal> {
        return try {
            val respuesta = climaApiService.obtenerClimaActual(
                latitude = latitud,
                longitude = longitud
            )
            val actual = respuesta.currentWeather
                ?: return Result.failure(IllegalStateException("Respuesta climática sin datos actuales"))

            val descripcion = interpretarCodigoClima(actual.weathercode)
            val alerta = if (actual.weathercode >= 51 || actual.windspeed >= 30.0) {
                "Precaución en patrullaje por condiciones adversas"
            } else {
                "Condiciones óptimas para patrullaje preventivo"
            }
            Result.success(
                ClimaComunal(
                    temperaturaCelsius = actual.temperature,
                    velocidadVientoKmh = actual.windspeed,
                    descripcionClima = descripcion,
                    alertaPatrullaje = alerta
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerDireccionCoordenadas(
        latitud: Double,
        longitud: Double
    ): Result<String> {
        return try {
            val respuesta = geocodingApiService.obtenerDireccionDesdeCoordenadas(
                latitud = latitud,
                longitud = longitud
            )
            Result.success(respuesta.formatearDireccionCorta())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun interpretarCodigoClima(codigo: Int): String = when (codigo) {
        0 -> "Cielo despejado"
        in 1..3 -> "Parcialmente nublado"
        in 45..48 -> "Niebla o bruma"
        in 51..67 -> "Llovizna / Lluvia"
        in 71..77 -> "Nieve"
        in 80..82 -> "Chubascos"
        in 95..99 -> "Tormenta eléctrica"
        else -> "Condición variable"
    }

    companion object {
        const val LATITUD_SAN_JOAQUIN = -33.4852
        const val LONGITUD_SAN_JOAQUIN = -70.6258

        val CASOS_INICIALES = listOf(
            CasoSeguridad(
                id = "CASO-101",
                titulo = "Vehículo sospechoso en Av. Las Industrias",
                descripcion = "Reporte vecinal anonimizado: automóvil detenido frente a acceso peatonal del sector norte.",
                categoria = CategoriaCaso.ROBO,
                latitud = -33.4831,
                longitud = -70.6272,
                fotoUri = null,
                estado = "Pendiente",
                fechaRegistro = "11/12/2026 11:40"
            ),
            CasoSeguridad(
                id = "CASO-102",
                titulo = "Ruidos molestos en plaza interior Los Olivos",
                descripcion = "Aviso preventivo nocturno por música amplificada en espacio público.",
                categoria = CategoriaCaso.RUIDOS_MOLESTOS,
                latitud = -33.4880,
                longitud = -70.6210,
                fotoUri = null,
                estado = "En Proceso",
                fechaRegistro = "11/12/2026 10:15"
            ),
            CasoSeguridad(
                id = "CASO-103",
                titulo = "Alcance vehicular leve en Av. Santa Rosa",
                descripcion = "Colisión menor en intersección Salvador Allende sin lesionados. Tránsito despejado.",
                categoria = CategoriaCaso.ACCIDENTE,
                latitud = -33.4910,
                longitud = -70.6350,
                fotoUri = null,
                estado = "Resuelto",
                fechaRegistro = "11/12/2026 09:05"
            )
        )
    }
}
