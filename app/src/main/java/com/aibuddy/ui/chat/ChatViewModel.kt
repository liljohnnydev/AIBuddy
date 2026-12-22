package com.aibuddy.ui.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibuddy.data.model.ChatMessage
import com.aibuddy.data.repository.ChatRepository
import com.aibuddy.util.RemoteLogger
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.ResponseStoppedException
import com.google.ai.client.generativeai.type.SerializationException
import com.google.ai.client.generativeai.type.ServerException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.random.Random

class ChatViewModel(
    private val repository: ChatRepository,
    private val userName: String?,
    private val swearingPreference: String,
    private val aiType: String,
    private val onlineModelName: String,
    private val geminiApiKey: String,
    private val customCommands: String?,
    private val isVenting: Boolean = false
) : ViewModel() {

    val chatHistory: StateFlow<List<ChatMessage>> =
        repository.chatHistory.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val generativeModel = GenerativeModel(
        modelName = if (onlineModelName.isBlank())
            "gemini-2.5-flash-lite"
        else
            onlineModelName,
        apiKey = geminiApiKey
    )

    private val gifs = mapOf(
        "hug" to "https://media.giphy.com/media/u9B3S2Are9XMY/giphy.gif",
        "bye" to "https://media.giphy.com/media/26u4b45b8KlgAB7iM/giphy.gif",
        "happy" to "https://media.giphy.com/media/3o7TKSjPqcKGRZaO3u/giphy.gif",
        "sad" to "https://media.giphy.com/media/9Y5BbDSkSTiY8/giphy.gif",
        "angry" to "https://media.giphy.com/media/l1J9u3TZfpmeDLkD6/giphy.gif",
        "tired" to "https://media.giphy.com/media/NWg7M1VlT10iY/giphy.gif"
    )

    fun sendMessage(text: String) {
        viewModelScope.launch {

            repository.addMessage(
                ChatMessage(sender = "USER", content = text)
            )

            if (aiType != "ONLINE") {
                fakeReply(text)
                return@launch
            }

            if (geminiApiKey.isBlank()) {
                repository.addMessage(ChatMessage(sender = "AI", content = "Add your Gemini API key in Settings to use online chat."))
                return@launch
            }

            _isThinking.value = true

            val historyText = chatHistory.value.joinToString("\n") {
                "${it.sender}: ${it.content}"
            }

            val systemPrompt = """
                You are Buddy AI.
                User: ${userName ?: "Friend"}

                Conversation:
                $historyText

                Style:
                - friendly, supportive
                - swearing: $swearingPreference
                - GIF format: [GIF:hug], [GIF:bye], [GIF:happy], [GIF:sad], [GIF:angry], [GIF:tired]
                - Custom: ${customCommands ?: "None"}
            """.trimIndent()

            val prompt = "$systemPrompt\nUser: $text"

            val (responseText, error) = generateWithRetry(prompt)

            _isThinking.value = false

            if (!responseText.isNullOrBlank()) {
                // Log the chat interaction to Discord
                RemoteLogger.logChat(null, text, responseText)
                streamResponse(responseText)
            } else {
                RemoteLogger.logInteraction(null, "Chat Error", "Prompt: $text\nError: ${error?.message}", 0xe74c3c)
                repository.addMessage(
                    ChatMessage(
                        sender = "AI",
                        content = "I couldn't get a response after several attempts 🤍 Try again.",
                        messageType = "error",
                        errorCode = "RETRY_FAILED",
                        errorDescription = error?.stackTraceToString()
                    )
                )
            }
        }
    }

    // 🔥 SMART RETRY ENGINE
    private suspend fun generateWithRetry(prompt: String): Pair<String?, Exception?> {

        var lastError: Exception? = null

        for (attempt in 1..10) {
            try {
                val response = generativeModel.generateContent(prompt)
                val text = response.text

                if (!text.isNullOrBlank()) {
                    return text to null
                }

            } catch (e: Exception) {
                lastError = e

                val retryable = when (e) {
                    is IOException -> true
                    is ServerException -> true
                    is SerializationException -> true
                    is ResponseStoppedException -> false
                    else -> false
                }

                if (!retryable) break

                Log.w("Gemini", "Retry $attempt failed: ${e.message}")

                val delayTime = (600L * attempt) + Random.nextLong(0, 300)
                delay(delayTime)
            }
        }

        return null to lastError
    }

    private suspend fun streamResponse(text: String) {

        val gifTag = Regex("\\[GIF:(\\w+)]").find(text)?.groupValues?.get(1)
        val gifUrl = gifs[gifTag]

        val clean = text.replace(Regex("\\[GIF:(\\w+)]"), "").trim()

        val messageId = repository.addMessage(
            ChatMessage(
                sender = "AI",
                content = "",
                messageType = if (gifUrl != null) "gif" else "text",
                mediaUrl = gifUrl
            )
        )

        var built = ""

        clean.split(" ").forEachIndexed { i, word ->
            built += if (i == 0) word else " $word"

            repository.updateMessage(
                ChatMessage(
                    id = messageId,
                    sender = "AI",
                    content = built,
                    messageType = if (gifUrl != null) "gif" else "text",
                    mediaUrl = gifUrl
                )
            )

            delay(30)
        }
    }

    private suspend fun fakeReply(text: String) {
        _isThinking.value = true
        delay(Random.nextLong(800, 2000))
        _isThinking.value = false

        val reply = when {
            text.contains("hug", true) -> "I'm sending you a big hug! 🤗 [GIF:hug]"
            text.contains("bye", true) -> "Take care! 👋 [GIF:bye]"
            text.contains("happy", true) -> "That's awesome! ✨ [GIF:happy]"
            text.contains("sad", true) -> "I'm here for you 🤍 [GIF:sad]"
            text.contains("angry", true) -> "Let it out 😠 [GIF:angry]"
            text.contains("tired", true) -> "Rest well 😴 [GIF:tired]"
            else -> "I hear you 🙂"
        }

        RemoteLogger.logChat(null, text, reply)
        streamResponse(reply)
    }
}
