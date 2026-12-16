package com.example.modoguardian.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class WeatherResponse(
    val current: WeatherCurrent
)

data class WeatherCurrent(
    val time: String,

    @SerializedName("temperature_2m")
    val temperatura: Double,

    @SerializedName("wind_speed_10m")
    val viento: Double,

    @SerializedName("weather_code")
    val codigo: Int
)

interface WeatherApi {

    @GET("v1/forecast")
    suspend fun consultar(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String,
        @Query("timezone") zona: String
    ): WeatherResponse
}

object WeatherRepository {

    private val api = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherApi::class.java)

    suspend fun consultar(): WeatherCurrent {

        return api.consultar(
            -33.45,
            -70.66,
            "temperature_2m,wind_speed_10m,weather_code",
            "America/Santiago"
        ).current
    }
}
