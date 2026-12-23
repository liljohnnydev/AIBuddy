package com.aibuddy.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(onFinished: (name: String, security: String, securityVal: String, question: String, answer: String, swearing: String, style: String, mode: String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Welcome to AI Buddy", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text("A quiet place to talk, write, and save moments.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Your name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Text("Online chat sends your message and recent conversation to the AI Buddy service and Google Gemini. You can switch to offline replies in Settings.",
                style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onFinished(name.trim(), "NONE", "", "", "", "CLEAN", "NEUTRAL", "HELPER") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Get started") }
        }
    }
}
