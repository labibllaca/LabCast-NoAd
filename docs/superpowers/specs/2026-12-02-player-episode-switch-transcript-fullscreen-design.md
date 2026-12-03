# Player Episode Switching + Fullscreen Selectable Ad Text

Date: 2026-12-02
Status: awaiting approval

## Intent

Make moving between episodes in the full player fast, and turn the transcript sheet into a
large, scrollable workspace where the targeted ad-window text can be read fullscreen and any
sentence range can be marked as an ad without leaving the text.

## Goals

- Switch episodes from the full player by horizontal swipe on the cover and by prev/next buttons.
- Transcript sheet uses almost the whole screen height; the transcript list owns that space.
- The refresh area at the bottom becomes one compact row.
- Targeted ad-window text opens fullscreen, scrolls, and supports tap-start / tap-end sentence
  selection that saves a real manual ad range.
- Keep existing behaviour: tap a transcript row seeks and closes the sheet, Mark Ad per segment,
  Ads Only filter, search, AI suggested ads, RSS transcript refresh.

## Non-Goals

- No full-episode transcription; the scan still only covers predicted ad windows.
- No free-form text selection mapped to time (unreliable); selection is sentence/segment based.
- No new queue management UI; existing Up-Next queue is only consumed by Next.
- No changes to skip logic, Voz scanning, or transcript parsing.

## Constraints

- `ScanProgress.sentences` carries `startMs`/`endMs`; scan text without sentences is possible only
  transiently, so fall back to plain selectable text without ad marking.
- `ManualAdRange` persistence and skip sync already exist (`PodcastRepository.addManualAdRange`,
  `PodcastViewModel.syncManualAdRanges`); new UI must reuse them, including duration clamping.
- Episodes are ordered newest first (`publishTimestamp DESC`).
- Unit tests only (Robolectric/JVM); no device or UI test run unless requested.
- Bump installable version for the change.

## Approaches

- **A (chosen):** Restructure the existing sheet (fixed ~92% height, list `weight(1f)`, compact
  footer, compact scan summary + fullscreen dialog). Add swipe + prev/next buttons in the player.
  Reuses existing sheet and manual-range plumbing; medium change, low navigation risk.
- **B:** Separate fullscreen transcript screen with its own route. Cleaner long-term but needs new
  navigation, back handling, and state plumbing; more work than the request needs.
- **C:** Minimal: taller sheet, expand icon on the scan text, buttons-only episode switching.
  Cheapest, but does not deliver swipe switching or a genuinely compact lower area.

A is chosen: it delivers every requested behaviour with the existing sheet and repository APIs.

## Design

### 1. Episode switching in `FullPlayerScreen`

- ViewModel additions:
  - `playNextEpisode()`: pop the first entry of `upNextQueue` and play it; otherwise pick the same
    show's first unfinished episode from `episodes` that is not the current one (same rule as
    auto-play), then any unfinished episode; no-op with a status message when nothing is found.
  - `playPreviousEpisode()`: same-show list, index of the current episode + 1 (older), regardless
    of completion; no-op with a status message when there is no older same-show episode.
  - Both call the existing `playEpisode(episode, openPlayer = true)` and log to the sync log.
  - Re-entrancy guard: a pending switch episode id is set synchronously before `playEpisode` and
    cleared at the start of `playEpisode`'s coroutine; repeated swipes/presses during that window
    are ignored, so a queue entry cannot be popped twice.
- Artwork gesture: replace the vertical-only detector with one drag detector that accumulates
  dx/dy; on drag end, vertical dominates and dy > 20 → collapse (unchanged), horizontal dominates
  and |dx| > 72dp → left = next, right = previous. No gesture fires for short drags.
- Layout: a new compact row below the transport controls with two small outlined buttons,
  `‹ Folge` and `Folge ›` (test tags `player_prev_episode`, `player_next_episode`). They use
  left/right chevrons, not the chapter glyphs, so chapter skipping stays unambiguous. The
  transport row keeps its five controls unchanged.
- Feedback: the Scaffold snackbar sits under `FullPlayerScreen`, so `_sponsorSkipEvent` is not
  visible while the player is open. Add `playerStatusMessage: StateFlow<String?>` with
  `clearPlayerStatusMessage()`; the player shows it as a small auto-hiding inline banner above the
  controls, and the fullscreen dialog shows it above its action row. Switch results, no-ops, and
  manual-range save results use this channel. `_sponsorSkipEvent` remains untouched.

