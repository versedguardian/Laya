/*
 * iOS-only floating chrome: the tab bar and the mini player, in the shape of
 * the platform music app — a pill-shaped glass tab bar with the selected tab
 * in a dark pill, and a glass mini player pill above it.
 *
 * This replaces [com.music.laya.ui.components.GlassNavBar] on iOS only.
 * GlassNavBar stays as it is for Android, which also uses it, so nothing
 * here touches the shared bar or the vendored floating tab bar underneath
 * it. The wiring is deliberately identical — same parameters, same tab
 * switching, same scroll connection, same player dock and pull — so the
 * call site changes by one name.
 *
 * What the reference look keeps, and what it drops:
 * - Kept: five tabs in one pill, tap to switch (which clears the pushed
 *   page stack at the call site), the scroll connection's minimise behaviour
 *   (scroll down folds the two pills into one row; tap the selected tab or
 *   scroll to the top to expand again), the mini player's artwork, title,
 *   artist, play/pause and next, tap to open the full player, the swipe
 *   gestures (sideways to change track, up to pull the player open) and
 *   the player dock artwork handoff.
 * - Dropped: the travelling selection pill and its drag-to-switch (the
 *   reference pill is a static dark capsule behind the selected tab), the
 *   standalone Search circle in the minimised row (the reference minimised
 *   bar is the selected tab beside the mini player; Search is one tap on
 *   the tab pill away), and the visible previous button (the reference
 *   pill shows play and next only; previous is still reachable by swiping
 *   right on the mini player).
 * - The full player is untouched: tap still opens it through the same
 *   callback the old bar used.
 */

package com.music.laya.ios

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathFillType
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.laya.data.model.ROW_ART_PX
import com.music.laya.data.model.Song
import com.music.laya.data.model.artworkAt
import com.music.laya.data.settings.AppSettings
import com.music.laya.data.settings.MusicVideoChoice
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.pause
import com.music.laya.sharedui.resources.play
import com.music.laya.ui.components.BottomTab
import com.music.laya.ui.components.ExplicitSongTitle
import com.music.laya.ui.components.MiniPlayerNextGlyph
import com.music.laya.ui.components.MiniPlayerPull
import com.music.laya.ui.components.floatingtabbar.FloatingTabBarScrollConnection
import com.music.laya.ui.components.glassContentColor
import com.music.laya.ui.components.optimizedHazeEffect
import com.music.laya.ui.components.miniPlayerGestures
import com.music.laya.ui.components.playerDockArt
import com.music.laya.ui.haptics.Haptic
import com.music.laya.ui.haptics.rememberHaptics
import com.music.laya.ui.player.LocalMiniAutoMixArtwork
import com.music.laya.ui.player.PlayerDock
import com.music.laya.ui.player.PlayerPlatform
import com.music.laya.ui.player.rememberRemoteArtworkUrl
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import org.jetbrains.compose.resources.stringResource

/**
 * The platform blue for the selected tab's icon and label, in both
 * appearances. The theme's own accent cannot supply it: the app theme's
 * primary is monochrome, so the blue is the system blue in each appearance,
 * as the reference uses it.
 *
 * Dark is #0A96FF rather than the system #0A84FF: measured off the
 * reference screenshots, the selected glyph's core reads (0-8, 153-158,
 * 255) and the median selected blue (11-27, 133-153, 217-247), against
 * (4, 134, 255) for #0A84FF on the same shots. Light stays #007AFF: no
 * light-appearance reference shot was supplied, so the light value is the
 * system blue, unverified rather than re-measured.
 */
@Composable
private fun appleMusicBlue(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF007AFF)
    else Color(0xFF0A96FF)

/**
 * The dark capsule behind the selected tab. A translucent black over the
 * bar's glass, darker than the bar in both appearances — the reference pill
 * reads as a dark capsule, not as a lighter lift.
 *
 * Measured, not assumed: both reference shots draw this capsule behind
 * the selected tab, about 80 pt wide by 54 pt, aligned to the selected
 * cell and spanning the icon and the label. The gap-row luminance in the
 * first reference shot reads about 28 across the unselected cells and 7
 * across the selected cell, a step in a single sample — far sharper than
 * the blur could smear a background feature, so the capsule is drawn on
 * the bar. Its darkness against the bar is a black fill near 0.70-0.75,
 * which the alphas below already match. Do not remove it: the selected
 * tab is blue icon plus blue label plus this capsule, in the reference.
 *
 * The alphas are set by the contrast they give the blue label on the pill:
 * about 4.9:1 in the dark appearance (blue #0A84FF on the near-black the
 * 0.70 fill comes to over the brightest bar backdrop) and about 4.8:1 in
 * the light appearance (blue #007AFF on the near-black the 0.92 fill comes
 * to over the brightest bar backdrop). Both clear the 4.5:1 minimum for
 * small text; confirm the realised values on a device, since the glass
 * underneath is translucent.
 */
