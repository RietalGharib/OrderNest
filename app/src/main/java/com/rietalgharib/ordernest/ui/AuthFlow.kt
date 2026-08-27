package com.rietalgharib.ordernest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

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
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        NavHost(
            navController = navController,
            startDestination = LoginRoute,
            modifier = Modifier.padding(padding),
        ) {
            composable(LoginRoute) {
                AuthScreen(
                    title = "Welcome back",
                    subtitle = "Keep every order comfortably in one place.",
                    actionLabel = "Sign in",
                    alternatePrompt = "New to OrderNest?",
                    alternateLabel = "Create account",
                    isSubmitting = isSubmitting,
                    onAlternate = { navController.navigate(SignUpRoute) },
                    onSubmit = { email, password, _ -> onSignIn(email, password) },
                    onPasswordReset = onPasswordReset,
                )
            }
            composable(SignUpRoute) {
                AuthScreen(
                    title = "Create your nest",
                    subtitle = "A calm home for orders, customers, and growth.",
                    actionLabel = "Create account",
                    alternatePrompt = "Already have an account?",
                    alternateLabel = "Sign in",
                    showConfirmation = true,
                    isSubmitting = isSubmitting,
                    onAlternate = { navController.popBackStack() },
                    onSubmit = onSignUp,
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    title: String,
    subtitle: String,
    actionLabel: String,
    alternatePrompt: String,
    alternateLabel: String,
    showConfirmation: Boolean = false,
    isSubmitting: Boolean,
    onAlternate: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
    onPasswordReset: ((String) -> Unit)? = null,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 36.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text("ORDERNEST", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text(title, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (showConfirmation) {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Confirm password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { onSubmit(email, password, confirmation) },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (isSubmitting) "Please wait…" else actionLabel) }
            if (onPasswordReset != null) {
                TextButton(
                    onClick = { onPasswordReset(email) },
                    enabled = !isSubmitting,
                    modifier = Modifier.align(Alignment.End),
                ) { Text("Forgot password?") }
            }
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(alternatePrompt, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onAlternate) { Text(alternateLabel) }
            }
        }
    }
}
