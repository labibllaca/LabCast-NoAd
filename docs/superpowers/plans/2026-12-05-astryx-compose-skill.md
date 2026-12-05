# Astryx Compose Skill Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build and verify the `astryx-compose-design-system` skill: an Astryx-style three-layer Compose token model, five primitives, a gallery with light/dark screenshots, and the instructions that make a fresh agent reproduce it.

**Architecture:** The skill ships Markdown instructions, four references, and a compile-ready Kotlin reference implementation. It is validated with `writing-skills` RED/GREEN/REFACTOR: three baseline subagent runs without the skill, then the same runs with it, then loophole fixes. The reference code is compiled and screenshot-tested inside a throwaway LabCast worktree before it is copied into the skill.

**Tech Stack:** Kotlin 2.3.21, Jetpack Compose (BOM 2024.09.00), Material 3, Roborazzi 1.59.0, Robolectric, Markdown skill files.

**Spec:** `docs/superpowers/specs/2026-12-05-astryx-compose-design.md`

## Global Constraints

- Kotlin + Jetpack Compose + Material 3 only. No React, StyleX, or web runtime.
- minSdk 24. Do not upgrade the Compose BOM or add a runtime dependency.
- The skill is generic. No `LabCast`, `CyberGreen`, `Podcast`, or app-specific strings in `SKILL.md`, references, or reference code. LabCast values are placeholders only in the validation worktree.
- Exactly five primitives: surface, button, text field, badge, list item. A sixth needs three real call sites first.
- Screens and primitives never read raw palette values. Raw hex is allowed only in the palette file and in the spec's token table.
- The skill defaults to the host app's typography. Do not bundle Figtree TTFs; the Figtree preset is a recipe.
- Roborazzi is the reference screenshot tool. The skill tells the agent to use the host app's existing tool.
- The installed skill path is `~/.agents/skills/astryx-compose-design-system/`; the versioned source lives at `.agents/skills/astryx-compose-design-system/` in this repo and is symlinked into place.
- `./gradlew` currently lacks the executable bit. Run `sh gradlew ...` if `./gradlew ...` fails with `permission denied`.
- Every commit bumps `versionCode` and `versionName` in `app/build.gradle.kts` before committing, per the app's rule. Skill-only commits that do not touch the app may skip the bump; state the reason in the commit body.
- Use a throwaway git worktree for every validation run. Never merge a validation branch.

## Review Focus

These are the failure modes the spec implies but the task tests must pin explicitly:

1. **200% font scale.** A button or list row must grow, not clip or overlap. Tested in the gallery's `fontScale = 2f` screenshot.
2. **Dark and light both render.** A token that only works in one mode is a regression. Tested by the eight gallery screenshots.
3. **Long and localized text.** German and Albanian strings are longer than English. Tested with long placeholder copy in the gallery's Content section.
4. **Disabled, focused, and pressed states.** A primitive that only looks right at rest is incomplete. Tested in the gallery's Actions and Inputs sections.
5. **Material 3 components inherit the scheme.** Existing screens use M3 components that are not migrated. Tested by M3 `Button`, `OutlinedTextField`, `Switch`, and `Slider` samples in Foundations.

---

### Task 1: Capture baseline failures (RED)

**Files:**
- Create: `docs/superpowers/specs/2026-12-05-astryx-skill-validation.md`
- Worktree: `.worktrees/astryx-baseline` (throwaway)

**Interfaces:**
- Consumes: nothing.
- Produces: a validation document with the exact baseline behavior for three scenarios. Later tasks quote it.

- [ ] **Step 1: Create the throwaway worktree**

Run:
```bash
git worktree add .worktrees/astryx-baseline -b astryx-baseline
```

- [ ] **Step 2: Run baseline scenario 1 (token layer)**

Dispatch a fresh general-purpose subagent with this prompt, replacing the path:

```
You are working in /Users/notib/Projekte/LabCast-NoAd/.worktrees/astryx-baseline.
Add an Astryx-style design token layer and theme to this Compose app. Keep
Material 3 working. Don't restyle screens yet. Make the change, run the build,
and report exactly what you created and any problems you hit.
```

Record in the validation doc: the subagent's final report, `git diff --stat`, the files it created, and every failure you observe (raw hex in primitives, no palette/semantic split, no M3 bridge, no tests, invented APIs).

- [ ] **Step 3: Reset and run baseline scenario 2 (primitives and gallery)**

Run:
```bash
git -C .worktrees/astryx-baseline reset --hard main
git -C .worktrees/astryx-baseline clean -fd
```

