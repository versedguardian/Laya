// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicSearch.kt
package com.music.laya.ios

import com.music.laya.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.laya.data.model.BrowseItem
import com.music.laya.data.model.BrowseType
import com.music.laya.data.model.MoodGenre
import com.music.laya.data.model.MoodGenreSection
import com.music.laya.data.model.ROW_ART_PX
import com.music.laya.data.model.SearchFilter
import com.music.laya.data.model.SearchHistoryEntity
import com.music.laya.data.model.SearchResult
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.data.model.artworkAt
import com.music.laya.data.model.playingRowMatcher
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.PlayingAccent
import com.music.laya.ui.components.RowMoreButton
import com.music.laya.ui.components.SearchField
import com.music.laya.ui.components.SearchPlayingBars
import com.music.laya.ui.components.ShimmerBox
import com.music.laya.ui.components.SongRow
import com.music.laya.ui.components.SwipeToQueueBox
import com.music.laya.ui.components.VoiceSearchButton
import com.music.laya.ui.components.contextClick
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.components.searchSecondaryLabel
import com.music.laya.ui.components.songListSkeleton
import com.music.laya.ui.components.sourceQualityBadge
import com.music.laya.ui.components.thumbnailBorder
import com.music.laya.ui.components.tierLabel
import com.music.laya.ui.haptics.Haptic
import com.music.laya.ui.haptics.rememberHaptics
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.screens.RecognitionIcon

/** The inset every Search content edge sits at on iOS, measured from the reference (20 pt). The shared `PAGE_GUTTER` stays 16 dp; this file's edges use the iOS-local value. */
private val SEARCH_GUTTER = 20.dp

/** The results field's height, measured from the reference (44 pt); the shared field is 46 dp. */
private val SEARCH_FIELD_HEIGHT = 44.dp

/**
 * The results field's fill, and the separate cancel control's: the
 * reference dark fill, and the light fill that matches it — the shared
 * surfaceVariant is a touch lighter in the light appearance, so the field
 * would read as the page rather than as a field.
 */
private val SEARCH_FIELD_FILL_DARK = Color(0xFF1C1C1E)
private val SEARCH_FIELD_FILL_LIGHT = Color(0xFFE8E8ED)

/** The separate circular cancel control beside the results field: the field's height, 11 pt clear of it. */
private val SEARCH_CANCEL_SIZE = 44.dp
private val SEARCH_CANCEL_GAP = 11.dp

/** The cancel X in the light appearance: dark grey on the light fill. */
private val SEARCH_CANCEL_X_LIGHT = Color(0xFF3C3C43)

/** Divider inset for the result rows: gutter + artwork + gap, so the rule starts under the text (20 + 56 + 12). */
private val SEARCH_ROW_DIVIDER_INSET = SEARCH_GUTTER + 56.dp + 12.dp

/**
 * The result-row divider in the light appearance: Apple's separator
 * #C6C6C8. The theme's outline is a grouped-background edge in light
 * (#E5E5EA, 1.3:1 on white), so a 0.5 pt rule in it is invisible; the
 * separator reads as the hairline it is. The dark value stays the
 * theme's outline (#2C2C2E), exactly what the dividers already painted.
 */
private val SEARCH_DIVIDER_LIGHT = Color(0xFFC6C6C8)

/** The result-row divider: the system separator in light, the theme's outline in dark. */
@Composable
private fun searchDividerColor(): Color =
    if (isSystemInDarkTheme()) MaterialTheme.colorScheme.outline else SEARCH_DIVIDER_LIGHT

/**
 * The iOS Search tab: a large title, a pill search field, and a two-column
 * grid of the browse catalogue's mood and genre cards, with the same
 * suggestions, typeahead and grouped results the shared search page
 * shows once something is typed.
 *
 * This replaces the shared search page on iOS only; Android and desktop keep
 * using it. The parameter list mirrors that page's call site, so every
 * callback the app already wires keeps working unchanged. The account pill
 * (avatar, opening Settings) is not drawn here: the app shell draws it in
 * the top row for every tab, so it sits beside this page's title as it does
 * on the other tabs.
 *
 * The large title stays fixed above the list on the landing page. Once a
 * search is active the title is gone and the field is pinned at the top on
 * its own, as the reference results screen shows it; the title comes back
 * with the landing page when the query is cleared.
 */
