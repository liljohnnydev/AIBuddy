package com.aibuddy.ui.screens

import android.os.Build.VERSION.SDK_INT
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.aibuddy.data.model.ChatMessage
import com.aibuddy.ui.chat.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: ChatViewModel, onNavigateBack: () -> Unit) {
    val chatHistory by viewModel.chatHistory.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    var textState by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(chatHistory.size, isThinking) {
        if (chatHistory.isNotEmpty() || isThinking) {
            listState.animateScrollToItem(
                if (isThinking) chatHistory.size else chatHistory.size - 1
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Helper") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },

        bottomBar = {
            BottomAppBar(
                contentPadding = PaddingValues(8.dp),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    TextField(
                        value = textState,
                        onValueChange = { textState = it },

                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { event ->
                                if (
                                    event.key == Key.Enter &&
                                    event.type == KeyEventType.KeyDown
                                ) {
                                    if (textState.isNotBlank()) {
                                        viewModel.sendMessage(textState)
                                        textState = ""
                                    }
                                    true
                                } else false
                            },

                        placeholder = { Text("Text me!") },

                        singleLine = true,

                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send
                        ),

                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (textState.isNotBlank()) {
                                    viewModel.sendMessage(textState)
                                    textState = ""
                                }
                            }
                        ),

                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    IconButton(
                        onClick = {
                            if (textState.isNotBlank()) {
                                viewModel.sendMessage(textState)
                                textState = ""
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send"
                        )
                    }
                }
            }
        }

    ) { padding ->

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(chatHistory) { message ->
                ChatBubble(message)
            }

            if (isThinking) {
                item {
                    ThinkingBubble()
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender.equals("USER", ignoreCase = true)
    val isError = message.messageType == "error"
    val context = LocalContext.current
    var showLogDialog by remember { mutableStateOf(false) }

    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                if (SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    if (showLogDialog) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Technical Log") },
            text = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    color = Color.Black
                ) {
                    LazyColumn(modifier = Modifier.padding(8.dp)) {
                        item {
                            Text(
                                text = message.errorDescription
                                    ?: "No log data available.",
                                color = Color.Green,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLogDialog = false }
                ) {
                    Text("Close")
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment =
            if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = when {
                isUser -> MaterialTheme.colorScheme.primary
                isError -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.secondaryContainer
            },
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(12.dp)) {

                if (message.messageType == "gif" &&
                    message.mediaUrl != null
                ) {
                    AsyncImage(
                        model = message.mediaUrl,
                        contentDescription = "GIF",
                        imageLoader = imageLoader,
                        modifier = Modifier
                            .size(200.dp)
                            .padding(bottom = 8.dp)
                    )
                }

                if (isError) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = "Error Code: ${
                                message.errorCode ?: "UNKNOWN"
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (message.content.isNotBlank()) {
                    Text(
                        text = message.content,
                        color = when {
                            isUser ->
                                MaterialTheme.colorScheme.onPrimary

                            isError ->
                                MaterialTheme.colorScheme.onErrorContainer

                            else ->
                                MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }

                if (isError) {
                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = { showLogDialog = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor =
                                MaterialTheme.colorScheme.error
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            "View Technical Log",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThinkingBubble() {
    Row(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .background(
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.shapes.medium
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),

        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->

            val infiniteTransition =
                rememberInfiniteTransition(label = "thinking")

            val dy by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = -6f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        400,
                        delayMillis = index * 150,
                        easing = LinearOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_bounce"
            )

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .offset(y = dy.dp)
                    .padding(horizontal = 2.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.onSecondaryContainer
                    )
            )
        }
    }
}