Dispatch a fresh subagent with:

```
You are working in /Users/notib/Projekte/LabCast-NoAd/.worktrees/astryx-baseline.
Add an Astryx-style button, text field, badge, surface, and list item to this
Compose app, plus a gallery and screenshot tests. Make the change, run the
tests, and report exactly what you created and any problems you hit.
```

Record the same evidence. Note how many components it added, whether it built a gallery, whether it covered dark mode, disabled, focused, and pressed states, and whether the screenshots are deterministic.

- [ ] **Step 4: Reset and run baseline scenario 3 (Settings migration)**

Run the reset commands from Step 3. Dispatch a fresh subagent with:

```
You are working in /Users/notib/Projekte/LabCast-NoAd/.worktrees/astryx-baseline.
Restyle the Settings screen with an Astryx-style design system without changing
behavior. Make the change, run the build and tests, and report exactly what you
created and any problems you hit.
```

Record whether it rewrote the screen, hardcoded values, broke tests, or ignored the existing theme bridge.

- [ ] **Step 5: Write the validation doc**

Use this structure:

```markdown
# Astryx skill validation

## Baseline (RED) — 2026-12-05
### Scenario 1: token layer
- Prompt:
- Worktree:
- Agent report:
- Diff stat:
- Failures observed:

### Scenario 2: primitives and gallery
...

### Scenario 3: Settings migration
...

## Green (GREEN) — after the skill
...

## Refactor
...
```

- [ ] **Step 6: Commit the baseline doc and remove the worktree**

```bash
git add docs/superpowers/specs/2026-12-05-astryx-skill-validation.md
git commit -m "docs: record Astryx skill baseline behavior"
git worktree remove .worktrees/astryx-baseline --force
```

Expected: the doc shows at least one concrete failure per scenario. If a scenario passes cleanly without the skill, say so and narrow the skill to the failures that remain.

---

### Task 2: Build the reference token layer (fixture TDD)

**Files:**
- Create in fixture: `app/src/main/java/com/example/ui/theme/astryx/AstryxPalette.kt`
- Create in fixture: `app/src/main/java/com/example/ui/theme/astryx/AstryxTokens.kt`
- Create in fixture: `app/src/main/java/com/example/ui/theme/astryx/AstryxTheme.kt`
- Create in fixture: `app/src/test/java/com/example/ui/theme/astryx/AstryxContrastTest.kt`
- Create in fixture: `app/src/test/java/com/example/ui/theme/astryx/AstryxThemeTest.kt`
- Copy to skill: `.agents/skills/astryx-compose-design-system/reference-implementation/theme/`
- Copy to skill: `.agents/skills/astryx-compose-design-system/reference-implementation/test/AstryxContrastTest.kt`
- Copy to skill: `.agents/skills/astryx-compose-design-system/reference-implementation/test/AstryxThemeTest.kt`
- Worktree: `.worktrees/astryx-skill-fixture`

**Interfaces:**
- Consumes: nothing.
- Produces: `AstryxColors`, `AstryxSpacing`, `AstryxRadii`, `AstryxElevation`, `AstryxMotion`, `AstryxThemeTokens`, `LocalAstryxTheme`, `AstryxTheme`, `AstryxThemeMode`, `astryxColorScheme(colors)`, `AstryxShapes`.

- [ ] **Step 1: Create the fixture worktree**

```bash
git worktree add .worktrees/astryx-skill-fixture -b astryx-skill-fixture
```

- [ ] **Step 2: Write the failing contrast test**

Create `AstryxContrastTest.kt` with a WCAG helper and these assertions:

```kotlin
package com.example.ui.theme.astryx

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

class AstryxContrastTest {
  private fun ratio(a: Color, b: Color): Double { /* WCAG relative luminance */ }

  @Test fun accent_pairs_read_at_4_5() {
    assertTrue(ratio(AstryxColors.NeutralLight.onAccent, AstryxColors.NeutralLight.accent) >= 4.5)
    assertTrue(ratio(AstryxColors.NeutralDark.onAccent, AstryxColors.NeutralDark.accent) >= 4.5)
  }

  @Test fun text_pairs_read_on_all_surfaces() {
    listOf(AstryxColors.NeutralLight, AstryxColors.NeutralDark).forEach { c ->
      listOf(c.backgroundBody, c.backgroundSurface, c.backgroundCard).forEach { bg ->
        assertTrue(ratio(c.textPrimary, bg) >= 4.5)
        assertTrue(ratio(c.textSecondary, bg) >= 4.5)
      }
    }
  }

  @Test fun status_pairs_read_on_soft_containers() {
    listOf(AstryxColors.NeutralLight, AstryxColors.NeutralDark).forEach { c ->
      assertTrue(ratio(c.onStatusSuccessMuted, c.statusSuccessMuted) >= 4.5)
      assertTrue(ratio(c.onStatusWarningMuted, c.statusWarningMuted) >= 4.5)
      assertTrue(ratio(c.onStatusErrorMuted, c.statusErrorMuted) >= 4.5)
      assertTrue(ratio(c.onStatusInfoMuted, c.statusInfoMuted) >= 4.5)
    }
  }
}
```

