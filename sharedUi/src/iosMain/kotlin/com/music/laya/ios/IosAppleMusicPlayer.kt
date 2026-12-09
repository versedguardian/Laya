/*
 * iOS-only full player: the shared Now Playing screen in the reference
 * player's presentation, with the player's own "..." menu rendered in place.
 *
 * The shared screen already is the reference layout — large sleeve, credits,
 * scrubber with the quality badge, transport, volume, and the bottom row —
 * so this file does not re-draw the player. It changes only what differs on
 * iOS, and only by passing the shared screen two defaulted presentation
 * flags:
 * - the playback-mode pills live at the top of the queue (three: shuffle,
 *   repeat, autoplay), and the output capsule and lyrics glyph stay put
 *   while the queue is open, as in the reference queue view;
 * - the origin caption above the artwork is hidden, as in the reference
 *   main view (the way back to the source lives in the menu below).
 *
 * The "..." menu is this file's: the shared screen hands the tap to its
 * menu callback, and this file answers with a glass card over the player —
 * Go to Artist, Go to Album, Go to Playlist, then the quality rows the host
 * offers for this track, then More Actions, which opens the host's full song
 * menu. Nothing the host menu offers is lost: sleep timer, revert, upgrade,
 * play next, add to queue, playlist adds, song info and the rest all live
 * there, one row away.
 *
 * Every row maps to a real feature. A row is shown only when it has a
 * destination: the album row needs an album id, the playlist row needs a
 * browse-page source, the revert row needs a track playing from a source
 * with a download-free original to go back to, and the upgrade row needs a
 * source that can still offer a better copy. The reference's fourth queue
 * pill (its automatic mix) has no toggle in Laya — the mix runs on its own —
 * so there is no pill for it here.
 */

package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.laya.data.lyrics.LyricLine
import com.music.laya.data.lyrics.LyricsSource
import com.music.laya.data.model.LikeStatus
import com.music.laya.data.model.PlaybackSourceType
import com.music.laya.data.model.Song
import com.music.laya.data.sources.SourceResolver
import com.music.laya.playback.PlaybackPosition
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.player_go_to_album
import com.music.laya.sharedui.resources.player_go_to_artist
import com.music.laya.sharedui.resources.player_go_to_playlist
import com.music.laya.sharedui.resources.player_more_actions
import com.music.laya.sharedui.resources.revert_to_original
import com.music.laya.sharedui.resources.upgrade_quality
import com.music.laya.ui.LyricsProviderState
import com.music.laya.ui.components.optimizedHazeEffect
import com.music.laya.ui.player.NowPlayingScreen
import com.music.laya.ui.player.QueueActions
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeSource
import org.jetbrains.compose.resources.stringResource

/**
 * The full player, as the reference shows it. Mirrors
 * [NowPlayingScreen]'s parameters, except the host menu is reached through
 * [onOpenHostMenu] (the "More Actions" row) instead of [NowPlayingScreen]'s
 * own menu callback, which this file intercepts for its in-player menu.
 *
 * [playingFromSource], [onRevertToOriginal], [onUpgradeQuality] and
 * [upgradeInProgress] come from the host player and gate the menu's quality
 * rows, the same conditions the host menu uses. The menu has no hardware
 * back key on iOS; a tap on the dimmed area around the card dismisses it.
 */
