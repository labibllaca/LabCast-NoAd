package com.example.ui

import kotlin.math.abs

internal enum class EpisodeSwipeAction { NONE, NEXT, PREVIOUS, COLLAPSE }

internal fun episodeSwipeAction(
    totalDx: Float,
    totalDy: Float,
    swipeThresholdPx: Float,
    collapseThresholdPx: Float
): EpisodeSwipeAction {
    val absDx = abs(totalDx)
    val absDy = abs(totalDy)
    return when {
        absDx > absDy * 1.2f && absDx > swipeThresholdPx ->
            if (totalDx < 0f) EpisodeSwipeAction.NEXT else EpisodeSwipeAction.PREVIOUS
        absDy > absDx * 1.2f && totalDy > collapseThresholdPx -> EpisodeSwipeAction.COLLAPSE
        else -> EpisodeSwipeAction.NONE
    }
}
