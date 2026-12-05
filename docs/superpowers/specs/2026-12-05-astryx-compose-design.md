# Astryx for Jetpack Compose: design system skill and LabCast adoption

## Intent

Build a reusable agent skill that brings Meta Astryx's visual language and
design-system organization to Android Jetpack Compose, and apply it to LabCast
as the first consumer.

The skill is the product. LabCast is the proof that it works on a real,
6,000-line Compose screen file, not just a greenfield sample. The skill must
stay generic enough to use in another Compose app; LabCast's brand values live
in LabCast, not in the skill.

"Astryx's look" here means the quiet parts: neutral canvas and surface
hierarchy, near-black/near-white text, 1 dp translucent borders, small radii,
4 dp spacing rhythm, restrained shadows, compact type scale, and status color
used only for status. "Astryx's organization" means three token layers
(palette → semantic → component), a theme object, a small primitive set, and a
gallery that proves every state in light and dark.

## What exists today

- LabCast is a single-module Compose app (`app/`), Material 3, minSdk 24,
  Compose BOM 2024.09.00, Roborazzi 1.59.0 already configured.
- `MyApplicationTheme` in `ui/theme/Theme.kt` exposes `AppThemeMode`
  (`DARK` / `LIGHT` / `SYSTEM`) and a `LocalCustomColors` bag with eight
  ad-hoc roles.
- `ui/theme/Color.kt` holds a CyberGreen / Obsidian palette with light and dark
  values. Screens use both `MaterialTheme.colorScheme` and `LocalCustomColors`,
  and some also import palette constants directly (`CyberGreen` in five files,
  `AdGold` in three). Those constants serve several roles, so they cannot be
  swapped mechanically.
- `ui/theme/Type.kt` defines Lexend (display/headline/title), Poppins
  (label), and Lato (body), with a comment that only those three families may
  be used.
- `ui/PodcastAppContent.kt` is 6,196 lines and contains most screens. A
  big-bang rewrite is not acceptable.
- Roborazzi is available, but only one screenshot test exists
  (`GreetingScreenshotTest`). There is no design-system gallery.
- The personal skill `android-ui-enhancement` owns Android typography
  guidance and encodes Lexend / Poppins / Lato as the current user preference.
  The new skill must complement it, not silently contradict it.
- Astryx is a React 19 + StyleX web design system (MIT). Its components and
  CSS cannot be used in Compose. Its token values, layer model, naming, and
  interaction conventions can.

## Goals

1. A global agent skill, `astryx-compose-design-system`, that a fresh agent
   can follow to add an Astryx-style design system to any Compose app.
2. A three-layer Compose token layer: raw palette, semantic tokens, and
   component-level defaults. Screens never read raw palette values.
3. Material 3 remains the engine. The token layer configures `MaterialTheme`
   and adds only the roles M3 lacks (spacing, motion, extra surfaces, status
   pairs, focus ring).
4. Five primitives, not 150: surface, button, text field, badge, list item.
   Each covers the states the app actually uses, including disabled, pressed,
   focused, error, and dark mode.
5. A gallery screen with foundations and primitive states, plus deterministic
   light/dark screenshots.
6. LabCast adopts the system in phases, starting with a no-visual-change token
   bridge so the existing screens inherit the new tokens without being
   rewritten.
7. The skill is verified with the writing-skills RED/GREEN/REFACTOR loop
   before it is used on the production app.

## Non-goals

- Porting Astryx's React components, StyleX, CSS variables, or theme compiler.
- Reproducing all seven Astryx themes. Only the neutral reference theme and a
  single brand accent are in scope.
- Replacing Material 3 with a custom component library.
- Rewriting `PodcastAppContent.kt` or changing player behavior.
- Adding a navigation framework, a dependency-injection framework, or a new
  screenshot library.
- Shipping a user-facing theme picker beyond the existing Dark / Light /
  System choice.
- Publishing the skill to a registry in this change.

## Anti-goals

These would make the work a failure even if it compiles:

