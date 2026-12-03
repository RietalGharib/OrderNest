package com.rietalgharib.ordernest.auth

private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

enum class AuthValidationError {
    EmailRequired, InvalidEmail, PasswordRequired, PasswordTooShort, ConfirmationRequired, PasswordsMismatch,
}

object AuthValidator {
    fun emailError(email: String): AuthValidationError? = when {
        email.isBlank() -> AuthValidationError.EmailRequired
        !emailPattern.matches(email.trim()) -> AuthValidationError.InvalidEmail
        else -> null
    }

    fun passwordError(password: String): AuthValidationError? = when {
        password.isBlank() -> AuthValidationError.PasswordRequired
        password.length < 8 -> AuthValidationError.PasswordTooShort
        else -> null
    }

    fun confirmationError(password: String, confirmation: String): AuthValidationError? = when {
        confirmation.isBlank() -> AuthValidationError.ConfirmationRequired
        confirmation != password -> AuthValidationError.PasswordsMismatch
        else -> null
    }
}
