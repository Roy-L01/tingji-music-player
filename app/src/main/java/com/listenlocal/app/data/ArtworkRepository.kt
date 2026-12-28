package com.listenlocal.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Reads embedded cover art from local audio files (FLAC/Vorbis, MP3/ID3, M4A…)
 * and keeps a small memory + disk cache. No network access is involved.
 */
object ArtworkRepository {
    private const val MAX_CACHED_BYTES = 24 * 1024 * 1024
    private const val JPEG_QUALITY = 90

    private val memoryCache = object : LruCache<Long, Bitmap>(MAX_CACHED_BYTES) {
        override fun sizeOf(key: Long, value: Bitmap): Int = value.allocationByteCount
    }
    private val locks = ConcurrentHashMap<Long, Any>()

    suspend fun load(context: Context, songId: Long, uri: String, maxDimension: Int = 720): Bitmap? =
        withContext(Dispatchers.IO) {
            memoryCache.get(songId)?.let { existing -> return@withContext existing }

            val appContext = context.applicationContext
            val file = coverFile(appContext, songId)
            if (!file.isFile || file.length() == 0L) {
                val lock = locks.getOrPut(songId) { Any() }
                synchronized(lock) {
                    if (!file.isFile || file.length() == 0L) {
                        extractToCache(appContext, songId, uri, file)
                    }
                }
            }
            if (!file.isFile || file.length() == 0L) return@withContext null

            val bitmap = decodeFile(file, maxDimension) ?: return@withContext null
            memoryCache.put(songId, bitmap)
            bitmap
        }

    /** Returns the cached cover file if it has already been extracted. */
    fun cachedFile(context: Context, songId: Long): File? =
        coverFile(context, songId).takeIf { it.isFile && it.length() > 0L }

    /** Small, synchronous decode for AppWidget RemoteViews; safe to call from a binder thread. */
    fun loadCachedBitmap(context: Context, songId: Long, maxDimension: Int = 256): Bitmap? {
        val file = cachedFile(context.applicationContext, songId) ?: return null
        return decodeFile(file, maxDimension)
    }

    private fun coverDirectory(context: Context): File = File(context.cacheDir, "covers")

    private fun coverFile(context: Context, songId: Long): File =
        File(coverDirectory(context), "song_$songId.jpg")

    private fun extractToCache(context: Context, songId: Long, uri: String, target: File) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uri))
            val bytes = retriever.embeddedPicture ?: return
            if (bytes.isEmpty()) return
            val bitmap = decodeByteArray(bytes, MAX_EMBEDDED_DECODE_PX) ?: return
            val directory = coverDirectory(context)
            if (!directory.exists() && !directory.mkdirs()) return
            val temp = File(directory, "song_$songId.tmp")
            FileOutputStream(temp).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            bitmap.recycle()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        } catch (_: Exception) {
            // A missing or malformed cover should never prevent music from playing.
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeByteArray(bytes: ByteArray, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        )
    }

    private fun decodeFile(file: File, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        )
    }

    private const val MAX_EMBEDDED_DECODE_PX = 1024
}
