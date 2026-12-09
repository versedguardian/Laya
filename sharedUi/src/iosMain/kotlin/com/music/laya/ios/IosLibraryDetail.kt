// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosLibraryDetail.kt
package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.laya.data.model.DetailPage
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.data.playlists.LocalPlaylists
import com.music.laya.data.settings.LibrarySort
import com.music.laya.data.settings.SongSort
import com.music.laya.sharedui.resources.*
import com.music.laya.ui.AppUi
import com.music.laya.ui.components.CoverPlaceholder
import com.music.laya.ui.components.ExplicitSongTitle
import com.music.laya.ui.components.LIBRARY_GRID_SPACING
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.screens.sortedForDetail
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The inset every Library detail content edge sits at on iOS, measured from the reference (20 pt). The shared `PAGE_GUTTER` stays 16 dp; this file's edges use the iOS-local value. */
private val LIBRARY_DETAIL_GUTTER = 20.dp

/**
 * The Library's collection pages on iOS, in the reference music app's shape.
 *
 * The shared [DetailScreen] still renders every browsed page (an album, an
 * artist, a playlist opened from Home or Search). These screens render only
 * the Library's own pages, which are not browsed pages at all: they are
 * synthetic [DetailPage]s built from data the app already holds (see the
 * builders below), pushed onto the same stack. [isLibraryDetailPage] is the
 * one place that decides which pages those are, so the app shell can dispatch
 * on it and nothing else has to know the browse-id convention.
 *
 * Kept, by page:
 *
 * - Song tap plays the whole visible list as context, from the tapped row;
 *   long-press (or the row's "…" button) opens the song menu; shuffle plays
 *   the visible list from a random row — all through the same callbacks the
 *   shared detail screen receives, so the local-playlist menu (rename /
 *   delete / remove track) and the Downloads rebuild keep working exactly
 *   as they do today.
 * - Save / subscribe toggles are not drawn here: a library collection is not
 *   a release or an artist page, and the synthetic pages carry no
 *   [DetailPage.library] / [DetailPage.subscription] to toggle.
 * - Section item tap opens the item's page; artist tap opens the artist's
 *   page — the same two callbacks the shared screen takes.
 *
 * What the reference shows that is deliberately not copied:
 *
 * - The Songs page's sections group by the artist's initial (the reference's
 *   A section holds tracks by artists under A, not titles under A). The
 *   right-edge index jumps to a section; it sits beside rows that end in a
 *   "…" button, which the lists guidance advises against
 *   (`lists-and-tables.md › Platform considerations`), but the reference
 *   ships exactly that pairing, the index is inset clear of the buttons, and
 *   the buttons keep their full 44 dp targets.
 * - No "..." overflow pill on Albums / Artists / Playlists: there is no
 *   page-level action for those lists in this app (no save, no share, no
 *   download-all), so a dead button is omitted rather than drawn.
 */
internal const val LIBRARY_SONGS_BROWSE_ID = "local:library-songs"
internal const val LIBRARY_ALBUMS_BROWSE_ID = "local:library-albums"
internal const val LIBRARY_ARTISTS_BROWSE_ID = "local:library-artists"
internal const val LIBRARY_PLAYLISTS_BROWSE_ID = "local:library-playlists"
internal const val LIBRARY_DOWNLOADED_SONGS_BROWSE_ID = "local:library-downloaded-songs"
internal const val LIBRARY_DOWNLOADED_ALBUMS_BROWSE_ID = "local:library-downloaded-albums"
internal const val LIBRARY_DOWNLOADED_ARTISTS_BROWSE_ID = "local:library-downloaded-artists"
internal const val LIBRARY_DOWNLOADED_PLAYLISTS_BROWSE_ID = "local:library-downloaded-playlists"
internal const val LIBRARY_FILTERED_SONGS_BROWSE_ID = "local:library-filtered-songs"

