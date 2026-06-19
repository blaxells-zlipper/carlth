package com.tecsup.autocareparking.data.repository

import android.content.SharedPreferences
import com.tecsup.autocareparking.data.local.LOG_CLEANING
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.LOG_PARTS
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.data.local.VehicleLogDao
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheDao
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.data.remote.WeatherApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AutoRepository(
    private val vehicleLogDao: VehicleLogDao,
    private val weatherCacheDao: WeatherCacheDao,
    private val weatherApiService: WeatherApiService,
    private val preferences: SharedPreferences
) {
    private val carModelFlow = MutableStateFlow(getCarModel())

    fun observeLogs(): Flow<List<VehicleLogEntity>> = vehicleLogDao.observeLogs()

    fun observeLogById(id: Long): Flow<VehicleLogEntity?> = vehicleLogDao.observeLogById(id)

    fun observeLastWeather(): Flow<WeatherCacheEntity?> = weatherCacheDao.observeLastWeather()

    fun observeCarModel(): StateFlow<String> = carModelFlow.asStateFlow()

    fun getCarModel(): String = preferences.getString(KEY_CAR_MODEL, "").orEmpty()

    fun saveCarModel(model: String) {
        val cleanModel = model.trim()
        preferences.edit().putString(KEY_CAR_MODEL, cleanModel).apply()
        carModelFlow.value = cleanModel
    }

    suspend fun seedInitialDataIfNeeded() {
        if (weatherCacheDao.countWeather() == 0) {
            weatherCacheDao.upsert(
                WeatherCacheEntity(
                    placeName = "Lima",
                    latitude = -12.0464,
                    longitude = -77.0428,
                    temperature = 22.0,
                    windSpeed = 12.0,
                    precipitation = 0.0
                )
            )
        }

        if (vehicleLogDao.countLogs() > 0) return

        vehicleLogDao.insertAll(
            listOf(
                VehicleLogEntity(
                    title = "Cambio de aceite",
                    type = LOG_MAINTENANCE,
                    description = "Servicio base: aceite, filtro y revision general.",
                    cost = 180.0,
                    odometerKm = 42000,
                    date = "2026-06-12",
                    locationName = "Taller de confianza",
                    maintenanceEveryKm = 5000,
                    nextMaintenanceKm = 47000
                ),
                VehicleLogEntity(
                    title = "Tanque lleno",
                    type = LOG_FUEL,
                    description = "Registro de combustible para seguimiento mensual.",
                    cost = 165.5,
                    odometerKm = 42120,
                    date = "2026-06-12",
                    locationName = "Grifo cercano"
                ),
                VehicleLogEntity(
                    title = "Lavado completo",
                    type = LOG_CLEANING,
                    description = "Lavado exterior e interior.",
                    cost = 35.0,
                    odometerKm = 42150,
                    date = "2026-06-12",
                    locationName = "Car wash"
                ),
                VehicleLogEntity(
                    title = "Pastillas de freno",
                    type = LOG_PARTS,
                    description = "Compra de repuesto para mantenimiento preventivo.",
                    cost = 120.0,
                    odometerKm = 42155,
                    date = "2026-06-12",
                    locationName = "Tienda de repuestos"
                ),
                VehicleLogEntity(
                    title = "Parking Tecsup",
                    type = LOG_PARKING,
                    description = "Ubicacion guardada para mapa offline y ruta online.",
                    cost = 0.0,
                    odometerKm = 42160,
                    date = "2026-06-12",
                    locationName = "Estacionamiento principal",
                    latitude = -12.0453,
                    longitude = -77.0311
                )
            )
        )
    }

    suspend fun saveLog(log: VehicleLogEntity): Long {
        return if (log.id == 0L) {
            vehicleLogDao.insert(log)
        } else {
            vehicleLogDao.update(log)
            log.id
        }
    }

    suspend fun deleteLog(log: VehicleLogEntity) {
        vehicleLogDao.delete(log)
    }

    suspend fun fetchWeather(placeName: String, latitude: Double, longitude: Double): Result<WeatherCacheEntity> {
        return runCatching {
            val response = weatherApiService.getCurrentWeather(latitude, longitude)
            WeatherCacheEntity(
                placeName = placeName,
                latitude = latitude,
                longitude = longitude,
                temperature = response.current.temperature,
                windSpeed = response.current.windSpeed,
                precipitation = response.current.precipitation
            ).also { weatherCacheDao.upsert(it) }
        }
    }

    private companion object {
        const val KEY_CAR_MODEL = "car_model"
    }
}
