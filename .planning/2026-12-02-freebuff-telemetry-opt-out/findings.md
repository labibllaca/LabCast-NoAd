# Findings & Decisions

## Requirements

- Disable analytics/diagnostics as far as can be done safely while keeping Freebuff AI access usable.
- Do not launch the app or send network test traffic.
- Preserve unrelated settings and package behavior.
- Do not overstate coverage: disabling wrapper/ad signals is not proof that compiled-binary telemetry is disabled.

## Research Findings

- Installed package is `freebuff@0.2.38`; entrypoint is `~/.local/lib/node_modules/freebuff/index.js`.
- `~/.config/manicode/settings.json` initially had `adsEnabled: true`, `mode: DEFAULT`, and `freebuffModelDefaultMigration: glm-5.3-flash-2026-09-05`.
- Wrapper `trackUpdateFailed` emits only if PostHog API key and host variables are set. It reads `CODEBUFF_POSTHOG_API_KEY`, `NEXT_PUBLIC_POSTHOG_API_KEY`, `CODEBUFF_POSTHOG_HOST`, and `NEXT_PUBLIC_POSTHOG_HOST_URL`.
- Wrapper starts the compiled binary with an environment inherited from `process.env`, so setting `DO_NOT_TRACK=1` at the npm entrypoint will pass it through.
- Installed binary is compiled. Static searches found `DO_NOT_TRACK` but no verified app-level opt-out; the string may come from bundled runtime code. No telemetry endpoint was verified from static strings. This is not proof of absence.
- Freebuff privacy policy describes prompts, code/files, agent traces, device/install identifiers, usage and advertising signals; some models/features may use submissions for AI training. Runtime data flow is unverified here.

## Technical Decisions

| Decision | Rationale |
|----------|-----------|
| Set `adsEnabled` false | Existing documented app setting for ads-related functionality; retain service configuration. |
| In `index.js`, set `DO_NOT_TRACK=1` and blank four PostHog env names before launcher main | Suppresses the known wrapper event and conveys conventional opt-out signal without blocking AI traffic. |
| Do offline checks only | Syntax and JSON can be verified without executing Freebuff or creating network traffic. |
| Current worktree remains the existing branch | Project history prefers in-place work; preserve unrelated work. |

## Issues Encountered

| Issue | Resolution |
|-------|------------|
| Temporary detached worktree did not include uncommitted task docs | Returned to existing checkout and retained the worktree instead of deleting it. |

## Resources

- Design: `docs/superpowers/specs/2026-12-02-freebuff-telemetry-opt-out-design.md`
- Plan: `docs/superpowers/plans/2026-12-02-freebuff-telemetry-opt-out.md`
- Installed settings: `~/.config/manicode/settings.json`
- Installed entrypoint: `~/.local/lib/node_modules/freebuff/index.js`
- Privacy policy: `https://freebuff.com/privacy-policy`
