# Player Episode Switching + Fullscreen Selectable Ad Text — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add swipe/button episode switching to the full player, enlarge the transcript sheet, and let listeners mark ad ranges by tapping sentences in a fullscreen, scrollable ad-window text.

**Architecture:** ViewModel gains a player-status channel, manual-range creation from timestamps, and next/previous episode selection. A new pure merge helper keeps persisted manual ranges alive during Voz scan ticks. UI work splits into a new fullscreen dialog file, a restructured existing transcript sheet, and player controls; all persistence reuses `PodcastRepository`/`ManualAdRangeCodec`.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), Room, StateFlow, JUnit4 + Robolectric + Compose UI test, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-02-player-episode-switch-transcript-fullscreen-design.md`

## Global Constraints

- JDK 21: `export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home; export PATH="$JAVA_HOME/bin:$PATH"`.
- Unit tests only; do not run device/UI tests or install unless the user asks.
- UI copy stays German where the sheet already is German; do not translate existing strings.
- Bump `versionCode`/`versionName` once, in the final task (to 39 / `1.6.4`).
- `VozScanController` must not change.
- Existing behaviour preserved: row tap seeks and closes sheet, per-segment Mark Ad, Ads Only filter, search, AI suggestions, RSS refresh.

## Review Focus

- Marking an ad while the Voz scan is still running must survive the next scan progress tick.
- Marking from text while the playing episode auto-advances must not write a range to the wrong episode.
- Unknown/zero episode duration must not silently claim a saved range.
- Rapid double swipe/press must not consume two Up-Next queue entries.
- Fullscreen fallback rows (transcript segments without scan sentences) must still produce a valid end time.

---

### Task 1: Repository reports whether a manual range was stored

**Files:**
- Modify: `app/src/main/java/com/example/data/PodcastRepository.kt:50-61`
- Test: `app/src/test/java/com/example/data/ManualAdRangeRepositoryTest.kt`

**Interfaces:**
- Produces: `suspend fun addManualAdRange(episodeId: String, range: ManualAdRange): Boolean` — true only when a new range was persisted.

- [ ] **Step 1: Write the failing test additions**

In `ManualAdRangeRepositoryTest`, extend `savesClampedRangesAndDeduplicatesExactDuplicates` and `ignoresUnknownEpisodeAndEmptyRange` with return-value assertions:

```kotlin
assertTrue(repository.addManualAdRange(episode.id, ManualAdRange(80_000L, 120_000L)))
assertFalse(repository.addManualAdRange(episode.id, ManualAdRange(80_000L, 120_000L)))
assertFalse(repository.addManualAdRange(episode.id, ManualAdRange(100_000L, 120_000L)))
assertFalse(repository.addManualAdRange("missing", ManualAdRange(10_000L, 20_000L)))
```

Import `org.junit.Assert.assertTrue` / `assertFalse`.

- [ ] **Step 2: Run test to verify it fails**

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home; export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :app:testDebugUnitTest --tests "com.example.data.ManualAdRangeRepositoryTest" --rerun-tasks --no-build-cache
```

Expected: compile error / FAIL — `addManualAdRange` returns `Unit`, assertions on `Unit` fail.

- [ ] **Step 3: Implement the Boolean result**

Change the signature and return `false` for missing episode, `null` clamp, and existing range; `true` after `updateManualAdRanges`.

- [ ] **Step 4: Update the one production caller**

`PodcastViewModel.finishManualAdMark` currently assumes success. Keep the existing success copy only when the call returns true; otherwise set `_sponsorSkipEvent.value = "Ad range was not saved: invalid or already marked."`. This keeps behaviour honest without new UI.

