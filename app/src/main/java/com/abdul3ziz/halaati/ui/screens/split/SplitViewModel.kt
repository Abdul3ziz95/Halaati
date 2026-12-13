package com.abdul3ziz.halaati.ui.screens.split

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.core.AppContainer
import com.abdul3ziz.halaati.data.ClipResult
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.data.ShareTarget
import com.abdul3ziz.halaati.data.VideoInfo
import com.abdul3ziz.halaati.data.VideoQuality
import com.abdul3ziz.halaati.video.VideoInfoReader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File

class SplitViewModel(private val container: AppContainer) : ViewModel() {

    val state = container.splitter.state
    val picked = MutableStateFlow<VideoInfo?>(null)
    val seconds = MutableStateFlow(30)
    val quality = MutableStateFlow(VideoQuality.ORIGINAL)
    val loadingPick = MutableStateFlow(false)
    val message = MutableStateFlow<Msg?>(null)

    init {
        viewModelScope.launch {
            val s = container.settings.current()
            seconds.value = s.clipSeconds
            quality.value = s.quality
        }
    }

    fun setSeconds(value: Int) { seconds.value = value }
    fun setQuality(value: VideoQuality) { quality.value = value }

    fun onVideoPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            loadingPick.value = true
            runCatching { VideoInfoReader.read(container.appContext, uri) }
                .onSuccess {
                    picked.value = it
                    container.splitter.reset()
                }
                .onFailure { message.value = Msg(R.string.err_load_video) }
            loadingPick.value = false
        }
    }

    fun start() {
        val v = picked.value ?: return
        container.splitter.start(v, seconds.value, quality.value)
    }

    fun retry() {
        val s = state.value
        val v = s.video ?: return
        container.splitter.start(v, s.clipSeconds, s.quality)
    }

    fun cancel() = container.splitter.cancel()

    fun reset() {
        container.splitter.reset()
        picked.value = null
    }

    fun deleteClip(clip: ClipResult) {
        viewModelScope.launch {
            container.splitter.deleteClip(clip)
            message.value = Msg(R.string.clip_deleted)
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            container.splitter.deleteAll()
            message.value = Msg(R.string.all_clips_deleted)
        }
    }

    fun share(files: List<File>, target: ShareTarget) {
        if (!container.share.shareFiles(files, target)) message.value = Msg(R.string.err_share_failed)
    }

    fun notify(m: Msg) { message.value = m }
    fun consumeMessage() { message.value = null }
}
