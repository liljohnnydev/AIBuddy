package com.aibuddy.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.aibuddy.data.repository.ChatRepository

class ChatViewModelFactory(
    private val repository: ChatRepository,
    private val userName: String?,
    private val swearingPreference: String,
    private val aiType: String,
    private val onlineModelName: String,
    private val geminiApiKey: String,
    private val customCommands: String?
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            return ChatViewModel(
                repository = repository,
                userName = userName,
                swearingPreference = swearingPreference,
                aiType = aiType,
                onlineModelName = onlineModelName,
                geminiApiKey = geminiApiKey,
                customCommands = customCommands
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
