package com.tecsup.autocareparking.data.cloud

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class CloudSyncService(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean = firestore != null

    suspend fun loadSnapshot(uid: String): CloudSnapshot? {
        val db = firestore ?: return null
        val document = db.collection(COLLECTION_USERS).document(uid).get().await()
        return document.toObject(CloudSnapshot::class.java)
    }

    suspend fun saveSnapshot(uid: String, snapshot: CloudSnapshot) {
        val db = firestore ?: return
        db.collection(COLLECTION_USERS).document(uid).set(snapshot).await()
    }

    companion object {
        private const val COLLECTION_USERS = "autocare_users"
    }
}
