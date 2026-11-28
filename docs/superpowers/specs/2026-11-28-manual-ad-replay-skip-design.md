# Manual Ad Replay Skip Design

## Intent

Make saved manual ad marks skip reliably on every playback or replay when Auto-Skip is enabled, whether playback starts at the beginning or resumes at a saved position.

## Goals

- Load the persisted episode state before playback so saved manual ranges are not lost when a screen passes a stale `EpisodeEntity`.
- Reuse the existing manual-range interval creation and switch-gated playback skip path.
- Skip a marked interval if playback starts inside it or reaches it later.
- Leave marked ranges untouched during playback while Auto-Skip is disabled.

## Non-goals

- Do not change how users create, edit, or delete manual marks.
- Do not change the Auto-Skip control, its persistence, or other ad-detection sources.
- Do not add a second manual-only skip mechanism or perform UI/device tests.

## Constraints

- Keep the existing Room persistence, `ManualAdSkipSelection`, and `AutoSkipSelection` behavior.
- No new dependencies or database schema changes.
- Preserve current playback-position and manual-mark editing behavior.

## Approaches considered

1. **Reload the current episode from Room when playback starts (selected):** all playback entry points converge on the authoritative saved episode, then the existing interval path handles marked ranges. This fixes stale objects without duplicating skip logic.
2. **Add a separate manual-range check to every playback tick:** would duplicate the existing eligible-interval selection and still needs an up-to-date range list; not selected.
3. **Refresh episode objects in each screen before calling playback:** spreads persistence logic across multiple callers and leaves future entry points vulnerable; not selected.

## Behavior

- `playEpisode` resolves the passed episode ID from the repository before initializing playback, using the passed object only if the row no longer exists.
- Playback state and pre-parsed manual ad intervals use that resolved episode, so an enabled Auto-Skip skips any persisted manual range at the start position or when reached during playback.
- The existing Auto-Skip switch remains the gate; when off, playback traverses manual ranges normally.
- Existing live edits continue to update the current episode's manual intervals through the current sync path.

## Verification

- Add a regression test where a stale episode object has no manual marks but Room contains a saved range; playback setup must expose the saved eligible interval.
- Cover marked-range selection at a replay start inside a range and while playback reaches a range later, plus switch-off non-skipping behavior where practical.
- Run focused tests, the full JVM unit suite, and a debug Kotlin build. Do not run UI/device tests.
