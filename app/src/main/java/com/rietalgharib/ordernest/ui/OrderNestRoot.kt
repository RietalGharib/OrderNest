package com.rietalgharib.ordernest.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    sharedImportViewModel: SharedImportViewModel = viewModel(),
) {
    val context = LocalContext.current
    val authMessages = AuthValidationMessages(
        emailRequired = context.getString(R.string.enter_email_error),
        invalidEmail = context.getString(R.string.invalid_email_error),
        passwordRequired = context.getString(R.string.enter_password_error),
        passwordTooShort = context.getString(R.string.password_length_error),
        confirmationRequired = context.getString(R.string.confirm_password_error),
        passwordsMismatch = context.getString(R.string.passwords_mismatch_error),
        firebaseUnavailable = context.getString(R.string.firebase_unavailable_error),
    )
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    val sharedImportState by sharedImportViewModel.state.collectAsStateWithLifecycle()
    var onboardingComplete by remember { mutableStateOf(LocalePreferences.isOnboardingComplete(context)) }
    var splashComplete by remember {
        mutableStateOf(onboardingComplete || LocalePreferences.isFirstRunSplashComplete(context))
    }

    if (!splashComplete) {
        OrderNestSplash(
            moveLogoToHeader = !onboardingComplete,
            onFinished = {
                LocalePreferences.completeFirstRunSplash(context)
                splashComplete = true
            },
        )
        return
    }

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
        LaunchedEffect(sharedImportState.active?.id) {
            if (sharedImportState.active != null) sharedImportViewModel.markAwaitingAuthentication()
        }
        AuthFlow(
            message = state.message,
            isSubmitting = state.isSubmitting,
            onMessageShown = appViewModel::clearMessage,
            onSignIn = { email, password -> appViewModel.signIn(email, password, authMessages) },
            onSignUp = { email, password, confirmation -> appViewModel.signUp(email, password, confirmation, authMessages) },
            onPasswordReset = { email ->
                appViewModel.sendPasswordReset(email, context.getString(R.string.password_reset_sent), authMessages)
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
            sharedImportState = sharedImportState,
            onClaimSharedImport = sharedImportViewModel::claimActive,
            onCompleteSharedImport = sharedImportViewModel::completeActive,
            onDiscardQueuedShare = sharedImportViewModel::discardQueued,
            onReplaceWithQueuedShare = sharedImportViewModel::replaceActiveWithQueued,
        )
        if (sharedImportState.awaitingAuthentication && sharedImportState.active != null) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.continue_shared_import_title)) },
                text = { Text(stringResource(R.string.continue_shared_import_body)) },
                confirmButton = { Button(onClick = sharedImportViewModel::authenticationDecisionMade) { Text(stringResource(R.string.continue_import)) } },
                dismissButton = { TextButton(onClick = sharedImportViewModel::clearAll) { Text(stringResource(R.string.discard)) } },
            )
        }
    }
}