@Composable
fun IosAppleMusicSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    filter: SearchFilter,
    currentSong: Song?,
    isPlaying: Boolean,
    onFilterChange: (SearchFilter) -> Unit,
    results: UiState<List<SearchResult>>?,
    loadingMore: Boolean,
    onLoadMore: () -> Unit,
    listState: LazyListState,
    scrollResetTrigger: Int,
    focusRequested: Boolean,
    onFocusHandled: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
    onTopResultPlay: (Song) -> Unit,
    onTopResultPlaylist: (Song) -> Unit,
    onBrowseClick: (BrowseItem) -> Unit,
    /**
     * Holding an album or playlist hit rather than tapping it — the same menu
     * the shelves open, so a release found by searching can go on the queue
     * without a trip through its page.
     */
    onBrowseLongPress: ((BrowseItem) -> Unit)? = null,
    history: List<SearchHistoryEntity>,
    suggestions: List<String>,
    typeaheadResults: List<SearchResult>,
    onSubmit: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onHistoryClick: (SearchHistoryEntity) -> Unit,
    onHistoryRemove: (String) -> Unit,
    onHistoryClear: () -> Unit,
    /** Long-press handler for typeahead rows — opens the song actions sheet. */
    onTypeaheadLongPress: ((Song) -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    /**
     * Whether the page is searching the device's Local Music folder instead of
     * the main catalogue. The phone's top bar flips this; the desktop never does.
     */
    searchingLibrary: Boolean = false,
    /** Whether the page is showing the enabled addons' combined results; see [addonResults]. */
    searchingAddons: Boolean = false,
    /** The Addons source's tracks for the submitted query; null until one is submitted. */
    addonResults: UiState<List<Song>>? = null,
    /** Words searched in the Addons tab before, newest first; shown while the field is empty. */
    addonHistory: List<String> = emptyList(),
    onAddonHistoryClick: (String) -> Unit = {},
    onAddonHistoryRemove: (String) -> Unit = {},
    onAddonHistoryClear: () -> Unit = {},
    /** The Library source's tracks for [query]; null while nothing is typed. */
    libraryResults: UiState<List<Song>>? = null,
    /** Files on the device are a running order to play through, not a station seed. */
    onLibrarySongClick: (List<Song>, Int) -> Unit = onSongClick,
    /**
     * Switching the search source, by index (0, 1, 2). The pill row under
     * the field calls it; the app owns the source state and re-runs the
     * query for the new source, so this page stays presentation-only.
     */
    onSourceChange: (Int) -> Unit = {},
    /** The browse catalogue's mood and genre sections, as the Explore tab loads them at startup. */
    explore: UiState<List<MoodGenreSection>>,
    /** A genre card opens the same category page the Explore tab opens for it. */
    onMoodClick: (MoodGenre) -> Unit,
    onRetryExplore: () -> Unit,
    /** The music-recognition entry point, kept from the old top-row field. */
    onRecognize: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // Tapping the search tab from the nav bar sets focusRequested;
    // respond by focusing the field and opening the keyboard.
    LaunchedEffect(focusRequested) {
        if (focusRequested) {
            focusRequester.requestFocus()
            keyboardController?.show()
            onFocusHandled()
        }
    }
    // Search keeps one list state while its contents change. Reset it for each
    // new request so it cannot inherit the previous scroll position.
    LaunchedEffect(scrollResetTrigger) {
        if (scrollResetTrigger > 0) listState.scrollToItem(0)
    }
    // A non-empty suggestion list means the field is mid-edit. Nothing below
    // it is worth showing while it is up: the results are for whatever was
    // searched before this edit began, and so are the filter tabs above them.
    val suggesting = suggestions.isNotEmpty() && !searchingLibrary && !searchingAddons
    // Live media results arrive from the parallel typeahead pipeline; show
    // them only while the user is still typing (suggestions visible), so they
    // appear as a dropdown beneath the text completions rather than floating
    // after the search has committed.
    val showTypeahead = typeaheadResults.isNotEmpty() && suggesting
    // The results screen has no large title: the field is pinned at the top,
    // as the reference results screen shows it. The title — and the mic and
    // recognition actions, which belong to the landing field — come back only
    // once the query is empty and there is nothing to show for it. A query
    // counts as active from its first character, so typing after a search
    // never brings the title back mid-edit.
    val committedResults = when {
        searchingAddons -> addonResults != null
        searchingLibrary -> libraryResults != null
        else -> results != null
    }
    val showingResults = !suggesting && committedResults
    val searchActive = query.isNotEmpty() || results != null || addonResults != null || libraryResults != null
    val searchScope = if (searchingAddons) {
        stringResource(Res.string.search_scope_addons)
    } else if (searchingLibrary) {
        stringResource(Res.string.search_scope_library)
    } else {
        stringResource(Res.string.search_scope_youtube)
    }
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    LaunchedEffect(listState, results, loadingMore, searchingLibrary, searchingAddons) {
        if (results !is UiState.Success || searchingLibrary || searchingAddons) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) to layout.totalItemsCount
        }.collect { (lastVisible, total) ->
            if (!loadingMore && total > 0 && lastVisible >= total - 4) onLoadMore()
        }
    }
    Column(modifier = modifier.fillMaxSize()) {
        // The header stays fixed at the top, outside the scrolling list, so
        // it's always reachable rather than scrolling away with the results
        // or the grid beneath it. Opaque, like the platform's
        // large-title header: the colour wash behind the pages would
        // otherwise show through behind the title, the field and the filter
        // tabs as a muddy bleed. On the results screen the large title is
        // gone — the field is pinned at the top on its own — and it comes
        // back with the landing page.
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
            if (!searchActive) {
                Text(
                    text = stringResource(Res.string.search),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    // Measured against the reference landing: the title glyphs
                    // sit 5 pt lower here than there (72 vs 77 pt), and the
                    // field 9 pt lower (116 vs 125 pt) — the 34 pt Bold size
                    // already matches, so this is position only: 5 pt off the
                    // top, 3 pt off the gap under the title.
                    modifier = Modifier.padding(
                        start = SEARCH_GUTTER,
                        end = SEARCH_GUTTER,
                        top = 3.dp,
                        bottom = 11.dp,
                    ),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SEARCH_GUTTER,
                        end = SEARCH_GUTTER,
                        // 8 pt below the status-bar inset, as the reference
                        // results field sits; the landing field keeps the
                        // title above it, so it needs no top padding.
                        top = if (searchActive) 8.dp else 0.dp,
                        // 10 pt under the field plus the pills' own 6 pt
                        // vertical padding is the reference 16 pt gap to
                        // the pill row; the landing field keeps its 4 pt.
                        bottom = if (searchActive) 10.dp else 4.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSubmit = onSubmit,
                    focusRequester = focusRequester,
                    placeholder = if (searchingLibrary) {
                        stringResource(Res.string.search_library_hint)
                    } else if (searchingAddons) {
                        stringResource(Res.string.search_addons_hint)
                    } else {
                        stringResource(Res.string.search_field_placeholder)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(percent = 50),
                    height = SEARCH_FIELD_HEIGHT,
                    containerColor = if (light) SEARCH_FIELD_FILL_LIGHT else SEARCH_FIELD_FILL_DARK,
                    scopeText = if (showingResults) searchScope else null,
                    // One trailing slot, drawn only on the landing field:
                    // the mic and recognition actions belong there, and
                    // the results field has neither.
                    trailing = {
                        if (!searchActive) {
                            VoiceSearchButton(
                                onPartial = onQueryChange,
                                onResult = { onQueryChange(it); onSubmit() },
                            )
                            IconButton(onClick = onRecognize) {
                                Icon(
                                    RecognitionIcon,
                                    contentDescription = stringResource(Res.string.recognize_title),
                                    tint = searchSecondaryLabel(),
                                )
                            }
                        }
                    },
                )
                if (searchActive) {
                    Spacer(Modifier.width(SEARCH_CANCEL_GAP))
                    // The separate circular cancel control, as the reference
                    // results screen shows it: the field's height, the
                    // field's own fill, and a 17 pt X. Clearing the query
                    // also clears the results (see the app's onQueryChange),
                    // so this returns to the landing page; it is not the
                    // in-field clear, which keeps the field focused for the
                    // next query.
                    Box(
                        modifier = Modifier
                            .size(SEARCH_CANCEL_SIZE)
                            .clip(CircleShape)
                            .background(if (light) SEARCH_FIELD_FILL_LIGHT else SEARCH_FIELD_FILL_DARK)
                            .clickable {
                                onQueryChange("")
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(Res.string.cancel),
                            tint = if (light) SEARCH_CANCEL_X_LIGHT else Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
            // The source pills sit directly under the field in both states:
            // on the landing, where the source has to be chosen before
            // anything is typed, and on results, as the reference row does.
            // They hide only while the suggestions are up, as the filter
            // pills do — nothing below the field is worth showing then.
            if (!suggesting) {
                SearchSourcePills(
                    selectedSource = when {
                        searchingAddons -> 2
                        searchingLibrary -> 1
                        else -> 0
                    },
                    onSourceChange = onSourceChange,
                )
            }
            // The filters only mean something once there is a result set to narrow;
            // they stay up for an empty or failed search too, or picking a filter
            // that finds nothing would take away the control needed to leave it.
            // They belong to the main catalogue source, so the Library source has none.
            if (results != null && !suggesting && !searchingLibrary && !searchingAddons) {
                SearchFilterTabs(filter = filter, onFilterChange = onFilterChange)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
        ) {
            when {
                searchingLibrary || searchingAddons -> librarySearchResults(
                    query = query.trim(),
                    results = if (searchingAddons) addonResults else libraryResults,
                    addons = searchingAddons,
                    addonHistory = addonHistory,
                    onAddonHistoryClick = onAddonHistoryClick,
                    onAddonHistoryRemove = onAddonHistoryRemove,
                    onAddonHistoryClear = onAddonHistoryClear,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    onSongClick = onLibrarySongClick,
                    onSongLongPress = onSongLongPress,
                    onSongSwipe = onSongSwipe,
                )
                suggesting -> {
                    searchSuggestions(
                        suggestions = suggestions,
                        // Picking one is done typing, so the keyboard comes down
                        // with it and the results get the whole screen.
                        onClick = { term ->
                            onSuggestionClick(term)
                            focusManager.clearFocus()
                        },
                        onFill = onQueryChange,
                    )
                    if (showTypeahead) {
                        searchTypeaheadDropdown(
                            typeaheadResults = typeaheadResults,
                            onSongClick = { song -> onTopResultPlay(song) },
                            onSongLongPress = onTypeaheadLongPress,
                            onBrowseClick = { item ->
                                onBrowseClick(item)
                            },
                        )
                    }
                }
                results == null -> {
                    // The landing state is the genre grid alone: the
                    // reference landing shows no recent searches, so the
                    // grid is the page, not an empty-state message — and
                    // with nothing above it, an empty catalogue is an
                    // empty state rather than a blank page.
                    searchGenreGrid(
                        explore = explore,
                        showEmptyMessage = true,
                        onMoodClick = onMoodClick,
                        onRetryExplore = onRetryExplore,
                    )
                }
                results is UiState.Loading -> songListSkeleton(circular = filter == SearchFilter.ARTISTS)
                results is UiState.Error -> item { MessageState(results.message) }
                results is UiState.Success -> {
                    val tracks = results.data
                        .mapNotNull { row -> when (row) {
                            is SearchResult.TopTrack -> row.song
                            is SearchResult.Track -> row.song
                            is SearchResult.Browse -> null
                        } }
                    val isCurrentRow = playingRowMatcher(tracks, currentSong)
                    val topResult = results.data.filterIsInstance<SearchResult.TopTrack>().firstOrNull()
                    if (filter == SearchFilter.ALL && topResult != null) {
                        item(key = "search:top-result:${topResult.song.videoId}") {
                            SwipeToQueueBox(
                                onSwipeToQueue = { onSongSwipe(topResult.song) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TopResultCard(
                                    song = topResult.song,
                                    onPlay = { onTopResultPlay(topResult.song) },
                                    onPlaylist = { onTopResultPlaylist(topResult.song) },
                                    onLongPress = { onSongLongPress(topResult.song) },
                                )
                            }
                        }
                    }
                    searchSections(results.data, filter).forEach { section ->
                        section.title?.let { title ->
                            item(key = "search-section:$title") {
                                Text(
                                    text = title,
                                    modifier = Modifier.padding(
                                        start = SEARCH_GUTTER,
                                        end = SEARCH_GUTTER,
                                        top = 16.dp,
                                        bottom = 6.dp,
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        itemsIndexed(
                            items = section.rows,
                            key = { index, row ->
                                when (row) {
                                    is SearchResult.TopTrack -> "top_${row.song.videoId}_$index"
                                    is SearchResult.Track -> "track_${row.song.videoId}_$index"
                                    is SearchResult.Browse -> "browse_${row.item.browseId}_$index"
                                }
                            },
                        ) { index, row ->
                            when (row) {
                                is SearchResult.TopTrack -> Unit
                                is SearchResult.Track -> SongRow(
                                    song = row.song,
                                    onClick = {
                                        onSongClick(tracks, tracks.indexOf(row.song).coerceAtLeast(0))
                                    },
                                    onLongPress = { onSongLongPress(row.song) },
                                    onSwipeToQueue = { onSongSwipe(row.song) },
                                    isCurrent = isCurrentRow(row.song),
                                    isPlaying = isPlaying && isCurrentRow(row.song),
                                    searchPlayingStyle = true,
                                    searchResultStyle = true,
                                    activeTint = PlayingAccent,
                                )
                                is SearchResult.Browse -> BrowseRow(
                                    item = row.item,
                                    onClick = { onBrowseClick(row.item) },
                                    onLongPress = onBrowseLongPress?.let { { it(row.item) } },
                                )
                            }
                            if (index < section.rows.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = SEARCH_ROW_DIVIDER_INSET),
                                    thickness = 0.5.dp,
                                    color = searchDividerColor(),
                                )
                            }
                        }
                    }
                    if (loadingMore) {
                        songListSkeleton(
                            count = 3,
                            keyPrefix = "skeleton:search:more",
                            circular = filter == SearchFilter.ARTISTS,
                        )
                    }
                }
            }
        }
    }
}

private data class SearchSection(val title: String?, val rows: List<SearchResult>)

/** The unfiltered page is useful only when its mixed result types are readable at a glance. */
private fun searchSections(rows: List<SearchResult>, filter: SearchFilter): List<SearchSection> {
    if (filter != SearchFilter.ALL) return listOf(SearchSection(null, rows))
    return listOf(
        SearchSection("Songs", rows.filterIsInstance<SearchResult.Track>()),
        SearchSection("Artists", rows.filterIsInstance<SearchResult.Browse>().filter { it.item.type == BrowseType.ARTIST }),
        SearchSection("Albums", rows.filterIsInstance<SearchResult.Browse>().filter { it.item.type == BrowseType.ALBUM }),
        SearchSection("Playlists", rows.filterIsInstance<SearchResult.Browse>().filter { it.item.type == BrowseType.PLAYLIST }),
        SearchSection("More", rows.filterIsInstance<SearchResult.Browse>().filter { it.item.type == BrowseType.OTHER }),
    ).filter { it.rows.isNotEmpty() }
}

/**
 * The landing grid: the browse catalogue's mood and genre cards, two across,
 * in the order the server lists them, with no section headers — the
 * catalogue's sections are a grouping for the Explore tab, and this grid is
 * one flat set of doors into it. Only cards with a browse request behind
 * them appear: every card opens the category page for its own item, so a
 * card with no destination cannot be drawn.
 */
private fun LazyListScope.searchGenreGrid(
    explore: UiState<List<MoodGenreSection>>,
    showEmptyMessage: Boolean,
    onMoodClick: (MoodGenre) -> Unit,
    onRetryExplore: () -> Unit,
) {
    item(key = "search-grid:top-inset") { Spacer(Modifier.height(12.dp)) }
    when (explore) {
        UiState.Loading -> {
            item(key = "search-grid:skeleton") {
                Column(
                    modifier = Modifier.padding(horizontal = SEARCH_GUTTER),
                    verticalArrangement = Arrangement.spacedBy(SEARCH_GRID_SPACING),
                ) {
                    repeat(3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SEARCH_GRID_SPACING)) {
                            repeat(2) {
                                ShimmerBox(
                                    Modifier.weight(1f).aspectRatio(SEARCH_CARD_ASPECT),
                                    SEARCH_CARD_SHAPE,
                                )
                            }
                        }
                    }
                }
            }
        }
        is UiState.Error -> item(key = "search-grid:error") {
            MessageState(
                explore.message,
                actionLabel = stringResource(Res.string.retry),
                onAction = onRetryExplore,
            )
        }
        is UiState.Success -> {
            // A category the server lists twice is drawn only once.
            val seen = mutableSetOf<Pair<String, String?>>()
            val cards = explore.data.flatMap { it.items }.filter { seen.add(it.browseId to it.params) }
            if (cards.isEmpty()) {
                if (showEmptyMessage) {
                    item(key = "search-grid:empty") { MessageState(stringResource(Res.string.search_empty)) }
                }
                return
            }
            items(cards.chunked(2), key = { row -> row.first().let { "${it.browseId}|${it.params}" } }) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SEARCH_GRID_SPACING),
                    modifier = Modifier
                        .padding(horizontal = SEARCH_GUTTER)
                        .padding(bottom = SEARCH_GRID_SPACING),
                ) {
                    row.forEach { item ->
                        SearchGenreCard(
                            item = item,
                            onClick = { onMoodClick(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Short rows keep their cards the size of a full row's.
                    repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * One genre card: the category's artwork washed in its own tint, its name
 * in bold white at the bottom left over a scrim so it stays readable
 * whatever the artwork underneath is. A card with no artwork is the tint
 * alone. The tint is the card's colour, never the label's: the label is
 * always white, so the card is identified by its name as well as its colour.
 */
@Composable
private fun SearchGenreCard(
    item: MoodGenre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = remember(item.stripeColor, item.title) { searchCardTint(item) }
    Box(
        modifier
            .aspectRatio(SEARCH_CARD_ASPECT)
            .clip(SEARCH_CARD_SHAPE)
            .background(lerp(searchCardGround(), tint, .80f))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        item.thumbnailUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // The colour wash over the artwork: the card reads as one tinted
            // image rather than a photo with a coloured frame around it.
            // The wash is the tint at just over half strength — the
            // reference cards read as duotones, the colour doing the work
            // and the photo supplying the light and shade, so a faint wash
            // leaves a grey photo with a coloured frame.
            Box(Modifier.fillMaxSize().background(tint.copy(alpha = .55f)))
        }
        // The scrim is only under the label's bottom strip, so the artwork
        // above it keeps its own brightness. It is a light one: the wash
        // already darkens bright photos, and the old half-strength scrim
        // put a dark band across the bottom of every card.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.60f to Color.Transparent,
                        1f to Color.Black.copy(alpha = .38f),
                    ),
                ),
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                shadow = Shadow(Color.Black.copy(alpha = .35f), offset = Offset(0f, 1f), blurRadius = 6f),
            ),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        )
    }
}

/**
 * The category's own stripe colour, barely pulled toward a mid grey, so
 * neon and near-black hues alike land as usable card washes without
 * losing their hue — the reference cards read as their own colour, not
 * as a greyed version of it. The old 45% pull is what washed the grid
 * out; 15% keeps the colour while still taming the extremes.
 */
private fun searchCardTint(item: MoodGenre): Color {
    val base = item.stripeColor?.let { Color(it.toInt()) } ?: fallbackSearchCardColor(item.title)
    fun lift(c: Float) = (c + (170f / 255f - c) * .15f).coerceIn(20f / 255f, 235f / 255f)
    return Color(lift(base.red), lift(base.green), lift(base.blue))
}

/** For a category that came without the server's colour: muted, never neon. */
private fun fallbackSearchCardColor(title: String): Color = when ((title.hashCode() and Int.MAX_VALUE) % 8) {
    0 -> Color(0xFFCC6A55)
    1 -> Color(0xFFC07A92)
    2 -> Color(0xFF9C8AC0)
    3 -> Color(0xFF8090C8)
    4 -> Color(0xFFD0A060)
    5 -> Color(0xFF6A88B0)
    6 -> Color(0xFF7AAED0)
    else -> Color(0xFF86B890)
}

/**
 * The ground the tint is washed over, per appearance: near-black in dark
 * mode, white in light mode, so a card without artwork reads as its tint
 * in both — the old single dark ground made every light-mode card dark.
 */
private val SEARCH_CARD_GROUND_DARK = Color(0xFF121214)
private val SEARCH_CARD_GROUND_LIGHT = Color.White

/** The card ground for the current appearance. */
@Composable
private fun searchCardGround(): Color =
    if (isSystemInDarkTheme()) SEARCH_CARD_GROUND_DARK else SEARCH_CARD_GROUND_LIGHT

/** Gap between genre cards, in both directions. */
private val SEARCH_GRID_SPACING = 12.dp

private val SEARCH_CARD_SHAPE = RoundedCornerShape(13.dp)

/** Width over height, measured from the reference cards: 193 pt wide, 109 pt tall. */
private const val SEARCH_CARD_ASPECT = 1.77f

/**
 * The Library source's page: the Local Music folder's tracks that match, as
 * plain song rows. An artist or album hit needs no row of its own — every
 * track under that name matches too, so they are already here.
 */
private fun LazyListScope.librarySearchResults(
    query: String,
    results: UiState<List<Song>>?,
    addons: Boolean,
    addonHistory: List<String>,
    onAddonHistoryClick: (String) -> Unit,
    onAddonHistoryRemove: (String) -> Unit,
    onAddonHistoryClear: () -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
) {
    when (results) {
        // No recents on the landing: the reference shows none, so an empty
        // field is the empty message, not a history list.
        null -> item(key = "library:empty") {
            MessageState(
                stringResource(if (addons) Res.string.search_addons_empty else Res.string.search_library_empty),
            )
        }
        UiState.Loading -> songListSkeleton(keyPrefix = "skeleton:search:library")
        is UiState.Error -> item(key = "library:error") { MessageState(results.message) }
        is UiState.Success -> if (results.data.isEmpty()) {
            item(key = "library:no-match") {
                MessageState(
                    if (addons) {
                        stringResource(Res.string.search_addons_no_results, query)
                    } else {
                        stringResource(Res.string.search_library_no_results, query)
                    },
                )
            }
        } else {
            val tracks = results.data
            val isCurrentRow = playingRowMatcher(tracks, currentSong)
            itemsIndexed(tracks, key = { index, song -> "${if (addons) "addon" else "library"}_${song.videoId}_$index" }) { index, song ->
                SongRow(
                    song = song,
                    onClick = { onSongClick(tracks, index) },
                    onLongPress = { onSongLongPress(song) },
                    onSwipeToQueue = { onSongSwipe(song) },
                    isCurrent = isCurrentRow(song),
                    isPlaying = isPlaying && isCurrentRow(song),
                    searchPlayingStyle = true,
                    searchResultStyle = true,
                    activeTint = PlayingAccent,
                    showSourceQuality = addons,
                )
                if (index < tracks.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = SEARCH_ROW_DIVIDER_INSET),
                        thickness = 0.5.dp,
                        color = searchDividerColor(),
                    )
                }
            }
        }
    }
}

/** The All response carries its highest-confidence music hit as a promoted card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopResultCard(
    song: Song,
    onPlay: () -> Unit,
    onPlaylist: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SEARCH_GUTTER, end = SEARCH_GUTTER, top = 18.dp, bottom = 8.dp)
            .longPressMenuClickable(onClick = onPlay, onLongClick = onLongPress)
            .contextClick(onLongPress),
    ) {
        Text(
            text = stringResource(Res.string.top_result),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = song.thumbnailUrl?.artworkAt(ROW_ART_PX),
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = searchSecondaryLabel(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            RowMoreButton(
                onClick = onLongPress,
                tint = MaterialTheme.colorScheme.onSurface,
                iconSize = 24.dp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppleButton(
                onClick = onPlay,
                label = stringResource(Res.string.play),
                icon = Icons.Rounded.PlayArrow,
                style = AppleButtonStyle.Outlined,
            )
            AppleButton(
                onClick = onPlaylist,
                label = stringResource(Res.string.playlist_action),
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                style = AppleButtonStyle.Outlined,
            )
        }
    }
}

/**
 * What the catalogue would complete the half-typed query to, in place of the
 * results while it is being typed.
 *
 * The first row is the text as typed, put there by the view model rather than
 * taken from the catalogue's answer, so running exactly what was asked for is
 * always the nearest row to the keyboard rather than something the thumb has
 * to aim past.
 */
private fun LazyListScope.searchSuggestions(
    suggestions: List<String>,
    onClick: (String) -> Unit,
    onFill: (String) -> Unit,
) {
    // This is a list-level inset rather than padding hidden inside the first
    // row. It keeps the gap under the field stable even when that row changes
    // its text or icon treatment.
    item(key = "suggestions:top-inset") { Spacer(Modifier.height(8.dp)) }
    // Skip the echo of the typed text (element 0) — it's already visible in
    // the search field itself — and cap at N so the list stays compact above
    // the playable-media cards.
    itemsIndexed(suggestions.drop(1).take(3), key = { _, term -> "suggest:$term" }) { _, term ->
        SuggestionRow(
            term = term,
            isQueryAction = false,
            onFill = { onFill(term) },
            onClick = { onClick(term) },
        )
    }
}

/**
 * One typeahead row: tap the text to search it, or the arrow to put it in the
 * field and carry on typing — the pair every mobile keyboard's own
 * suggestion strip uses, and the reason a longer completion isn't a dead end
 * when it's only nearly right.
 */
@Composable
private fun SuggestionRow(
    term: String,
    isQueryAction: Boolean,
    onFill: (() -> Unit)?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                start = SEARCH_GUTTER,
                end = 8.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = searchSecondaryLabel(),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            // The first row is the deliberate action to search the exact text
            // in the field, not a server-provided completion. Naming it makes
            // the otherwise duplicated wording read as intentional.
            text = if (isQueryAction) """${stringResource(Res.string.search)} "$term"""" else term,
            // 17 pt regular, as the reference suggestion text is; the
            // theme's titleMedium is 17 sp Semibold.
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onFill != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.NorthWest,
                    contentDescription = stringResource(Res.string.recent_search_edit, term),
                    tint = searchSecondaryLabel(),
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            // Match the arrow button's full touch target, not only its width.
            // A width-only spacer made the first row shorter than the ones
            // below, so its vertical rhythm looked visibly uneven.
            Spacer(Modifier.size(40.dp))
        }
    }
}

/**
 * Hybrid dropdown shown beneath text suggestions while typing: a horizontal
 * divider, then live media rows (cover art + title + subtitle) that play on
 * tap and open the song menu on long-press.
 */
private fun LazyListScope.searchTypeaheadDropdown(
    typeaheadResults: List<SearchResult>,
    onSongClick: (Song) -> Unit,
    onSongLongPress: ((Song) -> Unit)?,
    onBrowseClick: (BrowseItem) -> Unit,
) {

    item(key = "typeahead:divider") {
        HorizontalDivider(
            modifier = Modifier.padding(start = SEARCH_GUTTER, end = SEARCH_GUTTER),
            thickness = 0.5.dp,
            color = searchDividerColor().copy(alpha = 0.4f),
        )
    }
    items(typeaheadResults, key = { result ->
        when (result) {
            is SearchResult.Track -> "ta:track:${result.song.videoId}"
            is SearchResult.Browse -> "ta:browse:${result.item.browseId}"
            is SearchResult.TopTrack -> "ta:top:${result.song.videoId}"
        }
    }) { result ->
        when (result) {
            is SearchResult.Track -> TypeaheadSongRow(
                song = result.song,
                onClick = { onSongClick(result.song) },
                onLongPress = onSongLongPress?.let { { it(result.song) } },
            )
            is SearchResult.Browse -> BrowseRow(
                item = result.item,
                onClick = { onBrowseClick(result.item) },
                onLongPress = onSongLongPress?.let { { /* browse long-press not applicable */ } },
            )
            is SearchResult.TopTrack -> TypeaheadSongRow(
                song = result.song,
                onClick = { onSongClick(result.song) },
                onLongPress = onSongLongPress?.let { { it(result.song) } },
            )
        }
    }
}

/**
 * A single media row inside the typeahead dropdown: 56 pt cover art, a
 * 17 pt title, and a 15 pt subtitle in the same "Quality · Artist" form
 * as the result rows. Tap plays the track; long-press opens the menu. It
 * carries no current-track mark: the dropdown is typed into, not played
 * from, and the player shows what is playing.
 */
@Composable
private fun TypeaheadSongRow(
    song: Song,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress)
            .padding(horizontal = SEARCH_GUTTER, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = song.artworkAt(ROW_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .thumbnailBorder(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = listOfNotNull(
                    song.sourceQualityBadge()?.tierLabel(),
                    song.artist.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = searchSecondaryLabel(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * One album, artist or playlist hit: 56 pt artwork — circular for an
 * artist — a 17 pt title, a 15 pt subtitle in the form the server already
 * sends ("Album · Artist", "Playlist · Curator", "Artist"), and the
 * disclosure chevron the reference rows show for anything that opens a
 * page rather than playing. Songs keep the horizontal more button instead;
 * see the shared row.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseRow(item: BrowseItem, onClick: () -> Unit, onLongPress: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress)
            .padding(horizontal = SEARCH_GUTTER, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(ROW_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(
                    if (item.type == BrowseType.ARTIST) CircleShape
                    else RoundedCornerShape(8.dp),
                )
                .thumbnailBorder(
                    if (item.type == BrowseType.ARTIST) CircleShape
                    else RoundedCornerShape(8.dp),
                )
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.subtitle.ifBlank { item.type.name.lowercase().replaceFirstChar { it.uppercase() } },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = searchSecondaryLabel(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            imageVector = LayaIcons.ChevronRight,
            contentDescription = null,
            tint = searchSecondaryLabel(),
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Filter pills rather than a tab row: squarish rounded rectangles, the selected
 * one inverted. They scroll horizontally so a long label set never squeezes the
 * text, and the gutter padding sits inside the scroll so it scrolls with them.
 */
@Composable
private fun SearchFilterTabs(filter: SearchFilter, onFilterChange: (SearchFilter) -> Unit) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SEARCH_GUTTER, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchFilter.entries.forEach { entry ->
            val selected = entry == filter
            Box(
                modifier = Modifier
                    .clip(FILTER_PILL_SHAPE)
                    .background(
                        if (selected) MaterialTheme.colorScheme.onBackground
                        else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    // Only the pill that isn't already selected has anything to
                    // report — re-tapping the current filter changes nothing, so
                    // buzzing for it would be feedback for a no-op.
                    .clickable(onClick = {
                        if (!selected) haptics.play(Haptic.Select)
                        onFilterChange(entry)
                    })
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = entry.label,
                    // 15 pt Semibold, as the reference pill labels are; the
                    // theme's labelLarge is 14 sp Medium.
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (selected) MaterialTheme.colorScheme.background
                    else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The search source as a pill row under the field, as the reference
 * player's scope row: the selected source is a filled capsule, the others
 * are bare labels — no fill, no border — so the row reads as one choice
 * among three, not three buttons. It scrolls horizontally so a long
 * translated label never squeezes the text, and the gutter padding sits
 * inside the scroll so it scrolls with the pills, as the filter row does.
 *
 * Sources are indices, not an enum: the app owns the source state as an
 * int (0, 1, 2) and this page only renders it. Tapping the
 * already-selected pill is a no-op, as the segmented control it replaces
 * was: re-running the search for the current source would reset the
 * results and scroll for nothing.
 */
@Composable
fun SearchSourcePills(selectedSource: Int, onSourceChange: (Int) -> Unit) {
    val haptics = rememberHaptics()
    val selectedFill = searchSourceBlue()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            // Top padding only: the content below supplies the gap under
            // the pills — the genre grid's 12 dp top inset on the landing,
            // the filter row's 6 dp top padding on results — so the
            // pill-to-content gap is that content's own inset, as the
            // reference's 11 pt field-to-card gap is. A bottom padding here
            // would stack on top of it and push the grid past it.
            .padding(start = SEARCH_GUTTER, end = SEARCH_GUTTER, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            Res.string.search_source_youtube,
            Res.string.library,
            Res.string.search_source_addons,
        ).forEachIndexed { index, labelRes ->
            val selected = index == selectedSource
            Box(
                modifier = Modifier
                    .clip(FILTER_PILL_SHAPE)
                    .background(if (selected) selectedFill else Color.Transparent)
                    .clickable(role = Role.Button, onClick = {
                        if (!selected) {
                            haptics.play(Haptic.Select)
                            onSourceChange(index)
                        }
                    })
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(labelRes),
                    // 15 pt Semibold, as the reference pill labels are; the
                    // theme's labelLarge is 14 sp Medium. With its 20 sp
                    // line height and 8 dp of vertical padding the pill is
                    // 36 dp tall, as the reference pill measures.
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (selected) Color.White
                    else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The platform blue for the selected source pill, in both appearances:
 * #007AFF in light, #0A84FF in dark, chosen off the surface luminance as
 * the tab bar's blue is — the theme's primary is monochrome and cannot
 * supply it. White semibold text on it is about 4.0:1 in light and about
 * 3.6:1 in dark: below 4.5:1, but the label is 15 pt Semibold, so it is
 * large text and only needs 3:1 — the same treatment as the reference row.
 */
@Composable
private fun searchSourceBlue(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF007AFF)
    else Color(0xFF0A84FF)

/** A capsule: the reference filter pills are fully rounded, and the 12 dp corner read as a cut, not a curve. */
private val FILTER_PILL_SHAPE = RoundedCornerShape(percent = 50)
