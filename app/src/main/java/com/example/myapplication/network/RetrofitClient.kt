package com.example.myapplication.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Proveedor centralizado de clientes Retrofit y OkHttp para `Security_Muni`.
 *
 * Configura tres instancias separadas:
 * 1. [apiService]: Microservicios propios en Spring Boot (`http://10.0.2.2:8080/`).
 * 2. [climaApiService]: API pública Open-Meteo (`https://api.open-meteo.com/`).
 * 3. [geocodingApiService]: API pública Nominatim OpenStreetMap (`https://nominatim.openstreetmap.org/`).
 */
object RetrofitClient {

    /** URL base del backend Spring Boot accesible desde el emulador Android (`10.0.2.2`). */
    const val BASE_URL_BACKEND = "http://10.0.2.2:8080/"
    const val BASE_URL_CLIMA = "https://api.open-meteo.com/"
    const val BASE_URL_GEOCODING = "https://nominatim.openstreetmap.org/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val userAgentInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("User-Agent", "SecurityMuniSanJoaquin/1.0 (DuocUC DSY1105)")
            .build()
        chain.proceed(request)
    }

    private val backendOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    private val externalOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(userAgentInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    /** Servicio principal hacia los microservicios propios Spring Boot. */
    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_BACKEND)
            .client(backendOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    /** Servicio externo para consultar condiciones climáticas actuales en San Joaquín. */
    val climaApiService: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_CLIMA)
            .client(externalOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }

    /** Servicio externo para geocodificación inversa de coordenadas GPS. */
    val geocodingApiService: GeocodingApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_GEOCODING)
            .client(externalOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeocodingApiService::class.java)
    }
}