- [ ] **Step 5: Run the repository test**

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/data/PodcastRepository.kt app/src/main/java/com/example/ui/PodcastViewModel.kt app/src/test/java/com/example/data/ManualAdRangeRepositoryTest.kt
git commit -m "fix: report whether manual ad ranges persist"
```

---

### Task 2: Keep manual ranges alive during Voz scan ticks

**Files:**
- Create: `app/src/main/java/com/example/ui/AdIntervalMerge.kt`
- Modify: `app/src/main/java/com/example/ui/PodcastViewModel.kt:1295-1308,1481-1485,1495-1514,1547-1549`
- Test: `app/src/test/java/com/example/ui/AdIntervalMergeTest.kt`

**Interfaces:**
- Produces:
  - `internal fun vozIntervals(skips: List<SkipRange>): List<AdSkipInterval>` (moved from ViewModel, same body)
  - `internal fun combineAdIntervals(episode: EpisodeEntity, transcriptAds: List<AdSkipInterval>, vozSkips: List<SkipRange>): List<AdSkipInterval>` — decodes `episode.manualAdRanges`, clamps with `episode.durationSeconds * 1000`, merges manual + transcript + Voz and returns `distinctBy { it.id }`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun scanTickKeepsManualRangeAddedAfterAnalysisStarted() {
    val episode = episode(manualRanges = listOf(ManualAdRange(10_000L, 20_000L)), durationSeconds = 100)
    val result = combineAdIntervals(episode, transcriptAds = emptyList(), vozSkips = emptyList())
    assertEquals(listOf(10_000L to 20_000L), result.map { it.startMs to it.endMs })
}
```

Plus: manual range beyond duration clamps to `durationMs`; transcript and Voz intervals both survive; duplicate ids appear once. Use a local `episode(...)` builder with required `EpisodeEntity` fields.

- [ ] **Step 2: Run test to verify it fails**

Run the focused test; expect unresolved reference `combineAdIntervals`.

- [ ] **Step 3: Create the helper and use it**

Move `vozIntervals` into `AdIntervalMerge.kt`. In `refreshMetadataAfterwards`:
- Keep `transcriptAds` computed once.
- Replace the snapshot `manualAdIntervals` with a per-tick call: inside the scan callback use `combineAdIntervals(_currentPlayingEpisode.value?.takeIf { it.id == currentEp.id } ?: currentEp, transcriptAds, progress.skipRanges)`.
- Replace the final `combinedAdIntervals` with `combineAdIntervals(currentEp, transcriptAds, vozResult.skipRanges)`.
- Do not change `syncManualAdRanges`.

- [ ] **Step 4: Run the new test and the existing manual-range tests**

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ui.AdIntervalMergeTest" --tests "com.example.ui.ManualAdRangeViewModelEditTest" --rerun-tasks --no-build-cache
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/AdIntervalMerge.kt app/src/main/java/com/example/ui/PodcastViewModel.kt app/src/test/java/com/example/ui/AdIntervalMergeTest.kt
git commit -m "fix: keep manual ad ranges during scan ticks"
```

---

### Task 3: Player status channel and ad range from selected text

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastViewModel.kt` (near `_sponsorSkipEvent`, manual-range methods)
- Test: `app/src/test/java/com/example/ui/ManualAdRangeViewModelEditTest.kt`

**Interfaces:**
- Produces:
  - `val playerStatusMessage: StateFlow<String?>`
  - `fun clearPlayerStatusMessage()`
  - `fun addManualAdRangeFromTimestamps(episodeId: String, startMs: Long, endMs: Long)`

- [ ] **Step 1: Write failing tests**

```kotlin
@Test fun textSelectionPersistsManualRangeAndRebuildsInterval() // start=10_000 end=25_000 → DB has 10_000..25_000 and a manual interval exists
@Test fun textSelectionForOtherEpisodeWritesNothing()             // current=episode-a, call with episode-b → DB unchanged, status set
@Test fun invertedTextSelectionWritesNothing()                     // end <= start → DB unchanged, status set
@Test fun duplicateTextSelectionReportsFailure()                   // second identical call → status mentions "bereits markiert"
```

Use the existing `insertEpisode`, `setCurrentEpisode`, `awaitCondition` helpers.

- [ ] **Step 2: Run to verify failure**

