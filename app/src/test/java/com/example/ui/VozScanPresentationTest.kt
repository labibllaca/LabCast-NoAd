package com.example.ui

import com.example.player.ScanPhase
import com.example.player.ScanProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VozScanPresentationTest {
    @Test
    fun hidesProgressForAnotherEpisode() {
        val progress = ScanProgress(
            episodeId = "episode-a",
            phase = ScanPhase.SCANNING,
            completed = 1,
            total = 3,
            wordCount = 12,
            cueCount = 1,
            text = "Sponsor message"
        )

        assertEquals(progress, scanProgressForEpisode(progress, "episode-a"))
        assertNull(scanProgressForEpisode(progress, "episode-b"))
        assertNull(scanProgressForEpisode(null, "episode-a"))
    }

    @Test
    fun reportsIncompleteScanOutcomeInsteadOfSuccess() {
        assertEquals("unvollständig", vozScanOutcomeLabel(ScanPhase.FAILED))
        assertEquals("abgeschlossen", vozScanOutcomeLabel(ScanPhase.COMPLETE))
    }
}
