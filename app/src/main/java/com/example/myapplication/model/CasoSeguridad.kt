package com.example.myapplication.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Enumeración que define las categorías válidas de incidentes de seguridad comunal.
 *
 * @property tituloMostrar Nombre descriptivo mostrado en la interfaz de usuario.
 */
enum class CategoriaCaso(val tituloMostrar: String) {
    ROBO("Robo / Asalto"),
    PERRO_PERDIDO("Mascota Perdida"),
    RUIDOS_MOLESTOS("Ruidos Molestos"),
    ACCIDENTE("Accidente de Tránsito"),
    OTRO("Otro Incidente")
}

/**
 * Entidad Room y modelo de dominio que representa un reporte de seguridad comunal.
 *
 * @property id Identificador único del incidente (por ejemplo, `CASO-101`).
 * @property titulo Título breve o asunto del incidente.
 * @property descripcion Explicación detallada de lo sucedido.
 * @property categoria Categoría o tipificación del incidente ([CategoriaCaso]).
 * @property latitud Coordenada de latitud capturada por GPS o mapa (opcional).
 * @property longitud Coordenada de longitud capturada por GPS o mapa (opcional).
 * @property fotoUri URI de la evidencia fotográfica capturada con la cámara (opcional).
 * @property estado Estado actual de gestión (`Pendiente`, `En Proceso`, `Resuelto`).
 * @property fechaRegistro Fecha y hora legible del reporte.
 */
@Entity(tableName = "casos_seguridad")
data class CasoSeguridad(
    @PrimaryKey
    val id: String,
    val titulo: String,
    val descripcion: String,
    val categoria: CategoriaCaso,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val fotoUri: String? = null,
    val estado: String = "Pendiente",
    val fechaRegistro: String = ""
)
