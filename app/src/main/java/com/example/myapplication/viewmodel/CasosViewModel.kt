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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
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
 * ViewModel principal que gestiona el CRUD completo de casos de seguridad comunal
 * contra el backend externo en Docker (PostgreSQL + Swagger UI), estados de carga,
 * notificaciones Snackbar y consumo de APIs externas.
 */
class CasosViewModel(
    private val repository: CasosRepository
) : ViewModel() {

    private val _casos = MutableStateFlow<List<CasoSeguridad>>(emptyList())
    val casos: StateFlow<List<CasoSeguridad>> = _casos.asStateFlow()

    private val _formularioState = MutableStateFlow(FormularioCasoUiState())
    val formularioState: StateFlow<FormularioCasoUiState> = _formularioState.asStateFlow()

    private val _climaState = MutableStateFlow(ClimaUiState(cargando = true))
    val climaState: StateFlow<ClimaUiState> = _climaState.asStateFlow()

    private val _estadoSincronizacion = MutableStateFlow<String?>(null)
    val estadoSincronizacion: StateFlow<String?> = _estadoSincronizacion.asStateFlow()

    private val _sincronizadoOnline = MutableStateFlow(false)
    val sincronizadoOnline: StateFlow<Boolean> = _sincronizadoOnline.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _casoDetalle = MutableStateFlow<CasoSeguridad?>(null)
    val casoDetalle: StateFlow<CasoSeguridad?> = _casoDetalle.asStateFlow()

    private val _direccionMapa = MutableStateFlow<String?>(null)
    val direccionMapa: StateFlow<String?> = _direccionMapa.asStateFlow()

    private val _eventoSnackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val eventoSnackbar: SharedFlow<String> = _eventoSnackbar.asSharedFlow()

    init {
        cargarCasos()
        cargarClimaComunal()
    }

    /**
     * Lista o refresca los casos desde `GET /api/casos`.
     */
    fun cargarCasos(notificarSnackbar: Boolean = false) {
        _isLoading.value = true
        viewModelScope.launch {
            repository.obtenerCasos()
                .onSuccess { resultado ->
                    _casos.value = resultado.datos
                    _sincronizadoOnline.value = resultado.sincronizadoConServidor
                    _estadoSincronizacion.value = resultado.mensaje
                    if (notificarSnackbar) {
                        _eventoSnackbar.tryEmit(resultado.mensaje)
                    }
                }
                .onFailure { error ->
                    _sincronizadoOnline.value = false
                    val msg = "Error al cargar reportes: ${error.message}"
                    _estadoSincronizacion.value = msg
                    _eventoSnackbar.tryEmit(msg)
                }
            _isLoading.value = false
        }
    }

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

    fun cargarDetalleCaso(id: String) {
        viewModelScope.launch {
            repository.obtenerDetalleCaso(id)
                .onSuccess { detalle ->
                    _casoDetalle.value = detalle
                }
        }
    }

    fun cerrarDetalleCaso() {
        _casoDetalle.value = null
    }

    fun onTituloChanged(nuevoTitulo: String) {
        _formularioState.update { currentState ->
            currentState.copy(
                titulo = nuevoTitulo,
                mensajeError = null,
                registroExitoso = false,
            )
        }
    }

    fun onDescripcionChanged(nuevaDescripcion: String) {
        _formularioState.update { currentState ->
            currentState.copy(
                descripcion = nuevaDescripcion,
                mensajeError = null,
                registroExitoso = false,
            )
        }
    }

    fun onCategoriaSelected(nuevaCategoria: CategoriaCaso) {
        _formularioState.update { currentState ->
            currentState.copy(
                categoriaSeleccionada = nuevaCategoria,
                registroExitoso = false,
            )
        }
    }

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

    fun usarUbicacionRespaldoSanJoaquin() {
        actualizarUbicacionGPS(
            latitud = CasosRepository.LATITUD_SAN_JOAQUIN,
            longitud = CasosRepository.LONGITUD_SAN_JOAQUIN
        )
    }

    fun actualizarFotoEvidencia(fotoUri: String) {
        _formularioState.update { currentState ->
            currentState.copy(fotoUri = fotoUri)
        }
    }

    /**
     * Crea un nuevo [CasoSeguridad] y ejecuta `POST /api/casos` contra el servidor externo.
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

        val fechaActual = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val idNuevo = "CASO-" + UUID.randomUUID().toString().take(5).uppercase()
        val nuevoCaso = CasoSeguridad(
            id = idNuevo,
            titulo = state.titulo.trim(),
            descripcion = state.descripcion.trim(),
            categoria = state.categoriaSeleccionada,
            latitud = state.latitud,
            longitud = state.longitud,
            fotoUri = state.fotoUri,
            estado = "Pendiente",
            fechaRegistro = fechaActual
        )

        _casos.update { listaActual -> listOf(nuevoCaso) + listaActual }
        _formularioState.value = FormularioCasoUiState(registroExitoso = true)
        _isLoading.value = true

        viewModelScope.launch {
            repository.crearCaso(nuevoCaso).onSuccess { resultado ->
                _casos.update { lista ->
                    lista.map { if (it.id == idNuevo) resultado.datos else it }
                }
                _sincronizadoOnline.value = resultado.sincronizadoConServidor
                _estadoSincronizacion.value = resultado.mensaje
                _eventoSnackbar.tryEmit(resultado.mensaje)
            }
            _isLoading.value = false
        }
        return true
    }

    /**
     * Rota el estado de un caso (`Pendiente` -> `En Proceso` -> `Resuelto` -> `Pendiente`)
     * y sincroniza mediante `PUT /api/casos/{id}`.
     */
    fun cambiarEstadoCaso(id: String) {
        var casoActualizado: CasoSeguridad? = null
        _casos.value = _casos.value.map { caso ->
            if (caso.id == id) {
                val siguienteEstado = when (caso.estado) {
                    "Pendiente" -> "En Proceso"
                    "En Proceso", "En evaluación" -> "Resuelto"
                    else -> "Pendiente"
                }
                caso.copy(estado = siguienteEstado).also { casoActualizado = it }
            } else {
                caso
            }
        }

        val actualizado = casoActualizado ?: return
        _isLoading.value = true
        viewModelScope.launch {
            repository.actualizarCaso(actualizado, esCambioDeEstado = true).onSuccess { resultado ->
                _casos.update { lista ->
                    lista.map { if (it.id == id) resultado.datos else it }
                }
                _sincronizadoOnline.value = resultado.sincronizadoConServidor
                _estadoSincronizacion.value = resultado.mensaje
                _eventoSnackbar.tryEmit("${resultado.mensaje} (${actualizado.estado})")
            }
            _isLoading.value = false
        }
    }

    /**
     * Edita los datos completos de un caso existente y sincroniza vía `PUT /api/casos/{id}`.
     */
    fun editarCasoExistente(
        id: String,
        nuevoTitulo: String,
        nuevaDescripcion: String,
        nuevaCategoria: CategoriaCaso,
        nuevoEstado: String
    ): Boolean {
        if (nuevoTitulo.isBlank() || nuevaDescripcion.isBlank()) return false

        var casoEditado: CasoSeguridad? = null
        _casos.value = _casos.value.map { caso ->
            if (caso.id == id) {
                caso.copy(
                    titulo = nuevoTitulo.trim(),
                    descripcion = nuevaDescripcion.trim(),
                    categoria = nuevaCategoria,
                    estado = nuevoEstado
                ).also { casoEditado = it }
            } else {
                caso
            }
        }

        val objetivo = casoEditado ?: return false
        if (_casoDetalle.value?.id == id) {
            _casoDetalle.value = objetivo
        }

        _isLoading.value = true
        viewModelScope.launch {
            repository.actualizarCaso(objetivo, esCambioDeEstado = false).onSuccess { resultado ->
                _casos.update { lista ->
                    lista.map { if (it.id == id) resultado.datos else it }
                }
                _sincronizadoOnline.value = resultado.sincronizadoConServidor
                _estadoSincronizacion.value = resultado.mensaje
                _eventoSnackbar.tryEmit(resultado.mensaje)
            }
            _isLoading.value = false
        }
        return true
    }

    /**
     * Elimina un caso de la lista y ejecuta `DELETE /api/casos/{id}` contra la BD externa.
     */
    fun eliminarCaso(id: String) {
        _casos.update { lista -> lista.filterNot { it.id == id } }
        if (_casoDetalle.value?.id == id) {
            _casoDetalle.value = null
        }
        _isLoading.value = true
        viewModelScope.launch {
            repository.eliminarCaso(id).onSuccess { resultado ->
                _sincronizadoOnline.value = resultado.sincronizadoConServidor
                _estadoSincronizacion.value = resultado.mensaje
                _eventoSnackbar.tryEmit(resultado.mensaje)
            }
            _isLoading.value = false
        }
    }

    fun limpiarFormulario() {
        _formularioState.value = FormularioCasoUiState()
    }

    companion object {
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