Expected: unresolved `playerStatusMessage` / `addManualAdRangeFromTimestamps`.

- [ ] **Step 3: Implement**

Add `_playerStatusMessage` next to `_sponsorSkipEvent`; `clearPlayerStatusMessage()` sets null. Implement:

```kotlin
fun addManualAdRangeFromTimestamps(episodeId: String, startMs: Long, endMs: Long) {
    val episode = _currentPlayingEpisode.value ?: return
    if (episode.id != episodeId || _isManualAdRangeSaving.value) return
    if (endMs <= startMs) { _playerStatusMessage.value = "Bereich nicht gespeichert: Ende liegt vor dem Start."; return }
    _isManualAdRangeSaving.value = true
    viewModelScope.launch {
        try {
            val saved = repository.addManualAdRange(episode.id, ManualAdRange(startMs, endMs))
            if (saved) {
                syncManualAdRanges(episode.id, episode.durationSeconds.coerceAtLeast(0L) * 1000L)
                _playerStatusMessage.value = "Werbung markiert: ${formatDuration(startMs / 1000)}–${formatDuration(endMs / 1000)}"
            } else {
                _playerStatusMessage.value = "Bereich nicht gespeichert: ungültig oder bereits markiert."
            }
        } catch (error: Exception) {
            _playerStatusMessage.value = "Bereich konnte nicht gespeichert werden: ${error.message.orEmpty()}"
        } finally { _isManualAdRangeSaving.value = false }
    }
}
```

- [ ] **Step 4: Run focused tests**

Expected: PASS (all four new tests plus existing class).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/PodcastViewModel.kt app/src/test/java/com/example/ui/ManualAdRangeViewModelEditTest.kt
git commit -m "feat: mark ad ranges from selected transcript text"
```

---

### Task 4: Next/previous episode switching in the ViewModel

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastViewModel.kt` (near `playEpisode`, queue helpers)
- Test: `app/src/test/java/com/example/ui/EpisodeSwitchViewModelTest.kt`

**Interfaces:**
- Produces:
  - `fun playNextEpisode()`
  - `fun playPreviousEpisode()`
- Consumes: `episodes: StateFlow<List<EpisodeEntity>>`, `upNextQueue`, `playEpisode(episode, openPlayer = true)`, `playerStatusMessage`.

- [ ] **Step 1: Write failing tests**

Setup mirrors `ManualAdRangeViewModelEditTest` (StandardTestDispatcher, Room singleton reset). Seed episodes in one podcast with `publishTimestamp` 300/200/100 and a second podcast.

```kotlin
@Test fun nextPopsUpNextQueueFirst()                 // queue=[episodeB]; next → current B, queue empty
@Test fun nextFallsBackToSameShowUnfinishedEpisode() // current C (newest), A completed → current B
@Test fun previousPicksOlderSameShowEpisode()        // current B → current A (oldest)
@Test fun previousWithoutOlderEpisodeReportsStatus() // current A → unchanged, playerStatusMessage not null
@Test fun rapidDoubleNextConsumesOnlyOneQueueEntry() // two immediate calls → queue had 2 entries, exactly 1 remains
```

Call `viewModel.episodes` is `WhileSubscribed`; collect it or insert via DAO and await `episodes.value` before switching.

- [ ] **Step 2: Run to verify failure**

Expected: unresolved `playNextEpisode` / `playPreviousEpisode`.

- [ ] **Step 3: Implement**

Add `private var pendingEpisodeSwitchId: String? = null`.

```kotlin
fun playNextEpisode() {
    if (pendingEpisodeSwitchId != null) return
    val current = _currentPlayingEpisode.value ?: return
    val queued = _upNextQueue.value.firstOrNull()
    val sameShow = episodes.value.filter { it.podcastId == current.podcastId && it.id != current.id && !it.isCompleted }
    val target = queued ?: sameShow.firstOrNull() ?: episodes.value.firstOrNull { it.id != current.id && !it.isCompleted }
    if (target == null) { _playerStatusMessage.value = "Keine weitere Folge gefunden."; return }
    if (queued != null) _upNextQueue.value = _upNextQueue.value.drop(1)
    pendingEpisodeSwitchId = target.id
    _playerStatusMessage.value = "Nächste Folge: ${target.title}"
    playEpisode(target, openPlayer = true)
}
```

