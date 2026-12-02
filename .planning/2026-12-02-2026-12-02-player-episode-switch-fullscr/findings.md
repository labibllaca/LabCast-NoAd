# Findings & Decisions

## Requirements

- Full player: switch episodes by horizontal swipe on the cover and by prev/next buttons.
- Transcript sheet: nearly full height, transcript list owns the space, compact refresh row.
- Targeted ad-window text: fullscreen, scrollable, tap start + end sentence to mark an ad range.
- Keep existing seek/mark/filter/search/suggestions/RSS refresh behaviour.

## Research Findings

- `TranscriptBottomSheet` uses `wrapContentHeight()` with an inner scroll, so the sheet stays small.
- `ScanProgress.sentences` carries `startMs`/`endMs`; partial text is limited to `maxLines = 3`.
- `ManualAdRange` persistence, clamping, and skip sync already exist.
- Auto-play next uses `upNextQueue`, then same-show unfinished episodes; episodes are ordered newest first.
- Scaffold snackbar is rendered under `FullPlayerScreen`, so `_sponsorSkipEvent` is invisible while the player is open.
- `addManualAdRange` silently returns on clamp-null/duplicate, so callers cannot report honest failure.
- Voz scan progress ticks rebuild `_detectedTranscriptAds` from a snapshot, which can drop a range marked mid-scan.
- `playEpisode` is async; two fast switch calls could pop two queue entries.

## Technical Decisions

| Decision | Rationale |
|----------|-----------|
| New `playerStatusMessage` flow + inline banner | Feedback must be visible above the player/dialog |
| `addManualAdRange` returns `Boolean` | Honest success/failure reporting and tests |
| Per-tick merge from persisted ranges | Manual marks survive active scans |
| Dialog keyed on episode id | Prevents writing old timestamps to a newly auto-advanced episode |
| Own button row with chevrons | Transport row is full; chapter glyphs would be ambiguous |
| Fallback end = next segment start | Predictable selectable ranges without scan sentences |

## Design and Plan

- Approved design: `docs/superpowers/specs/2026-12-02-player-episode-switch-transcript-fullscreen-design.md`
- Implementation plan: `docs/superpowers/plans/2026-12-02-player-episode-switch-transcript-fullscreen.md`
- Status: awaiting user review + execution-method choice.
