// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicDetail.kt
package com.music.laya.ios

import com.music.laya.sharedui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.music.laya.data.model.BrowseType
import com.music.laya.data.model.CARD_ART_PX
import com.music.laya.data.model.DetailPage
import com.music.laya.data.model.HEADER_ART_PX
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.LibraryState
import com.music.laya.data.model.ROW_ART_PX
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.data.model.artworkAt
import com.music.laya.data.model.durationMillis
import com.music.laya.data.model.playingRowMatcher
import com.music.laya.data.useTrackTags
import com.music.laya.ui.components.CoverPlaceholder
import com.music.laya.ui.components.DownloadedBadge
import com.music.laya.ui.components.ExplicitSongTitle
import com.music.laya.ui.components.LIBRARY_GRID_SPACING
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.NUMBERED_ROW_DIVIDER_INSET
import com.music.laya.ui.components.ROW_DIVIDER_INSET
import com.music.laya.ui.components.SHELF_CARD_WIDTH
import com.music.laya.ui.components.SearchPlayingBars
import com.music.laya.ui.components.SongRow
import com.music.laya.ui.components.detailSkeleton
import com.music.laya.ui.components.libraryGrid
import com.music.laya.ui.components.lightweightLiquidGlass
import com.music.laya.ui.components.liquidGlassRim
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.components.thumbnailBorder
import com.music.laya.ui.components.topBarContentPadding
import com.music.laya.ui.haptics.Haptic
import com.music.laya.ui.haptics.rememberHaptics
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.theme.ArtworkPalette
import com.music.laya.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The inset every Detail content edge sits at on iOS, measured from the reference (20 pt). The shared `PAGE_GUTTER` stays 16 dp; this file's edges use the iOS-local value. */
private val DETAIL_GUTTER = 20.dp

private const val MAX_ARTIST_SONGS = 20
private const val ARTIST_ROW_MAX_ITEMS = 5

/** The artist photo, very slightly taller than it is wide. */
private const val ARTIST_PHOTO_RATIO = 0.95f

/** The framed sleeve on a release page, as a fraction of the page width. */
private const val SLEEVE_FRACTION = 0.76f

/** ...and of its height, so a landscape window still shows the title under it. */
private const val SLEEVE_MAX_HEIGHT = 0.5f

private val SLEEVE_SHAPE = RoundedCornerShape(12.dp)
private val SLEEVE_SHADOW = 18.dp

/** Shuffle and Add to Library either side of the release page's Play pill. */
private val RELEASE_SIDE_BUTTON = 40.dp
private val RELEASE_ACTION_GAP = 14.dp

/** Past this the Play pill stops growing, so a tablet doesn't get a bar. */
private val RELEASE_ACTIONS_MAX_WIDTH = 420.dp

/** The inset the header text and the action pills share. */
private val HEADER_GUTTER = DETAIL_GUTTER + 8.dp

/** Extra breathing room for the editorial copy on album and artist pages. */
private val ABOUT_GUTTER = DETAIL_GUTTER + 6.dp

/** The artist bio and everything below it: the page edge every page shares. */
private val ARTIST_CONTENT_GUTTER = DETAIL_GUTTER

/**
 * How far past the foot of the artist photo the name is allowed to hang.
 *
 * Sat flush to the bottom of the picture it lands wherever the picture happens
 * to be busy, and on a photo with anything going on down there the name reads
 * as part of it rather than as a caption to it. Dropped clear, it sits on the
 * blurred colour instead, which has nothing in it to compete.
 */
private val HEADER_DROP = 44.dp

/** How far the artist name and everything under it sit above the usual [HEADER_DROP]. */
private val ARTIST_HEADER_LIFT = 64.dp

/** The artist action row: a large Play flanked by two smaller glass circles. */
private val ARTIST_PLAY_BUTTON = 70.dp

/** A larger share of a smaller circle than the release headers' 0.44. */
private const val ARTIST_PLAY_ICON_SCALE = 0.56f
private val ARTIST_SIDE_BUTTON = 52.dp
private val ARTIST_ACTION_GAP = 24.dp

/** The white veil under Apple-style containers and their buttons. */
private const val LIGHT_FILL_ALPHA = 0.07f

/** A side button this user can't use — a guest's Add or Subscribe. */
private const val DISABLED_ACTION_ALPHA = 0.38f

/** Brighter than the default 0.15 hairlines, as on Apple Music's own card. */
private const val TOP_RELEASE_EDGE_ALPHA = 0.10f
private const val TOP_RELEASE_COVER_EDGE_ALPHA = 0.215f

// ---- Dispatcher -----------------------------------------------------------

/**
 * An artist page opened from Home or Search, in the reference music app's
 * shape: full-bleed photo, name across its foot, a large Play flanked by
 * info and subscribe, the latest release as a card, Top Songs as plain
 * rows, then the album shelves and the About section.
 *
 * What the reference shows that is deliberately not copied:
 *
 * - The "Upcoming Concerts" pill: there is no concert data anywhere in
 *   this app, so the pill is omitted rather than faked.
 * - The share / "..." pill top-right: there is no page-share or
 *   page-menu feature behind it on iOS; save and subscribe live in the
 *   action row, as they do on the shared detail screen.
 * - The latest-release card's "+" button is shown only once the release's
 *   library state has been read ([releaseLibrary]); a guest gets no
 *   button at all, as on the shared screen.
 *
 * The info button scrolls to the About section, which is where the page's
 * own editorial copy lives. It renders only when that copy exists; where
 * it doesn't, Shuffle takes its place, so Shuffle stays one tap away on
 * every artist page — and when info is showing, Shuffle moves to the Top
 * Songs heading instead.
 */
