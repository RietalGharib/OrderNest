package com.rietalgharib.ordernest.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rietalgharib.ordernest.auth.AuthRepository
import com.rietalgharib.ordernest.auth.AuthResult
import com.rietalgharib.ordernest.auth.AuthUser
import com.rietalgharib.ordernest.auth.AuthValidator
import com.rietalgharib.ordernest.auth.FirebaseAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val user: AuthUser? = null,
    val isSubmitting: Boolean = false,
    val message: String? = null,
)

class AppViewModel(
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState(user = authRepository.currentUser))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun signUp(email: String, password: String, confirmation: String) {
        val validationMessage = AuthValidator.emailError(email)
            ?: AuthValidator.passwordError(password)
            ?: AuthValidator.confirmationError(password, confirmation)
        if (validationMessage != null) {
            _uiState.update { it.copy(message = validationMessage) }
            return
        }
        submit { authRepository.signUp(email, password) }
    }

    fun signIn(email: String, password: String) {
        val validationMessage = AuthValidator.emailError(email)
            ?: AuthValidator.passwordError(password)
        if (validationMessage != null) {
            _uiState.update { it.copy(message = validationMessage) }
            return
        }
        submit { authRepository.signIn(email, password) }
    }

    fun sendPasswordReset(email: String, successMessage: String) {
        val validationMessage = AuthValidator.emailError(email)
        if (validationMessage != null) {
            _uiState.update { it.copy(message = validationMessage) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, message = null) }
            val error = authRepository.sendPasswordReset(email)
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    message = error ?: successMessage,
                )
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.value = AppUiState()
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun submit(action: suspend () -> AuthResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, message = null) }
            when (val result = action()) {
                is AuthResult.Success -> _uiState.value = AppUiState(user = result.user)
                is AuthResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, message = result.message)
                }
            }
        }
    }
}
