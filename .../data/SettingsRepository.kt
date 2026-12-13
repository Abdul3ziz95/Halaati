package com.abdul3ziz.halaati.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "halaati_settings")

/** All persisted user preferences. Survives restarts; no account, no cloud. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val CLIP_SECONDS = intPreferencesKey("clip_seconds")
        val QUALITY = stringPreferencesKey("quality")
        val STATUS_TREE_WA = stringPreferencesKey("status_tree_wa")
        val STATUS_TREE_WAB = stringPreferencesKey("status_tree_wab")
        val SAVE_TREE = stringPreferencesKey("save_tree")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .map { p ->
            AppSettings(
                theme = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
                clipSeconds = p[Keys.CLIP_SECONDS]?.takeIf { it in listOf(15, 30, 45, 60, 90) } ?: 30,
                quality = runCatching { VideoQuality.valueOf(p[Keys.QUALITY] ?: "") }.getOrDefault(VideoQuality.ORIGINAL),
                statusTreeWa = p[Keys.STATUS_TREE_WA],
                statusTreeWab = p[Keys.STATUS_TREE_WAB],
                saveTree = p[Keys.SAVE_TREE],
            )
        }
        .catch { e -> if (e is IOException) emit(AppSettings()) else throw e }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setTheme(mode: ThemeMode) = put { it[Keys.THEME] = mode.name }
    suspend fun setClipSeconds(seconds: Int) = put { it[Keys.CLIP_SECONDS] = seconds }
    suspend fun setQuality(quality: VideoQuality) = put { it[Keys.QUALITY] = quality.name }
    suspend fun setSaveTree(uri: String?) = put { if (uri == null) it.remove(Keys.SAVE_TREE) else it[Keys.SAVE_TREE] = uri }
    suspend fun setStatusTree(app: WhatsAppApp, uri: String?) = put {
        val key = if (app == WhatsAppApp.PERSONAL) Keys.STATUS_TREE_WA else Keys.STATUS_TREE_WAB
        if (uri == null) it.remove(key) else it[key] = uri
    }

    private suspend fun put(block: (MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