/** True for every page these screens render: Downloads, a local playlist, or a library collection. */
internal fun isLibraryDetailPage(page: DetailPage): Boolean =
    page.browseId == DOWNLOADS_BROWSE_ID ||
        page.browseId.startsWith("local:library-") ||
        page.browseId.startsWith(LocalPlaylists.BROWSE_ID_PREFIX)

// ---- Synthetic pages ------------------------------------------------------

/**
 * The library's songs: Liked Music first, then the tracks added to the
 * library that Liked Music does not already cover (the feed already splits
 * them that way), de-duplicated by track id.
 */
internal fun librarySongsPage(title: String, likedSongs: List<Song>, librarySongs: List<Song>): DetailPage {
    val songs = (likedSongs + librarySongs).distinctBy { it.videoId }
    return DetailPage(LIBRARY_SONGS_BROWSE_ID, title, "", null, UiState.Success(songs))
}

/** Saved albums as a shelf carried in [DetailPage.sections]; the songs field stays empty. */
internal fun libraryAlbumsPage(title: String, albums: List<ShelfItem>): DetailPage =
    DetailPage(
        LIBRARY_ALBUMS_BROWSE_ID, title, "", albums.firstOrNull()?.thumbnailUrl,
        UiState.Success(emptyList()), sections = listOf(HomeShelf(title, albums)),
    )

/** Saved artists (the Artists feed plus the Subscriptions feed, already merged by the caller). */
internal fun libraryArtistsPage(title: String, artists: List<ShelfItem>): DetailPage =
    DetailPage(
        LIBRARY_ARTISTS_BROWSE_ID, title, "", artists.firstOrNull()?.thumbnailUrl,
        UiState.Success(emptyList()), sections = listOf(HomeShelf(title, artists)),
    )

/**
 * Playlists: the account's shelf first, the on-device shelf second. The
 * split is by shelf title, so the screen can tell them apart again.
 */
internal fun libraryPlaylistsPage(
    title: String,
    account: List<ShelfItem>,
    device: List<ShelfItem>,
    onDeviceTitle: String,
): DetailPage =
    DetailPage(
        LIBRARY_PLAYLISTS_BROWSE_ID, title, "", account.firstOrNull()?.thumbnailUrl,
        UiState.Success(emptyList()),
        sections = listOf(HomeShelf(title, account), HomeShelf(onDeviceTitle, device)),
    )

/** A list of songs filtered to one album or artist (used for groupings with no browse id). */
internal fun libraryFilteredSongsPage(title: String, songs: List<Song>): DetailPage =
    DetailPage(
        LIBRARY_FILTERED_SONGS_BROWSE_ID, title, "", songs.firstOrNull()?.thumbnailUrl,
        UiState.Success(songs),
    )

// ---- Downloads groupings --------------------------------------------------

/**
 * Downloads grouped by album. Only tracks that carry an album id are grouped;
 * a download with no album id stays reachable under Songs rather than under a
 * heading invented for it.
 */
internal fun downloadedAlbumsShelf(title: String, songs: List<Song>): HomeShelf {
    val groups = songs.filter { it.albumId != null && it.albumName != null }.groupBy { it.albumId!! }
    return HomeShelf(
        title,
        groups.values.map { group ->
            val first = group.first()
            ShelfItem(
                title = first.albumName!!,
                subtitle = first.artist,
                thumbnailUrl = first.thumbnailUrl,
                videoId = null,
                browseId = first.albumId,
            )
        },
    )
}

/** Downloads grouped by artist; same rule as [downloadedAlbumsShelf]. */
internal fun downloadedArtistsShelf(title: String, songs: List<Song>): HomeShelf {
    val groups = songs.filter { it.artistId != null }.groupBy { it.artistId!! }
    return HomeShelf(
        title,
        groups.values.map { group ->
            val first = group.first()
            ShelfItem(
                title = first.artist,
                subtitle = "",
                thumbnailUrl = first.thumbnailUrl,
                videoId = null,
                browseId = first.artistId,
            )
        },
    )
}

// ---- Dispatcher -----------------------------------------------------------