@Composable
private fun selectedTabPillColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = SELECTED_PILL_ALPHA_LIGHT)
    } else {
        Color.Black.copy(alpha = SELECTED_PILL_ALPHA_DARK)
    }

private const val SELECTED_PILL_ALPHA_LIGHT = 0.92f
private const val SELECTED_PILL_ALPHA_DARK = 0.70f

/** Gap between the mini player pill and the tab bar pill. */
private val CHROME_PILL_GAP = 8.dp

/**
 * How far the pills stand off the left and right screen edges. The
 * reference pills sit 20 pt in; the shared bar gutter is 16 dp, so the
 * chrome keeps its own margin rather than moving the shared constant.
 */
private val CHROME_SIDE_MARGIN = 20.dp

/**
 * How far the tab bar dips into the navigation-bar safe area. The reference
 * pill's bottom edge is 21 pt above the screen bottom on a device whose
 * navigation-bar inset is 34 pt, so the margin is that inset less this
 * overhang (patch 42), floored by [CHROME_BOTTOM_MIN].
 */
private val CHROME_BOTTOM_OVERHANG = 13.dp

/** The smallest bottom margin the chrome ever takes, for devices with no home-indicator inset. */
private val CHROME_BOTTOM_MIN = 8.dp

/** Tab glyph size. The reference glyphs' ink is 24 pt tall; see [tabGlyphWidth]. */
private val TAB_ICON_SIZE = 24.dp

/**
 * The tab glyphs in the reference's shapes, drawn as vectors. The platform
 * symbol set has no binding in this codebase, so these are the closest
 * equivalents, measured off the reference screenshots (ink boxes, in pt,
 * at the 24 pt box): home 26 wide with a 6.7 pt door notch, grid 20 by
 * 19.5, broadcast 28 wide with a centre dot and three arcs a side,
 * library a 19 by 23 stack with a knocked-out note, search a thin-ring
 * magnifier. The shapes are monochrome — the tint comes from the caller —
 * so they read identically in both appearances. The exact next step is a
 * binding to the platform symbols; until then these are approximations,
 * and the device check is the verdict on them.
 */
private val chromeGlyphFill = SolidColor(Color.Black)

/** A rounded-rect subpath, for glyphs built from squares. */
private fun PathBuilder.roundedRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
    moveTo(x + r, y)
    lineTo(x + w - r, y)
    quadTo(x + w, y, x + w, y + r)
    lineTo(x + w, y + h - r)
    quadTo(x + w, y + h, x + w - r, y + h)
    lineTo(x + r, y + h)
    quadTo(x, y + h, x, y + h - r)
    lineTo(x, y + r)
    quadTo(x, y, x + r, y)
    close()
}

/** Solid house silhouette with a 6.5 pt door notch at the bottom centre. */
private val tabGlyphHome: ImageVector by lazy {
    ImageVector.Builder(
        name = "tab_home", defaultWidth = 27.dp, defaultHeight = 24.dp,
        viewportWidth = 27f, viewportHeight = 24f,
    ).apply {
        path(fill = chromeGlyphFill) {
            moveTo(13.5f, 1.2f)
            lineTo(25.6f, 10.6f)
            quadTo(26.3f, 11.2f, 26.3f, 12.0f)
            lineTo(26.3f, 22.5f)
            quadTo(26.3f, 23.5f, 25.3f, 23.5f)
            lineTo(16.75f, 23.5f)
            lineTo(16.75f, 15.0f)
            lineTo(10.25f, 15.0f)
            lineTo(10.25f, 23.5f)
            lineTo(1.7f, 23.5f)
            quadTo(0.7f, 23.5f, 0.7f, 22.5f)
            lineTo(0.7f, 12.0f)
            quadTo(0.7f, 11.2f, 1.4f, 10.6f)
            close()
        }
    }.build()
}

