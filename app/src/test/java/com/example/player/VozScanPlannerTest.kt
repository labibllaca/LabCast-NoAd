package com.example.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VozScanPlannerTest {
    @Test
    fun openingWindowStartsAtZero() {
        val w = VozScanPlanner.plan(3_600_000L)
        assertEquals(0L, w.first().startMs)
        assertEquals(60_000L, w.first().endMs)
    }

    @Test
    fun consecutiveWindowsOverlapByThreeSeconds() {
        val w = VozScanPlanner.plan(3_600_000L)
        assertEquals(57_000L, w[1].startMs)
        assertEquals(117_000L, w[1].endMs)
        assertEquals(w[0].endMs - 3_000L, w[1].startMs)
    }

    @Test
    fun wholeEpisodeIsCoveredEndToEnd() {
        val durationMs = 3_600_000L
        val w = VozScanPlanner.plan(durationMs)
        assertEquals(durationMs, w.last().endMs)
        assertTrue(w.all { it.startMs >= 0L && it.endMs <= durationMs })
        assertTrue(w.sumOf { it.durationMs } >= durationMs)
        assertTrue(w.count() > 12)
    }

    @Test
    fun episodeBeyondTenMinutesIsPlannedPastTheOldCap() {
        val w = VozScanPlanner.plan(3_600_000L)
        assertTrue(w.any { it.startMs >= 600_000L })
        assertTrue(w.any { it.startMs >= 3_000_000L })
    }

    @Test
    fun windowsAreClampedToShortEpisodeEnd() {
        val w = VozScanPlanner.plan(30_000L)
        assertEquals(1, w.size)
        assertEquals(0L, w.first().startMs)
        assertEquals(30_000L, w.first().endMs)
    }

    @Test
    fun zeroDurationPlansNoWindows() {
        assertTrue(VozScanPlanner.plan(0L).isEmpty())
    }
}
