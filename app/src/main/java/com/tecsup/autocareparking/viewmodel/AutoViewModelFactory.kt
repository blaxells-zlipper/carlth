package com.tecsup.autocareparking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tecsup.autocareparking.data.remote.OpenAiAssistantService
import com.tecsup.autocareparking.data.repository.AutoRepository
import com.tecsup.autocareparking.notifications.AssistantReplyNotifier

class AutoViewModelFactory(
    private val repository: AutoRepository,
    private val openAiAssistantService: OpenAiAssistantService,
    private val assistantReplyNotifier: AssistantReplyNotifier,
    private val logId: Long? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(repository) as T
            }

            modelClass.isAssignableFrom(ExpensesViewModel::class.java) -> {
                ExpensesViewModel(repository) as T
            }

            modelClass.isAssignableFrom(AssistantViewModel::class.java) -> {
                AssistantViewModel(repository, openAiAssistantService, assistantReplyNotifier) as T
            }

            modelClass.isAssignableFrom(RoutesViewModel::class.java) -> {
                RoutesViewModel(repository) as T
            }

            modelClass.isAssignableFrom(CarSetupViewModel::class.java) -> {
                CarSetupViewModel(repository) as T
            }

            modelClass.isAssignableFrom(LogDetailViewModel::class.java) -> {
                LogDetailViewModel(repository, requireNotNull(logId)) as T
            }

            modelClass.isAssignableFrom(LogFormViewModel::class.java) -> {
                LogFormViewModel(repository, logId) as T
            }

            else -> throw IllegalArgumentException("ViewModel no soportado: ${modelClass.name}")
        }
    }
}