/** Four filled rounded squares with thin gaps. */
private val tabGlyphGrid: ImageVector by lazy {
    ImageVector.Builder(
        name = "tab_grid", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = chromeGlyphFill) {
            roundedRect(1.5f, 2.3f, 9.4f, 9.4f, 2.2f)
            roundedRect(12.1f, 2.3f, 9.4f, 9.4f, 2.2f)
            roundedRect(1.5f, 12.3f, 9.4f, 9.4f, 2.2f)
            roundedRect(12.1f, 12.3f, 9.4f, 9.4f, 2.2f)
        }
    }.build()
}

/**
 * Broadcast: a centre dot with three arcs a side (radii 5.5, 9.5, 13.5,
 * half-angle 40 degrees), the widths the reference ink measures.
 */
private val tabGlyphRadio: ImageVector by lazy {
    ImageVector.Builder(
        name = "tab_radio", defaultWidth = 28.dp, defaultHeight = 24.dp,
        viewportWidth = 28f, viewportHeight = 24f,
    ).apply {
        path(fill = chromeGlyphFill) {
            moveTo(15.5f, 12.0f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -3.0f, 0f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 3.0f, 0f)
            close()
        }
        path(
            stroke = chromeGlyphFill, strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(9.79f, 8.46f)
            arcToRelative(5.5f, 5.5f, 0f, false, false, 0f, 7.08f)
            moveTo(6.72f, 5.89f)
            arcToRelative(9.5f, 9.5f, 0f, false, false, 0f, 12.22f)
            moveTo(3.66f, 3.32f)
            arcToRelative(13.5f, 13.5f, 0f, false, false, 0f, 17.36f)
            moveTo(18.21f, 8.46f)
            arcToRelative(5.5f, 5.5f, 0f, false, true, 0f, 7.08f)
            moveTo(21.28f, 5.89f)
            arcToRelative(9.5f, 9.5f, 0f, false, true, 0f, 12.22f)
            moveTo(24.34f, 3.32f)
            arcToRelative(13.5f, 13.5f, 0f, false, true, 0f, 17.36f)
        }
    }.build()
}

/**
 * Library stack: a smaller square behind a larger one with a thin seam
 * between them, and a music note knocked out of the front square. The
 * note's stem meets its head under an even-odd fill, so the junction
 * carries a sub-pixel seam; it is invisible at 24 pt and the device check
 * is the verdict.
 */
private val tabGlyphLibrary: ImageVector by lazy {
    ImageVector.Builder(
        name = "tab_library", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = chromeGlyphFill) {
            roundedRect(5.0f, 0.5f, 13.7f, 4.5f, 2.0f)
        }
        path(fill = chromeGlyphFill, pathFillType = PathFillType.EvenOdd) {
            roundedRect(2.0f, 6.0f, 19.3f, 17.5f, 2.5f)
            moveTo(11.7f, 20.2f)
            arcToRelative(2.0f, 1.6f, 0f, false, true, -4.0f, 0f)
            arcToRelative(2.0f, 1.6f, 0f, false, true, 4.0f, 0f)
            close()
            moveTo(10.0f, 11.5f)
            lineTo(11.0f, 11.5f)
            lineTo(11.0f, 18.8f)
            lineTo(10.0f, 18.8f)
            close()
            moveTo(11.0f, 11.5f)
            lineTo(15.7f, 12.5f)
            lineTo(15.7f, 17.0f)
            lineTo(11.0f, 18.0f)
            close()
        }
    }.build()
}

/** Thin-ring magnifier with a diagonal handle. */
private val tabGlyphSearch: ImageVector by lazy {
    ImageVector.Builder(
        name = "tab_search", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = chromeGlyphFill, pathFillType = PathFillType.EvenOdd) {
            moveTo(18.3f, 10.8f)
            arcToRelative(8.8f, 8.8f, 0f, false, true, -17.6f, 0f)
            arcToRelative(8.8f, 8.8f, 0f, false, true, 17.6f, 0f)
            close()
            moveTo(16.1f, 10.8f)
            arcToRelative(6.6f, 6.6f, 0f, false, true, -13.2f, 0f)
            arcToRelative(6.6f, 6.6f, 0f, false, true, 13.2f, 0f)
            close()
        }
        path(
            stroke = chromeGlyphFill, strokeLineWidth = 2.4f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(15.0f, 16.3f)
            lineTo(21.6f, 22.9f)
        }
    }.build()
}

/**
 * The glyph for a tab, by label: the reference shapes above, falling back
 * to the tab's own icon for any label this file does not know, so a future
 * tab keeps working instead of rendering blank.
 */