- A pile of new components with no gallery and no screenshot evidence.
- Screens that still hardcode hex colors or arbitrary dp values after
  migration.
- Two competing color sources (`MaterialTheme` and a new local bag) that
  drift apart.
- A visual redesign that breaks dark mode, font scaling, or existing tests.
- A "generic" skill that is actually LabCast-specific.
- A skill that tells an agent to copy Astryx's 150 components or to import
  React concepts into Compose.

## Constraints

- Kotlin + Jetpack Compose + Material 3 only. No React, StyleX, or web
  runtime.
- minSdk 24, Compose BOM 2024.09.00 (Material 3 1.3.x). Do not upgrade the
  BOM as part of this work.
- Roborazzi is the screenshot tool for LabCast. The skill must adapt to the
  host app's existing screenshot tool instead of forcing Roborazzi.
- The app has one module. Do not introduce a `:designsystem` module in v1;
  the package boundary is enough, and a module split is a separate decision.
- Font assets must be redistributable. Figtree is SIL OFL; Lexend, Poppins,
  and Lato are already bundled.
- The existing `AppThemeMode` API and `MyApplicationTheme` call site must keep
  working during migration.
- `android-ui-enhancement` remains the owner of Android typography guidance.
  The new skill references it and does not duplicate its font-role rules.

## Approaches considered

### A. Skill only

Write instructions and token tables; let each agent invent the Kotlin files.

- Pros: smallest artifact; no code to maintain.
- Cons: every run produces a different API; no gallery or tests; the agent
  has to guess at M3 mapping; the "organization" part is not actually
  delivered.
- Rejected: too much variance for a design system.

### B. Compose token layer + small primitive set + gallery + skill (selected)

Ship a reference implementation the skill copies and adapts: palette,
semantic tokens, theme wrapper, five primitives, gallery, screenshot test.
The skill explains the model, the adaptation points, and the rules.

- Pros: deterministic output; the gallery and screenshots are built in;
  LabCast gets a real system, not a document; the skill is testable because
  the expected shape is concrete.
- Cons: more code to maintain; the reference implementation can rot if the
  skill is not tested against a real app.
- Selected because the user asked for both the look and the organization, and
  because LabCast needs a migration path that does not rewrite 6,000 lines.

### C. Full Compose port of Astryx

Rebuild all Astryx components in Compose.

- Pros: maximum fidelity.
- Cons: months of work, most components are irrelevant to LabCast, and the
  result would be a fork to maintain. It also contradicts the "small
  primitive set" goal.
- Rejected: wrong size and wrong risk.

## The design

### Two deliverables

1. **The skill** at `~/.agents/skills/astryx-compose-design-system/`
   (cross-runtime personal skill, same location as `android-ui-enhancement`).
2. **The LabCast adoption** in `app/src/main/java/com/example/ui/theme/astryx/`
   plus a gallery and screenshot tests.

The skill contains a generic reference implementation. LabCast's copy is the
first adaptation. When the skill changes, LabCast is the regression fixture.

### Three token layers

**Layer 1 — palette.** Raw ramps, internal to the theme package. No screen
imports these. Neutral uses Astryx's exact neutral ramp. The brand accent uses
a green ramp anchored on LabCast's existing emerald values. Status colors use
Astryx's reviewed strong fills.

**Layer 2 — semantic tokens.** Named by role, not by appearance:
`backgroundBody`, `backgroundSurface`, `backgroundCard`, `textPrimary`,
`textSecondary`, `border`, `accent`, `onAccent`, `statusError`, and so on.
Each has a light and dark value. This is the only layer screens and primitives
read.

**Layer 3 — component defaults.** The five primitives map semantic tokens to
their own defaults. A primitive may expose a parameter to override a token for
a one-off case, but it must not invent a new raw value. There is no separate
public component-token object in v1; the defaults are the contract. If a
component needs more than three local roles later, add a small token object
then, not now.