/**
 * Renders a library page from [isLibraryDetailPage]; every other page keeps
 * the shared detail screen. [librarySongs] is the library's own song list,
 * used as the Albums page's Play / Shuffle source — an albums shelf carries
 * no tracks of its own.
 */
@Composable
internal fun IosLibraryDetailScreen(
    page: DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSectionItemClick: (ShelfItem) -> Unit,
    onArtistClick: (String, String) -> Unit,
    onPlaylistClick: (ShelfItem) -> Unit,
    onPlaylistLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onCollectionClick: (DetailPage) -> Unit,
    librarySongs: List<Song>,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val onDevice = stringResource(Res.string.on_device)
    val songs = (page.songs as? UiState.Success)?.data.orEmpty()
    when {
        page.browseId == DOWNLOADS_BROWSE_ID -> IosDownloadedScreen(
            page = page,
            onCollectionClick = onCollectionClick,
            contentPadding = contentPadding,
            modifier = modifier,
        )
        page.browseId == LIBRARY_SONGS_BROWSE_ID ||
            page.browseId == LIBRARY_DOWNLOADED_SONGS_BROWSE_ID ||
            page.browseId == LIBRARY_FILTERED_SONGS_BROWSE_ID ||
            page.browseId.startsWith(LocalPlaylists.BROWSE_ID_PREFIX) -> IosLibrarySongsScreen(
            page = page,
            songs = songs,
            currentSong = currentSong,
            isPlaying = isPlaying,
            onSongClick = onSongClick,
            onSongLongPress = onSongLongPress,
            onShuffle = onShuffle,
            signedIn = signedIn,
            onSignIn = onSignIn,
            contentPadding = contentPadding,
            modifier = modifier,
        )
        page.browseId == LIBRARY_ALBUMS_BROWSE_ID ||
            page.browseId == LIBRARY_DOWNLOADED_ALBUMS_BROWSE_ID -> IosLibraryAlbumsScreen(
            pageId = page.browseId,
            title = page.title,
            items = page.sections.firstOrNull()?.items.orEmpty(),
            // A downloaded-albums page carries its own tracks; a library
            // albums page plays from the library's song list instead.
            playSongs = if (page.browseId == LIBRARY_DOWNLOADED_ALBUMS_BROWSE_ID) songs else librarySongs,
            onSongClick = onSongClick,
            onShuffle = onShuffle,
            onItemClick = { item ->
                val id = item.browseId
                if (id != null) onSectionItemClick(item) else {
                    val grouped = songs.filter { it.albumName == item.title }
                    if (grouped.isNotEmpty()) onCollectionClick(libraryFilteredSongsPage(item.title, grouped))
                }
            },
            signedIn = signedIn,
            onSignIn = onSignIn,
            contentPadding = contentPadding,
            modifier = modifier,
        )
        page.browseId == LIBRARY_ARTISTS_BROWSE_ID ||
            page.browseId == LIBRARY_DOWNLOADED_ARTISTS_BROWSE_ID -> IosLibraryArtistsScreen(
            pageId = page.browseId,
            title = page.title,
            items = page.sections.firstOrNull()?.items.orEmpty(),
            onItemClick = { item ->
                val id = item.browseId
                if (id != null) onArtistClick(id, item.title) else {
                    val grouped = songs.filter { it.artist == item.title }
                    if (grouped.isNotEmpty()) onCollectionClick(libraryFilteredSongsPage(item.title, grouped))
                }
            },
            signedIn = signedIn,
            onSignIn = onSignIn,
            contentPadding = contentPadding,
            modifier = modifier,
        )
        page.browseId == LIBRARY_PLAYLISTS_BROWSE_ID ||
            page.browseId == LIBRARY_DOWNLOADED_PLAYLISTS_BROWSE_ID -> {
            val deviceShelf = page.sections.firstOrNull { it.title == onDevice }
            IosLibraryPlaylistsScreen(
                pageId = page.browseId,
                title = page.title,
                accountItems = page.sections.filter { it !== deviceShelf }.flatMap { it.items },
                deviceItems = deviceShelf?.items.orEmpty(),
                onItemClick = onPlaylistClick,
                onItemLongPress = onPlaylistLongPress,
                onNewPlaylist = onNewPlaylist,
                signedIn = signedIn,
                onSignIn = onSignIn,
                contentPadding = contentPadding,
                modifier = modifier,
            )
        }
        // Unreachable through isLibraryDetailPage; a plain song list is the
        // least surprising thing to show if the convention ever drifts.
        else -> IosLibrarySongsScreen(
            page = page,
            songs = songs,
            currentSong = currentSong,
            isPlaying = isPlaying,
            onSongClick = onSongClick,
            onSongLongPress = onSongLongPress,
            onShuffle = onShuffle,
            signedIn = signedIn,
            onSignIn = onSignIn,
            contentPadding = contentPadding,
            modifier = modifier,
        )
    }
}

