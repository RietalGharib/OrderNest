package com.rietalgharib.ordernest.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rietalgharib.ordernest.R

private const val LoginRoute = "login"
private const val SignUpRoute = "signup"

@Composable
fun AuthFlow(
    message: String?,
    isSubmitting: Boolean,
    onMessageShown: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onPasswordReset: (String) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbarHostState.showSnackbar(it); onMessageShown() }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    ) { padding ->
        NavHost(navController, LoginRoute, Modifier.padding(padding)) {
            composable(LoginRoute) {
                AuthScreen(
                    title = R.string.welcome_back,
                    subtitle = R.string.login_subtitle,
                    actionLabel = R.string.sign_in,
                    alternatePrompt = R.string.new_to_ordernest,
                    alternateLabel = R.string.create_account,
                    isSubmitting = isSubmitting,
                    language = language,
                    onLanguageChange = onLanguageChange,
                    onAlternate = { navController.navigate(SignUpRoute) },
                    onSubmit = { email, password, _ -> onSignIn(email, password) },
                    onPasswordReset = onPasswordReset,
                )
            }
            composable(SignUpRoute) {
                AuthScreen(
                    title = R.string.create_your_nest,
                    subtitle = R.string.signup_subtitle,
                    actionLabel = R.string.create_account,
                    alternatePrompt = R.string.already_have_account,
                    alternateLabel = R.string.sign_in,
                    showConfirmation = true,
                    isSubmitting = isSubmitting,
                    language = language,
                    onLanguageChange = onLanguageChange,
                    onAlternate = { navController.popBackStack() },
                    onSubmit = onSignUp,
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    @StringRes title: Int,
    @StringRes subtitle: Int,
    @StringRes actionLabel: Int,
    @StringRes alternatePrompt: Int,
    @StringRes alternateLabel: Int,
    showConfirmation: Boolean = false,
    isSubmitting: Boolean,
    language: String,
    onLanguageChange: (String) -> Unit,
    onAlternate: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
    onPasswordReset: ((String) -> Unit)? = null,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .imePadding().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                OrderNestBrandIcon(
                    darkVariant = MaterialTheme.colorScheme.background.luminance() < .5f,
                    modifier = Modifier.size(48.dp),
                )
                OutlinedButton(
                    onClick = { onLanguageChange(if (language == "ar") "en" else "ar") },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) { Text(if (language == "ar") "EN" else "العربية") }
            }
            Spacer(Modifier.height(72.dp))
            Text(stringResource(title), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(subtitle), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(36.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PremiumTextField(email, { email = it }, R.string.email, KeyboardType.Email)
                    PremiumTextField(password, { password = it }, R.string.password, KeyboardType.Password, true)
                    if (showConfirmation) {
                        PremiumTextField(confirmation, { confirmation = it }, R.string.confirm_password, KeyboardType.Password, true)
                    }
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            onSubmit(email, password, confirmation)
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        if (isSubmitting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text(stringResource(actionLabel))
                    }
                    if (onPasswordReset != null) {
                        TextButton(
                            onClick = {
                                keyboardController?.hide()
                                onPasswordReset(email)
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(stringResource(R.string.forgot_password))
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
                Text(stringResource(alternatePrompt), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onAlternate) { Text(stringResource(alternateLabel)) }
            }
        }
    }
}

@Composable
private fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    keyboardType: KeyboardType,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
