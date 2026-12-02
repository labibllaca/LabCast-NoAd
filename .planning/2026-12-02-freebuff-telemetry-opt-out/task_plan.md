# Task Plan: Freebuff Best-Effort Telemetry Opt-Out

## Goal

Disable the local ads flag and Freebuff wrapper telemetry signals while preserving online AI access, without launching the app or sending test traffic.

## Next Step

Run a failing require-only launcher assertion, then implement the approved configuration and entry-point changes.

## Current Phase

Phase 3: Implementation

## Phases

### Phase 1: Requirements & Discovery
- [x] Confirm the user wants analytics/diagnostics disabled without breaking AI features
- [x] Inspect package wrapper, installed settings, and binary strings without launching the app
- [x] Record telemetry coverage limitations
- **Status:** complete

### Phase 2: Planning & Structure
- [x] Write and receive approval for the design
- [x] Write and receive approval for the implementation plan
- [x] Choose native in-place execution
- **Status:** complete

### Phase 3: Implementation
- [x] Test launcher environment changes before editing
- [x] Set `adsEnabled` to false without changing other settings
- [x] Force `DO_NOT_TRACK=1` and blank PostHog env vars in the Freebuff entry point
- **Status:** in_progress

### Phase 4: Testing & Verification
- [x] Validate settings JSON and preserved values
- [x] Syntax-check installed entry point without launching Freebuff
- [x] Review exact target-file changes
- **Status:** complete

### Phase 5: Delivery
- [x] Report the changes and telemetry limitations
- **Status:** complete

## Decisions Made

| Decision | Rationale |
|----------|-----------|
| Use best-effort opt-out; do not block service endpoints | Keeps AI features working; no telemetry-specific endpoints were confirmed. |
| Do not run Freebuff or send test traffic | Startup/runtime capture itself could transmit data and was not necessary to apply the limited settings. |
| Work in the existing checkout, preserving unrelated changes | The project planning history records an in-place preference; user chose native execution. |
| Only modify Freebuff settings and global npm entrypoint | Minimal scope; no binary patch, networking changes, model configuration or credentials. |

## Errors Encountered

| Error | Attempt | Resolution |
|-------|---------|------------|
| Native worktree omitted approved uncommitted docs and started detached | 1 | Returned to existing in-place feature checkout, matching documented preference; left the created worktree intact. |
