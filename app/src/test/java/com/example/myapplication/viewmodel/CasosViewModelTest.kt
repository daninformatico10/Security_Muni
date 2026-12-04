package com.example.myapplication.viewmodel

import com.example.myapplication.MainDispatcherRule
import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.example.myapplication.model.ClimaComunal
import com.example.myapplication.repository.CasosRepository
import com.example.myapplication.repository.ResultadoOperacion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas unitarias exhaustivas para [CasosViewModel].
 * Verifica carga inicial, creación/validación, actualización de estado, eliminación,
 * detalle de incidente y consumo de APIs externas (clima y geocodificación inversa).
 */
class CasosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: CasosRepository
    private val casosEjemplo = listOf(
        CasoSeguridad(
            id = "CASO-001",
            titulo = "Robo en Av. Las Industrias",
            descripcion = "Intento de robo a vehículo estacionado.",
            categoria = CategoriaCaso.ROBO,
            latitud = -33.4831,
            longitud = -70.6272,
            estado = "Pendiente"
        ),
        CasoSeguridad(
            id = "CASO-002",
            titulo = "Ruidos molestos",
            descripcion = "Música elevada en pasaje Los Olivos.",
            categoria = CategoriaCaso.RUIDOS_MOLESTOS,
            estado = "En evaluación"
        )
    )

    private val climaEjemplo = ClimaComunal(
        temperaturaCelsius = 22.5,
        velocidadVientoKmh = 12.0,
        descripcionClima = "Cielo despejado",
        alertaPatrullaje = "Condiciones óptimas para patrullaje preventivo"
    )

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        coEvery { repository.obtenerCasos() } returns Result.success(
            ResultadoOperacion(
                datos = casosEjemplo,
                sincronizadoConServidor = true,
                mensaje = "Sincronizado con el servidor municipal"
            )
        )
        coEvery { repository.obtenerClimaComunal(any(), any()) } returns Result.success(climaEjemplo)
    }

    @Test
    fun `al inicializar carga casos y clima comunal correctamente`() {
        val viewModel = CasosViewModel(repository)

        assertEquals(2, viewModel.casos.value.size)
        assertEquals("CASO-001", viewModel.casos.value.first().id)
        assertEquals("Sincronizado con el servidor municipal", viewModel.estadoSincronizacion.value)
        assertFalse(viewModel.climaState.value.cargando)
        assertEquals(climaEjemplo, viewModel.climaState.value.clima)
        assertNull(viewModel.climaState.value.errorMensaje)
    }

    @Test
    fun `si falla carga de casos y clima actualiza estados de error sin fallar`() {
        coEvery { repository.obtenerCasos() } returns Result.failure(RuntimeException("Fallo DB"))
        coEvery { repository.obtenerClimaComunal(any(), any()) } returns Result.failure(RuntimeException("Sin red"))

        val viewModel = CasosViewModel(repository)

        assertTrue(viewModel.casos.value.isEmpty())
        assertTrue(viewModel.estadoSincronizacion.value?.contains("Fallo DB") == true)
        assertFalse(viewModel.climaState.value.cargando)
        assertNull(viewModel.climaState.value.clima)
        assertEquals("Clima externo no disponible sin conexión", viewModel.climaState.value.errorMensaje)
    }

    @Test
    fun `guardarCasoDesdeFormulario valida titulo y descripcion obligatorios`() {
        val viewModel = CasosViewModel(repository)

        assertFalse(viewModel.guardarCasoDesdeFormulario())
        assertEquals("El título del incidente es obligatorio", viewModel.formularioState.value.mensajeError)

        viewModel.onTituloChanged("Luminaria apagada")
        assertFalse(viewModel.guardarCasoDesdeFormulario())
        assertEquals("La descripción del incidente es obligatoria", viewModel.formularioState.value.mensajeError)
    }

    @Test
    fun `guardarCasoDesdeFormulario crea caso con GPS y foto y llama a repository`() {
        val casoEsperado = casosEjemplo.first()
        coEvery { repository.crearCaso(any()) } returns Result.success(
            ResultadoOperacion(
                datos = casoEsperado,
                sincronizadoConServidor = true,
                mensaje = "Incidente registrado y sincronizado con el servidor"
            )
        )
        coEvery { repository.obtenerDireccionCoordenadas(any(), any()) } returns Result.success("Av. Santa Rosa 123, San Joaquín")

        val viewModel = CasosViewModel(repository)
        viewModel.onTituloChanged("  Vehículo sospechoso  ")
        viewModel.onDescripcionChanged("  Estacionado frente a escuela  ")
        viewModel.onCategoriaSelected(CategoriaCaso.OTRO)
        viewModel.actualizarUbicacionGPS(-33.4852, -70.6258)
        viewModel.actualizarFotoEvidencia("content://com.example.myapplication.provider/cache/foto.jpg")

        val guardado = viewModel.guardarCasoDesdeFormulario()

        assertTrue(guardado)
        assertEquals(3, viewModel.casos.value.size)
        val creado = viewModel.casos.value.first()
        assertTrue(creado.id.startsWith("CASO-"))
        assertEquals("Vehículo sospechoso", creado.titulo)
        assertEquals("Estacionado frente a escuela", creado.descripcion)
        assertEquals(CategoriaCaso.OTRO, creado.categoria)
        assertEquals(-33.4852, creado.latitud)
        assertEquals(-70.6258, creado.longitud)
        assertEquals("content://com.example.myapplication.provider/cache/foto.jpg", creado.fotoUri)
        assertTrue(viewModel.formularioState.value.registroExitoso)
        coVerify(exactly = 1) { repository.crearCaso(any()) }
    }

    @Test
    fun `cambiarEstadoCaso rota entre Pendiente, En evaluacion y Cerrado`() {
        coEvery { repository.actualizarCaso(any()) } answers {
            val casoArg = firstArg<CasoSeguridad>()
            Result.success(ResultadoOperacion(casoArg, true, "Estado actualizado en el servidor"))
        }

        val viewModel = CasosViewModel(repository)

        viewModel.cambiarEstadoCaso("CASO-001")
        assertEquals("En evaluación", viewModel.casos.value.first { it.id == "CASO-001" }.estado)

        viewModel.cambiarEstadoCaso("CASO-001")
        assertEquals("Cerrado", viewModel.casos.value.first { it.id == "CASO-001" }.estado)

        viewModel.cambiarEstadoCaso("CASO-001")
        assertEquals("Pendiente", viewModel.casos.value.first { it.id == "CASO-001" }.estado)

        coVerify(exactly = 3) { repository.actualizarCaso(any()) }
    }

    @Test
    fun `eliminarCaso quita incidente de la lista, cierra detalle si coincide y llama repository`() {
        coEvery { repository.obtenerDetalleCaso("CASO-001") } returns Result.success(casosEjemplo.first())
        coEvery { repository.eliminarCaso("CASO-001") } returns Result.success(
            ResultadoOperacion(Unit, true, "Reporte eliminado del servidor y dispositivo")
        )

        val viewModel = CasosViewModel(repository)
        viewModel.cargarDetalleCaso("CASO-001")
        assertNotNull(viewModel.casoDetalle.value)

        viewModel.eliminarCaso("CASO-001")

        assertEquals(1, viewModel.casos.value.size)
        assertNull(viewModel.casoDetalle.value)
        assertEquals("Reporte eliminado del servidor y dispositivo", viewModel.estadoSincronizacion.value)
        coVerify(exactly = 1) { repository.eliminarCaso("CASO-001") }
    }

    @Test
    fun `usarUbicacionRespaldoSanJoaquin y cerrarDetalleCaso actualizan estados correctamente`() {
        coEvery { repository.obtenerDireccionCoordenadas(any(), any()) } returns Result.failure(RuntimeException("Offline"))
        coEvery { repository.obtenerDetalleCaso("CASO-002") } returns Result.success(casosEjemplo[1])

        val viewModel = CasosViewModel(repository)
        viewModel.usarUbicacionRespaldoSanJoaquin()

        assertEquals(CasosRepository.LATITUD_SAN_JOAQUIN, viewModel.formularioState.value.latitud)
        assertEquals(CasosRepository.LONGITUD_SAN_JOAQUIN, viewModel.formularioState.value.longitud)
        assertEquals("Lat -33.4852, Lng -70.6258", viewModel.direccionMapa.value)

        viewModel.cargarDetalleCaso("CASO-002")
        assertEquals("CASO-002", viewModel.casoDetalle.value?.id)
        viewModel.cerrarDetalleCaso()
        assertNull(viewModel.casoDetalle.value)

        viewModel.limpiarFormulario()
        assertEquals("", viewModel.formularioState.value.titulo)
        assertNull(viewModel.formularioState.value.latitud)
    }
}
