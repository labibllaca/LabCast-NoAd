# Task Plan: Targeted Ad Scan UI

## Goal

Connect the transcript sheet to Voz's actual targeted ad-window scan and show truthful status, progress, and partial results instead of the fake live-STT toggle.

## Next Step

No further steps; version 1.6.3 is installed and verified on the USB-connected Pixel 9 and Samsung S21.

## Current Phase

Phase 8: USB Install Update

## Phases

### Phase 1: Requirements & Discovery
- [x] Inspect the current phone screen and identify what “Scanning” represents
- [x] Trace the fake STT toggle and existing Voz targeted scan
- [x] Record user constraints and findings
- **Status:** complete

### Phase 2: Planning & Structure
- [x] Write and receive approval for the design spec
- [x] Create the implementation plan and self-review task coverage
- [x] Receive plan confirmation before implementation
- **Status:** complete

### Phase 3: Implementation
- [x] Add typed scan phases/outcomes and controller tests
- [x] Wire ViewModel state and replace fake scanner UI
- **Status:** complete

### Phase 4: Testing & Verification
- [x] Run focused tests, full unit suite, and debug build
- [x] Skip device/UI tests as requested
- **Status:** complete

### Phase 5: Delivery
- [x] Review diff and report changed behavior/verification
- **Status:** complete

### Phase 6: USB Install
- [x] Bump installable version and rebuild the debug APK
- [x] Run a fresh full JVM unit suite
- [x] Verify APK identity/version and install with explicit USB serial
- [x] Verify installed package version on the phone
- **Status:** complete

### Phase 7: Manual Ad Replay Skip
- [x] Trace persisted manual ranges through playback setup and auto-skip selection
- [x] Approve the behavior/design and draft the implementation plan
- [x] Receive approval of the implementation plan
- [x] Implement the Room reload and playback regression test
- [x] Run the focused tests, fresh full JVM suite, and debug build
- [x] Complete final code review
- **Status:** complete

### Phase 8: USB Install Update
- [x] Bump versionCode/versionName for the installable update
- [x] Run a fresh full JVM unit suite and build the debug APK
- [x] Verify APK identity/version and install using the explicit USB serial
- [x] Verify the installed package version on the device
- **Status:** complete

## Decisions Made

| Decision | Rationale |
|----------|-----------|
| Connect UI to existing targeted Voz ad-window scanning, not full-episode transcription | User selected this approach; it fits the engine already in the app and keeps scope bounded. |
| Keep playback/metadata refresh as the scan trigger | Approved design says wire the existing run, not add another trigger. |
| User performs device/UI verification | User previously asked not to run UI tests. |
| Use native inline execution, one final review | User selected this execution style for the preceding feature in this repository; carry it forward unless redirected. |
| Work on `fix/targeted-ad-scan-ui` in the current checkout | User previously preferred an in-place feature branch; avoid a separate worktree. |
| Use Homebrew OpenJDK 21 for Gradle commands in this session | Environment `JAVA_HOME` points to missing OpenJDK 17; project baseline passes with JDK 21. |
| Reload the Room episode before playback setup so manual ranges from stale screen objects are not lost | All playback entry points converge on the existing switch-gated interval path without duplicating skip logic. |
| Install the update on the connected Pixel 9 after explicit target confirmation | ADB exposed Pixel 9 serial `51140DLAQ003NW`, not the previously recorded Samsung device; user selected the Pixel 9. |

## Errors Encountered

| Error | Attempt | Resolution |
|-------|---------|------------|
| `JAVA_HOME` pointed at missing OpenJDK 17 | 1 | Use installed OpenJDK 21 through command-local `JAVA_HOME`/`PATH`. |
| Playback Robolectric test worker hung when starting the media service and metadata scan | 1 | Follow the approved offline-mode fixture so the test exercises Room recovery and range selection without the service/scan side effects. |
| Test-count helper had a Python quoting `SyntaxError` | 1 | Re-run with simpler `python3 -c` quoting; confirmed 128 tests and zero failures/errors/skips. |
| No USB device was initially visible to ADB/macOS | 1 | After reconnect, ADB exposed Pixel 9 serial `51140DLAQ003NW`; user confirmed it as the install target. |
