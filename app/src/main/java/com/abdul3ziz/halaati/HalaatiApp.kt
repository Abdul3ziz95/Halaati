package com.abdul3ziz.halaati

import android.app.Application
import com.abdul3ziz.halaati.core.AppContainer
import com.abdul3ziz.halaati.video.ExportNotifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HalaatiApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ExportNotifications.createChannel(this)
        // Remove half-written temp jobs left behind if the process was killed mid-export.
        container.appScope.launch {
            withContext(Dispatchers.IO) { container.splitter.cleanupOldJobs() }
        }
    }
}
