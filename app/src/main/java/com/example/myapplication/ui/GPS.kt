package com.example.myapplication.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale

/**
 * Crea un lanzador reutilizable para solicitar permisos de ubicación precisa o aproximada
 * (`ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION`, compatible con Android 12+) y obtener
 * la ubicación real del dispositivo mediante [obtenerUbicacion].
 *
 * @param onUbicacionObtenida Callback ejecutado una única vez con la [Location] capturada (o `null` si no hubo señal).
 * @param onPermisoDenegado Callback opcional cuando el usuario rechaza los permisos de ubicación.
 */
@Composable
fun rememberSolicitadorUbicacionGps(
    onUbicacionObtenida: (Location?) -> Unit,
    onPermisoDenegado: () -> Unit = {}
): () -> Unit {
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            obtenerUbicacion(context) { ubicacion ->
                onUbicacionObtenida(ubicacion)
            }
        } else {
            onPermisoDenegado()
        }
    }

    return {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }
}

/**
 * Componente modular de geolocalización integrado en la pestaña Mapa que solicita permisos
 * y muestra las coordenadas GPS reales obtenidas mediante `FusedLocationProviderClient`.
 */
@Composable
fun GPS(
    modifier: Modifier = Modifier,
    onLocationObtained: (Location) -> Unit = {}
) {
    var ubicacionActual by remember { mutableStateOf<Location?>(null) }
    var mensajeErrorPermiso by remember { mutableStateOf<String?>(null) }

    val solicitarUbicacion = rememberSolicitadorUbicacionGps(
        onUbicacionObtenida = { ubicacion ->
            ubicacionActual = ubicacion
            mensajeErrorPermiso = if (ubicacion == null) {
                "No se pudo obtener señal GPS en este momento"
            } else {
                onLocationObtained(ubicacion)
                null
            }
        },
        onPermisoDenegado = {
            mensajeErrorPermiso = "Permiso de ubicación denegado"
        }
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(onClick = solicitarUbicacion) {
            Text("Obtener ubicación GPS")
        }

        ubicacionActual?.let { loc ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = String.format(
                    Locale.getDefault(),
                    "Latitud: %.5f | Longitud: %.5f",
                    loc.latitude,
                    loc.longitude
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        mensajeErrorPermiso?.let { mensaje ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Obtiene una única lectura GPS mediante [LocationServices.getFusedLocationProviderClient].
 * Consulta primero `lastLocation`; solo si es nula solicita una lectura fresca con
 * `getCurrentLocation`, garantizando una sola invocación del callback sin colgarse.
 */
@SuppressLint("MissingPermission")
fun obtenerUbicacion(context: Context, onLocation: (Location?) -> Unit) {
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    fusedLocationClient.lastLocation
        .addOnSuccessListener { ultimaUbicacion ->
            if (ultimaUbicacion != null) {
                onLocation(ultimaUbicacion)
            } else {
                val cancellationSource = CancellationTokenSource()
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationSource.token
                )
                    .addOnSuccessListener { ubicacionFresca ->
                        onLocation(ubicacionFresca)
                    }
                    .addOnFailureListener {
                        onLocation(null)
                    }
            }
        }
        .addOnFailureListener {
            onLocation(null)
        }
}