### 2. Transcript sheet layout (`TranscriptBottomSheet`)

- Content column: `fillMaxHeight(0.92f)` in portrait (landscape keeps the existing capped
  `sheetModifier`), so the sheet is a workspace, not a peek.
- Header unchanged (title, sponsor count, refresh icon, close).
- Scan card becomes one compact block: status line (ellipsized), thin progress bar while scanning,
  counts line, and a `Volltext` button (`testTag scan_full_text_button`). The 3-line partial text
  is removed from the card; it lives in the fullscreen viewer.
- Search row + Ads Only chip unchanged.
- Segment list: `Modifier.weight(1f).verticalScroll(...)` so it scrolls inside the sheet instead of
  growing it; row heights stay content-driven (`heightIn(min = 64.dp)`, no fixed text-length height).
- Footer: one compact row (icon + "Skript aus RSS-Feed" + small `Transkript aktualisieren`
  TextButton, `testTag refresh_transcript_footer`), always visible below the list.
- Empty state: same compact row style instead of the large centered card.

### 3. Fullscreen ad-window text (`ScanTextFullscreenDialog`)

- Opened from `Volltext`; `Dialog` with `usePlatformDefaultWidth = false`, full-screen `Surface`
  using theme colours, status/navigation bar padding.
- Content source: `scanProgress.sentences` when present, otherwise the episode's transcript
  segments, otherwise plain `scanProgress.text` in a `SelectionContainer`.
- Transcript-segment fallback rows derive their end from the next segment's start; the last row
  ends at the episode duration (or start + 30 s when duration is unknown). Scan sentences use their
  own `startMs`/`endMs`.
- Rows show timestamp + text. Tap behaviour: first tap sets start (accent border/background), second
  tap sets end (range highlighted, start/end labels visible). Tapping before the current start
  resets the start; tapping the same row clears the end. `Auswahl löschen` resets.
- Dialog state is keyed on `episodeId`; when the playing episode changes, the selection resets and
  the dialog closes. `addManualAdRangeFromTimestamps(episodeId, startMs, endMs)` verifies the id
  still matches `_currentPlayingEpisode` before writing.
- Bottom action: `Als Ad markieren` (enabled only with start < end) clamps to the episode duration,
  persists via `repository.addManualAdRange`, calls `syncManualAdRanges`, and emits a status message
  through `playerStatusMessage`. On success it clears the selection and keeps the dialog open so
  another range can be marked.
- `PodcastRepository.addManualAdRange` changes to return `Boolean` (false when the range is clamped
  away, inverted, or already present). The ViewModel reports the real outcome instead of claiming
  success; existing call sites and tests are updated.
- Marking while the Voz scan is still running must not lose the range: the scan progress callback
  rebuilds `_detectedTranscriptAds` from the currently persisted `manualAdRanges` each tick instead
  of the snapshot taken when metadata refresh started. `VozScanController` is not touched.
- Header shows source label ("Gezielte Ad-Fenster" vs "Skript") and the count of manual ranges on
  the episode.
- Dialog is read-only regarding transcript edits; ad marking only creates manual ranges.

### 4. Tests

- `ManualAdRangeViewModelTest`: add from timestamps persists, clamps beyond duration, rejects
  inverted/empty range and reports failure when the repository drops it, and updates
  `_detectedTranscriptAds` via sync.
- `ManualAdRangeRepositoryTest`: `addManualAdRange` returns true only when the range is stored.
- `EpisodeSwitchViewModelTest`: next uses queue first, next falls back to same show, previous picks
  the older same-show episode, rapid repeat calls are ignored, no-ops set a status message.
- `TranscriptFullscreenTest` (Robolectric Compose): open dialog from the scan card, tap two rows,
  `Als Ad markieren` writes the expected range; footer and list exist in the sheet.
- Full `testDebugUnitTest` and `assembleDebug` with JDK 21; optional USB install after approval.

## Open Builder Calls

- Swipe threshold 72dp and vertical collapse threshold unchanged at 20dp: tunable constants.
- Footer copy in German to match the existing sheet; sheet internals otherwise keep current wording.
- Inline player status banner auto-hides after ~2.5 s; exact copy follows existing German/English
  mix in the player.

