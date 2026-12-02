package com.example.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.TranscriptSegment
import com.example.player.ScanPhase
import com.example.player.ScanProgress
import com.example.player.SentenceSegment
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranscriptFullscreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun scanSentencesBecomeSelectableRowsWithTheirOwnBounds() {
        val progress = scanProgress(
            sentences = listOf(
                SentenceSegment("Speaker", "First sentence.", 10_000L, 15_000L),
                SentenceSegment("Speaker", "Second sentence.", 15_000L, 25_000L)
            )
        )

        val rows = selectableTextRows(progress, transcriptSegments = emptyList(), durationMs = 100_000L)

        assertEquals(listOf(10_000L to 15_000L, 15_000L to 25_000L), rows.map { it.startMs to it.endMs })
        assertEquals("Gezielte Ad-Fenster", selectableTextSourceLabel(progress, emptyList()))
    }

    @Test
    fun transcriptFallbackEndsAtNextSegmentStartAndDuration() {
        val segments = listOf(
            TranscriptSegment(0L, "Host", "Intro"),
            TranscriptSegment(30L, "Host", "Middle"),
            TranscriptSegment(60L, "Host", "Outro")
        )

        val rows = selectableTextRows(null, segments, durationMs = 90_000L)

        assertEquals(listOf(0L to 30_000L, 30_000L to 60_000L, 60_000L to 90_000L), rows.map { it.startMs to it.endMs })
        assertEquals("Skript", selectableTextSourceLabel(null, segments))
    }

    @Test
    fun lastFallbackRowWithoutDurationGetsThirtySeconds() {
        val segments = listOf(TranscriptSegment(10L, "Host", "Only line"))

        val rows = selectableTextRows(null, segments, durationMs = 0L)

        assertEquals(listOf(10_000L to 40_000L), rows.map { it.startMs to it.endMs })
    }

    @Test
    fun noDataProducesNoRows() {
        assertTrue(selectableTextRows(null, emptyList(), 0L).isEmpty())
    }

    @Test
    fun tappingTwoRowsEnablesMarkingAndForwardsTheRange() {
        var marked: Pair<Long, Long>? = null
        val progress = scanProgress(
            sentences = listOf(
                SentenceSegment("Speaker", "First sentence.", 10_000L, 15_000L),
                SentenceSegment("Speaker", "Second sentence.", 15_000L, 25_000L)
            )
        )

        composeRule.setContent {
            MyApplicationTheme {
                ScanTextFullscreenDialog(
                    episodeId = "episode-1",
                    episodeTitle = "Test episode",
                    durationMs = 100_000L,
                    scanProgress = progress,
                    transcriptSegments = emptyList(),
                    manualRangeCount = 0,
                    statusMessage = null,
                    onClearStatus = {},
                    onMarkAd = { start, end -> marked = start to end },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("scan_text_mark_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("scan_text_row_0").performClick()
        composeRule.onNodeWithTag("scan_text_mark_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("scan_text_row_1").performClick()
        composeRule.onNodeWithTag("scan_text_mark_button").performClick()

        assertEquals(10_000L to 25_000L, marked)
    }

    private fun scanProgress(sentences: List<SentenceSegment>) = ScanProgress(
        episodeId = "episode-1",
        phase = ScanPhase.COMPLETE,
        completed = 2,
        total = 2,
        wordCount = 4,
        cueCount = 1,
        text = sentences.joinToString(" ") { it.text },
        sentences = sentences
    )
}