private fun tabGlyph(tab: BottomTab): ImageVector =
    when (tab.label) {
        "Home" -> tabGlyphHome
        "New" -> tabGlyphGrid
        "Radio" -> tabGlyphRadio
        "Library" -> tabGlyphLibrary
        "Search" -> tabGlyphSearch
        else -> tab.icon
    }

/**
 * The glyph's box width: the reference symbols are not all 24 pt wide —
 * the home ink measures 26 pt wide and the broadcast ink 28 pt — so those
 * two draw wider than the square box; the rest are square at
 * [TAB_ICON_SIZE]. The height is [TAB_ICON_SIZE] for every tab.
 */
private fun tabGlyphWidth(tab: BottomTab): Dp =
    when (tab.label) {
        "Home" -> 27.dp
        "Radio" -> 28.dp
        else -> TAB_ICON_SIZE
    }

/**
 * The mini player play glyph: a rounded triangle, wider than the Material
 * play arrow. Measured ink: shipped 11.0 by 13.3 pt, reference 13.7 by
 * 15.0 pt at the 26 dp glyph size.
 */
private val miniPlayerPlay: ImageVector by lazy {
    ImageVector.Builder(
        name = "mini_play", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = chromeGlyphFill) {
            moveTo(6.0f, 6.3f)
            lineTo(6.0f, 17.7f)
            quadTo(6.0f, 19.2f, 7.4f, 18.4f)
            lineTo(17.9f, 13.0f)
            quadTo(19.3f, 12.0f, 17.9f, 11.0f)
            lineTo(7.4f, 5.6f)
            quadTo(6.0f, 4.8f, 6.0f, 6.3f)
            close()
        }
    }.build()
}

/**
 * The selected tab's capsule, fixed rather than content-hugging. The
 * reference capsule is the same size on every tab, about 84 by 54 pt, and
 * wider than the cell it sits in.
 */
private val CHROME_CAPSULE_WIDTH = 84.dp
private val CHROME_CAPSULE_HEIGHT = 54.dp

/** Horizontal padding inside the tab bar pill, from its edge to the first cell. */
private val CHROME_TAB_ROW_SIDE = 9.dp

/** Vertical padding inside the tab bar pill; 4 + 54 + 4 is the 62 pt pill. */
private val CHROME_TAB_ROW_VERTICAL = 4.dp

/** Gap between a tab's glyph and its label. The reference layout gap is about 4 pt. */
private val CHROME_TAB_ICON_LABEL_GAP = 4.dp

/** Tab label size and leading. The reference label's cap height is about 7 pt, a 10 pt label. */
private val CHROME_TAB_LABEL_SIZE = 10.sp
private val CHROME_TAB_LABEL_LINE_HEIGHT = 12.sp

/** Padding around the selected tab's capsule in the minimised row. */
private val CHROME_MINIMISED_CAPSULE_PADDING = 4.dp

/**
 * Mini player row insets. The reference artwork sits about 17 pt in from
 * the pill's left edge and the next glyph about 18 pt from its right edge,
 * which the 40 dp transport slots and the 4 dp gap between them place at a
 * 16 pt start and a 10 pt end padding. Vertical: the row's content band
 * is the 40 dp transport slots, and 40 + 4 + 4 is the 48 pt pill. The
 * 30 dp artwork and the two-line text sit centred in that band, so they
 * stand 9 pt in from the pill's edges, as the reference measures. The old
 * 9 dp padding made the pill 40 + 9 + 9 = 58 dp; the shipped pill
 * measured 56 pt against the reference's 48 pt.
 */
private val CHROME_MINI_START_PADDING = 16.dp
private val CHROME_MINI_END_PADDING = 10.dp
private val CHROME_MINI_VERTICAL_PADDING = 4.dp

/**
 * Mini player title and artist sizes and leading. The reference title is
 * about 13 pt semibold, the artist about 12 pt. The leading is explicit
 * so the two lines total 30 sp, the artwork's height: the text column can
 * never stretch the 48 pt pill whatever the font's natural leading is.
 */
private val CHROME_MINI_TITLE_SIZE = 13.sp
private val CHROME_MINI_TITLE_LINE_HEIGHT = 16.sp
private val CHROME_MINI_ARTIST_SIZE = 12.sp
private val CHROME_MINI_ARTIST_LINE_HEIGHT = 14.sp

/** Gap between the play and next transport slots; the reference centres are 44 pt apart. */
private val CHROME_TRANSPORT_GAP = 4.dp

/** Next glyph size. The reference next glyph's ink is 24 by 14 pt. */
private val CHROME_NEXT_GLYPH_SIZE = 28.dp

