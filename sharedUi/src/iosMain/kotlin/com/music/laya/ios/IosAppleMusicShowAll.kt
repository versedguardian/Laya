// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicShowAll.kt
package com.music.laya.ios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.settings.LibrarySort
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.new_playlist
import com.music.laya.sharedui.resources.saved_to_youtube_music
import com.music.laya.sharedui.resources.show_all_empty
import com.music.laya.ui.AppUi
import com.music.laya.ui.components.LIBRARY_GRID_SPACING
import com.music.laya.ui.components.libraryGrid
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.screens.NewShelfCard
import com.music.laya.ui.screens.ShelfCard
import com.music.laya.ui.screens.localizeShelfTitle
import org.jetbrains.compose.resources.stringResource

/** The inset every Show All content edge sits at on iOS, measured from the reference (20 pt). The shared `PAGE_GUTTER` stays 16 dp; this file's edges use the iOS-local value. */
private val SHOW_ALL_GUTTER = 20.dp

/** Shelf artwork corner on iOS, measured from the reference — the same 7 dp Home passes. */
private val SHOW_ALL_CARD_CORNER = 7.dp

/**
 * A shelf's full list on iOS: the large title, then the same cards the
 * shelf's preview row shows, at the same grid width, run down the screen
 * instead of stopping at one row — the reference full-list grid, filled
 * only with this app's own data.
 *
 * The shared `LibraryGridPage` stays for the other platforms; this screen
 * replaces it on iOS only. It takes the same shelf, grid state, tap and
 * long-press callbacks, plus the playing track (for the playing mark on its
 * card) and the optional leading "New playlist" card, which the old call
 * never passed. A shelf renders only when it has items; an empty one shows
 * the empty state instead of a bare grid.
 *
 * No retry and no pull-to-refresh here: the shelf arrives as a snapshot
 * with nothing to reload, as in the shared page.
 */
@Composable
internal fun IosAppleMusicShowAllScreen(
    shelf: HomeShelf,
    gridState: LazyGridState,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    onNewPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    // Re-read live rather than trusting [shelf] to already be sorted: this
    // page is opened from a snapshot, and a pin toggled from this page's own
    // long-press menu must move the card immediately rather than waiting for
    // the row underneath to be revisited. Same behaviour as the shared page.
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val librarySort by AppUi.host.librarySort.collectAsStateWithLifecycle()
    val sortedShelf = shelf.pinnedFirstForShowAll(pinnedPlaylists).sortedForShowAll(librarySort)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val grid = libraryGrid(maxWidth - SHOW_ALL_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(grid.columns),
            state = gridState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(horizontal = SHOW_ALL_GUTTER),
        ) {
            item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = localizeShelfTitle(shelf.title),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    // Large titles wrap; the shared page carried no title.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp, bottom = 14.dp),
                )
            }
            if (onNewPlaylist != null) {
                item(key = "leading") {
                    NewShelfCard(
                        icon = LayaIcons.Plus,
                        label = stringResource(Res.string.new_playlist),
                        subtitle = stringResource(Res.string.saved_to_youtube_music),
                        onClick = onNewPlaylist,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(sortedShelf.items, key = { it.browseId ?: it.title }) { item ->
                val isCurrent = item.videoId != null && item.videoId == currentSong?.videoId
                ShelfCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    onLongPress = { onItemLongPress(item) },
                    modifier = Modifier.fillMaxWidth(),
                    isPinned = item.browseId != null && item.browseId in pinnedPlaylists,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && isPlaying,
                    artworkCorner = SHOW_ALL_CARD_CORNER,
                )
            }
            if (sortedShelf.items.isEmpty() && onNewPlaylist == null) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    MoodShowAllStateMessage(stringResource(Res.string.show_all_empty))
                }
            }
        }
    }
}

/**
 * Moves whichever of this shelf's cards are in [pinned] to the front, in the
 * order they were pinned, leaving everything else in its existing order
 * behind them. A mirror of the shared page's private helper, which cannot be
 * called from here — it is private to its file — kept identical so the two
 * pages never order a shelf differently.
 *
 * A no-op on any shelf that isn't Playlists: [pinned] only ever holds
 * playlist browse ids, so an album or artist shelf never has a card that
 * matches.
 */
private fun HomeShelf.pinnedFirstForShowAll(pinned: List<String>): HomeShelf {
    if (pinned.isEmpty()) return this
    val byId = items.filter { it.browseId != null }.associateBy { it.browseId }
    val pinnedItems = pinned.mapNotNull { byId[it] }
    if (pinnedItems.isEmpty()) return this
    val pinnedSet = pinnedItems.toSet()
    return copy(items = pinnedItems + items.filter { it !in pinnedSet })
}

/**
 * A card's title is all a Library shelf carries, so [LibrarySort.DEFAULT] is
 * the only option that isn't alphabetical — everything else sorts on it.
 * A mirror of the shared page's private helper, for the same reason as
 * [pinnedFirstForShowAll].
 */
private fun HomeShelf.sortedForShowAll(sort: LibrarySort): HomeShelf = when (sort) {
    LibrarySort.DEFAULT -> this
    LibrarySort.TITLE_ASC -> copy(items = items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }))
    LibrarySort.TITLE_DESC -> copy(
        items = items.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }),
    )
}
