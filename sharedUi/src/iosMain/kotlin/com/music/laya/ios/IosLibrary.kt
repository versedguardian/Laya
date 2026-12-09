// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosLibrary.kt
package com.music.laya.ios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.laya.data.YtMusicRepository
import com.music.laya.data.model.DetailPage
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.LibraryPage
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.UiState
import com.music.laya.data.model.artworkAt
import com.music.laya.sharedui.resources.*
import com.music.laya.ui.AppUi
import com.music.laya.ui.components.CoverPlaceholder
import com.music.laya.ui.components.LIBRARY_GRID_SPACING
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.PullToRefresh
import com.music.laya.ui.components.libraryGrid
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.screens.LibraryLink
import com.music.laya.ui.screens.ShelfCard
import com.music.laya.ui.screens.localizeShelfTitle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The inset every Library content edge sits at on iOS, measured from the reference (20 pt). The shared `PAGE_GUTTER` stays 16 dp; this file's edges use the iOS-local value. */
private val LIBRARY_GUTTER = 20.dp

/**
 * The Library tab on iOS, in the reference music app's shape: a large title,
 * the playlist section restyled as actions plus two card rows, the library
 * collections as plain rows, and a two-column "Recently Added" grid.
 *
 * This replaces the shared [LibraryScreen] on iOS only; Android and desktop
 * keep rendering that screen unchanged. The data and every callback are the
 * shared screen's — nothing here fetches or decides anything new. The
 * top-right avatar and history controls are not drawn here: the app shell
 * already draws them over this tab ([IosTopPill], account opens Settings).
 *
 * What the reference shows that this page deliberately does not:
 *
 * - No "Pin Your Go-To Music" card. The app has a pin concept only for
 *   playlists ([AppSettings.pinnedPlaylists], which moves a playlist to the
 *   front of its shelf and marks its card); there is no way to pin an
 *   arbitrary library item to the head of this page, no dismissible promo
 *   for one, and no setting behind one. Inventing that feature is out of
 *   scope, so the card is omitted rather than drawn dead.
 * - No "Recently Added" feed exists as data: the grid is the Albums shelf
 *   (saved albums, in the feed's own order), capped at six. The feed order
 *   is the only recency signal the library feed carries.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosLibraryScreen(
    signedIn: Boolean,
    state: UiState<LibraryPage>,
    listState: LazyListState,
    onShelfItemClick: (ShelfItem) -> Unit,
    onShelfItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    onShowAll: (HomeShelf) -> Unit,
    replay: @Composable () -> Unit,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    /**
     * The device's folders — downloads, local files, the remote libraries
     * this build supports. The Downloads entry is not drawn from here: the
     * "Downloaded" browse row below opens the same page. Any other entry
     * (a connected account's library) is drawn as a browse row after it.
     */
    links: List<LibraryLink>,
    /** The on-device playlists, drawn as the third row of the playlist section. */
    deviceItems: List<ShelfItem>,
    /** Opens a library collection page built by [librarySongsPage] and friends. */
    onCollectionClick: (DetailPage) -> Unit,
) {
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val onDevice = stringResource(Res.string.on_device)
    val playlistsTitle = stringResource(Res.string.playlists)
    val artistsTitle = stringResource(Res.string.artists)
    val albumsTitle = stringResource(Res.string.albums)
    val songsTitle = stringResource(Res.string.songs)
    val downloadedTitle = stringResource(Res.string.downloads)

    val page = (state as? UiState.Success)?.data
    val shelves = page?.shelves.orEmpty()
    val likedSongs = page?.likedSongs.orEmpty()
    val librarySongs = page?.librarySongs.orEmpty()
    // The library feed's shelf titles are the feed's own words (see the feed
    // list in YtMusicRepository); only Playlists has a named constant.
    val playlistsShelf = shelves.firstOrNull { it.title == YtMusicRepository.PLAYLISTS_SHELF }
    val albumsShelf = shelves.firstOrNull { it.title == "Albums" }
    val artistsItems = (
        shelves.firstOrNull { it.title == "Artists" }?.items.orEmpty() +
            shelves.firstOrNull { it.title == "Subscriptions" }?.items.orEmpty()
        ).distinctBy { it.browseId ?: it.title }
    val accountPlaylists = playlistsShelf?.items.orEmpty()
    val recentAlbums = albumsShelf?.items.orEmpty().take(RECENTLY_ADDED_MAX)
    // Anything the five browse rows do not cover keeps its shelf, so a saved
    // collection never loses its way in from this tab.
    val remainingShelves = shelves.filter {
        it.title != YtMusicRepository.PLAYLISTS_SHELF &&
            it.title != "Albums" && it.title != "Artists" && it.title != "Subscriptions"
    }
    val otherLinks = links.filter { it.item.browseId != DOWNLOADS_BROWSE_ID }

    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(Res.string.library),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = LIBRARY_GUTTER, vertical = 8.dp),
                )
            }
            item(key = "replay") { replay() }

            // The grouped playlist section (patches 22–24): Row 1, the two
            // small actions; Row 2, the account's playlists; Row 3, the
            // playlists kept on this device. Same handlers, same import flow.
            item(key = "playlist-actions") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = LIBRARY_GUTTER, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppleButton(
                        onClick = onNewPlaylist,
                        label = stringResource(Res.string.new_playlist),
                        modifier = Modifier.weight(1f),
                        icon = LayaIcons.Plus,
                        style = AppleButtonStyle.Outlined,
                    )
                    if (onImportSpotifyPlaylist != null) {
                        AppleButton(
                            onClick = onImportSpotifyPlaylist,
                            label = stringResource(Res.string.import_playlist),
                            modifier = Modifier.weight(1f),
                            icon = LayaIcons.Download,
                            style = AppleButtonStyle.Outlined,
                        )
                    }
                }
            }
            if (accountPlaylists.isNotEmpty()) {
                item(key = "playlists-row") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        LibrarySectionHeader(
                            title = playlistsTitle,
                            onShowAll = { onCollectionClick(libraryPlaylistsPage(playlistsTitle, accountPlaylists, deviceItems, onDevice)) }
                                .takeIf { accountPlaylists.size > LIBRARY_ROW_MAX_ITEMS },
                        )
                        LibraryPlaylistCardRow(
                            items = accountPlaylists.take(LIBRARY_ROW_MAX_ITEMS),
                            pinnedPlaylists = pinnedPlaylists,
                            showPinned = true,
                            onItemClick = onShelfItemClick,
                            onItemLongPress = onShelfItemLongPress,
                        )
                    }
                }
            }
            if (deviceItems.isNotEmpty()) {
                item(key = "device-row") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        LibrarySectionHeader(
                            title = onDevice,
                            onShowAll = { onCollectionClick(libraryPlaylistsPage(playlistsTitle, accountPlaylists, deviceItems, onDevice)) }
                                .takeIf { deviceItems.size > LIBRARY_ROW_MAX_ITEMS },
                        )
                        LibraryPlaylistCardRow(
                            items = deviceItems.take(LIBRARY_ROW_MAX_ITEMS),
                            pinnedPlaylists = emptyList(),
                            showPinned = false,
                            onItemClick = onShelfItemClick,
                            onItemLongPress = onShelfItemLongPress,
                        )
                    }
                }
            }
            if (!signedIn) {
                item(key = "sign-in") {
                    MessageState(
                        message = stringResource(Res.string.library_sign_in_description),
                        actionLabel = stringResource(Res.string.sign_in),
                        onAction = onSignIn,
                    )
                }
            }
            if (state is UiState.Error) {
                item(key = "error") {
                    MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
            }

            // The collections as plain rows: icon, name, chevron, hairlines
            // between — the reference's Library list. Each opens the same
            // destination the shelf card used to: the collection page.
            item(key = "browse-rows") {
                Column(Modifier.padding(top = 8.dp, bottom = 8.dp)) {
                    LibraryBrowseRow(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        title = playlistsTitle,
                        onClick = { onCollectionClick(libraryPlaylistsPage(playlistsTitle, accountPlaylists, deviceItems, onDevice)) },
                        showDivider = true,
                    )
                    LibraryBrowseRow(
                        icon = LayaIcons.KaraokeMic,
                        title = artistsTitle,
                        onClick = { onCollectionClick(libraryArtistsPage(artistsTitle, artistsItems)) },
                        showDivider = true,
                    )
                    LibraryBrowseRow(
                        icon = Icons.Rounded.Album,
                        title = albumsTitle,
                        onClick = { onCollectionClick(libraryAlbumsPage(albumsTitle, albumsShelf?.items.orEmpty())) },
                        showDivider = true,
                    )
                    LibraryBrowseRow(
                        icon = LayaIcons.MusicNote,
                        title = songsTitle,
                        onClick = { onCollectionClick(librarySongsPage(songsTitle, likedSongs, librarySongs)) },
                        showDivider = true,
                    )
                    LibraryBrowseRow(
                        icon = LayaIcons.Download,
                        title = downloadedTitle,
                        onClick = { onCollectionClick(IosDownloads.page()) },
                        showDivider = otherLinks.isNotEmpty(),
                    )
                    otherLinks.forEachIndexed { index, link ->
                        LibraryBrowseRow(
                            icon = null,
                            logo = link.logo,
                            fallbackIcon = link.icon,
                            title = link.item.title,
                            onClick = { onShelfItemClick(link.item) },
                            showDivider = index < otherLinks.lastIndex,
                        )
                    }
                }
            }

            if (recentAlbums.isNotEmpty()) {
                item(key = "recently-added") {
                    Column(Modifier.padding(top = 12.dp, bottom = 16.dp)) {
                        Text(
                            text = stringResource(Res.string.recently_added),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = LIBRARY_GUTTER, end = LIBRARY_GUTTER, bottom = 12.dp),
                        )
                        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = LIBRARY_GUTTER)) {
                            val grid = libraryGrid(maxWidth)
                            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                recentAlbums.chunked(grid.columns).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING)) {
                                        row.forEach { item ->
                                            LibraryAlbumCard(
                                                item = item,
                                                onClick = { onShelfItemClick(item) },
                                                onLongPress = { onShelfItemLongPress(item) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(grid.columns - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            remainingShelves.forEach { shelf ->
                item(key = "shelf:${shelf.title}") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        LibrarySectionHeader(
                            title = localizeShelfTitle(shelf.title),
                            onShowAll = { onShowAll(shelf) }.takeIf { shelf.items.size > LIBRARY_ROW_MAX_ITEMS },
                        )
                        LibraryPlaylistCardRow(
                            items = shelf.items.take(LIBRARY_ROW_MAX_ITEMS),
                            pinnedPlaylists = emptyList(),
                            showPinned = false,
                            onItemClick = onShelfItemClick,
                            onItemLongPress = onShelfItemLongPress,
                        )
                    }
                }
            }
        }
    }
}

