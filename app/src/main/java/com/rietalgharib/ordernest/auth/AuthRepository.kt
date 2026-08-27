package com.rietalgharib.ordernest.auth

interface AuthRepository {
    val currentUser: AuthUser?

    suspend fun signUp(email: String, password: String): AuthResult

    suspend fun signIn(email: String, password: String): AuthResult

    suspend fun sendPasswordReset(email: String): String?

    fun signOut()
}
