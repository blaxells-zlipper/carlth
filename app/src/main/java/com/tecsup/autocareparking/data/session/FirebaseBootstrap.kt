package com.tecsup.autocareparking.data.session

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.tecsup.autocareparking.R

object FirebaseBootstrap {
    fun initialize(context: Context): Boolean {
        if (FirebaseApp.getApps(context).isNotEmpty()) return true

        val options = firebaseOptionsOrNull(context) ?: return false
        FirebaseApp.initializeApp(context, options)
        return FirebaseApp.getApps(context).isNotEmpty()
    }

    private fun firebaseOptionsOrNull(context: Context): FirebaseOptions? {
        val apiKey = context.getString(R.string.firebase_api_key).trim()
        val appId = context.getString(R.string.firebase_app_id).trim()
        val projectId = context.getString(R.string.firebase_project_id).trim()
        val senderId = context.getString(R.string.firebase_sender_id).trim()
        val storageBucket = context.getString(R.string.firebase_storage_bucket).trim()
        val databaseUrl = context.getString(R.string.firebase_database_url).trim()

        if (apiKey.isBlank() || appId.isBlank() || projectId.isBlank() || senderId.isBlank()) {
            return null
        }

        return FirebaseOptions.Builder()
            .setApiKey(apiKey)
            .setApplicationId(appId)
            .setProjectId(projectId)
            .setGcmSenderId(senderId)
            .apply {
                if (storageBucket.isNotBlank()) setStorageBucket(storageBucket)
                if (databaseUrl.isNotBlank()) setDatabaseUrl(databaseUrl)
            }
            .build()
    }
}
