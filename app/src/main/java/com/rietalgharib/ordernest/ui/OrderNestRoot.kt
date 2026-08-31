package com.rietalgharib.ordernest.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rietalgharib.ordernest.LocalePreferences
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.ThemeMode

@Composable
fun OrderNestRoot(
    onLanguageChange: (String) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appViewModel: AppViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    var onboardingComplete by remember { mutableStateOf(LocalePreferences.isOnboardingComplete(context)) }

    if (!onboardingComplete) {
        OnboardingScreen(
            language = LocalePreferences.language(context),
            onLanguageChange = onLanguageChange,
            onComplete = {
                LocalePreferences.completeOnboarding(context)
                onboardingComplete = true
            },
        )
        return
    }

    val user = state.user
    if (user == null) {
        AuthFlow(
            message = state.message,
            isSubmitting = state.isSubmitting,
            onMessageShown = appViewModel::clearMessage,
            onSignIn = appViewModel::signIn,
            onSignUp = appViewModel::signUp,
            onPasswordReset = { email ->
                appViewModel.sendPasswordReset(email, context.getString(R.string.password_reset_sent))
            },
            language = LocalePreferences.language(context),
            onLanguageChange = onLanguageChange,
        )
    } else {
        MainShell(
            userId = user.id,
            email = user.email,
            onSignOut = appViewModel::signOut,
            language = LocalePreferences.language(context),
            onLanguageChange = onLanguageChange,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
        )
    }
}