/** Haze blur radius for the chrome pills, as the player menu card's. */
private val CHROME_GLASS_BLUR = 28.dp

/**
 * The glass fill: the regular Liquid Glass variant's translucent fill, in
 * the 60–80% range the Liquid Glass guide gives for regular glass — a dark
 * fill in the dark appearance, a light fill in the light appearance, so the
 * material takes its colour from the content behind it while keeping the
 * controls on top legible. The previous dark fill was a white tint at 9%
 * alpha: over the brightest content behind the pill it left the pill
 * effectively transparent, and the content text underneath read straight
 * through the tab labels. The new fills are chosen so that, with no blur
 * at all, a label on the pill still clears 4.5:1 against the brightest
 * possible content behind it: dark 0.68 black gives 7.9:1 for a white
 * label over pure white, light 0.70 white gives 10.0:1 for a black label
 * over pure black.
 */
private const val CHROME_GLASS_FILL_DARK = 0.68f
private const val CHROME_GLASS_FILL_LIGHT = 0.70f

/**
 * The fallback fill: what the pill is when there is no live blur to lean
 * on — the reduce-dynamic-blur setting is on, or the haze source is not
 * registered for any other reason. Deliberately more opaque than the
 * blur-path fill (the blur is what smears content text; without it only
 * opacity can), and the value the solid branch of [chromeGlass] paints:
 * dark 0.82 black gives 13.6:1 for a white label over pure white, light
 * 0.85 white gives 14.8:1 for a black label over pure black.
 */
private const val CHROME_GLASS_FALLBACK_DARK = 0.82f
private const val CHROME_GLASS_FALLBACK_LIGHT = 0.85f

/** The hairline rim around the pills, as the player menu card's border, strengthened so the pill's edge still reads where the darker fill meets dark content. */
private const val CHROME_GLASS_BORDER_DARK = 0.16f
private const val CHROME_GLASS_BORDER_LIGHT = 0.10f

/**
 * The glass the chrome pills are made of: the regular Liquid Glass variant
 * — a live blur over the pages, with a translucent fill so the content
 * behind stays visible as blurred shape and colour while the controls on
 * top stay legible. The fill is the blur-path fill from the constants
 * above (a dark fill in the dark appearance, a light fill in the light
 * one); the fallback tint is the separate, more opaque fallback fill, so
 * when the haze source is not registered the pill renders as a near-opaque
 * tint rather than as clear glass: the blur is reduced, the legibility is
 * not.
 */
@Composable
private fun chromeHazeStyle(): HazeStyle {
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val fill = if (light) {
        Color.White.copy(alpha = CHROME_GLASS_FILL_LIGHT)
    } else {
        Color.Black.copy(alpha = CHROME_GLASS_FILL_DARK)
    }
    val fallback = if (light) {
        Color.White.copy(alpha = CHROME_GLASS_FALLBACK_LIGHT)
    } else {
        Color.Black.copy(alpha = CHROME_GLASS_FALLBACK_DARK)
    }
    return HazeStyle(
        backgroundColor = fill,
        tints = emptyList(),
        blurRadius = CHROME_GLASS_BLUR,
        noiseFactor = 0f,
        fallbackTint = HazeTint(fallback),
    )
}

/** The hairline rim around the chrome pills. */
@Composable
private fun chromeGlassBorder(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = CHROME_GLASS_BORDER_LIGHT)
    } else {
        Color.White.copy(alpha = CHROME_GLASS_BORDER_DARK)
    }

/**
 * The chrome pills' glass, as one modifier: clip to the pill, then the
 * material, then the rim. The clip comes first, as the player menu card
 * does it, so the blur is cut to the pill.
 *
 * Two materials, one shape. With the live blur on, the pill is the haze
 * effect over the call site's source, with the blur-path fill over the
 * blurred pages. With the reduce-dynamic-blur setting on, the pill is a
 * solid fill at the fallback opacity instead — the setting removes the
 * blur, never the legibility, and the solid branch does not depend on the
 * haze fallback tint rendering when no source is registered. Either way
 * no pill is ever transparent: the fill alone, with no blur at all, keeps
 * every label on the pill above 4.5:1 against the brightest content
 * behind it.
 */
