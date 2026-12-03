package com.example.ui

import com.example.data.EpisodeEntity
import com.example.data.ManualAdRangeCodec
import com.example.player.AdSkipInterval
import com.example.player.ManualAdSkipSelection
import com.example.player.SkipRange

internal fun vozIntervals(skips: List<SkipRange>): List<AdSkipInterval> = skips.map { skip ->
    AdSkipInterval(
        id = skip.id,
        startMs = skip.startMs,
        endMs = skip.endMs,
        triggerWord = "Voz: ${skip.label}",
        resumeWord = if (skip.isAutoSkipEligible) "Hauptteil" else "—",
        confidence = skip.confidence,
        source = "Desert Ant Voz STT",
        isAutoSkipEligible = skip.isAutoSkipEligible
    )
}

/**
 * Rebuilds the skip intervals from the episode's currently persisted manual ranges, so a mark
 * added while a background scan is running survives the next progress tick.
 */
internal fun combineAdIntervals(
    episode: EpisodeEntity,
    transcriptAds: List<AdSkipInterval>,
    vozSkips: List<SkipRange>
): List<AdSkipInterval> {
    val manual = ManualAdSkipSelection.intervals(
        episode.id,
        ManualAdRangeCodec.decode(episode.manualAdRanges),
        episode.durationSeconds.coerceAtLeast(0L) * 1000L
    )
    return (manual + transcriptAds + vozIntervals(vozSkips)).distinctBy { it.id }
}