// ---- Shared pieces --------------------------------------------------------

/** The gold star the reference puts beside a downloaded track or a pinned playlist. */
private val STAR_GOLD = Color(0xFFFFC107)

/** The inset a divider under a 48 dp artwork row starts at. */
private val ROW_DIVIDER_INSET = LIBRARY_DETAIL_GUTTER + 48.dp + 12.dp

/** A shelf of items sorted by title, in the caller's chosen order. */
private fun List<ShelfItem>.sortedShelfItems(sort: LibrarySort): List<ShelfItem> = when (sort) {
    LibrarySort.DEFAULT -> this
    LibrarySort.TITLE_ASC -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    LibrarySort.TITLE_DESC -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
}

/** The frosted capsule the reference's detail pages carry their sort controls in. */
@Composable
private fun DetailCapsule(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** A sort menu: the same three orders on every library list. */
@Composable
private fun LibrarySortMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    selectedOrdinal: Int,
    onSelect: (Int) -> Unit,
) {
    val labels = listOf(
        stringResource(Res.string.sort_default),
        stringResource(Res.string.sort_title_az),
        stringResource(Res.string.sort_title_za),
    )
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        labels.forEachIndexed { index, label ->
            DropdownMenuItem(
                text = { Text(label) },
                onClick = { onSelect(index); onDismissRequest() },
                trailingIcon = {
                    if (index == selectedOrdinal) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                },
            )
        }
    }
}

