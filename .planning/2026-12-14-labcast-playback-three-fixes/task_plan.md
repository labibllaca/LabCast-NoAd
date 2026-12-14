# Task Plan: LabCast playback reliability (FGS, mini-player, ad skips)

## Goal

Keep audio playing with the screen off, expose a working play/pause control in the system
media mini-player, and make ad-marked chapters/ranges actually seek past the ad; verify all
three on the connected SM-G998B (`R5CR91R5MXY`).

## Next Step

Handed off — the user is running the remaining manual tests on the installed 1.6.7 build.

## Current Phase

Done (verification by user)

## Phases

### Phase 1: Requirements & Discovery

- [x] Understand user intent
- [x] Reproduce stuck BUFFERING session and capture logs
- [x] Trace FGS demotion / app-idle chain in AOSP sources
- [x] Find why early ad skips are dropped
- **Status:** complete

### Phase 2: Playback service + MediaSession

- [x] Restore `STATE_PLAYING` when buffering ends
- [x] Publish a correct PLAYING state before/when the notification is posted
- [x] Update the FGS notification via `startForeground`, not bare `notify`
- [x] Reset hub state in `onDestroy`
- **Status:** complete

### Phase 3: Ad-skip seek reliability

- [x] Queue seeks made before `MediaPlayer` is prepared and apply them on prepare
- [x] Report the pending position consistently
- [x] Add regression tests for the seek queue / skip selection
- **Status:** complete

### Phase 4: Build & install

- [x] `:app:testDebugUnitTest` targeted tests green (full suite has 1 pre-existing Robolectric failure)
- [x] Bump `versionCode`/`versionName`
- [x] `:app:assembleDebug` succeeded
- [x] Install on `R5CR91R5MXY` (1.6.7 / 42 installed)
- **Status:** complete

### Phase 5: Device verification

- [x] Session returns to `PLAYING` with speed 1.0 after buffering
- [x] FGS stayed `isForeground=true` through 2+ minutes of screen-off playback
- [x] MediaSession pause control paused playback (`onPause triggered from MediaSession / Headset`)
- [ ] Ad-skip / sponsor-chapter behavior — user tests this manually
- **Status:** handed off to user
