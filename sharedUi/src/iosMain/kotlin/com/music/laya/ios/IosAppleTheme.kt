package com.music.laya.ios

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.music.laya.ui.components.IosContentMetrics
import com.music.laya.ui.components.LocalIosContentMetrics

/**
 * The iOS-only visual-system override: Apple system colors and Apple Dynamic
 * Type, supplied as a nested [MaterialTheme] inside [LayaTheme] (patch 112).
 *
 * Mechanism: [MaterialTheme] publishes its scheme and scale through
 * CompositionLocals, so a second [MaterialTheme] wrapping the iOS subtree
 * replaces them for every iOS screen — new and shared — while Android and
 * desktop keep reading [LayaTheme]'s values untouched. Nothing in
 * `Theme.kt` changes, no shared default moves, and there is no iOS-only
 * copy of the theme file to drift.
 *
 * The override is built with `copy(...)` on the scheme and scale the
 * subtree already reads, so every slot this file does not name keeps its
 * Laya value — including the font family (SF Pro Display where bundled, the
 * platform default where not) and every letter-spacing value. Only the
 * slots listed below change, each for a reason recorded in the README.
 *
 * Colors — what changes, and why (dark / light):
 * - `surface`: 0xFF0D0D0F / 0xFFF7F7F9 -> 0xFF1C1C1E / White. Laya's dark
 *   surface is a near-black that matches no Apple background; the light one
 *   is a grey that matches none either. Apple has two background levels in
 *   Dark Mode, base and elevated (`dark-mode.md › Dark Mode colors`): a
 *   sheet or card layered over the black base is the elevated
 *   `secondarySystemBackground`, 0xFF1C1C1E in dark and White in light.
 *   The same value is applied to every `surfaceContainer*` slot, because
 *   Material3 components that draw elevated fills (sheets, the floating
 *   tab bar's default) read those slots, not `surface` — overriding one
 *   without the others would leave two different "elevated" greys.
 * - `surfaceTint`: primary (White / Black) -> Transparent. Material3 tints
 *   every elevated surface with the primary color; with a monochrome
 *   primary that washes sheets and cards grey-white in dark mode. Apple
 *   has no tonal tint — an elevated surface is a flat system grey.
 * - `error`: Material3 default (#B3261E / #F2B8B5) -> system red
 *   0xFFFF3B30 / 0xFFFF453A. Destructive rows, remove-source text and
 *   failure states read `error`; Apple's destructive red is the system
 *   red, not Material's.
 *
 * Colors — what does NOT change, and why:
 * - `background` (Black / White) is already `systemBackground`.
 * - `surfaceVariant` (0xFF1C1C1E / 0xFFF2F2F7) is already
 *   `secondarySystemBackground` in both appearances.
 * - `outline` (0xFF2C2C2E / 0xFFE5E5EA) is already
 *   `tertiarySystemBackground` in dark and `systemGray5` in light.
 * - `onSurfaceVariant` (0xFF8E8E93 / 0xFF6E6E73) is already the system
 *   secondary-label grey in both appearances.
 * - `primary` / `onPrimary` (White-on-Black / Black-on-White) stay
 *   monochrome on purpose: they are the filled Play-pill fill, the
 *   segmented-control selected pill, and the show-all link — every one of
 *   those is monochrome in the reference. `primary` is overloaded across
 *   roles (button fill, link, cursor, switch track); splitting it is the
 *   wrong fix here, because the switch track is the one role that is
 *   actually wrong, and it is fixed at the control, not the theme — see
 *   [AppleSwitch] in `IosAppleControls.kt`, owned at the call sites by the
 *   switches worker (90-99).
 *
 * Typography — Dynamic Type, Large (default) sizes
 * (`typography.md › Specifications`): largeTitle 34 Bold, title1 28 Bold,
 * title3 20 Semibold, headline 17 Semibold, body 17 Regular, subheadline
 * 15 Regular. Laya's scale was one weight heavy on the large titles and
 * 1 pt small on body text, so:
 * - `displayLarge`: W800 -> Bold (34 pt kept).
 * - `headlineLarge`: 30 pt W800 -> 28 pt Bold (title1).
 * - `titleLarge`: W700 -> Semibold (20 pt kept, title3).
 * - `titleMedium`: 16 pt -> 17 pt (headline).
 * - `titleSmall`: 14 pt Medium -> 15 pt Semibold (subheadline weight for
 *   the small action links that read it, e.g. "Show all").
 * - `bodyLarge`: 16 pt -> 17 pt (body).
 * - `bodyMedium`: 14 pt -> 15 pt (subheadline).
 * - `headlineMedium` (22 pt Bold, title2), `labelMedium`, `labelSmall`
 *   are unchanged: the first already matches title2; the labels sit in
 *   the caption range where the reference uses semibold 12/11 pt for
 *   badges and segmented labels.
 * Letter spacing is kept exactly as Laya sets it: in a running app the
 * system font adjusts tracking dynamically
 * (`typography.md › Using system fonts`), and Laya's tight Display
 * tracking is the reference large titles' tight look.
 *
 * Luminance branches are unaffected: the dark `surface` (0xFF1C1C1E) is
 * still dark (`luminance() < 0.5`) and the light one (White) still light,
 * so the glass-tint and tab-blue branches in `LiquidGlass.kt` and
 * `IosAppleMusicChrome.kt` that key off `surface.luminance()` keep
 * reading the same side.
 */
