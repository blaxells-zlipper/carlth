package com.tecsup.autocareparking

import android.content.Context
import com.tecsup.autocareparking.data.local.AppDatabase
import com.tecsup.autocareparking.data.remote.RetrofitClient
import com.tecsup.autocareparking.data.repository.AutoRepository

class AutoCareAppContainer(context: Context) {
    private val database = AppDatabase.getInstance(context)
    private val preferences = context.getSharedPreferences("autocare_prefs", Context.MODE_PRIVATE)

    val autoRepository = AutoRepository(
        vehicleLogDao = database.vehicleLogDao(),
        weatherCacheDao = database.weatherCacheDao(),
        weatherApiService = RetrofitClient.weatherApi,
        preferences = preferences
    )
}