@Composable
@OptIn(ExperimentalHazeApi::class)
fun IosAppleMusicPlayer(
    song: Song,
    playedBy: String? = null,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    audioVersionSwitching: Boolean,
    qualityUpgraded: Boolean,
    queue: List<Song>,
    queueIndex: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    signedIn: Boolean,
    accountName: String?,
    likeStatus: LikeStatus,
    onToggleLike: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onBlockedControl: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveInQueue: (Int, Int) -> Unit,
    onQueueDragActiveChange: (Boolean) -> Unit = {},
    onClearQueue: () -> Unit,
    queueActions: QueueActions? = null,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (browseId: String?, name: String) -> Unit,
    onOpenPlaybackSource: () -> Unit,
    onListenTogether: () -> Unit,
    onToggleVideo: (() -> Unit)? = null,
    lyrics: List<LyricLine>?,
    lyricsSource: LyricsSource?,
    lyricsProviderStates: Map<LyricsSource, LyricsProviderState>,
    onSelectLyricsProvider: (LyricsSource) -> Unit,
    lyricsUnavailable: Boolean,
    lyricsOffsetOpen: Boolean,
    onDismissLyricsOffset: () -> Unit,
    windowWidth: Dp,
    windowHeight: Dp,
    /** Opens the host's full song menu — the "More Actions" row. */
    onOpenHostMenu: () -> Unit,
    /** The track is playing from a non-YouTube source; gates the revert row. */
    playingFromSource: Boolean = false,
    /** Back to the track's YouTube audio; null where the host offers no revert. */
    onRevertToOriginal: (() -> Unit)? = null,
    /** Ask the sources again for a better copy; null where the host offers none. */
    onUpgradeQuality: (() -> Unit)? = null,
    /** An upgrade lookup is running; the upgrade row waits on it. */
    upgradeInProgress: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val menuHaze = remember { HazeState() }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pinnedOriginals by IosOriginalVersion.pinned.collectAsState()
    val downloadedFile = IosDownloads.fileUrl(song.videoId)
    val canRevert = playingFromSource && song.videoId !in pinnedOriginals && downloadedFile == null
    val canUpgrade = downloadedFile == null &&
        (song.videoId in pinnedOriginals || (!playingFromSource && SourceResolver.canSubstituteForYouTube()))
    // The playlist row only where the source is a browse page distinct from
    // the album — otherwise it would repeat the album row above it.
    val goToPlaylist = song.playbackSourceType == PlaybackSourceType.BROWSE &&
        song.playbackSourceId != null && song.playbackSourceId != song.albumId

    Box(modifier = modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().hazeSource(menuHaze)) {
            NowPlayingScreen(
                song = song,
                playedBy = playedBy,
                isPlaying = isPlaying,
                isLoading = isLoading,
                position = position,
                durationMs = durationMs,
                audioVersionSwitching = audioVersionSwitching,
                qualityUpgraded = qualityUpgraded,
                queue = queue,
                queueIndex = queueIndex,
                hasPrevious = hasPrevious,
                hasNext = hasNext,
                repeatMode = repeatMode,
                shuffleEnabled = shuffleEnabled,
                autoplayEnabled = autoplayEnabled,
                signedIn = signedIn,
                accountName = accountName,
                likeStatus = likeStatus,
                onToggleLike = onToggleLike,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onBlockedControl = onBlockedControl,
                onSeek = onSeek,
                onSeekFraction = onSeekFraction,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onToggleAutoplay = onToggleAutoplay,
                onJumpTo = onJumpTo,
                onRemoveFromQueue = onRemoveFromQueue,
                onMoveInQueue = onMoveInQueue,
                onQueueDragActiveChange = onQueueDragActiveChange,
                onClearQueue = onClearQueue,
                queueActions = queueActions,
                onOpenMenu = { menuOpen = true },
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onOpenPlaybackSource = onOpenPlaybackSource,
                onListenTogether = onListenTogether,
                onToggleVideo = onToggleVideo,
                lyrics = lyrics,
                lyricsSource = lyricsSource,
                lyricsProviderStates = lyricsProviderStates,
                onSelectLyricsProvider = onSelectLyricsProvider,
                lyricsUnavailable = lyricsUnavailable,
                lyricsOffsetOpen = lyricsOffsetOpen,
                onDismissLyricsOffset = onDismissLyricsOffset,
                windowWidth = windowWidth,
                windowHeight = windowHeight,
                queuePillsAtTop = true,
                hideOriginCaption = true,
            )
        }
        if (menuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { menuOpen = false },
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    PlayerMenuCard(
                        song = song,
                        dark = dark,
                        hazeState = menuHaze,
                        canRevert = canRevert,
                        canUpgrade = canUpgrade,
                        upgradeInProgress = upgradeInProgress,
                        goToPlaylist = goToPlaylist,
                        onDismiss = { menuOpen = false },
                        onGoToArtist = { onOpenArtist(song.artistId, song.artist) },
                        onGoToAlbum = { song.albumId?.let(onOpenAlbum) },
                        onGoToPlaylist = onOpenPlaybackSource,
                        onRevert = { onRevertToOriginal?.invoke() },
                        onUpgrade = { onUpgradeQuality?.invoke() },
                        onMoreActions = onOpenHostMenu,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = maxHeight * 0.16f)
                            .fillMaxWidth(0.72f)
                            .widthIn(max = 340.dp),
                    )
                }
            }
        }
    }
}

