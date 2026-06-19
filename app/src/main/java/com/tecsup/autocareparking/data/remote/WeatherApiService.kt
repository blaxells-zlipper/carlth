package com.tecsup.autocareparking.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApiService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,precipitation,wind_speed_10m",
        @Query("timezone") timezone: String = "auto"
    ): WeatherResponse
}
