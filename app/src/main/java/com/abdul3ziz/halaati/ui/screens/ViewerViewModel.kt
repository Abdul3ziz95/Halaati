package com.abdul3ziz.halaati.ui.screens

import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.core.AppContainer
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.data.SavedItem
import com.abdul3ziz.halaati.data.ShareTarget
import com.abdul3ziz.halaati.media.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Full-screen viewer for one media item.
 * [source]: "status" (SAF status, can be saved), "saved" (gallery item, can be deleted),
 * "clip" (private split output, share/play).
 */
class ViewerViewModel(
    private val container: AppContainer,
    uriString: String,
    val name: String,
    val mime: String,
    val isVideo: Boolean,
    val source: String,
) : ViewModel() {

    val uri: Uri = Uri.parse(uriString)
    val saved = MutableStateFlow<SavedItem?>(null)
    val busy = MutableStateFlow(false)
    val deleted = MutableStateFlow(false)
    val message = MutableStateFlow<Msg?>(null)
    val consent = MutableStateFlow<IntentSender?>(null)

    init {
        if (source == "status") refreshSaved()
    }

    fun refreshSaved() {
        viewModelScope.launch { saved.value = container.media.findSavedByName(name) }
    }

    fun save() {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            runCatching { container.media.saveFrom(uri, name, mime) }
                .onSuccess {
                    message.value = Msg(R.string.save_success)
                    refreshSaved()
                }
                .onFailure {
                    message.value = if (it is SecurityException) Msg(R.string.err_write_permission) else Msg(R.string.err_generic)
                }
            busy.value = false
        }
    }

    fun deleteSaved() {
        viewModelScope.launch {
            val target = if (source == "saved") SavedItem(uri, name, mime, 0, 0)
            else saved.value ?: return@launch
            when (val r = container.media.delete(target.uri)) {
                MediaRepository.DeleteOutcome.Ok -> {
                    message.value = Msg(if (source == "saved") R.string.file_deleted else R.string.saved_copy_deleted)
                    saved.value = null
                    if (source == "saved") deleted.value = true
                }
                is MediaRepository.DeleteOutcome.Consent -> consent.value = r.sender
                MediaRepository.DeleteOutcome.Failed -> message.value = Msg(R.string.err_delete_failed)
            }
        }
    }

    fun share(target: ShareTarget) {
        val ok = if (source == "clip") {
            container.share.shareFiles(listOf(File(uri.path.orEmpty())), target)
        } else {
            container.share.shareUris(listOf(uri), mime, target)
        }
        if (!ok) message.value = Msg(R.string.err_share_failed)
    }

    fun openExternal() {
        if (!container.share.open(uri, mime)) message.value = Msg(R.string.err_open_failed)
    }

    fun notify(m: Msg) { message.value = m }
    fun consumeMessage() { message.value = null }
    fun consumeConsent() { consent.value = null }
}
