package com.example.myapplication.repository

import com.example.myapplication.model.CasoDao
import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.example.myapplication.network.ApiService
import com.example.myapplication.network.ClimaApiService
import com.example.myapplication.network.GeocodingApiService
import com.example.myapplication.network.dto.CasoDto
import com.example.myapplication.network.dto.ClimaResponseDto
import com.example.myapplication.network.dto.CurrentWeatherDto
import com.example.myapplication.network.dto.NominatimAddressDto
import com.example.myapplication.network.dto.NominatimResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas unitarias para [CasosRepository].
 * Valida la integración CRUD con Retrofit ([ApiService]), el consumo de APIs externas
 * (Open-Meteo y Nominatim) y el respaldo offline en Room ([CasoDao]) cuando falla la red.
 */
class CasosRepositoryTest {

    private lateinit var casoDao: CasoDao
    private lateinit var apiService: ApiService
    private lateinit var climaApiService: ClimaApiService
    private lateinit var geocodingApiService: GeocodingApiService
    private lateinit var repository: CasosRepository

    private val casoDominio = CasoSeguridad(
        id = "CASO-100",
        titulo = "Portonazo frustrado",
        descripcion = "Patrulla municipal llegó en 3 minutos.",
        categoria = CategoriaCaso.ROBO,
        latitud = -33.4852,
        longitud = -70.6258,
        estado = "Pendiente"
    )

    @Before
    fun setUp() {
        casoDao = mockk(relaxed = true)
        apiService = mockk()
        climaApiService = mockk()
        geocodingApiService = mockk()
        repository = CasosRepository(casoDao, apiService, climaApiService, geocodingApiService)
    }

    @Test
    fun `obtenerCasos sincroniza desde Retrofit y guarda en Room cuando hay conexion`() = runTest {
        coEvery { apiService.obtenerCasos() } returns listOf(CasoDto.fromDomain(casoDominio))

        val resultado = repository.obtenerCasos()

        assertTrue(resultado.isSuccess)
        val operacion = resultado.getOrThrow()
        assertTrue(operacion.sincronizadoConServidor)
        assertEquals(1, operacion.datos.size)
        assertEquals("CASO-100", operacion.datos.first().id)
        coVerify { casoDao.eliminarTodos() }
        coVerify { casoDao.insertarTodos(any()) }
    }

    @Test
    fun `obtenerCasos usa Room como respaldo cuando falla la red y siembra iniciales si esta vacio`() = runTest {
        coEvery { apiService.obtenerCasos() } throws IOException("Timeout backend")
        coEvery { casoDao.obtenerTodos() } returns emptyList()

        val resultadoVacio = repository.obtenerCasos().getOrThrow()
        assertFalse(resultadoVacio.sincronizadoConServidor)
        assertEquals(3, resultadoVacio.datos.size)
        coVerify { casoDao.insertarTodos(CasosRepository.CASOS_INICIALES) }

        coEvery { casoDao.obtenerTodos() } returns listOf(casoDominio)
        val resultadoRoom = repository.obtenerCasos().getOrThrow()
        assertFalse(resultadoRoom.sincronizadoConServidor)
        assertEquals(listOf(casoDominio), resultadoRoom.datos)
    }

    @Test
    fun `obtenerDetalleCaso consulta endpoint remoto y cae a Room si no hay red`() = runTest {
        coEvery { apiService.obtenerCasoPorId("CASO-100") } returns CasoDto.fromDomain(casoDominio)
        val remoto = repository.obtenerDetalleCaso("CASO-100")
        assertTrue(remoto.isSuccess)
        coVerify { casoDao.insertarCaso(casoDominio) }

        coEvery { apiService.obtenerCasoPorId("CASO-100") } throws IOException("Sin red")
        coEvery { casoDao.obtenerPorId("CASO-100") } returns casoDominio
        val local = repository.obtenerDetalleCaso("CASO-100")
        assertTrue(local.isSuccess)
        assertEquals("CASO-100", local.getOrNull()?.id)

        coEvery { casoDao.obtenerPorId("INEXISTENTE") } returns null
        coEvery { apiService.obtenerCasoPorId("INEXISTENTE") } throws IOException("404")
        assertTrue(repository.obtenerDetalleCaso("INEXISTENTE").isFailure)
    }