/** Play and Shuffle, side by side, full width — the reference's detail header. */
@Composable
private fun LibraryPlayShuffleRow(
    enabled: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = LIBRARY_DETAIL_GUTTER, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onPlay,
            enabled = enabled,
            modifier = Modifier.weight(1f).height(40.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(LayaIcons.Play, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.play), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onShuffle,
            enabled = enabled,
            modifier = Modifier.weight(1f).height(40.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(LayaIcons.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.shuffle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** What an empty library list shows: sign in when signed out, otherwise that there is nothing here. */
@Composable
private fun LibraryEmptyState(signedIn: Boolean, onSignIn: () -> Unit) {
    if (!signedIn) {
        MessageState(
            message = stringResource(Res.string.library_sign_in_description),
            actionLabel = stringResource(Res.string.sign_in),
            onAction = onSignIn,
        )
    } else {
        MessageState(stringResource(Res.string.library_empty))
    }
}

// ---- Songs ----------------------------------------------------------------

/** One alphabetical section: the artist-initial group and where it sits in the list. */
private data class SongSection(
    val letter: Char,
    val startIndex: Int,
    val listItemIndex: Int,
    val songs: List<Song>,
)

/**
 * The Songs collection: Play / Shuffle, then the tracks grouped by artist
 * initial with a letter index down the right edge. A tap plays the visible
 * list from that row; the "…" button and a long-press both open the song menu.
 *
 * The star beside a row marks a track already on this device. The reference's
 * star is read the same way: a mark on the track, not a button.
 */
@Composable
internal fun IosLibrarySongsScreen(
    page: DetailPage,
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var sort by rememberSaveable(page.browseId) { mutableIntStateOf(SongSort.DEFAULT.ordinal) }
    var downloadedOnly by rememberSaveable(page.browseId) { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var filterMenuOpen by remember { mutableStateOf(false) }
    // The downloads the app keeps in memory; a change here re-marks the rows.
    val downloadedIds by IosDownloads.savedIds.collectAsState()
    // On a page that is itself a reading of this device, every row qualifies
    // and the mark would be decoration rather than information.
    val showDownloadedMark = !page.browseId.startsWith("local:")
    val visible = remember(songs, sort, downloadedOnly, downloadedIds) {
        val sorted = songs.sortedForDetail(SongSort.entries.getOrElse(sort) { SongSort.DEFAULT })
        if (downloadedOnly) sorted.filter { it.videoId in downloadedIds } else sorted
    }
    val sections = remember(visible) {
        val groups = linkedMapOf<Char, MutableList<Song>>()
        visible.forEach { song ->
            val first = song.artist.ifBlank { song.title }.firstOrNull()?.uppercaseChar() ?: '#'
            groups.getOrPut(if (first.isLetter()) first else '#') { mutableListOf() }.add(song)
        }
        var itemIndex = 1 // Item 0 is the header.
        var start = 0
        groups.entries.map { (letter, list) ->
            SongSection(letter, start, itemIndex, list).also {
                start += list.size
                itemIndex += 1 + list.size
            }
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current
    val listPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection),
        top = contentPadding.calculateTopPadding(),
        end = contentPadding.calculateEndPadding(layoutDirection) + if (sections.size > 1) 20.dp else 0.dp,
        bottom = contentPadding.calculateBottomPadding(),
    )

    Box(modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = listPadding) {
            item(key = "header") {
                Column {
                    Box(Modifier.fillMaxWidth().padding(horizontal = LIBRARY_DETAIL_GUTTER)) {
                        Box(Modifier.align(Alignment.TopEnd)) {
                            DetailCapsule {
                                IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.Tune, contentDescription = stringResource(Res.string.sort))
                                }
                                IconButton(onClick = { filterMenuOpen = true }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.MoreHoriz, contentDescription = stringResource(Res.string.more))
                                }
                            }
                            LibrarySortMenu(
                                expanded = sortMenuOpen,
                                onDismissRequest = { sortMenuOpen = false },
                                selectedOrdinal = sort,
                                onSelect = { sort = it },
                            )
                            DropdownMenu(expanded = filterMenuOpen, onDismissRequest = { filterMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.downloaded_only)) },
                                    onClick = { downloadedOnly = !downloadedOnly; filterMenuOpen = false },
                                    trailingIcon = {
                                        if (downloadedOnly) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER, top = 4.dp, end = LIBRARY_DETAIL_GUTTER),
                    )
                    LibraryPlayShuffleRow(
                        enabled = visible.isNotEmpty(),
                        onPlay = { if (visible.isNotEmpty()) onSongClick(visible, 0) },
                        onShuffle = { onShuffle(visible) },
                    )
                }
            }
            if (visible.isEmpty()) {
                item(key = "empty") { LibraryEmptyState(signedIn, onSignIn) }
            }
            sections.forEach { section ->
                item(key = "section:${section.letter}") {
                    Text(
                        text = section.letter.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER, top = 20.dp, bottom = 4.dp),
                    )
                }
                itemsIndexed(section.songs, key = { index, song -> "${section.letter}:$index:${song.videoId}" }) { index, song ->
                    Column {
                        LibrarySongRow(
                            song = song,
                            isCurrent = song.videoId == currentSong?.videoId,
                            isPlaying = isPlaying && song.videoId == currentSong?.videoId,
                            downloaded = showDownloadedMark && song.videoId in downloadedIds,
                            onClick = { onSongClick(visible, section.startIndex + index) },
                            onLongPress = { onSongLongPress(song) },
                        )
                        if (index < section.songs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = ROW_DIVIDER_INSET),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
        }
        if (sections.size > 1) {
            Column(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                sections.forEach { section ->
                    Text(
                        text = section.letter.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { scope.launch { listState.scrollToItem(section.listItemIndex) } }
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/** One song row: downloaded star, artwork, title with explicit badge, artist, "…" menu. */
@Composable
private fun LibrarySongRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    downloaded: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(start = LIBRARY_DETAIL_GUTTER, end = 8.dp, top = 6.dp, bottom = 6.dp),
    ) {
        if (downloaded) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = stringResource(Res.string.downloaded),
                tint = STAR_GOLD,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
        ) {
            CoverPlaceholder(LayaIcons.MusicNote, Modifier.matchParentSize())
            song.thumbnailUrl?.let { art ->
                AsyncImage(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song,
                MaterialTheme.typography.bodyLarge,
                if (isCurrent) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onLongPress, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(Res.string.more),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---- Albums ---------------------------------------------------------------

/**
 * The Albums collection: Play / Shuffle, then a two-column grid. Play and
 * Shuffle play the library's songs that belong to these albums — an albums
 * shelf carries no tracks of its own — falling back to the whole library
 * list when none of them can be matched to an album id. Whether a track
 * belongs to a shelf album is read off [Song.albumId]; that agreement
 * between the shelf's browse ids and the tracks' album ids is assumed, not
 * verified — see the verification notes.
 */
@Composable
internal fun IosLibraryAlbumsScreen(
    pageId: String,
    title: String,
    items: List<ShelfItem>,
    playSongs: List<Song>,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var sort by rememberSaveable(pageId) { mutableIntStateOf(LibrarySort.DEFAULT.ordinal) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val sorted = remember(items, sort) {
        items.sortedShelfItems(LibrarySort.entries.getOrElse(sort) { LibrarySort.DEFAULT })
    }
    val albumIds = remember(items) { items.mapNotNull { it.browseId }.toSet() }
    val playable = remember(playSongs, albumIds) {
        val inAlbums = playSongs.filter { it.albumId != null && it.albumId in albumIds }
        if (inAlbums.isNotEmpty()) inAlbums else playSongs
    }
    val gridState = rememberLazyGridState()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(140.dp),
        state = gridState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxSize().padding(horizontal = LIBRARY_DETAIL_GUTTER),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Box(Modifier.fillMaxWidth()) {
                    Box(Modifier.align(Alignment.TopEnd)) {
                        DetailCapsule {
                            IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Tune, contentDescription = stringResource(Res.string.sort))
                            }
                        }
                        LibrarySortMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false },
                            selectedOrdinal = sort,
                            onSelect = { sort = it },
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
                LibraryPlayShuffleRow(
                    enabled = playable.isNotEmpty(),
                    onPlay = { if (playable.isNotEmpty()) onSongClick(playable, 0) },
                    onShuffle = { onShuffle(playable) },
                )
            }
        }
        if (sorted.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { LibraryEmptyState(signedIn, onSignIn) }
        }
        items(sorted, key = { it.browseId ?: it.title }) { item ->
            LibraryAlbumCard(
                item = item,
                onClick = { onItemClick(item) },
                onLongPress = null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---- Artists ---------------------------------------------------------------

/** The Artists collection: plain rows, circle artwork, chevron. A tap opens the artist's page. */
@Composable
internal fun IosLibraryArtistsScreen(
    pageId: String,
    title: String,
    items: List<ShelfItem>,
    onItemClick: (ShelfItem) -> Unit,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var sort by rememberSaveable(pageId) { mutableIntStateOf(LibrarySort.DEFAULT.ordinal) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val sorted = remember(items, sort) {
        items.sortedShelfItems(LibrarySort.entries.getOrElse(sort) { LibrarySort.DEFAULT })
    }

    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "header") {
            Column {
                Box(Modifier.fillMaxWidth().padding(horizontal = LIBRARY_DETAIL_GUTTER)) {
                    Box(Modifier.align(Alignment.TopEnd)) {
                        DetailCapsule {
                            IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Tune, contentDescription = stringResource(Res.string.sort))
                            }
                        }
                        LibrarySortMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false },
                            selectedOrdinal = sort,
                            onSelect = { sort = it },
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER, top = 4.dp, end = LIBRARY_DETAIL_GUTTER, bottom = 12.dp),
                )
            }
        }
        if (sorted.isEmpty()) {
            item(key = "empty") { LibraryEmptyState(signedIn, onSignIn) }
        }
        itemsIndexed(sorted, key = { index, item -> "$index:${item.browseId ?: item.title}" }) { index, item ->
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable { onItemClick(item) }
                        .padding(start = LIBRARY_DETAIL_GUTTER, end = 8.dp, top = 6.dp, bottom = 6.dp),
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape),
                    ) {
                        CoverPlaceholder(Icons.Rounded.Person, Modifier.matchParentSize())
                        item.thumbnailUrl?.let { art ->
                            AsyncImage(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = LayaIcons.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (index < sorted.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER + 44.dp + 12.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}

// ---- Playlists -------------------------------------------------------------

/**
 * The Playlists collection: rows with artwork, title, chevron. A tap opens
 * the playlist; a long-press on an on-device playlist opens its rename /
 * delete menu, as the Library tab's long-press does. The star marks a
 * playlist pinned to the front of its shelf.
 */
@Composable
internal fun IosLibraryPlaylistsScreen(
    pageId: String,
    title: String,
    accountItems: List<ShelfItem>,
    deviceItems: List<ShelfItem>,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var sort by rememberSaveable(pageId) { mutableIntStateOf(LibrarySort.DEFAULT.ordinal) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsState()
    val onDevice = stringResource(Res.string.on_device)
    val sortedAccount = remember(accountItems, sort) {
        accountItems.sortedShelfItems(LibrarySort.entries.getOrElse(sort) { LibrarySort.DEFAULT })
    }
    val sortedDevice = remember(deviceItems, sort) {
        deviceItems.sortedShelfItems(LibrarySort.entries.getOrElse(sort) { LibrarySort.DEFAULT })
    }

    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "header") {
            Column {
                Box(Modifier.fillMaxWidth().padding(horizontal = LIBRARY_DETAIL_GUTTER)) {
                    Box(Modifier.align(Alignment.TopEnd)) {
                        DetailCapsule {
                            IconButton(onClick = onNewPlaylist, modifier = Modifier.size(44.dp)) {
                                Icon(LayaIcons.Plus, contentDescription = stringResource(Res.string.new_playlist))
                            }
                            IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Tune, contentDescription = stringResource(Res.string.sort))
                            }
                        }
                        LibrarySortMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false },
                            selectedOrdinal = sort,
                            onSelect = { sort = it },
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER, top = 4.dp, end = LIBRARY_DETAIL_GUTTER, bottom = 12.dp),
                )
            }
        }
        if (sortedAccount.isEmpty() && sortedDevice.isEmpty()) {
            item(key = "empty") { LibraryEmptyState(signedIn, onSignIn) }
        }
        itemsIndexed(sortedAccount, key = { index, item -> "account:$index:${item.browseId ?: item.title}" }) { index, item ->
            LibraryPlaylistRow(
                item = item,
                isPinned = item.browseId != null && item.browseId in pinnedPlaylists,
                onClick = { onItemClick(item) },
                onLongPress = { onItemLongPress(item) },
                showDivider = index < sortedAccount.lastIndex || sortedDevice.isNotEmpty(),
            )
        }
        if (sortedAccount.isNotEmpty() && sortedDevice.isNotEmpty()) {
            item(key = "device-header") {
                Text(
                    text = onDevice,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER, top = 20.dp, bottom = 4.dp),
                )
            }
        }
        itemsIndexed(sortedDevice, key = { index, item -> "device:$index:${item.browseId ?: item.title}" }) { index, item ->
            LibraryPlaylistRow(
                item = item,
                isPinned = false,
                onClick = { onItemClick(item) },
                onLongPress = { onItemLongPress(item) },
                showDivider = index < sortedDevice.lastIndex,
            )
        }
    }
}

/** One playlist row: artwork, title, chevron; a pinned playlist carries the gold star. */
@Composable
private fun LibraryPlaylistRow(
    item: ShelfItem,
    isPinned: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    showDivider: Boolean,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
                .padding(start = LIBRARY_DETAIL_GUTTER, end = 8.dp, top = 6.dp, bottom = 6.dp),
        ) {
            if (isPinned) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = null,
                    tint = STAR_GOLD,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
            ) {
                CoverPlaceholder(Icons.AutoMirrored.Rounded.QueueMusic, Modifier.matchParentSize())
                item.thumbnailUrl?.let { art ->
                    AsyncImage(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = LayaIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                modifier = Modifier.size(20.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = ROW_DIVIDER_INSET),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

// ---- Downloaded ------------------------------------------------------------

/**
 * The Downloads page as the reference draws it: four rows — Playlists,
 * Artists, Albums, Songs — each opening the matching list of what is on this
 * device.
 *
 * The mapping is the honest one the data allows: Songs is every download;
 * Albums and Artists are the downloads grouped by album and artist id (see
 * the grouping helpers); Playlists is the on-device playlists, because a
 * download carries no playlist membership of its own and those are the only
 * playlists that can hold a downloaded track.
 */
@Composable
internal fun IosDownloadedScreen(
    page: DetailPage,
    onCollectionClick: (DetailPage) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val songs = (page.songs as? UiState.Success)?.data.orEmpty()
    val localPlaylists by LocalPlaylists.playlists.collectAsState()
    val onDevice = stringResource(Res.string.on_device)
    val playlistsTitle = stringResource(Res.string.playlists)
    val artistsTitle = stringResource(Res.string.artists)
    val albumsTitle = stringResource(Res.string.albums)
    val songsTitle = stringResource(Res.string.songs)
    val deviceShelf = HomeShelf(
        onDevice,
        localPlaylists.map {
            it.toShelfItem(pluralStringResource(Res.plurals.song_count_plural, it.entries.size, it.entries.size))
        },
    )

    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "title") {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "rows") {
            Column {
                DownloadedRow(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = playlistsTitle,
                    onClick = {
                        onCollectionClick(
                            DetailPage(
                                LIBRARY_DOWNLOADED_PLAYLISTS_BROWSE_ID, playlistsTitle, "", null,
                                UiState.Success(emptyList()), sections = listOf(deviceShelf),
                            ),
                        )
                    },
                    showDivider = true,
                )
                DownloadedRow(
                    icon = LayaIcons.KaraokeMic,
                    title = artistsTitle,
                    onClick = {
                        onCollectionClick(
                            DetailPage(
                                LIBRARY_DOWNLOADED_ARTISTS_BROWSE_ID, artistsTitle, "", null,
                                UiState.Success(emptyList()),
                                sections = listOf(downloadedArtistsShelf(artistsTitle, songs)),
                            ),
                        )
                    },
                    showDivider = true,
                )
                DownloadedRow(
                    icon = Icons.Rounded.Album,
                    title = albumsTitle,
                    onClick = {
                        onCollectionClick(
                            DetailPage(
                                LIBRARY_DOWNLOADED_ALBUMS_BROWSE_ID, albumsTitle, "", null,
                                UiState.Success(emptyList()),
                                sections = listOf(downloadedAlbumsShelf(albumsTitle, songs)),
                            ),
                        )
                    },
                    showDivider = true,
                )
                DownloadedRow(
                    icon = LayaIcons.MusicNote,
                    title = songsTitle,
                    onClick = {
                        onCollectionClick(
                            DetailPage(
                                LIBRARY_DOWNLOADED_SONGS_BROWSE_ID, songsTitle, "", null,
                                UiState.Success(songs),
                            ),
                        )
                    },
                    showDivider = false,
                )
            }
        }
    }
}

/** One row of the Downloads page: icon, name, chevron, hairline under it unless last. */
@Composable
private fun DownloadedRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    showDivider: Boolean,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = LIBRARY_DETAIL_GUTTER),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = LayaIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                modifier = Modifier.size(20.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = LIBRARY_DETAIL_GUTTER + 24.dp + 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
