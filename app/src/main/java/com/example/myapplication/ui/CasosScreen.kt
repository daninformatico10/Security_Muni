package com.example.myapplication.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.ClimaUiState
import com.example.myapplication.viewmodel.FormularioCasoUiState
import java.util.Locale

/**
 * Vista principal del listado de reportes comunales, condiciones climáticas (API externa Open-Meteo)
 * y estado de sincronización con el microservicio Spring Boot / Room.
 */
@Composable
fun DashboardCasos(
    casos: List<CasoSeguridad>,
    climaState: ClimaUiState,
    estadoSincronizacion: String?,
    casoDetalle: CasoSeguridad?,
    onSeleccionarCaso: (String) -> Unit,
    onCerrarDetalle: () -> Unit,
    onCambiarEstado: (String) -> Unit,
    onEliminarCaso: (String) -> Unit,
    onRecargarCasos: () -> Unit,
    onRecargarClima: () -> Unit,
    modifier: Modifier = Modifier
) {
    var casoAEliminar by remember { mutableStateOf<CasoSeguridad?>(null) }

    // Diálogo de confirmación para eliminación (DELETE /api/casos/{id})
    casoAEliminar?.let { caso ->
        AlertDialog(
            onDismissRequest = { casoAEliminar = null },
            title = { Text("Eliminar Reporte") },
            text = { Text("¿Deseas eliminar el reporte ${caso.id} (${caso.titulo})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminarCaso(caso.id)
                        casoAEliminar = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { casoAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo de detalle consultado mediante GET /api/casos/{id}
    casoDetalle?.let { detalle ->
        val context = LocalContext.current
        val bitmapDetalle = remember(detalle.fotoUri) {
            detalle.fotoUri?.let { uriTexto ->
                runCatching { decodificarBitmapDesdeUri(context, Uri.parse(uriTexto)) }.getOrNull()
            }
        }

        AlertDialog(
            onDismissRequest = onCerrarDetalle,
            title = { Text("${detalle.id} • ${detalle.categoria.tituloMostrar}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = detalle.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = detalle.descripcion,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Estado actual: ${detalle.estado}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (detalle.latitud != null && detalle.longitud != null) {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "Ubicación GPS: %.5f, %.5f",
                                detalle.latitud,
                                detalle.longitud
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    bitmapDetalle?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Evidencia adjunta del caso",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCerrarDetalle) {
                    Text("Cerrar")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
            // Tarjeta de API Externa (Open-Meteo): Condición climática de patrullaje en San Joaquín
            item {
                TarjetaClimaComunal(
                    climaState = climaState,
                    onRecargarClima = onRecargarClima
                )
            }

            // Encabezado del listado y estado de sincronización Spring Boot / Room
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reportes Recientes en la Comuna",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        IconButton(onClick = onRecargarCasos) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sincronizar reportes",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!estadoSincronizacion.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = estadoSincronizacion,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (casos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay casos registrados actualmente en San Joaquín.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(casos, key = { it.id }) { caso ->
                    TarjetaCasoItem(
                        caso = caso,
                        onVerDetalle = { onSeleccionarCaso(caso.id) },
                        onCambiarEstado = onCambiarEstado,
                        onSolicitarEliminar = { casoAEliminar = caso }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(64.dp))
            }
    }
}

/**
 * Tarjeta visual para mostrar el consumo de la API externa Open-Meteo (clima en San Joaquín)
 * sin interferir con los reportes locales ni los microservicios propios.
 */
@Composable
fun TarjetaClimaComunal(
    climaState: ClimaUiState,
    onRecargarClima: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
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
                                text = "Consultando clima comunal...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    climaState.clima != null -> {
                        val c = climaState.clima
                        Text(
                            text = "${c.temperaturaCelsius}°C • ${c.descripcionClima} • Viento ${c.velocidadVientoKmh} km/h",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = c.alertaPatrullaje,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    else -> {
                        Text(
                            text = climaState.errorMensaje ?: "Sin información meteorológica",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            IconButton(onClick = onRecargarClima) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar clima",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

/**
 * Tarjeta individual de cada caso de seguridad con soporte completo CRUD desde la interfaz.
 */
@Composable
fun TarjetaCasoItem(
    caso: CasoSeguridad,
    onVerDetalle: () -> Unit,
    onCambiarEstado: (String) -> Unit,
    onSolicitarEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconoCategoria = obtenerIconoPorCategoria(caso.categoria)
    val colorBadge = obtenerColorPorCategoria(caso.categoria)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onVerDetalle),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = caso.id,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorBadge.copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconoCategoria,
                                contentDescription = null,
                                tint = colorBadge,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = caso.categoria.tituloMostrar,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorBadge
                            )
                        }
                    }

                    IconButton(
                        onClick = onSolicitarEliminar,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar caso ${caso.id}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = caso.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = caso.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (caso.estado) {
                        "Pendiente" -> "🟡 Estado: Pendiente"
                        "En evaluación" -> "🔵 Estado: En evaluación"
                        "Cerrado" -> "🟢 Estado: Cerrado"
                        else -> "⚪ Estado: ${caso.estado}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )

                TextButton(onClick = { onCambiarEstado(caso.id) }) {
                    Text("Cambiar estado", fontSize = 12.sp)
                }
            }

            if (caso.latitud != null || caso.fotoUri != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (caso.latitud != null && caso.longitud != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "GPS registrado",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        "GPS: %.4f, %.4f",
                                        caso.latitud,
                                        caso.longitud
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (caso.fotoUri != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_camara_evidencia),
                                    contentDescription = "Foto adjunta",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Foto Adjunta",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Formulario stateless para registrar un nuevo incidente comunitario con captura nativa
 * de fotografía (Cámara + FileProvider) y ubicación real (GPS + geocodificación inversa).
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
    modifier: Modifier = Modifier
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
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Registrar Nuevo Incidente",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Completa la información del incidente para alertar al equipo de seguridad de San Joaquín.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = formState.titulo,
                    onValueChange = onTituloChanged,
                    label = { Text("Título del incidente") },
                    placeholder = { Text("Ej: Robo de accesorio de auto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = formState.descripcion,
                    onValueChange = onDescripcionChanged,
                    label = { Text("Descripción detallada") },
                    placeholder = { Text("Describe lo sucedido, fecha, hora y detalles relevantes") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Text(
                    text = "Selecciona la categoría:",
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
                                    fontWeight = if (estaSeleccionada) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Evidencia Nativa y Geolocalización:",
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
                            .height(50.dp),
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
                            .height(50.dp),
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
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (formState.latitud != null && formState.longitud != null) {
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "📍 GPS: %.5f, %.5f",
                                    formState.latitud,
                                    formState.longitud
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!formState.direccionDetectada.isNullOrBlank()) {
                                Text(
                                    text = "📌 Dirección: ${formState.direccionDetectada}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (formState.fotoUri != null) {
                            Text(
                                text = "📷 Evidencia fotográfica adjuntada",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            bitmapEvidencia?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Evidencia capturada",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }

                if (formState.mensajeError != null) {
                    Text(
                        text = formState.mensajeError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (formState.registroExitoso) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Éxito",
                            tint = Color(0xFF2E7D32)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "¡Caso registrado con éxito en San Joaquín!",
                            color = Color(0xFF2E7D32),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                BotonCargando(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    texto = "REGISTRAR INCIDENTE",
                    onClick = onGuardarCasoClick
                )

                OutlinedButton(
                    onClick = onLimpiarClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "Limpiar Campos")
                }
            }
        }
    }
}

private fun obtenerIconoPorCategoria(categoria: CategoriaCaso): ImageVector = when (categoria) {
    CategoriaCaso.ROBO -> Icons.Default.Warning
    CategoriaCaso.PERRO_PERDIDO -> Icons.Default.Search
    CategoriaCaso.RUIDOS_MOLESTOS -> Icons.Default.Notifications
    CategoriaCaso.ACCIDENTE -> Icons.Default.LocationOn
    CategoriaCaso.OTRO -> Icons.Default.Info
}

private fun obtenerColorPorCategoria(categoria: CategoriaCaso): Color = when (categoria) {
    CategoriaCaso.ROBO -> Color(0xFFC62828)
    CategoriaCaso.PERRO_PERDIDO -> Color(0xFFD97706)
    CategoriaCaso.RUIDOS_MOLESTOS -> Color(0xFF6A1B9A)
    CategoriaCaso.ACCIDENTE -> Color(0xFFAD1457)
    CategoriaCaso.OTRO -> Color(0xFF0D3B66)
}

@Preview(showBackground = true, name = "Dashboard Casos")
@Composable
fun DashboardCasosPreview() {
    MyApplicationTheme {
        DashboardCasos(
            casos = listOf(
                CasoSeguridad(
                    id = "CASO-001",
                    titulo = "Robo en vía pública",
                    descripcion = "Sustracción de pertenencias a transeúnte en Av. Las Industrias.",
                    categoria = CategoriaCaso.ROBO,
                    latitud = -33.4831,
                    longitud = -70.6272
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
            casoDetalle = null,
            onSeleccionarCaso = {},
            onCerrarDetalle = {},
            onCambiarEstado = {},
            onEliminarCaso = {},
            onRecargarCasos = {},
            onRecargarClima = {}
        )
    }
}
