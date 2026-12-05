# LabCast Astryx Adoption Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Apply the verified `astryx-compose-design-system` skill to LabCast in phases: a no-visual-change token bridge, the Astryx neutral look with LabCast green, five primitives, a debug gallery with nine screenshots, and the first screen migrations.

**Architecture:** Material 3 stays the engine. A new `ui/theme/astryx/` package holds the palette, semantic tokens, theme wrapper, and primitives. `MyApplicationTheme` keeps its signature and delegates to `AstryxTheme` in Phase 2. The legacy `LocalCustomColors` bag is rebuilt from the same token instance so the 6,000-line screen file adopts the look before it is touched. Migration is scoped to named composables, not whole files.

**Tech Stack:** Kotlin 2.3.21, Jetpack Compose (BOM 2024.09.00), Material 3, Roborazzi 1.59.0, Robolectric, Android SDK 34 for screenshots.

**Spec:** `docs/superpowers/specs/2026-12-05-astryx-compose-design.md`

## Global Constraints

- Kotlin + Jetpack Compose + Material 3 only. No new runtime dependency; do not upgrade the Compose BOM.
- minSdk 24. Keep the existing `AppThemeMode` and `MyApplicationTheme` call sites working.
- Five primitives only: `AstryxSurface`, `AstryxButton`, `AstryxTextField`, `AstryxBadge`, `AstryxListItem`.
- Screens and primitives read semantic tokens only. Raw hex is allowed only in `AstryxPalette.kt` / `LabCastAstryxColors.kt` and the token test expectations.
- The no-raw-values gate applies to the primitives, the gallery, and the composables named in this plan. It does not fail on untouched player visuals.
- Keep Lexend / Poppins / Lato. Do not add Figtree.
- Keep LabCast green as a restrained accent; the neutral base is Astryx.
- Bump `versionCode` and `versionName` in `app/build.gradle.kts` before every app-touching commit. Baseline: `versionCode = 41`, `versionName = "1.6.6"`. Expected sequence: 42/1.6.7, 43/1.6.8, … 50/1.6.15.
- `./gradlew` currently lacks the executable bit. Run `sh gradlew ...` if `./gradlew ...` fails with `permission denied`.
- The skill source is at `.agents/skills/astryx-compose-design-system/`. The installed skill is the symlink at `~/.agents/skills/astryx-compose-design-system/`.
- The spec's Phase 4 names Settings, the episode list, and player controls. This plan covers Settings, `EpisodeListItem`, and the player's accent source. Remaining bespoke player visuals stay untouched and are a follow-up plan.

## Review Focus

These are the failure modes the spec implies but the task tests must pin explicitly:

1. **200% font scale.** Settings rows and gallery buttons must grow, not clip. Tested by the gallery `fontScale = 2f` screenshot and a manual Settings capture at 200%.
2. **System dark mode.** `AppThemeMode.SYSTEM` must resolve to the dark token set under a night qualifier. Tested by `MyApplicationTheme` under `@Config(qualifiers = "night")`.
3. **Long German and Albanian strings.** Settings and episode rows must not ellipsize titles into uselessness or overlap controls. Tested by long placeholder copy in the gallery and a manual Settings capture in Albanian.
4. **Disabled, focused, and pressed controls.** Migrated Settings buttons and fields must keep their states. Tested by the gallery states and a manual Settings interaction.
5. **Unmigrated M3 components inherit the scheme.** Snackbars, dialogs, checkboxes, and sliders must not keep M3 purple. Tested by M3 samples in the gallery Foundations section and the Settings screen.

---

### Task 1: Add the token layer and the legacy bridge (Phase 1, no visual change)

**Files:**
- Create: `app/src/main/java/com/example/ui/theme/astryx/AstryxPalette.kt`
- Create: `app/src/main/java/com/example/ui/theme/astryx/AstryxTokens.kt`
- Create: `app/src/main/java/com/example/ui/theme/astryx/AstryxTheme.kt`
- Create: `app/src/main/java/com/example/ui/theme/astryx/LabCastAstryxColors.kt`
- Modify: `app/src/main/java/com/example/ui/theme/Theme.kt`
- Test: `app/src/test/java/com/example/ui/theme/astryx/AstryxBridgeTest.kt`

**Interfaces:**
- Consumes: the skill's `reference-implementation/theme/` files.
- Produces: `LabCastAstryxColors.Light`, `LabCastAstryxColors.Dark`, `customColorsFrom(colors: AstryxColors): CustomThemeColors`, `AstryxThemeTokens`, `LocalAstryxTheme`. `MyApplicationTheme(themeMode, content)` keeps its signature.

- [ ] **Step 1: Write the failing bridge test**

Create `AstryxBridgeTest.kt`:

