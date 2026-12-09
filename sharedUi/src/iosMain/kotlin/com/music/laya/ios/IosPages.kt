package com.music.laya.ios

import androidx.compose.runtime.LaunchedEffect
import com.music.laya.ui.components.ExplicitSongTitle
import com.music.laya.data.aifilter.AiSongs
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.music.laya.sharedui.resources.listening_history
import com.music.laya.sharedui.resources.settings
import com.music.laya.ui.components.thumbnailBorder
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.music.laya.data.YtMusicRepository
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.laya.data.model.Account
import com.music.laya.data.model.SPOTIFY_MISSING_PREFIX
import com.music.laya.data.model.SPOTIFY_PENDING_PREFIX
import com.music.laya.data.spotify.SPOTIFY_PAGE_PREFIX
import com.music.laya.data.spotify.SpotifyImporter
import com.music.laya.data.spotify.SpotifyLibrary
import com.music.laya.data.spotify.SpotifyTrack
import com.music.laya.sharedui.resources.spotify_empty_tracks
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.getString
import com.music.laya.sharedui.resources.no_internet_connection
import com.music.laya.sharedui.resources.something_went_wrong
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import com.music.laya.sharedui.resources.Res
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.height
import com.music.laya.sharedui.resources.cancel
import com.music.laya.sharedui.resources.save
import com.music.laya.data.model.BrowseType
import com.music.laya.data.model.DetailPage
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.MoodGenre
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import com.music.laya.sharedui.resources.add_to_local_playlist
import com.music.laya.sharedui.resources.add_to_playlist
import com.music.laya.sharedui.resources.remove_from_history
import com.music.laya.sharedui.resources.add_to_queue
import com.music.laya.sharedui.resources.copy_log
import com.music.laya.sharedui.resources.dislike
import com.music.laya.sharedui.resources.like
import com.music.laya.sharedui.resources.no_tracks_here
import com.music.laya.sharedui.resources.nothing_to_explore
import com.music.laya.sharedui.resources.open_album
import com.music.laya.sharedui.resources.open_artist
import com.music.laya.sharedui.resources.play_next
import com.music.laya.sharedui.resources.remove_from_liked
import com.music.laya.sharedui.resources.remove_from_playlist
import com.music.laya.sharedui.resources.revert_to_original
import com.music.laya.sharedui.resources.share
import com.music.laya.sharedui.resources.sleep_timer
import com.music.laya.sharedui.resources.song_info
import com.music.laya.sharedui.resources.undo_dislike
import com.music.laya.sharedui.resources.upgrade_quality
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.laya.sharedui.resources.create_station
import com.music.laya.sharedui.resources.delete
import com.music.laya.sharedui.resources.download
import com.music.laya.sharedui.resources.download_downloading
import com.music.laya.sharedui.resources.download_queued
import com.music.laya.sharedui.resources.download_saved
import com.music.laya.sharedui.resources.retry
import com.music.laya.sharedui.resources.go_to

/** A pushed page: an album / artist / playlist, or a mood / genre's playlists. */
internal sealed interface IosPage {
    class Detail(val page: DetailPage) : IosPage
    class Mood(val item: MoodGenre, val shelves: UiState<List<HomeShelf>>) : IosPage
    data object Settings : IosPage
    data object Spotify : IosPage
    data object Equalizer : IosPage
    data object Sources : IosPage
    data object LyricsSources : IosPage
    data object ListenTogether : IosPage
    data object Replay : IosPage
    data object Recognize : IosPage
    class History(val songs: UiState<List<Song>>) : IosPage
    class ShowAll(val shelf: HomeShelf) : IosPage
}

/** YouTube browse ids are prefixed by kind (Android's MainViewModel.browseTypeOf, minus the device-local kinds). */
private fun browseTypeOf(id: String, fallback: BrowseType) = when {
    id.startsWith("UC") -> BrowseType.ARTIST
    id.startsWith("MPREb") || id.startsWith("VLOLAK") || id.startsWith("OLAK") -> BrowseType.ALBUM
    id.startsWith("VL") || id.startsWith("PL") -> BrowseType.PLAYLIST
    else -> fallback
}

internal fun loadingPage(browseId: String, title: String, subtitle: String, thumb: String?, type: BrowseType) =
    DetailPage(browseId, title, subtitle, thumb, UiState.Loading, browseTypeOf(browseId, type))

