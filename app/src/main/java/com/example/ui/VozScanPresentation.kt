package com.example.ui

import com.example.player.ScanProgress

internal fun scanProgressForEpisode(progress: ScanProgress?, episodeId: String): ScanProgress? =
    progress?.takeIf { it.episodeId == episodeId }
