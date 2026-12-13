package com.abdul3ziz.halaati

import com.abdul3ziz.halaati.video.SegmentPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentPlannerTest {

    @Test
    fun exactMultiple() {
        val parts = SegmentPlanner.plan(90_000, 30_000)
        assertEquals(3, parts.size)
        assertEquals(listOf(0L, 30_000L, 60_000L), parts.map { it.startMs })
        assertEquals(listOf(30_000L, 60_000L, 90_000L), parts.map { it.endMs })
        assertEquals(listOf(1, 2, 3), parts.map { it.number })
    }

    @Test
    fun remainderBecomesOwnPart() {
        val parts = SegmentPlanner.plan(65_000, 30_000)
        assertEquals(3, parts.size)
        assertEquals(60_000L, parts[2].startMs)
        assertEquals(65_000L, parts[2].endMs)
    }

    @Test
    fun tinyTailMergedIntoLastPart() {
        val parts = SegmentPlanner.plan(60_500, 30_000)
        assertEquals(2, parts.size)
        assertEquals(30_000L, parts[1].startMs)
        assertEquals(60_500L, parts[1].endMs)
    }

    @Test
    fun tinyTailNotMergedBeyondWhatsAppCeiling() {
        val parts = SegmentPlanner.plan(180_500, 90_000)
        assertEquals(3, parts.size)
        assertEquals(180_000L, parts[2].startMs)
        assertEquals(180_500L, parts[2].endMs)
    }

    @Test
    fun videoShorterThanSegment() {
        val parts = SegmentPlanner.plan(10_000, 30_000)
        assertEquals(1, parts.size)
        assertEquals(0L, parts[0].startMs)
        assertEquals(10_000L, parts[0].endMs)
    }

    @Test
    fun oneMillisecond() {
        val parts = SegmentPlanner.plan(1, 30_000)
        assertEquals(1, parts.size)
        assertEquals(1L, parts[0].endMs)
    }

    @Test
    fun coverageInvariantsAcrossGrid() {
        val segments = listOf(15_000L, 30_000L, 45_000L, 60_000L, 90_000L)
        val durations = longArrayOf(1, 999, 1000, 15_001, 29_999, 30_000, 30_001, 59_500, 90_000, 90_999, 123_456, 600_000, 3_600_000)
        for (segment in segments) {
            for (duration in durations) {
                val parts = SegmentPlanner.plan(duration, segment)
                assertTrue(parts.isNotEmpty())
                assertEquals(0L, parts.first().startMs)
                assertEquals(duration, parts.last().endMs)
                parts.forEachIndexed { i, p ->
                    assertEquals(i + 1, p.number)
                    assertTrue(p.endMs > p.startMs)
                    if (i > 0) assertEquals(parts[i - 1].endMs, p.startMs)
                }
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroDurationRejected() {
        SegmentPlanner.plan(0, 30_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroSegmentRejected() {
        SegmentPlanner.plan(30_000, 0)
    }
}