/**
 * The player's "..." menu as a glass card over the player, in the
 * reference's presentation: icon + title + subtitle rows, no dividers, the
 * artwork blurred through the card. Rows dismiss the card before acting.
 * The card is a little wider than the reference's (about 72% of the width
 * rather than 58%) so real source titles fit without truncation.
 */
@Composable
@OptIn(ExperimentalHazeApi::class)
private fun PlayerMenuCard(
    song: Song,
    dark: Boolean,
    hazeState: HazeState,
    canRevert: Boolean,
    canUpgrade: Boolean,
    upgradeInProgress: Boolean,
    goToPlaylist: Boolean,
    onDismiss: () -> Unit,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToPlaylist: () -> Unit,
    onRevert: () -> Unit,
    onUpgrade: () -> Unit,
    onMoreActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardFill = if (dark) Color.Black.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.60f)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val titleColor = if (dark) Color.White else Color.Black
    val subtitleColor = titleColor.copy(alpha = 0.55f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .optimizedHazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = cardFill,
                    tints = emptyList(),
                    blurRadius = 28.dp,
                    noiseFactor = 0f,
                    fallbackTint = HazeTint(cardFill),
                ),
            )
            .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        PlayerMenuRow(
            icon = Icons.Rounded.Mic,
            title = stringResource(Res.string.player_go_to_artist),
            subtitle = song.artist,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            enabled = true,
            onClick = { onDismiss(); onGoToArtist() },
        )
        if (song.albumId != null) {
            PlayerMenuRow(
                icon = Icons.Rounded.Album,
                title = stringResource(Res.string.player_go_to_album),
                subtitle = song.albumName,
                titleColor = titleColor,
                subtitleColor = subtitleColor,
                enabled = true,
                onClick = { onDismiss(); onGoToAlbum() },
            )
        }
        if (goToPlaylist) {
            PlayerMenuRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = stringResource(Res.string.player_go_to_playlist),
                subtitle = song.playbackSource ?: song.albumName,
                titleColor = titleColor,
                subtitleColor = subtitleColor,
                enabled = true,
                onClick = { onDismiss(); onGoToPlaylist() },
            )
        }
        if (canRevert) {
            PlayerMenuRow(
                icon = Icons.AutoMirrored.Rounded.Undo,
                title = stringResource(Res.string.revert_to_original),
                subtitle = null,
                titleColor = titleColor,
                subtitleColor = subtitleColor,
                enabled = true,
                onClick = { onDismiss(); onRevert() },
            )
        }
        if (canUpgrade) {
            PlayerMenuRow(
                icon = Icons.Rounded.HighQuality,
                title = stringResource(Res.string.upgrade_quality),
                subtitle = null,
                titleColor = titleColor,
                subtitleColor = subtitleColor,
                enabled = !upgradeInProgress,
                onClick = { onDismiss(); onUpgrade() },
            )
        }
        PlayerMenuRow(
            icon = Icons.Rounded.MoreHoriz,
            title = stringResource(Res.string.player_more_actions),
            subtitle = null,
            titleColor = titleColor,
            subtitleColor = subtitleColor,
            enabled = true,
            onClick = { onDismiss(); onMoreActions() },
        )
    }
}

/** One row of the player menu: leading icon, title, optional subtitle. */
@Composable
private fun PlayerMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    titleColor: Color,
    subtitleColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (pressed) titleColor.copy(alpha = 0.08f) else Color.Transparent,
                RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = interactionSource, indication = null, enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = titleColor.copy(alpha = if (enabled) 1f else 0.4f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor.copy(alpha = if (enabled) 1f else 0.4f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor.copy(alpha = if (enabled) 1f else 0.4f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
