package com.example.ui

import com.example.data.EpisodeEntity
import com.example.data.ManualAdRange
import com.example.data.ManualAdRangeCodec
import com.example.player.SkipRange
import org.junit.Assert.assertEquals
import org.junit.Test

class AdIntervalMergeTest {

    @Test
    fun scanTickKeepsManualRangeAddedAfterAnalysisStarted() {
        val episode = episode(
            manualRanges = listOf(ManualAdRange(10_000L, 20_000L)),
            durationSeconds = 100L
        )

        val result = combineAdIntervals(episode, transcriptAds = emptyList(), vozSkips = emptyList())

        assertEquals(listOf(10_000L to 20_000L), result.map { it.startMs to it.endMs })
    }

    @Test
    fun manualRangeBeyondDurationIsClamped() {
        val episode = episode(
            manualRanges = listOf(ManualAdRange(80_000L, 120_000L)),
            durationSeconds = 100L
        )

        val result = combineAdIntervals(episode, transcriptAds = emptyList(), vozSkips = emptyList())

        assertEquals(listOf(80_000L to 100_000L), result.map { it.startMs to it.endMs })
    }

    @Test
    fun transcriptAndVozIntervalsBothSurvive() {
        val episode = episode(manualRanges = emptyList(), durationSeconds = 100L)
        val transcriptAds = listOf(adInterval("transcript-ad", 30_000L, 40_000L))
        val vozSkips = listOf(
            SkipRange(id = "voz-ad", startMs = 50_000L, endMs = 60_000L, label = "Sponsor")
        )

        val result = combineAdIntervals(episode, transcriptAds, vozSkips)

        assertEquals(
            setOf("transcript-ad", "voz-ad"),
            result.map { it.id }.toSet()
        )
    }

    @Test
    fun duplicateIdsAppearOnce() {
        val episode = episode(
            manualRanges = listOf(ManualAdRange(10_000L, 20_000L)),
            durationSeconds = 100L
        )
        val manual = combineAdIntervals(episode, emptyList(), emptyList()).single()

        val result = combineAdIntervals(episode, listOf(manual), emptyList())

        assertEquals(1, result.size)
    }

    private fun episode(manualRanges: List<ManualAdRange>, durationSeconds: Long) = EpisodeEntity(
        id = "episode-1",
        podcastId = "podcast-1",
        podcastTitle = "Test podcast",
        podcastCoverUrl = "",
        title = "Test episode",
        description = "",
        durationSeconds = durationSeconds,
        publishDate = "2026-01-01",
        audioUrl = "https://example.invalid/audio.mp3",
        manualAdRanges = ManualAdRangeCodec.encode(manualRanges)
    )

    private fun adInterval(id: String, startMs: Long, endMs: Long) =
        com.example.player.AdSkipInterval(
            id = id,
            startMs = startMs,
            endMs = endMs,
            triggerWord = "Sponsor",
            resumeWord = "Back to topic",
            confidence = 0.9f,
            source = "Transcript"
        )
}
