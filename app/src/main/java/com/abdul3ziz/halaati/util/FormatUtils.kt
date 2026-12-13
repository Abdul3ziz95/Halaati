package com.abdul3ziz.halaati.util

import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Pure JVM formatting helpers (unit-tested). Locale-aware: Arabic digits appear under the ar locale. */
object FormatUtils {

    fun formatDuration(ms: Long): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val loc = Locale.getDefault()
        return if (h > 0) String.format(loc, "%d:%02d:%02d", h, m, s)
        else String.format(loc, "%d:%02d", m, s)
    }

    fun formatSize(bytes: Long): String {
        val loc = Locale.getDefault()
        return when {
            bytes < 1024 -> String.format(loc, "%d B", bytes)
            bytes < 1024L * 1024 -> String.format(loc, "%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024 * 1024 -> String.format(loc, "%.1f MB", bytes / (1024.0 * 1024))
            else -> String.format(loc, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
        }
    }

    fun formatDate(epochMs: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(Date(epochMs))
}
