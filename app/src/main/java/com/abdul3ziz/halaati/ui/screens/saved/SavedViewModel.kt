package com.abdul3ziz.halaati.ui.screens.saved

import android.content.IntentSender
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

enum class SavedFilter { ALL, IMAGES, VIDEOS }

class SavedViewModel(private val container: AppContainer) : ViewModel() {

    val items = MutableStateFlow<List<SavedItem>>(emptyList())
    val loading = MutableStateFlow(false)
    val filter = MutableStateFlow(SavedFilter.ALL)
    val message = MutableStateFlow<Msg?>(null)
    val consent = MutableStateFlow<IntentSender?>(null)
    private var pendingDelete: SavedItem? = null

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            items.value = container.media.listSaved()
            loading.value = false
        }
    }

    fun setFilter(f: SavedFilter) { filter.value = f }

    fun delete(item: SavedItem) {
        viewModelScope.launch {
            pendingDelete = item
            when (val r = container.media.delete(item.uri)) {
                MediaRepository.DeleteOutcome.Ok -> {
                    message.value = Msg(R.string.file_deleted)
                    refresh()
                }
                is MediaRepository.DeleteOutcome.Consent -> consent.value = r.sender
                MediaRepository.DeleteOutcome.Failed -> message.value = Msg(R.string.err_delete_failed)
            }
        }
    }

    fun retryDeleteAfterConsent() {
        val item = pendingDelete ?: return
        viewModelScope.launch {
            if (container.media.delete(item.uri) is MediaRepository.DeleteOutcome.Ok) {
                message.value = Msg(R.string.file_deleted)
                refresh()
            } else {
                message.value = Msg(R.string.err_delete_failed)
            }
        }
    }

    fun share(item: SavedItem, target: ShareTarget) {
        if (!container.share.shareUris(listOf(item.uri), item.mime, target)) {
            message.value = Msg(R.string.err_share_failed)
        }
    }

    fun open(item: SavedItem) {
        if (!container.share.open(item.uri, item.mime)) message.value = Msg(R.string.err_open_failed)
    }

    fun openFolder() {
        if (!container.share.openFolder(container.media.openFolderIntent())) {
            message.value = Msg(R.string.clips_dir_open_failed)
        }
    }

    fun consumeMessage() { message.value = null }
    fun consumeConsent() { consent.value = null }
}
