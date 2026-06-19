package com.tecsup.autocareparking.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

const val LOG_FUEL = "COMBUSTIBLE"
const val LOG_MAINTENANCE = "MANTENIMIENTO"
const val LOG_CLEANING = "LIMPIEZA"
const val LOG_PARTS = "PARTES"
const val LOG_PARKING = "PARKING"

@Entity(tableName = "vehicle_logs")
data class VehicleLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val type: String,
    val description: String,
    val cost: Double,
    val odometerKm: Int,
    val date: String,
    val locationName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val maintenanceEveryKm: Int = 5000,
    val nextMaintenanceKm: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
