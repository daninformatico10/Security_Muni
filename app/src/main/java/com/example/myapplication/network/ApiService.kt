package com.example.myapplication.network

import com.example.myapplication.network.dto.CasoDto
import com.example.myapplication.network.dto.ClimaResponseDto
import com.example.myapplication.network.dto.LoginRequestDto
import com.example.myapplication.network.dto.LoginResponseDto
import com.example.myapplication.network.dto.NominatimResponseDto
import com.example.myapplication.network.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato Retrofit para los microservicios propios desarrollados en Spring Boot
 * (`Security_Muni Backend`).
 *
 * Incluye CRUD completo de incidentes comunales (`/api/casos`) y gestión/autenticación
 * de usuarios (`/api/usuarios`).
 */
interface ApiService {

    /** Endpoint 1: Lista todos los reportes de seguridad almacenados en el servidor. */
    @GET("api/casos")
    suspend fun obtenerCasos(): List<CasoDto>

    /** Endpoint 2: Obtiene el detalle actualizado de un reporte por su ID. */
    @GET("api/casos/{id}")
    suspend fun obtenerCasoPorId(@Path("id") id: String): CasoDto

    /** Endpoint 3: Crea un nuevo reporte de incidente en el microservicio Spring Boot. */
    @POST("api/casos")
    suspend fun crearCaso(@Body caso: CasoDto): CasoDto

    /** Endpoint 4: Actualiza el estado o los datos de un reporte existente. */
    @PUT("api/casos/{id}")
    suspend fun actualizarCaso(
        @Path("id") id: String,
        @Body caso: CasoDto
    ): CasoDto

    /** Endpoint 5: Elimina un reporte de incidente del microservicio. */
    @DELETE("api/casos/{id}")
    suspend fun eliminarCaso(@Path("id") id: String): Response<Unit>

    /** Endpoint 6: Autentica credenciales contra el microservicio de usuarios. */
    @POST("api/usuarios/login")
    suspend fun iniciarSesion(@Body request: LoginRequestDto): LoginResponseDto

    /** Endpoint 7: Registra un nuevo usuario en el microservicio de usuarios. */
    @POST("api/usuarios")
    suspend fun registrarUsuario(@Body usuario: UsuarioDto): UsuarioDto
}

/**
 * Contrato Retrofit para la API pública externa **Open-Meteo** (`https://api.open-meteo.com/`),
 * utilizada para mostrar condiciones meteorológicas y alertas operativas en San Joaquín.
 */
interface ClimaApiService {

    /** Endpoint 8 (API Externa): Obtiene el clima actual para las coordenadas comunales. */
    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current_weather") currentWeather: Boolean = true
    ): ClimaResponseDto
}

/**
 * Contrato Retrofit para la API pública externa **Nominatim OpenStreetMap**
 * (`https://nominatim.openstreetmap.org/`), utilizada para geocodificación inversa.
 */
interface GeocodingApiService {

    /** Endpoint 9 (API Externa): Resuelve una dirección legible desde latitud/longitud GPS. */
    @GET("reverse")
    suspend fun obtenerDireccionDesdeCoordenadas(
        @Query("format") format: String = "json",
        @Query("lat") latitud: Double,
        @Query("lon") longitud: Double,
        @Query("zoom") zoom: Int = 18,
        @Query("addressdetails") addressDetails: Int = 1
    ): NominatimResponseDto
}
