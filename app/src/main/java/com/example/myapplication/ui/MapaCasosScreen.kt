package com.example.myapplication.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.google.android.gms.maps.model.LatLng

/**
 * Pantalla contenedora para la pestaña **"Mapa"** de `Security_Muni`.
 *
 * Delega el renderizado del mapa interactivo, los marcadores de casos y el componente
 * nativo de geolocalización [GPS] a [GoogleMaps], integrando además la dirección
 * geocodificada desde la API externa Nominatim.
 */
@Composable
fun MapaCasosScreen(
    casos: List<CasoSeguridad>,
    direccionDetectada: String? = null,
    modifier: Modifier = Modifier,
    onCoordenadasSeleccionadas: (LatLng) -> Unit = {}
) {
    GoogleMaps(
        casos = casos,
        direccionDetectada = direccionDetectada,
        modifier = modifier,
        onCoordenadasSeleccionadas = onCoordenadasSeleccionadas
    )
}

@Preview(showBackground = true)
@Composable
fun MapaCasosScreenPreview() {
    MyApplicationTheme {
        MapaCasosScreen(
            casos = listOf(
                CasoSeguridad(
                    id = "CASO-001",
                    titulo = "Asalto en Av. Las Industrias",
                    descripcion = "Incidente reportado cerca del paradero.",
                    categoria = CategoriaCaso.ROBO,
                    latitud = -33.4831,
                    longitud = -70.6272
                )
            ),
            direccionDetectada = "Av. Las Industrias 4500, San Joaquín"
        )
    }
}