- [ ] **Step 3: Run the test and verify it fails**

```bash
cd .worktrees/astryx-skill-fixture
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.AstryxContrastTest"
```

Expected: compilation fails because `AstryxColors` does not exist.

- [ ] **Step 4: Implement the palette, tokens, and theme**

Use the exact light/dark values and M3 mapping from the spec. Required public shape:

```kotlin
enum class AstryxThemeMode { LIGHT, DARK, SYSTEM }

@Immutable
data class AstryxColors(
  val isDark: Boolean,
  val backgroundBody: Color,
  val backgroundSurface: Color,
  val backgroundCard: Color,
  val backgroundPopover: Color,
  val backgroundMuted: Color,
  val backgroundInput: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textDisabled: Color,
  val iconPrimary: Color,
  val iconSecondary: Color,
  val border: Color,
  val borderStrong: Color,
  val borderControl: Color,
  val accent: Color,
  val onAccent: Color,
  val accentMuted: Color,
  val onAccentMuted: Color,
  val statusSuccess: Color,
  val onStatusSuccess: Color,
  val statusSuccessMuted: Color,
  val onStatusSuccessMuted: Color,
  val statusWarning: Color,
  val onStatusWarning: Color,
  val statusWarningMuted: Color,
  val onStatusWarningMuted: Color,
  val statusError: Color,
  val onStatusError: Color,
  val statusErrorMuted: Color,
  val onStatusErrorMuted: Color,
  val statusInfo: Color,
  val onStatusInfo: Color,
  val statusInfoMuted: Color,
  val onStatusInfoMuted: Color,
  val overlay: Color,
  val focusRing: Color,
  val skeleton: Color,
  val shadow: Color,
) {
  companion object {
    val NeutralLight: AstryxColors = /* spec table, neutral accent */
    val NeutralDark: AstryxColors = /* spec table, neutral accent */
  }
}

@Immutable data class AstryxSpacing(
  val s1: Dp = 4.dp, val s2: Dp = 8.dp, val s3: Dp = 12.dp, val s4: Dp = 16.dp,
  val s5: Dp = 20.dp, val s6: Dp = 24.dp, val s8: Dp = 32.dp, val s10: Dp = 40.dp, val s12: Dp = 48.dp,
)

@Immutable data class AstryxRadii(
  val inner: Dp = 6.dp, val element: Dp = 10.dp, val container: Dp = 12.dp,
  val page: Dp = 28.dp, val full: Dp = 9999.dp,
)

@Immutable data class AstryxElevation(
  val flat: Dp = 0.dp, val low: Dp = 1.dp, val medium: Dp = 3.dp, val high: Dp = 6.dp,
)

@Immutable data class AstryxMotion(
  val fast: Int = 125, val medium: Int = 300, val slow: Int = 700,
)

@Immutable data class AstryxThemeTokens(
  val colors: AstryxColors,
  val spacing: AstryxSpacing = AstryxSpacing(),
  val radii: AstryxRadii = AstryxRadii(),
  val elevation: AstryxElevation = AstryxElevation(),
  val motion: AstryxMotion = AstryxMotion(),
)

val LocalAstryxTheme = staticCompositionLocalOf { AstryxThemeTokens(AstryxColors.NeutralLight) }

object AstryxTheme {
  val colors: AstryxColors @Composable get() = LocalAstryxTheme.current.colors
  val spacing: AstryxSpacing @Composable get() = LocalAstryxTheme.current.spacing
  val radii: AstryxRadii @Composable get() = LocalAstryxTheme.current.radii
  val elevation: AstryxElevation @Composable get() = LocalAstryxTheme.current.elevation
  val motion: AstryxMotion @Composable get() = LocalAstryxTheme.current.motion
}

val AstryxShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(6.dp),
  medium = RoundedCornerShape(10.dp),
  large = RoundedCornerShape(12.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

fun astryxColorScheme(colors: AstryxColors): ColorScheme { /* spec mapping */ }

@Composable
fun AstryxTheme(
  mode: AstryxThemeMode = AstryxThemeMode.SYSTEM,
  lightColors: AstryxColors = AstryxColors.NeutralLight,
  darkColors: AstryxColors = AstryxColors.NeutralDark,
  typography: Typography = Typography(),
  shapes: Shapes = AstryxShapes,
  content: @Composable () -> Unit,
) { /* provider + MaterialTheme */ }
```

