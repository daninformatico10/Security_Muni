package com.example.myapplication.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.viewmodel.CasosViewModel
import kotlinx.coroutines.launch

/**
 * Componente de navegación principal por pestañas activado tras iniciar sesión en `Security_Muni`.
 *
 * Gestiona las tres pestañas operativas:
 * - **Casos (0):** Listado reactivo, clima comunal y acciones CRUD ([DashboardCasos]).
 * - **Registrar (1):** Formulario de incidentes con Cámara y GPS nativos ([FormularioRegistroCaso]).
 * - **Mapa (2):** Mapa comunal interactivo integrado con GPS y geocodificación ([MapaCasosScreen]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navegacion(
    modifier: Modifier = Modifier,
    usuarioActivo: String? = null,
    onLogout: () -> Unit = {},
    viewModel: CasosViewModel = viewModel(factory = CasosViewModel.Factory)
) {
    val casos by viewModel.casos.collectAsState()
    val formularioState by viewModel.formularioState.collectAsState()
    val climaState by viewModel.climaState.collectAsState()
    val estadoSincronizacion by viewModel.estadoSincronizacion.collectAsState()
    val casoDetalle by viewModel.casoDetalle.collectAsState()
    val direccionMapa by viewModel.direccionMapa.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Recurso nativo 1: GPS con manejo de permiso en tiempo de ejecución
    val solicitarUbicacionGps = rememberSolicitadorUbicacionGps(
        onUbicacionObtenida = { ubicacion ->
            if (ubicacion != null) {
                viewModel.actualizarUbicacionGPS(ubicacion.latitude, ubicacion.longitude)
            } else {
                viewModel.usarUbicacionRespaldoSanJoaquin()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Señal GPS no disponible; se usó ubicación de San Joaquín")
                }
            }
        },
        onPermisoDenegado = {
            viewModel.usarUbicacionRespaldoSanJoaquin()
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Permiso de ubicación denegado; usando coordenadas de referencia")
            }
        }
    )

    // Recurso nativo 2: Cámara fotográfica con FileProvider
    val lanzarCamaraEvidencia = rememberCapturadorCamara(
        onFotoCapturada = { uri ->
            viewModel.actualizarFotoEvidencia(uri.toString())
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Evidencia fotográfica adjuntada")
            }
        },
        onPermisoDenegado = {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Se requiere permiso de cámara para capturar evidencia")
            }
        }
    )

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Deseas cerrar tu sesión en Security Muni?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.limpiarFormulario()
                        onLogout()
                    }
                ) {
                    Text("Cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Security Muni - San Joaquín",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (!usuarioActivo.isNullOrBlank()) {
                                "Panel Comunal • Usuario: $usuarioActivo"
                            } else {
                                "Panel Comunal de Seguridad"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar sesión"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (selectedTabIndex == 0) {
                FloatingActionButton(
                    onClick = { selectedTabIndex = 1 },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nuevo Caso"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Nuevo Caso", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Casos (${casos.size})") },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Registrar") },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = { Text("Mapa") },
                    icon = { Icon(Icons.Default.LocationOn, contentDescription = null) }
                )
            }

            when (selectedTabIndex) {
                0 -> DashboardCasos(
                    casos = casos,
                    climaState = climaState,
                    estadoSincronizacion = estadoSincronizacion,
                    casoDetalle = casoDetalle,
                    onSeleccionarCaso = viewModel::cargarDetalleCaso,
                    onCerrarDetalle = viewModel::cerrarDetalleCaso,
                    onCambiarEstado = viewModel::cambiarEstadoCaso,
                    onEliminarCaso = viewModel::eliminarCaso,
                    onRecargarCasos = viewModel::cargarCasos,
                    onRecargarClima = viewModel::cargarClimaComunal
                )
                1 -> FormularioRegistroCaso(
                    formState = formularioState,
                    onTituloChanged = viewModel::onTituloChanged,
                    onDescripcionChanged = viewModel::onDescripcionChanged,
                    onCategoriaSelected = viewModel::onCategoriaSelected,
                    onCapturarGpsClick = solicitarUbicacionGps,
                    onCapturarCamaraClick = lanzarCamaraEvidencia,
                    onGuardarCasoClick = {
                        if (viewModel.guardarCasoDesdeFormulario()) {
                            selectedTabIndex = 0
                        }
                    },
                    onLimpiarClick = viewModel::limpiarFormulario
                )
                2 -> MapaCasosScreen(
                    casos = casos,
                    direccionDetectada = direccionMapa,
                    onCoordenadasSeleccionadas = { latLng ->
                        viewModel.actualizarUbicacionGPS(latLng.latitude, latLng.longitude)
                    }
                )
            }
        }
    }
}
