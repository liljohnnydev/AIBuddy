package com.aibuddy.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Context.dataStore by preferencesDataStore(name = "settings")

class PreferenceManager(private val context: Context) {
    private val secretStore = SecretStore(context)
    private val keyState = MutableStateFlow(secretStore.read())

    companion object {
        val USER_NAME = stringPreferencesKey("user_name")
        val BUDDY_NICKNAME = stringPreferencesKey("buddy_nickname")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SUPPORT_MODE = stringPreferencesKey("support_mode")
        val AI_TYPE = stringPreferencesKey("ai_type")

        val SECURITY_TYPE = stringPreferencesKey("security_type")
        val SECURITY_VALUE = stringPreferencesKey("security_value")
        val SECURITY_QUESTION = stringPreferencesKey("security_question")
        val SECURITY_ANSWER = stringPreferencesKey("security_answer")

        val GENDER_STYLE = stringPreferencesKey("gender_style")
        val DARK_MODE_PREF = stringPreferencesKey("dark_mode_pref")
        val GIFS_ENABLED = booleanPreferencesKey("gifs_enabled")

        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SWEARING_ALLOWED = stringPreferencesKey("swearing_allowed")

        val CUSTOM_COMMANDS = stringPreferencesKey("custom_commands")
        val ONLINE_MODEL_NAME = stringPreferencesKey("online_model_name")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")

        // Preview Features
        val PREVIEW_IMPORT_IMAGES = booleanPreferencesKey("preview_import_images")
        val PREVIEW_PHOTO_OF_THE_DAY = booleanPreferencesKey("preview_photo_of_the_day")
        val LAST_PHOTO_OF_THE_DAY_IDS = stringPreferencesKey("last_photo_of_the_day_ids")
        val LAST_PHOTO_OF_THE_DAY_DATE = longPreferencesKey("last_photo_of_the_day_date")
        val PREVIEW_APP_ICON_ENABLED = booleanPreferencesKey("preview_app_icon_enabled")
        val CURRENT_APP_ICON = stringPreferencesKey("current_app_icon")

        // Update System
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")

        // Debug
        val SEND_DEBUG_DATA = booleanPreferencesKey("send_debug_data")
    }