@Composable
internal fun IosArtistDetailScreen(
    page: DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSectionItemClick: (ShelfItem) -> Unit,
    onArtistClick: (String, String) -> Unit,
    onToggleSubscription: (() -> Unit)?,
    /** Library state of releases shown as cards, by browse id. */
    releaseLibrary: Map<String, LibraryState>,
    onLoadReleaseLibrary: ((String) -> Unit)?,
    /** Null hides the latest-release card's button — a guest. */
    onToggleReleaseLibrary: ((String) -> Unit)?,
    activeShelf: HomeShelf?,
    onActiveShelfChange: (HomeShelf?) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val palette = rememberArtworkPalette(imageUrl = page.thumbnailUrl)
    val songs = (page.songs as? UiState.Success)?.data.orEmpty()
    val topSongs = songs.take(MAX_ARTIST_SONGS)
    val suggested = page.suggestedSongs
    val topRelease = page.sections.latestRelease()
    val topReleaseId = topRelease?.browseId
    LaunchedEffect(topReleaseId) { topReleaseId?.let { onLoadReleaseLibrary?.invoke(it) } }
    // The About section's content, and with it the info button: the page's
    // editorial blurb, or either of its counts. No copy, no button.
    val showAbout = !page.description.isNullOrBlank() ||
        page.subscriberCountText != null || page.monthlyListenerCount != null
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    AnimatedContent(
        targetState = activeShelf,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "artist_shelf_transition",
        modifier = modifier.fillMaxSize(),
    ) { targetShelf ->
        if (targetShelf == null) {
            BoxWithConstraints(Modifier.fillMaxSize().background(palette.wash)) {
                val artHeight = (maxWidth / ARTIST_PHOTO_RATIO).coerceAtMost(maxHeight * 0.6f)
                ArtistHeroBackground(
                    page = page,
                    palette = palette,
                    artHeight = artHeight,
                    listState = listState,
                    modifier = Modifier.matchParentSize(),
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                ) {
                    item(key = "header") {
                        ArtistNameHeader(page = page, palette = palette, artHeight = artHeight)
                    }

                    if (songs.isNotEmpty()) {
                        item(key = "actions") {
                            ArtistActionRow(
                                onPlay = { onSongClick(songs, 0) },
                                onShuffle = { onShuffle(songs) },
                                onInfo = if (showAbout) {
                                    {
                                        scope.launch {
                                            val last = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                            listState.animateScrollToItem(last)
                                        }
                                    }
                                } else {
                                    null
                                },
                                subscriptionSaved = page.subscription?.subscribed,
                                onToggleSubscription = onToggleSubscription,
                                playColor = palette.accent,
                            )
                        }
                    }

                    if (topRelease != null) {
                        item(key = "top-release") {
                            LatestReleaseCard(
                                item = topRelease,
                                palette = palette,
                                onClick = { onSectionItemClick(topRelease) },
                                saved = topRelease.browseId?.let { releaseLibrary[it]?.saved },
                                onToggleSaved = onToggleReleaseLibrary?.let { toggle ->
                                    topRelease.browseId?.let { id -> { toggle(id) } }
                                },
                            )
                        }
                    }

                    when (val state = page.songs) {
                        is UiState.Loading -> detailSkeleton(isArtist = true, iosActions = true)
                        is UiState.Error -> item(key = "error") {
                            MessageState(
                                message = state.message,
                                actionLabel = stringResource(Res.string.retry),
                                onAction = onRetry,
                            )
                        }
                        is UiState.Success -> {
                            if (topSongs.isNotEmpty()) {
                                item(key = "top-songs") {
                                    val isCurrentRow = playingRowMatcher(topSongs, currentSong)
                                    Column {
                                        TopSongsHeading(
                                            showShuffle = showAbout,
                                            onShuffle = { onShuffle(topSongs) },
                                            palette = palette,
                                        )
                                        topSongs.forEachIndexed { index, song ->
                                            TopSongRow(
                                                song = song,
                                                palette = palette,
                                                onClick = { onSongClick(topSongs, index) },
                                                onLongPress = { onSongLongPress(song) },
                                                isCurrent = isCurrentRow(song),
                                                isPlaying = isCurrentRow(song) && isPlaying,
                                            )
                                        }
                                    }
                                }
                            }

                            if (suggested.isNotEmpty()) {
                                item(key = "suggested-heading") {
                                    DetailSectionHeading(stringResource(Res.string.suggested), palette)
                                }
                                val isSuggestedCurrent = playingRowMatcher(suggested, currentSong)
                                itemsIndexed(
                                    suggested,
                                    key = { _, song -> "suggested-${song.videoId}" },
                                ) { index, song ->
                                    SuggestedDetailRow(
                                        song = song,
                                        palette = palette,
                                        onClick = { onSongClick(suggested, index) },
                                        onLongPress = { onSongLongPress(song) },
                                        isCurrent = isSuggestedCurrent(song),
                                        isPlaying = isSuggestedCurrent(song) && isPlaying,
                                    )
                                    if (index < suggested.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = ROW_DIVIDER_INSET),
                                            thickness = 0.5.dp,
                                            color = palette.divider,
                                        )
                                    }
                                }
                            }

                            items(page.sections) { shelf ->
                                val canShowAll = shelf.items.size > ARTIST_ROW_MAX_ITEMS
                                val displayItems = remember(shelf.items) {
                                    if (canShowAll) shelf.items.take(ARTIST_ROW_MAX_ITEMS) else shelf.items
                                }
                                Column(Modifier.padding(top = 22.dp)) {
                                    DetailSectionHeading(
                                        title = shelf.title,
                                        palette = palette,
                                        onShowAll = if (canShowAll) { { onActiveShelfChange(shelf) } } else null,
                                        horizontalPadding = ARTIST_CONTENT_GUTTER,
                                    )
                                    val carouselState = rememberLazyListState()
                                    LazyRow(
                                        state = carouselState,
                                        contentPadding = PaddingValues(horizontal = ARTIST_CONTENT_GUTTER),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        flingBehavior = rememberSnapFlingBehavior(lazyListState = carouselState),
                                    ) {
                                        items(displayItems) { item ->
                                            DetailSectionCard(
                                                item = item,
                                                palette = palette,
                                                onClick = { onSectionItemClick(item) },
                                            )
                                        }
                                    }
                                }
                            }

                            if (showAbout) {
                                item(key = "about") {
                                    Box(Modifier.padding(top = 28.dp)) {
                                        DetailAboutSection(
                                            title = stringResource(Res.string.about_artist),
                                            text = page.description?.takeIf { it.isNotBlank() },
                                            palette = palette,
                                            horizontalPadding = ARTIST_CONTENT_GUTTER,
                                            stats = {
                                                ArtistStatsRow(
                                                    subscriberCountText = page.subscriberCountText,
                                                    monthlyListenerCount = page.monthlyListenerCount,
                                                    palette = palette,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            DetailShelfGridPage(
                shelf = targetShelf,
                palette = palette,
                onItemClick = onSectionItemClick,
                contentPadding = contentPadding,
            )
        }
    }
}

/**
 * An album or playlist opened from Home or Search, in Apple Music's
 * standard layout for that view type (no screenshot exists for it): the
 * sleeve framed in the middle of the page, title, credit and meta under
 * it, Play and Shuffle pills with the Add-to-Library circle, then the
 * track list — numbered on an album, artwork rows on a playlist.
 *
 * The layout follows the shared detail screen's release header, which
 * already implements this Apple Music arrangement; the HIG sources are
 * `lists-and-tables.md › Best practices` (succinct rows, dividers inset
 * past the artwork) and `buttons.md › Style` (one prominent button per
 * view — the filled Play pill — with Shuffle as its quieter partner).
 *
 * Kept from the shared screen: swipe-to-queue on every row, the
 * downloaded badge, the playing row, the suggested section, the About
 * section on albums, and the section carousels with their Show All
 * grid. Search and sort are not drawn here: the iOS shell passes
 * neither, and Apple Music's album/playlist pages carry neither —
 * the list is the release's own running order.
 */
@Composable
internal fun IosReleaseDetailScreen(
    page: DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSectionItemClick: (ShelfItem) -> Unit,
    onArtistClick: (String, String) -> Unit,
    /**
     * Saves this release to the account's library, or takes it out —
     * [DetailPage.library] says which way round. Null hides the control
     * entirely, which is the answer for a guest and for the pages
     * YouTube never offers to save.
     */
    onToggleLibrary: (() -> Unit)?,
    activeShelf: HomeShelf?,
    onActiveShelfChange: (HomeShelf?) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val palette = rememberArtworkPalette(imageUrl = page.thumbnailUrl)
    val songs = (page.songs as? UiState.Success)?.data.orEmpty()
    val suggested = page.suggestedSongs
    // What a numbered row shows regardless of sort — an album's track
    // numbers are the sleeve's own and must not relabel themselves to match
    // wherever a sort put the row. An album grouped off a device's files
    // numbers from its tags where they say, since a release with a track
    // missing must not renumber the rest.
    val originalTrackNumbers = remember(songs) {
        val byTag = songs.useTrackTags()
        songs.withIndex().associate { (i, s) -> s.videoId to ((if (byTag) s.trackNumber else null) ?: (i + 1)) }
    }
    val showAbout = !page.description.isNullOrBlank()

    AnimatedContent(
        targetState = activeShelf,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "release_shelf_transition",
        modifier = modifier.fillMaxSize(),
    ) { targetShelf ->
        if (targetShelf == null) {
            BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
                val sleeveSize = (maxWidth * SLEEVE_FRACTION).coerceAtMost(maxHeight * SLEEVE_MAX_HEIGHT)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                ) {
                    item(key = "header") {
                        ReleaseHeaderContent(
                            page = page,
                            palette = palette,
                            sleeveSize = sleeveSize,
                            songs = songs,
                            onPlay = { onSongClick(songs, 0) },
                            onShuffle = { onShuffle(songs) },
                            onArtistClick = onArtistClick,
                            onToggleLibrary = onToggleLibrary,
                        )
                    }

                    // YouTube's own editorial blurb — an album only, per
                    // [DetailPage.description]. A playlist never carries one,
                    // and the section is skipped for it even on the rare
                    // response that does.
                    if (showAbout) {
                        item(key = "about") {
                            DetailAboutSection(
                                title = stringResource(Res.string.about_album),
                                text = page.description?.takeIf { it.isNotBlank() },
                                palette = palette,
                                horizontalPadding = ABOUT_GUTTER,
                            )
                        }
                    }

                    when (val state = page.songs) {
                        is UiState.Loading -> detailSkeleton(isArtist = false, iosActions = true)
                        is UiState.Error -> item(key = "error") {
                            MessageState(
                                message = state.message,
                                actionLabel = stringResource(Res.string.retry),
                                onAction = onRetry,
                            )
                        }
                        is UiState.Success -> {
                            // Every row on an album carries the same sleeve, which is
                            // already the largest thing on the page — Apple Music
                            // numbers those rows instead, and so does this.
                            val numbered = page.type == BrowseType.ALBUM
                            val isCurrentRow = playingRowMatcher(songs, currentSong)
                            // What a tap plays: the full running order, from the tapped row.
                            val downloadedTint = palette.accent.takeUnless { page.browseId.startsWith("local:") }
                            itemsIndexed(
                                items = songs,
                                key = { index, song -> "${index}_${song.videoId}" },
                            ) { position, song ->
                                val isCurrent = isCurrentRow(song)
                                SongRow(
                                    song = if (numbered) {
                                        song
                                    } else {
                                        song.copy(thumbnailUrl = song.thumbnailUrl ?: page.thumbnailUrl)
                                    },
                                    onClick = { onSongClick(songs, position) },
                                    onLongPress = { onSongLongPress(song) },
                                    onSwipeToQueue = { onSongSwipe(song) },
                                    rowBackground = Color.Transparent,
                                    // The track's place on the release, not its place in
                                    // what a filter — or a sort — left standing.
                                    trackNumber = originalTrackNumbers[song.videoId].takeIf { numbered },
                                    subtitleColor = palette.onBackgroundVariant,
                                    downloadedTint = downloadedTint,
                                    isCurrent = isCurrent,
                                    isPlaying = isCurrent && isPlaying,
                                    activeTint = palette.accent,
                                    searchPlayingStyle = true,
                                )
                                if (position < songs.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(
                                            start = if (numbered) NUMBERED_ROW_DIVIDER_INSET else ROW_DIVIDER_INSET,
                                        ),
                                        thickness = 0.5.dp,
                                        color = palette.divider,
                                    )
                                }
                            }

                            // Tracks YouTube offers to round the playlist out, never folded
                            // into the list above — see [DetailPage.suggestedSongs].
                            if (suggested.isNotEmpty()) {
                                item(key = "suggested-heading") {
                                    DetailSectionHeading(stringResource(Res.string.suggested), palette)
                                }
                                val isSuggestedCurrent = playingRowMatcher(suggested, currentSong)
                                itemsIndexed(
                                    suggested,
                                    key = { _, song -> "suggested-${song.videoId}" },
                                ) { index, song ->
                                    SuggestedDetailRow(
                                        song = song,
                                        palette = palette,
                                        onClick = { onSongClick(suggested, index) },
                                        onLongPress = { onSongLongPress(song) },
                                        isCurrent = isSuggestedCurrent(song),
                                        isPlaying = isSuggestedCurrent(song) && isPlaying,
                                    )
                                    if (index < suggested.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = ROW_DIVIDER_INSET),
                                            thickness = 0.5.dp,
                                            color = palette.divider,
                                        )
                                    }
                                }
                            }

                            items(page.sections) { shelf ->
                                val canShowAll = shelf.items.size > ARTIST_ROW_MAX_ITEMS
                                val displayItems = remember(shelf.items) {
                                    if (canShowAll) shelf.items.take(ARTIST_ROW_MAX_ITEMS) else shelf.items
                                }
                                Column(Modifier.padding(top = 22.dp)) {
                                    DetailSectionHeading(
                                        title = shelf.title,
                                        palette = palette,
                                        onShowAll = if (canShowAll) { { onActiveShelfChange(shelf) } } else null,
                                        horizontalPadding = ARTIST_CONTENT_GUTTER,
                                    )
                                    val carouselState = rememberLazyListState()
                                    LazyRow(
                                        state = carouselState,
                                        contentPadding = PaddingValues(horizontal = ARTIST_CONTENT_GUTTER),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        flingBehavior = rememberSnapFlingBehavior(lazyListState = carouselState),
                                    ) {
                                        items(displayItems) { item ->
                                            DetailSectionCard(
                                                item = item,
                                                palette = palette,
                                                onClick = { onSectionItemClick(item) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            DetailShelfGridPage(
                shelf = targetShelf,
                palette = palette,
                onItemClick = onSectionItemClick,
                contentPadding = contentPadding,
            )
        }
    }
}

// ---- Headers --------------------------------------------------------------

/**
 * Everything on an artist page that is colour rather than words: the photo,
 * with its foot dissolved into the solid [ArtworkPalette.wash] the page is
 * painted in.
 *
 * A layer of its own so the list can be scrolled over it rather than carry it.
 * It follows the scroll instead of being scrolled: the list owns the gesture
 * and reserves the room, and the picture is offset to follow whatever the list
 * did with item zero. Read in a placement block, so a scroll moves it without
 * recomposing anything.
 *
 * No blurred copy under the foot here: the gradient scrim below does the
 * merge on its own, and nothing about the join changes as the page moves.
 */
@Composable
private fun ArtistHeroBackground(
    page: DetailPage,
    palette: ArtworkPalette,
    artHeight: Dp,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val artHeightPx = with(LocalDensity.current) { artHeight.toPx() }
    Box(modifier.clipToBounds()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(artHeight)
                .offset { IntOffset(0, listState.artistHeaderTop(artHeightPx).roundToInt()) },
        ) {
            AsyncImage(
                model = page.thumbnailUrl.artworkAt(HEADER_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.elevated),
            )

            // Ends on the page colour at full strength, so there is no edge
            // left where the artwork stops. Eased rather than run straight: a
            // gradient that changes slope at a stop shows a line at that stop,
            // however close the colours either side of it are.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            0.65f to palette.wash.copy(alpha = 0.30f),
                            0.82f to palette.wash.copy(alpha = 0.72f),
                            0.94f to palette.wash.copy(alpha = 0.95f),
                            1.00f to palette.wash,
                        ),
                    ),
            )
        }
    }
}

/**
 * Where the top of the artwork currently is.
 *
 * The list is the one being scrolled; the background only has to agree with it.
 * While the header is item zero and on screen, how far it has been scrolled off
 * the top is exactly the offset the picture behind it needs. Once it isn't,
 * there is nothing to agree with, and the picture parks two artwork-heights up
 * — far enough that no part of it comes back down.
 */
private fun LazyListState.artistHeaderTop(artHeightPx: Float): Float =
    if (firstVisibleItemIndex == 0) -firstVisibleItemScrollOffset.toFloat() else -artHeightPx * 2f

/**
 * An artist: their name across the foot of the photo [ArtistHeroBackground]
 * is drawing behind this.
 *
 * The photograph itself is not here — it is pinned behind the list while this
 * scrolls over it. What this item holds in its place is a spacer of exactly
 * the picture's height, which is what keeps the two in step: the list
 * reserves the room, the background fills it.
 *
 * The shared screen draws a title logo here when Apple's lookup has one;
 * that lookup is Android-only, so on iOS the name always stands — the same
 * text the shared screen falls back to while a logo is still loading.
 */
@Composable
private fun ArtistNameHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    artHeight: Dp,
) {
    Box(Modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().height(artHeight + HEADER_DROP - ARTIST_HEADER_LIFT))
        Text(
            text = page.title,
            style = MaterialTheme.typography.displayLarge,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Bottom is half the top inset — the action row sits closer
                // under the name than the name sits under the artwork.
                .padding(start = HEADER_GUTTER, end = HEADER_GUTTER, top = 14.dp, bottom = 7.dp),
        )
    }
}

/**
 * Shuffle / Info • Play • Star — the artist page's action row, as the
 * reference lays it out: a large Play circle with a small glass circle
 * either side. The Play circle wears the artwork's accent, as the
 * reference's does; the side circles tint their glyphs with it too.
 *
 * The star is the page's existing subscribe toggle. Where the page offers
 * none (a guest) it stays, greyed out and untappable, so Play keeps the
 * middle. Info is the About section's way in — see [IosArtistDetailScreen].
 */
@Composable
private fun ArtistActionRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    /** Null where the page has no About section: Shuffle takes this slot instead. */
    onInfo: (() -> Unit)?,
    /** The artist header's subscribe state, or null where it isn't offered. */
    subscriptionSaved: Boolean?,
    onToggleSubscription: (() -> Unit)?,
    /** The artwork's accent for the Play circle; null leaves it white. */
    playColor: Color?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HEADER_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(ARTIST_ACTION_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onInfo != null) {
            DetailCircleButton(
                icon = Icons.Rounded.Info,
                contentDescription = stringResource(Res.string.about_artist),
                onClick = onInfo,
                iconTint = playColor ?: MaterialTheme.colorScheme.onSurface,
                size = ARTIST_SIDE_BUTTON,
            )
        } else {
            DetailCircleButton(
                icon = LayaIcons.Shuffle,
                contentDescription = stringResource(Res.string.shuffle),
                onClick = onShuffle,
                haptic = Haptic.Resume,
                iconTint = playColor ?: MaterialTheme.colorScheme.onSurface,
                size = ARTIST_SIDE_BUTTON,
            )
        }

        DetailPlayCircle(
            onClick = onPlay,
            size = ARTIST_PLAY_BUTTON,
            iconScale = ARTIST_PLAY_ICON_SCALE,
            containerColor = playColor ?: Color.White,
        )

        if (subscriptionSaved != null) {
            DetailCircleButton(
                icon = if (subscriptionSaved) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(
                    if (subscriptionSaved) Res.string.unsubscribe else Res.string.subscribe,
                ),
                onClick = { onToggleSubscription?.invoke() },
                haptic = if (subscriptionSaved) Haptic.ToggleOff else Haptic.ToggleOn,
                iconTint = playColor ?: MaterialTheme.colorScheme.onSurface,
                size = ARTIST_SIDE_BUTTON,
            )
        } else {
            DetailCircleButton(
                icon = Icons.Rounded.StarBorder,
                contentDescription = stringResource(Res.string.subscribe),
                onClick = {},
                iconTint = playColor ?: MaterialTheme.colorScheme.onSurface,
                size = ARTIST_SIDE_BUTTON,
                enabled = false,
            )
        }
    }
    Spacer(Modifier.height(22.dp))
}

/**
 * An album or playlist, laid out as Apple Music does: the sleeve framed in the
 * middle of the page, the title, credit and meta under it, then Play and
 * Shuffle pills with Add to Library across one row.
 *
 * One flat page colour behind all of it — the sleeve is a picture *on* the
 * page, not the page's top edge, so there is nothing to blend into and no
 * layer drawn behind the list.
 */
@Composable
private fun ReleaseHeaderContent(
    page: DetailPage,
    palette: ArtworkPalette,
    sleeveSize: Dp,
    songs: List<Song>,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onArtistClick: (String, String) -> Unit,
    onToggleLibrary: (() -> Unit)?,
) {
    val (credit, meta) = page.detailHeaderLines(songs.size, songs.detailPlaytime())
    // Every row on a release carries the same credit — so the first one speaks
    // for the whole page, the same source the rows' own long-press "Open
    // artist" already reads from.
    val artist = songs.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Clear of the floating bar, which the sleeve no longer runs under.
            .padding(top = topBarContentPadding(), bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(sleeveSize)
                .shadow(SLEEVE_SHADOW, SLEEVE_SHAPE)
                .background(palette.elevated)
                .thumbnailBorder(SLEEVE_SHAPE),
        ) {
            // A cover that isn't there, or wouldn't load — a playlist with
            // nothing on it yet, files with no picture — gets a placeholder
            // sleeve rather than an empty square. Not shown while a real one
            // is still on its way, so a loading cover doesn't flash a glyph
            // first.
            var artFailed by remember(page.thumbnailUrl) { mutableStateOf(false) }
            if (page.thumbnailUrl == null || artFailed) {
                CoverPlaceholder(
                    icon = page.detailPlaceholderIcon(),
                    base = palette.elevated,
                    tint = palette.onBackgroundVariant,
                    modifier = Modifier.matchParentSize(),
                )
            }
            AsyncImage(
                model = page.thumbnailUrl.artworkAt(HEADER_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { artFailed = it is AsyncImagePainter.State.Error },
                modifier = Modifier.matchParentSize(),
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = HEADER_GUTTER),
        )
        if (credit.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = credit,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 19.sp,
                ),
                color = palette.onBackgroundVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = HEADER_GUTTER)
                    .let { m ->
                        val id = artist?.artistId
                        if (id == null) {
                            m
                        } else {
                            m.clip(RoundedCornerShape(6.dp))
                                .clickable { onArtistClick(id, artist.artist) }
                        }
                    },
            )
        }
        if (meta.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onBackgroundVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = HEADER_GUTTER),
            )
        }

        if (songs.isNotEmpty()) {
            // Only where YouTube said the release can be saved and the caller
            // is willing to take the write — see [onToggleLibrary].
            val library = page.library?.takeIf { onToggleLibrary != null }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .widthIn(max = RELEASE_ACTIONS_MAX_WIDTH)
                    .fillMaxWidth()
                    .padding(horizontal = HEADER_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(RELEASE_ACTION_GAP),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page.browseId.startsWith("local:")) {
                    // Already on this device — a folder, a download, a local
                    // playlist — so there is no library to add it to, and a
                    // greyed-out plus would only promise one. Apple Music's
                    // own pair for that case: Play and Shuffle, side by side.
                    DetailActionPill(
                        icon = LayaIcons.Play,
                        label = stringResource(Res.string.play),
                        onClick = onPlay,
                        filled = true,
                        size = RELEASE_SIDE_BUTTON,
                        modifier = Modifier.weight(1f),
                    )
                    DetailActionPill(
                        icon = LayaIcons.Shuffle,
                        label = stringResource(Res.string.shuffle),
                        onClick = onShuffle,
                        filled = false,
                        size = RELEASE_SIDE_BUTTON,
                        modifier = Modifier.weight(1f),
                    )
                    return@Row
                }
                DetailActionPill(
                    icon = LayaIcons.Play,
                    label = stringResource(Res.string.play),
                    onClick = onPlay,
                    filled = true,
                    size = RELEASE_SIDE_BUTTON,
                    horizontalPadding = 16.dp,
                    modifier = Modifier.weight(1f),
                )
                DetailActionPill(
                    icon = LayaIcons.Shuffle,
                    label = stringResource(Res.string.shuffle),
                    onClick = onShuffle,
                    filled = false,
                    size = RELEASE_SIDE_BUTTON,
                    horizontalPadding = 16.dp,
                    modifier = Modifier.weight(1f),
                )
                if (library != null) {
                    DetailCircleButton(
                        // A tick, not a filled-in plus: the pair reads as
                        // "not yet / done", which is what the state is.
                        icon = if (library.saved) LayaIcons.Check else LayaIcons.Plus,
                        contentDescription = if (library.saved) {
                            stringResource(Res.string.remove_from_library)
                        } else {
                            stringResource(Res.string.add_to_library)
                        },
                        onClick = { onToggleLibrary?.invoke() },
                        haptic = if (library.saved) Haptic.ToggleOff else Haptic.ToggleOn,
                        size = RELEASE_SIDE_BUTTON,
                    )
                } else {
                    // Shown but greyed out for a guest, rather than leaving a
                    // hole beside Play.
                    DetailCircleButton(
                        icon = LayaIcons.Plus,
                        contentDescription = stringResource(Res.string.add_to_library),
                        onClick = {},
                        size = RELEASE_SIDE_BUTTON,
                        enabled = false,
                    )
                }
            }
        }
    }
}

