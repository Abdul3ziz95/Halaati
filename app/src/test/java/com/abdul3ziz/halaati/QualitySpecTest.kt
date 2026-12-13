package com.abdul3ziz.halaati

import com.abdul3ziz.halaati.data.VideoQuality
import com.abdul3ziz.halaati.video.QualitySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QualitySpecTest {

    @Test
    fun originalKeepsSourceBitrateAndResolution() {
        val spec = QualitySpec.forVideo(VideoQuality.ORIGINAL, 12_000_000, 1920, 1080)
        assertEquals(12_000_000, spec.bitrate)
        assertNull(spec.shortSide)
    }

    @Test
    fun highDownscales4kAndCapsBitrate() {
        val spec = QualitySpec.forVideo(VideoQuality.HIGH, 40_000_000, 3840, 2160)
        assertEquals(8_000_000, spec.bitrate)
        assertEquals(1080, spec.shortSide)
    }

    @Test
    fun neverUpscalesSmallSource() {
        val spec = QualitySpec.forVideo(VideoQuality.HIGH, 2_000_000, 640, 480)
        assertNull(spec.shortSide)
        assertEquals(2_000_000, spec.bitrate)
    }

    @Test
    fun bitrateFloorApplied() {
        val spec = QualitySpec.forVideo(VideoQuality.LOW, 100_000, 640, 480)
        assertEquals(500_000, spec.bitrate)
    }

    @Test
    fun unknownBitrateFallsBack() {
        val spec = QualitySpec.forVideo(VideoQuality.ORIGINAL, 0, 1920, 1080)
        assertEquals(8_000_000, spec.bitrate)
    }

    @Test
    fun portraitUsesShortSide() {
        val spec = QualitySpec.forVideo(VideoQuality.MEDIUM, 10_000_000, 1080, 1920)
        assertEquals(720, spec.shortSide)
        assertEquals(3_500_000, spec.bitrate)
    }
}
