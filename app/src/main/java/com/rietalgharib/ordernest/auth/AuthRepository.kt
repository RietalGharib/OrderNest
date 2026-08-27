package com.rietalgharib.ordernest.auth

interface AuthRepository {
    val currentUser: AuthUser?

    fun signUp(email: String, password: String): AuthResult

    fun signIn(email: String, password: String): AuthResult

    fun signOut()
}

