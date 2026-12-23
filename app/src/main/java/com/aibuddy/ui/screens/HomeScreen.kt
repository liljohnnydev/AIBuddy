package com.aibuddy.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.data.model.MoodEntry
import com.aibuddy.ui.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToChat: () -> Unit,
    onNavigateToDiary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToMoments: () -> Unit
) {
    val context = LocalContext.current
    val moodDao = remember { AppDatabase.getDatabase(context).moodDao() }
    val name by viewModel.userName.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val moods = listOf("Good", "Okay", "Low", "Anxious")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar(
            title = { Text("AI Buddy") },
            actions = { IconButton(onClick = onNavigateToSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            } }
        ) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Hi, ${name?.takeIf { it.isNotBlank() } ?: "there"}",
                        style = MaterialTheme.typography.headlineMedium)
                    Text("What would help right now?",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Button(onClick = onNavigateToChat, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Talk to Buddy")
                }
            }
            item {
                Text("Check in", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    moods.forEach { mood ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                scope.launch {
                                    moodDao.insertMood(MoodEntry(mood = mood))
                                    snackbar.showSnackbar("Saved: $mood")
                                }
                            },
                            label = { Text(mood) }
                        )
                    }
                }
            }
            item {
                OutlinedButton(onClick = onNavigateToDiary, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Open diary")
                }
            }
            item {
                OutlinedButton(onClick = onNavigateToMoments, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Saved moments")
                }
            }
        }
    }
}
