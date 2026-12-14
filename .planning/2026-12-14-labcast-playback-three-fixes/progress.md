# Progress Log

## Session: 2026-12-14

### Phase 1: Requirements & Discovery

- **Status:** complete
- **Started:** 2026-12-14 (continued session)
- Actions taken:
  - Traced `Stopping service due to app idle` to FGS demotion plus 60 s `background_settle_time`.
  - Read AOSP `MediaSessionService` / `ActiveServices` inactive-media-FGS path.
  - Reproduced stuck `BUFFERING` session on device (local file and HTTP stream).
  - Confirmed `PodcastAudioManager.seekTo` drops seeks before `_isPrepared`.
- Files read:
  - `PodcastMediaService.kt`, `PodcastAudioManager.kt`, `PodcastViewModel.kt`,
    `AutoSkipSelection.kt`, `SponsorChapterSkipTarget.kt`, `ManualAdMarkSession.kt`
- Test results:
  - `dumpsys media_session` shows `BUFFERING`, speed 0.0, position 0 while audio plays.

### Phase 2: Playback service + MediaSession

- **Status:** complete
- Actions taken:
  - Buffering collector now restores `PLAYING`/`PAUSED` when buffering ends.
  - Session metadata + `PLAYING` state set before the FGS notification is posted.
  - `PlaybackState` uses `SystemClock.elapsedRealtime()` and real playback speed.
  - `updateNotification()` re-asserts FGS via `startForeground()` with `notify()` fallback.
  - `FOREGROUND_SERVICE_IMMEDIATE` added for the media notification.
  - Hub state reset in `onDestroy`; null-intent restart is `START_NOT_STICKY`.

### Phase 3: Ad-skip seek reliability

- **Status:** complete
- Actions taken:
  - Added `pendingSeekMs` queue applied in both local and HTTP `onPrepared` listeners.
  - Extracted pure `resolveInitialSeekPosition()` and added 5 regression tests in
    `InitialSeekPositionTest`.
  - `getCurrentPosition()` reports the queued seek while preparing; `stop()` clears it.

### Phase 4: Build & install

- **Status:** complete
- Actions taken:
  - Targeted tests green: `InitialSeekPositionTest`, `ManualAdSkipSelectionTest`,
    `SponsorChapterSkipTargetTest`, `ChapterSponsorSkipGuardTest`.
  - Full unit suite: 141 tests, 1 pre-existing failure in `VozScanControllerTest > classMethod`
    (`UnsupportedOperationException` at `DefaultSdkProvider.java:170`, unrelated Robolectric SDK).
  - Bumped `versionCode = 42`, `versionName = "1.6.7"`; `:app:assembleDebug` succeeded.
  - Installed `app-debug.apk` on `R5CR91R5MXY`; `dumpsys package` confirms 1.6.7 (42).
  - Device check: session returns to `PLAYING` speed 1.0 after buffering; FGS stayed
    `isForeground=true` for 2+ minutes with the screen off; a MediaSession pause command paused
    audio correctly (`onPause triggered from MediaSession / Headset`).

### Phase 5: Device verification

- **Status:** handed off to user
- The user is testing the remaining playback and ad-skip behavior themselves.

## Test Results

| Test | Input | Expected | Actual | Status |
|------|-------|----------|--------|--------|
| Session state after buffering | local `ep_1ab3553d.mp3` | PLAYING with speed 1.0 | BUFFERING with speed 0.0 | fail |

## Error Log

| Timestamp | Error | Attempt | Resolution |
|-----------|-------|---------|------------|
| 13:28 | `MediaPlayer error what=1 extra=-2147483648` on HTTP episode | 1 | switch to cached local episode |
| 13:30 | `run-as am` denied INTERACT_ACROSS_USERS | 1 | add `--user 0` |
| 13:31 | Device locked (PIN) during UI automation | 1 | continue adb-only checks; ask user to unlock for UI verification |
