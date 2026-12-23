package com.aibuddy.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibuddy.data.model.ChatMessage
import com.aibuddy.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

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
    val chatHistory: StateFlow<List<ChatMessage>> = repository.chatHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    private val _isThinking = MutableStateFlow(false)
    val isThinking = _isThinking.asStateFlow()

    fun sendMessage(rawText: String) {
        val text = rawText.trim().take(4000)
        if (text.isEmpty() || _isThinking.value) return
        _isThinking.value = true
        viewModelScope.launch {
            try {
                val recent = chatHistory.value.takeLast(8)
                repository.addMessage(ChatMessage(sender = "USER", content = text))
                val reply = try {
                    if (aiType != "ONLINE") offlineReply(text)
                    else withContext(Dispatchers.IO) { requestGemini(recent, text) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    "I couldn't connect right now. Check your connection and try again."
                }
                repository.addMessage(ChatMessage(sender = "AI", content = reply))
            } finally {
                _isThinking.value = false
            }
        }
    }

    private fun offlineReply(text: String): String {
        val lower = text.lowercase()
        return when {
            listOf("suicide", "kill myself", "end my life", "self harm").any { it in lower } ->
                "I'm sorry things feel this hard. If you might hurt yourself soon, call your local emergency number now or reach out to someone you trust who can stay with you. What is happening right now?"
            listOf("sad", "lonely", "upset", "anxious", "scared").any { it in lower } ->
                "That sounds difficult. I'm here to listen. What part has been hardest today?"
            "thank" in lower -> "You're welcome. Is there anything else on your mind?"
            else -> "I'm here to listen. Tell me more about what's going on."
        }
    }

    private fun requestGemini(recent: List<ChatMessage>, text: String): String {
        val model = if (onlineModelName == "gemini-2.5-flash") onlineModelName else "gemini-2.5-flash-lite"
        val instruction = buildString {
            append("You are Buddy, a calm, supportive AI companion. Reply in plain language. Listen first, ask at most one useful question, and give concrete help when asked. Be honest that you are an AI. Do not claim to be a therapist or promise secrecy. For imminent danger, urge immediate local emergency help and a trusted person. Never invent facts or contacts.")
            if (!userName.isNullOrBlank()) append(" The user's name is ${userName.take(60)}.")
            if (isVenting) append(" The user is venting; focus on listening rather than fixing.")
            if (swearingPreference == "CLEAN") append(" Avoid profanity.")
        }
        val contents = JSONArray()
        recent.filter { it.content.isNotBlank() && it.messageType != "error" }.forEach { message ->
            contents.put(content(if (message.sender == "USER") "user" else "model", message.content.take(1200)))
        }
        contents.put(content("user", text))
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction))))
            .put("contents", contents)
        val ownKey = geminiApiKey.isNotBlank()
        val endpoint = if (ownKey) "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            else "https://ai.liljohnny.xyz/buddy/chat"
        if (!ownKey) body.put("model", model)
        val connection = (URL(endpoint).openConnection() as HttpURLConnection)
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 12_000
            connection.readTimeout = 30_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            if (ownKey) connection.setRequestProperty("x-goog-api-key", geminiApiKey)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            when (connection.responseCode) {
                200 -> {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val parts = json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                    val answer = (0 until (parts?.length() ?: 0)).joinToString("\n") { parts?.optJSONObject(it)?.optString("text").orEmpty() }.trim()
                    answer.ifBlank { "I couldn't answer that. Could you try asking another way?" }
                }
                400, 401, 403 -> if (ownKey) "The Gemini key was rejected. Check it in Settings."
                    else "Buddy could not send that message. Try rewording it."
                429 -> "Gemini is busy or your quota has been reached. Try again later."
                else -> "Gemini is unavailable right now. Try again later."
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun content(role: String, text: String) = JSONObject()
        .put("role", role).put("parts", JSONArray().put(JSONObject().put("text", text)))
}