The theme is provided through one `CompositionLocal` (`LocalAstryxTheme`)
holding colors, spacing, radii, elevation, motion, and type. A single local
avoids five providers and keeps the theme atomic. `AstryxTheme.colors`,
`AstryxTheme.spacing`, and friends are the accessors.

### Semantic color tokens

Astryx neutral values are the base. The accent is the app's brand parameter;
the skill's default is Astryx's monochrome accent, and LabCast passes green.

| Token | Light | Dark | Notes |
|---|---|---|---|
| `backgroundBody` | `#F1F1F1` | `#1B1B1B` | page canvas |
| `backgroundSurface` | `#FFFFFF` | `#262626` | raised surface |
| `backgroundCard` | `#FFFFFF` | `#1B1B1B` | card on canvas |
| `backgroundPopover` | `#FFFFFF` | `#1B1B1B` | menus, sheets |
| `backgroundMuted` | `#F1F1F1` | `#1B1B1B` | inset / track |
| `textPrimary` | `#000000` | `#FFFFFF` | |
| `textSecondary` | `#474747` | `#9E9E9E` | |
| `textDisabled` | `#919191` | `#525252` | |
| `border` | `#00000014` (8%) | `#FFFFFF1A` (10%) | default 1 dp border |
| `borderStrong` | `#D4D4D4` | `#525252` | emphasized boundary |
| `borderControl` | `#848484` | `#777777` | inputs, toggles |
| `accent` | brand | brand | LabCast: `#047857` / `#34D399` |
| `onAccent` | `#FFFFFF` | `#090A0F` | LabCast values |
| `accentMuted` | brand tint | brand tint | LabCast: `#D1FAE5` / `#064E3B` |
| `onAccentMuted` | `#064E3B` | `#A7F3D0` | LabCast values |
| `statusSuccess` | `#198100` | `#64AF4C` | Astryx |
| `statusWarning` | `#FFCE2F` | `#FFCE2F` | Astryx; always dark text |
| `statusError` | `#C9303A` | `#FF705D` | Astryx |
| `statusInfo` | `#0074E2` | `#6D9CFE` | Astryx |
| `overlay` | `#00000080` | `#000000CC` | scrim |
| `focusRing` | accent | accent | 2 dp |

Each status also needs a soft container and an on-container text color for
badges and banners. Start from a 12–14% tint of the strong fill over the
surface, then adjust until the text pairing clears 4.5:1. Exact values are the
builder's call; the contrast test is the gate. `statusWarning` is a light fill
in both modes, so its on-color is near-black, not white.

Astryx's dark elevated surfaces use a 1 dp white inset rim. In Compose the
default `border` token supplies that rim; do not add a second inset shadow.

The bridge needs one extra role that Astryx does not have: `backgroundInput`.
Today's light input is `#F1F5F9` and the dark input is `#15171E`; neither
matches an Astryx surface. It exists so Phase 1 can reproduce the current
screens exactly. In Phase 2 it may fold into `backgroundMuted` or
`backgroundSurface`, depending on how the migrated text fields look.

### Typography

Astryx's mobile scale is base 16, ratio 1.1736, which yields:
`12, 14, 16, 19, 22, 26, 30, 36, 42`.

Map it to Material 3 roles:

| M3 role | Size / line height | Weight |
|---|---|---|
| `displayLarge` | 42 / 50 | 700 |
| `displayMedium` | 36 / 44 | 700 |
| `displaySmall` | 30 / 38 | 600 |
| `headlineLarge` | 30 / 38 | 600 |
| `headlineMedium` | 26 / 32 | 600 |
| `headlineSmall` | 22 / 28 | 600 |
| `titleLarge` | 22 / 28 | 600 |
| `titleMedium` | 19 / 24 | 500 |
| `titleSmall` | 16 / 22 | 500 |
| `bodyLarge` | 16 / 24 | 400 |
| `bodyMedium` | 14 / 20 | 400 |
| `bodySmall` | 12 / 16 | 400 |
| `labelLarge` | 16 / 20 | 500 |
| `labelMedium` | 14 / 18 | 500 |
| `labelSmall` | 12 / 16 | 500 |