```kotlin
package com.example.ui.theme.astryx

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BorderGray
import com.example.ui.theme.CustomThemeColors
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.LightCard
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextGray
import com.example.ui.theme.TextWhite
import org.junit.Assert.assertEquals
import org.junit.Test

class AstryxBridgeTest {
  @Test fun dark_bridge_matches_today() {
    assertEquals(
      CustomThemeColors(
        isDark = true,
        cardBackground = DarkCharcoal,
        itemBorder = BorderGray,
        textPrimary = TextWhite,
        textMuted = TextGray,
        miniPlayerBg = DarkCharcoal,
        topBarBg = ObsidianBlack,
        inputBg = DarkCharcoal,
      ),
      customColorsFrom(LabCastAstryxColors.Dark),
    )
  }

  @Test fun light_bridge_matches_today() {
    assertEquals(
      CustomThemeColors(
        isDark = false,
        cardBackground = LightSurface,
        itemBorder = LightBorder,
        textPrimary = LightTextPrimary,
        textMuted = LightTextSecondary,
        miniPlayerBg = LightSurface,
        topBarBg = LightCanvas,
        inputBg = LightCard,
      ),
      customColorsFrom(LabCastAstryxColors.Light),
    )
  }
}
```

- [ ] **Step 2: Run the test and verify it fails**

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.AstryxBridgeTest"
```

Expected: compilation fails because `LabCastAstryxColors` and `customColorsFrom` do not exist.

- [ ] **Step 3: Copy and adapt the token layer**

Copy the three theme files from `.agents/skills/astryx-compose-design-system/reference-implementation/theme/` into `app/src/main/java/com/example/ui/theme/astryx/`. Keep the package `com.example.ui.theme.astryx`.

Create `LabCastAstryxColors.kt` with two `AstryxColors` instances that reproduce today's values:

- Dark: `backgroundBody = ObsidianBlack`, `backgroundSurface = DarkCharcoal`, `backgroundCard = DarkCharcoal`, `backgroundPopover = DarkCharcoal`, `backgroundMuted = Color(0xFF1E212B)`, `backgroundInput = DarkCharcoal`, `textPrimary = TextWhite`, `textSecondary = TextGray`, `textDisabled = TextGray`, `border = BorderGray`, `borderStrong = BorderGray`, `borderControl = BorderGray`, `accent = CyberGreen`, `onAccent = ObsidianBlack`, `accentMuted = CyberGreen.copy(alpha = 0.15f)`, `onAccentMuted = TextWhite`, `statusSuccess = CyberGreen`, `statusWarning = AdGold`, `statusError = ErrorRed`, `statusInfo = CyberGreen`, `overlay = Color.Black.copy(alpha = 0.5f)`, `focusRing = CyberGreen`.
- Light: `backgroundBody = LightCanvas`, `backgroundSurface = LightSurface`, `backgroundCard = LightSurface`, `backgroundPopover = LightSurface`, `backgroundMuted = LightCard`, `backgroundInput = LightCard`, `textPrimary = LightTextPrimary`, `textSecondary = LightTextSecondary`, `textDisabled = LightTextSecondary`, `border = LightBorder`, `borderStrong = LightBorder`, `borderControl = LightBorder`, `accent = LightPrimary`, `onAccent = Color.White`, `accentMuted = LightPrimary.copy(alpha = 0.12f)`, `onAccentMuted = LightTextPrimary`, `statusSuccess = CyberGreen`, `statusWarning = AdGold`, `statusError = ErrorRed`, `statusInfo = LightPrimary`, `overlay = Color.Black.copy(alpha = 0.5f)`, `focusRing = LightPrimary`.

Use `status.copy(alpha = 0.12f)` for the soft containers and the matching on-colors from the current palette. `isDark` is `true` / `false`.

Add `customColorsFrom` in `LabCastAstryxColors.kt`:

```kotlin
internal fun customColorsFrom(colors: AstryxColors): CustomThemeColors = CustomThemeColors(
  isDark = colors.isDark,
  cardBackground = colors.backgroundCard,
  itemBorder = colors.border,
  textPrimary = colors.textPrimary,
  textMuted = colors.textSecondary,
  miniPlayerBg = colors.backgroundSurface,
  topBarBg = colors.backgroundBody,
  inputBg = colors.backgroundInput,
)
```

- [ ] **Step 4: Provide the tokens without changing the scheme**

In `Theme.kt`, keep `DarkColorScheme`, `LightColorScheme`, `Typography`, and the `MaterialTheme` call exactly as they are. Wrap the existing providers:

```kotlin
val astryxColors = if (isDark) LabCastAstryxColors.Dark else LabCastAstryxColors.Light
CompositionLocalProvider(
  LocalAstryxTheme provides AstryxThemeTokens(astryxColors)
) {
  CompositionLocalProvider(
    LocalCustomColors provides customColorsFrom(astryxColors)
  ) {
    MaterialTheme(
      colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
      typography = Typography,
      content = content,
    )
  }
}
```

Do not use `AstryxTheme` yet. Phase 1 must be a no-op.

- [ ] **Step 5: Run the test and the build**

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.AstryxBridgeTest"
sh gradlew :app:assembleDebug
```

