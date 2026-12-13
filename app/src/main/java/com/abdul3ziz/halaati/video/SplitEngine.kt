package com.abdul3ziz.halaati.video

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.Looper
import android.os.StatFs
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.ClipPart
import com.abdul3ziz.halaati.data.ClipResult
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.data.SplitPhase
import com.abdul3ziz.halaati.data.SplitState
import com.abdul3ziz.halaati.data.VideoInfo
import com.abdul3ziz.halaati.data.VideoQuality
import com.abdul3ziz.halaati.media.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale

private class StorageLowException : Exception()

/**
 * Process-wide splitting engine. The cut survives leaving the screen (and the app going to
 * background, kept alive by [ExportService]); it does NOT survive process death - leftover
 * temp files are cleaned on the next launch.
 *
 * Threading: everything Transformer-related runs on the main looper (Media3 requirement);
 * file publishing runs on IO. Progress is polled with Transformer.getProgress.
 */
class SplitEngine(private val context: Context, private val media: MediaRepository) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(SplitState())
    val state: StateFlow<SplitState> = _state.asStateFlow()
    private var job: Job? = null

    val isRunning: Boolean get() = _state.value.phase == SplitPhase.RUNNING

    fun start(video: VideoInfo, clipSeconds: Int, quality: VideoQuality) {
        if (isRunning) return
        val parts = SegmentPlanner.plan(video.durationMs, clipSeconds * 1000L)
        _state.value = SplitState(
            phase = SplitPhase.RUNNING, video = video, clipSeconds = clipSeconds, quality = quality,
            totalParts = parts.size, currentPart = 1,
        )
        // If an OEM refuses the foreground service, the cut still runs while the app is open.
        runCatching { ContextCompat.startForegroundService(context, Intent(context, ExportService::class.java)) }
        job = scope.launch { run(video, parts, quality) }
    }

    fun cancel() {
        job?.cancel()
    }

    fun reset() {
        if (!isRunning) _state.value = SplitState()
    }

    suspend fun deleteClip(clip: ClipResult): Boolean = withContext(Dispatchers.IO) {
        val galleryOk = clip.savedUri?.let { media.delete(it) is MediaRepository.DeleteOutcome.Ok } ?: true
        val fileOk = clip.file.delete()
        _state.update { s -> s.copy(results = s.results.filter { it != clip }) }
        galleryOk && fileOk
    }

    suspend fun deleteAll(): Boolean {
        var ok = true
        _state.value.results.toList().forEach { if (!deleteClip(it)) ok = false }
        return ok
    }

    /** Deletes abandoned job folders older than a day. Never touches a running job. */
    fun cleanupOldJobs() {
        if (isRunning) return
        val root = jobsRoot() ?: return
        val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        root.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.deleteRecursively() }
    }

    private fun jobsRoot(): File? =
        context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.let { File(it, "jobs") }

    private suspend fun run(video: VideoInfo, parts: List<ClipPart>, quality: VideoQuality) {
        val jobId = System.currentTimeMillis().toString()
        val dir = File(jobsRoot(), jobId).apply { mkdirs() }
        val results = mutableListOf<ClipResult>()
        try {
            withContext(Dispatchers.IO) { checkSpace(video, quality, dir) }
            parts.forEachIndexed { i, part ->
                _state.update { it.copy(currentPart = i + 1) }
                val out = File(dir, "clip_" + String.format(Locale.US, "%03d", part.number) + ".mp4")
                val onProgress: (Float) -> Unit = { p ->
                    _state.update { it.copy(progress = (i + p) / parts.size) }
                }
                try {
                    exportPart(video, part, out, quality, fastCut = quality == VideoQuality.ORIGINAL, onProgress)
                } catch (e: ExportException) {
                    if (quality != VideoQuality.ORIGINAL) throw e
                    // The lossless fast path is experimental in Media3; fall back to a full-quality re-encode.
                    exportPart(video, part, out, quality, fastCut = false, onProgress)
                }
                val savedUri = withContext(Dispatchers.IO) {
                    media.saveVideo(out, galleryName(video.title, part.number))
                }
                results += ClipResult(part, out, savedUri, out.length())
                _state.update { it.copy(results = results.toList(), progress = (i + 1f) / parts.size) }
            }
            _state.update { it.copy(phase = SplitPhase.DONE, progress = 1f) }
            ExportNotifications.done(context, results.size)
        } catch (e: CancellationException) {
            discardUnfinished(dir, results)
            _state.update { it.copy(phase = SplitPhase.CANCELLED, results = results.toList()) }
            throw e
        } catch (e: Exception) {
            discardUnfinished(dir, results)
            _state.update { it.copy(phase = SplitPhase.FAILED, results = results.toList(), error = mapError(e)) }
            ExportNotifications.failed(context)
        } finally {
            ExportNotifications.cancelProgress(context)
        }
    }

    private fun discardUnfinished(dir: File, results: List<ClipResult>) {
        dir.listFiles()?.filter { f -> results.none { it.file == f } }?.forEach { it.delete() }
    }

    private fun checkSpace(video: VideoInfo, quality: VideoQuality, dir: File) {
        val spec = QualitySpec.forVideo(quality, video.bitrate, video.width, video.height)
        val estimate = (spec.bitrate / 8.0 * video.durationMs / 1000.0 * 1.25).toLong() + 5L * 1024 * 1024
        val available = StatFs(dir.absolutePath).availableBytes
        if (estimate > available) throw StorageLowException()
    }

    /**
     * Frame-accurate export of one part.
     *
     * ORIGINAL + fastCut: Media3 trim optimization re-encodes only the frames from the cut point
     * to the next keyframe and stream-copies the rest - original quality, original codec, original
     * rotation, audio kept. Other qualities: H.264/AAC re-encode at the preset bitrate/resolution
     * (aspect ratio preserved by Presentation, rotation applied by Transformer).
     */
    @OptIn(UnstableApi::class, ExperimentalApi::class)
    private suspend fun exportPart(
        video: VideoInfo,
        part: ClipPart,
        out: File,
        quality: VideoQuality,
        fastCut: Boolean,
        onProgress: (Float) -> Unit,
    ) {
        out.delete()
        val mediaItem = MediaItem.Builder()
            .setUri(video.uri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(part.startMs)
                    .setEndPositionMs(part.endMs)
                    .build()
            )
            .build()

        val builder = Transformer.Builder(context).setLooper(Looper.getMainLooper())
        var edited = EditedMediaItem.Builder(mediaItem).build()
        if (fastCut) {
            builder.experimentalSetTrimOptimizationEnabled(true)
        } else {
            val spec = QualitySpec.forVideo(quality, video.bitrate, video.width, video.height)
            builder.setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(
                    DefaultEncoderFactory.Builder(context)
                        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(spec.bitrate).build())
                        .setEnableFallback(true)
                        .build()
                )
            if (spec.shortSide != null) {
                edited = EditedMediaItem.Builder(mediaItem)
                    .setEffects(Effects(emptyList(), listOf(Presentation.createForShortSide(spec.shortSide))))
                    .build()
            }
        }

        val done = CompletableDeferred<Unit>()
        val transformer = builder
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    done.complete(Unit)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    done.completeExceptionally(exportException)
                }
            })
            .build()
        transformer.start(edited, out.path)
        val holder = ProgressHolder()
        try {
            while (withTimeoutOrNull(120) { done.await() } == null) {
                if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress / 100f)
                }
            }
        } finally {
            if (!done.isCompleted) transformer.cancel()
        }
    }

    private fun galleryName(title: String, number: Int): String {
        val safe = title.filter { it.isLetterOrDigit() || it == ' ' || it == '.' || it == '_' || it == '-' }
            .trim('.', ' ').take(40).ifBlank { "video" }
        return safe + "_part" + String.format(Locale.US, "%02d", number) + ".mp4"
    
    }

    private fun mapError(e: Exception): Msg = when (e) {
        is StorageLowException -> Msg(R.string.err_storage_low)
        is SecurityException -> Msg(R.string.err_write_permission)
        is ExportException -> Msg(R.string.err_export, listOf(e.errorCodeName))
        is IllegalArgumentException -> Msg(R.string.err_unsupported_file)
        else -> Msg(R.string.err_generic)
    }
}
