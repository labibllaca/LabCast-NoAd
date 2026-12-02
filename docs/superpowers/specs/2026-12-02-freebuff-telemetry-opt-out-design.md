# Freebuff telemetry opt-out design

## Intent

Reduce Freebuff's optional analytics, diagnostics, and advertising signals on this Mac while preserving its online AI features.

## Goals and limits

- Disable the local `adsEnabled` setting.
- Suppress the npm wrapper's PostHog failure event for Freebuff.
- Set the conventional `DO_NOT_TRACK=1` signal for the launched binary.
- Keep normal AI/service network access working.
- Do not launch the app or send test traffic during this change.
- Do not claim that telemetry from the compiled binary is disabled: no documented opt-out was found, and static strings containing `DO_NOT_TRACK` do not prove the application honors it.
- Changes apply to the current global installation and may be overwritten by reinstalling/updating the npm package.

## Static findings

- `~/.config/manicode/settings.json` currently has `adsEnabled: true`.
- The JavaScript wrapper sends its update-failure PostHog event only if PostHog key and host environment variables are present.
- The binary contains `DO_NOT_TRACK`, but it is a compiled Bun application with bundled runtime strings; this occurrence is not evidence of an application-level opt-out.
- Static string searches found no verified product telemetry endpoint or supported diagnostics-off setting. This is a bounded search, not proof that no telemetry exists.

## Approaches considered

1. **Best-effort local opt-out (selected):** set `adsEnabled` to false, suppress wrapper PostHog telemetry, and pass `DO_NOT_TRACK=1` to the binary. Preserves service use and avoids risky endpoint blocking, but cannot guarantee the binary honors the signal.
2. **Network blocking:** block Freebuff analytics endpoints. No endpoints were confirmed from runtime traffic; blocking hosts could also break AI/service functionality, so this is not selected.
3. **No changes:** avoids modifying installed files but does not meet the requested opt-out.

## Implementation scope

Modify only `~/.config/manicode/settings.json` and the globally installed Freebuff entry point under `~/.local/lib/node_modules/freebuff`. Preserve unrelated settings and package behavior. Add environment overrides before launching the child so wrapper PostHog has no credentials/host and the child receives `DO_NOT_TRACK=1`. Verify the resulting JSON, syntax-check the entry point, and inspect the diff; do not run Freebuff or send test traffic as part of verification.
