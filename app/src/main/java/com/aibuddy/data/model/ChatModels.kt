package com.aibuddy.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "chat_history")
@Serializable
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val sender: String, // "USER" or "AI"
    val content: String,
    val messageType: String = "text", // text, gif, action, error
    val mediaUrl: String? = null,
    val errorCode: String? = null,
    val errorDescription: String? = null
)