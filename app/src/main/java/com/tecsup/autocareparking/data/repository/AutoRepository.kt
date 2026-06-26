package com.tecsup.autocareparking.data.repository

import android.content.SharedPreferences
import com.tecsup.autocareparking.data.cloud.CloudChatMessage
import com.tecsup.autocareparking.data.cloud.CloudSnapshot
import com.tecsup.autocareparking.data.cloud.CloudSyncService
import com.tecsup.autocareparking.data.cloud.toCloudModel
import com.tecsup.autocareparking.data.cloud.toEntity
import com.tecsup.autocareparking.data.local.VehicleLogDao
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheDao
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.data.remote.WeatherApiService
import com.tecsup.autocareparking.data.session.FirebaseSessionManager
import com.tecsup.autocareparking.data.session.UserSessionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class AutoRepository(
    private val vehicleLogDao: VehicleLogDao,
    private val weatherCacheDao: WeatherCacheDao,
    private val weatherApiService: WeatherApiService,
    private val preferences: SharedPreferences,
    private val sessionManager: FirebaseSessionManager,
    private val cloudSyncService: CloudSyncService
) {
    private val carModelFlow = MutableStateFlow(getCarModel())

    val sessionState: Flow<UserSessionState> = sessionManager.sessionState

    fun observeLogs(): Flow<List<VehicleLogEntity>> = vehicleLogDao.observeLogs()

    fun observeLogById(id: Long): Flow<VehicleLogEntity?> = vehicleLogDao.observeLogById(id)

    fun observeLastWeather(): Flow<WeatherCacheEntity?> = weatherCacheDao.observeLastWeather()

    fun observeCarModel(): StateFlow<String> = carModelFlow.asStateFlow()

    fun googleSignInIntent() = sessionManager.googleSignInIntent()

    suspend fun signInWithEmail(email: String, password: String) = sessionManager.signInWithEmail(email, password)

    suspend fun registerWithEmail(displayName: String, email: String, password: String) =
        sessionManager.registerWithEmail(displayName, email, password)

    suspend fun signInWithGoogleIntent(data: android.content.Intent?) = sessionManager.signInWithGoogleIntent(data)

    suspend fun signOut(): Result<Unit> {
        val result = sessionManager.signOut()
        clearLocalData()
        return result
    }

    suspend fun getLogsOnce(): List<VehicleLogEntity> = vehicleLogDao.getAllLogs()

    suspend fun getLastWeatherOnce(): WeatherCacheEntity? = weatherCacheDao.getLastWeather()

    fun getCarModel(): String = preferences.getString(KEY_CAR_MODEL, "").orEmpty()

    fun getChatMessages(): List<CloudChatMessage> {
        val raw = preferences.getString(KEY_CHAT_MESSAGES, "[]").orEmpty()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                CloudChatMessage(
                    text = item.optString("text"),
                    isUser = item.optBoolean("isUser"),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis())
                )
            }.filter { it.text.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    suspend fun saveChatMessages(messages: List<CloudChatMessage>) {
        saveChatMessagesLocally(messages)
        pushSnapshotIfAuthenticated()
    }

    suspend fun saveCarModel(model: String) {
        val cleanModel = model.trim()
        preferences.edit().putString(KEY_CAR_MODEL, cleanModel).apply()
        carModelFlow.value = cleanModel
        pushSnapshotIfAuthenticated()
    }

    suspend fun clearLocalData() {
        vehicleLogDao.deleteAll()
        weatherCacheDao.deleteAll()
        preferences.edit()
            .putString(KEY_CAR_MODEL, "")
            .putString(KEY_CHAT_MESSAGES, "[]")
            .apply()
        carModelFlow.value = ""
    }

    suspend fun loadAccountSnapshotOrStartEmpty() {
        val uid = sessionManager.currentUid() ?: return
        val remote = cloudSyncService.loadSnapshot(uid)
        clearLocalData()
        if (remote == null || remote.isEmpty()) {
            pushSnapshotIfAuthenticated()
            return
        }
        applySnapshot(remote)
    }

    suspend fun seedInitialDataIfNeeded() = Unit

    suspend fun saveLog(log: VehicleLogEntity): Long {
        val savedId = if (log.id == 0L) {
            vehicleLogDao.insert(log)
        } else {
            vehicleLogDao.update(log)
            log.id
        }
        pushSnapshotIfAuthenticated()
        return savedId
    }

    suspend fun deleteLog(log: VehicleLogEntity) {
        vehicleLogDao.delete(log)
        pushSnapshotIfAuthenticated()
    }

    suspend fun fetchWeather(placeName: String, latitude: Double, longitude: Double): Result<WeatherCacheEntity> {
        return runCatching {
            val response = weatherApiService.getCurrentWeather(latitude, longitude)
            WeatherCacheEntity(
                placeName = placeName,
                latitude = latitude,
                longitude = longitude,
                temperature = response.current.temperature,
                windSpeed = response.current.windSpeed,
                precipitation = response.current.precipitation
            ).also {
                weatherCacheDao.upsert(it)
                pushSnapshotIfAuthenticated()
            }
        }
    }

    suspend fun syncCloudSnapshot() {
        pushSnapshotIfAuthenticated()
    }

    private suspend fun pushSnapshotIfAuthenticated() {
        val uid = sessionManager.currentUid() ?: return
        if (!cloudSyncService.isAvailable) return
        val snapshot = buildLocalSnapshot()
        runCatching {
            cloudSyncService.saveSnapshot(uid, snapshot)
        }
    }

    private suspend fun applySnapshot(snapshot: CloudSnapshot) {
        preferences.edit().putString(KEY_CAR_MODEL, snapshot.carModel).apply()
        carModelFlow.value = snapshot.carModel
        vehicleLogDao.deleteAll()
        weatherCacheDao.deleteAll()
        saveChatMessagesLocally(snapshot.chatMessages)
        if (snapshot.logs.isNotEmpty()) {
            vehicleLogDao.insertAll(snapshot.logs.map { it.toEntity() })
        }
        snapshot.weather?.let { weatherCacheDao.upsert(it.toEntity()) }
    }

    private suspend fun buildLocalSnapshot(): CloudSnapshot {
        return CloudSnapshot(
            carModel = getCarModel(),
            logs = getLogsOnce().map { it.toCloudModel() },
            weather = getLastWeatherOnce()?.toCloudModel(),
            chatMessages = getChatMessages()
        )
    }

    private fun CloudSnapshot.isEmpty(): Boolean {
        return carModel.isBlank() && logs.isEmpty() && weather == null && chatMessages.isEmpty()
    }

    private fun saveChatMessagesLocally(messages: List<CloudChatMessage>) {
        val array = JSONArray()
        messages.takeLast(MAX_CHAT_MESSAGES).forEach { message ->
            array.put(
                JSONObject()
                    .put("text", message.text)
                    .put("isUser", message.isUser)
                    .put("createdAt", message.createdAt)
            )
        }
        preferences.edit().putString(KEY_CHAT_MESSAGES, array.toString()).apply()
    }

    private companion object {
        const val KEY_CAR_MODEL = "car_model"
        const val KEY_CHAT_MESSAGES = "chat_messages"
        const val MAX_CHAT_MESSAGES = 40
    }
}
