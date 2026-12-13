package com.abdul3ziz.halaati.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.core.AppContainer
import com.abdul3ziz.halaati.data.AppSettings
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.data.ThemeMode
import com.abdul3ziz.halaati.data.VideoQuality
import com.abdul3ziz.halaati.data.WhatsAppApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
    val message = MutableStateFlow<Msg?>(null)

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { container.settings.setTheme(mode) }
    fun setSeconds(seconds: Int) = viewModelScope.launch { container.settings.setClipSeconds(seconds) }
    fun setQuality(quality: VideoQuality) = viewModelScope.launch { container.settings.setQuality(quality) }

    fun pickSaveTree(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                container.appContext.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            container.settings.setSaveTree(uri.toString())
            message.value = Msg(R.string.folder_saved)
        }
    }

    fun resetSaveTree() {
        viewModelScope.launch {
            settings.value.saveTree?.let {
                runCatching {
                    container.appContext.contentResolver.releasePersistableUriPermission(
                        Uri.parse(it), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
            }
            container.settings.setSaveTree(null)
            message.value = Msg(R.string.folder_removed)
        }
    }

    fun pickStatusTree(app: WhatsAppApp, uri: Uri) {
        viewModelScope.launch {
            container.statuses.onTreePicked(app, uri)
            message.value = Msg(R.string.folder_saved)
        }
    }

    fun removeStatusTree(app: WhatsAppApp) {
        viewModelScope.launch {
            container.statuses.removeTree(app)
            message.value = Msg(R.string.folder_removed)
        }
    }

    fun consumeMessage() { message.value = null }
}
