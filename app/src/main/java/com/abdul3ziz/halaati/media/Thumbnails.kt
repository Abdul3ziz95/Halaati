package com.abdul3ziz.halaati.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Downsampled previews for content:// URIs (gallery, SAF documents, photo picker). */
class Thumbnails(private val context: Context) {

    private val cache = LruCache<String, Bitmap>(120)
    private val durations = LruCache<String, Long>(200)

    suspend fun load(uri: Uri, isVideo: Boolean, maxPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$uri@$maxPx"
        cache.get(key)?.let { return@withContext it }
        val bitmap = runCatching { if (isVideo) videoFrame(uri, maxPx) else image(uri, maxPx) }.getOrNull()
        bitmap?.also { if (maxPx <= 512) cache.put(key, it) }
    }

    /** Video duration for badges; null when unreadable. */
    suspend fun durationMs(uri: Uri): Long? = withContext(Dispatchers.IO) {
        durations.get(uri.toString())?.let { return@withContext it }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?.also { durations.put(uri.toString(), it) }
        } catch (e: Exception) {
            null
        } finally {
            retriever.release()
        }
    }

    private fun image(uri: Uri, maxPx: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        return resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }

    private fun videoFrame(uri: Uri, maxPx: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(0) ?: return null
            val longest = maxOf(frame.width, frame.height)
            if (longest <= maxPx) return frame
            val scale = maxPx.toFloat() / longest
            return Bitmap.createScaledBitmap(
                frame, (frame.width * scale).toInt().coerceAtLeast(1), (frame.height * scale).toInt().coerceAtLeast(1), true,
            )
        } finally {
            retriever.release()
        }
    }
}
