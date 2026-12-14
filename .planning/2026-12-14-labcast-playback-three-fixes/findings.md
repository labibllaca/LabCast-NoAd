# Findings & Decisions

## Requirements

- Playback must survive screen-off / app-background on the connected device.
- The system media mini-player (notification shade / lock screen) must show a working play/pause.
- Ad-marked chapters and manual ad ranges must actually be skipped.
- Fix root causes, build, install, and verify on `R5CR91R5MXY`.

## Research Findings

### 1. MediaSession is permanently stuck in BUFFERING

`PodcastMediaService.setupEngineCallbacks()` (lines 516-523) only handles `buffering == true`:

```kotlin
audioManagerEngine.isBuffering.collect { buffering ->
    PodcastPlayerHub.isBuffering.value = buffering
    if (buffering) {
        updatePlaybackState(PlaybackState.STATE_BUFFERING, ...)
    }
}
```

When MediaPlayer emits `MEDIA_INFO_BUFFERING_END` (PodcastAudioManager.kt:222), nothing restores
`STATE_PLAYING`. Live proof on device:

```
13:27:54.071 onSessionPlaybackStateChanged state=BUFFERING(6) speed=0.0
13:27:54.095 onSessionPlaybackStateChanged state=PLAYING(3) speed=1.0
13:27:54.147 onSessionPlaybackStateChanged state=BUFFERING(6) speed=0.0   <-- never restored
```

`dumpsys media_session` still showed `state=BUFFERING, speed=0.0, position=0` while a local file
was playing. The framework media control derives its play/pause affordance from this state.

### 2. FGS demotion chain

AOSP `MediaSessionService.setFgsInactiveIfNoSessionIsLinkedToNotification()` can call
`ActivityManagerInternal.notifyInactiveMediaForegroundService()`; `ActiveServices` responds with
`setServiceForegroundInnerLocked(sr, 0, null, ...)`, which removes `FLAG_FOREGROUND_SERVICE` and
demotes the service to a plain background service. After `background_settle_time` (60 s) the UID
is idled and `ActiveServices` logs `Stopping service due to app idle`, destroying the service.

Observed failing timeline (previous log buffer): UID 11429 dropped TOP -> FGS -> SERVICE within
32 ms of the activity going background, notification lost flag 64, then app-idle stop 60 s later.

The service's own notification updates use `NotificationManager.notify()` (line 880) instead of
`startForeground()`. A re-post/removal race around a media notification can trigger the inactive
path when the session is not registered as user-engaged yet. Fixing the session state so playback
is authoritatively PLAYING before the notification is posted, and re-asserting foreground with
`startForeground()` for every notification update, closes both sides of that race.

### 3. Ad skips issued before prepare are silently dropped

`PodcastAudioManager.seekTo()` (lines 283-294) only calls `MediaPlayer.seekTo` when
`_isPrepared.value` is true; otherwise it stores `requestedStartPositionMs` and returns. Nothing
re-applies that value when `onPrepared` runs (both local and HTTP listeners use the captured
`startPositionMs` argument).

`PodcastViewModel.checkSponsorAndAdDetection()` runs immediately after `PodcastMediaService
.startPlayback()` (line 1474) and can issue a skip before MediaPlayer is prepared. The seek is
lost, while `chapterSponsorSkipGuard` / `lastSkippedTranscriptAdId` already mark the ad as skipped,
so no retry happens. This masks the failed seek and matches "ad-marked chapters aren't skipped".

## Technical Decisions

| Decision | Rationale |
|----------|-----------|
| Keep the custom service, fix session/notification state | Minimal verified fix; Media3 migration is a larger behavioral change |
| Re-assert FGS with `startForeground()` on every notification update | Documented way to update an FGS notification; avoids losing the FGS flag |
| Queue seeks made before prepare and apply them in `onPrepared` | Fixes the real data-flow bug at its source instead of weakening skip guards |
| Only use `STATE_BUFFERING` while audio is actually buffering | Avoids permanent spinner/no-play-pause in system media controls |

## Issues Encountered

| Issue | Resolution |
|-------|------------|
| Test stream returned `MediaPlayer error what=1 extra=-2147483648` | Use a cached local episode (`ep_1ab3553d.mp3`) for long playback tests |
| Device locked during UI automation | adb monitoring/install still works; ask user to unlock for UI checks |
| No demotion in shell-started playback test | Caller path differs; fix the session/notification race and verify via app-started playback |

## Resources

- `app/src/main/java/com/example/service/PodcastMediaService.kt`
- `app/src/main/java/com/example/player/PodcastAudioManager.kt`
- `app/src/main/java/com/example/ui/PodcastViewModel.kt` (`playEpisode`, `checkSponsorAndAdDetection`)
- AOSP `MediaSessionService`, `MediaSessionRecord`, `ActiveServices`, `NMS`
- `adb -s R5CR91R5MXY shell dumpsys activity services com.aistudio.labcast.podcast`
- `adb -s R5CR91R5MXY shell dumpsys media_session`