    @Test
    fun `crearCaso y actualizarCaso funcionan tanto online como en modo offline`() = runTest {
        coEvery { apiService.crearCaso(any()) } returns CasoDto.fromDomain(casoDominio)
        val creadoOnline = repository.crearCaso(casoDominio).getOrThrow()
        assertTrue(creadoOnline.sincronizadoConServidor)

        coEvery { apiService.crearCaso(any()) } throws IOException("Servidor caído")
        val creadoOffline = repository.crearCaso(casoDominio).getOrThrow()
        assertFalse(creadoOffline.sincronizadoConServidor)

        val actualizado = casoDominio.copy(estado = "Resuelto")
        coEvery { apiService.actualizarCaso("CASO-100", any()) } returns CasoDto.fromDomain(actualizado)
        val actOnline = repository.actualizarCaso(actualizado).getOrThrow()
        assertTrue(actOnline.sincronizadoConServidor)
        assertEquals("Resuelto", actOnline.datos.estado)

        coEvery { apiService.actualizarCaso("CASO-100", any()) } throws IOException("Sin red")
        val actOffline = repository.actualizarCaso(actualizado).getOrThrow()
        assertFalse(actOffline.sincronizadoConServidor)
    }

    @Test
    fun `eliminarCaso elimina en Room y maneja respuestas HTTP o fallos de red`() = runTest {
        coEvery { apiService.eliminarCaso("CASO-100") } returns Response.success(Unit)
        val ok = repository.eliminarCaso("CASO-100").getOrThrow()
        assertTrue(ok.sincronizadoConServidor)
        coVerify { casoDao.eliminarPorId("CASO-100") }

        coEvery { apiService.eliminarCaso("CASO-100") } returns Response.error(500, "Error".toResponseBody())
        val errorHttp = repository.eliminarCaso("CASO-100").getOrThrow()
        assertFalse(errorHttp.sincronizadoConServidor)

        coEvery { apiService.eliminarCaso("CASO-100") } throws IOException("Offline")
        val offline = repository.eliminarCaso("CASO-100").getOrThrow()
        assertFalse(offline.sincronizadoConServidor)
    }

    @Test
    fun `obtenerClimaComunal interpreta codigos Open-Meteo y maneja errores`() = runTest {
        coEvery { climaApiService.obtenerClimaActual(any(), any(), any()) } returns ClimaResponseDto(
            currentWeather = CurrentWeatherDto(temperature = 14.0, windspeed = 35.0, weathercode = 61)
        )
        val lluvia = repository.obtenerClimaComunal().getOrThrow()
        assertEquals("Llovizna / Lluvia", lluvia.descripcionClima)
        assertTrue(lluvia.alertaPatrullaje.contains("Precaución"))

        coEvery { climaApiService.obtenerClimaActual(any(), any(), any()) } returns ClimaResponseDto(
            currentWeather = CurrentWeatherDto(temperature = 23.0, windspeed = 8.0, weathercode = 0)
        )
        val despejado = repository.obtenerClimaComunal().getOrThrow()
        assertEquals("Cielo despejado", despejado.descripcionClima)
        assertTrue(despejado.alertaPatrullaje.contains("óptimas"))

        coEvery { climaApiService.obtenerClimaActual(any(), any(), any()) } returns ClimaResponseDto(currentWeather = null)
        assertTrue(repository.obtenerClimaComunal().isFailure)
    }

    @Test
    fun `obtenerDireccionCoordenadas formatea direccion Nominatim correctamente`() = runTest {
        coEvery { geocodingApiService.obtenerDireccionDesdeCoordenadas(any(), any(), any(), any(), any()) } returns NominatimResponseDto(
            displayName = "Av. Santa Rosa 4500, San Joaquín, Santiago",
            address = NominatimAddressDto(
                road = "Av. Santa Rosa",
                houseNumber = "4500",
                suburb = "San Joaquín"
            )
        )
        val dir = repository.obtenerDireccionCoordenadas(-33.4852, -70.6258).getOrThrow()
        assertEquals("Av. Santa Rosa 4500, San Joaquín", dir)

        coEvery { geocodingApiService.obtenerDireccionDesdeCoordenadas(any(), any(), any(), any(), any()) } throws IOException("Sin red")
        assertTrue(repository.obtenerDireccionCoordenadas(-33.4852, -70.6258).isFailure)
    }
}
