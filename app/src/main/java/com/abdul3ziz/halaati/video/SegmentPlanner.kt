package com.abdul3ziz.halaati.video

import com.abdul3ziz.halaati.data.ClipPart

/**
 * Pure segment math (unit-tested on the JVM).
 *
 * Consecutive, gap-free slices covering the whole video. A tail shorter than [MIN_TAIL_MS]
 * is folded into the previous clip so nobody gets a blink-length status - but only while the
 * merged clip stays within WhatsApp's 90 s ceiling; otherwise the tail becomes its own clip.
 */
object SegmentPlanner {

    const val MIN_TAIL_MS = 1_000L
    const val WHATSAPP_MAX_MS = 90_000L

    fun plan(durationMs: Long, segmentMs: Long): List<ClipPart> {
        require(durationMs > 0) { "durationMs must be positive" }
        require(segmentMs > 0) { "segmentMs must be positive" }
        val full = (durationMs / segmentMs).toInt()
        val tail = durationMs - full.toLong() * segmentMs
        val count = when {
            full == 0 -> 1
            tail == 0L -> full
            tail < MIN_TAIL_MS && segmentMs + tail <= WHATSAPP_MAX_MS -> full
            else -> full + 1
        }
        return List(count) { i ->
            ClipPart(
                number = i + 1,
                startMs = i.toLong() * segmentMs,
                endMs = if (i == count - 1) durationMs else (i + 1).toLong() * segmentMs,
            )
        }
    }
}
