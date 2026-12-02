package com.example.ui

import com.example.data.EpisodeEntity

internal fun nextEpisodeTarget(
    current: EpisodeEntity,
    allEpisodes: List<EpisodeEntity>,
    queue: List<EpisodeEntity>
): EpisodeEntity? {
    queue.firstOrNull()?.let { return it }
    return allEpisodes
        .filter { it.podcastId == current.podcastId && it.id != current.id && !it.isCompleted }
        .firstOrNull()
        ?: allEpisodes.firstOrNull { it.id != current.id && !it.isCompleted }
}

internal fun previousEpisodeTarget(
    current: EpisodeEntity,
    allEpisodes: List<EpisodeEntity>
): EpisodeEntity? {
    val sameShow = allEpisodes.filter { it.podcastId == current.podcastId }
    val currentIndex = sameShow.indexOfFirst { it.id == current.id }
    return if (currentIndex >= 0) sameShow.getOrNull(currentIndex + 1) else null
}
