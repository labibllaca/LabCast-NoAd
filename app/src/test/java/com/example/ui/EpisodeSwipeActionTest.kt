package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeSwipeActionTest {

    @Test
    fun horizontalLeftBeyondThresholdIsNext() {
        assertEquals(
            EpisodeSwipeAction.NEXT,
            episodeSwipeAction(totalDx = -200f, totalDy = 20f, swipeThresholdPx = 100f, collapseThresholdPx = 40f)
        )
    }

    @Test
    fun horizontalRightBeyondThresholdIsPrevious() {
        assertEquals(
            EpisodeSwipeAction.PREVIOUS,
            episodeSwipeAction(totalDx = 200f, totalDy = 20f, swipeThresholdPx = 100f, collapseThresholdPx = 40f)
        )
    }

    @Test
    fun downwardVerticalBeyondCollapseIsCollapse() {
        assertEquals(
            EpisodeSwipeAction.COLLAPSE,
            episodeSwipeAction(totalDx = 20f, totalDy = 200f, swipeThresholdPx = 100f, collapseThresholdPx = 40f)
        )
    }

    @Test
    fun shortOrDiagonalDragDoesNothing() {
        assertEquals(
            EpisodeSwipeAction.NONE,
            episodeSwipeAction(totalDx = 10f, totalDy = 10f, swipeThresholdPx = 100f, collapseThresholdPx = 40f)
        )
        assertEquals(
            EpisodeSwipeAction.NONE,
            episodeSwipeAction(totalDx = 150f, totalDy = 140f, swipeThresholdPx = 100f, collapseThresholdPx = 40f)
        )
    }
}