Expected: both PASS. If the bridge test fails, fix `LabCastAstryxColors`, not the expected values.

- [ ] **Step 6: Bump the version and commit**

Set `versionCode = 42`, `versionName = "1.6.7"` in `app/build.gradle.kts`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/theme/astryx app/src/main/java/com/example/ui/theme/Theme.kt app/src/test/java/com/example/ui/theme/astryx/AstryxBridgeTest.kt
git commit -m "feat: add Astryx token layer with no-op legacy bridge"
```

---

### Task 2: Flip to the Astryx look (Phase 2)

**Files:**
- Modify: `app/src/main/java/com/example/ui/theme/astryx/LabCastAstryxColors.kt`
- Modify: `app/src/main/java/com/example/ui/theme/Theme.kt`
- Modify: `app/src/main/java/com/example/ui/theme/Type.kt`
- Test: `app/src/test/java/com/example/ui/theme/astryx/AstryxBridgeTest.kt` (update expectations)
- Test: `app/src/test/java/com/example/ui/theme/astryx/AstryxThemeMappingTest.kt` (create)
- Test: `app/src/test/java/com/example/ui/theme/astryx/AstryxSystemModeTest.kt` (create)

**Interfaces:**
- Consumes: Task 1's tokens and bridge.
- Produces: `LabCastAstryxColors` with Astryx neutral values and the green accent; `MyApplicationTheme` delegating to `AstryxTheme`; `AppThemeMode.toAstryxThemeMode()` / `AstryxThemeMode.toAppThemeMode()`.

- [ ] **Step 1: Capture the "before" screens**

Install the Phase 1 build and capture Settings, the episode list, and the player:

```bash
sh gradlew :app:installDebug
adb shell am start -n com.aistudio.labcast.podcast/com.example.MainActivity
```

Navigate to each screen, then:

```bash
adb exec-out screencap -p > /tmp/labcast-settings-before.png
adb exec-out screencap -p > /tmp/labcast-episodes-before.png
adb exec-out screencap -p > /tmp/labcast-player-before.png
```

If no device is attached, record that in the task notes and use the gallery screenshots as the automated evidence. Do not claim a manual review that did not happen.

- [ ] **Step 2: Update the bridge test to the target values**

Change the expected `CustomThemeColors` in `AstryxBridgeTest` to the new token values:

- Dark: `cardBackground = Color(0xFF1B1B1B)`, `itemBorder = Color(0x1AFFFFFF)`, `textPrimary = Color.White`, `textMuted = Color(0xFF9E9E9E)`, `miniPlayerBg = Color(0xFF262626)`, `topBarBg = Color(0xFF1B1B1B)`, `inputBg = Color(0xFF1B1B1B)`.
- Light: `cardBackground = Color.White`, `itemBorder = Color(0x14000000)`, `textPrimary = Color.Black`, `textMuted = Color(0xFF474747)`, `miniPlayerBg = Color.White`, `topBarBg = Color(0xFFF1F1F1)`, `inputBg = Color(0xFFF1F1F1)`.

Create `AstryxThemeMappingTest`:

```kotlin
@Test fun scheme_maps_accent_and_surfaces() {
  val light = astryxColorScheme(LabCastAstryxColors.Light)
  assertEquals(LabCastAstryxColors.Light.accent, light.primary)
  assertEquals(LabCastAstryxColors.Light.backgroundBody, light.background)
  assertEquals(LabCastAstryxColors.Light.backgroundSurface, light.surface)
  assertEquals(LabCastAstryxColors.Light.textSecondary, light.onSurfaceVariant)
  assertEquals(Color.Transparent, light.surfaceTint)

  val dark = astryxColorScheme(LabCastAstryxColors.Dark)
  assertEquals(LabCastAstryxColors.Dark.accent, dark.primary)
  assertEquals(LabCastAstryxColors.Dark.backgroundBody, dark.background)
  assertEquals(LabCastAstryxColors.Dark.backgroundSurface, dark.surface)
  assertEquals(LabCastAstryxColors.Dark.textSecondary, dark.onSurfaceVariant)
  assertEquals(Color.Transparent, dark.surfaceTint)
}
```

Create `AstryxSystemModeTest`:

```kotlin
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "night", sdk = [34])
class AstryxSystemModeTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test fun system_mode_resolves_dark_under_night() {
    var isDark = false
    composeTestRule.setContent {
      MyApplicationTheme(themeMode = AppThemeMode.SYSTEM) {
        isDark = LocalCustomColors.current.isDark
      }
    }
    composeTestRule.waitForIdle()
    assertTrue(isDark)
  }
}
```

- [ ] **Step 3: Run the tests and verify they fail**

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.AstryxBridgeTest" --tests "com.example.ui.theme.astryx.AstryxThemeMappingTest" --tests "com.example.ui.theme.astryx.AstryxSystemModeTest"
```

