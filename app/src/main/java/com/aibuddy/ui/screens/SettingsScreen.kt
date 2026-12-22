package com.aibuddy.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.expansion.ExpansionManager
import com.aibuddy.ui.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onRestartOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember { AppDatabase.getDatabase(context) }
    val expansionManager = remember { ExpansionManager(context, database.expansionDao()) }

    val userName by viewModel.userName.collectAsState()
    val buddyName by viewModel.buddyNickname.collectAsState()
    val supportMode by viewModel.supportMode.collectAsState()
    val aiType by viewModel.aiType.collectAsState()
    val onlineModelName by viewModel.onlineModelName.collectAsState()
    val geminiApiKey by viewModel.geminiApiKey.collectAsState()
    val genderStyle by viewModel.genderStyle.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val gifsEnabled by viewModel.gifsEnabled.collectAsState()
    val swearingPreference by viewModel.swearingPreference.collectAsState()
    val securityType by viewModel.securityType.collectAsState()
    val securityValue by viewModel.securityValue.collectAsState()
    val customCommands by viewModel.customCommands.collectAsState()
    val autoUpdateEnabled by viewModel.autoUpdateEnabled.collectAsState()
    val sendDebugData by viewModel.sendDebugData.collectAsState()

    // Preview Features
    val previewImportImages by viewModel.previewImportImages.collectAsState()
    val previewPhotoOfTheDay by viewModel.previewPhotoOfTheDay.collectAsState()
    val previewAppIconEnabled by viewModel.previewAppIconEnabled.collectAsState()
    val currentAppIcon by viewModel.currentAppIcon.collectAsState()

    var showNameDialog by remember { mutableStateOf(false) }
    var showBuddyDialog by remember { mutableStateOf(false) }
    var showStyleDialog by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showAiTypeDialog by remember { mutableStateOf(false) }
    var showAiModelDialog by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showSwearingDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showCommandsDialog by remember { mutableStateOf(false) }
    var showOnboardingWarning by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showPreviewWarning by remember { mutableStateOf(false) }
    var showIconDialog by remember { mutableStateOf(false) }
    var pendingPreviewFeature by remember { mutableStateOf<String?>(null) }

    var aiModelInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val result = expansionManager.importExpansion(it)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar("Expansion pack imported successfully!")
                } else {
                    snackbarHostState.showSnackbar("Failed to import: ${result.exceptionOrNull()?.message}")
                }
            }
        }
    }

    val galleryIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.createShortcutWithGalleryIcon(context, it)
        }
    }

    if (showNameDialog) {
        InputDialog("Change Name", userName ?: "", onDismiss = { showNameDialog = false }) {
            viewModel.saveUserName(it)
            showNameDialog = false
        }
    }

    if (showBuddyDialog) {
        InputDialog("Change Buddy Nickname", buddyName, onDismiss = { showBuddyDialog = false }) {
            viewModel.saveBuddyNickname(it)
            showBuddyDialog = false
        }
    }

    if (showCommandsDialog) {
        InputDialog("Custom Commands (Input -> Response)", customCommands ?: "hello -> Hi there!", onDismiss = { showCommandsDialog = false }) {
            viewModel.saveCustomCommands(it)
            showCommandsDialog = false
        }
    }

    if (showSecurityDialog) {
        SecuritySettingsDialog(
            currentType = securityType,
            currentValue = securityValue ?: "",
            onDismiss = { showSecurityDialog = false },
            onSave = { type, value ->
                viewModel.saveSecurity(type, value)
                showSecurityDialog = false
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Delete All Data?") },
            text = { Text("This will permanently erase all your chats, diary entries, and settings. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetApp(context, onRestartOnboarding)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showOnboardingWarning) {
        AlertDialog(
            onDismissRequest = { showOnboardingWarning = false },
            title = { Text("Re-run Onboarding?") },
            text = { Text("This will restart the initial setup. Your current data will be preserved, but you'll go through the introduction again.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOnboardingWarning = false
                        onRestartOnboarding()
                    }
                ) { Text("Yes, Restart") }
            },
            dismissButton = {
                TextButton(onClick = { showOnboardingWarning = false }) { Text("Cancel") }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Need help?") },
            text = { Text("Did you find an error or want some help? Contact the developer!") },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.com/users/1358343939056341039"))
                        context.startActivity(intent)
                        showHelpDialog = false
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("My Discord")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPreviewWarning) {
        AlertDialog(
            onDismissRequest = { showPreviewWarning = false },
            title = { Text("Experimental Feature") },
            text = { Text("This feature is still in preview and may contain bugs or be unstable. Do you want to enable it anyway?") },
            confirmButton = {
                Button(onClick = {
                    when (pendingPreviewFeature) {
                        "IMPORT" -> viewModel.setPreviewImportImages(true)
                        "PHOTO" -> viewModel.setPreviewPhotoOfTheDay(true)
                        "ICON" -> viewModel.setPreviewAppIconEnabled(true)
                    }
                    showPreviewWarning = false
                    pendingPreviewFeature = null
                }) { Text("Enable") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPreviewWarning = false
                    pendingPreviewFeature = null
                }) { Text("Cancel") }
            }
        )
    }

    if (showStyleDialog) {
        SelectionDialog(
            title = "Choose Style",
            options = listOf("GIRL", "BOY", "NEUTRAL", "TSUKI", "VXMTG", "LIL JOHNNY"),
            current = genderStyle,
            onDismiss = { showStyleDialog = false }
        ) {
            viewModel.saveGenderStyle(it)
            showStyleDialog = false
        }
    }

    if (showModeDialog) {
        SelectionDialog(
            title = "Support Mode",
            options = listOf("HELPER", "Works as helper, work in progress"),
            current = supportMode,
            onDismiss = { showModeDialog = false }
        ) {
            viewModel.saveSupportMode(it)
            showModeDialog = false
        }
    }

    if (showAiTypeDialog) {
        SelectionDialog(
            title = "AI Type",
            options = listOf("SIMULATED", "ONLINE"),
            current = aiType,
            onDismiss = { showAiTypeDialog = false }
        ) {
            viewModel.setAiType(it)
            showAiTypeDialog = false
        }
    }

    if (showApiKeyDialog) {
        var newKey by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text("Gemini API key") },
            text = {
                Column {
                    Text("Enter your own key for online chat. It stays in this app's private storage and is sent to Google's API when you chat.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        label = { Text("API key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setGeminiApiKey(newKey)
                    showApiKeyDialog = false
                }, enabled = newKey.isNotBlank()) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setGeminiApiKey("")
                    showApiKeyDialog = false
                }) { Text("Clear key") }
            }
        )
    }

    if (showAiModelDialog) {
        AlertDialog(
            onDismissRequest = { showAiModelDialog = false },
            title = { Text("Choose Online Model") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiModelButton(
                        name = "Gemini 2.5 Flash",
                        isSelected = onlineModelName == "gemini-2.5-flash",
                        onClick = {
                            aiModelInfo = "Gemini 2.5 Flash" to "General purpose online model."
                        }
                    )
                    AiModelButton(
                        name = "Gemini 2.5 Flash lite",
                        isSelected = onlineModelName == "gemini-2.5-flash-lite",
                        onClick = {
                            aiModelInfo = "Gemini 2.5 Flash lite" to "Faster, lighter online model."
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAiModelDialog = false }) { Text("Close") }
            }
        )
    }


    aiModelInfo?.let { (name, info) ->
        AlertDialog(
            onDismissRequest = { aiModelInfo = null },
            title = { Text(name) },
            text = { Text(info) },
            confirmButton = {
                Button(onClick = {
                    val modelId = when(name) {
                        "Gemini 2.5 Flash" -> "gemini-2.5-flash"
                        "Gemini 2.5 Flash lite" -> "gemini-2.5-flash-lite"
                        else -> "gemini-2.5-flash-lite"
                    }
                    viewModel.setOnlineModelName(modelId)
                    aiModelInfo = null
                    showAiModelDialog = false
                }) { Text("Select Model") }
            },
            dismissButton = {
                TextButton(onClick = { aiModelInfo = null }) { Text("Cancel") }
            }
        )
    }

    if (showSwearingDialog) {
        SelectionDialog(
            title = "Swearing Preference",
            options = listOf("CLEAN", "MILD", "MIRROR"),
            current = swearingPreference,
            onDismiss = { showSwearingDialog = false }
        ) {
            viewModel.saveSwearingPreference(it)
            showSwearingDialog = false
        }
    }

    if (showIconDialog) {
        AlertDialog(
            onDismissRequest = { showIconDialog = false },
            title = { Text("Choose App Icon") },
            text = {
                Column {
                    listOf("DEFAULT", "DARK", "PINK").forEach { iconName ->
                        val displayName = if(iconName == "DEFAULT") "[og]" else iconName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setAppIcon(context, iconName)
                                    showIconDialog = false
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (iconName == currentAppIcon), onClick = null)
                            Spacer(Modifier.width(16.dp))
                            Text(displayName)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                galleryIconLauncher.launch("image/*")
                                showIconDialog = false
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(16.dp))
                        Text("Select from Gallery")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconDialog = false }) { Text("Close") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Text(
                    "Profile Settings",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsItem("Name: ${userName ?: "Alex"}", Icons.Default.Person) { showNameDialog = true } }
            item { SettingsItem("Buddy Name: $buddyName", Icons.Default.Face) { showBuddyDialog = true } }
            item { SettingsItem("Configure Buddy (Commands)", Icons.Default.SettingsSuggest) { showCommandsDialog = true } }

            item {
                Text(
                    "AI Personality",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsItem("AI Brain: $aiType", Icons.Default.Memory) { showAiTypeDialog = true } }
            if (aiType == "ONLINE") {
                item { SettingsItem("Online Model: $onlineModelName", Icons.Default.SmartToy) { showAiModelDialog = true } }
                item { SettingsItem("Gemini API key: ${if (geminiApiKey.isBlank()) "not set" else "saved"}", Icons.Default.Key) { showApiKeyDialog = true } }
            }
            item { SettingsItem("Support Mode: $supportMode", Icons.AutoMirrored.Filled.Help) { showModeDialog = true } }
            item { SettingsItem("Re-run Onboarding", Icons.Default.Refresh) {
                showOnboardingWarning = true
            } }

            item {
                Text(
                    "App Settings",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsItem("Change Lock Settings ($securityType)", Icons.Default.Lock) { showSecurityDialog = true } }
            item { SettingsItem("Delete All Data", Icons.Default.Delete, contentColor = MaterialTheme.colorScheme.error) { showResetDialog = true } }

            item {
                Text(
                    "Appearance & Behavior",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsItem("Style: $genderStyle", Icons.Default.Palette) { showStyleDialog = true } }
            item { SettingsToggle("GIF Replies", Icons.Default.Gif, gifsEnabled) { viewModel.setGifsEnabled(it) } }

            item {
                Text(
                    "Notifications",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsToggle("Check-in Notifications", Icons.Default.Notifications, notificationsEnabled) { viewModel.setNotificationsEnabled(it) } }

            item {
                Text(
                    "Advanced",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsItem("Tone & Swearing: $swearingPreference", Icons.Default.Tune) { showSwearingDialog = true } }

            item {
                Text(
                    "Updates",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                SettingsToggle("Auto-check Updates", Icons.Default.Update, autoUpdateEnabled) {
                    viewModel.toggleAutoUpdate(it, context)
                }
            }
            item {
                SettingsItem("Check for Updates Now", Icons.Default.SystemUpdate) {
                    viewModel.manualUpdateCheck(context)
                }
            }

            item {
                Text(
                    "Diagnostics",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                SettingsToggle(
                    title = "Local diagnostics",
                    icon = Icons.Default.BugReport,
                    checked = sendDebugData
                ) {
                    viewModel.setSendDebugData(it)
                }
            }

            item {
                Text(
                    "Preview Features (Experimental)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            item {
                SettingsToggle("Import Custom Images", Icons.Default.Image, previewImportImages) {
                    if (it) {
                        pendingPreviewFeature = "IMPORT"
                        showPreviewWarning = true
                    } else {
                        viewModel.setPreviewImportImages(false)
                    }
                }
            }
            item {
                SettingsToggle("Photo of the Day", Icons.Default.Today, previewPhotoOfTheDay) {
                    if (it) {
                        pendingPreviewFeature = "PHOTO"
                        showPreviewWarning = true
                    } else {
                        viewModel.setPreviewPhotoOfTheDay(false)
                    }
                }
            }
            item {
                SettingsToggle("Experimental Icon Changer", Icons.Default.Extension, previewAppIconEnabled) {
                    if (it) {
                        pendingPreviewFeature = "ICON"
                        showPreviewWarning = true
                    } else {
                        viewModel.setPreviewAppIconEnabled(false)
                    }
                }
            }

            if (previewAppIconEnabled) {
                item {
                    SettingsItem("App Icon: ${if(currentAppIcon == "DEFAULT") "[og]" else currentAppIcon}", Icons.Default.Category) {
                        showIconDialog = true
                    }
                }
            }

            if (previewImportImages) {
                item {
                    SettingsItem("Import .be file", Icons.Default.Download) {
                        filePickerLauncher.launch("application/octet-stream")
                    }
                }
            }

            item {
                Text(
                    "About",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item { SettingsItem("Version 2.1.0", Icons.Default.Info) }
            item {
                SettingsItem("Help & Support", Icons.Default.QuestionMark) {
                    showHelpDialog = true
                }
            }
        }
    }
}

@Composable
fun SettingsItem(
    title: String,
    icon: ImageVector,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit = {}
) {
    ListItem(
        headlineContent = { Text(title, color = contentColor) },
        leadingContent = { Icon(icon, contentDescription = null, tint = contentColor) },
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        modifier = Modifier.clickable { onClick() }
    )
}

@Composable
fun SettingsToggle(title: String, icon: ImageVector, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    )
}

@Composable
fun InputDialog(title: String, initialValue: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SelectionDialog(title: String, options: List<String>, current: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = (option == current), onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Text(option)
                        if (option == current) {
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.Check, contentDescription = "Selected", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDismiss() }) { Text("Close") }
        }
    )
}

@Composable
fun SecuritySettingsDialog(
    currentType: String,
    currentValue: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(currentType) }
    var value by remember { mutableStateOf(currentValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Security Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lock Type", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selectedType == "NONE", onClick = { selectedType = "NONE" })
                    Text("None", modifier = Modifier.clickable { selectedType = "NONE" })
                    Spacer(Modifier.width(16.dp))
                    RadioButton(selected = selectedType == "PIN", onClick = { selectedType = "PIN" })
                    Text("PIN", modifier = Modifier.clickable { selectedType = "PIN" })
                    Spacer(Modifier.width(16.dp))
                    RadioButton(selected = selectedType == "BIOMETRIC", onClick = { selectedType = "BIOMETRIC" })
                    Text("Biometric", modifier = Modifier.clickable { selectedType = "BIOMETRIC" })
                }

                if (selectedType == "PIN") {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { if (it.length <= 8) value = it },
                        label = { Text("Enter PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedType, value) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AiModelButton(name: String, isSelected: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = if (isSelected) ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else ButtonDefaults.outlinedButtonColors()
    ) {
        Text(name)
        if (isSelected) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}
