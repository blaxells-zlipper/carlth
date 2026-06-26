package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.autocareparking.BuildConfig
import com.tecsup.autocareparking.data.cloud.CloudChatMessage
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.data.remote.OpenAiAssistantService
import com.tecsup.autocareparking.data.repository.AutoRepository
import com.tecsup.autocareparking.notifications.AssistantReplyNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

data class AssistantUiState(
    val carModel: String = "",
    val input: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isAuthenticated: Boolean = false,
    val isSending: Boolean = false,
    val apiReady: Boolean = false,
    val errorMessage: String? = null
)

class AssistantViewModel(
    private val repository: AutoRepository,
    private val openAiAssistantService: OpenAiAssistantService,
    private val replyNotifier: AssistantReplyNotifier
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AssistantUiState(
            carModel = repository.getCarModel().ifBlank { "tu auto" },
            apiReady = BuildConfig.OPENAI_API_KEY.isNotBlank()
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sessionState.collect { session ->
                val currentModel = repository.getCarModel().ifBlank { "tu auto" }
                _uiState.update {
                    it.copy(
                        carModel = currentModel,
                        isAuthenticated = session.isAuthenticated,
                        messages = if (session.isAuthenticated) {
                            repository.getChatMessages()
                                .map { message -> ChatMessage(message.text, message.isUser) }
                                .ifEmpty { initialMessages(currentModel) }
                        } else {
                            emptyList()
                        },
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onInputChange(value: String) = _uiState.update { it.copy(input = value, errorMessage = null) }

    fun sendMessage() {
        if (!_uiState.value.isAuthenticated) {
            _uiState.update { it.copy(errorMessage = "Inicia sesion para usar el chat.") }
            return
        }

        val question = _uiState.value.input.trim()
        if (question.isBlank()) return

        _uiState.update {
            it.copy(
                input = "",
                messages = it.messages + ChatMessage(question, true),
                isSending = true
            )
        }
        persistMessages(_uiState.value.messages)

        viewModelScope.launch {
            val result = openAiAssistantService.generateReply(
                userPrompt = question,
                contextPrompt = buildContextPrompt()
            )
            val answer = result.getOrElse { error ->
                buildFallbackAnswer(error.message ?: "No se pudo conectar con OpenAI")
            }

            _uiState.update {
                it.copy(
                    messages = it.messages + ChatMessage(answer, false),
                    isSending = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
            persistMessages(_uiState.value.messages)
            replyNotifier.notifyReply(answer)
        }
    }

    private suspend fun buildContextPrompt(): String {
        val carModel = repository.getCarModel().ifBlank { "modelo no registrado" }
        val logs = repository.getLogsOnce()
        val weather = repository.getLastWeatherOnce()
        val chatHistory = _uiState.value.messages.takeLast(8)

        return buildString {
            appendLine("Eres el asistente virtual de Carlth.")
            appendLine("Responde en espanol, breve y practico.")
            appendLine("Debes usar primero los datos guardados abajo. No preguntes el modelo del carro ni los gastos si ya estan en este contexto.")
            appendLine("Si no hay datos suficientes para una cifra exacta, estima usando los registros disponibles y aclara que es una estimacion.")
            appendLine()
            appendLine("DATOS DEL USUARIO")
            appendLine("Modelo del carro: $carModel")
            appendLine(summarizeCosts(logs))
            appendLine(summarizeMaintenance(logs))
            appendLine(summarizeRoutes(logs))
            appendLine(summarizeWeather(weather))
            appendLine()
            appendLine("ULTIMOS REGISTROS")
            appendLine(summarizeRecentLogs(logs))
            appendLine()
            appendLine("HISTORIAL RECIENTE DEL CHAT")
            appendLine(
                chatHistory.joinToString(separator = "\n") { message ->
                    "${if (message.isUser) "Usuario" else "Asistente"}: ${message.text.take(220)}"
                }.ifBlank { "Sin mensajes previos." }
            )
        }
    }

    private fun buildFallbackAnswer(reason: String): String {
        return buildString {
            append("No pude conectar OpenAI ahora mismo. ")
            append("Detalle: ")
            append(reason)
        }
    }

    private fun initialMessages(currentModel: String): List<ChatMessage> {
        return listOf(
            ChatMessage(
                text = "Hola. Puedo ayudarte con gastos, mantenimientos, clima, rutas y el uso de Carlth para $currentModel.",
                isUser = false
            )
        )
    }

    private fun persistMessages(messages: List<ChatMessage>) {
        viewModelScope.launch {
            repository.saveChatMessages(
                messages.map {
                    CloudChatMessage(text = it.text, isUser = it.isUser)
                }
            )
        }
    }

    private fun summarizeCosts(logs: List<VehicleLogEntity>): String {
        if (logs.isEmpty()) return "Gastos: no hay gastos registrados."

        val total = logs.sumOf { it.cost }
        val fuel = logs.filter { it.type == LOG_FUEL }
        val fuelTotal = fuel.sumOf { it.cost }
        val fuelAverage = if (fuel.isNotEmpty()) fuelTotal / fuel.size else 0.0
        val byType = logs
            .groupBy { it.type }
            .mapValues { entry -> entry.value.sumOf { it.cost } }
            .entries
            .sortedByDescending { it.value }
            .joinToString { "${it.key}: S/ ${money(it.value)}" }

        return buildString {
            append("Gastos: total registrado S/ ${money(total)}")
            append("; combustible S/ ${money(fuelTotal)}")
            if (fuel.isNotEmpty()) append(" en ${fuel.size} registros, promedio S/ ${money(fuelAverage)} por registro")
            append("; por categoria: $byType.")
        }
    }

    private fun summarizeMaintenance(logs: List<VehicleLogEntity>): String {
        val maintenance = logs.filter { it.type == LOG_MAINTENANCE }
        if (maintenance.isEmpty()) return "Mantenimiento: no hay mantenimientos registrados."

        val next = maintenance
            .filter { it.nextMaintenanceKm > 0 }
            .minByOrNull { it.nextMaintenanceKm }

        return buildString {
            append("Mantenimiento: ${maintenance.size} registros")
            next?.let {
                append("; proximo servicio aprox. a los ${it.nextMaintenanceKm} km por '${it.title}'")
            }
            append(".")
        }
    }

    private fun summarizeRoutes(logs: List<VehicleLogEntity>): String {
        val parkingLogs = logs.filter { it.type == LOG_PARKING || it.latitude != null || it.longitude != null }
        if (parkingLogs.isEmpty()) return "Rutas/parkings: no hay ubicaciones guardadas."

        return "Rutas/parkings guardados: " + parkingLogs
            .take(6)
            .joinToString { log ->
                val coords = if (log.latitude != null && log.longitude != null) " (${log.latitude}, ${log.longitude})" else ""
                "${log.title} en ${log.locationName}$coords"
            } + "."
    }

    private fun summarizeWeather(weather: WeatherCacheEntity?): String {
        return weather?.let {
            "Clima guardado: ${it.placeName}, ${it.temperature} C, viento ${it.windSpeed}, precipitacion ${it.precipitation}."
        } ?: "Clima guardado: no hay clima registrado."
    }

    private fun summarizeRecentLogs(logs: List<VehicleLogEntity>): String {
        if (logs.isEmpty()) return "Sin registros."

        return logs.take(10).joinToString(separator = "\n") { log ->
            "- ${log.date}: ${log.title}, ${log.type}, S/ ${money(log.cost)}, ${log.odometerKm} km, lugar: ${log.locationName}, nota: ${log.description.take(120)}"
        }
    }

    private fun money(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)
}
