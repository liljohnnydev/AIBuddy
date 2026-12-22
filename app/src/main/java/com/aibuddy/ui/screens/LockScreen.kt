package com.aibuddy.ui.screens

import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat

@Composable
fun LockScreen(
    securityType: String,
    expectedValue: String?,
    recoveryQuestion: String?,
    recoveryAnswer: String?,
    onUnlocked: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var recoveryInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var showRecovery by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (showRecovery) "Account Recovery" else "Your space is protected",
            style = MaterialTheme.typography.headlineMedium
        )

        if (showRecovery) {
            Text(
                text = recoveryQuestion ?: "No recovery question set.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            OutlinedTextField(
                value = recoveryInput,
                onValueChange = {
                    recoveryInput = it
                    error = null
                },
                label = { Text("Answer") },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            when (securityType) {
                "PIN", "PASSWORD" -> {
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            error = null
                        },
                        label = { Text(if (securityType == "PIN") "Enter PIN" else "Enter Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (securityType == "PIN") KeyboardType.Number else KeyboardType.Password
                        ),
                        isError = error != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                "BIOMETRIC" -> {
                    Button(
                        onClick = {
                            showBiometricPrompt(context as FragmentActivity, onUnlocked)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with Fingerprint")
                    }
                }
            }
        }

        if (error != null) {
            Text(
                text = error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (showRecovery) {
            Button(
                onClick = {
                    if (recoveryInput.isNotBlank() && recoveryInput.equals(recoveryAnswer, ignoreCase = true)) {
                        onUnlocked()
                    } else {
                        error = "That answer doesn't match our records 🤍"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Recover Access")
            }
        } else if (securityType == "PIN" || securityType == "PASSWORD") {
            Button(
                onClick = {
                    if (input == expectedValue) {
                        onUnlocked()
                    } else {
                        attempts++
                        if (attempts >= 3 && !recoveryAnswer.isNullOrBlank()) {
                            showRecovery = true
                            error = "Too many incorrect attempts. Please use your recovery question 🤍"
                        } else {
                            val typeName = if (securityType == "PIN") "PIN" else "password"
                            error = "Incorrect $typeName ($attempts/3). Please try again 🤍"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Unlock")
            }
        }

        if (attempts >= 3 && !showRecovery && !recoveryAnswer.isNullOrBlank()) {
            TextButton(onClick = { showRecovery = true }) {
                Text("Forgot your ${securityType.lowercase()}?")
            }
        }
    }
}

private fun showBiometricPrompt(
    activity: FragmentActivity,
    onSuccess: () -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val biometricPrompt = BiometricPrompt(activity, executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }
        })

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Biometric Unlock")
        .setSubtitle("Unlock your AI Buddy")
        .setNegativeButtonText("Cancel")
        .build()

    biometricPrompt.authenticate(promptInfo)
}
