package com.tecsup.autocareparking.data.cloud

import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheEntity

data class CloudSnapshot(
    val carModel: String = "",
    val logs: List<CloudVehicleLog> = emptyList(),
    val weather: CloudWeatherCache? = null,
    val chatMessages: List<CloudChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CloudVehicleLog(
    val id: Long = 0,
    val title: String = "",
    val type: String = "",
    val description: String = "",
    val cost: Double = 0.0,
    val odometerKm: Int = 0,
    val date: String = "",
    val locationName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val maintenanceEveryKm: Int = 5000,
    val nextMaintenanceKm: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class CloudWeatherCache(
    val placeName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val temperature: Double = 0.0,
    val windSpeed: Double = 0.0,
    val precipitation: Double = 0.0,
    val fetchedAt: Long = System.currentTimeMillis()
)

data class CloudChatMessage(
    val text: String = "",
    val isUser: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

fun VehicleLogEntity.toCloudModel(): CloudVehicleLog = CloudVehicleLog(
    id = id,
    title = title,
    type = type,
    description = description,
    cost = cost,
    odometerKm = odometerKm,
    date = date,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    maintenanceEveryKm = maintenanceEveryKm,
    nextMaintenanceKm = nextMaintenanceKm,
    createdAt = createdAt
)

fun CloudVehicleLog.toEntity(): VehicleLogEntity = VehicleLogEntity(
    id = id,
    title = title,
    type = type,
    description = description,
    cost = cost,
    odometerKm = odometerKm,
    date = date,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
    maintenanceEveryKm = maintenanceEveryKm,
    nextMaintenanceKm = nextMaintenanceKm,
    createdAt = createdAt
)

fun WeatherCacheEntity.toCloudModel(): CloudWeatherCache = CloudWeatherCache(
    placeName = placeName,
    latitude = latitude,
    longitude = longitude,
    temperature = temperature,
    windSpeed = windSpeed,
    precipitation = precipitation,
    fetchedAt = fetchedAt
)

fun CloudWeatherCache.toEntity(): WeatherCacheEntity = WeatherCacheEntity(
    placeName = placeName,
    latitude = latitude,
    longitude = longitude,
    temperature = temperature,
    windSpeed = windSpeed,
    precipitation = precipitation,
    fetchedAt = fetchedAt
)
