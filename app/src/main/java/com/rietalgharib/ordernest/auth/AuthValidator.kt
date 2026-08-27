package com.rietalgharib.ordernest.auth

private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

object AuthValidator {
    fun emailError(email: String): String? = when {
        email.isBlank() -> "Enter your email address."
        !emailPattern.matches(email.trim()) -> "Enter a valid email address."
        else -> null
    }

    fun passwordError(password: String): String? = when {
        password.isBlank() -> "Enter your password."
        password.length < 8 -> "Use at least 8 characters."
        else -> null
    }

    fun confirmationError(password: String, confirmation: String): String? = when {
        confirmation.isBlank() -> "Confirm your password."
        confirmation != password -> "Passwords do not match."
        else -> null
    }
}