/** Android's MainViewModel.friendly: a dropped connection reads "No internet connection", not NSURLError's dump. */
internal suspend fun friendly(e: Throwable): String = when {
    generateSequence(e) { it.cause }.any { it is DarwinHttpRequestException || it is HttpRequestTimeoutException } ->
        getString(Res.string.no_internet_connection)
    else -> e.message ?: getString(Res.string.something_went_wrong)
}

/**
 * Fills a [loadingPage] — the same two calls MainViewModel.openDetail makes.
 * ponytail: first page of tracks only (openDetail follows the continuation), no device-local or Spotify pages.
 */
internal suspend fun loadDetail(base: DetailPage): DetailPage {
    val fallback = base.thumbnailUrl
    fun List<Song>.withArt(art: String?) = if (art == null) this else map { if (it.thumbnailUrl == null) it.copy(thumbnailUrl = art) else it }
    return if (base.type == BrowseType.ARTIST) {
        YtMusicRepository.artistPage(base.browseId).fold({ p ->
            base.copy(
                songs = if (p.songs.isEmpty()) UiState.Error(getString(Res.string.no_tracks_here)) else UiState.Success(p.songs.withArt(fallback ?: p.thumbnailUrl)),
                sections = p.sections,
                thumbnailUrl = p.thumbnailUrl ?: fallback,
                title = p.name ?: base.title,
                description = p.description,
                subscriberCountText = p.subscriberCountText,
                monthlyListenerCount = p.monthlyListenerCount,
                // The header's subscribe star; null signed out, which hides it.
                subscription = p.subscription,
            )
        }, { base.copy(songs = UiState.Error(friendly(it))) })
    } else {
        YtMusicRepository.browseSongs(base.browseId).fold({ p ->
            val header = p.header
            base.copy(
                songs = if (p.songs.isEmpty()) UiState.Error(getString(Res.string.no_tracks_here)) else UiState.Success(p.songs.withArt(fallback ?: header?.thumbnailUrl)),
                suggestedSongs = p.suggested.withArt(fallback ?: header?.thumbnailUrl),
                continuation = p.continuation,
                description = p.description,
                title = if (base.title.isBlank()) header?.title ?: base.title else base.title,
                subtitle = if (header != null && header.subtitle.isNotBlank() &&
                    (base.type == BrowseType.ALBUM || base.subtitle.isBlank())) header.subtitle else base.subtitle,
                thumbnailUrl = fallback ?: header?.thumbnailUrl,
                // The release's save button, as Android: only with tracks, null signed out.
                library = if (p.songs.isEmpty()) null else p.library,
            )
        }, { base.copy(songs = UiState.Error(friendly(it))) })
    }
}

/**
 * A Spotify playlist as an ordinary playlist page (Android's MainViewModel.openSpotifyPage): rows go up as read, each
 * pending its YouTube Music match, then are swapped in place. [update] applies a change to the page and returns false
 * once the page is no longer open.
 */
internal suspend fun loadSpotifyPage(browseId: String, update: ((DetailPage) -> DetailPage) -> Boolean) = coroutineScope {
    val playlistId = browseId.removePrefix(SPOTIFY_PAGE_PREFIX)
    fun setSongs(songs: UiState<List<Song>>) = update { it.copy(songs = songs) }
    launch { runCatching { SpotifyLibrary.cover(playlistId) }.getOrNull()?.let { cover -> update { it.copy(thumbnailUrl = cover) } } }
    fun SpotifyTrack.pending() = Song(
        videoId = SPOTIFY_PENDING_PREFIX + id,
        title = title,
        artist = artist,
        thumbnailUrl = imageUrl,
        durationText = durationMs.takeIf { it > 0 }?.let { "${it / 60000}:${(it / 1000 % 60).toString().padStart(2, '0')}" },
        albumName = album,
    )
    val tracks = runCatching { SpotifyLibrary.tracks(playlistId) { soFar -> setSongs(UiState.Success(soFar.map { it.pending() })) } }
        .getOrElse { setSongs(UiState.Error(friendly(it))); return@coroutineScope }
    if (tracks.isEmpty()) {
        setSongs(UiState.Error(getString(Res.string.spotify_empty_tracks)))
        return@coroutineScope
    }
    val gate = Semaphore(6)
    tracks.forEachIndexed { index, track ->
        launch {
            gate.withPermit {
                val match = runCatching { SpotifyImporter.matchTrack(track) }.getOrNull()
                val found = match?.copy(thumbnailUrl = match.thumbnailUrl ?: track.imageUrl)
                    ?: track.pending().let { it.copy(videoId = SPOTIFY_MISSING_PREFIX + track.id) }
                update { page ->
                    val list = (page.songs as? UiState.Success<List<Song>>)?.data
                    if (list != null && index < list.size) page.copy(songs = UiState.Success(list.toMutableList().also { it[index] = found })) else page
                }
            }
        }
    }
}