@Composable
private fun Modifier.chromeGlass(
    hazeState: HazeState,
    style: HazeStyle,
    border: Color,
    shape: RoundedCornerShape,
    reduceDynamicBlur: Boolean,
): Modifier {
    val fallbackFill = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = CHROME_GLASS_FALLBACK_LIGHT)
    } else {
        Color.Black.copy(alpha = CHROME_GLASS_FALLBACK_DARK)
    }
    return clip(shape)
        .then(
            if (reduceDynamicBlur) {
                Modifier.background(fallbackFill, shape)
            } else {
                Modifier.optimizedHazeEffect(hazeState, style)
            },
        )
        .border(1.dp, border, shape)
}

/**
 * The mini player title: Footnote-sized semibold, as the reference pill
 * sets it — smaller than the theme's titleMedium, which reads a size too
 * large beside the 30 dp artwork. The leading is explicit (see
 * [CHROME_MINI_TITLE_LINE_HEIGHT]): the theme style carries no leading
 * of its own, and the title line is part of what sets the pill's height.
 */
@Composable
private fun miniPlayerTitleStyle(): TextStyle =
    MaterialTheme.typography.titleMedium.copy(
        fontSize = CHROME_MINI_TITLE_SIZE,
        lineHeight = CHROME_MINI_TITLE_LINE_HEIGHT,
        fontWeight = FontWeight.SemiBold,
    )

/**
 * The floating chrome: a glass mini player pill above a glass tab bar pill,
 * or — once the scroll connection has minimised the bar — a single glass
 * pill holding the selected tab beside a compact mini player.
 *
 * The parameter list mirrors GlassNavBar's so the call site keeps every
 * argument it already passes; only the composable name changes.
 */
