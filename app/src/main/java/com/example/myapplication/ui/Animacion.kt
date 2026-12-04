package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Botón reutilizable con retroalimentación visual de carga mediante [CircularProgressIndicator].
 *
 * Utiliza [rememberCoroutineScope] ligado al ciclo de vida del Composable para evitar
 * fugas de memoria o múltiples envíos simultáneos.
 */
@Composable
fun BotonCargando(
    modifier: Modifier = Modifier,
    texto: String = "Enviar",
    cargandoExterno: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    var cargandoInterno by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val estaCargando = cargandoExterno || cargandoInterno

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(
            onClick = {
                if (!estaCargando) {
                    cargandoInterno = true
                    onClick?.invoke()
                    scope.launch {
                        delay(600)
                        cargandoInterno = false
                    }
                }
            },
            enabled = !estaCargando,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (estaCargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(text = texto, fontWeight = FontWeight.Bold)
            }
        }
    }
}
