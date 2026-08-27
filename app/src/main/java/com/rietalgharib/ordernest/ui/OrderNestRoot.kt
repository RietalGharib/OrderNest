package com.rietalgharib.ordernest.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun OrderNestRoot(appViewModel: AppViewModel = viewModel()) {
    val state by appViewModel.uiState.collectAsStateWithLifecycle()

    val user = state.user
    if (user == null) {
        AuthFlow(
            message = state.message,
            isSubmitting = state.isSubmitting,
            onMessageShown = appViewModel::clearMessage,
            onSignIn = appViewModel::signIn,
            onSignUp = appViewModel::signUp,
            onPasswordReset = appViewModel::sendPasswordReset,
        )
    } else {
        MainShell(userId = user.id, email = user.email, onSignOut = appViewModel::signOut)
    }
}
