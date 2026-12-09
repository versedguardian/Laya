// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicHome.kt
package com.music.laya.ios

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.laya.data.home.HomeDialRounds
import com.music.laya.data.model.HEADER_ART_PX
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.data.model.artworkAt
import com.music.laya.sharedui.resources.*
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.PlayingAccent
import com.music.laya.ui.components.PullToRefresh
import com.music.laya.ui.components.SearchPlayingBars
import com.music.laya.ui.components.ShelfRow
import com.music.laya.ui.components.SignInBanner
import com.music.laya.ui.components.contextClick
import com.music.laya.ui.components.feedMoreSkeleton
import com.music.laya.ui.components.feedSkeleton
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.components.recentlyPlayedSkeleton
import com.music.laya.ui.home.HomeCategoryChips
import com.music.laya.ui.home.HomeDialInputs
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.screens.ShelfCard
import com.music.laya.ui.screens.localizeCardSubtitle
import com.music.laya.ui.screens.localizeShelfSubtitle
import com.music.laya.ui.screens.localizeShelfTitle
import org.jetbrains.compose.resources.stringResource

/** Space between sections: the old feed's shelf spacing, kept. */
private val SECTION_SPACING = 28.dp

/**
 * Opacity of the hero caption's scrim band. At 0.90 over the lightest
 * artwork the white title still reads at 7:1 and the 72%-white artist list
 * at 5.3:1, while artwork text behind the caption drops to an illegible
 * dark-on-dark ghost (see VERIFICATION.md). The old gradient's 0.78 at the
 * very bottom, transparent at the top, left the title at 1.7:1 and the
 * artist list at 2.1:1 over the defect screenshot's light artwork.
 */
private const val HERO_SCRIM_ALPHA = 0.90f

/** Height of the fade above the solid caption band: the gradient runs out over this strip, so the band's top edge never reads as a hard line. */
private val SCRIM_FADE_HEIGHT = 40.dp

/**
 * The lead card's share of the row on iOS, measured from the reference
 * (277pt of a 440pt screen), with the same kind of ceiling the shared
 * width has so a wider screen never turns the card into a poster.
 */
private const val HERO_CARD_FRACTION_IOS = 0.63f
private val HERO_CARD_MAX_WIDTH_IOS = 280.dp

/** A lead card's proportions on iOS: 3:4 portrait, measured from the reference (277 x 369pt). */
private const val HERO_CARD_RATIO_IOS = 0.75f

/** A lead card's corner radius on iOS, measured from the reference. */
private val HERO_CARD_CORNER_IOS = 15.dp

/**
 * How wide a lead card should be in a row [available] wide — the iOS
 * answer to the shared heroCardWidth, whose 0.70 share and 0.92 ratio are
 * the shared (Android) card's shape.
 */
private fun heroCardWidthIos(available: Dp): Dp =
    minOf(available * HERO_CARD_FRACTION_IOS, HERO_CARD_MAX_WIDTH_IOS)

/** The inset every Home content edge sits at on iOS, measured from the reference (card and title edges at 20pt). */
private val HOME_GUTTER = 20.dp

/** Share of the row a shelf card takes on iOS, measured from the reference (180pt of a 440pt screen). */
private const val SHELF_CARD_FRACTION_IOS = 0.41f
private val SHELF_CARD_MAX_WIDTH_IOS = 180.dp

/** A shelf card's corner radius on iOS, measured from the reference. */
private val SHELF_CARD_CORNER_IOS = 7.dp

/**
 * How wide a shelf card should be in a row [available] wide — the iOS
 * answer to the shared fixed 150dp card size.
 */
private fun shelfCardWidthIos(available: Dp): Dp =
    minOf(available * SHELF_CARD_FRACTION_IOS, SHELF_CARD_MAX_WIDTH_IOS)

/** How far the list scrolls before the large title has fully collapsed. */
private val COLLAPSE_DISTANCE = 64.dp

/** The pinned title's height at rest and once collapsed. */
private val HEADER_REST_HEIGHT = 88.dp
private val HEADER_COLLAPSED_HEIGHT = 56.dp

/**
 * Room left at the title row's trailing edge for the account pill the app
 * shell draws over every tab (top-right, opens Settings). This screen draws
 * no avatar of its own; the shell's pill is the one in the reference layout.
 */
