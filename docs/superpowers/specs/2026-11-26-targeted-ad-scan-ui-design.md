# Targeted Ad Scan UI Design

## Intent

Make the transcript sheet accurately show when the existing Voz targeted audio scan is preparing, transcribing candidate ad windows, and finishing. The current green “Scanning” control is only a Boolean toggle over an empty string; it is not connected to audio recognition and falsely implies live microphone transcription.

## Goals

- Replace the fake live STT toggle/card with status driven by the existing `VozScanController` run.
- Show an honest preparing/scanning/completed state and actual window progress when available.
- Show a short sample of Voz-recognized text and detected ad cues, without presenting the partial window output as a full transcript.
- Show a useful no-candidate state when the planner has no audio windows to inspect.

## Non-goals

- Do not generate a full transcript for the episode.
- Do not add microphone capture, Android playback capture, or a new ASR engine.
- Do not change ad-window planning, transcript-feed refresh behavior, or ad-skip decisions.
- No device/UI test run by the agent; the user will perform manual UI verification.

## Approaches considered

1. **Full episode transcription:** generate and save a complete transcript from audio. This is a larger, slower feature and changes the app’s transcript model; not selected.
2. **Connect the UI to the existing targeted Voz ad-window scan (selected):** retain the bounded scan used to inspect predicted ad windows, surface its real state/progress/results, and remove the fake live-listening toggle. This matches the current engine and avoids implying a complete transcript.
3. **Remove the scanner card:** simplest, but hides the real Voz scan and gives no feedback while it runs; not selected.

## Behavior

- The sheet labels the feature as a targeted audio/ad-window scan, not a live microphone scanner.
- Starting the Voz scan publishes a preparing state before audio/model setup begins; progress callbacks update completed/total windows and recognized text/cue counts.
- On completion, the panel shows the final targeted-scan result. If no windows are selected, it says no ad windows were identified for scanning rather than appearing active.
- Errors or unavailable model/audio are reported as a non-scanning status; scanning must always clear in `finally`.
- The existing “Transkript aktualisieren” action remains a separate RSS-feed transcript lookup.

## Verification

- Add focused unit coverage for scan-state transitions/progress and the no-window result where feasible.
- Run the full unit suite and build the debug APK. Do not run UI tests or manually drive the phone; the user will verify the screen.

## Builder calls

- Keep the existing targeted Voz scan triggered by playback/metadata refresh; this change wires truthful progress/results into the already-openable sheet rather than adding a second scan trigger.
- Keep partial ASR text visually identified as targeted-window output, not as the episode transcript.