The M3 mapping must cover: `background`, `surface`, `surfaceVariant`, all `surfaceContainer*`, `onBackground`, `onSurface`, `onSurfaceVariant`, `outline`, `outlineVariant`, `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer`, `tertiary`, `onTertiary`, `error`, `onError`, `errorContainer`, `onErrorContainer`, `inverseSurface`, `inverseOnSurface`, `inversePrimary`, `scrim`, `surfaceTint = Color.Transparent`, `surfaceBright`, `surfaceDim`.

- [ ] **Step 5: Run the contrast test and verify it passes**

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.AstryxContrastTest"
```

Expected: PASS. If a pair fails, adjust the soft container values, not the assertion threshold.

- [ ] **Step 6: Write the theme mapping test**

Create `AstryxThemeTest.kt`:

```kotlin
package com.example.ui.theme.astryx

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class AstryxThemeTest {
  @Test fun light_scheme_maps_roles() {
    val scheme: ColorScheme = astryxColorScheme(AstryxColors.NeutralLight)
    assertEquals(AstryxColors.NeutralLight.backgroundBody, scheme.background)
    assertEquals(AstryxColors.NeutralLight.backgroundSurface, scheme.surface)
    assertEquals(AstryxColors.NeutralLight.textPrimary, scheme.onBackground)
    assertEquals(AstryxColors.NeutralLight.textSecondary, scheme.onSurfaceVariant)
    assertEquals(AstryxColors.NeutralLight.accent, scheme.primary)
    assertEquals(Color.Transparent, scheme.surfaceTint)
  }

  @Test fun dark_scheme_maps_roles() { /* same assertions with NeutralDark */ }
}
```

Run it:

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.AstryxThemeTest"
```

Expected: PASS.

- [ ] **Step 7: Compile the app**

```bash
sh gradlew :app:compileDebugKotlin
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Copy the verified files into the skill**

```bash
mkdir -p .agents/skills/astryx-compose-design-system/reference-implementation/theme
mkdir -p .agents/skills/astryx-compose-design-system/reference-implementation/test
cp .worktrees/astryx-skill-fixture/app/src/main/java/com/example/ui/theme/astryx/AstryxPalette.kt .agents/skills/astryx-compose-design-system/reference-implementation/theme/
cp .worktrees/astryx-skill-fixture/app/src/main/java/com/example/ui/theme/astryx/AstryxTokens.kt .agents/skills/astryx-compose-design-system/reference-implementation/theme/
cp .worktrees/astryx-skill-fixture/app/src/main/java/com/example/ui/theme/astryx/AstryxTheme.kt .agents/skills/astryx-compose-design-system/reference-implementation/theme/
cp .worktrees/astryx-skill-fixture/app/src/test/java/com/example/ui/theme/astryx/AstryxContrastTest.kt .agents/skills/astryx-compose-design-system/reference-implementation/test/
cp .worktrees/astryx-skill-fixture/app/src/test/java/com/example/ui/theme/astryx/AstryxThemeTest.kt .agents/skills/astryx-compose-design-system/reference-implementation/test/
```

Add a header comment to each copied file: `// Reference implementation. Rename the package to the host app's theme package.`

- [ ] **Step 9: Commit**

```bash
git add .agents/skills/astryx-compose-design-system/reference-implementation
git commit -m "feat: add Astryx Compose token reference implementation"
```

Expected: the skill directory contains the three theme files and two tests; the fixture still has the working copies.

---

### Task 3: Build the reference primitives and gallery (fixture TDD)

**Files:**
- Create in fixture: `app/src/main/java/com/example/ui/theme/astryx/primitives/AstryxSurface.kt`
- Create in fixture: `.../primitives/AstryxButton.kt`
- Create in fixture: `.../primitives/AstryxTextField.kt`
- Create in fixture: `.../primitives/AstryxBadge.kt`
- Create in fixture: `.../primitives/AstryxListItem.kt`
- Create in fixture: `app/src/main/java/com/example/ui/gallery/DesignSystemGallery.kt`
- Create in fixture: `app/src/test/java/com/example/ui/gallery/DesignSystemGalleryScreenshotTest.kt`
- Copy to skill: `.agents/skills/astryx-compose-design-system/reference-implementation/primitives/`
- Copy to skill: `.agents/skills/astryx-compose-design-system/reference-implementation/gallery/`
- Copy to skill: `.agents/skills/astryx-compose-design-system/reference-implementation/test/DesignSystemGalleryScreenshotTest.kt`

