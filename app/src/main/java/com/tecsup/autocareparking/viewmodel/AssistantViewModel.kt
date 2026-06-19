package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import com.tecsup.autocareparking.data.repository.AutoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

data class AssistantUiState(
    val carModel: String = "",
    val input: String = "",
    val messages: List<ChatMessage> = emptyList()
)

class AssistantViewModel(
    repository: AutoRepository
) : ViewModel() {
    private val model = repository.getCarModel().ifBlank { "tu auto" }
    private val _uiState = MutableStateFlow(
        AssistantUiState(
            carModel = model,
            messages = listOf(
                ChatMessage(
                    text = "Hola. En esta Parte 1 puedo orientarte con los gastos, mantenimientos, clima y rutas guardadas de $model.",
                    isUser = false
                )
            )
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onInputChange(value: String) = _uiState.update { it.copy(input = value) }

    fun sendMessage() {
        val question = _uiState.value.input.trim()
        if (question.isBlank()) return

        val answer = buildString {
            append("Para $model, revisa el HUD: en Gastos filtras por fechas y categorias; ")
            append("en Rutas actualizas el clima online y abres navegacion externa; ")
            append("en Detalle puedes editar, eliminar o mandar un mantenimiento al calendario. ")
            append("La conexion real con IA queda preparada para la siguiente parte del proyecto.")
        }

        _uiState.update {
            it.copy(
                input = "",
                messages = it.messages + ChatMessage(question, true) + ChatMessage(answer, false)
            )
        }
    }
}
