package com.example.ui

import com.example.player.ScanProgress
import com.example.player.ScanPhase

internal fun scanProgressForEpisode(progress: ScanProgress?, episodeId: String): ScanProgress? =
    progress?.takeIf { it.episodeId == episodeId }

internal fun vozScanOutcomeLabel(phase: ScanPhase?): String = when (phase) {
    ScanPhase.COMPLETE -> "abgeschlossen"
    ScanPhase.NO_WINDOWS -> "ohne ausgewählte Werbefenster"
    ScanPhase.NO_AUDIO -> "ohne verfügbares Audio"
    ScanPhase.FAILED -> "unvollständig"
    ScanPhase.CANCELLED -> "abgebrochen"
    else -> "nicht abgeschlossen"
}