Expected: the bridge and mapping tests fail on the old values; the system-mode test may pass or fail depending on the old theme.

- [ ] **Step 4: Replace the token values**

Set `LabCastAstryxColors.Light` and `.Dark` to the spec values:

| Token | Light | Dark |
|---|---|---|
| backgroundBody | `#F1F1F1` | `#1B1B1B` |
| backgroundSurface | `#FFFFFF` | `#262626` |
| backgroundCard | `#FFFFFF` | `#1B1B1B` |
| backgroundPopover | `#FFFFFF` | `#1B1B1B` |
| backgroundMuted | `#F1F1F1` | `#1B1B1B` |
| backgroundInput | `#F1F1F1` | `#1B1B1B` |
| textPrimary | `#000000` | `#FFFFFF` |
| textSecondary | `#474747` | `#9E9E9E` |
| textDisabled | `#919191` | `#525252` |
| border | `#00000014` | `#FFFFFF1A` |
| borderStrong | `#D4D4D4` | `#525252` |
| borderControl | `#848484` | `#777777` |
| accent | `#047857` | `#34D399` |
| onAccent | `#FFFFFF` | `#090A0F` |
| accentMuted | `#D1FAE5` | `#064E3B` |
| onAccentMuted | `#064E3B` | `#A7F3D0` |
| statusSuccess | `#198100` | `#64AF4C` |
| statusWarning | `#FFCE2F` | `#FFCE2F` |
| statusError | `#C9303A` | `#FF705D` |
| statusInfo | `#0074E2` | `#6D9CFE` |
| overlay | `#00000080` | `#000000CC` |
| focusRing | accent | accent |

Derive the soft status containers from a 12% tint of the strong fill over the surface and pick on-colors that clear 4.5:1. Reuse the skill's reference values if they already pass.

- [ ] **Step 5: Delegate to `AstryxTheme`**

In `Theme.kt`, replace the Phase 1 `MaterialTheme` body with:

```kotlin
AstryxTheme(
  mode = themeMode.toAstryxThemeMode(),
  lightColors = LabCastAstryxColors.Light,
  darkColors = LabCastAstryxColors.Dark,
  typography = Typography,
  shapes = AstryxShapes,
) {
  CompositionLocalProvider(LocalCustomColors provides customColorsFrom(AstryxTheme.colors)) {
    content()
  }
}
```

Add the mapping functions:

```kotlin
fun AppThemeMode.toAstryxThemeMode(): AstryxThemeMode = when (this) {
  AppThemeMode.DARK -> AstryxThemeMode.DARK
  AppThemeMode.LIGHT -> AstryxThemeMode.LIGHT
  AppThemeMode.SYSTEM -> AstryxThemeMode.SYSTEM
}

fun AstryxThemeMode.toAppThemeMode(): AppThemeMode = when (this) {
  AstryxThemeMode.DARK -> AppThemeMode.DARK
  AstryxThemeMode.LIGHT -> AppThemeMode.LIGHT
  AstryxThemeMode.SYSTEM -> AppThemeMode.SYSTEM
}
```

- [ ] **Step 6: Apply the Astryx type metrics**

In `Type.kt`, keep the families and update the M3 roles to the spec's sizes/line heights/weights:

`displayLarge` 42/50/700, `displayMedium` 36/44/700, `displaySmall` 30/38/600, `headlineLarge` 30/38/600, `headlineMedium` 26/32/600, `headlineSmall` 22/28/600, `titleLarge` 22/28/600, `titleMedium` 19/24/500, `titleSmall` 16/22/500, `bodyLarge` 16/24/400, `bodyMedium` 14/20/400, `bodySmall` 12/16/400, `labelLarge` 16/20/500, `labelMedium` 14/18/500, `labelSmall` 12/16/500.

Use `sp` for size/line height and the existing `FontWeight` mappings. Keep the families: Lexend for display/headline/title, Lato for body, Poppins for label.

- [ ] **Step 7: Run the tests and build**

```bash
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.theme.astryx.*"
sh gradlew :app:assembleDebug
```

Expected: PASS. Fix contrast or mapping failures before proceeding.

- [ ] **Step 8: Capture the "after" screens and review**

Install and capture the same three screens:

```bash
sh gradlew :app:installDebug
adb shell am start -n com.aistudio.labcast.podcast/com.example.MainActivity
adb exec-out screencap -p > /tmp/labcast-settings-after.png
adb exec-out screencap -p > /tmp/labcast-episodes-after.png
adb exec-out screencap -p > /tmp/labcast-player-after.png
```

