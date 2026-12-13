package com.abdul3ziz.halaati.ui.screens.status

import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.core.AppContainer
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.data.ShareTarget
import com.abdul3ziz.halaati.data.StatusItem
import com.abdul3ziz.halaati.data.WhatsAppApp
import com.abdul3ziz.halaati.media.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class StatusViewModel(private val container: AppContainer, private val videos: Boolean) : ViewModel() {

    val items = MutableStateFlow<List<StatusItem>>(emptyList())
    val configured = MutableStateFlow<List<WhatsAppApp>>(emptyList())
    val savedNames = MutableStateFlow<Set<String>>(emptySet())
    val loading = MutableStateFlow(false)
    val filter = MutableStateFlow<WhatsAppApp?>(null)
    val message = MutableStateFlow<Msg?>(null)
    val consent = MutableStateFlow<IntentSender?>(null)
    private var pendingDeleteName: String? = null

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            configured.value = container.statuses.configuredApps()
            items.value = container.statuses.list().filter { it.isVideo == videos }
            savedNames.value = container.media.savedNames()
            loading.value = false
        }
    }

    fun setFilter(app: WhatsAppApp?) { filter.value = app }

    fun onTreePicked(app: WhatsAppApp, uri: Uri) {
        viewModelScope.launch {
            container.statuses.onTreePicked(app, uri)
            message.value = Msg(R.string.folder_saved)
            refresh()
        }
    }

    fun save(item: StatusItem) {
        viewModelScope.launch {
            runCatching { container.media.saveFrom(item.uri, item.name, item.mime) }
                .onSuccess {
                    savedNames.value = savedNames.value + item.name
                    message.value = Msg(R.string.save_success)
                }
                .onFailure {
                    message.value = if (it is SecurityException) Msg(R.string.err_write_permission) else Msg(R.string.err_generic)
                }
        }
    }

    fun deleteSaved(item: StatusItem) {
        viewModelScope.launch {
            val saved = container.media.findSavedByName(item.name) ?: return@launch
            pendingDeleteName = item.name
            when (val r = container.media.delete(saved.uri)) {
                MediaRepository.DeleteOutcome.Ok -> {
                    savedNames.value = savedNames.value - item.name
                    message.value = Msg(R.string.saved_copy_deleted)
                }
                is MediaRepository.DeleteOutcome.Consent -> consent.value = r.sender
                MediaRepository.DeleteOutcome.Failed -> message.value = Msg(R.string.err_delete_failed)
            }
        }
    }

    fun retryDeleteAfterConsent() {
        val name = pendingDeleteName ?: return
        viewModelScope.launch {
            val saved = container.media.findSavedByName(name) ?: return@launch
            if (container.media.delete(saved.uri) is MediaRepository.DeleteOutcome.Ok) {
                savedNames.value = savedNames.value - name
                message.value = Msg(R.string.saved_copy_deleted)
            } else {
                message.value = Msg(R.string.err_delete_failed)
            }
        }
    }

    fun share(item: StatusItem, target: ShareTarget) {
        if (!container.share.shareUris(listOf(item.uri), item.mime, target)) {
            message.value = Msg(R.string.err_share_failed)
        }
    }

    fun openWhatsApp() {
        if (!container.share.launchApp(WhatsAppApp.PERSONAL.pkg) && !container.share.launchApp(WhatsAppApp.BUSINESS.pkg)) {
            message.value = Msg(R.string.err_open_failed)
        }
    }

    fun consumeMessage() { message.value = null }
    fun consumeConsent() { consent.value = null }
}
