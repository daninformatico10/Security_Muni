package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.myapplication.model.AppDatabase
import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.example.myapplication.model.ClimaComunal
import com.example.myapplication.network.RetrofitClient
import com.example.myapplication.repository.CasosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * Estado del formulario de registro de nuevos incidentes de seguridad comunal.
 */
data class FormularioCasoUiState(
    val titulo: String = "",
    val descripcion: String = "",
    val categoriaSeleccionada: CategoriaCaso = CategoriaCaso.ROBO,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val direccionDetectada: String? = null,
    val fotoUri: String? = null,
    val mensajeError: String? = null,
    val registroExitoso: Boolean = false,
)

/**
 * Estado de la consulta a la API externa de condiciones climáticas (Open-Meteo).
 */
data class ClimaUiState(
    val cargando: Boolean = false,
    val clima: ClimaComunal? = null,
    val errorMensaje: String? = null
)

/**
 * ViewModel principal que gestiona los casos de seguridad comunal de San Joaquín,
 * su sincronización CRUD con el microservicio Spring Boot / Room y el consumo de APIs externas
 * (clima comunal y geocodificación inversa).
 */
class CasosViewModel(
    private val repository: CasosRepository
) : ViewModel() {

    private val _casos = MutableStateFlow<List<CasoSeguridad>>(emptyList())

    /** Lista reactiva de reportes de seguridad visibles en Dashboard y Mapa. */
    val casos: StateFlow<List<CasoSeguridad>> = _casos.asStateFlow()

    private val _formularioState = MutableStateFlow(FormularioCasoUiState())

    /** Estado reactivo del formulario de ingreso de incidentes. */
    val formularioState: StateFlow<FormularioCasoUiState> = _formularioState.asStateFlow()

    private val _climaState = MutableStateFlow(ClimaUiState(cargando = true))

    /** Estado climático actual en San Joaquín obtenido desde la API externa Open-Meteo. */
    val climaState: StateFlow<ClimaUiState> = _climaState.asStateFlow()

    private val _estadoSincronizacion = MutableStateFlow<String?>(null)

    /** Mensaje informativo sobre si los datos provienen del servidor Spring Boot o de Room local. */
    val estadoSincronizacion: StateFlow<String?> = _estadoSincronizacion.asStateFlow()

    private val _casoDetalle = MutableStateFlow<CasoSeguridad?>(null)

    /** Caso seleccionado para inspección detallada (`GET /api/casos/{id}`). */
    val casoDetalle: StateFlow<CasoSeguridad?> = _casoDetalle.asStateFlow()

    private val _direccionMapa = MutableStateFlow<String?>(null)

    /** Dirección legible resuelta por Nominatim OpenStreetMap para la coordenada activa. */
    val direccionMapa: StateFlow<String?> = _direccionMapa.asStateFlow()

    init {
        cargarCasos()
        cargarClimaComunal()
    }

    /**
     * Carga o sincroniza los casos desde `GET /api/casos` con respaldo automático en Room.
     */
    fun cargarCasos() {
        viewModelScope.launch {
            repository.obtenerCasos()
                .onSuccess { resultado ->
                    _casos.value = resultado.datos
                    _estadoSincronizacion.value = resultado.mensaje
                }
                .onFailure { error ->
                    _estadoSincronizacion.value = "Error al cargar reportes: ${error.message}"
                }
        }
    }

    /**
     * Consulta la API externa Open-Meteo para mostrar condiciones de patrullaje en San Joaquín.
     */
    fun cargarClimaComunal() {
        _climaState.update { it.copy(cargando = true, errorMensaje = null) }
        viewModelScope.launch {
            repository.obtenerClimaComunal()
                .onSuccess { clima ->
                    _climaState.value = ClimaUiState(
                        cargando = false,
                        clima = clima,
                        errorMensaje = null
                    )
                }
                .onFailure {
                    _climaState.value = ClimaUiState(
                        cargando = false,
                        clima = null,
                        errorMensaje = "Clima externo no disponible sin conexión"
                    )
                }
        }
    }

    /**
     * Consulta el detalle actualizado de un caso mediante `GET /api/casos/{id}`.
     */
    fun cargarDetalleCaso(id: String) {
        viewModelScope.launch {
            repository.obtenerDetalleCaso(id)
                .onSuccess { detalle ->
                    _casoDetalle.value = detalle
                }
        }
    }

    /** Cierra el modal de detalle de caso. */
    fun cerrarDetalleCaso() {
        _casoDetalle.value = null
    }

    /** Actualiza el título ingresado en el formulario. */
    fun onTituloChanged(nuevoTitulo: String) {
        _formularioState.update { currentState ->
            currentState.copy(
                titulo = nuevoTitulo,
                mensajeError = null,
                registroExitoso = false,
            )
        }
    }

    /** Actualiza la descripción ingresada en el formulario. */
    fun onDescripcionChanged(nuevaDescripcion: String) {
        _formularioState.update { currentState ->
            currentState.copy(
                descripcion = nuevaDescripcion,
                mensajeError = null,
                registroExitoso = false,
            )
        }
    }

    /** Cambia la categoría seleccionada para el reporte. */
    fun onCategoriaSelected(nuevaCategoria: CategoriaCaso) {
        _formularioState.update { currentState ->
            currentState.copy(
                categoriaSeleccionada = nuevaCategoria,
                registroExitoso = false,
            )
        }
    }

    /**
     * Registra coordenadas capturadas por el módulo GPS o mapa y consulta su dirección
     * legible mediante la API externa de geocodificación inversa (Nominatim).
     */
    fun actualizarUbicacionGPS(latitud: Double, longitud: Double) {
        _formularioState.update { currentState ->
            currentState.copy(
                latitud = latitud,
                longitud = longitud,
                direccionDetectada = "Consultando dirección..."
            )
        }
        viewModelScope.launch {
            val direccion = repository.obtenerDireccionCoordenadas(latitud, longitud)
                .getOrNull() ?: "Lat ${String.format(Locale.US, "%.4f", latitud)}, Lng ${String.format(Locale.US, "%.4f", longitud)}"
            _direccionMapa.value = direccion
            _formularioState.update { currentState ->
                currentState.copy(direccionDetectada = direccion)
            }
        }
    }

    /** Registra coordenadas institucionales de respaldo cuando el dispositivo no entrega GPS. */
    fun usarUbicacionRespaldoSanJoaquin() {
        actualizarUbicacionGPS(
            latitud = CasosRepository.LATITUD_SAN_JOAQUIN,
            longitud = CasosRepository.LONGITUD_SAN_JOAQUIN
        )
    }

    /** Adjunta la URI real de la fotografía capturada con cámara y `FileProvider`. */
    fun actualizarFotoEvidencia(fotoUri: String) {
        _formularioState.update { currentState ->
            currentState.copy(fotoUri = fotoUri)
        }
    }

    /**
     * Valida el formulario, crea un nuevo [CasoSeguridad], lo inserta inmediatamente en el flujo
     * visual y ejecuta `POST /api/casos` + persistencia en Room.
     */
    fun guardarCasoDesdeFormulario(): Boolean {
        val state = _formularioState.value

        if (state.titulo.isBlank()) {
            _formularioState.update { it.copy(mensajeError = "El título del incidente es obligatorio") }
            return false
        }

        if (state.descripcion.isBlank()) {
            _formularioState.update { it.copy(mensajeError = "La descripción del incidente es obligatoria") }
            return false
        }

        val idNuevo = "CASO-" + UUID.randomUUID().toString().take(5).uppercase()
        val nuevoCaso = CasoSeguridad(
            id = idNuevo,
            titulo = state.titulo.trim(),
            descripcion = state.descripcion.trim(),
            categoria = state.categoriaSeleccionada,
            latitud = state.latitud,
            longitud = state.longitud,
            fotoUri = state.fotoUri,
            estado = "Pendiente"
        )

        _casos.update { listaActual -> listOf(nuevoCaso) + listaActual }
        _formularioState.value = FormularioCasoUiState(registroExitoso = true)

        viewModelScope.launch {
            repository.crearCaso(nuevoCaso).onSuccess { resultado ->
                _estadoSincronizacion.value = resultado.mensaje
            }
        }
        return true
    }

    /**
     * Rota el estado de un incidente (`Pendiente` -> `En evaluación` -> `Cerrado` -> `Pendiente`)
     * y sincroniza mediante `PUT /api/casos/{id}` y Room.
     */
    fun cambiarEstadoCaso(id: String) {
        var casoActualizado: CasoSeguridad? = null
        _casos.value = _casos.value.map { caso ->
            if (caso.id == id) {
                val siguienteEstado = when (caso.estado) {
                    "Pendiente" -> "En evaluación"
                    "En evaluación" -> "Cerrado"
                    else -> "Pendiente"
                }
                caso.copy(estado = siguienteEstado).also { casoActualizado = it }
            } else {
                caso
            }
        }

        val actualizado = casoActualizado ?: return
        viewModelScope.launch {
            repository.actualizarCaso(actualizado).onSuccess { resultado ->
                _estadoSincronizacion.value = resultado.mensaje
            }
        }
    }

    /**
     * Elimina un incidente del listado y ejecuta `DELETE /api/casos/{id}` + borrado en Room.
     */
    fun eliminarCaso(id: String) {
        _casos.update { lista -> lista.filterNot { it.id == id } }
        if (_casoDetalle.value?.id == id) {
            _casoDetalle.value = null
        }
        viewModelScope.launch {
            repository.eliminarCaso(id).onSuccess { resultado ->
                _estadoSincronizacion.value = resultado.mensaje
            }
        }
    }

    /** Limpia todos los campos del formulario de registro. */
    fun limpiarFormulario() {
        _formularioState.value = FormularioCasoUiState()
    }

    companion object {
        /** Factory para instanciar [CasosViewModel] con Room y Retrofit en producción. */
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val application = checkNotNull(
                    extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                )
                val database = AppDatabase.getDatabase(application)
                val repository = CasosRepository(
                    casoDao = database.casoDao(),
                    apiService = RetrofitClient.apiService,
                    climaApiService = RetrofitClient.climaApiService,
                    geocodingApiService = RetrofitClient.geocodingApiService
                )
                return CasosViewModel(repository) as T
            }
        }
    }
}