`playPreviousEpisode` mirrors it with the same-show list (no completion filter), `indexOfFirst { it.id == current.id } + 1`, no queue, message "Vorherige Folge: …" / "Keine vorherige Folge gefunden."

Clear the guard at the very start of `playEpisode`'s `viewModelScope.launch` (`pendingEpisodeSwitchId = null`), before any suspend call, so rapid second presses are ignored but later presses work.

- [ ] **Step 4: Run focused tests**

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/PodcastViewModel.kt app/src/test/java/com/example/ui/EpisodeSwitchViewModelTest.kt
git commit -m "feat: switch episodes from the player view model"
```

---

### Task 5: Fullscreen selectable ad-window text

**Files:**
- Create: `app/src/main/java/com/example/ui/TranscriptFullscreen.kt`
- Test: `app/src/test/java/com/example/ui/TranscriptFullscreenTest.kt`

**Interfaces:**
- Produces:
  - `internal data class SelectableTextRow(val startMs: Long, val endMs: Long, val text: String)`
  - `internal fun selectableTextRows(scanProgress: ScanProgress?, transcriptSegments: List<TranscriptSegment>, durationMs: Long): List<SelectableTextRow>`
  - `internal fun selectableTextSourceLabel(scanProgress: ScanProgress?, transcriptSegments: List<TranscriptSegment>): String`
  - `@Composable fun ScanTextFullscreenDialog(episodeId: String, episodeTitle: String, durationMs: Long, scanProgress: ScanProgress?, transcriptSegments: List<TranscriptSegment>, manualRangeCount: Int, statusMessage: String?, onClearStatus: () -> Unit, onMarkAd: (Long, Long) -> Unit, onDismiss: () -> Unit)`

- [ ] **Step 1: Write failing tests**

Pure helper tests:
- scan sentences win; rows carry their own start/end and source label `"Gezielte Ad-Fenster"`.
- without sentences, transcript segments become rows; row N ends at row N+1 start; last ends at `durationMs`; source label `"Skript"`.
- last row with `durationMs == 0L` ends at `start + 30_000L`.
- no data at all → empty rows (dialog then shows `scanProgress.text` in a `SelectionContainer`).

Compose test with a real ViewModel/Room (copy the setup pattern from `ManualAdRangeViewModelEditTest`, including `setCurrentEpisode` reflection):
- render `ScanTextFullscreenDialog` with two `SentenceSegment` rows; click `scan_text_row_0`, `scan_text_row_1`, then `scan_text_mark_button`; await DB episode manual ranges == `10_000..25_000`.

- [ ] **Step 2: Run to verify failure**

Expected: unresolved references.

- [ ] **Step 3: Implement the dialog**

`Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false))` → full-size `Surface` with status/navigation bar padding. Header: title "Ad-Fenster-Text", episode title, source label, manual range count, close icon. Body `LazyColumn` with rows showing timestamp + text; selected start row accent border, rows between start and end accent-tinted background. Tap logic: no start → set start; tap before start → restart; same row → clear end; else set end. Footer: status message (when non-null), `Auswahl löschen` (`scan_text_clear_selection`) and `Als Ad markieren` (`scan_text_mark_button`, enabled only when start < end). On mark: call `onMarkAd(startMs, endMs)` and clear local selection. Root tag `scan_text_fullscreen`.

- [ ] **Step 4: Run focused test**

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/TranscriptFullscreen.kt app/src/test/java/com/example/ui/TranscriptFullscreenTest.kt
git commit -m "feat: fullscreen selectable ad-window text"
```

---