// ---- Controls -------------------------------------------------------------

/**
 * A labelled pill in the release page's action row. [filled] is Play: white
 * with black content, so the primary action survives every palette, filling
 * whatever width the row leaves it. Otherwise it wears the light veil and glass
 * rim of the circles beside it — Shuffle, on a page with no Add to sit opposite.
 *
 * One prominent button per view (`buttons.md › Style`): Play is the filled
 * one; Shuffle is its quieter partner, never a second filled pill.
 */
@Composable
private fun DetailActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    horizontalPadding: Dp = 24.dp,
) {
    // Resume rather than a flat tap: both start a queue, and the rising pair
    // says so.
    val haptics = rememberHaptics()
    val content = if (filled) Color.Black else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .height(size)
            .clip(CircleShape)
            .then(
                if (filled) {
                    Modifier.background(Color.White)
                } else {
                    Modifier
                        .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), CircleShape)
                        .liquidGlassRim(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), CircleShape)
                },
            )
            .clickable {
                haptics.play(Haptic.Resume)
                onClick()
            }
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = content,
            maxLines = 1,
        )
    }
}

/**
 * The artist page's Play: a filled circle with the triangle punched out of it,
 * so the page shows through, as Apple's does.
 */
@Composable
private fun DetailPlayCircle(
    onClick: () -> Unit,
    size: Dp,
    iconScale: Float,
    containerColor: Color,
) {
    val haptics = rememberHaptics()
    val description = stringResource(Res.string.play)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable {
                haptics.play(Haptic.Resume)
                onClick()
            }
            // Offscreen so the clear below cuts the circle drawn under it,
            // not whatever the page has behind.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawCircle(containerColor)
                val box = this.size.minDimension * iconScale
                val unit = box / 24f
                val origin = Offset((this.size.width - box) / 2f, (this.size.height - box) / 2f)
                val triangle = Path().apply {
                    moveTo(origin.x + 6.8f * unit, origin.y + 4.8f * unit)
                    lineTo(origin.x + 19.2f * unit, origin.y + 12f * unit)
                    lineTo(origin.x + 6.8f * unit, origin.y + 19.2f * unit)
                    close()
                }
                drawPath(triangle, Color.Black, blendMode = BlendMode.Clear)
                // The same round-joined pen the icon is drawn with.
                drawPath(
                    triangle,
                    Color.Black,
                    style = Stroke(
                        width = 2f * unit,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                    blendMode = BlendMode.Clear,
                )
            }
            .semantics { contentDescription = description },
    )
}

