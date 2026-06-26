package com.tecsup.autocareparking

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.tecsup.autocareparking.data.cloud.CloudSyncService
import com.tecsup.autocareparking.data.local.AppDatabase
import com.tecsup.autocareparking.data.remote.OpenAiAssistantService
import com.tecsup.autocareparking.data.remote.RetrofitClient
import com.tecsup.autocareparking.data.repository.AutoRepository
import com.tecsup.autocareparking.data.session.FirebaseSessionManager
import com.tecsup.autocareparking.notifications.AssistantNotificationManager
import com.tecsup.autocareparking.notifications.AssistantReplyNotifier

class CarlthAppContainer(context: Context) {
    private val preferences = context.getSharedPreferences("autocare_prefs", Context.MODE_PRIVATE)

    init {
        resetLegacyLocalDataOnce(context)
    }

    private val sessionManager = FirebaseSessionManager(context)
    private val cloudSyncService = CloudSyncService(
        firestore = if (sessionManager.isCloudReady()) FirebaseFirestore.getInstance() else null
    )
    private val database = AppDatabase.getInstance(context)

    val autoRepository = AutoRepository(
        vehicleLogDao = database.vehicleLogDao(),
        weatherCacheDao = database.weatherCacheDao(),
        weatherApiService = RetrofitClient.weatherApi,
        preferences = preferences,
        sessionManager = sessionManager,
        cloudSyncService = cloudSyncService
    )

    val openAiAssistantService = OpenAiAssistantService()
    val assistantReplyNotifier: AssistantReplyNotifier = AssistantNotificationManager(context)

    private fun resetLegacyLocalDataOnce(context: Context) {
        if (preferences.getInt(KEY_EMPTY_START_VERSION, 0) >= EMPTY_START_VERSION) return

        context.deleteDatabase("autocare_parking.db")
        preferences.edit()
            .remove("car_model")
            .putInt(KEY_EMPTY_START_VERSION, EMPTY_START_VERSION)
            .apply()
    }

    private companion object {
        const val EMPTY_START_VERSION = 1
        const val KEY_EMPTY_START_VERSION = "empty_start_version"
    }
}