internal suspend fun loadMood(item: MoodGenre): UiState<List<HomeShelf>> =
    YtMusicRepository.moodGenreShelves(item.browseId, item.params).fold(
        { if (it.isEmpty()) UiState.Error(getString(Res.string.nothing_to_explore)) else UiState.Success(it) },
        { UiState.Error(friendly(it)) },
    )

/**
 * One menu row, as the native menu draws it: 44 dp tall, a 20 dp icon,
 * a 17 pt label, and a rounded fill while pressed — the native menu
 * highlights the row, it does not ripple. The label sits 16 dp in from
 * the card edge with a 14 dp icon-to-label gap, as the reference menu
 * measures, so it lands at 50 dp. [onDismiss] dismisses the menu before
 * the action; null keeps the menu open, which is what the download row
 * and the "Go to" toggle need.
 */
@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    maxLines: Int = 1,
    onDismiss: (() -> Unit)? = null,
) {
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .background(
                if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .clickable(
                interactionSource = pressSource,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = { onDismiss?.invoke(); onClick() },
            )
            .heightIn(min = 44.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 22.sp),
            color = labelColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 14.dp),
        )
        if (trailingContent != null) {
            Box(Modifier.padding(start = 8.dp)) { trailingContent() }
        }
    }
}

/** Long-press menu. Like needs sign-in. The Download row carries a download's whole life, as Android's DownloadRow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IosSongMenu(
    song: Song,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    /** Null hides the row (signed out). */
    liked: Boolean? = null,
    onToggleLike: () -> Unit = {},
    /** Null hides the row (signed out). */
    disliked: Boolean? = null,
    onToggleDislike: () -> Unit = {},
    onAddToPlaylist: (() -> Unit)? = null,
    /** Null hides the row. Not offered for rows still waiting on their match. */
    onAddToLocalPlaylist: (() -> Unit)? = null,
    /** Set only when the menu was opened from a local playlist's page. */
    onRemoveFromLocalPlaylist: (() -> Unit)? = null,
    onSongInfo: (() -> Unit)? = null,
    /** Player-only rows, like Android's showSleepTimer / onCopyLog; null hides them. */
    sleepStatus: String? = null,
    onSleepTimer: (() -> Unit)? = null,
    onCopyLog: (() -> Unit)? = null,
    /** Player-only, one at a time like Android: back to YouTube's audio, or the way out of that. Null hides the row. */
    onRevertToOriginal: (() -> Unit)? = null,
    onUpgradeQuality: (() -> Unit)? = null,
    /** Greys the row out while the lookup runs; the player's seekbar label says "Upgrading quality". */
    upgradeInProgress: Boolean = false,
    /** History page only, as Android's: take the track off the account's history. */
    onRemoveFromHistory: (() -> Unit)? = null,
    /** The reference menu's "Create Station": play this song and let AutoPlay carry on as the station, as the Radio tab does. */
    onCreateStation: (() -> Unit)? = null,
) {
    @Composable
    fun Action(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) = MenuRow(
        icon = icon,
        label = label,
        onClick = onClick,
        enabled = enabled,
        onDismiss = onDismiss,
    )
    /** A destructive row, last in the menu and in red, as the native menu draws one. */
    @Composable
    fun DestructiveAction(icon: ImageVector, label: String, onClick: () -> Unit) = MenuRow(
        icon = icon,
        label = label,
        onClick = onClick,
        iconTint = MaterialTheme.colorScheme.error,
        labelColor = MaterialTheme.colorScheme.error,
        onDismiss = onDismiss,
    )
    /** One top-row action: icon above a short label, as the reference menu's medium layout. */
    @Composable
    fun TopAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
        val pressSource = remember { MutableInteractionSource() }
        val isPressed by pressSource.collectIsPressedAsState()
        Column(
            modifier
                .background(
                    if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent,
                    RoundedCornerShape(10.dp),
                )
                .clickable(interactionSource = pressSource, indication = null, role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
    // One level of submenu, as the reference menu's "Go to": the row stays
    // put and the destinations open beneath it (patch 20).
    var goToExpanded by remember { mutableStateOf(false) }
    // A floating menu card, as the reference — not a bottom sheet. Compose
    // Multiplatform has no UIKit UIMenu binding, so this is the native menu's
    // anatomy drawn in Compose: a dimmed scrim, a rounded elevated card
    // anchored top-end, icon + label rows, separators, red destructive rows.
    // A Dialog (not a plain overlay) so the card draws above the player sheet
    // when the menu opens from it.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable { onDismiss() },
            contentAlignment = Alignment.TopEnd,
        ) {
            // Capped like Android's TintedSheet: a full-height menu fights its own scrolling list.
            val maxHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height.toDp() * 0.85f
            }
            Column(
                Modifier
                    .padding(top = 96.dp, end = 12.dp)
                    .fillMaxWidth(0.78f)
                    .widthIn(max = 340.dp)
                    .heightIn(max = maxHeight)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(22.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                LaunchedEffect(song.videoId) { AiSongs.request(listOf(song.videoId)) }
                // The header: the target, so the menu's rows are read as acting
                // on this song. Artwork beside the shared title, as the player
                // draws it.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (song.thumbnailUrl != null) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        ExplicitSongTitle(song, MaterialTheme.typography.bodyLarge, MaterialTheme.colorScheme.onSurface)
                        Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                // The three most-used actions, icon above label, as the
                // reference menu's medium layout. Like and Share move up here
                // from the list; Play Next joins them. "Add" has no Laya
                // equivalent distinct from Like (see README) and is omitted.
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                    TopAction(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(Res.string.play_next), Modifier.weight(1f)) { onDismiss(); onPlayNext() }
                    if (liked != null) {
                        TopAction(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            if (liked) stringResource(Res.string.remove_from_liked) else stringResource(Res.string.like),
                            Modifier.weight(1f),
                        ) { onDismiss(); onToggleLike() }
                    }
                    TopAction(Icons.Rounded.Share, stringResource(Res.string.share), Modifier.weight(1f)) {
                        onDismiss()
                        shareText("https://music.youtube.com/watch?v=${song.videoId}")
                    }
                }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            // The reference menu's rows, in its order, each mapped to the
            // Laya action behind it (see README). "Share Lyrics" and "Report
            // a Concern" have no Laya equivalent and are omitted.
            onAddToPlaylist?.let { Action(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(Res.string.add_to_playlist), it) }
            onAddToLocalPlaylist?.let { Action(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(Res.string.add_to_local_playlist), it) }
            onCreateStation?.let { Action(Icons.Rounded.Radio, stringResource(Res.string.create_station), it) }
            // "Go to": one level of submenu. Artist and Album live under it
            // rather than as top-level rows; the row hides when neither exists.
            if (song.albumId != null || song.artistId != null) {
                MenuRow(
                    icon = Icons.Rounded.NorthEast,
                    label = stringResource(Res.string.go_to),
                    onClick = { goToExpanded = !goToExpanded },
                    trailingContent = {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
                if (goToExpanded) {
                    song.albumId?.let { id -> Action(Icons.Rounded.Album, stringResource(Res.string.open_album), onClick = { onOpenAlbum(id) }) }
                    song.artistId?.let { id -> Action(Icons.Rounded.Person, stringResource(Res.string.open_artist), onClick = { onOpenArtist(id) }) }
                }
            }
            // "View Credits" is Laya's Song info: the one per-song metadata view.
            onSongInfo?.let { Action(Icons.Rounded.Info, stringResource(Res.string.song_info), it) }
            // "Suggest Less" is Laya's Dislike: the signal that tunes recommendations.
            disliked?.let { Action(if (it) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbDownOffAlt, if (it) stringResource(Res.string.undo_dislike) else stringResource(Res.string.dislike), onToggleDislike) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            // Queue and offline, kept from the old menu.
            Action(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(Res.string.add_to_queue), onAddToQueue)
            DownloadRow(song)
            // Player-only rows, as before: only from the player menu.
            if (onRevertToOriginal != null || onUpgradeQuality != null || onSleepTimer != null || onCopyLog != null) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
            onRevertToOriginal?.let { Action(Icons.AutoMirrored.Rounded.Undo, stringResource(Res.string.revert_to_original), it) }
            onUpgradeQuality?.let { Action(Icons.Rounded.HighQuality, stringResource(Res.string.upgrade_quality), onClick = it, enabled = !upgradeInProgress) }
            onSleepTimer?.let { Action(Icons.Rounded.Bedtime, sleepStatus?.let { s -> stringResource(Res.string.sleep_timer) + " · " + s } ?: stringResource(Res.string.sleep_timer), it) }
            onCopyLog?.let { Action(Icons.Rounded.BugReport, stringResource(Res.string.copy_log), it) }
            // Destructive rows last, in red: the menu's own removals.
            if (onRemoveFromLocalPlaylist != null || onRemoveFromHistory != null) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
            onRemoveFromLocalPlaylist?.let { DestructiveAction(Icons.Rounded.PlaylistRemove, stringResource(Res.string.remove_from_playlist), it) }
            onRemoveFromHistory?.let { DestructiveAction(Icons.Rounded.History, stringResource(Res.string.remove_from_history), it) }
        }
        }
    }
}

/** Start, watch, cancel, retry and delete one song's download in a single row that keeps the menu open. */
@Composable
private fun DownloadRow(song: Song) {
    val id = song.videoId
    val active by IosDownloads.active.collectAsState()
    val saved by IosDownloads.savedIds.collectAsState()
    DisposableEffect(id) { onDispose { IosDownloads.dismissFailure(id) } }
    @Composable
    fun Row(icon: ImageVector, label: String, value: String?, tint: Color? = null, onClick: () -> Unit) = MenuRow(
        icon = icon,
        label = label,
        onClick = onClick,
        iconTint = tint ?: MaterialTheme.colorScheme.onSurface,
        trailingContent = value?.let { { Text(it, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 22.sp), maxLines = 1) } },
        // The failure reason can run long; let it wrap rather than clip.
        maxLines = 2,
    )
    when (val state = active[id]) {
        IosDownloadState.Queued -> Row(Icons.Rounded.Downloading, stringResource(Res.string.download_queued), stringResource(Res.string.cancel)) { IosDownloads.cancel(id) }
        is IosDownloadState.Running -> Row(Icons.Rounded.Downloading, stringResource(Res.string.download_downloading), if (state.fraction > 0f) "${(state.fraction * 100).toInt()}%" else null) { IosDownloads.cancel(id) }
        is IosDownloadState.Failed -> Row(Icons.Rounded.ErrorOutline, state.reason, stringResource(Res.string.retry), MaterialTheme.colorScheme.error) { IosDownloads.enqueue(song) }
        null -> if (id in saved) Row(Icons.Rounded.DownloadDone, stringResource(Res.string.download_saved), stringResource(Res.string.delete)) { IosDownloads.delete(id) }
        else Row(Icons.Rounded.Download, stringResource(Res.string.download), null) { IosDownloads.enqueue(song) }
    }
}

/** The system share sheet, presented from whatever view controller is on top. */
internal fun shareText(text: String) = presentShare(listOf(text))

/** [shareText] for anything the system can send: strings, file URLs (pictures). */
internal fun presentShare(items: List<Any>) {
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
    while (true) top = top.presentedViewController ?: break
    top.presentViewController(UIActivityViewController(items, null), true, null)
}

/** Android's top-right pill: the account photo (a person glyph when signed out), with History beside it on Library. */
@Composable
internal fun IosTopPill(account: Account?, onHistory: (() -> Unit)?, onAccount: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onHistory != null) IconButton(onClick = onHistory) {
            Icon(Icons.Rounded.History, stringResource(Res.string.listening_history))
        }
        IconButton(onClick = onAccount) {
            val avatar = Modifier.size(28.dp).clip(CircleShape).thumbnailBorder(CircleShape)
            val photo = account?.thumbnailUrl
            if (photo != null) {
                AsyncImage(photo, stringResource(Res.string.settings), avatar, contentScale = ContentScale.Crop)
            } else {
                Box(avatar.background(MaterialTheme.colorScheme.surfaceVariant), Alignment.Center) {
                    Icon(Icons.Rounded.Person, stringResource(Res.string.settings), Modifier.size(18.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