### Task 6: Enlarge the transcript sheet and compact its footer

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastAppContent.kt:4489-4499,4685-5385`
- Test: `app/src/test/java/com/example/ui/TranscriptCardLayoutTest.kt` (extend)

**Interfaces:**
- Consumes: `ScanTextFullscreenDialog`, `selectableTextRows`, `ManualAdRangeCodec`, `viewModel.playerStatusMessage`, `viewModel.clearPlayerStatusMessage()`, `viewModel.addManualAdRangeFromTimestamps`.
- Produces: `TranscriptBottomSheet(..., manualAdRanges: List<ManualAdRange>)`; caller passes `ManualAdRangeCodec.decode(episode!!.manualAdRanges)`.

- [ ] **Step 1: Write failing layout tests**

Add to `TranscriptCardLayoutTest`:
- `footerRefreshRowExists`: render the real sheet → `onNodeWithTag("refresh_transcript_footer").assertExists()`.
- `scanFullTextButtonOpensDialog`: render with a `ScanProgress` containing one sentence (inject via `viewModel` state is not public; instead render `ScanTextFullscreenDialog` in Task 5 already covers the dialog; here assert `onNodeWithTag("scan_full_text_button").assertExists()`).

- [ ] **Step 2: Run to verify failure**

Expected: tags not found.

- [ ] **Step 3: Restructure the sheet**

- Sheet content column: `fillMaxWidth().fillMaxHeight(0.92f)` in portrait; landscape keeps the existing `sheetModifier` cap.
- Header unchanged.
- Scan card: keep title row, status line (`maxLines = 1`, `TextOverflow.Ellipsis`), thin progress bar + counts while scanning, and a `TextButton` "Volltext" (`scan_full_text_button`) that sets `showFullscreenScanText = true`. Remove the 3-line partial text block and the long explanatory paragraph.
- Keep search + Ads Only row.
- Segment list column: `Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())`. Replace each row's fixed `.height((64 + …).dp)` with `.heightIn(min = 64.dp)`; keep text `maxLines = 6`.
- Footer below the list, always visible: `Row` with a small subtitles icon, `Text("Skript aus RSS-Feed")`, and `TextButton("Transkript aktualisieren")` showing a small spinner while `isTranscriptRefreshing`; tag `refresh_transcript_footer`.
- Empty state: compact row (icon + "Kein Transkript vorhanden" + same refresh button) instead of the tall centered card.
- Add `var showFullscreenScanText by remember { mutableStateOf(false) }`; when true, render `ScanTextFullscreenDialog(...)`. `LaunchedEffect(episodeId) { showFullscreenScanText = false }` so episode changes close it.
- Wire `onMarkAd = { start, end -> viewModel.addManualAdRangeFromTimestamps(episodeId, start, end) }`, `statusMessage = playerStatusMessage`, `onClearStatus = viewModel::clearPlayerStatusMessage`, `manualRangeCount = manualAdRanges.size`.

- [ ] **Step 4: Run sheet + existing layout tests**

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ui.TranscriptCardLayoutTest" --tests "com.example.ui.TranscriptFullscreenTest" --rerun-tasks --no-build-cache
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/PodcastAppContent.kt app/src/test/java/com/example/ui/TranscriptCardLayoutTest.kt
git commit -m "feat: enlarge transcript sheet with compact refresh row"
```

---

### Task 7: Player swipe and buttons for episode switching

**Files:**
- Create: `app/src/main/java/com/example/ui/EpisodeSwipe.kt`
- Modify: `app/src/main/java/com/example/ui/PodcastAppContent.kt:3488-4460` (FullPlayerScreen)
- Test: `app/src/test/java/com/example/ui/EpisodeSwipeActionTest.kt`

**Interfaces:**
- Produces:
  - `internal enum class EpisodeSwipeAction { NONE, NEXT, PREVIOUS, COLLAPSE }`
  - `internal fun episodeSwipeAction(totalDx: Float, totalDy: Float, swipeThresholdPx: Float, collapseThresholdPx: Float): EpisodeSwipeAction`
