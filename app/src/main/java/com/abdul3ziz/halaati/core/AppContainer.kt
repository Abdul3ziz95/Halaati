package com.abdul3ziz.halaati.core

import android.content.Context
import com.abdul3ziz.halaati.data.SettingsRepository
import com.abdul3ziz.halaati.media.MediaRepository
import com.abdul3ziz.halaati.media.StatusRepository
import com.abdul3ziz.halaati.media.Thumbnails
import com.abdul3ziz.halaati.share.ShareHelper
import com.abdul3ziz.halaati.video.SplitEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Simple manual dependency container - one instance per process, no framework needed. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsRepository(appContext)
    val thumbnails = Thumbnails(appContext)
    val media = MediaRepository(appContext, settings)
    val statuses = StatusRepository(appContext, settings)
    val share = ShareHelper(appContext)
    val splitter = SplitEngine(appContext, media)
}
