package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.local.LOG_CLEANING
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.data.local.LOG_PARTS
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.data.repository.AutoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val carModel: String = "",
    val recentLogs: List<VehicleLogEntity> = emptyList(),
    val totalSpent: Double = 0.0,
    val fuelSpent: Double = 0.0,
    val maintenanceSpent: Double = 0.0,
    val cleaningSpent: Double = 0.0,
    val partsSpent: Double = 0.0,
    val parkingSpent: Double = 0.0,
    val nextMaintenanceKm: Int? = null,
    val lastWeather: WeatherCacheEntity? = null
)

class HomeViewModel(
    private val repository: AutoRepository
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeLogs(),
        repository.observeLastWeather(),
        repository.observeCarModel()
    ) { logs, weather, carModel ->
        val maintenanceLogs = logs.filter { it.type == LOG_MAINTENANCE && it.nextMaintenanceKm > 0 }
        HomeUiState(
            carModel = carModel,
            recentLogs = logs.take(4),
            totalSpent = logs.sumOf { it.cost },
            fuelSpent = logs.filter { it.type == LOG_FUEL }.sumOf { it.cost },
            maintenanceSpent = logs.filter { it.type == LOG_MAINTENANCE }.sumOf { it.cost },
            cleaningSpent = logs.filter { it.type == LOG_CLEANING }.sumOf { it.cost },
            partsSpent = logs.filter { it.type == LOG_PARTS }.sumOf { it.cost },
            parkingSpent = logs.filter { it.type == LOG_PARKING }.sumOf { it.cost },
            nextMaintenanceKm = maintenanceLogs.minOfOrNull { it.nextMaintenanceKm },
            lastWeather = weather
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(carModel = repository.getCarModel())
    )

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
        }
    }

    fun logout() {
        repository.saveCarModel("")
    }
}