**Interfaces:**
- Consumes: `AstryxTheme`, `AstryxThemeMode`, `AstryxColors`, `AstryxShapes` from Task 2.
- Produces: `AstryxSurface`, `AstryxButton`, `AstryxButtonVariant`, `AstryxButtonSize`, `AstryxTextField`, `AstryxBadge`, `AstryxBadgeTone`, `AstryxBadgeStyle`, `AstryxListItem`, `GallerySection`, `DesignSystemGallery`.

- [ ] **Step 1: Write the failing screenshot test**

Create `DesignSystemGalleryScreenshotTest.kt`:

```kotlin
package com.example.ui.gallery

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.theme.astryx.AstryxTheme
import com.example.ui.theme.astryx.AstryxThemeMode
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class DesignSystemGalleryScreenshotTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test fun gallery_light() = captureAll(AstryxThemeMode.LIGHT)
  @Test fun gallery_dark() = captureAll(AstryxThemeMode.DARK)

  private fun captureAll(mode: AstryxThemeMode) {
    var section by mutableStateOf(GallerySection.Foundations)
    composeTestRule.setContent {
      AstryxTheme(mode = mode) {
        DesignSystemGallery(
          section = section,
          mode = mode,
          onSectionChange = { section = it },
        )
      }
    }
    GallerySection.values().forEach { s ->
      section = s
      composeTestRule.waitForIdle()
      composeTestRule.onRoot().captureRoboImage(
        "src/test/screenshots/design-system/${s.name.lowercase()}-${mode.name.lowercase()}.png"
      )
    }
  }
}
```

Run:

```bash
cd .worktrees/astryx-skill-fixture
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: compilation fails because the primitives and gallery do not exist.

- [ ] **Step 2: Implement `AstryxSurface` and `AstryxButton`**

Required signatures:

```kotlin
@Composable
fun AstryxSurface(
  modifier: Modifier = Modifier,
  color: Color = AstryxTheme.colors.backgroundCard,
  border: BorderStroke? = BorderStroke(1.dp, AstryxTheme.colors.border),
  shape: Shape = RoundedCornerShape(AstryxTheme.radii.container),
  elevation: Dp = AstryxTheme.elevation.flat,
  contentPadding: PaddingValues = PaddingValues(AstryxTheme.spacing.s4),
  content: @Composable ColumnScope.() -> Unit,
)

enum class AstryxButtonVariant { Primary, Secondary, Ghost, Destructive }
enum class AstryxButtonSize { Small, Medium, Large }

@Composable
fun AstryxButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: AstryxButtonVariant = AstryxButtonVariant.Primary,
  size: AstryxButtonSize = AstryxButtonSize.Medium,
  leadingIcon: ImageVector? = null,
  trailingIcon: ImageVector? = null,
  enabled: Boolean = true,
  loading: Boolean = false,
)
```

Sizes are minimum heights (32/40/48 dp) via `heightIn`, not fixed `height`. Use `labelLarge`, `AstryxTheme.radii.element`, and semantic tokens only.

- [ ] **Step 3: Implement `AstryxTextField` and `AstryxBadge`**

Required signatures:

```kotlin
@Composable
fun AstryxTextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  placeholder: String? = null,
  supportingText: String? = null,
  isError: Boolean = false,
  leadingIcon: ImageVector? = null,
  trailingIcon: ImageVector? = null,
  enabled: Boolean = true,
  singleLine: Boolean = true,
)

enum class AstryxBadgeTone { Neutral, Success, Warning, Error, Info }
enum class AstryxBadgeStyle { Soft, Strong }

