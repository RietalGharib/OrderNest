package com.rietalgharib.ordernest.auth

data class AuthUser(
    val id: String,
    val email: String,
)

sealed interface AuthResult {
    data class Success(val user: AuthUser) : AuthResult
    data class Error(val message: String) : AuthResult
}

