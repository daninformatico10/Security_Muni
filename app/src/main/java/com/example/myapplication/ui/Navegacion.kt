package com.example.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.viewmodel.CasosViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Contenedor principal Material 3 de `Security_Muni` con barra superior institucional,
 * indicador de conexión en vivo hacia Docker/BD externa, barra de navegación inferior,
 * botón flotante extendido y notificaciones `Snackbar` inmediatas.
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
    val sincronizadoOnline by viewModel.sincronizadoOnline.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val casoDetalle by viewModel.casoDetalle.collectAsState()
    val direccionMapa by viewModel.direccionMapa.collectAsState()

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.eventoSnackbar.collectLatest { mensaje ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = mensaje,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
        }
    }

    val solicitarUbicacionGps = rememberSolicitadorUbicacionGps(
        onUbicacionObtenida = { ubicacion ->
            if (ubicacion != null) {
                viewModel.actualizarUbicacionGPS(ubicacion.latitude, ubicacion.longitude)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Coordenadas GPS capturadas correctamente")
                }
            } else {
                viewModel.usarUbicacionRespaldoSanJoaquin()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Señal GPS no disponible; usando punto municipal")
                }
            }
        },
        onPermisoDenegado = {
            viewModel.usarUbicacionRespaldoSanJoaquin()
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Permiso GPS denegado; usando coordenadas de referencia")
            }
        }
    )

    val lanzarCamaraEvidencia = rememberCapturadorCamara(
        onFotoCapturada = { uri ->
            viewModel.actualizarFotoEvidencia(uri.toString())
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Fotografía de evidencia adjuntada")
            }
        },
        onPermisoDenegado = {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Se requiere permiso de cámara para tomar evidencia")
            }
        }
    )

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Cerrar sesión", fontWeight = FontWeight.Bold) },
            text = { Text("¿Deseas salir del panel de Security Muni?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.limpiarFormulario()
                        onLogout()
                    }
                ) {
                    Text("Cerrar sesión", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Security Muni",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (sincronizadoOnline) {
                                    Color(0xFF065F46)
                                } else {
                                    Color(0xFF92400E)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(
                                                color = if (sincronizadoOnline) Color(0xFF34D399) else Color(0xFFFBBF24),
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (sincronizadoOnline) "API Online" else "Local",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (!usuarioActivo.isNullOrBlank()) {
                                "Operador activo: $usuarioActivo"
                            } else {
                                "Central de Seguridad Municipal"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD7E6F7)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.cargarCasos(notificarSnackbar = true)
                            viewModel.cargarClimaComunal()
                        },
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sincronizar con servidor",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar sesión",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = Color(0xFF0F172A),
                    contentColor = Color.White,
                    actionColor = Color(0xFFFCD34D),
                    dismissActionContentColor = Color.White,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        floatingActionButton = {
            if (selectedTabIndex == 0) {
                ExtendedFloatingActionButton(
                    onClick = { selectedTabIndex = 1 },
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = Color.White,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nuevo Reporte"
                        )
                    },
                    text = {
                        Text(text = "Nuevo Caso", fontWeight = FontWeight.Bold)
                    }
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                NavigationBarItem(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (casos.isNotEmpty()) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = Color.White
                                    ) {
                                        Text("${casos.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Home, contentDescription = "Reportes")
                        }
                    },
                    label = { Text("Reportes", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Registrar") },
                    label = { Text("Registrar", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    icon = { Icon(Icons.Default.LocationOn, contentDescription = "Mapa GPS") },
                    label = { Text("Mapa GPS", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTabIndex) {
                0 -> DashboardCasos(
                    casos = casos,
                    climaState = climaState,
                    estadoSincronizacion = estadoSincronizacion,
                    sincronizadoOnline = sincronizadoOnline,
                    isLoading = isLoading,
                    casoDetalle = casoDetalle,
                    onSeleccionarCaso = viewModel::cargarDetalleCaso,
                    onCerrarDetalle = viewModel::cerrarDetalleCaso,
                    onCambiarEstado = viewModel::cambiarEstadoCaso,
                    onEditarCaso = viewModel::editarCasoExistente,
                    onEliminarCaso = viewModel::eliminarCaso,
                    onRecargarCasos = { viewModel.cargarCasos(notificarSnackbar = true) },
                    onRecargarClima = viewModel::cargarClimaComunal
                )
                1 -> FormularioRegistroCaso(
                    formState = formularioState,
                    isLoading = isLoading,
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
