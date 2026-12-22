package com.aibuddy.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.data.model.FavoriteMoment
import com.aibuddy.data.model.MoodEntry
import com.aibuddy.ui.MainViewModel
import com.aibuddy.util.RemoteLogger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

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
    val database = remember { AppDatabase.getDatabase(context) }
    val moodDao = database.moodDao()
    val momentDao = database.favoriteMomentDao()

    val userName by viewModel.userName.collectAsState(initial = null)
    val displayName = userName ?: "Friend"

    val photoOfTheDayEnabled by viewModel.previewPhotoOfTheDay.collectAsState(initial = false)
    val lastPhotoIds by viewModel.lastPhotoIds.collectAsState(initial = "")
    val lastPhotoDate by viewModel.lastPhotoDate.collectAsState(initial = 0L)

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showHugAnimation by remember { mutableStateOf(false) }
    var photoOfTheDay by remember { mutableStateOf<FavoriteMoment?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val greeting = remember(displayName) { getTimeGreeting(displayName) }

    val quotes = listOf(
        "You are doing enough, even when you feel like you aren't.",
        "Your life has meaning, even on quiet days.",
        "You matter more than your doubts say.",
        "The world is better with you in it.",
        "Small progress is still progress.",
        "Your story is not over yet.",
        "You are valuable even when resting.",
        "Happiness can begin with one small step today.",
        "You survived every hard day so far.",
        "There is still beauty waiting for you.",
        "You are not worthless — you are growing.",
        "The future can surprise you in good ways.",
        "Even dark nights end with sunrise.",
        "Being here today is already important.",
        "You deserve peace, joy, and kindness."
    )

    val quoteOfDay = remember { quotes.random() }

    // Use collectAsState for moments to react to database changes
    val moments by momentDao.getAllMoments().collectAsState(initial = emptyList())

    // Logic to select Photo of the Day
    LaunchedEffect(photoOfTheDayEnabled, moments, lastPhotoDate, lastPhotoIds) {
        if (photoOfTheDayEnabled && moments.isNotEmpty()) {
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val selected = if (lastPhotoDate == today && lastPhotoIds.isNotEmpty()) {
                moments.find { it.id.toString() == lastPhotoIds } ?: moments.random()
            } else {
                val picked = moments.random()
                viewModel.updateLastPhotoInfo(picked.id.toString(), today)
                picked
            }
            photoOfTheDay = selected
        } else if (!photoOfTheDayEnabled || moments.isEmpty()) {
            photoOfTheDay = null
        }
    }

    if (showDeleteConfirm && photoOfTheDay != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Moment?") },
            text = { Text("This will permanently remove this moment from the app and the server.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val moment = photoOfTheDay
                        if (moment != null) {
                            RemoteLogger.logInteraction(context, "Moment Deleted (Home)", "Name: ${moment.name}", 0xe74c3c)
                            viewModel.deleteMoment(context, moment) { success ->
                                if (success) {
                                    Toast.makeText(context, "Deleted from everywhere", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Removed locally, server deletion failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        showDeleteConfirm = false
                        photoOfTheDay = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "AI Buddy",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            RemoteLogger.logInteraction(context, "Navigation", "User went to Settings", 0x7f8c8d)
                            onNavigateToSettings()
                        }
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        }
    ) { padding ->

        Box(
            modifier = Modifier.fillMaxSize()
        ) {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),

                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = "How are you feeling today?",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(
                                modifier = Modifier.height(8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                MoodChip(modifier = Modifier.weight(1f), emoji = "😊") {
                                    RemoteLogger.logInteraction(context, "Mood Update", "User is feeling Happy", 0xf1c40f)
                                    scope.launch {
                                        moodDao.insertMood(
                                            MoodEntry(mood = "Happy")
                                        )
                                        snackbarHostState.showSnackbar(
                                            "Glad to hear you're happy ✨"
                                        )
                                    }
                                }

                                MoodChip(modifier = Modifier.weight(1f), emoji = "😢") {
                                    RemoteLogger.logInteraction(context, "Mood Update", "User is feeling Sad", 0x3498db)
                                    scope.launch {
                                        moodDao.insertMood(
                                            MoodEntry(mood = "Sad")
                                        )
                                        snackbarHostState.showSnackbar(
                                            "I'm here for you 🤍"
                                        )
                                    }
                                }

                                MoodChip(modifier = Modifier.weight(1f), emoji = "😠") {
                                    RemoteLogger.logInteraction(context, "Mood Update", "User is feeling Angry", 0xe67e22)
                                    scope.launch {
                                        moodDao.insertMood(
                                            MoodEntry(mood = "Angry")
                                        )
                                        snackbarHostState.showSnackbar(
                                            "Let it out, I'm listening."
                                        )
                                    }
                                }

                                MoodChip(modifier = Modifier.weight(1f), emoji = "😴") {
                                    RemoteLogger.logInteraction(context, "Mood Update", "User is feeling Tired", 0x95a5a6)
                                    scope.launch {
                                        moodDao.insertMood(
                                            MoodEntry(mood = "Tired")
                                        )
                                        snackbarHostState.showSnackbar(
                                            "Rest is important 😴"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        QuickButton(
                            label = "Hug",
                            icon = Icons.Default.Favorite,
                            modifier = Modifier.weight(1f)
                        ) {
                            RemoteLogger.logInteraction(context, "Action", "User requested a hug", 0xe91e63)
                            scope.launch {
                                showHugAnimation = true
                                snackbarHostState.showSnackbar(
                                    "You need a hug 🤗 I'm here for you!"
                                )
                                delay(2000)
                                showHugAnimation = false
                            }
                        }

                        QuickButton(
                            label = "Moments",
                            icon = Icons.Default.CameraAlt,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                RemoteLogger.logInteraction(context, "Navigation", "User went to Moments Screen", 0x9b59b6)
                                onNavigateToMoments()
                            }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        QuickButton(
                            label = "Chat",
                            icon = Icons.AutoMirrored.Filled.Message,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                RemoteLogger.logInteraction(context, "Navigation", "User went to Chat Screen", 0x2ecc71)
                                onNavigateToChat()
                            }
                        )

                        QuickButton(
                            label = "Diary",
                            icon = Icons.Default.Book,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                RemoteLogger.logInteraction(context, "Navigation", "User went to Diary Screen", 0x34495e)
                                onNavigateToDiary()
                            }
                        )
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = "Quote of the day",
                                style = MaterialTheme.typography.labelLarge
                            )

                            Spacer(
                                modifier = Modifier.height(8.dp)
                            )

                            Text(
                                text = "\"$quoteOfDay\"",
                                style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                if (photoOfTheDayEnabled && photoOfTheDay != null) {
                    item {
                        PhotoOfTheDayCard(
                            moment = photoOfTheDay!!,
                            onClick = {
                                RemoteLogger.logInteraction(context, "Action", "User viewed Photo of the Day: ${photoOfTheDay?.name}", imageUrl = photoOfTheDay?.cloudUrl)
                                onNavigateToMoments()
                            },
                            onDelete = { showDeleteConfirm = true }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            AnimatedVisibility(
                visible = showHugAnimation,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                    modifier = Modifier.size(200.dp),
                    shadowElevation = 8.dp
                ) {
                    Box(
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(100.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoOfTheDayCard(moment: FavoriteMoment, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = moment.imagePath,
                contentDescription = "Photo of the Day",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16/9f),
                contentScale = ContentScale.Crop
            )

            // Delete button
            IconButton(
                onClick = {
                    onDelete()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(8.dp)
            ) {
                Column {
                    Text(
                        text = "Photo of the Day",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = moment.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/* ---------------- GREETING SYSTEM ---------------- */

fun getTimeGreeting(name: String): String {
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val total = hour * 60 + minute

    return when {
        hour == 3 -> "Why are you here! $name 👁️"
        total in 300..390 -> "Good early morning, $name 🌅"
        total in 391..539 -> "Good sunrise, $name ☀️"
        total in 540..719 -> "Good morning, $name 😊"
        total in 720..839 -> "Good noon, $name 🍽️"
        total in 840..1019 -> "Good afternoon, $name 🌤️"
        total in 1020..1139 -> "Good evening, $name 🌇"
        total in 1140..1319 -> "Good night, $name 🌙"
        total in 1320..1439 -> "Late night vibes, $name 🌌"
        else -> "Still awake, $name? 😴"
    }
}

/* ---------------- COMPONENTS ---------------- */

@Composable
fun MoodChip(
    emoji: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = emoji,
                modifier = Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}

@Composable
fun QuickButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(80.dp),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}