private val AVATAR_CLEARANCE = 72.dp

/**
 * Home in the platform's music-app shape: a large "Home" title that shrinks
 * to a small one as the feed scrolls, then one section per shelf from the
 * feed, in feed order.
 *
 * The sections are filled with this app's own feed data, never catalogue
 * copy: the first shelf (a "Mixed for you" shelf when the feed has one)
 * leads as large hero cards under "Top Picks for You", the history shelf as
 * "Recently Played", the first new-releases shelf as "New Releases for
 * You", and every further shelf under its own heading. A section is only
 * drawn when its shelf has content; a signed-out feed shows the sign-in
 * banner and whatever shelves the feed still carries.
 *
 * This replaces the shared [com.music.laya.ui.screens.HomeScreen] on iOS
 * only; Android and desktop keep using that screen. The data and callbacks
 * are the same ones the old call site passed: shelf tap opens the detail
 * page or plays the shelf's tracks from the tapped card, a long press
 * opens the track menu, and pull-to-refresh, load-more pagination and the
 * mood chips keep working.
 *
 * The mood chips stay on Home as a scrolling row under the title. The
 * dial pages the old screen rendered above the feed (the tile pager and
 * the artists page) do not fit this layout and are not drawn here; the
 * artists stay reachable from Library, and the chips — the part that
 * changes what the feed shows — are kept. The dial inputs' library and
 * history fields are therefore unused by this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IosAppleMusicHome(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    /** The tapped item and the recommendation shelf it came from. */
    onItemClick: (ShelfItem, String) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    signedIn: Boolean = true,
    onSignIn: (() -> Unit)? = null,
    /**
     * Holding a card rather than tapping it. Every card on the feed answers,
     * whichever kind it is: the caller reads the item the same way it does for
     * a tap, so a track card opens the track menu and a card that points at a
     * collection opens the album / playlist one.
     */
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    // Only Home has a continuation worth following.
    onLoadMore: (() -> Unit)? = null,
    loadingMore: Boolean = false,
    recentlyPlayedLoading: Boolean = false,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    /** Home's mood chips; null draws Home without them. */
    dials: HomeDialInputs? = null,
    /** A section heading's chevron opens the shelf's full grid, as Library's does. */
    onShowAll: ((HomeShelf) -> Unit)? = null,
) {
    val chip = dials?.selectedChip
    // A picked mood chip swaps the feed for that mood's, as the old screen did.
    val feed = if (chip != null) dials.chipShelves else state
    val density = LocalDensity.current
    // 0 at rest, 1 once the list has scrolled past the collapse distance.
    val collapse by remember(listState, density) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset /
                with(density) { COLLAPSE_DISTANCE.roundToPx() }.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
        }
    }

    PullToRefresh(
        refreshing = refreshing,
        onRefresh = {
            if (dials != null) HomeDialRounds.nextRound()
            onRefresh()
        },
        state = pullState,
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxSize()) {
            AppleMusicHomeHeader(collapse = collapse, refreshing = refreshing)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
            ) {
                if (!signedIn && onSignIn != null) {
                    item {
                        SignInBanner(onSignIn = onSignIn, modifier = Modifier.padding(bottom = 8.dp))
                    }
                }
                if (dials != null && dials.chips.isNotEmpty()) {
                    item(key = "mood-chips") {
                        HomeCategoryChips(
                            chips = listOf(stringResource(Res.string.home_chip_all)) +
                                dials.chips.map { it.title },
                            selected = dials.selectedChip?.let { dials.chips.indexOf(it) + 1 } ?: 0,
                            onSelect = {
                                dials.onSelectChip(if (it == 0) null else dials.chips[it - 1])
                            },
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                            // Stadium pills, as the reference chips are — the
                            // shared 12 dp corner reads as a rounded rectangle
                            // on a ~34 pt pill. Solid white when selected
                            // (measured 227,226,227 at 0.86 alpha; the
                            // reference is solid), mid-grey when not (white
                            // at 0.17 over black is the reference grey).
                            chipShape = RoundedCornerShape(percent = 50),
                            selectedFillAlpha = 1f,
                            unselectedFillAlpha = 0.17f,
                        )
                    }
                }
                when (val current = feed) {
                    is UiState.Loading -> {
                        if (recentlyPlayedLoading) {
                            recentlyPlayedSkeleton(listLayout = false)
                            // Recents owns the leading layout while its request is
                            // pending, so the feed behind it starts with ordinary
                            // shelf placeholders rather than another hero card.
                            feedSkeleton(firstIsHero = false)
                        } else {
                            feedSkeleton(firstIsHero = true)
                        }
                    }
                    is UiState.Error -> item {
                        MessageState(current.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                    }
                    is UiState.Success -> {
                        if (recentlyPlayedLoading) {
                            recentlyPlayedSkeleton(listLayout = false)
                        }
                        appleMusicHomeSections(
                            shelves = current.data,
                            chipSelected = chip != null,
                            onItemClick = onItemClick,
                            onItemLongPress = onItemLongPress,
                            onShowAll = onShowAll,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                        )
                        if (loadingMore) feedMoreSkeleton()
                    }
                }
            }
        }
    }

    if (onLoadMore != null && state is UiState.Success) {
        val loadMore by rememberUpdatedState(onLoadMore)
        // Re-checked on every layout change, rather than on the rising edge of
        // "the tail is in view". A page that appends only a shelf or two leaves
        // the list still near its end, so an edge-triggered effect would never
        // fire a second time: the feed dead-ended at the bottom with no
        // skeleton and no request in flight to explain it. Restarting on
        // [loadingMore] re-checks the moment a page settles, so the next one is
        // asked for while the tail is still on screen to show it loading.
        LaunchedEffect(listState, loadingMore) {
            snapshotFlow {
                val layout = listState.layoutInfo
                (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) to layout.totalItemsCount
            }.collect { (lastVisible, total) ->
                if (!loadingMore && total > 0 && lastVisible >= total - 3) loadMore()
            }
        }
    }
}

