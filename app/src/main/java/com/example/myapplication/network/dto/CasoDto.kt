package com.example.myapplication.network.dto

import com.example.myapplication.model.CasoSeguridad
import com.example.myapplication.model.CategoriaCaso
import com.google.gson.annotations.SerializedName

/**
 * Objeto de Transferencia de Datos (DTO) para sincronizar casos de seguridad
 * con el microservicio Spring Boot (`/api/casos`).
 */
data class CasoDto(
    @SerializedName("id") val id: String,
    @SerializedName("titulo") val titulo: String,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("categoria") val categoria: String,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("fotoUri") val fotoUri: String? = null,
    @SerializedName("estado") val estado: String = "Pendiente"
) {
    /**
     * Convierte este DTO de red al modelo de dominio [CasoSeguridad].
     */
    fun toDomain(): CasoSeguridad {
        val categoriaEnum = runCatching { CategoriaCaso.valueOf(categoria) }
            .getOrDefault(CategoriaCaso.OTRO)
        return CasoSeguridad(
            id = id,
            titulo = titulo,
            descripcion = descripcion,
            categoria = categoriaEnum,
            latitud = latitud,
            longitud = longitud,
            fotoUri = fotoUri,
            estado = estado
        )
    }

    companion object {
        /**
         * Convierte un modelo de dominio [CasoSeguridad] hacia su representación [CasoDto].
         */
        fun fromDomain(caso: CasoSeguridad): CasoDto = CasoDto(
            id = caso.id,
            titulo = caso.titulo,
            descripcion = caso.descripcion,
            categoria = caso.categoria.name,
            latitud = caso.latitud,
            longitud = caso.longitud,
            fotoUri = caso.fotoUri,
            estado = caso.estado
        )
    }
}
