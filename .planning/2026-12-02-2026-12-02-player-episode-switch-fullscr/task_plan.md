# Task Plan: Player Episode Switching + Fullscreen Selectable Ad Text

## Goal

Swipe/button episode switching in the full player, a near-full-height transcript sheet with a compact refresh row, and a fullscreen scrollable ad-window text where tapping sentences marks a manual ad range.

## Next Step

User reviews the plan and picks an execution method (native or subagent-driven).

## Current Phase

Phase 3: Implementation (blocked on plan approval)

## Phases

### Phase 1: Requirements & Discovery

- [x] Understand user intent
- [x] Identify constraints and requirements
- [x] Document findings in findings.md
- **Status:** complete

### Phase 2: Planning & Structure

- [x] Define technical approach (A: restructure sheet, fullscreen dialog, player controls)
- [x] Write design doc and builder check
- [x] Write implementation plan with tasks/tests
- **Status:** complete

### Phase 3: Implementation

- [ ] Task 1: Repository `addManualAdRange` returns Boolean
- [ ] Task 2: `combineAdIntervals` keeps manual ranges during scan ticks
- [ ] Task 3: `playerStatusMessage` + `addManualAdRangeFromTimestamps`
- [ ] Task 4: `playNextEpisode` / `playPreviousEpisode` + guard
- [ ] Task 5: `TranscriptFullscreen.kt` dialog + row helpers
- [ ] Task 6: Transcript sheet height/list/footer/scan summary
- [ ] Task 7: Player swipe + prev/next buttons + status banner
- [ ] Task 8: Version bump + full suite/build
- **Status:** pending

### Phase 4: Testing & Verification

- [ ] Full `testDebugUnitTest` and `assembleDebug` green
- [ ] Diff check and report (no device/UI test, no install unless asked)
- **Status:** pending

### Phase 5: Delivery

- [ ] Summarize behaviour changes and test results
- [ ] Offer USB install
- **Status:** pending

## Key Questions

1. ~~Snackbar visibility while player is open~~ → new `playerStatusMessage` channel + inline banner.
2. ~~Repository silently drops ranges~~ → return `Boolean`, report real outcome.
3. ~~Manual mark during Voz scan~~ → per-tick merge from persisted ranges.
4. ~~Dialog episode identity~~ → keyed on `episodeId`, closes on episode change, id check on save.
5. ~~Button placement~~ → own row under transport controls with chevrons.
6. ~~Fallback end time~~ → next segment start, last = duration (or +30 s).
7. ~~Rapid switching~~ → pending-switch guard.

## Decisions Made

| Decision | Rationale |
|----------|-----------|
| Approach A | Delivers all requested behaviour with existing sheet and repository APIs |
| New player status channel | Scaffold snackbar is covered by `FullPlayerScreen` |
| Sentence tap start/end selection | Reliable mapping to real `startMs`/`endMs`; free text selection cannot map to time |
| `combineAdIntervals` pure helper | Testable fix for scan ticks overwriting new manual ranges |
| 72dp horizontal / 20dp vertical thresholds | Matches existing collapse feel; tunable |

## Errors Encountered

| Error | Attempt | Resolution |
|-------|---------|------------|

## Notes

- Spec: `docs/superpowers/specs/2026-12-02-player-episode-switch-transcript-fullscreen-design.md`
- Plan: `docs/superpowers/plans/2026-12-02-player-episode-switch-transcript-fullscreen.md`
- JDK 21 path: `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`