/**
 * Small circular icon-only button — Shuffle and its partner either side of
 * Play, on both the release and the artist page. A light veil with a hairline
 * edge, Apple's look for these, rather than the dark glass.
 */
@Composable
private fun DetailCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    haptic: Haptic = Haptic.Tap,
    size: Dp = 50.dp,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    /**
     * False greys the button out and stops it taking taps, for an action the
     * page offers but this user can't take — a guest's Add or Subscribe.
     * Dimmed rather than dropped, so the row keeps its shape.
     */
    enabled: Boolean = true,
) {
    val haptics = rememberHaptics()
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else DISABLED_ACTION_ALPHA)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), CircleShape)
            // The glass rim the floating bars wear, with Liquid Glass on. Rim
            // only: over the page's flat tint a blurred fill would look the same.
            .liquidGlassRim(CircleShape)
            .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), CircleShape)
            .clickable(enabled = enabled) {
                haptics.play(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size * 0.44f),
        )
    }
}

// ---- Latest release -------------------------------------------------------

/**
 * The newest release on an artist's shelves — an album, or a single or EP that
 * came out after it. Playlists, videos and related artists share these shelves
 * and are skipped: only an `MPRE…` browse id is a release.
 *
 * Newest by the year in the card's subtitle, which is all a shelf item says
 * about when. Ties and releases with no year keep YouTube's own order, which
 * lists albums first.
 */
