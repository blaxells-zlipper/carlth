package com.tecsup.autocareparking.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.local.LOG_CLEANING
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.LOG_PARTS
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.data.repository.AutoRepository
import com.tecsup.autocareparking.data.session.UserSessionState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val carModel: String = "",
    val recentLogs: List<VehicleLogEntity> = emptyList(),
    val lastRouteVisited: String = "",
    val totalSpent: Double = 0.0,
    val fuelSpent: Double = 0.0,
    val maintenanceSpent: Double = 0.0,
    val cleaningSpent: Double = 0.0,
    val partsSpent: Double = 0.0,
    val parkingSpent: Double = 0.0,
    val nextMaintenanceKm: Int? = null,
    val lastWeather: WeatherCacheEntity? = null,
    val session: UserSessionState = UserSessionState()
)

class HomeViewModel(
    private val repository: AutoRepository
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeLogs(),
        repository.observeLastWeather(),
        repository.observeCarModel(),
        repository.sessionState
    ) { logs, weather, carModel, session ->
        val maintenanceLogs = logs.filter { it.type == LOG_MAINTENANCE && it.nextMaintenanceKm > 0 }
        val lastRouteVisited = logs.firstOrNull { it.locationName.isNotBlank() }?.locationName.orEmpty()
        HomeUiState(
            carModel = carModel,
            recentLogs = logs.take(4),
            lastRouteVisited = lastRouteVisited.ifBlank { "Sin ruta" },
            totalSpent = logs.sumOf { it.cost },
            fuelSpent = logs.filter { it.type == LOG_FUEL }.sumOf { it.cost },
            maintenanceSpent = logs.filter { it.type == LOG_MAINTENANCE }.sumOf { it.cost },
            cleaningSpent = logs.filter { it.type == LOG_CLEANING }.sumOf { it.cost },
            partsSpent = logs.filter { it.type == LOG_PARTS }.sumOf { it.cost },
            parkingSpent = logs.filter { it.type == LOG_PARKING }.sumOf { it.cost },
            nextMaintenanceKm = maintenanceLogs.minOfOrNull { it.nextMaintenanceKm },
            lastWeather = weather,
            session = session
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(carModel = repository.getCarModel())
    )

    suspend fun saveCarModel(model: String) {
        repository.saveCarModel(model)
    }

    fun googleSignInIntent(): Intent? = repository.googleSignInIntent()

    suspend fun signInWithEmail(email: String, password: String) = repository.signInWithEmail(email, password)

    suspend fun registerWithEmail(displayName: String, email: String, password: String) =
        repository.registerWithEmail(displayName, email, password)

    suspend fun signInWithGoogleIntent(data: Intent?) = repository.signInWithGoogleIntent(data)

    suspend fun logout() {
        repository.signOut()
    }

}