@Composable
fun AppleMusicChrome(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    scrollConnection: FloatingTabBarScrollConnection,
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    /** @see com.music.laya.data.listentogether.ListenTogether.State.controlsLocked */
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    /** Where the player's artwork lands when it closes into this bar. */
    dock: PlayerDock? = null,
    /** Dragging the bar's player up into the full player. */
    pull: MiniPlayerPull? = null,
    /** The haze state the pills sample; the call site registers the pages as its source. */
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    // Held for the same reason GlassNavBar holds it: the glass below closes
    // over this shape, and a fresh RoundedCornerShape each pass means a
    // fresh modifier chain and a recomposition on every frame.
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val contentColor = glassContentColor()
    val selectedColor = appleMusicBlue()
    val glassStyle = chromeHazeStyle()
    val glassBorder = chromeGlassBorder()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()

    // Minimised only while a track is loaded: with nothing playing there is
    // no accessory to fold inline with, so the full tab bar stays up.
    val minimized = scrollConnection.isInline && song != null

    // The bottom margin dips into the safe area the way the reference pill
    // does: the navigation-bar inset less the overhang, never below the
    // minimum, so the pill clears the home indicator on every device.
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomMargin = maxOf(navBarBottom - CHROME_BOTTOM_OVERHANG, CHROME_BOTTOM_MIN)
    Column(
        modifier = modifier
            .padding(horizontal = CHROME_SIDE_MARGIN)
            .padding(bottom = bottomMargin)
            .fillMaxWidth(),
    ) {
        if (minimized) {
            val current = song!!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .chromeGlass(hazeState, glassStyle, glassBorder, pillShape, reduceDynamicBlur),
            ) {
                SelectedTabCapsule(
                    tab = tabs[selectedIndex],
                    tint = selectedColor,
                    pillShape = pillShape,
                    onClick = {
                        haptics.play(Haptic.Select)
                        scrollConnection.expand()
                    },
                    modifier = Modifier.padding(CHROME_MINIMISED_CAPSULE_PADDING),
                )
                AppleMusicMiniPlayer(
                    song = current,
                    isInline = true,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    contentColor = contentColor,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onExpand = onExpand,
                    controlsLocked = controlsLocked,
                    onBlockedControl = onBlockedControl,
                    dock = dock,
                    pull = pull,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            if (song != null) {
                AppleMusicMiniPlayer(
                    song = song,
                    isInline = false,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    contentColor = contentColor,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onExpand = onExpand,
                    controlsLocked = controlsLocked,
                    onBlockedControl = onBlockedControl,
                    dock = dock,
                    pull = pull,
                    modifier = Modifier.fillMaxWidth().chromeGlass(hazeState, glassStyle, glassBorder, pillShape, reduceDynamicBlur),
                )
                Spacer(Modifier.height(CHROME_PILL_GAP))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .chromeGlass(hazeState, glassStyle, glassBorder, pillShape, reduceDynamicBlur)
                    .padding(horizontal = CHROME_TAB_ROW_SIDE, vertical = CHROME_TAB_ROW_VERTICAL),
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == selectedIndex
                    Box(
                        // The cell is the touch target; the capsule inside
                        // it is wider than the cell, so the click lives here
                        // rather than on the capsule, or neighbouring tabs
                        // would share the overlap.
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) haptics.play(Haptic.Select)
                                    onTabSelected(index)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        TabCell(
                            tab = tab,
                            isSelected = isSelected,
                            tint = if (isSelected) selectedColor else contentColor,
                            pillShape = pillShape,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One tab's icon stacked over its single-word label, in a dark capsule when
 * selected. The capsule is a fixed size wider than the cell, as the
 * reference pill is; the cell itself is the touch target, so the tappable
 * area stays the full fifth of the bar.
 */
@Composable
private fun TabCell(
    tab: BottomTab,
    isSelected: Boolean,
    tint: Color,
    pillShape: RoundedCornerShape,
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(CHROME_CAPSULE_WIDTH, CHROME_CAPSULE_HEIGHT)
            .background(
                color = if (isSelected) selectedTabPillColor() else Color.Transparent,
                shape = pillShape,
            ),
    ) {
        TabCellContent(tab = tab, tint = tint)
    }
}

/**
 * A tab's icon over its label, shared by [TabCell] and
 * [SelectedTabCapsule] so the two densities of the selected tab can never
 * drift apart. The label is 10 pt semibold on a 12 pt leading: the
 * reference label's cap height is about 7 pt.
 */
@Composable
private fun TabCellContent(tab: BottomTab, tint: Color) {
    Icon(
        imageVector = tabGlyph(tab),
        contentDescription = tab.label,
        tint = tint,
        modifier = Modifier.size(tabGlyphWidth(tab), TAB_ICON_SIZE),
    )
    Text(
        text = tab.label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = CHROME_TAB_LABEL_SIZE,
            lineHeight = CHROME_TAB_LABEL_LINE_HEIGHT,
            fontWeight = FontWeight.SemiBold,
            // +0.12 pt at 10 pt, Apple's tracking for this size
            // (typography.md › Tracking values). The slot leaves the
            // spacing unspecified, so without this the label renders
            // with no tracking at all.
            letterSpacing = 0.12.sp,
        ),
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = CHROME_TAB_ICON_LABEL_GAP),
    )
}

/**
 * The selected tab on its own, as the minimised row's left end: the same
 * capsule and content as [TabCell], but tapping it expands the bar instead
 * of switching tabs — there is nothing else to switch to while minimised.
 */
@Composable
private fun SelectedTabCapsule(
    tab: BottomTab,
    tint: Color,
    pillShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .size(CHROME_CAPSULE_WIDTH, CHROME_CAPSULE_HEIGHT)
            .background(color = selectedTabPillColor(), shape = pillShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
    ) {
        TabCellContent(tab = tab, tint = tint)
    }
}

/**
 * The mini player pill: square artwork, title, artist, play/pause, next.
 *
 * Two densities of the same row, as the old bar's: expanded, the full row
 * with the artist line and the next button; minimised, the artwork turns
 * into a circle, the artist line and the next button drop, and the title
 * keeps its size so the row still reads as the same component folded up.
 * Previous is not a visible button in either density — the reference pill
 * shows play and next only — but the swipe gestures below still carry it:
 * swiping right goes back a track.
 *
 * The content is the old bar's — same artwork, same transport, same
 * haptics — and the press response belongs to the glass rather than the
 * row: a surface you can push on is the whole point of the material.
 */
@Composable
private fun AppleMusicMiniPlayer(
    song: Song,
    isInline: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    contentColor: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    dock: PlayerDock?,
    pull: MiniPlayerPull?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerPressScale",
    )

    val artSize = if (isInline) 24.dp else 30.dp
    // Minimised, the cover is a circle, as the old bar's was: it sits at the
    // round end of a pill and echoes it. Expanded it keeps its rounded
    // square. Half the size rather than a percent so the player, flying its
    // artwork into this cover as it closes, can round off into the same
    // radius it lands on — see [playerDockArt].
    val artCorner = if (isInline) artSize / 2 else 8.dp
    val glyphSlot = if (isInline) 28.dp else 40.dp
    val glyphSize = if (isInline) 20.dp else 26.dp

    Box(
        contentAlignment = Alignment.Center,
        // The gestures and the tap belong to the whole glass surface, not
        // the row centred in it. A pull started in the strip above or below
        // the row went nowhere on a bar only a few dozen dp tall.
        modifier = Modifier
            .miniPlayerGestures(
                pull = pull,
                onNext = {
                    haptics.play(Haptic.SkipNext)
                    onNext()
                },
                onPrevious = {
                    haptics.play(Haptic.SkipPrevious)
                    onPrevious()
                },
                locked = controlsLocked,
                onBlocked = onBlockedControl,
            )
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(modifier)
            .clickable(
                interactionSource = pressSource,
                indication = null,
                onClick = onExpand,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isInline) 8.dp else CHROME_MINI_START_PADDING,
                    end = if (isInline) 8.dp else CHROME_MINI_END_PADDING,
                    top = if (isInline) 4.dp else CHROME_MINI_VERTICAL_PADDING,
                    bottom = if (isInline) 4.dp else CHROME_MINI_VERTICAL_PADDING,
                ),
        ) {
            MiniPlayerArtwork(song = song, artSize = artSize, artCorner = artCorner, dock = dock)
            Spacer(Modifier.width(if (isInline) 8.dp else 10.dp))
            if (isInline) {
                Text(
                    text = song.title,
                    // The same size the expanded row sets it in. Minimising
                    // the bar drops the artist line and the next button, not
                    // the title's weight in the row — a title that shrank as
                    // well would read as a different component rather than
                    // the same one folded up.
                    style = miniPlayerTitleStyle(),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(Modifier.weight(1f)) {
                    ExplicitSongTitle(
                        song = song,
                        style = miniPlayerTitleStyle(),
                        color = contentColor,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = CHROME_MINI_ARTIST_SIZE,
                            lineHeight = CHROME_MINI_ARTIST_LINE_HEIGHT,
                        ),
                        color = contentColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isLoading) {
                Box(Modifier.size(glyphSlot), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(if (isInline) 18.dp else 22.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                        onPlayPause()
                    },
                    modifier = Modifier.size(glyphSlot),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else miniPlayerPlay,
                        contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                        tint = contentColor,
                        modifier = Modifier.size(glyphSize),
                    )
                }
            }
            // Dropped minimised: the compact row shares its width with the
            // selected tab capsule, and the title is what has to survive
            // that, not a second transport button. Previous is not shown in
            // either density — see the header note.
            if (!isInline) {
                Spacer(Modifier.width(CHROME_TRANSPORT_GAP))
                IconButton(
                    onClick = {
                        haptics.play(Haptic.SkipNext)
                        onNext()
                    },
                    enabled = !controlsLocked,
                    modifier = Modifier.size(glyphSlot),
                ) {
                    MiniPlayerNextGlyph(
                        tint = contentColor.copy(alpha = if (controlsLocked) 0.3f else 1f),
                        size = CHROME_NEXT_GLYPH_SIZE,
                    )
                }
            }
        }
    }
}

/**
 * The mini player's cover, as one end of the player opening and closing.
 * Shared by both densities, so whichever is on screen is the one the
 * player flies to. The artwork block is the old bar's verbatim: remote
 * artwork, the AutoMix transition where the host provides it, and the
 * music video in the cover's place when Settings asks for it.
 */
@Composable
private fun MiniPlayerArtwork(
    song: Song,
    artSize: Dp,
    artCorner: Dp,
    dock: PlayerDock?,
) {
    Box(
        modifier = Modifier
            .size(artSize)
            // Whichever of the two densities is on screen is the one the
            // player flies to: only one is composed at rest.
            .playerDockArt(dock, artCorner)
            .clip(RoundedCornerShape(artCorner))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val miniArtModel = rememberRemoteArtworkUrl(song)?.artworkAt(ROW_ART_PX)
        // AutoMix's artwork transition, where the host provides it.
        val autoMixArtwork = LocalMiniAutoMixArtwork.current
        if (autoMixArtwork != null) autoMixArtwork(miniArtModel, Modifier.matchParentSize()) else AsyncImage(
            model = miniArtModel,
            contentDescription = null,
            // A music video's frame is 16:9: cropped to the square, as every other cover is.
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        // The music video in the cover's place, when asked for in Settings — and, under
        // "Prefer music-only version", only once the listener switched to the video.
        val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()
        val watchingVideo by MusicVideoChoice.watching.collectAsStateWithLifecycle()
        val hidingVideo by MusicVideoChoice.hiding.collectAsStateWithLifecycle()
        if (MusicVideoChoice.pictureWanted(song, preferMusicOnly, watchingVideo, hidingVideo)) {
            PlayerPlatform.host.MiniPlayerVideo(song.videoId, Modifier.matchParentSize())
        }
    }
}
