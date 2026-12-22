package com.aibuddy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.aibuddy.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    @Query("SELECT * FROM mood_entries ORDER BY timestamp DESC")
    fun getAllMoods(): Flow<List<MoodEntry>>

    @Insert
    suspend fun insertMood(entry: MoodEntry)
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<DiaryEntry>>

    @Insert
    suspend fun insertEntry(entry: DiaryEntry)

    @Query("SELECT * FROM diary_entries WHERE id = :id")
    suspend fun getEntryById(id: Long): DiaryEntry?
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_history ORDER BY timestamp ASC")
    fun getChatHistory(): Flow<List<ChatMessage>>

    @Insert
    suspend fun insertMessage(message: ChatMessage): Long

    @Update
    suspend fun updateMessage(message: ChatMessage)

    @Query("DELETE FROM chat_history")
    suspend fun clearHistory()
}

@Dao
interface ExpansionDao {
    @Query("SELECT * FROM expansion_packs")
    fun getExpansions(): Flow<List<ExpansionPack>>

    @Insert
    suspend fun insertExpansion(pack: ExpansionPack)

    @Query("DELETE FROM expansion_packs WHERE id = :id")
    suspend fun deleteExpansion(id: String)
}

@Dao
interface FavoriteMomentDao {
    @Query("SELECT * FROM favorite_moments ORDER BY timestamp DESC")
    fun getAllMoments(): Flow<List<FavoriteMoment>>

    @Insert
    suspend fun insertMoment(moment: FavoriteMoment)

    @Query("DELETE FROM favorite_moments WHERE id = :id")
    suspend fun deleteMoment(id: Long)
}

@Database(
    entities = [MoodEntry::class, DiaryEntry::class, ChatMessage::class, ExpansionPack::class, FavoriteMoment::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun moodDao(): MoodDao
    abstract fun diaryDao(): DiaryDao
    abstract fun chatDao(): ChatDao
    abstract fun expansionDao(): ExpansionDao
    abstract fun favoriteMomentDao(): FavoriteMomentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ai_buddy_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
