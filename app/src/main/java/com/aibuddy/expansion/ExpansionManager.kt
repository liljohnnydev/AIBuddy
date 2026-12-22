package com.aibuddy.expansion

import android.content.Context
import android.net.Uri
import com.aibuddy.data.local.ExpansionDao
import com.aibuddy.data.model.ExpansionPack
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipException
import java.util.zip.ZipFile

@Serializable
data class ExpansionManifest(
    val id: String,
    val name: String,
    val version: String,
    val description: String
)

class ExpansionManager(
    private val context: Context,
    private val expansionDao: ExpansionDao
) {
    val installedExpansions: Flow<List<ExpansionPack>> = expansionDao.getExpansions()

    suspend fun importExpansion(uri: Uri): Result<Unit> {
        return try {
            val tempFile = File(context.cacheDir, "temp_expansion.be")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // Validate ZIP and Manifest
            ZipFile(tempFile).use { zip ->
                val manifestEntry = zip.getEntry("manifest.json")
                    ?: return Result.failure(Exception("This file is missing a 'manifest.json' and might be corrupted 🤍"))

                val manifestContent = zip.getInputStream(manifestEntry).bufferedReader().readText()
                val manifest = Json.decodeFromString<ExpansionManifest>(manifestContent)

                val destFile = File(context.filesDir, "expansions/${manifest.id}.be")
                destFile.parentFile?.mkdirs()
                tempFile.renameTo(destFile)

                expansionDao.insertExpansion(
                    ExpansionPack(
                        id = manifest.id,
                        name = manifest.name,
                        version = manifest.version,
                        description = manifest.description,
                        filePath = destFile.absolutePath
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            val errorMessage = when (e) {
                is ZipException -> "This doesn't look like a valid .be expansion file 🤍"
                is kotlinx.serialization.SerializationException -> "The expansion info is unreadable. It might be for an older version 🤍"
                else -> e.message ?: "An unexpected error occurred while importing 🤍"
            }
            Result.failure(Exception(errorMessage))
        }
    }
}
