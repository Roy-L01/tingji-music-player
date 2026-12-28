package com.listenlocal.app.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.listenlocal.app.domain.LrcDocument
import com.listenlocal.app.domain.LrcParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed interface LyricsResult {
    data class Found(val document: LrcDocument, val fileName: String) : LyricsResult
    data object NeedsPermission : LyricsResult
    data object NotFound : LyricsResult
}

/**
 * Finds a sidecar `.lrc` next to the audio file. Android 11+ scoped storage hides
 * non-media files, so reading sidecars requires the user-granted All Files Access
 * permission; the music library itself only ever needs audio access.
 */
object LyricsRepository {
    suspend fun load(context: Context, songId: Long, songUri: String?): LyricsResult =
        withContext(Dispatchers.IO) {
            if (songUri.isNullOrBlank()) return@withContext LyricsResult.NotFound
            if (!hasFileAccess(context)) return@withContext LyricsResult.NeedsPermission

            val appContext = context.applicationContext
            val file = findLyricsFile(appContext, songUri) ?: return@withContext LyricsResult.NotFound
            return@withContext try {
                val raw = file.readText(Charsets.UTF_8).removePrefix("\uFEFF")
                val document = LrcParser.parse(raw)
                if (document.lines.isEmpty()) LyricsResult.NotFound
                else LyricsResult.Found(document, file.name)
            } catch (_: Exception) {
                LyricsResult.NotFound
            }
        }

    fun hasFileAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }

    /** On Android 11+ the user has to enable All Files Access in system settings. */
    fun canOpenFileAccessSettings(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    @Suppress("DEPRECATION")
    private fun findLyricsFile(context: Context, songUri: String): File? {
        val sourcePath = resolveAudioPath(context, songUri) ?: return null
        val audioFile = File(sourcePath)
        val directory = audioFile.parentFile ?: return null
        val baseName = audioFile.nameWithoutExtension
        val lrcName = "$baseName.lrc"

        val direct = listOf(File(directory, lrcName), File(directory, "$baseName.LRC"))
        direct.firstOrNull { it.isFile }?.let { return it }
        return runCatching {
            directory.listFiles()?.firstOrNull { it.isFile && it.name.equals(lrcName, ignoreCase = true) }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun resolveAudioPath(context: Context, songUri: String): String? {
        val id = runCatching { ContentUris.parseId(Uri.parse(songUri)) }.getOrNull() ?: return null
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Media.DATA),
            "${MediaStore.Audio.Media._ID} = ?",
            arrayOf(id.toString()),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
    }
}

/** Opens the system page where the user can grant or revoke the optional lyrics permission. */
fun openAllFilesAccessSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val intent = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}
