package com.aibuddy.util

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class UpdateInfo(val version: String, val downloadUrl: String)

sealed class UpdateResult {
    data class NewVersion(val info: UpdateInfo) : UpdateResult()
    object UpToDate : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}

object UpdateManager {
    private const val TAG = "UpdateManager"

    private const val REPO_OWNER = "liljohnnydev"
    private const val REPO_NAME = "AIBuddy"
    private const val GITHUB_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    suspend fun checkForUpdate(currentVersion: String): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val url = URL(GITHUB_API_URL)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/vnd.github.v3+json")
            // GitHub API requires a User-Agent header
            connection.setRequestProperty("User-Agent", "AI-Buddy-App")
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                Log.e(TAG, "Repository or release not found: $GITHUB_API_URL")
                return@withContext UpdateResult.Error("Repository or release not found.")
            }

            if (responseCode != HttpURLConnection.HTTP_OK) {
                val errorStream = connection.errorStream?.bufferedReader()?.use { it.readText() }
                Log.e(TAG, "GitHub API error $responseCode: $errorStream")
                return@withContext UpdateResult.Error("Error checking for updates ($responseCode).")
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)

            if (!json.has("tag_name")) {
                Log.e(TAG, "Response missing tag_name.")
                return@withContext UpdateResult.Error("No releases found in repository.")
            }

            val latestTag = json.getString("tag_name").removePrefix("v").trim()
            val cleanCurrent = currentVersion.removePrefix("v").trim()

            if (isNewerVersion(cleanCurrent, latestTag)) {
                val assets = json.getJSONArray("assets")
                var downloadUrl: String? = null

                // Look for an APK file in the assets
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.getString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        downloadUrl = asset.getString("browser_download_url")
                        break
                    }
                }

                if (downloadUrl != null) {
                    UpdateResult.NewVersion(UpdateInfo(latestTag, downloadUrl))
                } else {
                    Log.e(TAG, "No assets found in release.")
                    UpdateResult.Error("Release found but no download files available.")
                }
            } else {
                UpdateResult.UpToDate
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check for updates", e)
            UpdateResult.Error("Connection failed: ${e.localizedMessage}")
        }
    }

    private fun isNewerVersion(current: String, latest: String): Boolean {
        if (current == latest) return false

        val currentParts = current.split(".").mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
        val latestParts = latest.split(".").mapNotNull { it.takeWhile { l -> l.isDigit() }.toIntOrNull() }

        val maxLength = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLength) {
            val c = if (i < currentParts.size) currentParts[i] else 0
            val l = if (i < latestParts.size) latestParts[i] else 0
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun startDownload(context: Context, url: String) {
        try {
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("AI Buddy Update")
                .setDescription("Downloading version update...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                // Use public downloads directory to ensure installer has access
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "aibuddy_update.apk")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setMimeType("application/vnd.android.package-archive")

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start download", e)
        }
    }
}
