package com.aibuddy.data.repository

import com.aibuddy.data.local.ChatDao
import com.aibuddy.data.model.ChatMessage
import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {

    val chatHistory: Flow<List<ChatMessage>> = chatDao.getChatHistory()

    suspend fun addMessage(message: ChatMessage): Long {
        return chatDao.insertMessage(message)
    }

    suspend fun updateMessage(message: ChatMessage) {
        chatDao.updateMessage(message)
    }

    suspend fun clear() {
        chatDao.clearHistory()
    }
}
