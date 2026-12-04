package com.example.myapplication.ui

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

/**
 * Crea un lanzador reutilizable de captura fotográfica nativa con gestión de permisos en tiempo
 * de ejecución (`Manifest.permission.CAMERA`), persistencia ante recreación de actividad
 * ([rememberSaveable]) y almacenamiento interno seguro en `filesDir` vía [FileProvider].
 *
 * @param onFotoCapturada Callback invocado con la [Uri] segura (`content://`) de la foto tomada.
 * @param onPermisoDenegado Callback opcional cuando el usuario rechaza el permiso de cámara.
 * @return Función sin parámetros lista para ejecutarse desde un botón en la UI.
 */
@Composable
fun rememberCapturadorCamara(
    onFotoCapturada: (Uri) -> Unit,
    onPermisoDenegado: () -> Unit = {}
): () -> Unit {
    val context = LocalContext.current
    var uriPendienteTexto by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        val uriTexto = uriPendienteTexto
        uriPendienteTexto = null
        if (exito && !uriTexto.isNullOrBlank()) {
            onFotoCapturada(Uri.parse(uriTexto))
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { permisoConcedido ->
        if (permisoConcedido) {
            val archivoEvidencia = File(
                context.filesDir,
                "evidencia_muni_${System.currentTimeMillis()}.jpg"
            )
            val uriSegura = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                archivoEvidencia
            )
            uriPendienteTexto = uriSegura.toString()
            takePictureLauncher.launch(uriSegura)
        } else {
            onPermisoDenegado()
        }
    }

    return {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
}

/**
 * Decodifica de forma segura un [Bitmap] en memoria de software desde una [Uri] compatible con API 24+.
 */
fun decodificarBitmapDesdeUri(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { flujo ->
                BitmapFactory.decodeStream(flujo)
            }
        }
    }.getOrNull()
}
