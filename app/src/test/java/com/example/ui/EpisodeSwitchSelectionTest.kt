package com.example.ui

import com.example.data.EpisodeEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeSwitchSelectionTest {

    @Test
    fun queueEntryWinsOverSameShowFallback() {
        val current = episode("current", publishTimestamp = 300L)
        val queued = episode("queued", publishTimestamp = 50L)
        val newer = episode("newer", publishTimestamp = 400L)

        val target = nextEpisodeTarget(current, listOf(newer, current), listOf(queued))

        assertEquals("queued", target?.id)
    }

    @Test
    fun nextFallsBackToSameShowUnfinishedEpisode() {
        val current = episode("current", publishTimestamp = 100L)
        val completedNewest = episode("completed", publishTimestamp = 300L, isCompleted = true)
        val unfinishedMiddle = episode("middle", publishTimestamp = 200L)
        val otherShow = episode("other", publishTimestamp = 400L, podcastId = "podcast-2")

        val target = nextEpisodeTarget(
            current,
            listOf(otherShow, completedNewest, unfinishedMiddle, current),
            emptyList()
        )

        assertEquals("middle", target?.id)
    }

    @Test
    fun previousPicksOlderSameShowEpisode() {
        val newest = episode("newest", publishTimestamp = 300L)
        val middle = episode("middle", publishTimestamp = 200L)
        val oldest = episode("oldest", publishTimestamp = 100L)

        val target = previousEpisodeTarget(middle, listOf(newest, middle, oldest))

        assertEquals("oldest", target?.id)
    }

    @Test
    fun previousWithoutOlderSameShowEpisodeHasNoTarget() {
        val newest = episode("newest", publishTimestamp = 300L)
        val oldest = episode("oldest", publishTimestamp = 100L)

        assertNull(previousEpisodeTarget(oldest, listOf(newest, oldest)))
    }

    @Test
    fun nextWithoutQueueOrUnfinishedEpisodeHasNoTarget() {
        val current = episode("current", publishTimestamp = 300L)
        val completed = episode("completed", publishTimestamp = 200L, isCompleted = true)

        assertNull(nextEpisodeTarget(current, listOf(current, completed), emptyList()))
    }

    private fun episode(
        id: String,
        publishTimestamp: Long,
        podcastId: String = "podcast-1",
        isCompleted: Boolean = false
    ) = EpisodeEntity(
        id = id,
        podcastId = podcastId,
        podcastTitle = "Test podcast",
        podcastCoverUrl = "",
        title = "Episode $id",
        description = "",
        durationSeconds = 100L,
        publishDate = "2026-01-01",
        audioUrl = "https://example.invalid/$id.mp3",
        isCompleted = isCompleted,
        publishTimestamp = publishTimestamp
    )
}
