package com.abdul3ziz.halaati.video

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.abdul3ziz.halaati.HalaatiApp
import com.abdul3ziz.halaati.MainActivity
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.SplitPhase
import com.abdul3ziz.halaati.data.SplitState
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps the process at foreground priority while [SplitEngine] works and shows a progress
 * notification with a Cancel action. The cut itself lives in the engine, so even if a device
 * refuses the foreground service the export still finishes while the app is open.
 */
class ExportService : Service() {

    companion object {
        const val ACTION_CANCEL = "com.abdul3ziz.halaati.CANCEL_EXPORT"
    }

    private val scope = MainScope()
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotifAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = (application as HalaatiApp).container.splitter
        if (intent?.action == ACTION_CANCEL) {
            engine.cancel()
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            ServiceCompat.startForeground(
                this, ExportNotifications.ID_PROGRESS,
                ExportNotifications.progress(this, engine.state.value),
                when {
                    Build.VERSION.SDK_INT >= 35 -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
                    Build.VERSION.SDK_INT >= 29 -> ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    else -> 0
                },
            )
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (wakeLock == null) {
            wakeLock = runCatching {
                getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Halaati:export")
                    .apply { acquire(60 * 60 * 1000L) }
            }.getOrNull()
        }
        scope.launch {
            engine.state.collect { s ->
                if (s.phase == SplitPhase.RUNNING) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastNotifAt > 500) {
                        lastNotifAt = now
                        ExportNotifications.notifyProgress(this@ExportService, s)
                    }
                } else {
                    ServiceCompat.stopForeground(this@ExportService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        super.onDestroy()
    }
}

object ExportNotifications {
    const val CHANNEL = "halaati_export"
    const val ID_PROGRESS = 1
    const val ID_DONE = 2

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL, context.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_LOW,
        ).apply { description = context.getString(R.string.notif_channel_desc) }
        manager.createNotificationChannel(channel)
    }

    private fun contentIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun progress(context: Context, state: SplitState): Notification {
        val pct = (state.progress * 100).toInt().coerceIn(0, 100)
        val cancel = PendingIntent.getService(
            context, 1,
            Intent(context, ExportService::class.java).setAction(ExportService.ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_cut)
            .setContentTitle(context.getString(R.string.notif_progress_title))
            .setContentText(context.getString(R.string.notif_progress_text, pct))
            .setProgress(100, pct, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent(context))
            .addAction(0, context.getString(R.string.notif_action_cancel), cancel)
            .build()
    }

    fun notifyProgress(context: Context, state: SplitState) {
        runCatching { NotificationManagerCompat.from(context).notify(ID_PROGRESS, progress(context, state)) }
    }

    fun done(context: Context, count: Int) {
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle(context.getString(R.string.notif_done_title))
            .setContentText(context.getString(R.string.notif_done_text, count))
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ID_DONE, notification) }
    }

    fun failed(context: Context) {
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(context.getString(R.string.notif_failed_title))
            .setContentText(context.getString(R.string.notif_failed_text))
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ID_DONE, notification) }
    }

    fun cancelProgress(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(ID_PROGRESS) }
    }
}
