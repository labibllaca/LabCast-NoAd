# Targeted Ad Scan UI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the fake live-STT toggle in the transcript sheet with truthful status, progress, and partial results from Voz’s existing targeted ad-window scan.

**Architecture:** Have `VozScanController` emit episode-scoped, typed progress phases from preparation through completion, including no-window, missing-audio, and model-failure outcomes. `PodcastViewModel` exposes the latest progress, and `TranscriptBottomSheet` renders only progress for its episode instead of the disconnected live-listening scanner. Playback remains the scan trigger; the RSS transcript refresh remains separate.

**Tech Stack:** Kotlin, coroutines/StateFlow, Voz SDK, Jetpack Compose, JUnit/Robolectric.

**Spec:** `docs/superpowers/specs/2026-11-26-targeted-ad-scan-ui-design.md`

## Global Constraints

- Use the existing Voz targeted-window scanner; do not add full-episode transcription, microphone capture, or a new ASR engine.
- Keep the scan bounded to planned ad-related windows; do not change ad-window planning or skip decisions.
- Keep RSS transcript refresh distinct from Voz audio scanning.
- Do not run device/UI tests; the user will verify the screen manually.

## Review Focus

- No candidate windows: report that no ad windows were selected; do not show a false active scan. Test the controller outcome.
- Slow preparation/model download: show an active preparing/downloading phase before transcription begins. Test emitted phase order.
- Per-window progress: completed/total, recognized words, and cue counts reflect actual callback values. Test progress payloads and partial text.
- Missing audio/model failure: leave the active state and show a non-scanning failure outcome. Test failure callbacks.
- Switching episodes: progress from a different episode must not appear in the current transcript sheet. Test the episode filter as a pure function.

---

### Task 1: Emit truthful Voz scan progress and outcomes

**Files:**
- Modify: `app/src/main/java/com/example/player/VozScanController.kt`
- Test: `app/src/test/java/com/example/player/VozScanControllerTest.kt`

**Interfaces:**
- Produces: `enum class ScanPhase { PREPARING, DOWNLOADING_MODEL, SCANNING, COMPLETE, NO_WINDOWS, NO_AUDIO, FAILED, CANCELLED }` and `ScanProgress(episodeId, phase, completed, total, wordCount, cueCount, text, message)`.
- `VozScanController.scan(episode, siblings, onProgress)` continues reporting all phase and progress updates through the existing callback.

- [x] **Step 1: Add failing tests** named `reportsPreparingDownloadingScanningAndCompletePhases`, `reportsNoWindowsWhenPlannerHasNoCandidates`, `reportsNoAudioWhenPathIsMissing`, `reportsFailureWhenModelDownloadFails`, `reportsWindowProgressAndPartialText`, and `cancellationDoesNotReportComplete`. Assert ordered phases/episode IDs; for window progress assert `total > 0`, `completed in 0..total`, and the fake recognized text is present. Make the fake engine throw from `download()` for the failure case; use a zero-duration episode for the no-window case; cancel a fake engine suspended in transcription for the cancellation case.
- [x] **Step 2: Run focused tests** with `sh gradlew testDebugUnitTest --tests com.example.player.VozScanControllerTest`; confirm the new phase/outcome assertions fail.
- [x] **Step 3: Implement typed phases** in `ScanProgress`; emit `PREPARING` before setup, `DOWNLOADING_MODEL` when applicable, `SCANNING` before processing and after each window, then `COMPLETE`. Emit `NO_WINDOWS`, `NO_AUDIO`, or `FAILED` for those outcomes, with a user-safe message and episode ID. Preserve current window selection, caching, and per-window continuation behavior.
- [x] **Step 4: Re-run focused tests** and confirm all `VozScanControllerTest` cases pass.
- [ ] **Step 5: Commit** as `feat: report targeted Voz scan progress`.

### Task 2: Replace the fake live scanner with Voz state in the transcript sheet

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastViewModel.kt`
- Modify: `app/src/main/java/com/example/ui/PodcastAppContent.kt`
- Create: `app/src/main/java/com/example/ui/VozScanPresentation.kt`
- Test: `app/src/test/java/com/example/ui/VozScanPresentationTest.kt`

**Interfaces:**
- Consumes: Task 1 `ScanProgress` and `ScanPhase`.
- Produces: `val vozScanProgress: StateFlow<ScanProgress?>` on `PodcastViewModel`.
- Produces: `internal fun scanProgressForEpisode(progress: ScanProgress?, episodeId: String): ScanProgress?` in `VozScanPresentation.kt`.

- [ ] **Step 1: Add failing test** `hidesProgressForAnotherEpisode` asserting the helper returns the progress for a matching episode and `null` for a different episode or null progress.
- [ ] **Step 2: Run focused test** with `sh gradlew testDebugUnitTest --tests com.example.ui.VozScanPresentationTest`; confirm it fails because the helper is absent.
- [ ] **Step 3: Implement episode filtering and ViewModel state**: add `vozScanProgress`, publish controller callbacks directly, and publish `FAILED` on scan exceptions or `CANCELLED` on cancellation for the same episode only. Retain the last terminal state for display.
- [ ] **Step 4: Replace fake STT state/UI**: remove `toggleSttScanner`, its empty-string keyword scan and scanner-only state; keep unrelated transcript/ad logic. Pass `episode.id` into `TranscriptBottomSheet` and use `scanProgressForEpisode` to prevent stale status from appearing for another episode.
- [ ] **Step 5: Render the scan presentation**: label it as a Voz targeted ad-window scan; show preparing/model-download/transcribing/completed/no-window/no-audio/failure/cancelled states, real window progress and counts, and partial recognized text as targeted-window output—not a full episode transcript. Keep the RSS refresh button and spinner separate.
- [ ] **Step 6: Run full verification** with `sh gradlew testDebugUnitTest assembleDebug`; expected: `BUILD SUCCESSFUL`. Do not run device/UI tests.
- [ ] **Step 7: Commit** as `fix: show real targeted ad scan status`.
