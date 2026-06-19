package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.repository.AutoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LogFormUiState(
    val id: Long = 0,
    val title: String = "",
    val type: String = LOG_FUEL,
    val description: String = "",
    val cost: String = "",
    val odometerKm: String = "",
    val date: String = "2026-06-12",
    val locationName: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val maintenanceEveryKm: String = "5000",
    val nextMaintenanceKm: String = "",
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class LogFormViewModel(
    private val repository: AutoRepository,
    private val logId: Long?
) : ViewModel() {
    private val _uiState = MutableStateFlow(LogFormUiState(isEditing = logId != null))
    val uiState: StateFlow<LogFormUiState> = _uiState.asStateFlow()

    init {
        if (logId != null) {
            viewModelScope.launch {
                val log = repository.observeLogById(logId).filterNotNull().first()
                _uiState.value = LogFormUiState(
                    id = log.id,
                    title = log.title,
                    type = log.type,
                    description = log.description,
                    cost = log.cost.toString(),
                    odometerKm = log.odometerKm.toString(),
                    date = log.date,
                    locationName = log.locationName,
                    latitude = log.latitude?.toString().orEmpty(),
                    longitude = log.longitude?.toString().orEmpty(),
                    maintenanceEveryKm = log.maintenanceEveryKm.toString(),
                    nextMaintenanceKm = log.nextMaintenanceKm.takeIf { it > 0 }?.toString().orEmpty(),
                    isEditing = true
                )
            }
        }
    }

    fun onTitleChange(value: String) = updateState { copy(title = value, errorMessage = null) }
    fun onTypeChange(value: String) = updateState { copy(type = value) }
    fun onDescriptionChange(value: String) = updateState { copy(description = value) }
    fun onCostChange(value: String) = updateState { copy(cost = value, errorMessage = null) }
    fun onOdometerChange(value: String) = updateState { copy(odometerKm = value, errorMessage = null) }
    fun onDateChange(value: String) = updateState { copy(date = value) }
    fun onLocationChange(value: String) = updateState { copy(locationName = value) }
    fun onLatitudeChange(value: String) = updateState { copy(latitude = value) }
    fun onLongitudeChange(value: String) = updateState { copy(longitude = value) }
    fun onMaintenanceEveryKmChange(value: String) = updateState { copy(maintenanceEveryKm = value) }
    fun onNextMaintenanceKmChange(value: String) = updateState { copy(nextMaintenanceKm = value) }

    fun saveLog(onSaved: (Long) -> Unit) {
        val current = _uiState.value
        val costValue = current.cost.toDoubleOrNull()
        val odometerValue = current.odometerKm.toIntOrNull()
        if (current.title.isBlank() || costValue == null || odometerValue == null) {
            _uiState.update { it.copy(errorMessage = "Titulo, costo y kilometraje son obligatorios") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val intervalKm = current.maintenanceEveryKm.toIntOrNull() ?: 5000
            val nextKm = current.nextMaintenanceKm.toIntOrNull()
                ?: if (current.type == com.tecsup.autocareparking.data.local.LOG_MAINTENANCE) odometerValue + intervalKm else 0

            val savedId = repository.saveLog(
                VehicleLogEntity(
                    id = current.id,
                    title = current.title.trim(),
                    type = current.type,
                    description = current.description.trim(),
                    cost = costValue,
                    odometerKm = odometerValue,
                    date = current.date.trim(),
                    locationName = current.locationName.trim().ifBlank { "Sin ubicacion" },
                    latitude = current.latitude.toDoubleOrNull(),
                    longitude = current.longitude.toDoubleOrNull(),
                    maintenanceEveryKm = intervalKm,
                    nextMaintenanceKm = nextKm
                )
            )
            _uiState.update { it.copy(isSaving = false) }
            onSaved(savedId)
        }
    }

    private fun updateState(transform: LogFormUiState.() -> LogFormUiState) {
        _uiState.update { current -> current.transform() }
    }
}