Compare each before/after pair. Look for unreadable text, lost borders, M3 purple, clipped labels, and dark-mode surfaces that collapsed into one value. Record the review in the commit body.

- [ ] **Step 9: Bump the version and commit**

Set `versionCode = 43`, `versionName = "1.6.8"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/theme app/src/test/java/com/example/ui/theme/astryx
git commit -m "feat: apply Astryx neutral theme and green accent"
```

---

### Task 3: Add `AstryxSurface`, `AstryxButton`, and the gallery shell

**Files:**
- Create: `app/src/main/java/com/example/ui/theme/astryx/primitives/AstryxSurface.kt`
- Create: `app/src/main/java/com/example/ui/theme/astryx/primitives/AstryxButton.kt`
- Create: `app/src/main/java/com/example/ui/gallery/DesignSystemGallery.kt`
- Create: `app/src/test/java/com/example/ui/gallery/DesignSystemGalleryScreenshotTest.kt`

**Interfaces:**
- Consumes: `AstryxTheme`, `AstryxThemeMode`, `LabCastAstryxColors`.
- Produces: `AstryxSurface`, `AstryxButton`, `AstryxButtonVariant`, `AstryxButtonSize`, `GallerySection` (Foundations, Actions for now), `DesignSystemGallery`.

- [ ] **Step 1: Write the failing screenshot test**

Create `DesignSystemGalleryScreenshotTest.kt` with the two-mode loop from the skill's reference test, using `MyApplicationTheme` or `AstryxTheme` with the LabCast colors:

```kotlin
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
      AstryxTheme(
        mode = mode,
        lightColors = LabCastAstryxColors.Light,
        darkColors = LabCastAstryxColors.Dark,
        typography = Typography,
      ) {
        DesignSystemGallery(
          section = section,
          mode = mode,
          onSectionChange = { section = it },
        )
      }
    }
    listOf(GallerySection.Foundations, GallerySection.Actions).forEach { s ->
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
sh gradlew :app:testDebugUnitTest --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: compilation fails because the primitives and gallery do not exist.

- [ ] **Step 2: Copy and adapt the primitives**

Copy `AstryxSurface.kt` and `AstryxButton.kt` from the skill's `reference-implementation/primitives/`. Keep the signatures and token usage. Verify the button sizes are `heightIn(min = ...)`, not fixed heights.

- [ ] **Step 3: Build the gallery shell**

Create `DesignSystemGallery.kt` with:

- `enum class GallerySection { Foundations, Actions }` for now (Tasks 4 and 5 add Inputs and Content).
- A top bar with the section tabs and a light/dark toggle. The toggle calls `onModeChange`.
- `Foundations`: color swatches from `AstryxTheme.colors`, type scale samples, spacing ruler, radii, elevation, and M3 `Button`, `OutlinedTextField`, `Switch`, `Slider` samples.
- `Actions`: every variant × size, disabled, loading, and one pressed sample using `MutableInteractionSource` + `PressInteraction.Press`.

The gallery is pure UI: it renders the selected section and calls the callbacks; it does not read a ViewModel.

- [ ] **Step 4: Record and inspect the screenshots**

```bash
sh gradlew :app:recordRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
ls -l app/src/test/screenshots/design-system/
```

Expected: four PNGs (`foundations-light.png`, `actions-light.png`, `foundations-dark.png`, `actions-dark.png`). Inspect each for clipped content, missing states, and wrong colors. Re-record after fixes.

```bash
sh gradlew :app:verifyRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: PASS.

- [ ] **Step 5: Bump the version and commit**

Set `versionCode = 44`, `versionName = "1.6.9"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/theme/astryx/primitives app/src/main/java/com/example/ui/gallery app/src/test/java/com/example/ui/gallery app/src/test/screenshots/design-system
git commit -m "feat: add Astryx surface and button with gallery"
```

---

### Task 4: Add `AstryxTextField` and `AstryxBadge`

**Files:**
- Create: `app/src/main/java/com/example/ui/theme/astryx/primitives/AstryxTextField.kt`
- Create: `app/src/main/java/com/example/ui/theme/astryx/primitives/AstryxBadge.kt`
- Modify: `app/src/main/java/com/example/ui/gallery/DesignSystemGallery.kt`
- Modify: `app/src/test/java/com/example/ui/gallery/DesignSystemGalleryScreenshotTest.kt`

**Interfaces:**
- Consumes: Task 3's gallery shell.
- Produces: `AstryxTextField`, `AstryxBadge`, `AstryxBadgeTone`, `AstryxBadgeStyle`, and the Inputs gallery section.

- [ ] **Step 1: Extend the screenshot test to Inputs**

Add `GallerySection.Inputs` to the loop. Run the test; it fails because the section does not exist.

- [ ] **Step 2: Copy and adapt the primitives**

