package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.data.repository.AutoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CarSetupUiState(
    val carModel: String = "",
    val errorMessage: String? = null
)

class CarSetupViewModel(
    private val repository: AutoRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(CarSetupUiState(repository.getCarModel()))
    val uiState: StateFlow<CarSetupUiState> = _uiState.asStateFlow()

    fun onCarModelChange(value: String) = _uiState.update { it.copy(carModel = value, errorMessage = null) }

    fun save(onSaved: () -> Unit) {
        val model = _uiState.value.carModel.trim()
        if (model.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Ingresa el modelo del auto") }
            return
        }
        viewModelScope.launch {
            runCatching {
                repository.saveCarModel(model)
            }.onSuccess {
                onSaved()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo guardar el modelo del auto")
                }
            }
        }
    }
}