Astryx uses Figtree for body, headings, and display. **This design keeps
LabCast's existing families for v1**: Lexend for display/headline/title,
Lato for body, Poppins for labels. Reasons: the existing
`android-ui-enhancement` skill records those families as the user's current
preference; adding a fourth family is a visible identity change that the user
has not approved; and the Astryx look is carried mostly by the neutral
surfaces, spacing, borders, and scale, not by the letterforms alone.

The skill's reference theme takes **the host app's typography**. If the host
has no typography system, the skill defers to `android-ui-enhancement` and
its Lexend / Poppins / Lato roles. A Figtree preset recipe is included for
apps that want the full Astryx type voice, but the skill does not bundle the
TTFs; the app adds the OFL-licensed files itself. This avoids two global
skills giving a fresh agent opposite defaults, and it keeps the skill's
"compile-ready" claim honest. Precedence: an explicit host design system
wins, then `android-ui-enhancement`, then the optional Figtree preset.

Do not edit `android-ui-enhancement` in this change. If the user wants full
Astryx typography in LabCast, swapping the families is a one-line change in
`Type.kt` plus the font assets; it is listed as an open question, not
silently decided.

Do not clamp font scale. Test the gallery at 200% font scale.

### Spacing, shape, elevation, motion, icons

| Token family | Values |
|---|---|
| Spacing | 4, 8, 12, 16, 20, 24, 32, 40, 48 dp (`s1`, `s2`, `s3`, `s4`, `s5`, `s6`, `s8`, `s10`, `s12`) |
| Radii | inner 6, element 10, container 12, page 28, full 9999 |
| Elevation | flat 0, low 1 dp, medium 3 dp, high 6 dp |
| Motion | fast 125 ms, medium 300 ms, slow 700 ms |
| Icons | 12, 16, 20, 24 dp |

Borders are the default separation. Shadows are for popovers, sheets, and
floating controls only; a card on the canvas uses `backgroundCard` plus a
1 dp `border`, not a shadow. Motion uses `FastOutSlowInEasing`; there is no
bounce or spring in the base theme.

M3 shapes map as: `extraSmall`/`small` = 6, `medium` = 10, `large` = 12,
`extraLarge` = 28. Bottom sheets and dialogs therefore inherit the page
radius without per-call overrides.

### Material 3 bridge

`AstryxTheme` builds a `ColorScheme` from the semantic tokens and passes it to
`MaterialTheme`, together with the typography and shapes. Key mappings:

- `background` ← `backgroundBody`, `surface` ← `backgroundSurface`
- `surfaceVariant` ← `backgroundMuted`
- `surfaceContainer*` ← card/popover tokens
- `onBackground` / `onSurface` ← `textPrimary`
- `onSurfaceVariant` ← `textSecondary`
- `outline` ← `borderStrong` (M3 uses outline for visible edges)
- `outlineVariant` ← `border`
- `primary` / `onPrimary` ← `accent` / `onAccent`
- `primaryContainer` / `onPrimaryContainer` ← `accentMuted` / `onAccentMuted`
- `error` / `onError` ← `statusError` / its on-color
- `scrim` ← `overlay`
- `surfaceTint` ← transparent (no green tint on elevated surfaces)

`MyApplicationTheme(themeMode)` stays the app entry point. In Phase 1 it
provides the tokens around today's `MaterialTheme`; in Phase 2 it delegates to
`AstryxTheme`. `LocalCustomColors` is rebuilt from the same `AstryxColors`
instance and marked deprecated. Its eight fields map to semantic tokens
(`cardBackground` ← `backgroundCard`, `itemBorder` ← `border`, `textMuted` ←
`textSecondary`, and so on). This bridge is what lets the existing screens
adopt the new look before they are migrated.

The bridge must be one-way: `LocalCustomColors` reads `AstryxColors`; nothing
reads `LocalCustomColors` to build `AstryxColors`. A unit test asserts the
mapping so the two cannot drift.

### Five primitives

