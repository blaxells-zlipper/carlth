package com.tecsup.autocareparking.data.remote

import com.google.gson.annotations.SerializedName

data class WeatherResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentWeatherDto
)

data class CurrentWeatherDto(
    val time: String,
    @SerializedName("temperature_2m")
    val temperature: Double,
    val precipitation: Double,
    @SerializedName("wind_speed_10m")
    val windSpeed: Double
)
