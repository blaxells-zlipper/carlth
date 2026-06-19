package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.repository.AutoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LogDetailUiState(
    val log: VehicleLogEntity? = null,
    val isLoading: Boolean = true
)

class LogDetailViewModel(
    private val repository: AutoRepository,
    logId: Long
) : ViewModel() {
    val uiState: StateFlow<LogDetailUiState> = repository.observeLogById(logId)
        .map { log -> LogDetailUiState(log = log, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LogDetailUiState()
        )

    fun deleteLog(log: VehicleLogEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteLog(log)
            onDeleted()
        }
    }
}
