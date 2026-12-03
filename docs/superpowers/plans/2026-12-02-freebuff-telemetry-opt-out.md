# Freebuff Best-Effort Telemetry Opt-Out Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reduce known optional Freebuff ad and wrapper telemetry without blocking AI/service traffic or launching the app.

**Architecture:** Set the installed app's existing ads preference to false. In the global npm entry point, remove PostHog configuration from the process environment and set `DO_NOT_TRACK=1` before the launcher starts, so its wrapper telemetry is suppressed and the child inherits the standard opt-out signal. This does not guarantee the compiled binary honors that signal.

**Tech Stack:** Installed Freebuff JSON settings; Node.js CommonJS launcher; `node --check` and JSON parsing for offline verification.

**Spec:** `docs/superpowers/specs/2026-12-02-freebuff-telemetry-opt-out-design.md`

## Global Constraints

- Keep normal AI/service network access working.
- Do not launch the app or send test traffic during this change.
- Do not claim that telemetry from the compiled binary is disabled: no documented opt-out was found, and static strings containing `DO_NOT_TRACK` do not prove the application honors it.
- Changes apply to the current global installation and may be overwritten by reinstalling/updating the npm package.
- Preserve unrelated settings and package behavior.

## Review Focus

- Existing settings must survive the update; assert `mode` and `freebuffModelDefaultMigration` retain their current values.
- Setting `adsEnabled` false must not alter service connectivity configuration; assert no endpoint, proxy, or model settings are changed.
- Wrapper telemetry must not receive PostHog credentials or host; assert all four supported env names are blanked before `launcher.main()`.
- The child must inherit the opt-out signal; assert `DO_NOT_TRACK` is set to `1` before the launcher is invoked.
- The installed entry point must remain syntactically valid without launching it; run `node --check` only.

---

### Task 1: Apply the local best-effort opt-out

**Files:**
- Modify: `~/.config/manicode/settings.json`
- Modify: `~/.local/lib/node_modules/freebuff/index.js`

**Interfaces:**
- Consumes: existing JSON settings object and the wrapper's inherited `process.env`.
- Produces: `adsEnabled: false`; `DO_NOT_TRACK=1`; empty `CODEBUFF_POSTHOG_API_KEY`, `NEXT_PUBLIC_POSTHOG_API_KEY`, `CODEBUFF_POSTHOG_HOST`, and `NEXT_PUBLIC_POSTHOG_HOST_URL` before `launcher.main()` starts.

- [x] **Step 1: Update settings while preserving all other keys**

Set only `adsEnabled` to `false` in `~/.config/manicode/settings.json`. Keep its existing `mode` and `freebuffModelDefaultMigration` values unchanged.

- [x] **Step 2: Suppress wrapper analytics and signal DNT to the child**

In the installed `index.js`, before calling `launcher.main()`, set `process.env.DO_NOT_TRACK = '1'` and set the four PostHog key/host environment variables listed above to empty strings. Do not change `launcher.js`, binary contents, networking, model settings, or the npm package.

- [x] **Step 3: Verify the JSON configuration without starting Freebuff**

Run `node -e "const s=require(process.env.HOME+'/.config/manicode/settings.json'); if(s.adsEnabled!==false || s.mode!=='DEFAULT' || s.freebuffModelDefaultMigration!=='glm-5.3-flash-2026-09-05') process.exit(1)"`.

Expected: exit code 0; all existing settings remain, with only ads disabled.

- [x] **Step 4: Verify launcher syntax without starting Freebuff**

Run `node --check ~/.local/lib/node_modules/freebuff/index.js`.

Expected: exit code 0. Do not run the CLI or send a network request as a test.

- [x] **Step 5: Review the exact local diff**

Confirm only the two target files changed and that no service endpoint, binary, account credential, or project data was modified.
