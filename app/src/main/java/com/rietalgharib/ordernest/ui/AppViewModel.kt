package com.rietalgharib.ordernest.ui

import androidx.lifecycle.ViewModel
import com.rietalgharib.ordernest.auth.AuthRepository
import com.rietalgharib.ordernest.auth.AuthResult
import com.rietalgharib.ordernest.auth.AuthUser
import com.rietalgharib.ordernest.auth.AuthValidator
import com.rietalgharib.ordernest.auth.InMemoryAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppUiState(
    val user: AuthUser? = null,
    val isSubmitting: Boolean = false,
    val message: String? = null,
)

class AppViewModel(
    private val authRepository: AuthRepository = InMemoryAuthRepository(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState(user = authRepository.currentUser))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun signUp(email: String, password: String, confirmation: String): Boolean {
        val validationMessage = AuthValidator.emailError(email)
            ?: AuthValidator.passwordError(password)
            ?: AuthValidator.confirmationError(password, confirmation)
        if (validationMessage != null) {
            _uiState.update { it.copy(message = validationMessage) }
            return false
        }

        return applyResult(authRepository.signUp(email, password))
    }

    fun signIn(email: String, password: String): Boolean {
        val validationMessage = AuthValidator.emailError(email)
            ?: AuthValidator.passwordError(password)
        if (validationMessage != null) {
            _uiState.update { it.copy(message = validationMessage) }
            return false
        }

        return applyResult(authRepository.signIn(email, password))
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.value = AppUiState()
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun applyResult(result: AuthResult): Boolean = when (result) {
        is AuthResult.Success -> {
            _uiState.value = AppUiState(user = result.user)
            true
        }
        is AuthResult.Error -> {
            _uiState.update { it.copy(message = result.message) }
            false
        }
    }
}