/** A Library shelf's preview row never shows past this many cards. */
private const val LIBRARY_ROW_MAX_ITEMS = 5

/** The "Recently Added" grid never shows past this many albums. */
private const val RECENTLY_ADDED_MAX = 6

/** A section heading: a bold 20 pt title with a chevron to the full list, as the home feed's headings are — the reference library page carries no "Show all" text button, and the chevron is the heading pattern every other tab uses. The whole heading is the tap target when it opens a list. */
@Composable
private fun LibrarySectionHeader(
    title: String,
    onShowAll: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LIBRARY_GUTTER)
            .padding(top = 4.dp, bottom = 14.dp)
            .then(
                if (onShowAll != null) {
                    Modifier.clickable(
                        onClickLabel = stringResource(Res.string.show_all),
                        onClick = onShowAll,
                    )
                } else {
                    Modifier
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onShowAll != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = LayaIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** One sideways-scrolling row of playlist cards, capped like the shared shelf row — and sized like the Home tab's shelf cards, so the same card type does not shrink when the tab changes. */
@Composable
private fun LibraryPlaylistCardRow(
    items: List<ShelfItem>,
    pinnedPlaylists: List<String>,
    showPinned: Boolean,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
) {
    // The Home shelf's width: 0.41 of the row, capped at 180 dp (see
    // IosAppleMusicHome's shelfCardWidthIos, which is private to that file).
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cardWidth = minOf(maxWidth * 0.41f, 180.dp)
        LazyRow(
            contentPadding = PaddingValues(horizontal = LIBRARY_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
        ) {
            items(items, key = { it.browseId ?: it.title }) { item ->
                ShelfCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    onLongPress = { onItemLongPress(item) },
                    modifier = Modifier.width(cardWidth),
                    artworkCorner = 7.dp,
                    titleFontSize = 16.sp,
                    subtitleFontSize = 14.sp,
                    showArtworkBorder = false,
                    isPinned = showPinned && item.browseId != null && item.browseId in pinnedPlaylists,
                )
            }
        }
    }
}

/**
 * One browse row: icon, name, chevron, with a hairline under it unless it is
 * the last row of its group — the reference's list, and the shape the shared
 * Library's folder list already used.
 */
@Composable
private fun LibraryBrowseRow(
    icon: ImageVector?,
    title: String,
    onClick: () -> Unit,
    showDivider: Boolean,
    logo: org.jetbrains.compose.resources.DrawableResource? = null,
    fallbackIcon: ImageVector? = null,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = LIBRARY_GUTTER),
        ) {
            if (logo != null) {
                // A mark, not a glyph: white on dark, black on light, with
                // its cut-outs left clear — as the shared folder list draws it.
                Icon(
                    painter = painterResource(logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Icon(
                    imageVector = icon ?: fallbackIcon ?: LayaIcons.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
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
                modifier = Modifier.padding(start = LIBRARY_GUTTER + 24.dp + 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/** One album in a grid: square artwork, title, artist. Shared with the Albums collection page. */
@Composable
internal fun LibraryAlbumCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        val art = item.thumbnailUrl?.artworkAt(544)
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(7.dp)),
        ) {
            CoverPlaceholder(Icons.Rounded.Album, Modifier.matchParentSize())
            if (art != null) {
                AsyncImage(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }
        }
        Text(
            text = item.title,
            // 16 pt, as the reference grid titles are; the theme's
            // bodyLarge is 17 sp on iOS.
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = item.subtitle,
            // 14 pt, as the reference grid artist lines are; the theme's
            // bodySmall is 12 sp.
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
