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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.music.laya.ui.components.BAR_GUTTER
import com.music.laya.ui.components.BottomTab
import com.music.laya.ui.components.ExplicitSongTitle
import com.music.laya.ui.components.MiniPlayerNextGlyph
import com.music.laya.ui.components.MiniPlayerPull
import com.music.laya.ui.components.PILL_INSET
import com.music.laya.ui.components.TAB_ICON_LABEL_GAP
import com.music.laya.ui.components.TAB_VERTICAL_PADDING
import com.music.laya.ui.components.floatingBarInsets
import com.music.laya.ui.components.floatingtabbar.FloatingTabBarScrollConnection
import com.music.laya.ui.components.glassBarTint
import com.music.laya.ui.components.glassContentColor
import com.music.laya.ui.components.liquidGlass
import com.music.laya.ui.components.miniPlayerGestures
import com.music.laya.ui.components.playerDockArt
import com.music.laya.ui.haptics.Haptic
import com.music.laya.ui.haptics.rememberHaptics
import com.music.laya.ui.player.LocalMiniAutoMixArtwork
import com.music.laya.ui.player.PlayerDock
import com.music.laya.ui.player.PlayerPlatform
import com.music.laya.ui.player.rememberRemoteArtworkUrl
import org.jetbrains.compose.resources.stringResource

/**
 * The platform blue for the selected tab's icon and label, in both
 * appearances. The theme's own accent cannot supply it: the app theme's
 * primary is monochrome, so the blue is the system blue in each appearance,
 * as the reference uses it.
 */
@Composable
private fun appleMusicBlue(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF007AFF)
    else Color(0xFF0A84FF)

/**
 * The dark capsule behind the selected tab. A translucent black over the
 * bar's glass, darker than the bar in both appearances — the reference pill
 * reads as a dark capsule, not as a lighter lift.
 *
 * The alphas are set by the contrast they give the blue label on the pill:
 * about 5.4:1 in the dark appearance (blue #0A84FF on the near-black the
 * 0.55 fill comes to over the dark bar) and about 4.6:1 in the light
 * appearance (blue #007AFF on the near-black the 0.92 fill comes to over
 * the light bar). Both clear the 4.5:1 minimum for small text; confirm the
 * realised values on a device, since the glass underneath is translucent.
 */
@Composable
private fun selectedTabPillColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = SELECTED_PILL_ALPHA_LIGHT)
    } else {
        Color.Black.copy(alpha = SELECTED_PILL_ALPHA_DARK)
    }

private const val SELECTED_PILL_ALPHA_LIGHT = 0.92f
private const val SELECTED_PILL_ALPHA_DARK = 0.55f

/** Gap between the mini player pill and the tab bar pill. */
private val CHROME_PILL_GAP = 8.dp

/** Tab glyph size, as the old bar's. */
private val TAB_ICON_SIZE = 25.dp

/** Horizontal padding inside a selected tab's capsule. */
private val TAB_PILL_SIDE_PADDING = 12.dp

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
    modifier: Modifier = Modifier,
) {
    // Held for the same reason GlassNavBar holds it: the glass factory below
    // closes over this shape, and a fresh RoundedCornerShape each pass means
    // a fresh factory lambda and a recomposition on every frame.
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val contentColor = glassContentColor()
    val selectedColor = appleMusicBlue()
    val barTint = glassBarTint()
    val haptics = rememberHaptics()

    // Minimised only while a track is loaded: with nothing playing there is
    // no accessory to fold inline with, so the full tab bar stays up.
    val minimized = scrollConnection.isInline && song != null

    Column(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = BAR_GUTTER)
            .padding(bottom = 2.dp)
            .fillMaxWidth(),
    ) {
        if (minimized) {
            val current = song!!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = pillShape, surfaceTint = barTint),
            ) {
                SelectedTabCapsule(
                    tab = tabs[selectedIndex],
                    tint = selectedColor,
                    pillShape = pillShape,
                    onClick = {
                        haptics.play(Haptic.Select)
                        scrollConnection.expand()
                    },
                    modifier = Modifier.padding(PILL_INSET),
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
                    modifier = Modifier.fillMaxWidth().liquidGlass(shape = pillShape, surfaceTint = barTint),
                )
                Spacer(Modifier.height(CHROME_PILL_GAP))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = pillShape, surfaceTint = barTint)
                    .padding(PILL_INSET),
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        TabCell(
                            tab = tab,
                            isSelected = isSelected,
                            tint = if (isSelected) selectedColor else contentColor,
                            pillShape = pillShape,
                            onClick = {
                                if (!isSelected) haptics.play(Haptic.Select)
                                onTabSelected(index)
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * One tab's icon stacked over its single-word label, in a dark capsule when
 * selected. The capsule hugs its content rather than filling the cell, as
 * the reference pill does; the cell itself is the touch target, so the
 * tappable area stays the full fifth of the bar.
 */
@Composable
private fun TabCell(
    tab: BottomTab,
    isSelected: Boolean,
    tint: Color,
    pillShape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(
                color = if (isSelected) selectedTabPillColor() else Color.Transparent,
                shape = pillShape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = TAB_PILL_SIDE_PADDING, vertical = TAB_VERTICAL_PADDING),
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(TAB_ICON_SIZE),
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP),
        )
    }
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
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(color = selectedTabPillColor(), shape = pillShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = TAB_PILL_SIDE_PADDING, vertical = TAB_VERTICAL_PADDING),
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(TAB_ICON_SIZE),
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP),
        )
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

    val artSize = if (isInline) 32.dp else 40.dp
    // Minimised, the cover is a circle, as the old bar's was: it sits at the
    // round end of a pill and echoes it. Expanded it keeps its rounded
    // square. Half the size rather than a percent so the player, flying its
    // artwork into this cover as it closes, can round off into the same
    // radius it lands on — see [playerDockArt].
    val artCorner = if (isInline) artSize / 2 else 8.dp
    val glyphSlot = if (isInline) 32.dp else 40.dp
    val glyphSize = if (isInline) 24.dp else 32.dp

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
                    horizontal = if (isInline) 8.dp else 12.dp,
                    vertical = if (isInline) 4.dp else 8.dp,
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
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(Modifier.weight(1f)) {
                    ExplicitSongTitle(
                        song = song,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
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
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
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
                Spacer(Modifier.width(8.dp))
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
