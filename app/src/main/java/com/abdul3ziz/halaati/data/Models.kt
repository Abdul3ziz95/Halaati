package com.abdul3ziz.halaati.data

import android.net.Uri
import androidx.annotation.StringRes
import java.io.File

/** A user-facing message: string resource + optional format args (fully localizable). */
data class Msg(@StringRes val res: Int, val args: List<Any> = emptyList())

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class VideoQuality { ORIGINAL, HIGH, MEDIUM, LOW }

enum class WhatsAppApp(val pkg: String) {
    PERSONAL("com.whatsapp"),
    BUSINESS("com.whatsapp.w4b"),
}

enum class ShareTarget { SHEET, WHATSAPP, BUSINESS }

data class VideoInfo(
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val rotation: Int,
    val sizeBytes: Long,
    val bitrate: Int,
)

/** One consecutive slice of the source video. [number] is 1-based and defines the share order. */
data class ClipPart(val number: Int, val startMs: Long, val endMs: Long) {
    val durationMs: Long get() = endMs - startMs
}

/** An exported clip: private working file + published gallery URI. */
data class ClipResult(val part: ClipPart, val file: File, val savedUri: Uri?, val sizeBytes: Long)

data class StatusItem(val uri: Uri, val name: String, val mime: String, val modified: Long, val app: WhatsAppApp) {
    val isVideo: Boolean get() = mime.startsWith("video/")
}

data class SavedItem(val uri: Uri, val name: String, val mime: String, val sizeBytes: Long, val dateMs: Long) {
    val isVideo: Boolean get() = mime.startsWith("video/")
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val clipSeconds: Int = 30,
    val quality: VideoQuality = VideoQuality.ORIGINAL,
    val statusTreeWa: String? = null,
    val statusTreeWab: String? = null,
    val saveTree: String? = null,
)

enum class SplitPhase { IDLE, RUNNING, DONE, FAILED, CANCELLED }

data class SplitState(
    val phase: SplitPhase = SplitPhase.IDLE,
    val video: VideoInfo? = null,
    val clipSeconds: Int = 30,
    val quality: VideoQuality = VideoQuality.ORIGINAL,
    val progress: Float = 0f,
    val currentPart: Int = 0,
    val totalParts: Int = 0,
    val results: List<ClipResult> = emptyList(),
    val error: Msg? = null,
)