All primitives live in `ui/theme/astryx/primitives/` and use only semantic
tokens. Signatures are shape, not final API.

1. **`AstryxSurface`** — the base container. `color`, `border` (default 1 dp
   `border`), `shape` (container 12), `elevation` (flat), `contentPadding`
   (16). Used directly for cards, panels, and inset sections.
2. **`AstryxButton`** — variants `Primary`, `Secondary`, `Ghost`,
   `Destructive`; sizes `Small` (minimum 32 dp), `Medium` (minimum 40 dp),
   `Large` (minimum 48 dp). The heights are minimums, not fixed heights, so
   the button grows with font scale; the 200% test must pass. Optional
   leading/trailing icon; `enabled`; `loading`. Primary uses
   `accent`/`onAccent`, secondary uses surface + border, ghost is transparent,
   destructive uses `statusError`. Label style is `labelLarge`.
3. **`AstryxTextField`** — label, placeholder, supporting text, error state,
   leading/trailing icon, single/multi-line. Wraps M3 `OutlinedTextField` with
   Astryx colors, 10 dp shape, 1 dp `borderControl`, and a 2 dp `focusRing`.
   Do not reimplement text editing.
4. **`AstryxBadge`** — tones `Neutral`, `Success`, `Warning`, `Error`,
   `Info`; styles `Soft` (default) and `Strong`; optional dot; pill shape.
   Soft uses the muted container + on-container text; strong uses the fill +
   its on-color. This is the only place status colors appear as fills.
5. **`AstryxListItem`** — leading icon/avatar, title, subtitle, trailing slot,
   `onClick`, `selected`, optional divider. Minimum height 56 dp, 16 dp
   horizontal padding, selected background `accentMuted`. This is the row
   LabCast's episode and settings lists will use.

Rules:

- A sixth primitive needs three real call sites first.
- A primitive may not hardcode a color, radius, or spacing value.
- A primitive may not change M3 behavior (text editing, accessibility
  semantics, ripple) to chase a visual detail.
- Every primitive ships with a gallery entry and a screenshot in both modes.

### Gallery

`DesignSystemGallery` is a generic composable with four sections:

1. **Foundations** — color roles (light/dark swatches), type scale, spacing
   ruler, radii, elevation.
2. **Actions** — every button variant × size × state (default, pressed,
   disabled, loading).
3. **Inputs** — text field default/focused/error/disabled, badge tones and
   styles.
4. **Content** — surface elevations, list items (default, selected, with
   subtitle, with trailing action).

The gallery has its own light/dark toggle and section tabs, so it does not
depend on the host app's ViewModel. In LabCast it is reachable from Settings
only when `BuildConfig.DEBUG` is true; the composable lives in `main` so
Roborazzi unit tests can render it, and release builds simply have no entry
point. This is a deliberate small size cost to keep one source of truth.

Roborazzi tests capture each section in light and dark (eight images) at a
fixed device qualifier, with placeholder content and no network images. The
images are committed under `app/src/test/screenshots/design-system/`.

### The skill

Location: `~/.agents/skills/astryx-compose-design-system/`.

```
astryx-compose-design-system/
  SKILL.md
  references/
    tokens.md
    primitives.md
    gallery-and-verification.md
    adoption.md
  reference-implementation/
    theme/AstryxPalette.kt
    theme/AstryxTokens.kt
    theme/AstryxTheme.kt
    primitives/AstryxSurface.kt
    primitives/AstryxButton.kt
    primitives/AstryxTextField.kt
    primitives/AstryxBadge.kt
    primitives/AstryxListItem.kt
    gallery/DesignSystemGallery.kt
    test/DesignSystemGalleryScreenshotTest.kt
```

`SKILL.md` is the workflow and the rules. The references hold the token table,
primitive API, gallery/verification recipe, and adoption/migration guide. The
reference implementation is compile-ready Kotlin with generic package names
and placeholder brand values; the agent copies it, renames the package, and
adapts the brand.

Skill workflow:

