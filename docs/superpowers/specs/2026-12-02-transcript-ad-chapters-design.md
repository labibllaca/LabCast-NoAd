# Transcript Ad Marks: Reliable Skipping and Derived Chapters

## Intent

Make manually marked transcript rows persist as ad intervals, skip those intervals when Auto-Skip is enabled, and show them as chapters without changing podcast-provided chapter data.

## User decision

- The marking action is the transcript row's sponsor/ad toggle.
- Marked ranges should appear as derived chapters alongside feed chapters.

## Proposed behavior

- Keep the existing transcript serialization as the source of persistence, including its sponsor marker.
- Convert marked transcript rows into intervals using transcript boundaries: a run starts at its first marked row and ends at the first following unmarked row; if no such row exists, it ends at the episode duration. Consecutive marked rows form one interval.
- Feed those intervals through the existing Auto-Skip-enabled playback path. Do not skip when Auto-Skip is off.
- Derive a `Werbung (manuell)` chapter for each interval and merge it into the chapters exposed to the UI and chapter-based playback. Do not write derived chapters back into the stored feed chapter string.
- Make the marked interval's end authoritative for skipping, even if feed chapters happen to start inside the interval.
- Refresh derived intervals and chapters immediately after a mark/unmark, and after loading an episode, rather than waiting for a new playback session.

## Boundaries and compatibility

- Preserve original feed chapters and all existing playback controls.
- Keep feed-detected sponsor chapters working as before.
- Manual chapter/interval derivation must not label unmarked transcript rows as ads merely because sponsor keyword heuristics match; explicit manual marks and automatic transcript detection remain distinguishable.
- Ignore invalid or out-of-duration timestamps. A row with no following transcript row ends at the episode duration.
- If the transcript is empty or has no valid timestamps, do not create derived chapters or skip intervals.

## Verification

- Unit-test marked-row run boundaries, adjacent marked rows, episode-end clamping, and unmarking.
- Verify the effective chapter list retains feed chapters and adds correctly ordered ad chapters without changing persisted `EpisodeEntity.chapters`.
- Verify auto-skip selects the derived interval at its start/interior, does not select it at its end, and remains disabled when Auto-Skip is off.
- Run the focused transcript/chapter/playback unit tests and the complete debug unit-test suite.

## Open implementation note

Review timestamp resolution for multiple transcript rows sharing a timestamp. If an interval would have zero duration or ambiguous boundaries, it must not produce an auto-skip interval; retain a visible chapter only when a valid end can be established.
