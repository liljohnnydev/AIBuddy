package com.aibuddy.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "mood_entries")
@Serializable
data class MoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val mood: String,
    val trigger: String? = null,
    val note: String? = null
)

@Entity(tableName = "diary_entries")
@Serializable
data class DiaryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val title: String? = null,
    val content: String,
    val moodEmoji: String? = null,
    val isLocked: Boolean = false,
    val tags: String = "" // Comma separated
)

@Entity(tableName = "expansion_packs")
data class ExpansionPack(
    @PrimaryKey val id: String,
    val name: String,
    val version: String,
    val description: String,
    val isEnabled: Boolean = true,
    val filePath: String
)

@Entity(tableName = "favorite_moments")
@Serializable
data class FavoriteMoment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val name: String,
    val imagePath: String,
    val cloudUrl: String? = null,
    val deleteUrl: String? = null
)

data class LearnedPreference(
    val key: String,
    val value: String,
    val confidence: Float = 1.0f
)