Copy `AstryxTextField.kt` and `AstryxBadge.kt` from the skill. `AstryxTextField` wraps M3 `OutlinedTextField` with `TextFieldDefaults.colors`; `AstryxBadge` uses soft/strong status pairs and the pill shape.

- [ ] **Step 3: Add the Inputs section**

Render:

- `AstryxTextField` default, focused (use `FocusRequester` + `LaunchedEffect`), error, and disabled.
- `AstryxBadge` Neutral/Success/Warning/Error/Info in Soft and Strong, with and without a dot.

- [ ] **Step 4: Record, inspect, verify**

```bash
sh gradlew :app:recordRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
sh gradlew :app:verifyRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: six PNGs; the Inputs images show all states. Inspect them.

- [ ] **Step 5: Bump the version and commit**

Set `versionCode = 45`, `versionName = "1.6.10"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/theme/astryx/primitives app/src/main/java/com/example/ui/gallery app/src/test/java/com/example/ui/gallery app/src/test/screenshots/design-system
git commit -m "feat: add Astryx text field and badge"
```

---

### Task 5: Add `AstryxListItem`, Content, and the debug gallery entry

**Files:**
- Create: `app/src/main/java/com/example/ui/theme/astryx/primitives/AstryxListItem.kt`
- Modify: `app/src/main/java/com/example/ui/gallery/DesignSystemGallery.kt`
- Modify: `app/src/test/java/com/example/ui/gallery/DesignSystemGalleryScreenshotTest.kt`
- Modify: `app/src/main/java/com/example/ui/SettingsScreen.kt`

**Interfaces:**
- Consumes: Tasks 3–4.
- Produces: `AstryxListItem`, the Content section, and the debug-only Settings entry.

- [ ] **Step 1: Extend the screenshot test to Content and 200% font scale**

Add `GallerySection.Content` to the loop (eight images). Add the 200% font-scale test from the skill's reference test (`Density(density, fontScale = 2f)`, Actions section, `actions-font-scale-200.png`). Run; expect failure.

- [ ] **Step 2: Copy and adapt `AstryxListItem`**

Copy from the skill. Minimum height 56 dp, 16 dp horizontal padding, selected `accentMuted`, divider `border`.

- [ ] **Step 3: Add the Content section**

Render `AstryxSurface` at flat/low/medium elevation, `AstryxListItem` default/selected/with subtitle/with trailing action, and one long German-style title ("Eine sehr lange Episodenbeschreibung, die über mehrere Zeilen laufen muss, ohne die Aktion zu überdecken") to exercise overflow.

- [ ] **Step 4: Add the debug gallery entry**

In `SettingsScreen.kt`, import `com.example.BuildConfig` and add a debug-gated item before the Voz attribution item:

```kotlin
if (BuildConfig.DEBUG) {
  item {
    AstryxButton(
      text = "Design system",
      onClick = { showGallery = true },
      variant = AstryxButtonVariant.Secondary,
      leadingIcon = Icons.Default.Palette,
      modifier = Modifier.fillMaxWidth().testTag("btn_design_system"),
    )
  }
}
```

Add `var showGallery by remember { mutableStateOf(false) }` near the other state. When true, show a full-screen `Dialog`:

```kotlin
Dialog(
  onDismissRequest = { showGallery = false },
  properties = DialogProperties(usePlatformDefaultWidth = false),
) {
  DesignSystemGallery(
    mode = themeMode.toAstryxThemeMode(),
    onModeChange = { viewModel.setThemeMode(it.toAppThemeMode()) },
    onClose = { showGallery = false },
  )
}
```

The dialog inherits the app theme. The gallery's mode toggle changes the app theme; that is acceptable for a debug tool.

- [ ] **Step 5: Record, inspect, verify, and build**

```bash
sh gradlew :app:recordRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
sh gradlew :app:verifyRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
sh gradlew :app:assembleDebug
```

Expected: nine PNGs (eight sections × modes + the 200% image), all non-empty; the build passes. Manually open Settings in a debug build and confirm the "Design system" row appears; check a release build does not show it.

- [ ] **Step 6: Bump the version and commit**

Set `versionCode = 46`, `versionName = "1.6.11"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/theme/astryx/primitives app/src/main/java/com/example/ui/gallery app/src/main/java/com/example/ui/SettingsScreen.kt app/src/test/java/com/example/ui/gallery app/src/test/screenshots/design-system
git commit -m "feat: add Astryx list item and debug gallery entry"
```

---

### Task 6: Migrate the Settings surfaces and controls

**Files:**
- Modify: `app/src/main/java/com/example/ui/SettingsScreen.kt`

**Interfaces:**
- Consumes: all five primitives and `AstryxTheme`.
- Produces: the Settings screen's section cards, theme chips, and log buttons on the new system.

- [ ] **Step 1: Capture the Settings baseline**

Take a screenshot of Settings before the edits (use the Task 2 "after" capture or a fresh one). Note the section card radii, borders, and the theme chip colors.

- [ ] **Step 2: Replace the three section cards**

Replace the `Card` wrappers at the start of SECTION 0 (language), SECTION 1 (theme), and SECTION 2 (update) with:

```kotlin
AstryxSurface(
  modifier = Modifier.fillMaxWidth(),
  shape = RoundedCornerShape(AstryxTheme.radii.container),
  contentPadding = PaddingValues(20.dp),
) { /* existing content */ }
```

Remove the `CardDefaults`/`BorderStroke` arguments. Keep the internal content and test tags.

- [ ] **Step 3: Restyle `ThemeOptionChip`**

Replace its `Surface` with `AstryxSurface`. Use `AstryxTheme.colors.accent` for the selected border/tint and `AstryxTheme.colors.border` for the unselected border. Keep the selected title color and the click behavior. Do not change the layout.

- [ ] **Step 4: Replace the log buttons**

Replace the `OutlinedButton` calls in the logging section with `AstryxButton(variant = AstryxButtonVariant.Secondary, size = AstryxButtonSize.Small, ...)`. Keep the existing test tags and click handlers.

- [ ] **Step 5: Verify**

```bash
sh gradlew :app:assembleDebug
sh gradlew :app:testDebugUnitTest
```

Install, capture Settings after, and compare with the baseline. Check light/dark, 200% font scale, and Albanian strings. Run the scoped grep:

```bash
grep -nE "Color\(0x|\.dp" app/src/main/java/com/example/ui/SettingsScreen.kt
```

The remaining hits must be legacy values outside the changed composables or allowed hairlines/icons; list them in the commit body. Do not claim the whole file is clean.

- [ ] **Step 6: Bump the version and commit**

Set `versionCode = 47`, `versionName = "1.6.12"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/SettingsScreen.kt
git commit -m "refactor: migrate Settings surfaces to Astryx primitives"
```

---

### Task 7: Migrate `EpisodeListItem`

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastAppContent.kt` (`EpisodeListItem`, starts at line 216)

