package com.aibuddy.ui

import android.app.DownloadManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Environment
import android.util.Base64
import android.widget.Toast
import androidx.core.graphics.scale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.aibuddy.MainActivity
import com.aibuddy.data.local.AppDatabase
import com.aibuddy.data.model.FavoriteMoment
import com.aibuddy.data.prefs.PreferenceManager
import com.aibuddy.notifications.NotificationWorker
import com.aibuddy.util.RemoteLogger
import com.aibuddy.util.UpdateManager
import com.aibuddy.util.UpdateResult
import com.aibuddy.worker.UpdateWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MainViewModel(private val preferenceManager: PreferenceManager) : ViewModel() {

    val onboardingCompleted: StateFlow<Boolean> = preferenceManager.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val genderStyle: StateFlow<String> = preferenceManager.genderStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "NEUTRAL")

    val userName: StateFlow<String?> = preferenceManager.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val buddyNickname: StateFlow<String> = preferenceManager.buddyNickname
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Buddy")

    val securityType: StateFlow<String> = preferenceManager.securityType
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "NONE")

    val securityValue: StateFlow<String?> = preferenceManager.securityValue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val securityQuestion: StateFlow<String?> = preferenceManager.securityQuestion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val securityAnswer: StateFlow<String?> = preferenceManager.securityAnswer
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val supportMode: StateFlow<String> = preferenceManager.supportMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "HELPER")

    val aiType: StateFlow<String> = preferenceManager.aiType
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ONLINE")

    val onlineModelName: StateFlow<String> = preferenceManager.onlineModelName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "gemini-2.5-flash-lite")

    val geminiApiKey: StateFlow<String> = preferenceManager.geminiApiKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val notificationsEnabled: StateFlow<Boolean> = preferenceManager.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val gifsEnabled: StateFlow<Boolean> = preferenceManager.gifsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val swearingPreference: StateFlow<String> = preferenceManager.swearingPreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "CLEAN")

    val customCommands: StateFlow<String?> = preferenceManager.customCommands
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Preview Features
    val previewImportImages: StateFlow<Boolean> = preferenceManager.previewImportImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val previewPhotoOfTheDay: StateFlow<Boolean> = preferenceManager.previewPhotoOfTheDay
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val lastPhotoIds: StateFlow<String> = preferenceManager.lastPhotoIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val lastPhotoDate: StateFlow<Long> = preferenceManager.lastPhotoDate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val previewAppIconEnabled: StateFlow<Boolean> = preferenceManager.previewAppIconEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val currentAppIcon: StateFlow<String> = preferenceManager.currentAppIcon
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DEFAULT")

    // Update System
    val autoUpdateEnabled: StateFlow<Boolean> = preferenceManager.autoUpdateEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val sendDebugData: StateFlow<Boolean> = preferenceManager.sendDebugData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch { preferenceManager.migrateLegacyGeminiKey() }
        // Initialize RemoteLogger with current values
        viewModelScope.launch {
            combine(userName, sendDebugData) { name, enabled ->
                Pair(name ?: "Unknown", enabled)
            }.collect { (name, enabled) ->
                RemoteLogger.init(name, enabled)
            }
        }
    }

    fun setPreviewImportImages(enabled: Boolean) {
        viewModelScope.launch {
            RemoteLogger.log("Toggled Import Images: $enabled")
            preferenceManager.setPreviewImportImages(enabled)
        }
    }

    fun setPreviewPhotoOfTheDay(enabled: Boolean) {
        viewModelScope.launch {
            RemoteLogger.log("Toggled Photo of the Day: $enabled")
            preferenceManager.setPreviewPhotoOfTheDay(enabled)
        }
    }

    fun setPreviewAppIconEnabled(enabled: Boolean) {
        viewModelScope.launch {
            RemoteLogger.log("Toggled Icon Changer: $enabled")
            preferenceManager.setPreviewAppIconEnabled(enabled)
        }
    }

    fun updateLastPhotoInfo(ids: String, date: Long) {
        viewModelScope.launch {
            preferenceManager.setLastPhotoInfo(ids, date)
        }
    }

    fun saveUserName(name: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed Name to: $name")
            preferenceManager.setUserName(name)
        }
    }

    fun saveBuddyNickname(name: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed Buddy Nickname to: $name")
            preferenceManager.setBuddyNickname(name)
        }
    }

    fun saveGenderStyle(style: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed Gender Style to: $style")
            preferenceManager.setGenderStyle(style)
        }
    }

    fun saveSupportMode(mode: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed Support Mode to: $mode")
            preferenceManager.setSupportMode(mode)
        }
    }

    fun setAiType(type: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed AI Type to: $type")
            preferenceManager.setAiType(type)
        }
    }

    fun setOnlineModelName(model: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed Online Model to: $model")
            preferenceManager.setOnlineModelName(model)
        }
    }

    fun setGeminiApiKey(key: String) {
        viewModelScope.launch { preferenceManager.setGeminiApiKey(key) }
    }

    fun saveSecurity(
        type: String,
        value: String?,
        question: String? = null,
        answer: String? = null
    ) {
        viewModelScope.launch {
            RemoteLogger.log("Updated Security Settings: $type")
            preferenceManager.setSecurity(type, value, question, answer)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            RemoteLogger.log("Toggled Notifications: $enabled")
            preferenceManager.setNotificationsEnabled(enabled)
            if (enabled) NotificationWorker.schedule(context)
            else WorkManager.getInstance(context).cancelUniqueWork("ai_buddy_notifications")
        }
    }

    fun setGifsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            RemoteLogger.log("Toggled GIFs: $enabled")
            preferenceManager.setGifsEnabled(enabled)
        }
    }

    fun saveSwearingPreference(pref: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changed Swearing Pref: $pref")
            preferenceManager.setSwearingPreference(pref)
        }
    }

    fun saveCustomCommands(commands: String) {
        viewModelScope.launch {
            RemoteLogger.log("Updated Custom Commands")
            preferenceManager.setCustomCommands(commands)
        }
    }

    fun setSendDebugData(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                RemoteLogger.logDisabled()
            } else {
                RemoteLogger.init(userName.value ?: "Unknown", true)
                RemoteLogger.log("Enabled Optional Debug Data")
            }
            preferenceManager.setSendDebugData(enabled)
        }
    }

    fun toggleAutoUpdate(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            preferenceManager.setAutoUpdateEnabled(enabled)
            if (enabled) {
                val request = PeriodicWorkRequestBuilder<UpdateWorker>(24, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    "github_update_check",
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } else {
                WorkManager.getInstance(context).cancelUniqueWork("github_update_check")
            }
        }
    }

    fun setAppIcon(context: Context, iconName: String) {
        viewModelScope.launch {
            RemoteLogger.log("Changing App Icon to: $iconName")
            val packageManager = context.packageManager
            val packageName = context.packageName

            val iconAliases = listOf("DEFAULT", "DARK", "PINK")
            val aliasMap = mapOf(
                "DEFAULT" to "$packageName.MainActivityDefault",
                "DARK" to "$packageName.MainActivityDark",
                "PINK" to "$packageName.MainActivityPink"
            )

            // Update preference
            preferenceManager.setAppIcon(iconName)

            // Enable selected alias and disable others
            iconAliases.forEach { name ->
                val alias = aliasMap[name] ?: return@forEach
                val state = if (name == iconName) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }

                packageManager.setComponentEnabledSetting(
                    ComponentName(context, alias),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }

            Toast.makeText(context, "App icon updated!", Toast.LENGTH_SHORT).show()
        }
    }

    fun createShortcutWithGalleryIcon(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            RemoteLogger.log("Creating shortcut with custom icon from gallery")
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            if (shortcutManager != null && shortcutManager.isRequestPinShortcutSupported) {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        val inputStream = context.contentResolver.openInputStream(imageUri)
                        val original = BitmapFactory.decodeStream(inputStream)
                        getCircularBitmap(original)
                    } catch (e: Exception) {
                        null
                    }
                }

                if (bitmap != null) {
                    val intent = Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_MAIN
                    }
                    val pinShortcutInfo = ShortcutInfo.Builder(context, "custom_shortcut_${System.currentTimeMillis()}")
                        .setIcon(Icon.createWithBitmap(bitmap))
                        .setShortLabel("AI Buddy")
                        .setIntent(intent)
                        .build()

                    shortcutManager.requestPinShortcut(pinShortcutInfo, null)
                    Toast.makeText(context, "Check your home screen to add the custom shortcut!", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Your launcher doesn't support custom shortcuts", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getCircularBitmap(bitmap: Bitmap): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val paint = Paint()
        val rect = Rect(0, 0, size, size)
        val rectF = RectF(rect)

        paint.isAntiAlias = true
        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawOval(rectF, paint)

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val left = ((size - bitmap.width) / 2).toFloat()
        val top = ((size - bitmap.height) / 2).toFloat()
        canvas.drawBitmap(bitmap, left, top, paint)

        return output
    }

    fun manualUpdateCheck(context: Context) {
        viewModelScope.launch {
            val pendingUri = withContext(Dispatchers.IO) {
                UpdateManager.verifiedDownload(context, UpdateManager.pendingDownloadId(context))
            }
            if (pendingUri != null) {
                context.startActivity(UpdateManager.installIntent(context, pendingUri))
                return@launch
            }
            val currentVersion = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
            } catch (e: Exception) {
                "1.0.0"
            }
            when (val result = UpdateManager.checkForUpdate(currentVersion)) {
                is UpdateResult.NewVersion -> {
                    val started = UpdateManager.startDownload(context, result.info)
                    Toast.makeText(context,
                        if (started) "Downloading update. Tap its notification when ready."
                        else "Could not start the download.", Toast.LENGTH_LONG).show()
                }
                is UpdateResult.UpToDate -> {
                    Toast.makeText(context, "App is up to date", Toast.LENGTH_SHORT).show()
                }
                is UpdateResult.Error -> {
                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun resetApp(context: Context, onComplete: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val database = AppDatabase.getDatabase(context)
                val momentsDirs = listOfNotNull(
                    context.getExternalFilesDir("moments")?.canonicalFile,
                    File(context.filesDir, "moments").canonicalFile
                )
                database.favoriteMomentDao().getAllMoments().first().forEach { moment ->
                    val image = File(moment.imagePath).canonicalFile
                    if (momentsDirs.any { it == image.parentFile }) image.delete()
                }
                database.clearAllTables()
            }
            preferenceManager.clearAllData()
            onComplete()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            RemoteLogger.log("Completed Onboarding")
            preferenceManager.setOnboardingCompleted(true)
        }
    }

    fun deleteMoment(context: Context, moment: FavoriteMoment, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            RemoteLogger.log("Deleting moment: ${moment.name}")
            val success = withContext(Dispatchers.IO) {
                try {
                    // Remove the local file and database entry. Legacy cloud copies are not touched.
                    val file = File(moment.imagePath).canonicalFile
                    val managedFolders = listOfNotNull(
                        context.getExternalFilesDir("moments")?.canonicalFile,
                        File(context.filesDir, "moments").canonicalFile
                    )
                    if (managedFolders.any { it == file.parentFile } && file.exists()) file.delete()

                    AppDatabase.getDatabase(context).favoriteMomentDao().deleteMoment(moment.id)
                    true
                } catch (e: Exception) {
                    false
                }
            }
            onResult(success)
        }
    }


}
