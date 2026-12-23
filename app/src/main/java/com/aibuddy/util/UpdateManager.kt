package com.aibuddy.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class UpdateInfo(val version: String, val downloadUrl: String, val sha256: String)

sealed class UpdateResult {
    data class NewVersion(val info: UpdateInfo) : UpdateResult()
    object UpToDate : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}

object UpdateManager {
    private const val RELEASE_API = "https://api.github.com/repos/liljohnnydev/AIBuddy/releases/latest"
    private const val ASSET_PREFIX = "https://github.com/liljohnnydev/AIBuddy/releases/download/"
    private const val PREFS = "buddy_updates"
    private const val DOWNLOAD_ID = "download_id"
    private const val DIGEST = "sha256"

    suspend fun checkForUpdate(currentVersion: String): UpdateResult = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "AI-Buddy-Android")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateResult.Error("Could not check for updates. Try again later.")
            }
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val version = release.optString("tag_name").removePrefix("v")
            val latest = parseVersion(version)
                ?: return@withContext UpdateResult.Error("The latest release has an invalid version tag.")
            val current = parseVersion(currentVersion)
                ?: return@withContext UpdateResult.Error("This build has an invalid version number.")
            if (compareVersions(latest, current) <= 0) return@withContext UpdateResult.UpToDate

            val assets = release.optJSONArray("assets")
                ?: return@withContext UpdateResult.Error("The release has no APK.")
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                if (!asset.optString("name").endsWith(".apk", ignoreCase = true)) continue
                val url = asset.optString("browser_download_url")
                val digest = asset.optString("digest").removePrefix("sha256:")
                if (!url.startsWith(ASSET_PREFIX) || !digest.matches(Regex("[0-9a-fA-F]{64}"))) {
                    return@withContext UpdateResult.Error("The release APK could not be verified.")
                }
                return@withContext UpdateResult.NewVersion(UpdateInfo(version, url, digest.lowercase()))
            }
            UpdateResult.Error("The release has no APK.")
        } catch (_: Exception) {
            UpdateResult.Error("Could not check for updates. Check your connection.")
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseVersion(value: String): List<Int>? {
        val match = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$").matchEntire(value.trim()) ?: return null
        return match.groupValues.drop(1).map { it.toIntOrNull() ?: return null }
    }

    internal fun compareVersions(left: List<Int>, right: List<Int>): Int {
        for (index in 0..2) {
            val result = left[index].compareTo(right[index])
            if (result != 0) return result
        }
        return 0
    }

    fun startDownload(context: Context, update: UpdateInfo): Boolean {
        if (!update.downloadUrl.startsWith(ASSET_PREFIX) ||
            !update.sha256.matches(Regex("[0-9a-f]{64}"))) return false
        return try {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val previous = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val previousId = previous.getLong(DOWNLOAD_ID, -1L)
            if (previousId >= 0 && previous.getString(DIGEST, null) == update.sha256) {
                manager.query(DownloadManager.Query().setFilterById(previousId)).use { cursor ->
                    if (cursor.moveToFirst()) {
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        if (status == DownloadManager.STATUS_PENDING ||
                            status == DownloadManager.STATUS_RUNNING ||
                            status == DownloadManager.STATUS_PAUSED) return true
                        if (status == DownloadManager.STATUS_SUCCESSFUL &&
                            verifiedDownload(context, previousId) != null) return true
                    }
                }
            }
            val request = DownloadManager.Request(Uri.parse(update.downloadUrl))
                .setTitle("AI Buddy ${update.version}")
                .setDescription("Verified update APK")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    "buddy-${update.version}-${System.currentTimeMillis()}.apk"
                )
            val id = manager.enqueue(request)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(DOWNLOAD_ID, id)
                .putString(DIGEST, update.sha256)
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun pendingDownloadId(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(DOWNLOAD_ID, -1L)

    fun verifiedDownload(context: Context, id: Long): Uri? {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (id < 0 || preferences.getLong(DOWNLOAD_ID, -1L) != id) return null
        val expected = preferences.getString(DIGEST, null) ?: return null
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) return null
        }
        val uri = manager.getUriForDownloadedFile(id) ?: return null
        val hash = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                hash.update(buffer, 0, count)
            }
        } ?: return null
        val actual = hash.digest().joinToString("") { "%02x".format(it) }
        return uri.takeIf { actual.equals(expected, ignoreCase = true) }
    }

    fun installIntent(context: Context, apkUri: Uri): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()) {
            return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"))
        }
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
