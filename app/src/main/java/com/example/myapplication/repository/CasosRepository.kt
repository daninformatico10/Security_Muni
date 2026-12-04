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
 * Resultado de una operación de sincronización entre el microservicio Spring Boot
 * y la base de datos local Room.
 *
 * @property datos Valor obtenido tras la operación.
 * @property sincronizadoConServidor `true` si respondió el microservicio Spring Boot;
 * `false` si se utilizó el respaldo offline de Room.
 * @property mensaje Mensaje descriptivo del estado de sincronización para la UI.
 */
data class ResultadoOperacion<T>(
    val datos: T,
    val sincronizadoConServidor: Boolean,
    val mensaje: String
)

/**
 * Repositorio principal para la gestión de incidentes de seguridad comunal ([CasoSeguridad]),
 * condiciones climáticas (Open-Meteo) y geocodificación inversa (Nominatim).
 *
 * Implementa tolerancia a fallos y respaldo offline con Room ([CasoDao]) ante indisponibilidad
 * del servidor Spring Boot.
 */
class CasosRepository(
    private val casoDao: CasoDao,
    private val apiService: ApiService,
    private val climaApiService: ClimaApiService,
    private val geocodingApiService: GeocodingApiService
) {

    /**
     * Obtiene el listado de casos de seguridad desde `GET /api/casos`.
     * Si el backend no responde, lee desde Room o siembra los casos iniciales de San Joaquín.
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
     * Consulta el detalle actualizado de un incidente (`GET /api/casos/{id}`),
     * con respaldo en Room SQLite.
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
     * Registra un nuevo caso en Room y lo envía al microservicio (`POST /api/casos`).
     */
    suspend fun crearCaso(caso: CasoSeguridad): Result<ResultadoOperacion<CasoSeguridad>> {
        casoDao.insertarCaso(caso)
        return try {
            val creadoRemoto = apiService.crearCaso(CasoDto.fromDomain(caso)).toDomain()
            casoDao.insertarCaso(creadoRemoto)
            Result.success(
                ResultadoOperacion(
                    datos = creadoRemoto,
                    sincronizadoConServidor = true,
                    mensaje = "Incidente registrado y sincronizado con el servidor"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(
                ResultadoOperacion(
                    datos = caso,
                    sincronizadoConServidor = false,
                    mensaje = "Incidente guardado localmente (servidor fuera de línea)"
                )
            )
        }
    }

    /**
     * Actualiza un caso existente (estado o datos) en Room y vía `PUT /api/casos/{id}`.
     */
    suspend fun actualizarCaso(caso: CasoSeguridad): Result<ResultadoOperacion<CasoSeguridad>> {
        casoDao.insertarCaso(caso)
        return try {
            val actualizadoRemoto = apiService.actualizarCaso(caso.id, CasoDto.fromDomain(caso)).toDomain()
            casoDao.insertarCaso(actualizadoRemoto)
            Result.success(
                ResultadoOperacion(
                    datos = actualizadoRemoto,
                    sincronizadoConServidor = true,
                    mensaje = "Estado actualizado en el servidor"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(
                ResultadoOperacion(
                    datos = caso,
                    sincronizadoConServidor = false,
                    mensaje = "Estado actualizado localmente (Room)"
                )
            )
        }
    }

    /**
     * Elimina un reporte de la base local y solicita su borrado remoto (`DELETE /api/casos/{id}`).
     */
    suspend fun eliminarCaso(id: String): Result<ResultadoOperacion<Unit>> {
        casoDao.eliminarPorId(id)
        return try {
            val respuesta = apiService.eliminarCaso(id)
            val sincronizado = respuesta.isSuccessful
            Result.success(
                ResultadoOperacion(
                    datos = Unit,
                    sincronizadoConServidor = sincronizado,
                    mensaje = if (sincronizado) {
                        "Reporte eliminado del servidor y dispositivo"
                    } else {
                        "Reporte eliminado localmente (código ${respuesta.code()})"
                    }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(
                ResultadoOperacion(
                    datos = Unit,
                    sincronizadoConServidor = false,
                    mensaje = "Reporte eliminado localmente (servidor fuera de línea)"
                )
            )
        }
    }

    /**
     * Consume la API pública Open-Meteo (`GET v1/forecast`) para informar el clima actual
     * de San Joaquín sin interferir con los datos locales ni el backend propio.
     */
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

    /**
     * Consume la API pública Nominatim OpenStreetMap (`GET reverse`) para obtener la dirección
     * exacta a partir de coordenadas capturadas por GPS o mapa.
     */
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
                id = "CASO-001",
                titulo = "Intento de robo en Av. Las Industrias",
                descripcion = "Individuo sospechoso intentó forzar la chapa de un vehículo estacionado frente al N° 4500.",
                categoria = CategoriaCaso.ROBO,
                latitud = -33.4831,
                longitud = -70.6272,
                fotoUri = null,
                estado = "Pendiente"
            ),
            CasoSeguridad(
                id = "CASO-002",
                titulo = "Ruidos molestos en pasaje Los Olivos",
                descripcion = "Música a alto volumen y alteración del orden público pasadas las 02:00 AM.",
                categoria = CategoriaCaso.RUIDOS_MOLESTOS,
                latitud = -33.4880,
                longitud = -70.6210,
                fotoUri = null,
                estado = "En evaluación"
            ),
            CasoSeguridad(
                id = "CASO-003",
                titulo = "Colisión leve en Av. Santa Rosa",
                descripcion = "Choque por alcance en la intersección con Salvador Allende. Sin heridos graves.",
                categoria = CategoriaCaso.ACCIDENTE,
                latitud = -33.4910,
                longitud = -70.6350,
                fotoUri = null,
                estado = "Pendiente"
            )
        )
    }
}
