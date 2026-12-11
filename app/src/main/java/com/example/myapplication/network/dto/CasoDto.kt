package com.example.myapplication.network.dto

import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.google.gson.annotations.SerializedName

/**
 * Objeto de Transferencia de Datos (DTO) para sincronizar casos de seguridad
 * con el backend externo en Docker (`/api/casos`).
 */
data class CasoDto(
    @SerializedName("id") val id: String,
    @SerializedName("titulo") val titulo: String,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("categoria") val categoria: String,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("fotoUri") val fotoUri: String? = null,
    @SerializedName("estado") val estado: String = "Pendiente",
    @SerializedName("fechaRegistro") val fechaRegistro: String? = null
) {
    /**
     * Convierte este DTO de red al modelo de dominio [CasoSeguridad],
     * normalizando etiquetas históricas de estado hacia `Pendiente`, `En Proceso` o `Resuelto`.
     */
    fun toDomain(): CasoSeguridad {
        val categoriaEnum = runCatching { CategoriaCaso.valueOf(categoria) }
            .getOrDefault(CategoriaCaso.OTRO)
        val estadoNormalizado = when (estado.trim()) {
            "En evaluación", "En evaluacion", "En revision", "En Proceso" -> "En Proceso"
            "Cerrado", "Resuelto" -> "Resuelto"
            else -> "Pendiente"
        }
        return CasoSeguridad(
            id = id,
            titulo = titulo,
            descripcion = descripcion,
            categoria = categoriaEnum,
            latitud = latitud,
            longitud = longitud,
            fotoUri = fotoUri,
            estado = estadoNormalizado,
            fechaRegistro = fechaRegistro.orEmpty()
        )
    }

    companion object {
        fun fromDomain(caso: CasoSeguridad): CasoDto = CasoDto(
            id = caso.id,
            titulo = caso.titulo,
            descripcion = caso.descripcion,
            categoria = caso.categoria.name,
            latitud = caso.latitud,
            longitud = caso.longitud,
            fotoUri = caso.fotoUri,
            estado = caso.estado,
            fechaRegistro = caso.fechaRegistro.ifBlank { null }
        )
    }
}
