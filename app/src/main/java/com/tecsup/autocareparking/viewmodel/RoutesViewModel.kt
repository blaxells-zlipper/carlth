package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.data.repository.AutoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServicePlace(
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

data class RoutesUiState(
    val lastWeather: WeatherCacheEntity? = null,
    val parkingLocations: List<VehicleLogEntity> = emptyList(),
    val servicePlaces: List<ServicePlace> = defaultPlaces,
    val destination: String = "",
    val isLoadingWeather: Boolean = false,
    val weatherError: String? = null
)

class RoutesViewModel(
    private val repository: AutoRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(RoutesUiState())
    val uiState: StateFlow<RoutesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeLastWeather(),
                repository.observeLogs()
            ) { weather, logs ->
                weather to logs.filter { it.type == LOG_PARKING && it.latitude != null && it.longitude != null }
            }.collect { (weather, parkingLocations) ->
                _uiState.update { it.copy(lastWeather = weather, parkingLocations = parkingLocations) }
            }
        }
    }

    fun onDestinationChange(value: String) = _uiState.update { it.copy(destination = value) }

    fun fetchWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
            repository.fetchWeather(
                placeName = "Lima",
                latitude = -12.0464,
                longitude = -77.0428
            )
                .onSuccess {
                    _uiState.update { state -> state.copy(isLoadingWeather = false, weatherError = null) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            weatherError = error.message ?: "No se pudo obtener clima online"
                        )
                    }
                }
        }
    }
}

private val defaultPlaces = listOf(
    ServicePlace("Mecanica Central", "Mecanica", "Av. principal 120", -12.0460, -77.0305),
    ServicePlace("Grifo Cercano", "Gasolina", "Av. Javier Prado", -12.0488, -77.0330),
    ServicePlace("Auto Limpio", "Limpieza", "Calle Los Motores 210", -12.0438, -77.0285)
)
