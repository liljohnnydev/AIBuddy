package com.aibuddy.ai

import com.aibuddy.data.model.LearnedPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class BuddyAiEngine {

    private val _learnedPreferences = MutableStateFlow<List<LearnedPreference>>(emptyList())
    val learnedPreferences: StateFlow<List<LearnedPreference>> = _learnedPreferences

    fun generateResponse(userMessage: String, userName: String?, style: String): String {
        val message = userMessage.lowercase()

        // Safety First
        if (isUnsafe(message)) {
            return "I’m glad you said it here first. Let’s protect your future self. Tell me what happened."
        }

        // Detect Tone/Needs
        return when {
            message.contains("hug") || message.contains("lonely") -> "Come here 🤍 I’m with you right now."
            message.contains("mad") || message.contains("hate") || message.contains("angry") -> {
                "I hear how intense that feels. Let’s slow the fire first. Want to vent fully, cool off, or plan a smart response?"
            }
            message.contains("alone") || message.contains("sad") -> {
                val greeting = if (userName != null) " $userName" else ""
                "You're not alone$greeting. I'm right here. 🤍"
            }
            message.contains("bad") && (message.contains("do") || message.contains("something")) -> {
                 "I'm here to keep you safe. Let's talk through this feeling. What's hurting the most?"
            }
            else -> "I'm listening. Tell me more about that."
        }
    }

    private fun isUnsafe(message: String): Boolean {
        val unsafeKeywords = listOf("kill", "hurt myself", "suicide", "end it")
        return unsafeKeywords.any { message.contains(it) }
    }

    fun learnFromMessage(message: String) {
        // Logic to update _learnedPreferences based on user interaction
    }
}
