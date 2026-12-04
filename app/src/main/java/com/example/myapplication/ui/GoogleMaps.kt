package com.example.myapplication.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.model.CasoSeguridad
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

/**
 * Componente interactivo de Google Maps integrado con el módulo [GPS] y la lista reactiva
 * de reportes comunales de San Joaquín.
 *
 * @param casos Lista de incidentes con coordenadas para mostrar en el mapa.
 * @param direccionDetectada Dirección legible resuelta vía Nominatim para la última coordenada.
 * @param onCoordenadasSeleccionadas Callback emitido al capturar GPS o mantener presionado el mapa.
 */
@Composable
fun GoogleMaps(
    casos: List<CasoSeguridad> = emptyList(),
    direccionDetectada: String? = null,
    modifier: Modifier = Modifier,
    onCoordenadasSeleccionadas: (LatLng) -> Unit = {}
) {
    val centroSanJoaquin = LatLng(-33.4852, -70.6258)
    val patrullaNorte = LatLng(-33.49767, -70.61260)
    val centralSeguridad = LatLng(-33.50104, -70.61707)
    val puntoControl = LatLng(-33.49774, -70.61783)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(centroSanJoaquin, 14f)
    }

    var ubicacionGpsActual by remember { mutableStateOf<LatLng?>(null) }
    var coordenadaSeleccionada by remember { mutableStateOf<LatLng?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "GPS Comunal",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Mapa Comunal y Geolocalización GPS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Obtén tu ubicación GPS o mantén presionado en el mapa para fijar coordenadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                GPS(
                    onLocationObtained = { loc ->
                        val nuevoLatLng = LatLng(loc.latitude, loc.longitude)
                        ubicacionGpsActual = nuevoLatLng
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(nuevoLatLng, 15f)
                        onCoordenadasSeleccionadas(nuevoLatLng)
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = true,
                    compassEnabled = true
                ),
                onMapLongClick = { latLng ->
                    coordenadaSeleccionada = latLng
                    onCoordenadasSeleccionadas(latLng)
                }
            ) {
                // Puntos estratégicos municipales de referencia
                Marker(
                    state = MarkerState(position = patrullaNorte),
                    title = "Patrulla Norte - San Joaquín"
                )
                Marker(
                    state = MarkerState(position = centralSeguridad),
                    title = "Central de Seguridad Municipal"
                )
                Marker(
                    state = MarkerState(position = puntoControl),
                    title = "Punto de Control Comunal"
                )

                // Marcadores dinámicos de casos reportados
                for (caso in casos) {
                    val lat = caso.latitud
                    val lng = caso.longitud
                    if (lat != null && lng != null) {
                        Marker(
                            state = MarkerState(position = LatLng(lat, lng)),
                            title = "${caso.id}: ${caso.titulo}",
                            snippet = "Categoría: ${caso.categoria.tituloMostrar} (${caso.estado})"
                        )
                    }
                }

                // Marcador de ubicación GPS en vivo
                ubicacionGpsActual?.let { gpsPos ->
                    Marker(
                        state = MarkerState(position = gpsPos),
                        title = "Mi Ubicación GPS Actual",
                        snippet = String.format(Locale.getDefault(), "%.4f, %.4f", gpsPos.latitude, gpsPos.longitude)
                    )
                }

                // Marcador de coordenada seleccionada manualmente
                coordenadaSeleccionada?.let { selPos ->
                    Marker(
                        state = MarkerState(position = selPos),
                        title = "Ubicación Seleccionada",
                        snippet = String.format(Locale.getDefault(), "%.4f, %.4f", selPos.latitude, selPos.longitude)
                    )
                }
            }

            val coordenadaMostrar = coordenadaSeleccionada ?: ubicacionGpsActual
            if (coordenadaMostrar != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "Coordenadas: %.4f, %.4f",
                                    coordenadaMostrar.latitude,
                                    coordenadaMostrar.longitude
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (!direccionDetectada.isNullOrBlank()) {
                                Text(
                                    text = "Dirección: $direccionDetectada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
