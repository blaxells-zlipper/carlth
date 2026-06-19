package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.local.LOG_CLEANING
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.data.local.LOG_PARTS
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.repository.AutoRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class ExpensesUiState(
    val logs: List<VehicleLogEntity> = emptyList(),
    val fromDate: String = "",
    val toDate: String = LocalDate.now().toString(),
    val selectedType: String = "TODOS",
    val totalSpent: Double = 0.0,
    val categoryTotals: Map<String, Double> = emptyMap()
)

class ExpensesViewModel(
    repository: AutoRepository
) : ViewModel() {
    private val filters = MutableStateFlow(
        ExpensesUiState(
            fromDate = LocalDate.now().withDayOfMonth(1).toString(),
            toDate = LocalDate.now().toString()
        )
    )

    val uiState: StateFlow<ExpensesUiState> = combine(
        repository.observeLogs(),
        filters
    ) { logs, currentFilters ->
        val filteredLogs = logs.filter { log ->
            val matchesFrom = currentFilters.fromDate.isBlank() || log.date >= currentFilters.fromDate
            val matchesTo = currentFilters.toDate.isBlank() || log.date <= currentFilters.toDate
            val matchesType = currentFilters.selectedType == ALL_TYPES || log.type == currentFilters.selectedType
            matchesFrom && matchesTo && matchesType
        }
        currentFilters.copy(
            logs = filteredLogs,
            totalSpent = filteredLogs.sumOf { it.cost },
            categoryTotals = categories.associateWith { type ->
                filteredLogs.filter { it.type == type }.sumOf { it.cost }
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = filters.value
    )

    fun onFromDateChange(value: String) = filters.update { it.copy(fromDate = value) }

    fun onToDateChange(value: String) = filters.update { it.copy(toDate = value) }

    fun onTypeChange(value: String) = filters.update { it.copy(selectedType = value) }

    fun useTodayAsEndDate() = filters.update { it.copy(toDate = LocalDate.now().toString()) }

    companion object {
        const val ALL_TYPES = "TODOS"
        val categories = listOf(LOG_FUEL, LOG_MAINTENANCE, LOG_CLEANING, LOG_PARTS, LOG_PARKING)
    }
}