/**
 * The pinned title: large at rest, shrinking to a small title as the feed
 * scrolls, as a large title does on the platform. The account pill the
 * shell draws sits at the row's trailing edge, level with the title.
 * The spinner is the pull-to-refresh feedback — the shared refresh wrapper
 * draws no indicator of its own, and the old screen's wordmark indicator
 * went with its heading.
 */
@Composable
private fun AppleMusicHomeHeader(collapse: Float, refreshing: Boolean) {
    val large = MaterialTheme.typography.displayLarge
    val small = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp)
    // Opaque, like the platform's large-title header: the header is
    // pinned above the feed while the colour wash behind the pages
    // drifts, and with no background of its own the wash showed
    // through behind the title as a muddy bleed. The system background
    // is solid in either appearance, so the title always reads over
    // black in dark mode and white in light mode.
    Box(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .height(lerp(HEADER_REST_HEIGHT, HEADER_COLLAPSED_HEIGHT, collapse))
            .padding(start = HOME_GUTTER, end = AVATAR_CLEARANCE),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.home),
                style = large.copy(
                    fontSize = lerp(large.fontSize, small.fontSize, collapse),
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .semantics { heading() },
            )
            if (refreshing) {
                Spacer(Modifier.width(12.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The feed's shelves as sections, in feed order. The hero is the "Mixed
 * for you" shelf when the feed has one; otherwise the first shelf that is
 * neither history nor new releases, so a new-releases shelf is never
 * mislabelled as top picks. History and new releases get their own
 * sections; everything else keeps its own heading.
 */
private fun LazyListScope.appleMusicHomeSections(
    shelves: List<HomeShelf>,
    chipSelected: Boolean,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onShowAll: ((HomeShelf) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    if (shelves.isEmpty()) return
    val recentsIndex = shelves.indexOfFirst { isRecentsShelf(it.title) }
    val newReleasesIndex = shelves.indexOfFirst { isNewReleasesShelf(it.title) }
    val mixedIndex = shelves.indexOfFirst { isMixedForYouShelf(it.title) }
    val heroIndex = when {
        mixedIndex >= 0 -> mixedIndex
        else -> shelves.indices.firstOrNull { it != recentsIndex && it != newReleasesIndex }
            ?: shelves.indices.firstOrNull { it != recentsIndex }
            ?: -1
    }
    val openItem: (HomeShelf) -> (ShelfItem) -> Unit = { shelf ->
        { item -> onItemClick(item, shelf.title) }
    }
    if (heroIndex >= 0) {
        val shelf = shelves[heroIndex]
        item(key = "hero:" + shelf.title) {
            HeroSection(
                shelf = shelf,
                // A picked mood's feed leads with that mood's shelf, not with
                // top picks: it keeps its own heading.
                titleOverride = if (!chipSelected) stringResource(Res.string.top_picks_for_you) else null,
                onItemClick = openItem(shelf),
                onItemLongPress = onItemLongPress,
                currentSong = currentSong,
                isPlaying = isPlaying,
            )
        }
    }
    if (recentsIndex >= 0) {
        val shelf = shelves[recentsIndex]
        item(key = "recents:" + shelf.title) {
            CardSection(
                shelf = shelf,
                title = stringResource(Res.string.recently_played),
                onItemClick = openItem(shelf),
                onItemLongPress = onItemLongPress,
                onShowAll = onShowAll,
                currentSong = currentSong,
                isPlaying = isPlaying,
            )
        }
    }
    if (newReleasesIndex >= 0 && newReleasesIndex != heroIndex) {
        val shelf = shelves[newReleasesIndex]
        item(key = "new-releases:" + shelf.title) {
            CardSection(
                shelf = shelf,
                title = stringResource(Res.string.new_releases_for_you),
                onItemClick = openItem(shelf),
                onItemLongPress = onItemLongPress,
                onShowAll = onShowAll,
                currentSong = currentSong,
                isPlaying = isPlaying,
            )
        }
    }
    shelves.forEachIndexed { index, shelf ->
        if (index != recentsIndex && index != newReleasesIndex && index != heroIndex) {
            item(key = shelf.title + index) {
                CardSection(
                    shelf = shelf,
                    title = localizeShelfTitle(shelf.title),
                    onItemClick = openItem(shelf),
                    onItemLongPress = onItemLongPress,
                    onShowAll = onShowAll,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                )
            }
        }
    }
}

/** A section heading: a bold title, the shelf's subtitle under it, and a chevron to the full grid. */
@Composable
private fun AppleMusicSectionHeader(
    title: String,
    subtitle: String,
    onShowAll: (() -> Unit)?,
) {
    // The chevron sits right after the title, as in the reference — not
    // pinned to the trailing edge. The whole heading is the Show All
    // target, so the tap area is the full row rather than a 48dp button.
    Row(
        modifier = Modifier
            .padding(horizontal = HOME_GUTTER)
            .padding(top = 4.dp, bottom = 14.dp)
            .fillMaxWidth()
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
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    // Title 3, 20 pt bold — measured from the reference
                    // "Top Picks for You" / "Recently Played" headers. The
                    // shared headlineMedium slot (22 pt) is a Title 2 and
                    // belongs to larger headings, not section headers.
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .semantics { heading() },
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
            if (subtitle.isNotBlank()) {
                Text(
                    text = localizeShelfSubtitle(subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The lead shelf as large cards with the caption laid over a scrim, as the old hero did. */
@Composable
private fun HeroSection(
    shelf: HomeShelf,
    titleOverride: String?,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    Column(Modifier.padding(bottom = SECTION_SPACING)) {
        AppleMusicSectionHeader(
            title = titleOverride ?: localizeShelfTitle(shelf.title),
            subtitle = shelf.subtitle,
            // The hero row is the feed's lead and scrolls sideways; it needs
            // no chevron, as in the reference layout.
            onShowAll = null,
        )
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        // Measured rather than taken as a share of the parent, because the card
        // has a ceiling as well as a fraction — see [heroCardWidthIos]. A fixed
        // width is also the only one of the two the aspect ratio below can turn
        // into a height, so the card keeps its shape however it was arrived at.
        BoxWithConstraints {
            val cardWidth = heroCardWidthIos(maxWidth)
            ShelfRow(
                contentPadding = PaddingValues(horizontal = HOME_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shelf.items) { item ->
                    AppleMusicHeroCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        modifier = Modifier.width(cardWidth),
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                }
            }
        }
    }
}

/** A shelf as a sideways row of square cards with the title and subtitle under the artwork. */
@Composable
private fun CardSection(
    shelf: HomeShelf,
    title: String,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onShowAll: ((HomeShelf) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    Column(Modifier.padding(bottom = SECTION_SPACING)) {
        AppleMusicSectionHeader(
            title = title,
            subtitle = shelf.subtitle,
            onShowAll = onShowAll?.let { showAll -> { showAll(shelf) } },
        )
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        // Measured rather than fixed, because the card has a ceiling as well
        // as a fraction — the same shape as the hero width above, so the row
        // keeps its rhythm however wide the screen is.
        BoxWithConstraints {
            val shelfCardWidth = shelfCardWidthIos(maxWidth)
            ShelfRow(
                contentPadding = PaddingValues(horizontal = HOME_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shelf.items) { item ->
                    ShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        modifier = Modifier.width(shelfCardWidth),
                        artworkCorner = SHELF_CARD_CORNER_IOS,
                        titleFontSize = 16.sp,
                        subtitleFontSize = 14.sp,
                        showArtworkBorder = false,
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                }
            }
        }
    }
}

/** Big card: artwork with the caption laid over a scrim, as on Listen Now. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppleMusicHeroCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Box(
        modifier = modifier
            .aspectRatio(HERO_CARD_RATIO_IOS)
            .clip(RoundedCornerShape(HERO_CARD_CORNER_IOS))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(HEADER_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        // The caption sits on an opaque-enough scrim: a short fade above a
        // solid band, so no artwork text can show through behind the title
        // or the artist list. A gradient alone stays translucent where the
        // title sits — its top is transparent — which let artwork text read
        // through the caption. The fade runs out over 40dp, so the band's
        // top edge never reads as a hard line.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SCRIM_FADE_HEIGHT)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = HERO_SCRIM_ALPHA)),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = HERO_SCRIM_ALPHA))
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    // The reference station names are bold white; the
                    // theme's titleLarge is Semibold, so the weight is set
                    // here rather than in the slot.
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) PlayingAccent else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.subtitle.isNotBlank()) {
                    val displaySubtitle = localizeCardSubtitle(item.subtitle)
                    Text(
                        text = displaySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        // 0.85 rather than 0.72: the reference description
                        // reads near-white over the artwork, and the higher
                        // alpha lifts the artist list from 5.3:1 to ~7.5:1
                        // over the scrim band.
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun List<ShelfItem>.playingItemMatcher(song: Song?): (ShelfItem) -> Boolean {
    song ?: return { false }
    // The card that was played, when the shelf holds it, and only that one —
    // see [com.music.laya.data.model.playingRowMatcher], which rows use.
    if (any { it.videoId == song.videoId }) return { it.videoId == song.videoId }
    val byName = firstOrNull { it.videoId != null && it.title == song.title && it.subtitle == song.artist }
        ?: return { false }
    return { it == byName }
}

// The title sets mirror [localizeShelfTitle]'s, so a shelf is recognised
// whichever language the feed arrives in.

private fun isRecentsShelf(title: String): Boolean {
    val trimmed = title.trim()
    return trimmed.equals("Recents", ignoreCase = true) ||
        trimmed.equals("Recently played", ignoreCase = true) ||
        trimmed.equals("Gần đây", ignoreCase = true) ||
        trimmed.equals("最近", ignoreCase = true)
}

private fun isNewReleasesShelf(title: String): Boolean {
    val trimmed = title.trim()
    return trimmed.equals("New releases", ignoreCase = true) ||
        trimmed.equals("Bản phát hành mới", ignoreCase = true) ||
        trimmed.equals("最新リリース", ignoreCase = true) ||
        // The feed's supplement shelves for the same content.
        trimmed.equals("Albums & singles", ignoreCase = true) ||
        trimmed.equals("New albums & singles", ignoreCase = true)
}

private fun isMixedForYouShelf(title: String): Boolean {
    val trimmed = title.trim()
    return trimmed.equals("Mixed for you", ignoreCase = true) ||
        trimmed.equals("Dành riêng cho bạn", ignoreCase = true) ||
        trimmed.equals("ミックス", ignoreCase = true)
}