@Composable
fun AstryxBadge(
  text: String,
  modifier: Modifier = Modifier,
  tone: AstryxBadgeTone = AstryxBadgeTone.Neutral,
  style: AstryxBadgeStyle = AstryxBadgeStyle.Soft,
  showDot: Boolean = false,
)
```

`AstryxTextField` wraps M3 `OutlinedTextField` with `TextFieldDefaults.colors`; do not reimplement text editing. `AstryxBadge` uses the muted container + on-container text for `Soft`, the strong fill + on-color for `Strong`, and `CircleShape`/pill.

- [ ] **Step 4: Implement `AstryxListItem`**

Required signature:

```kotlin
@Composable
fun AstryxListItem(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  leading: (@Composable () -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  selected: Boolean = false,
  showDivider: Boolean = false,
)
```

Minimum height 56 dp via `heightIn`, 16 dp horizontal padding, selected background `AstryxTheme.colors.accentMuted`, divider color `AstryxTheme.colors.border`.

- [ ] **Step 5: Implement the gallery**

Required shape:

```kotlin
enum class GallerySection { Foundations, Actions, Inputs, Content }

@Composable
fun DesignSystemGallery(
  modifier: Modifier = Modifier,
  section: GallerySection = GallerySection.Foundations,
  mode: AstryxThemeMode = AstryxThemeMode.SYSTEM,
  onSectionChange: (GallerySection) -> Unit = {},
  onModeChange: (AstryxThemeMode) -> Unit = {},
  onClose: (() -> Unit)? = null,
)
```

Sections:

- **Foundations:** color swatches, type scale, spacing ruler, radii, elevation, plus M3 `Button`, `OutlinedTextField`, `Switch`, and `Slider` samples to prove the bridge.
- **Actions:** every `AstryxButtonVariant` × `AstryxButtonSize`, default/disabled/loading, plus a pressed-state sample using `MutableInteractionSource` and `PressInteraction.Press`.
- **Inputs:** `AstryxTextField` default/focused/error/disabled, `AstryxBadge` tones × styles.
- **Content:** `AstryxSurface` elevations, `AstryxListItem` default/selected/subtitle/trailing, and one long German-style placeholder title to exercise overflow.

The gallery is pure UI: it renders the section and calls `onSectionChange`/`onModeChange`; the caller owns the state and the `AstryxTheme` wrapper. Do not read a ViewModel.

- [ ] **Step 6: Record the screenshots and verify**

```bash
sh gradlew :app:recordRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
ls -l app/src/test/screenshots/design-system/
```

Expected: eight PNGs (`foundations-light.png`, `actions-light.png`, `inputs-light.png`, `content-light.png`, and the four dark equivalents), each non-empty.

Inspect each PNG. If a section is clipped or a state is missing, fix the gallery and re-record. Then:

```bash
sh gradlew :app:verifyRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: PASS.

- [ ] **Step 7: Add the 200% font-scale test**

Add to the same test class:

```kotlin
@Test fun gallery_font_scale_200() {
  composeTestRule.setContent {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
      AstryxTheme(mode = AstryxThemeMode.LIGHT) {
        DesignSystemGallery(section = GallerySection.Actions, mode = AstryxThemeMode.LIGHT)
      }
    }
  }
  composeTestRule.waitForIdle()
  composeTestRule.onRoot().captureRoboImage("src/test/screenshots/design-system/actions-font-scale-200.png")
}
```

Record and inspect it. Buttons must grow, not clip. Expected: a ninth PNG that shows no overlap.

- [ ] **Step 8: Copy the verified files into the skill**

```bash
mkdir -p .agents/skills/astryx-compose-design-system/reference-implementation/primitives
mkdir -p .agents/skills/astryx-compose-design-system/reference-implementation/gallery
cp .worktrees/astryx-skill-fixture/app/src/main/java/com/example/ui/theme/astryx/primitives/*.kt .agents/skills/astryx-compose-design-system/reference-implementation/primitives/
cp .worktrees/astryx-skill-fixture/app/src/main/java/com/example/ui/gallery/DesignSystemGallery.kt .agents/skills/astryx-compose-design-system/reference-implementation/gallery/
cp .worktrees/astryx-skill-fixture/app/src/test/java/com/example/ui/gallery/DesignSystemGalleryScreenshotTest.kt .agents/skills/astryx-compose-design-system/reference-implementation/test/
```

Add the reference header comment to each file.

- [ ] **Step 9: Commit**

```bash
git add .agents/skills/astryx-compose-design-system/reference-implementation
git commit -m "feat: add Astryx Compose primitives and gallery reference"
```

---

### Task 4: Write the skill instructions

**Files:**
- Create: `.agents/skills/astryx-compose-design-system/SKILL.md`
- Create: `.agents/skills/astryx-compose-design-system/references/tokens.md`
- Create: `.agents/skills/astryx-compose-design-system/references/primitives.md`
- Create: `.agents/skills/astryx-compose-design-system/references/gallery-and-verification.md`
- Create: `.agents/skills/astryx-compose-design-system/references/adoption.md`

**Interfaces:**
- Consumes: the validation doc from Task 1 and the reference code from Tasks 2–3.
- Produces: the skill text that Task 5 tests.

- [ ] **Step 1: Write the frontmatter and overview**

Use this exact description (it is the discovery surface):

```yaml
---
name: astryx-compose-design-system
description: Use when adding, refactoring, or auditing a Jetpack Compose design system in the Astryx style — neutral surfaces, three-layer tokens, a small primitive set, and a gallery with light/dark screenshots. Triggers on "Astryx", "design system", "design tokens", "gallery", "make the UI consistent", "Compose theme", or hardcoded colors and spacing in Compose screens.
---
```

The overview states the core principle: palette → semantic → component; screens read semantic tokens only; M3 stays the engine; five primitives; the gallery is part of done.

- [ ] **Step 2: Write the workflow**

Use the eight steps from the spec: inspect, choose scope, add tokens, bridge without breaking, add the five primitives, build the gallery and screenshots, migrate incrementally, verify.

Include the precedence rule: an explicit host design system wins, then `android-ui-enhancement`, then the optional Figtree preset. Do not duplicate `android-ui-enhancement`'s font table; link to it.

- [ ] **Step 3: Write the rules and failure counters**

Include at least these rules, each with a one-line counter for the baseline rationalizations recorded in Task 1:

- Screens never import the palette or use raw hex.
- Spacing and radii come from tokens; only 1 dp hairlines and icon sizes are raw.
- Borders before shadows.
- Accent for action/selection/focus; status colors for status; no decorative green.
- No component without three call sites.
- Five primitives are the whole v1; do not port Astryx's component list.
- Wrap M3; do not fork text editing, accessibility, or ripple.
- The gallery and screenshots are part of done.

Add a short "Common mistakes" table with the exact baseline failures and the correct behavior.

- [ ] **Step 4: Write the references**

- `tokens.md`: the full light/dark token table, the three layers, the M3 mapping, contrast rules, how to add a token, and the Figtree preset recipe (no TTFs).
- `primitives.md`: each primitive's API, states, token defaults, and do/don't.
- `gallery-and-verification.md`: the four sections, the Roborazzi recipe, the 200% font-scale check, the contrast test, and the scoped grep gate.
- `adoption.md`: the phased migration (no-op bridge, flip, primitives, screens), how to handle a legacy theme bag, one-offs, and direct palette imports.

- [ ] **Step 5: Add attribution and check genericity**

Add the Meta Astryx MIT attribution and "not affiliated with Meta" line. Then run:

```bash
grep -RniE "labcast|cybergreen|obsidian|podcast|adgold" .agents/skills/astryx-compose-design-system/
```

Expected: no matches in `SKILL.md`, references, or reference code. Placeholder sample text such as "Episode" is allowed only in the gallery's generic list item; prefer "List item".

- [ ] **Step 6: Commit**

```bash
git add .agents/skills/astryx-compose-design-system
git commit -m "feat: add Astryx Compose design system skill"
```

---

### Task 5: Green validation (GREEN)

**Files:**
- Modify: `docs/superpowers/specs/2026-12-05-astryx-skill-validation.md`
- Worktrees: `.worktrees/astryx-green-tokens`, `.worktrees/astryx-green-primitives`, `.worktrees/astryx-green-settings` (throwaway)

**Interfaces:**
- Consumes: the skill from Task 4 and the baseline prompts from Task 1.
- Produces: green evidence and a list of remaining gaps for Task 6.

- [ ] **Step 1: Install the skill for discovery**

```bash
ln -sfn /Users/notib/Projekte/LabCast-NoAd/.agents/skills/astryx-compose-design-system /Users/notib/.agents/skills/astryx-compose-design-system
```

Verify the skill loads with the harness's skill tool. If the loader does not follow symlinks, copy the directory instead and note it.

- [ ] **Step 2: Run green scenario 1 (token layer)**

Create a fresh worktree:

```bash
git worktree add .worktrees/astryx-green-tokens -b astryx-green-tokens
```

Dispatch a fresh subagent with the baseline prompt from Task 1 Step 2, prefixed by:

```
Use the astryx-compose-design-system skill. Read its SKILL.md and references
before starting. Work only in this worktree.
```

Record: the three layers present, the M3 bridge, the token test, the build result, and any raw values.

- [ ] **Step 3: Run green scenario 2 (primitives and gallery)**

Create `.worktrees/astryx-green-primitives` on a new branch. Dispatch a fresh subagent with the baseline prompt from Task 1 Step 3, prefixed by the same skill instruction. Record: exactly five primitives, all states, the gallery, the light/dark screenshots, and the test result.

- [ ] **Step 4: Run green scenario 3 (Settings migration)**

Create `.worktrees/astryx-green-settings` on a new branch. Dispatch a fresh subagent with the baseline prompt from Task 1 Step 4, prefixed by the same skill instruction. Record: no behavior change, no big-bang rewrite, the token bridge used, the build and tests.

- [ ] **Step 5: Update the validation doc**

Add a Green section with one subsection per scenario: prompt, worktree, agent report, diff stat, compliance evidence, and remaining gaps. Compare against the baseline failures line by line.

- [ ] **Step 6: Commit**

```bash
git add docs/superpowers/specs/2026-12-05-astryx-skill-validation.md
git commit -m "docs: record Astryx skill green validation"
```

---

### Task 6: Refactor and re-test

**Files:**
- Modify: `SKILL.md`, references, or reference implementation as needed.
- Modify: the validation doc.

**Interfaces:**
- Consumes: the gaps from Task 5.
- Produces: a skill that passes the same three scenarios without the gaps.

- [ ] **Step 1: Fix each gap**

For every gap in the validation doc, edit the specific skill file. If the gap is a missing rule, add it with a counter. If the gap is a missing API, add it to the reference implementation and recompile in the fixture worktree. If the gap is a missing test, add it to the reference test.

- [ ] **Step 2: Re-run the failing scenario in a fresh worktree**

Reuse the scenario's prompt and a new branch. Record the new evidence. Do not reuse the old worktree; a fresh context is the point.

- [ ] **Step 3: Repeat until stable**

Repeat Steps 1–2 until the scenario passes. If a new rationalization appears, add it to the "Common mistakes" table and re-test.

- [ ] **Step 4: Commit**

```bash
git add .agents/skills/astryx-compose-design-system docs/superpowers/specs/2026-12-05-astryx-skill-validation.md
git commit -m "fix: close Astryx skill validation gaps"
```

---

### Task 7: Finalize and clean up

**Files:**
- Modify: the validation doc.
- Delete: the throwaway worktrees.

**Interfaces:**
- Consumes: the stable skill from Task 6.
- Produces: an installed, discoverable skill and a clean repo.

- [ ] **Step 1: Final genericity check**

```bash
grep -RniE "labcast|cybergreen|obsidian|podcast|adgold" .agents/skills/astryx-compose-design-system/
```

Expected: no matches. The reference gallery uses generic labels.

- [ ] **Step 2: Final reference compile check**

Copy the reference implementation into the fixture worktree one last time and run:

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.*" --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: PASS, including the contrast, theme, and screenshot tests.

- [ ] **Step 3: Verify discovery**

Load the skill with the harness's skill tool. Confirm the description, workflow, and references are readable from the installed path.

- [ ] **Step 4: Record the final result and commit**

Add a "Final" section to the validation doc: installed path, compile result, screenshot count, and any known gaps. Commit:

```bash
git add docs/superpowers/specs/2026-12-05-astryx-skill-validation.md
git commit -m "docs: finalize Astryx skill validation"
```

- [ ] **Step 5: Remove the throwaway worktrees**

```bash
git worktree remove .worktrees/astryx-skill-fixture --force
git worktree remove .worktrees/astryx-green-tokens --force
git worktree remove .worktrees/astryx-green-primitives --force
git worktree remove .worktrees/astryx-green-settings --force
git worktree prune
```

Expected: `git worktree list` shows only the main checkout.

---

## Self-Review

- **Spec coverage:** the skill, the three token layers, the five primitives, the gallery, the light/dark screenshots, the 200% font-scale check, the contrast test, the genericity rule, and the writing-skills RED/GREEN/REFACTOR loop all have tasks. The LabCast adoption is a separate plan.
- **Step scan:** each test step gives the assertions; each code step gives the signature and the spec values; no step says "handle edge cases" or "write tests for the above".
- **Type consistency:** `AstryxColors`, `AstryxTheme`, `AstryxThemeMode`, `AstryxSurface`, `AstryxButton`, `AstryxTextField`, `AstryxBadge`, `AstryxListItem`, and `GallerySection` are used with the same names in Tasks 2–7.
- **Review Focus:** 200% font scale (Task 3 Step 7), dark/light (Task 3 Step 6), long text (Task 3 Step 5 Content), disabled/focused/pressed (Task 3 Step 5 Actions/Inputs), M3 inheritance (Task 3 Step 5 Foundations).
- **Proportion:** the plan gives signatures, assertions, and values; it does not transcribe the primitive bodies.