**Interfaces:**
- Consumes: `AstryxSurface`, `AstryxTheme`.
- Produces: the episode row on semantic tokens; layout and behavior unchanged.

- [ ] **Step 1: Capture the episode list baseline**

Take a screenshot of the episode list before the edit. Note the card border, selected tint, progress bar, and ad badge colors.

- [ ] **Step 2: Replace the card and colors**

In `EpisodeListItem`:

- Replace the `Card` with `AstryxSurface` (container radius 12, 1 dp border, `backgroundCard`). Keep the click and test tag.
- Replace `CyberGreen` in the selected state and progress bar with `AstryxTheme.colors.accent`.
- Replace `colors.itemBorder` with `AstryxTheme.colors.border`.
- Replace `colors.textPrimary`/`textMuted` with `AstryxTheme.colors.textPrimary`/`textSecondary` where the legacy bag is still used in this function.
- Leave the checkbox, cover art, action row, and ad-badge logic intact. If a color is a status (for example an ad marker), use the status token, not the accent.

- [ ] **Step 3: Verify**

```bash
sh gradlew :app:assembleDebug
sh gradlew :app:testDebugUnitTest
```

Install, capture the episode list after, and compare. Check selected, downloading, partially played, and completed states. Run the scoped grep on the function's line range and list any remaining legacy values in the commit body.

- [ ] **Step 4: Bump the version and commit**

Set `versionCode = 48`, `versionName = "1.6.13"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/PodcastAppContent.kt
git commit -m "refactor: migrate episode rows to Astryx tokens"
```

---

### Task 8: Migrate the player accent source

**Files:**
- Modify: `app/src/main/java/com/example/ui/PodcastAppContent.kt` (`FullPlayerScreen`, starts at line 3489)

**Interfaces:**
- Consumes: `AstryxTheme`.
- Produces: the player's accent, ad accent, slider, and play/pause colors on semantic tokens; layout, gradients, and ad logic unchanged.

- [ ] **Step 1: Capture the player baseline**

Take a screenshot of the player before the edit. Note the play/pause button, slider, ad marker, and card borders.

- [ ] **Step 2: Replace the accent source**

At the top of `FullPlayerScreen`, replace:

```kotlin
val primaryAccent = if (colors.isDark) CyberGreen else LightPrimary
val primaryAccentGlow = if (colors.isDark) CyberGreenGlow else LightPrimary
val adAccent = if (colors.isDark) AdGold else Color(0xFFD97706)
```

with:

```kotlin
val primaryAccent = AstryxTheme.colors.accent
val primaryAccentGlow = AstryxTheme.colors.accent
val adAccent = AstryxTheme.colors.statusWarning
```

