package com.abdul3ziz.halaati.video

import com.abdul3ziz.halaati.data.VideoQuality

/** Encoder target for one quality preset. [shortSide] = null means "keep the source resolution". */
data class EncoderSpec(val bitrate: Int, val shortSide: Int?)

object QualitySpec {

    /** Never upscales: a 480p source stays 480p even on High. Bitrate never exceeds the source. */
    fun forVideo(quality: VideoQuality, sourceBitrate: Int, width: Int, height: Int): EncoderSpec {
        val srcBitrate = if (sourceBitrate > 0) sourceBitrate else 8_000_000
        val srcShort = minOf(width, height)
        fun capped(side: Int, bitrate: Int): EncoderSpec = EncoderSpec(
            bitrate = minOf(srcBitrate, bitrate).coerceAtLeast(500_000),
            shortSide = if (srcShort > side) side else null,
        )
        return when (quality) {
            VideoQuality.ORIGINAL -> EncoderSpec(srcBitrate, null)
            VideoQuality.HIGH -> capped(1080, 8_000_000)
            VideoQuality.MEDIUM -> capped(720, 3_500_000)
            VideoQuality.LOW -> capped(480, 1_500_000)
        }
    }
}