- Consumes: `viewModel.playNextEpisode()`, `viewModel.playPreviousEpisode()`, `viewModel.playerStatusMessage`, `viewModel.clearPlayerStatusMessage()`.

- [ ] **Step 1: Write failing tests**

```kotlin
@Test fun horizontalLeftBeyondThresholdIsNext()   // (-200f, 20f) → NEXT
@Test fun horizontalRightBeyondThresholdIsPrevious() // (200f, 20f) → PREVIOUS
@Test fun downwardVerticalBeyondCollapseIsCollapse() // (20f, 200f) → COLLAPSE
@Test fun shortOrDiagonalDragDoesNothing()        // (10f, 10f), (150f, 140f) → NONE
```

- [ ] **Step 2: Run to verify failure**

Expected: unresolved `episodeSwipeAction`.

- [ ] **Step 3: Implement helper + UI**

Helper rules: if `abs(dx) > abs(dy) && abs(dx) > swipeThresholdPx` → `NEXT` for negative dx else `PREVIOUS`; else if `abs(dy) > abs(dx) && dy > collapseThresholdPx` → `COLLAPSE`; else `NONE`.

In `FullPlayerScreen`:
- Replace the artwork's `detectVerticalDragGestures` with `detectDragGestures` accumulating dx/dy; convert `72.dp` and `20.dp` to px with `LocalDensity`; on end apply the helper (`NEXT`/`PREVIOUS` call the ViewModel, `COLLAPSE` calls `onCollapse()`).
- Add a row directly under the transport controls with two outlined buttons: `‹ Folge` (`player_prev_episode`) and `Folge ›` (`player_next_episode`), chevron icons, `TextButton`-sized, `Arrangement.SpaceBetween`.
- Collect `playerStatusMessage`; render it as a small `Surface` banner above the transport row while non-null. `LaunchedEffect(message) { delay(2500); clearPlayerStatusMessage() }`.
- Wire the transcript sheet call with the new `manualAdRanges` parameter.

- [ ] **Step 4: Run focused tests + compile**

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ui.EpisodeSwipeActionTest" --tests "com.example.ui.EpisodeSwitchViewModelTest" --rerun-tasks --no-build-cache
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/EpisodeSwipe.kt app/src/main/java/com/example/ui/PodcastAppContent.kt app/src/test/java/com/example/ui/EpisodeSwipeActionTest.kt
git commit -m "feat: swipe and buttons to switch episodes in the player"
```

---

### Task 8: Version bump and full verification

**Files:**
- Modify: `app/build.gradle.kts:20-22`

- [ ] **Step 1: Bump the installable version**

`versionCode = 39`, `versionName = "1.6.4"`.

- [ ] **Step 2: Run the full unit suite and build**

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home; export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :app:testDebugUnitTest --rerun-tasks --no-build-cache :app:assembleDebug
```

Expected: BUILD SUCCESSFUL, zero failures/errors in `app/build/test-results/testDebugUnitTest/*.xml`.

- [ ] **Step 3: Check the diff**

```bash
git diff --check
git status --short
```

- [ ] **Step 4: Commit**

```bash
git add app/build.gradle.kts
git commit -m "chore: bump installable version to 1.6.4"
```

- [ ] **Step 5: Report**

Summarize changed behaviour, test count, and that no device/UI test or install ran. Offer USB install as a follow-up.

---

## Self-Review Notes

- Spec coverage: episode switching (Task 4 + 7), sheet height/list/footer (Task 6), fullscreen selection (Task 5 + 6), manual range persistence honesty (Task 1 + 3), scan-tick preservation (Task 2), feedback surface (Task 3 + 7), tests/build (Tasks 1-8).
- Type consistency: `addManualAdRange(...): Boolean` used by Task 3; `combineAdIntervals(episode, transcriptAds, vozSkips)` used by Task 2 only; dialog parameters match Task 6 call site.
- Review Focus lines each have a test: Task 2 tick test, Task 3 episode-mismatch test, Task 1 clamp/unknown-duration test, Task 4 rapid-double test, Task 5 fallback end-time tests.
