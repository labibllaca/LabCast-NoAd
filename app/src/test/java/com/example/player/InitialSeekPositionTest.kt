package com.example.player

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialSeekPositionTest {

    @Test
    fun pendingSeekWinsOverInitialStart() {
        assertEquals(
            90_000L,
            resolveInitialSeekPosition(
                pendingSeekMs = 90_000L,
                fallbackStartMs = 28_000L,
                durationMs = 600_000L
            )
        )
    }

    @Test
    fun fallsBackToInitialStartWhenNoSeekWasQueued() {
        assertEquals(
            28_000L,
            resolveInitialSeekPosition(
                pendingSeekMs = null,
                fallbackStartMs = 28_000L,
                durationMs = 600_000L
            )
        )
    }

    @Test
    fun clampsQueuedSeekToKnownDuration() {
        assertEquals(
            600_000L,
            resolveInitialSeekPosition(
                pendingSeekMs = 900_000L,
                fallbackStartMs = 0L,
                durationMs = 600_000L
            )
        )
    }

    @Test
    fun keepsQueuedSeekWhenDurationIsUnknown() {
        assertEquals(
            90_000L,
            resolveInitialSeekPosition(
                pendingSeekMs = 90_000L,
                fallbackStartMs = 0L,
                durationMs = -1L
            )
        )
    }

    @Test
    fun queuedZeroSeekOverridesNonZeroInitialStart() {
        assertEquals(
            0L,
            resolveInitialSeekPosition(
                pendingSeekMs = 0L,
                fallbackStartMs = 28_000L,
                durationMs = 600_000L
            )
        )
    }
}