private fun List<HomeShelf>.latestRelease(): ShelfItem? =
    asSequence()
        .flatMap { it.items.asSequence() }
        .filter { it.browseId?.startsWith("MPRE") == true }
        .withIndex()
        .maxWithOrNull(
            compareBy<IndexedValue<ShelfItem>> { it.value.releaseYear() ?: 0 }
                .thenByDescending { it.index },
        )?.value

private val RELEASE_YEAR = Regex("""\b(19|20)\d{2}\b""")

private fun ShelfItem.releaseYear(): Int? =
    RELEASE_YEAR.find(subtitle)?.value?.toIntOrNull()

/** "Recent Single" and "Recent EP" where the card says so, otherwise "Recent Album". */
private fun ShelfItem.recentLabel(): StringResource {
    val kind = subtitle.lowercase()
    return when {
        kind.contains("single") -> Res.string.recent_single
        Regex("""\bep\b""").containsMatchIn(kind) -> Res.string.recent_ep
        else -> Res.string.recent_album
    }
}

/**
 * The artist page's latest-release card: sleeve, what it is and when, and its
 * title, in a rounded glass panel the width of the page. Tapping it opens
 * the release; the trailing button saves it to the library where the
 * release's state has been read and the user is signed in.
 */
@Composable
private fun LatestReleaseCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    /** Whether the album is in the library; null while that is still being read. */
    saved: Boolean?,
    /** Null hides the button. */
    onToggleSaved: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(28.dp)
    val coverShape = RoundedCornerShape(12.dp)
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ARTIST_CONTENT_GUTTER)
            .padding(bottom = 22.dp)
            // A light veil rather than the dark glass: Apple's containers read
            // slightly white against the page, and a dark panel reads as a hole.
            .clip(shape)
            .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), shape)
            .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), shape)
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(88.dp)
                .clip(coverShape)
                .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_COVER_EDGE_ALPHA), coverShape)
                .background(palette.elevated),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(item.recentLabel()),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
            )
        }
        if (onToggleSaved != null && saved != null) {
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), CircleShape)
                    .clickable {
                        haptics.play(if (saved) Haptic.ToggleOff else Haptic.ToggleOn)
                        onToggleSaved()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = stringResource(
                        if (saved) Res.string.remove_from_library else Res.string.add_to_library,
                    ),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

// ---- Rows -----------------------------------------------------------------

/**
 * The Top Songs heading. Shuffle lives here when the info button occupies
 * the action row's left slot — see [IosArtistDetailScreen] — so Shuffle
 * stays one tap away on every artist page.
 */
@Composable
private fun TopSongsHeading(
    showShuffle: Boolean,
    onShuffle: () -> Unit,
    palette: ArtworkPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ARTIST_CONTENT_GUTTER,
                end = ARTIST_CONTENT_GUTTER,
                top = 10.dp,
                bottom = 8.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.top_songs),
            style = MaterialTheme.typography.titleLarge,
            color = palette.onBackground,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (showShuffle) {
            Text(
                text = stringResource(Res.string.shuffle),
                style = MaterialTheme.typography.titleSmall,
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onShuffle)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

/**
 * One Top Songs row, as the reference draws it: artwork, title, the album
 * it is from, and a horizontal "..." that opens the song menu. The year
 * the reference shows beside the album is not in the data — a track
 * carries its album's name but no release year — so the subtitle is the
 * album name, falling back to the artist where a track names none.
 */
@Composable
private fun TopSongRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(horizontal = ARTIST_CONTENT_GUTTER, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .thumbnailBorder(RoundedCornerShape(7.dp))
                    .background(palette.elevated),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = if (isCurrent) palette.accent else palette.onBackground,
            )
            Text(
                text = song.albumName?.takeIf { it.isNotBlank() } ?: song.artist,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DownloadedBadge(song.videoId, palette.accent)
        IconButton(onClick = onLongPress, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(Res.string.more),
                tint = palette.onBackgroundVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * A row under "Suggested" — a track YouTube offers to round the playlist
 * out but that was never added. Tapping plays it from the suggested list;
 * the "..." opens the song menu, as a long-press does. There is no "+"
 * button: adding a suggested track is not wired on iOS (the shared
 * screen's callback is a no-op there), and a button that does nothing
 * would only promise one.
 */
@Composable
private fun SuggestedDetailRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(horizontal = DETAIL_GUTTER, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .thumbnailBorder(RoundedCornerShape(8.dp))
                    .background(palette.elevated),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = if (isCurrent) palette.accent else palette.onBackground,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DownloadedBadge(song.videoId, palette.accent)
        IconButton(onClick = onLongPress, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(Res.string.more),
                tint = palette.onBackgroundVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ---- Sections -------------------------------------------------------------

@Composable
private fun DetailSectionHeading(
    title: String,
    palette: ArtworkPalette,
    onShowAll: (() -> Unit)? = null,
    horizontalPadding: Dp = DETAIL_GUTTER,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 10.dp,
                bottom = 8.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.onBackground,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onShowAll != null) {
            Text(
                text = stringResource(Res.string.show_all),
                style = MaterialTheme.typography.titleSmall,
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onShowAll)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun DetailSectionCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(SHELF_CARD_WIDTH),
) {
    Column(
        modifier = modifier
            .longPressMenuClickable(onClick = onClick, onLongClick = null),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .thumbnailBorder(RoundedCornerShape(10.dp))
                .background(palette.elevated),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onBackgroundVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A shelf's full grid, opened from its "Show all" — the same cards in
 * columns, under the shelf's own title, on the page colour. The shell's
 * back button is the way out, as it is for every pushed page.
 */
@Composable
private fun DetailShelfGridPage(
    shelf: HomeShelf,
    palette: ArtworkPalette,
    onItemClick: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    BoxWithConstraints(modifier.fillMaxSize().background(palette.background)) {
        val grid = libraryGrid(maxWidth - DETAIL_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(grid.columns),
            state = gridState,
            contentPadding = PaddingValues(
                top = topBarContentPadding(),
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = DETAIL_GUTTER),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = shelf.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            items(shelf.items, key = { it.browseId ?: it.title }) { item ->
                DetailSectionCard(
                    item = item,
                    palette = palette,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ---- About ----------------------------------------------------------------

/**
 * YouTube's own editorial note for a release or an artist, collapsed to a
 * few lines with a tap to read the rest — the same "About" block Apple
 * Music and YouTube Music itself show under the header.
 *
 * Whether there's anything to expand is only knowable once the text has
 * been laid out at the collapsed line count, so the "More" toggle is held
 * back until that measurement says the clipped text actually lost
 * something — otherwise a two-line bio would show a toggle with nothing
 * behind it to reveal.
 */
@Composable
private fun DetailAboutSection(
    title: String,
    text: String?,
    palette: ArtworkPalette,
    horizontalPadding: Dp = ABOUT_GUTTER,
    /** Drawn under the text. */
    stats: (@Composable () -> Unit)? = null,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var clipped by remember(text) { mutableStateOf(false) }
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 2.dp,
                bottom = 6.dp,
            ),
        )
        if (text != null) Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = palette.onBackgroundVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result -> if (!expanded) clipped = result.hasVisualOverflow },
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(horizontal = horizontalPadding)
                .let { m -> if (clipped || expanded) m.clickable { expanded = !expanded } else m },
        )
        if (clipped || expanded) {
            Text(
                text = stringResource(if (expanded) Res.string.less else Res.string.more),
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                modifier = Modifier
                    .padding(horizontal = horizontalPadding, vertical = 4.dp)
                    .clickable { expanded = !expanded },
            )
        }
        if (stats != null) {
            Spacer(Modifier.height(if (text != null) 12.dp else 4.dp))
            stats()
        }
    }
}

/** "1.2M subscribers" and "3.4M monthly listeners", off the artist header. */
@Composable
private fun ArtistStatsRow(
    subscriberCountText: String?,
    monthlyListenerCount: String?,
    palette: ArtworkPalette,
) {
    // Stacked and left-aligned with the text under it, since this now sits in
    // the About section rather than across the header.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        // YouTube's own count text already reads "1.2M subscribers" in full,
        // so only the number is kept and the label re-said in the app's own
        // words — the one way to fit both stats on one line on a narrow
        // screen without either wrapping into two.
        subscriberCountText?.let {
            DetailStatChip(
                icon = Icons.Rounded.Person,
                text = stringResource(Res.string.subscribers, it.substringBefore(' ')),
                palette = palette,
            )
        }
        monthlyListenerCount?.let {
            DetailStatChip(
                icon = Icons.Rounded.GraphicEq,
                text = stringResource(Res.string.monthly_listeners, it.substringBefore(' ')),
                palette = palette,
            )
        }
    }
}

@Composable
private fun DetailStatChip(icon: ImageVector, text: String, palette: ArtworkPalette) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .lightweightLiquidGlass(
                shape = CircleShape,
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onBackgroundVariant,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = palette.onBackgroundVariant,
        )
    }
}

// ---- Page data ------------------------------------------------------------

/**
 * Splits the one subtitle a browse row hands over — "Album • Travis Scott •
 * 2023", or sometimes just "Travis Scott" — into the credit line and the
 * metadata line the header shows separately.
 *
 * Everything is optional, because every caller supplies a different amount of
 * it: the player knows an album's artist but not its year, search knows both,
 * and a home card frequently knows neither.
 */
@Composable
private fun DetailPage.detailHeaderLines(trackCount: Int, playtime: String? = null): Pair<String, String> {
    val parts = subtitle.split("•", "·").map { it.trim() }.filter { it.isNotEmpty() }
    val year = parts.lastOrNull { it.length == 4 && it.all(Char::isDigit) }
    val kind = parts.firstOrNull { it.lowercase() in KIND_WORDS }
    val credit = parts.filter { it != year && it != kind }.joinToString(", ")
    // Title case, "Playlist · 2022 · 10 Tracks · 38 min" — except the
    // playtime, whose "min" and "1h 25m" are units, not words.
    val meta = listOfNotNull(
        (kind ?: type.localizedLabel())?.capitalizeWords(),
        year,
        trackCount.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.track_count_plural, it, it).capitalizeWords()
        },
        playtime,
    ).joinToString(" · ")
    return credit to meta
}

/** The glyph on a release page's placeholder sleeve: what kind of thing has no cover. */
private fun DetailPage.detailPlaceholderIcon(): ImageVector = when {
    type == BrowseType.ALBUM -> Icons.Rounded.Album
    type == BrowseType.PLAYLIST -> Icons.AutoMirrored.Rounded.QueueMusic
    else -> LayaIcons.MusicNote
}

/** "10 tracks" → "10 Tracks", "playlist" → "Playlist". */
private fun String.capitalizeWords(): String =
    split(' ').joinToString(" ") { word ->
        word.replaceFirstChar { it.titlecase() }
    }

/** Subtitle words that name what a page *is* rather than who made it. */
private val KIND_WORDS = setOf(
    "album", "single", "ep", "playlist", "artist", "podcast", "episode", "song", "video",
)

@Composable
private fun BrowseType.localizedLabel(): String? = when (this) {
    BrowseType.ALBUM -> stringResource(Res.string.album)
    BrowseType.PLAYLIST -> stringResource(Res.string.playlist)
    BrowseType.ARTIST -> stringResource(Res.string.artist)
    BrowseType.OTHER -> null
}

/**
 * How long the page plays for — "41 min", "1h 25m" — summed over the rows
 * on it, or null when none of them carry a duration. A playlist still filling
 * in counts up with it, so the figure is never ahead of the list it sits over.
 */
@Composable
private fun List<Song>.detailPlaytime(): String? {
    val minutes = sumOf { it.durationMillis() } / 60_000
    return when {
        minutes <= 0 -> null
        minutes < 60 -> stringResource(Res.string.minutes_short, minutes.toInt())
        else -> stringResource(Res.string.hours_minutes_short, (minutes / 60).toInt(), (minutes % 60).toInt())
    }
}
