# Findings & Decisions

## Requirements

- Show real status/progress/results from the existing Voz targeted audio/ad-window scan in the transcript sheet.
- Remove the fake live-STT toggle/empty-string scan behavior and misleading “listening for live audio speech” copy.
- Clearly label recognized text as partial targeted-window output, not a full episode transcript.
- Show honest preparation, model download, scanning, completion, no-window, no-audio, failure, and cancellation states.
- Keep RSS “refresh transcript” separate; it fetches embedded feed transcripts and does not transcribe audio.
- Do not run device/UI tests; user will verify manually.

## Research Findings

- Current phone screenshot (`/private/var/folders/s0/7nlbypbx3979f29zsr1j1jmc0000gn/T/opencode/labcast_now.png`): transcript sheet shows a green “Scanning” pill, “Listening for live audio speech…”, and no transcript state. Thus an indicator is present but falsely implies audio recognition.
- `PodcastViewModel.toggleSttScanner()` only toggles `_isSttScanning` and calls `scanSpeechTextForAds("")`; the latter only searches the supplied text for ad keywords. No microphone, playback audio, or ASR result is connected to it.
- `PodcastViewModel.refreshMetadataAfterwards()` invokes `VozScanController.scan()` after playback starts. The controller plans limited predicted ad-related windows, resolves/downloads audio, can download the model, transcribes those windows, caches words, and emits `ScanProgress` after windows. It does not generate a full episode transcript.
- `_isVozScanning`, `_vozTranscript`, and `_vozModelStatus` are not collected in the transcript UI. Existing `ScanProgress` has counts/text but no phase or episode ID; no-window returns without a callback; model-download failures are swallowed after logging.
- `refreshCurrentEpisodeTranscript()` only fetches transcript metadata from the RSS feed.
- Cancellation inside `VozScanController` was caught as a generic per-window exception and the inactive loop could later emit `COMPLETE`; controller now propagates coroutine cancellation so the ViewModel can show `CANCELLED`.
- The `VozAudioDecoder` returns an empty sample array when no audio track is available; those windows must not count as a successful scan.
- Existing controller tests are in `app/src/test/java/com/example/player/VozScanControllerTest.kt`; no instrumentation/UI test is desired.
- Environment has stale `JAVA_HOME=/opt/homebrew/opt/openjdk@17` (path absent); Homebrew OpenJDK 21 exists at `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home` and Gradle baseline passes when `JAVA_HOME`/`PATH` are set to it.

## Technical Decisions

| Decision | Rationale |
|----------|-----------|
| Add typed phase/outcome data to `ScanProgress` and emit events from `VozScanController` | Lets UI show real lifecycle including preparation, no windows, missing audio, and model failure. |
| Include episode ID in progress and filter in the sheet | Prevents a prior episode's retained progress from appearing on another episode. |
| Replace fake STT card with the targeted scan presentation; retain RSS refresh | Separates the two behaviors and removes the false “live listening” claim. |
| Keep the existing playback/metadata scan trigger | The approved design did not add a manual scan trigger. |
| Use branch `fix/targeted-ad-scan-ui` in place rather than a linked worktree | Follows the user's previous in-place feature-branch preference. |

## Final Review

- Whole-branch review covered `7bd843e..7aa6169`; follow-up review checked the uncommitted review fixes.
- Fixed: cancellation racing the final window; thrown and empty-window failures misleadingly ending `COMPLETE`; cache progress/results from windows outside the current plan; completion logs claiming success for failed scans.
- Remaining reviewer note: the broad metadata-refresh catch still catches `CancellationException`. Reviewer assessed this as non-blocking: the scan progress is already `CANCELLED`, and the already-cancelled job does not enter the success/logging path.
- Reviewer declined to assess actual on-device rendering/interaction, per the user's no-UI-tests request.
- USB install follow-up: ADB reports one connected USB device (Samsung SM_G998B); installed package was versionCode 36 / versionName 1.6.1. Incremented installable build to 37 / 1.6.2 before installation.

## Design and Plan

- Approved design: `docs/superpowers/specs/2026-11-26-targeted-ad-scan-ui-design.md`
- Implementation plan: `docs/superpowers/plans/2026-11-26-targeted-ad-scan-ui.md`
- Waiting for plan confirmation before implementation.
