package com.abdul3ziz.halaati

import com.abdul3ziz.halaati.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class FormatUtilsTest {

    @Before
    fun pinLocale() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun durations() {
        assertEquals("0:00", FormatUtils.formatDuration(0))
        assertEquals("0:30", FormatUtils.formatDuration(30_000))
        assertEquals("1:05", FormatUtils.formatDuration(65_000))
        assertEquals("1:00:00", FormatUtils.formatDuration(3_600_000))
    }

    @Test
    fun sizes() {
        assertEquals("512 B", FormatUtils.formatSize(512))
        assertEquals("1.5 KB", FormatUtils.formatSize(1536))
        assertEquals("2.0 MB", FormatUtils.formatSize(2L * 1024 * 1024))
        assertEquals("1.00 GB", FormatUtils.formatSize(1024L * 1024 * 1024))
    }
}
