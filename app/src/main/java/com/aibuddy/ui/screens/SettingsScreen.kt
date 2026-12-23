package com.aibuddy.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aibuddy.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToLegal: () -> Unit,
    onRestartOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val name by viewModel.userName.collectAsState()
    val buddyName by viewModel.buddyNickname.collectAsState()
    val aiType by viewModel.aiType.collectAsState()
    val model by viewModel.onlineModelName.collectAsState()
    val key by viewModel.geminiApiKey.collectAsState()
    val notifications by viewModel.notificationsEnabled.collectAsState()
    val autoUpdate by viewModel.autoUpdateEnabled.collectAsState()
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.setNotificationsEnabled(true, context)
    }
    var dialog by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    when (dialog) {
        "name", "buddy", "key" -> {
            val isKey = dialog == "key"
            val title = when (dialog) { "name" -> "Your name"; "buddy" -> "Buddy's name"; else -> "Gemini API key" }
            AlertDialog(
                onDismissRequest = { dialog = "" },
                title = { Text(title) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isKey) Text("Optional. If set, your key is encrypted on this device and requests go directly to Google.")
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (isKey) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        when (dialog) {
                            "name" -> viewModel.saveUserName(value.trim())
                            "buddy" -> viewModel.saveBuddyNickname(value.trim())
                            "key" -> viewModel.setGeminiApiKey(value.trim())
                        }
                        dialog = ""
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Cancel") } }
            )
        }
        "reset" -> AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text("Delete local data?") },
            text = { Text("This removes your chats, diary, moments, settings and API key from this device.") },
            confirmButton = { TextButton(onClick = {
                dialog = ""
                viewModel.resetApp(context) { onNavigateBack() }
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Cancel") } }
        )
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Settings") },
            navigationIcon = { IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            } }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { SectionTitle("Personal") }
            item { SettingsRow("Your name", name?.ifBlank { "Not set" } ?: "Not set") {
                value = name.orEmpty(); dialog = "name"
            } }
            item { SettingsRow("Buddy's name", buddyName) {
                value = buddyName; dialog = "buddy"
            } }
            item { SectionTitle("Chat") }
            item { SettingsRow("Mode", if (aiType == "ONLINE") "Gemini online" else "Offline replies") {
                viewModel.setAiType(if (aiType == "ONLINE") "SIMULATED" else "ONLINE")
            } }
            if (aiType == "ONLINE") {
                item { SettingsRow("Model", model) {
                    viewModel.setOnlineModelName(if (model == "gemini-2.5-flash") "gemini-2.5-flash-lite" else "gemini-2.5-flash")
                } }
                item { SettingsRow("Personal Gemini key", if (key.isBlank()) "Using AI Buddy service" else "Saved on device") {
                    value = ""; dialog = "key"
                } }
            }
            item { SectionTitle("App") }
            item { SettingsSwitch("Check-in notifications", notifications) {
                if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else viewModel.setNotificationsEnabled(it, context)
            } }
            item { SettingsSwitch("Check for updates automatically", autoUpdate) {
                viewModel.toggleAutoUpdate(it, context)
            } }
            item { SettingsRow("Check for updates", "GitHub releases") {
                viewModel.manualUpdateCheck(context)
            } }
            item { SettingsRow("Privacy and terms", "") { onNavigateToLegal() } }
            item { SettingsRow("Delete local data", "", true) { dialog = "reset" } }
            item { Text("AI Buddy 2.2.0", modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SettingsRow(title: String, detail: String, destructive: Boolean = false, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) },
        supportingContent = if (detail.isBlank()) null else ({ Text(detail) }),
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SettingsSwitch(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
    )
}