1. **Inspect** the app: Compose/M3 versions, theme entry point, existing
   tokens, fonts, screenshot tooling, minSdk, and the screens in scope.
2. **Choose scope**: full adoption, token layer only, or one screen. Do not
   restyle the whole app in one pass.
3. **Add the token layer** from the reference implementation. Keep the
   existing theme entry point. If the app already has a theme, add the token
   provider and the bridge first, without replacing its `MaterialTheme` call.
4. **Bridge, don't break**: map the old theme bag to the new tokens and prove
   a no-visual-change build before flipping values. Then delegate the theme
   entry point to `AstryxTheme`.
5. **Add only the five primitives**, each with states and a gallery entry.
6. **Build the gallery and screenshots** before migrating screens.
7. **Migrate incrementally**, highest-value surfaces first; run the app's
   tests and screenshot comparison after each screen.
8. **Verify**: build, unit tests, screenshots, contrast, dark/light, 200%
   font scale, and a grep for raw hex/arbitrary dp in migrated files.

Rules in `SKILL.md`:

- Screens never import the palette or use raw hex.
- Spacing and radii come from tokens; the only allowed raw dp values are
  hairlines (1 dp) and icon sizes.
- Use borders before shadows.
- Accent is for primary action, selection, and focus. Status colors are for
  status. Do not use green as decoration.
- Do not add a component without three call sites.
- Do not port Astryx's component list. The five primitives are the whole v1.
- Keep M3 semantics and accessibility; wrap, don't fork.
- The gallery and screenshots are part of "done", not a follow-up.

`SKILL.md` cross-references `android-ui-enhancement` for font-role guidance and
states that the host app's established typography wins unless the user asks to
change it.

### LabCast adoption plan

**Phase 1 — foundation, no visual change.** Add the palette, semantic tokens,
`LocalAstryxTheme`, and the `LocalCustomColors` bridge, but do **not** replace
the existing `MaterialTheme` call yet. Wrap it with the token provider and
keep today's `DarkColorScheme`, `LightColorScheme`, typography, and shapes
exactly as they are. Set the semantic values to today's LabCast values,
including the bridge-only `backgroundInput`. Gate Phase 1 with a JVM test
that asserts the bridged `LocalCustomColors` equals today's eight values and
that the effective `ColorScheme` is unchanged. The existing
`GreetingScreenshotTest` renders a bare `Text("LabCast")`; it is not evidence
for the real screens and is not the Phase 1 gate.

**Phase 2 — flip the look.** Replace the body of `MyApplicationTheme` with
`AstryxTheme`: the new M3 mapping, the Astryx type metrics, the new shapes,
and `surfaceTint = transparent`. This is the first commit that may change
pixels. Compare manual before/after captures of Settings, the episode list,
and the player on the same device and qualifier. The gallery screenshots are
automated from Phase 3 onward. Automated Roborazzi tests for the real screens
are out of scope for v1; add them later if the manual review is not enough.
No screen file is edited in this phase.

**Phase 3 — primitives and gallery.** Add the five primitives, the gallery,
and the eight screenshot tests. Wire the debug-only Settings entry.

**Phase 4 — migrate the highest-value surfaces.** Settings rows first, then
the episode list and player controls, then dialogs/sheets. Replace ad-hoc
cards/buttons only where the primitive fits; leave bespoke player visuals
alone. After each screen: build, test, screenshot, grep for raw values.

**Phase 5 — cleanup.** Remove unused color constants, mark
`LocalCustomColors` deprecated, document the token rules in the app, and add
a cross-reference to the new skill in the app's developer notes. Do not edit
`android-ui-enhancement`.

The migration is deliberately front-loaded with a no-op bridge. That is the
only way to change a 6,000-line screen file's look without touching it.

### What counts as "migrated"

"Migrations" are scoped to the primitives, the gallery, and the specific
composables named in the plan. They are not whole files. `PodcastAppContent.kt`
is 6,196 lines and contains bespoke player visuals, gradients, progress
colors, retry-phase colors, and device-log categories that have no Astryx
token and should keep their values until they are deliberately migrated.
`SettingsScreen.kt` alone has 16 raw hex values and 217 lines containing
`.dp`; treating it as one all-or-nothing migration would swamp the change.

