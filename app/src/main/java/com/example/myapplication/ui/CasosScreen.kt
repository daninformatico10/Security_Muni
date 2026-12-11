package com.example.myapplication.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.example.myapplication.model.ClimaComunal
import com.example.myapplication.ui.theme.EstadoPendienteBg
import com.example.myapplication.ui.theme.EstadoPendienteFg
import com.example.myapplication.ui.theme.EstadoProcesoBg
import com.example.myapplication.ui.theme.EstadoProcesoFg
import com.example.myapplication.ui.theme.EstadoResueltoBg
import com.example.myapplication.ui.theme.EstadoResueltoFg
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.ClimaUiState
import com.example.myapplication.viewmodel.FormularioCasoUiState
import java.util.Locale

private val FILTROS_ESTADO = listOf("Todos", "Pendiente", "En Proceso", "Resuelto")
private val ESTADOS_DISPONIBLES = listOf("Pendiente", "En Proceso", "Resuelto")

/**
 * Panel principal Material 3 de reportes comunales sincronizado con el backend externo
 * en Docker (PostgreSQL + Swagger UI). Incluye indicadores de resumen, filtros por estado,
 * tarjeta climática, tarjetas estilizadas con miniatura fotográfica y acciones CRUD directas.
 */
@Composable
fun DashboardCasos(
    casos: List<CasoSeguridad>,
    climaState: ClimaUiState,
    estadoSincronizacion: String?,
    sincronizadoOnline: Boolean,
    isLoading: Boolean,
    casoDetalle: CasoSeguridad?,
    onSeleccionarCaso: (String) -> Unit,
    onCerrarDetalle: () -> Unit,
    onCambiarEstado: (String) -> Unit,
    onEditarCaso: (String, String, String, CategoriaCaso, String) -> Boolean,
    onEliminarCaso: (String) -> Unit,
    onRecargarCasos: () -> Unit,
    onRecargarClima: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filtroSeleccionado by rememberSaveable { mutableStateOf("Todos") }
    var casoAEliminar by remember { mutableStateOf<CasoSeguridad?>(null) }
    var casoAEditar by remember { mutableStateOf<CasoSeguridad?>(null) }

    val casosFiltrados = remember(casos, filtroSeleccionado) {
        if (filtroSeleccionado == "Todos") {
            casos
        } else {
            casos.filter { normalizarEstadoUi(it.estado) == filtroSeleccionado }
        }
    }

    // Diálogo de confirmación para eliminación (DELETE /api/casos/{id})
    casoAEliminar?.let { caso ->
        AlertDialog(
            onDismissRequest = { casoAEliminar = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Eliminar caso del servidor", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Confirmas eliminar el reporte ${caso.id} (\"${caso.titulo}\") de la base de datos externa?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarCaso(caso.id)
                        casoAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    Text("Eliminar definitivamente", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { casoAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo modal para edición completa (PUT /api/casos/{id})
    casoAEditar?.let { caso ->
        DialogoEditarCaso(
            caso = caso,
            onDismiss = { casoAEditar = null },
            onConfirmarEdicion = { nuevoTitulo, nuevaDesc, nuevaCat, nuevoEst ->
                if (onEditarCaso(caso.id, nuevoTitulo, nuevaDesc, nuevaCat, nuevoEst)) {
                    casoAEditar = null
                }
            }
        )
    }

    // Diálogo de ficha completa consultada mediante GET /api/casos/{id}
    casoDetalle?.let { detalle ->
        val context = LocalContext.current
        val bitmapDetalle = remember(detalle.fotoUri) {
            detalle.fotoUri?.let { uriTexto ->
                runCatching { decodificarBitmapDesdeUri(context, Uri.parse(uriTexto)) }.getOrNull()
            }
        }

        AlertDialog(
            onDismissRequest = onCerrarDetalle,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${detalle.id} • ${detalle.categoria.tituloMostrar}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = detalle.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChipEstadoCaso(estado = detalle.estado)
                    Text(
                        text = detalle.descripcion,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (detalle.fechaRegistro.isNotBlank()) {
                        Text(
                            text = "Registrado: ${detalle.fechaRegistro}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (detalle.latitud != null && detalle.longitud != null) {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "Coordenadas GPS: %.5f, %.5f",
                                detalle.latitud,
                                detalle.longitud
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    bitmapDetalle?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Evidencia adjunta del caso",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(onClick = onCerrarDetalle) {
                    Text("Cerrar ficha")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onCerrarDetalle()
                        casoAEditar = detalle
                    }
                ) {
                    Text("Editar caso")
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ResumenEstadisticoCasos(casos = casos)
            }

            item {
                TarjetaClimaComunal(
                    climaState = climaState,
                    onRecargarClima = onRecargarClima
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Casos de Seguridad Municipal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Mostrando ${casosFiltrados.size} de ${casos.size} registros",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = onRecargarCasos,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refrescar desde servidor",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refrescar", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (!estadoSincronizacion.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sincronizadoOnline) EstadoResueltoBg else EstadoPendienteBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (sincronizadoOnline) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.Info
                                    },
                                    contentDescription = null,
                                    tint = if (sincronizadoOnline) EstadoResueltoFg else EstadoPendienteFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = estadoSincronizacion,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sincronizadoOnline) EstadoResueltoFg else EstadoPendienteFg
                                )
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(FILTROS_ESTADO) { filtro ->
                            val activo = filtroSeleccionado == filtro
                            FilterChip(
                                selected = activo,
                                onClick = { filtroSeleccionado = filtro },
                                label = {
                                    Text(
                                        text = filtro,
                                        fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            if (casosFiltrados.isEmpty()) {
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Sin casos en la vista actual",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Usa el botón '+ Nuevo Caso' para registrar un incidente o pulsa 'Refrescar' para consultar el servidor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(casosFiltrados, key = { it.id }) { caso ->
                    TarjetaCasoItem(
                        caso = caso,
                        onVerDetalle = { onSeleccionarCaso(caso.id) },
                        onCambiarEstado = { onCambiarEstado(caso.id) },
                        onSolicitarEditar = { casoAEditar = caso },
                        onSolicitarEliminar = { casoAEliminar = caso }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(76.dp))
            }
        }
    }
}

/**
 * Fila superior de métricas operativas por estado para dar lectura ejecutiva inmediata.
 */
@Composable
private fun ResumenEstadisticoCasos(casos: List<CasoSeguridad>) {
    val pendientes = casos.count { normalizarEstadoUi(it.estado) == "Pendiente" }
    val enProceso = casos.count { normalizarEstadoUi(it.estado) == "En Proceso" }
    val resueltos = casos.count { normalizarEstadoUi(it.estado) == "Resuelto" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TarjetaMetricaEstado(
            titulo = "Pendientes",
            cantidad = pendientes,
            colorFondo = EstadoPendienteBg,
            colorTexto = EstadoPendienteFg,
            modifier = Modifier.weight(1f)
        )
        TarjetaMetricaEstado(
            titulo = "En Proceso",
            cantidad = enProceso,
            colorFondo = EstadoProcesoBg,
            colorTexto = EstadoProcesoFg,
            modifier = Modifier.weight(1f)
        )
        TarjetaMetricaEstado(
            titulo = "Resueltos",
            cantidad = resueltos,
            colorFondo = EstadoResueltoBg,
            colorTexto = EstadoResueltoFg,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TarjetaMetricaEstado(
    titulo: String,
    cantidad: Int,
    colorFondo: Color,
    colorTexto: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colorFondo,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$cantidad",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colorTexto
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colorTexto
            )
        }
    }
}

/**
 * Etiqueta visual con semántica de color para los 3 estados del flujo operativo.
 */
@Composable
fun ChipEstadoCaso(
    estado: String,
    modifier: Modifier = Modifier
) {
    val estadoLimpio = normalizarEstadoUi(estado)
    val (bg, fg) = when (estadoLimpio) {
        "Pendiente" -> EstadoPendienteBg to EstadoPendienteFg
        "En Proceso" -> EstadoProcesoBg to EstadoProcesoFg
        "Resuelto" -> EstadoResueltoBg to EstadoResueltoFg
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(color = fg, shape = CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = estadoLimpio,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

/**
 * Tarjeta compacta de información meteorológica comunal (API externa Open-Meteo).
 */
@Composable
fun TarjetaClimaComunal(
    climaState: ClimaUiState,
    onRecargarClima: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Clima en San Joaquín",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                when {
                    climaState.cargando -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Consultando condiciones comunales...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    climaState.clima != null -> {
                        val c = climaState.clima
                        Text(
                            text = "${c.temperaturaCelsius}°C • ${c.descripcionClima} • Viento ${c.velocidadVientoKmh} km/h",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = c.alertaPatrullaje,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    else -> {
                        Text(
                            text = climaState.errorMensaje ?: "Sin datos meteorológicos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            IconButton(onClick = onRecargarClima) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar clima",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

/**
 * Tarjeta Material 3 (`ElevatedCard`) para cada caso de seguridad con miniatura de foto,
 * chip de estado semántico, fecha/coordenadas y botones directos para Actualizar y Eliminar.
 */
@Composable
fun TarjetaCasoItem(
    caso: CasoSeguridad,
    onVerDetalle: () -> Unit,
    onCambiarEstado: () -> Unit,
    onSolicitarEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val iconoCategoria = obtenerIconoPorCategoria(caso.categoria)
    val colorBadge = obtenerColorPorCategoria(caso.categoria)

    val miniaturaBitmap = remember(caso.fotoUri) {
        caso.fotoUri?.let { uriTexto ->
            runCatching { decodificarBitmapDesdeUri(context, Uri.parse(uriTexto)) }.getOrNull()
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onVerDetalle),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera: Categoría + ID y Chip de Estado con color
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colorBadge.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconoCategoria,
                                contentDescription = null,
                                tint = colorBadge,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = caso.categoria.tituloMostrar,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorBadge
                            )
                        }
                    }

                    Text(
                        text = caso.id,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ChipEstadoCaso(estado = caso.estado)
            }

            // Cuerpo principal: Título, Descripción y Miniatura fotográfica (si existe)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = caso.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = caso.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (miniaturaBitmap != null) {
                    Image(
                        bitmap = miniaturaBitmap.asImageBitmap(),
                        contentDescription = "Miniatura evidencia ${caso.id}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }

            // Metadatos: Fecha/hora, coordenadas GPS y etiqueta de foto
            if (caso.fechaRegistro.isNotBlank() || caso.latitud != null || caso.fotoUri != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (caso.fechaRegistro.isNotBlank()) {
                        Text(
                            text = "🕒 ${caso.fechaRegistro}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (caso.latitud != null && caso.longitud != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Ubicación GPS",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        "%.4f, %.4f",
                                        caso.latitud,
                                        caso.longitud
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (caso.fotoUri != null && miniaturaBitmap == null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_camara_evidencia),
                                    contentDescription = "Evidencia adjunta",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Foto",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            // Barra de acciones CRUD intuitivas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onCambiarEstado,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Cambiar estado",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Cambiar estado",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onSolicitarEditar,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar caso",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Editar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(onClick = onSolicitarEliminar) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar caso ${caso.id}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/**
 * Diálogo modal Material 3 para actualizar título, descripción, categoría y estado de un caso.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoEditarCaso(
    caso: CasoSeguridad,
    onDismiss: () -> Unit,
    onConfirmarEdicion: (String, String, CategoriaCaso, String) -> Unit
) {
    var titulo by rememberSaveable(caso.id) { mutableStateOf(caso.titulo) }
    var descripcion by rememberSaveable(caso.id) { mutableStateOf(caso.descripcion) }
    var categoria by remember(caso.id) { mutableStateOf(caso.categoria) }
    var estado by rememberSaveable(caso.id) { mutableStateOf(normalizarEstadoUi(caso.estado)) }
    var errorValidacion by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Editar ${caso.id}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = {
                        titulo = it
                        errorValidacion = null
                    },
                    label = { Text("Título del caso") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = {
                        descripcion = it
                        errorValidacion = null
                    },
                    label = { Text("Descripción") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Text(
                    text = "Estado operativo:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ESTADOS_DISPONIBLES.forEach { opcion ->
                        FilterChip(
                            selected = estado == opcion,
                            onClick = { estado = opcion },
                            label = { Text(opcion) }
                        )
                    }
                }

                Text(
                    text = "Categoría:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoriaCaso.entries.forEach { cat ->
                        FilterChip(
                            selected = categoria == cat,
                            onClick = { categoria = cat },
                            label = { Text(cat.tituloMostrar, fontSize = 11.sp) }
                        )
                    }
                }

                errorValidacion?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (titulo.isBlank() || descripcion.isBlank()) {
                        errorValidacion = "El título y la descripción no pueden quedar vacíos"
                    } else {
                        onConfirmarEdicion(titulo, descripcion, categoria, estado)
                    }
                }
            ) {
                Text("Guardar cambios", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Formulario Material 3 para crear un nuevo caso de seguridad (`POST /api/casos`),
 * integrando captura nativa de fotografía y geolocalización GPS.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormularioRegistroCaso(
    formState: FormularioCasoUiState,
    onTituloChanged: (String) -> Unit,
    onDescripcionChanged: (String) -> Unit,
    onCategoriaSelected: (CategoriaCaso) -> Unit,
    onCapturarGpsClick: () -> Unit,
    onCapturarCamaraClick: () -> Unit,
    onGuardarCasoClick: () -> Unit,
    onLimpiarClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    val context = LocalContext.current
    val bitmapEvidencia = remember(formState.fotoUri) {
        formState.fotoUri?.let { uriTexto ->
            runCatching { decodificarBitmapDesdeUri(context, Uri.parse(uriTexto)) }.getOrNull()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Nuevo Reporte de Seguridad",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Registra un incidente con respaldo georreferenciado y evidencia fotográfica hacia el servidor central.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = formState.titulo,
                    onValueChange = onTituloChanged,
                    label = { Text("Título del incidente *") },
                    placeholder = { Text("Ej: Luminaria apagada en paradero central") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = formState.descripcion,
                    onValueChange = onDescripcionChanged,
                    label = { Text("Descripción operativa *") },
                    placeholder = { Text("Indica referencias visuales, sector y situación observada") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Text(
                    text = "Categoría del caso:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoriaCaso.entries.forEach { categoria ->
                        val estaSeleccionada = formState.categoriaSeleccionada == categoria
                        val colorCategoria = obtenerColorPorCategoria(categoria)

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (estaSeleccionada) colorCategoria else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (estaSeleccionada) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onCategoriaSelected(categoria) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = obtenerIconoPorCategoria(categoria),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = categoria.tituloMostrar,
                                    fontSize = 12.sp,
                                    fontWeight = if (estaSeleccionada) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Evidencia en terreno (Cámara y GPS):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onCapturarCamaraClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_camara_evidencia),
                            contentDescription = "Cámara",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tomar Foto",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onCapturarGpsClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "GPS",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Capturar GPS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (formState.latitud != null || formState.fotoUri != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (formState.latitud != null && formState.longitud != null) {
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "📍 Coordenadas: %.5f, %.5f",
                                    formState.latitud,
                                    formState.longitud
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!formState.direccionDetectada.isNullOrBlank()) {
                                Text(
                                    text = "📌 Sector: ${formState.direccionDetectada}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (formState.fotoUri != null) {
                            Text(
                                text = "📷 Fotografía adjunta lista para enviar",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            bitmapEvidencia?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Vista previa de evidencia",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(145.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }

                if (formState.mensajeError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formState.mensajeError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                BotonCargando(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    texto = "GUARDAR CASO EN SERVIDOR",
                    cargandoExterno = isLoading,
                    onClick = onGuardarCasoClick
                )

                OutlinedButton(
                    onClick = onLimpiarClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "Limpiar formulario")
                }
            }
        }
    }
}

private fun normalizarEstadoUi(estado: String): String = when (estado.trim()) {
    "En evaluación" -> "En Proceso"
    "Cerrado" -> "Resuelto"
    else -> estado.trim()
}

private fun obtenerIconoPorCategoria(categoria: CategoriaCaso): ImageVector = when (categoria) {
    CategoriaCaso.ROBO -> Icons.Default.Warning
    CategoriaCaso.PERRO_PERDIDO -> Icons.Default.Search
    CategoriaCaso.RUIDOS_MOLESTOS -> Icons.Default.Notifications
    CategoriaCaso.ACCIDENTE -> Icons.Default.LocationOn
    CategoriaCaso.OTRO -> Icons.Default.Info
}

private fun obtenerColorPorCategoria(categoria: CategoriaCaso): Color = when (categoria) {
    CategoriaCaso.ROBO -> Color(0xFFDC2626)
    CategoriaCaso.PERRO_PERDIDO -> Color(0xFFD97706)
    CategoriaCaso.RUIDOS_MOLESTOS -> Color(0xFF7C3AED)
    CategoriaCaso.ACCIDENTE -> Color(0xFFBE123C)
    CategoriaCaso.OTRO -> Color(0xFF0A2E52)
}

@Preview(showBackground = true, name = "Dashboard Casos Material 3")
@Composable
fun DashboardCasosPreview() {
    MyApplicationTheme {
        DashboardCasos(
            casos = listOf(
                CasoSeguridad(
                    id = "CASO-101",
                    titulo = "Luminaria apagada en paradero vecinal",
                    descripcion = "Poste sin iluminación frente a acceso peatonal; requiere cuadrilla y ronda preventiva.",
                    categoria = CategoriaCaso.OTRO,
                    latitud = -33.4852,
                    longitud = -70.6258,
                    estado = "Pendiente",
                    fechaRegistro = "11/12/2026 09:15"
                ),
                CasoSeguridad(
                    id = "CASO-102",
                    titulo = "Vehículo sospechoso merodeando sector comercial",
                    descripcion = "Patrulla norte verificando patente reportada por comerciantes.",
                    categoria = CategoriaCaso.ROBO,
                    latitud = -33.4924,
                    longitud = -70.6195,
                    estado = "En Proceso",
                    fechaRegistro = "11/12/2026 10:02"
                )
            ),
            climaState = ClimaUiState(
                cargando = false,
                clima = ClimaComunal(
                    temperaturaCelsius = 21.5,
                    velocidadVientoKmh = 11.0,
                    descripcionClima = "Cielo despejado",
                    alertaPatrullaje = "Condiciones óptimas para patrullaje preventivo"
                )
            ),
            estadoSincronizacion = "Sincronizado con el servidor municipal",
            sincronizadoOnline = true,
            isLoading = false,
            casoDetalle = null,
            onSeleccionarCaso = {},
            onCerrarDetalle = {},
            onCambiarEstado = {},
            onEditarCaso = { _, _, _, _, _ -> true },
            onEliminarCaso = {},
            onRecargarCasos = {},
            onRecargarClima = {}
        )
    }
}