@Composable
internal fun AppleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val baseColors = MaterialTheme.colorScheme
    val appleColors = if (darkTheme) {
        baseColors.copy(
            surface = Color(0xFF1C1C1E),
            surfaceContainerLowest = Color(0xFF1C1C1E),
            surfaceContainerLow = Color(0xFF1C1C1E),
            surfaceContainer = Color(0xFF1C1C1E),
            surfaceContainerHigh = Color(0xFF1C1C1E),
            surfaceContainerHighest = Color(0xFF1C1C1E),
            surfaceTint = Color.Transparent,
            error = Color(0xFFFF453A),
        )
    } else {
        baseColors.copy(
            surface = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color.White,
            surfaceContainerHighest = Color.White,
            surfaceTint = Color.Transparent,
            error = Color(0xFFFF3B30),
        )
    }
    val baseType = MaterialTheme.typography
    val appleTypography = baseType.copy(
        displayLarge = baseType.displayLarge.copy(fontWeight = FontWeight.Bold),
        headlineLarge = baseType.headlineLarge.copy(
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        ),
        titleLarge = baseType.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = baseType.titleMedium.copy(fontSize = 17.sp),
        titleSmall = baseType.titleSmall.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyLarge = baseType.bodyLarge.copy(fontSize = 17.sp),
        bodyMedium = baseType.bodyMedium.copy(fontSize = 15.sp),
    )
    // The iOS content metrics (patch 53) ride with the theme: every iOS
    // screen reads them from here, so the shared rows, cards and skeletons
    // render the iOS measurements without an iOS-only replacement of each
    // one. The values are the reference measurements — the hero and shelf
    // figures match the Home screen's own constants, which stay that
    // screen's source of truth for its own layout.
    CompositionLocalProvider(
        LocalIosContentMetrics provides IosContentMetrics(
            songArtworkSize = 48.dp,
            contentGutter = 20.dp,
            showSongDuration = false,
            heroCardFraction = 0.63f,
            heroCardMaxWidth = 280.dp,
            heroCardRatio = 0.75f,
            heroCardCorner = 15.dp,
            shelfCardWidth = 180.dp,
            shelfCardCorner = 7.dp,
            cardRowSpacing = 12.dp,
        ),
    ) {
        MaterialTheme(
            colorScheme = appleColors,
            typography = appleTypography,
            content = content,
        )
    }
}