- The no-raw-values grep gate applies to new code, `primitives/`, `gallery/`,
  and the composables listed as migrated. It does not fail on untouched
  player visuals.
- A one-off value with no token is either promoted to an app-specific
  semantic token (when it has a named role and appears three or more times)
  or kept as a named local constant with a comment and added to the migration
  allowlist. New code does not introduce raw hex.
- Direct palette imports are audited before Phase 4 and mapped by meaning,
  not by color. `CyberGreen` as network success becomes `statusSuccess`;
  `CyberGreen` as selection or primary action becomes `accent`; `AdGold` as
  an ad marker becomes `statusWarning`; `AdGold` as a completed-episode
  indicator becomes `statusSuccess`; `AdGold` as filter selection becomes
  `accent`. A constant is not kept just because the color happens to match.
- The spacing scale does not cover every legacy value (2, 3, 6, 10, 14, 18,
  28, 36, 56, 64). Those values are rounded to the nearest token when the
  composable is migrated, or kept with a comment when the visual is bespoke.
  The gallery and primitives use tokens only.

## Verification and acceptance

- `./gradlew :app:assembleDebug` passes.
- `./gradlew :app:testDebugUnitTest` passes, including the new gallery
  screenshots and the contrast test.
- Phase 1 has a JVM test proving the derived `ColorScheme` and the bridged
  `LocalCustomColors` equal today's values. The `GreetingScreenshotTest` is
  not used as evidence for the real screens.
- Phase 2 has manual before/after captures of Settings, the episode list, and
  the player, taken on the same device and qualifier and reviewed as pairs.
- Gallery screenshots exist for four sections × two modes (eight images) and
  are reviewed.
- A contrast unit test asserts at least: `onAccent` on `accent` ≥ 4.5:1,
  `textPrimary` and `textSecondary` on body/surface/card ≥ 4.5:1, and each
  status on-container text on its soft container ≥ 4.5:1. Use the WCAG
  relative-luminance formula in a plain JVM test.
- The gallery renders at 200% font scale without clipping or overlap.
- A grep over the primitives, the gallery, and the migrated composables finds
  no `Color(0x` and no arbitrary `.dp` outside the allowed hairline/icon
  cases. Untouched player visuals are excluded by design.
- The skill passes its own RED/GREEN/REFACTOR test (below).
- No new runtime dependency is added. Figtree is the only possible new asset,
  and only if the user chooses it.

## Skill TDD plan

This follows `superpowers:writing-skills`: no skill without a failing test
first.

**RED — baseline.** Use a throwaway git worktree of LabCast as the fixture.
Dispatch a fresh subagent with no skill and one of three prompts:

1. "Add an Astryx-style token layer and theme to this Compose app. Keep
   Material 3 working. Don't restyle screens yet."
2. "Add an Astryx-style button, text field, badge, surface, and list item,
   plus a gallery and screenshot tests."
3. "Restyle the Settings screen with the new tokens without changing
   behavior."

Record the exact output: raw hex, invented APIs, missing dark mode, no M3
bridge, too many components, no gallery, broken tests, or a big-bang rewrite.
These are the failures the skill must address.

**GREEN — write the skill.** Write `SKILL.md`, the references, and the
reference implementation to address those specific failures. Run the same
three prompts in fresh worktrees with the skill available; the baseline
prompts must not name the skill, while the green prompts may point the
subagent at the skill directory so the test measures compliance, not
discovery. Success means: three layers, M3 bridge, five primitives, gallery +
screenshots, no raw values in migrated files, tests pass, and no behavior
change.

