package com.example.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = AzulSeguridadClaro,
    onPrimary = AzulSobreContenedor,
    primaryContainer = AzulSeguridadOscuroContenedor,
    onPrimaryContainer = TextoClaro,
    secondary = AzulAceroClaro,
    onSecondary = AzulSobreContenedor,
    secondaryContainer = SuperficieVarianteOscura,
    onSecondaryContainer = TextoClaro,
    tertiary = AmbarClaro,
    onTertiary = AmbarSobreContenedor,
    background = FondoOscuro,
    onBackground = TextoClaro,
    surface = SuperficieOscura,
    onSurface = TextoClaro,
    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = Color(0xFFCBD5E1),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val LightColorScheme = lightColorScheme(
    primary = AzulSeguridadPrimario,
    onPrimary = Color.White,
    primaryContainer = AzulSeguridadContenedor,
    onPrimaryContainer = AzulSobreContenedor,
    secondary = AzulAceroSecundario,
    onSecondary = Color.White,
    secondaryContainer = AzulAceroContenedor,
    onSecondaryContainer = AzulAceroSobreContenedor,
    tertiary = AmbarAlertaTerciario,
    onTertiary = Color.White,
    tertiaryContainer = AmbarContenedor,
    onTertiaryContainer = AmbarSobreContenedor,
    background = FondoClaro,
    onBackground = TextoOscuro,
    surface = SuperficieClara,
    onSurface = TextoOscuro,
    surfaceVariant = SuperficieVarianteClara,
    onSurfaceVariant = TextoSecundarioClaro,
    error = RojoAlertaCritica,
    onError = Color.White,
    errorContainer = RojoContenedor,
    onErrorContainer = RojoSobreContenedor
)

/**
 * Tema visual institucional de `Security_Muni` (Municipalidad de San Joaquín).
 * Aplica por defecto la paleta de seguridad azul marino y ámbar para garantizar alto contraste.
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
