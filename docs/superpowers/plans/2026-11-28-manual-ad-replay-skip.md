# Manual Ad Replay Skip Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ensure persisted manual ad marks are skipped on replay whenever Auto-Skip is enabled, from the beginning or a saved position.

**Architecture:** Resolve the current episode from Room at the start of `PodcastViewModel.playEpisode`, falling back to the supplied object only if the row is missing. Keep the existing manual interval creation and switch-gated `AutoSkipSelection` playback path.

**Tech Stack:** Kotlin, Android ViewModel, Room, kotlinx.coroutines, JUnit/Robolectric.

**Spec:** `docs/superpowers/specs/2026-11-28-manual-ad-replay-skip-design.md`

## Global Constraints

- Keep the existing Room persistence, `ManualAdSkipSelection`, and `AutoSkipSelection` behavior.
- No new dependencies or database schema changes.
- Preserve current playback-position and manual-mark editing behavior.
- Do not run UI/device tests.

## Review Focus

- A stale episode object must use the Room-saved manual range at the saved playhead: test `playEpisodeUsesRoomSavedManualRangeWhenPassedSnapshotIsStale`.
- The recovered range must remain selectable at positions inside it: the same test asserts `ManualAdSkipSelection.activeAt` returns the saved range; existing selector tests cover interval boundaries and eligibility.

---

### Task 1: Load authoritative episode state before playback

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastViewModel.kt:1315-1411`
- Test: `app/src/test/java/com/example/ui/ManualAdRangeViewModelEditTest.kt`

**Interfaces:**
- Consumes: `PodcastRepository.getEpisodeById(id: String): EpisodeEntity?`, `ManualAdSkipSelection.intervals(...)`, and the existing switch-gated playback detector.
- Produces: no new public API; `playEpisode` uses the Room row for the requested episode ID, falling back to its argument if absent.

- [x] **Step 1: Write the failing playback regression tests**

Add these tests to `ManualAdRangeViewModelEditTest`, using its Room fixture and Robolectric setup:

```kotlin
@Test
fun playEpisodeUsesRoomSavedManualRangeWhenPassedSnapshotIsStale() = runTest {
    val range = ManualAdRange(10_000L, 25_000L)
    val saved = insertEpisode("episode-stale-playback", range)
    dao.updatePlaybackProgress(saved.id, 15_000L, false)
    val stale = saved.copy(manualAdRanges = "", playbackPositionMs = 15_000L)

    viewModel.setOfflineMode(true)
    viewModel.playEpisode(stale)
    dispatcher.scheduler.runCurrent()

    assertEquals(15_000L, viewModel.playbackPositionMs.value)
    assertEquals(saved.manualAdRanges, viewModel.currentPlayingEpisode.value?.manualAdRanges)
    val current = viewModel.currentPlayingEpisode.value!!
    val activeManualRange = ManualAdSkipSelection.activeAt(
        current.id,
        ManualAdRangeCodec.decode(current.manualAdRanges),
        current.durationSeconds * 1000L,
        positionMs = 15_000L
    )
    assertEquals(10_000L, activeManualRange?.startMs)
    assertEquals(25_000L, activeManualRange?.endMs)
}
```


- [x] **Step 2: Run the focused tests and verify the stale-row regression fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home PATH=/opt/homebrew/opt/openjdk@21/bin:$PATH sh gradlew :app:testDebugUnitTest --tests com.example.ui.ManualAdRangeViewModelEditTest --rerun-tasks --no-build-cache`

Expected: the manual-range assertion fails because playback uses the supplied episode's empty `manualAdRanges`.

- [x] **Step 3: Reload the episode in `PodcastViewModel.playEpisode`**

Before updating last-played metadata or preparing playback state, set `currentEp` to `repository.getEpisodeById(episode.id) ?: episode`. Keep the rest of the setup and the existing `ManualAdSkipSelection` / `AutoSkipSelection` flow unchanged.

- [x] **Step 4: Run the focused tests and verify they pass**

Run the focused command from Step 2.

Expected: the playback regression test and existing manual-range ViewModel tests pass.

- [x] **Step 5: Run the full JVM unit suite and build the debug APK**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home PATH=/opt/homebrew/opt/openjdk@21/bin:$PATH sh gradlew :app:testDebugUnitTest --rerun-tasks --no-build-cache :app:assembleDebug`

Expected: fresh full unit suite passes and `assembleDebug` succeeds. Do not install the APK or run UI/device tests as part of this task.
