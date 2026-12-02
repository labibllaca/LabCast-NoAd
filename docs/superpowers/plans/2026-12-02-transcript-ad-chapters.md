# Transcript Ad Chapters Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make explicitly marked transcript rows persist as precise ad intervals, auto-skip reliably, and appear as derived chapters without overwriting feed chapters.

**Architecture:** Preserve explicit manual-mark state on transcript segments so heuristic sponsor matches do not become user-marked intervals. Build a pure interval/chapter projection from those marks and episode duration, then use it for playback auto-skip and the public current-chapters flow. Keep the existing episode transcript as persistence and the stored feed chapter string untouched.

**Tech Stack:** Kotlin, Android/Jetpack Compose app, Room, kotlinx.coroutines, JUnit/Robolectric.

**Spec:** `docs/superpowers/specs/2026-12-02-transcript-ad-chapters-design.md`

## Global Constraints

- Do not overwrite podcast-provided chapter data.
- Do not auto-skip when Auto-Skip is disabled.
- Keep feed-detected sponsor chapter behavior and separate timed manual ranges intact.
- Invalid or out-of-duration timestamps must not create invalid skip intervals.
- No new dependencies or database schema changes.

## Review Focus

- Heuristic sponsor text that was not manually toggled must not become an explicit ad interval.
- Consecutive marked rows must form one interval, with a valid next-unmarked-row or episode-duration boundary.
- Equal/duplicate timestamps must not create zero-duration auto-skip intervals.
- Feed chapters inside a derived ad interval must not cause chapter auto-skip to land before the ad interval ends.
- Mark/unmark must refresh both playback intervals and derived chapters immediately, without waiting for episode reload.

---

### Task 1: Preserve explicit transcript sponsor marks and derive intervals

**Files:**
- Modify: `app/src/main/java/com/example/data/TranscriptParser.kt`
- Create: `app/src/main/java/com/example/player/TranscriptAdMarkIntervals.kt`
- Test: `app/src/test/java/com/example/data/TranscriptUnmarkTest.kt`
- Test: `app/src/test/java/com/example/player/TranscriptAdMarkIntervalsTest.kt`

**Interfaces:**
- Produces `TranscriptSegment.manuallyMarked: Boolean = false`, set only when `[Sponsor Break]` is explicitly present and preserved when serializing a manually toggled segment.
- Produces `TranscriptAdMarkIntervals.fromSegments(episodeId: String, segments: List<TranscriptSegment>, durationMs: Long): List<AdSkipInterval>`.
- Runs of manually marked rows form one interval: start at the first marked timestamp and end at the first later unmarked timestamp; if absent, use duration. Clamp to duration and omit invalid/zero-duration intervals.

- [ ] **Step 1: Add parser round-trip tests**

Test that a manually toggled segment serializes with its explicit mark, reparses with `manuallyMarked == true`, and that an unmarked heuristic sponsor segment remains `manuallyMarked == false`.

- [ ] **Step 2: Run the parser test to verify the expected failure**

Run: `sh gradlew testDebugUnitTest --tests 'com.example.data.TranscriptUnmarkTest'`
Expected: FAIL because the parser does not expose explicit manual mark state.

- [ ] **Step 3: Add interval boundary tests**

Test grouping adjacent marked segments, ending at the next unmarked timestamp, clamping at episode duration, and omitting duplicate/invalid zero-length intervals.

- [ ] **Step 4: Run the interval test to verify the expected failure**

Run: `sh gradlew testDebugUnitTest --tests 'com.example.player.TranscriptAdMarkIntervalsTest'`
Expected: FAIL because the interval builder does not exist.

- [ ] **Step 5: Implement explicit mark persistence and the pure interval builder**

Do not use `isSponsor` alone as the manual mark signal because parser heuristics also set it.

- [ ] **Step 6: Run both focused tests and verify they pass**

Run: `sh gradlew testDebugUnitTest --tests 'com.example.data.TranscriptUnmarkTest' --tests 'com.example.player.TranscriptAdMarkIntervalsTest'`
Expected: PASS.

### Task 2: Integrate auto-skip and derived chapters

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastViewModel.kt`
- Modify: `app/src/main/java/com/example/player/SponsorChapterSkipTarget.kt`
- Create: `app/src/main/java/com/example/data/TranscriptAdChapterMerge.kt`
- Test: `app/src/test/java/com/example/ui/TranscriptUnmarkViewModelTest.kt`
- Test: `app/src/test/java/com/example/data/TranscriptAdChapterMergeTest.kt`
- Test: `app/src/test/java/com/example/player/SponsorChapterSkipTargetTest.kt`

**Interfaces:**
- `TranscriptAdChapterMerge.merge(feedChapters: List<PodcastChapter>, adIntervals: List<AdSkipInterval>): List<PodcastChapter>` adds sorted `Werbung (manuell)` chapters with explicit interval duration and stable IDs, retaining feed chapter entries.
- `currentChapters` composes parsed feed chapters with intervals derived from the current episode's explicitly marked transcript rows.
- `checkSponsorAndAdDetection` selects from the same derived explicit intervals instead of the fixed 45-second `isSponsor` row heuristic; remove only that obsolete manual-row skip block.
- A derived ad chapter's skip target is its interval end, even if a feed chapter begins inside it.

- [ ] **Step 1: Add chapter projection tests**

Assert feed chapters remain present and unchanged, derived ad chapters are ordered with correct start/duration, and input feed data is not mutated.

- [ ] **Step 2: Run the chapter projection test to verify the expected failure**

Run: `sh gradlew testDebugUnitTest --tests 'com.example.data.TranscriptAdChapterMergeTest'`
Expected: FAIL because the chapter merger does not exist.

- [ ] **Step 3: Add chapter skip-target regression test**

Test that a derived ad chapter with a feed chapter starting mid-ad skips to the derived interval end, not to the internal feed chapter.

- [ ] **Step 4: Run the skip-target test to verify the expected failure**

Run: `sh gradlew testDebugUnitTest --tests 'com.example.player.SponsorChapterSkipTargetTest'`
Expected: FAIL on the new derived-ad case.

- [ ] **Step 5: Integrate the projection with chapters, playback, and mark/unmark refresh**

Use the same interval derivation for both effective chapters and playback. Re-evaluate state on transcript changes and episode loads; keep the Auto-Skip guard around playback seeking.

- [ ] **Step 6: Verify focused integration tests**

Run: `sh gradlew testDebugUnitTest --tests 'com.example.data.TranscriptAdChapterMergeTest' --tests 'com.example.player.SponsorChapterSkipTargetTest' --tests 'com.example.ui.TranscriptUnmarkViewModelTest'`
Expected: PASS.

### Task 3: Full verification

**Files:** No additional files unless verification reveals a regression.

- [ ] **Step 1: Run the complete debug unit-test suite**

Run: `sh gradlew testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 2: Build the debug APK**

Run: `sh gradlew assembleDebug`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Review diff and ensure no feed chapter persistence changes**

Inspect `git diff --check` and the changed paths. Confirm no code writes derived chapters into `EpisodeEntity.chapters`.
