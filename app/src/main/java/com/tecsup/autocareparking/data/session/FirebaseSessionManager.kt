package com.tecsup.autocareparking.data.session

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResult
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseSessionManager(context: Context) {
    private val appContext = context.applicationContext
    private val isConfigured = FirebaseBootstrap.initialize(appContext)
    private val auth: FirebaseAuth? = if (isConfigured) FirebaseAuth.getInstance() else null
    private val webClientId = appContext.getString(com.tecsup.autocareparking.R.string.firebase_web_client_id).trim()

    val sessionState: Flow<UserSessionState> = callbackFlow {
        if (auth == null) {
            trySend(UserSessionState(isConfigured = false))
            awaitClose { }
            return@callbackFlow
        }

        fun pushState() {
            val user = auth.currentUser
            trySend(
                UserSessionState(
                    isConfigured = true,
                    isAuthenticated = user != null,
                    displayName = user?.displayName.orEmpty(),
                    email = user?.email.orEmpty(),
                    photoUrl = user?.photoUrl?.toString(),
                    uid = user?.uid
                )
            )
        }

        val listener = FirebaseAuth.AuthStateListener {
            pushState()
        }
        auth.addAuthStateListener(listener)
        pushState()
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUid(): String? = auth?.currentUser?.uid

    fun isCloudReady(): Boolean = auth != null

    fun googleSignInIntent(): Intent? {
        if (auth == null || webClientId.isBlank()) return null

        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()

        return GoogleSignIn.getClient(appContext, options).signInIntent
    }

    suspend fun signInWithEmail(email: String, password: String): Result<Unit> = runCatching {
        requireNotNull(auth) { "Firebase no configurado" }
        try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
        } catch (error: FirebaseNetworkException) {
            throw IllegalStateException("No hay conexion con Firebase. Revisa el internet del emulador o celular.")
        }
    }.map { }

    suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<Unit> = runCatching {
        val firebaseAuth = requireNotNull(auth) { "Firebase no configurado" }
        val result = try {
            firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
        } catch (error: FirebaseNetworkException) {
            throw IllegalStateException("No hay conexion con Firebase. Revisa el internet del emulador o celular.")
        }
        result.user?.updateProfile(
            com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .build()
        )?.await()
    }.map { }

    suspend fun signInWithGoogleIntent(data: Intent?): Result<Unit> = runCatching {
        val firebaseAuth = requireNotNull(auth) { "Firebase no configurado" }
        val account = try {
            GoogleSignIn.getSignedInAccountFromIntent(data).await()
        } catch (error: ApiException) {
            if (error.statusCode == 7) {
                throw IllegalStateException(
                    "Error 7 de Google: el emulador o celular no tiene conexion a internet."
                )
            }
            if (error.statusCode == 10) {
                throw IllegalStateException(
                    "Error 10 de Google: falta registrar el SHA-1/SHA-256 de esta PC en Firebase y descargar el JSON actualizado."
                )
            }
            throw error
        }
        val credential = GoogleAuthProvider.getCredential(account.idToken, null)
        firebaseAuth.signInWithCredential(credential).await()
    }.map { }

    suspend fun signOut(): Result<Unit> = runCatching {
        auth?.signOut()
    }.map { }

    suspend fun handleGoogleResult(result: ActivityResult): Result<Unit> {
        if (result.resultCode != android.app.Activity.RESULT_OK) {
            return Result.failure(IllegalStateException("Cancelado"))
        }
        return signInWithGoogleIntent(result.data)
    }
}
