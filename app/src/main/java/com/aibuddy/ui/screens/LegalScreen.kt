package com.aibuddy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalScreen(onNavigateBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Privacy and terms") },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Your data", style = MaterialTheme.typography.titleLarge) }
            item { Text("Chats, diary entries, moods and moments stay on this device. Your Google AI key is encrypted in app storage. The app no longer uploads moments to an image host.") }
            item { Text("Online chat", style = MaterialTheme.typography.titleLarge) }
            item { Text("Online chat sends your message and recent conversation to the AI Buddy service, which forwards it to Google's Gemini API. If you enter a personal key, the app sends requests directly to Google. Offline replies stay on your device. You can clear your records and key in Settings.") }
            item { Text("Updates", style = MaterialTheme.typography.titleLarge) }
            item { Text("The app checks GitHub releases for updates. If auto-check is enabled, it may download an APK. Android asks you before installing it.") }
            item { Text("Terms", style = MaterialTheme.typography.titleLarge) }
            item { Text("AI Buddy is for conversation and journaling. It is not a therapist, medical service or emergency service. AI replies may be wrong. For urgent help, contact local emergency services or someone you trust.") }
            item { Text("A personal Google AI key is optional. If you use one, you are responsible for its usage and any provider charges. Older cloud copies of moments are not removed by this version.") }
            item { Text("Full notices: github.com/liljohnnydev/AIBuddy/PRIVACY.md and TERMS.md", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
