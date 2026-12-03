package com.example.player

/** A bounded slice of episode audio to transcribe, in milliseconds from the start. */
data class ScanWindow(val startMs: Long, val endMs: Long) {
    val durationMs: Long get() = endMs - startMs
}

/**
 * Splits the whole episode into overlapping windows. The scan used to stop
 * after the first twelve windows (about ten minutes), which left the rest of
 * the episode untranscribed; every window of the episode is planned now.
 */
object VozScanPlanner {
    const val WINDOW_MS: Long = 60_000L
    const val OVERLAP_MS: Long = 3_000L

    fun plan(durationMs: Long): List<ScanWindow> {
        if (durationMs <= 0L) return emptyList()
        return split(0L..durationMs)
    }

    private fun split(range: LongRange): List<ScanWindow> {
        val step = WINDOW_MS - OVERLAP_MS
        val windows = mutableListOf<ScanWindow>()
        var start = range.first
        while (start < range.last) {
            val end = minOf(start + WINDOW_MS, range.last)
            windows.add(ScanWindow(start, end))
            if (end == range.last) break
            start += step
        }
        return windows
    }
}