Replace the slider thumb/active-track colors with `primaryAccent` / `adAccent` (they already use the variables). Replace the play/pause container and icon colors with `primaryAccent` / `AstryxTheme.colors.onAccent`. Replace `colors.itemBorder` with `AstryxTheme.colors.border` only in the blocks you touch. Do not touch the layout, gradients, chapter segments, ad detection, or sleep timer logic.

- [ ] **Step 3: Verify**

```bash
sh gradlew :app:assembleDebug
sh gradlew :app:testDebugUnitTest
```

Install, capture the player after, and compare. Check normal playback, ad-active, and paused states. Run the scoped grep on the touched lines and list remaining legacy values in the commit body.

- [ ] **Step 4: Bump the version and commit**

Set `versionCode = 49`, `versionName = "1.6.14"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/PodcastAppContent.kt
git commit -m "refactor: move player accents to Astryx tokens"
```

---

### Task 9: Cleanup, docs, and final verification

**Files:**
- Modify: `app/src/main/java/com/example/ui/theme/Theme.kt` (deprecate `LocalCustomColors`)
- Modify: `app/src/main/java/com/example/ui/theme/Color.kt` (remove only zero-reference constants)
- Create: `docs/design-system.md`
- Modify: `docs/superpowers/specs/2026-12-05-astryx-compose-design.md` (mark implemented)

**Interfaces:**
- Consumes: Tasks 1–8.
- Produces: the cleanup and the final evidence.

- [ ] **Step 1: Deprecate the legacy bag**

Add `@Deprecated("Use AstryxTheme.colors or MaterialTheme.colorScheme")` to `LocalCustomColors`. Do not remove it; unmigrated screens still read it. Suppress the deprecation warning at the bridge call site.

- [ ] **Step 2: Remove only unused constants**

Find zero-reference color constants:

```bash
for c in Purple80 PurpleGrey80 Pink80 Purple40 PurpleGrey40 Pink40 CyberGreenGlow; do
  echo "$c: $(grep -R "$c" app/src/main/java | wc -l)"
done
```

Remove only the constants with zero references outside their declaration. Keep every constant still used by an unmigrated screen.

- [ ] **Step 3: Write `docs/design-system.md`**

Include: the three token layers, the five primitives, the gallery path and debug entry, the skill path, the "no raw values in migrated code" rule, the status/accent distinction, and how to add a token or primitive.

- [ ] **Step 4: Run the final verification**

```bash
sh gradlew :app:assembleDebug
sh gradlew :app:testDebugUnitTest
sh gradlew :app:verifyRoborazziDebug --tests "com.example.ui.gallery.DesignSystemGalleryScreenshotTest"
```

Expected: all PASS. Confirm nine gallery PNGs exist and are committed. Confirm the Settings debug entry appears in debug and not in release. Confirm the Phase 2 before/after captures were reviewed.

- [ ] **Step 5: Final scoped grep**

```bash
grep -nE "Color\(0x|\.dp" app/src/main/java/com/example/ui/theme/astryx/primitives app/src/main/java/com/example/ui/gallery
```

Expected: only `1.dp` hairlines and icon sizes. List any exceptions in the commit body.

- [ ] **Step 6: Bump the version and commit**

Set `versionCode = 50`, `versionName = "1.6.15"`, then:

```bash
git add app/build.gradle.kts app/src/main/java/com/example/ui/theme docs/design-system.md docs/superpowers/specs/2026-12-05-astryx-compose-design.md
git commit -m "docs: finish Astryx design system adoption"
```

---

## Self-Review

- **Spec coverage:** Phase 1 no-op bridge (Task 1), Phase 2 look (Task 2), five primitives (Tasks 3–5), gallery and screenshots (Tasks 3–5), Settings migration (Task 6), episode list (Task 7), player accents (Task 8), cleanup and docs (Task 9). The spec's "leave bespoke player visuals alone" is explicit in Task 8.
- **Step scan:** each test step gives the assertions; each code step gives the exact values, signatures, or anchors. No step says "handle edge cases" or "write tests for the above."
- **Type consistency:** `AstryxColors`, `AstryxTheme`, `AstryxThemeMode`, `AstryxSurface`, `AstryxButton`, `AstryxTextField`, `AstryxBadge`, `AstryxListItem`, `GallerySection`, `customColorsFrom`, `toAstryxThemeMode`, and `toAppThemeMode` are used consistently across tasks.
- **Review Focus:** 200% font scale (Task 5 Step 1), system dark (Task 2 Step 2), long German/Albanian text (Task 5 Step 3 and Task 6 Step 5), disabled/focused/pressed (Task 3 Step 3 and Task 6 Step 5), M3 inheritance (Task 3 Step 3 and Task 6 Step 5).
- **Proportion:** the plan gives signatures, values, and assertions; it does not transcribe the primitive bodies.