    val userName: Flow<String?> = context.dataStore.data.map { it[USER_NAME] }
    val buddyNickname: Flow<String> = context.dataStore.data.map { it[BUDDY_NICKNAME] ?: "Buddy" }
    val onlineModelName: Flow<String> = context.dataStore.data.map {
        val saved = it[ONLINE_MODEL_NAME]
        if (saved == "gemini-2.5-flash" || saved == "gemini-2.5-flash-lite") saved else "gemini-2.5-flash-lite"
    }
    val geminiApiKey = keyState.asStateFlow()
    val genderStyle: Flow<String> = context.dataStore.data.map { it[GENDER_STYLE] ?: "NEUTRAL" }
    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_COMPLETED] ?: false }
    val supportMode: Flow<String> = context.dataStore.data.map { it[SUPPORT_MODE] ?: "HELPER" }
    val aiType: Flow<String> = context.dataStore.data.map { it[AI_TYPE] ?: "ONLINE" }

    val securityType: Flow<String> = context.dataStore.data.map { it[SECURITY_TYPE] ?: "NONE" }
    val securityValue: Flow<String?> = context.dataStore.data.map { it[SECURITY_VALUE] }
    val securityQuestion: Flow<String?> = context.dataStore.data.map { it[SECURITY_QUESTION] }
    val securityAnswer: Flow<String?> = context.dataStore.data.map { it[SECURITY_ANSWER] }

    val darkModePref: Flow<String> = context.dataStore.data.map { it[DARK_MODE_PREF] ?: "AUTO" }
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[NOTIFICATIONS_ENABLED] ?: false }
    val gifsEnabled: Flow<Boolean> = context.dataStore.data.map { it[GIFS_ENABLED] ?: true }
    val swearingPreference: Flow<String> = context.dataStore.data.map { it[SWEARING_ALLOWED] ?: "CLEAN" }

    val customCommands: Flow<String?> = context.dataStore.data.map { it[CUSTOM_COMMANDS] }

    val previewImportImages: Flow<Boolean> = context.dataStore.data.map { it[PREVIEW_IMPORT_IMAGES] ?: false }
    val previewPhotoOfTheDay: Flow<Boolean> = context.dataStore.data.map { it[PREVIEW_PHOTO_OF_THE_DAY] ?: false }
    val lastPhotoIds: Flow<String> = context.dataStore.data.map { it[LAST_PHOTO_OF_THE_DAY_IDS] ?: "" }
    val lastPhotoDate: Flow<Long> = context.dataStore.data.map { it[LAST_PHOTO_OF_THE_DAY_DATE] ?: 0L }
    val previewAppIconEnabled: Flow<Boolean> = context.dataStore.data.map { it[PREVIEW_APP_ICON_ENABLED] ?: false }
    val currentAppIcon: Flow<String> = context.dataStore.data.map { it[CURRENT_APP_ICON] ?: "DEFAULT" }

    val autoUpdateEnabled: Flow<Boolean> = context.dataStore.data.map { it[AUTO_UPDATE_ENABLED] ?: false }

    val sendDebugData: Flow<Boolean> = context.dataStore.data.map { it[SEND_DEBUG_DATA] ?: false }

    suspend fun setUserName(name: String) {
        context.dataStore.edit {
            it[USER_NAME] = name
            if (name.equals("Tsuki", ignoreCase = true)) it[GENDER_STYLE] = "TSUKI"
            else if (name == "vXMTG") it[GENDER_STYLE] = "VXMTG"
        }
    }

    suspend fun setBuddyNickname(name: String) { context.dataStore.edit { it[BUDDY_NICKNAME] = name } }
    suspend fun setOnlineModelName(model: String) { context.dataStore.edit { it[ONLINE_MODEL_NAME] = model } }
    suspend fun setGeminiApiKey(key: String) {
        val cleaned = key.trim()
        withContext(Dispatchers.IO) { secretStore.write(cleaned) }
        keyState.value = cleaned
    }

    suspend fun migrateLegacyGeminiKey() {
        val old = context.dataStore.data.first()[GEMINI_API_KEY] ?: return
        if (keyState.value.isBlank() && old.isNotBlank()) setGeminiApiKey(old)
        context.dataStore.edit { it.remove(GEMINI_API_KEY) }
    }
    suspend fun setGenderStyle(style: String) { context.dataStore.edit { it[GENDER_STYLE] = style } }
    suspend fun setSupportMode(mode: String) { context.dataStore.edit { it[SUPPORT_MODE] = mode } }
    suspend fun setAiType(type: String) { context.dataStore.edit { it[AI_TYPE] = type } }

    suspend fun setSecurity(type: String, value: String?, question: String? = null, answer: String? = null) {
        context.dataStore.edit {
            it[SECURITY_TYPE] = type
            if (value != null) it[SECURITY_VALUE] = value else it.remove(SECURITY_VALUE)
            if (question != null) it[SECURITY_QUESTION] = question else it.remove(SECURITY_QUESTION)
            if (answer != null) it[SECURITY_ANSWER] = answer else it.remove(SECURITY_ANSWER)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) { context.dataStore.edit { it[ONBOARDING_COMPLETED] = completed } }
    suspend fun setDarkModePref(pref: String) { context.dataStore.edit { it[DARK_MODE_PREF] = pref } }
    suspend fun setNotificationsEnabled(enabled: Boolean) { context.dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled } }
    suspend fun setGifsEnabled(enabled: Boolean) { context.dataStore.edit { it[GIFS_ENABLED] = enabled } }
    suspend fun setSwearingPreference(pref: String) { context.dataStore.edit { it[SWEARING_ALLOWED] = pref } }

    suspend fun setCustomCommands(commands: String) {
        context.dataStore.edit { it[CUSTOM_COMMANDS] = commands }
    }

    suspend fun setPreviewImportImages(enabled: Boolean) { context.dataStore.edit { it[PREVIEW_IMPORT_IMAGES] = enabled } }
    suspend fun setPreviewPhotoOfTheDay(enabled: Boolean) { context.dataStore.edit { it[PREVIEW_PHOTO_OF_THE_DAY] = enabled } }
    suspend fun setLastPhotoInfo(ids: String, date: Long) {
        context.dataStore.edit {
            it[LAST_PHOTO_OF_THE_DAY_IDS] = ids
            it[LAST_PHOTO_OF_THE_DAY_DATE] = date
        }
    }
    suspend fun setPreviewAppIconEnabled(enabled: Boolean) { context.dataStore.edit { it[PREVIEW_APP_ICON_ENABLED] = enabled } }
    suspend fun setAppIcon(iconName: String) { context.dataStore.edit { it[CURRENT_APP_ICON] = iconName } }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) { context.dataStore.edit { it[AUTO_UPDATE_ENABLED] = enabled } }

    suspend fun setSendDebugData(enabled: Boolean) { context.dataStore.edit { it[SEND_DEBUG_DATA] = enabled } }

    suspend fun clearAllData() {
        setGeminiApiKey("")
        context.dataStore.edit { it.clear() }
    }
}
