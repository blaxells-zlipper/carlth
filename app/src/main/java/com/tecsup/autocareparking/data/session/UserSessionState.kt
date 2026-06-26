package com.tecsup.autocareparking.data.session

data class UserSessionState(
    val isConfigured: Boolean = false,
    val isAuthenticated: Boolean = false,
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val uid: String? = null,
    val errorMessage: String? = null
)
