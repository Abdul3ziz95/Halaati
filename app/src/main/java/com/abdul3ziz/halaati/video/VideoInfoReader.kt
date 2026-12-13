package com.abdul3ziz.halaati.video

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.abdul3ziz.halaati.data.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VideoInfoReader {

    /** Blocking metadata read moved to IO. Throws if the file is unreadable or has no video track. */
    suspend fun read(context: Context, uri: Uri): VideoInfo = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            fun meta(key: Int): Long = retriever.extractMetadata(key)?.toLongOrNull() ?: 0L
            val duration = meta(MediaMetadataRetriever.METADATA_KEY_DURATION)
            require(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes" && duration > 0) {
                "no video track"
            }
            var name = ""
            var size = 0L
            runCatching {
                context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null,
                )?.use { c ->
                    if (c.moveToFirst()) {
                        name = c.getString(0).orEmpty()
                        if (!c.isNull(1)) size = c.getLong(1)
                    }
                }
            }
            val bitrate = meta(MediaMetadataRetriever.METADATA_KEY_BITRATE).toInt().takeIf { it > 0 }
                ?: if (duration > 0) (size * 8_000 / duration).toInt() else 0
            VideoInfo(
                uri = uri,
                title = name.substringBeforeLast('.').ifBlank { "Video" },
                durationMs = duration,
                width = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toInt(),
                height = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toInt(),
                rotation = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION).toInt(),
                sizeBytes = size,
                bitrate = bitrate,
            )
        } finally {
            retriever.release()
        }
    }
}