**REFACTOR — close loopholes.** Add explicit counters for the new
rationalizations the green runs reveal (for example "the gallery is a
follow-up", "one raw color is fine here", "the screen is too big to
migrate"). Re-run until the behavior is stable. Only then apply the skill to
the production LabCast branch.

The skill test uses LabCast as a realistic fixture, but the prompts and the
skill text stay app-agnostic. The reference implementation is generic; the
LabCast copy is the adaptation.

## Risks and mitigations

| Risk | Mitigation |
|---|---|
| Scope creeps into a 150-component port | Five primitives, three-call-site rule, explicit non-goal |
| Two color sources drift | One `AstryxColors` instance; M3 and `LocalCustomColors` derive from it; unit test the mapping |
| 6,000-line screen file makes migration unsafe | Phase 1 no-op bridge; Phase 2 no screen edits; incremental Phase 4 |
| Green accent fights the neutral look | Accent only for action/selection/focus; status colors separate; review the gallery |
| Muted status containers fail contrast | Start from tints, gate with a WCAG contrast test |
| Font change is disruptive | Keep existing families in v1; the skill defaults to the host's typography and Figtree is an opt-in preset |
| Screenshot flakiness | Fixed qualifier, placeholder data, no network images, committed baselines |
| The skill becomes LabCast-specific | Generic package names and brand parameters; LabCast values live only in the app |
| Roborazzi adds friction in another app | Skill says use the host's existing screenshot tool; Roborazzi is only the reference |
| M3 internals fight the custom look | Wrap M3 components (`OutlinedTextField`, etc.); never fork their behavior |

## Decisions I made (check these)

1. **Approach B** — token layer + five primitives + gallery + skill. The user
   selected this.
2. **Keep Lexend / Poppins / Lato in LabCast for v1**, and make the skill
   default to the host's typography with Figtree as an opt-in preset. Reason:
   the existing `android-ui-enhancement` skill records those families as the
   user's preference, and the Astryx look is mostly surfaces, spacing,
   borders, and scale. This is reversible.
3. **Keep LabCast green as the accent**, but use it only for primary action,
   selection, and focus. The neutral base is Astryx's. Full monochrome is the
   skill default; green is LabCast's brand parameter.
4. **Gallery entry is debug-only**, while the composable stays in `main` for
   screenshot tests.
5. **One module, package boundary** (`ui/theme/astryx/`), no `:designsystem`
   module in v1.
6. **Skill location** is `~/.agents/skills/astryx-compose-design-system/`,
   matching the existing personal Android skill.
7. **Roborazzi** for LabCast; the skill adapts to other tools.

## Decisions confirmed by the user (2026-12-05)

1. **Typography:** keep Lexend / Poppins / Lato in LabCast. No Figtree assets
   in v1; the skill still offers Figtree as an opt-in preset.
2. **Accent:** keep LabCast green as a restrained accent for primary action,
   selection, and focus. The neutral base stays Astryx.
3. **First migration target:** Settings first, after the primitives and
   gallery are in place.
4. **Gallery visibility:** debug-only entry in Settings; the composable stays
   in `main` for screenshot tests.

The design is approved. Implementation starts only after the plan in
`docs/superpowers/plans/` is written.

## What is left to the builder

- Exact green ramp stops and the final light/dark accent pairings, subject to
  the contrast test.
- Exact soft status container values.
- The final `AstryxColors` / `AstryxTheme` API shape after the reference
  implementation is compiled.
- The M3 mapping for every role not listed above, including `secondary`,
  `tertiary`, `inverse*`, `errorContainer`, and `surfaceBright` / `surfaceDim`.
- Gallery layout and the exact screenshot qualifier.
- Whether `AstryxTextField` wraps `OutlinedTextField` or composes
  `BasicTextField` (wrapping is expected; reimplement only if M3 cannot meet
  the border/focus spec).
- The order of screens after Settings.
- The skill's reference implementation file names and package placeholders.

## Attribution

Astryx is Meta's MIT-licensed design system
(`https://github.com/meta/astryx`). This work borrows its neutral token values,
layer model, naming conventions, and design principles. It does not copy
Astryx component code, and it is not affiliated with or endorsed by Meta. The
skill will carry this attribution.
