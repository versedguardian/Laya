// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicRadio.kt
package com.music.laya.ios

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.laya.data.model.HEADER_ART_PX
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.KeyedMix
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.UiState
import com.music.laya.data.model.artworkAt
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.ic_logo
import com.music.laya.sharedui.resources.mixes_none
import com.music.laya.sharedui.resources.radio_hear_nonstop
import com.music.laya.sharedui.resources.radio_listen_now
import com.music.laya.sharedui.resources.radio_on_air_now
import com.music.laya.sharedui.resources.retry
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.PullToRefresh
import com.music.laya.ui.components.ShelfRow
import com.music.laya.ui.components.SignInBanner
import com.music.laya.ui.components.contextClick
import com.music.laya.ui.components.feedSkeleton
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.components.thumbnailBorder
import com.music.laya.ui.screens.groupMixes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Radio tab, laid out the way the reference music app lays out its
 * radio page: a large title, a sideways row of nonstop listening, a grid of
 * square station tiles, and one featured station under "On Air Now".
 *
 * Every section is filled from the app's own data — never from the
 * reference app's catalogue or stations:
 *
 * - "Hear Nonstop Music" is the signed-in listener's personalised mixes:
 *   the My Mixes, then each mood's mixes in the order the service first
 *   names the mood (a Supermix first, then the numbered ones), as sorted by
 *   [groupMixes].
 * - The station grid is the named mixes (the fixed-order signature mixes),
 *   one square tile each, three across.
 * - "On Air Now" is the featured station: the first named mix, or the first
 *   mix in the row when there is no named mix.
 *
 * Signed out there are no personalised mixes, so the page falls back the
 * way it always has: the mood stations fill it instead. The mood shelves'
 * items become the "Hear Nonstop Music" row, one tile per mood becomes the
 * grid, and the first station of the first mood is the featured one.
 *
 * This replaces the shared [com.music.laya.ui.screens.MixesScreen] on iOS
 * only. That screen stays untouched for the other platforms. Its station
 * tile and its section spacing are copied here rather than reused because
 * they are private to that file; see [RadioStationGrid] and
 * [RadioSectionHeader].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IosAppleMusicRadio(
    /** The large heading, drawn where Explore and Library draw theirs; null for none. */
    title: String?,
    state: UiState<List<KeyedMix>>,
    signedIn: Boolean,
    listState: LazyListState,
    onItemClick: (ShelfItem) -> Unit,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /** Holding a card: the playlist menu, as on Home. */
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    /**
     * Signed out, the page's stations instead: one shelf per mood of the
     * service's own curated playlists, laid out as the mixes are.
     */
    moodStations: UiState<List<HomeShelf>> = UiState.Loading,
) {
    val sections = remember(state) { (state as? UiState.Success)?.data?.let(::groupMixes) }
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
            if (title != null) {
                item(key = "title") {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        // Explore's exact spacing, so the heading stays put when
                        // switching between the tabs that carry one.
                        modifier = Modifier.padding(
                            start = RADIO_GUTTER,
                            end = RADIO_GUTTER,
                            top = 8.dp,
                            bottom = 14.dp,
                        ),
                    )
                }
            }
            // Every mix here is made from an account's listening. Signed out, the way in sits
            // over the same layout filled from the moods.
            if (!signedIn) {
                item(key = "sign-in") { SignInBanner(onSignIn = onSignIn) }
                when (moodStations) {
                    is UiState.Loading -> feedSkeleton()
                    // The banner is the page then; Explore says what went wrong with the moods.
                    is UiState.Error -> Unit
                    is UiState.Success -> {
                        val shelves = moodStations.data.filter { it.items.isNotEmpty() }
                        val heroItems = shelves.flatMap { it.items }
                        val gridItems = shelves.map { it.items.first().copy(title = it.title) }
                        if (heroItems.isNotEmpty()) {
                            item(key = "nonstop") {
                                RadioHeroRow(
                                    title = stringResource(Res.string.radio_hear_nonstop),
                                    items = heroItems,
                                    onItemClick = onItemClick,
                                    onItemLongPress = onItemLongPress,
                                )
                            }
                        }
                        if (gridItems.isNotEmpty()) {
                            item(key = "stations") {
                                RadioStationGrid(gridItems, onItemClick, onItemLongPress)
                            }
                        }
                        heroItems.firstOrNull()?.let { featured ->
                            item(key = "on-air") {
                                RadioOnAirNow(
                                    item = featured,
                                    onItemClick = onItemClick,
                                    onItemLongPress = onItemLongPress,
                                )
                            }
                        }
                    }
                }
                return@LazyColumn
            }
            when (state) {
                is UiState.Loading -> feedSkeleton()
                is UiState.Error -> item(key = "error") {
                    MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
                is UiState.Success -> {
                    if (sections == null || sections.isEmpty) {
                        item(key = "empty") { MessageState(stringResource(Res.string.mixes_none)) }
                    } else {
                        val heroItems = sections.yours + sections.moods.flatMap { it.items }
                        if (heroItems.isNotEmpty()) {
                            item(key = "nonstop") {
                                RadioHeroRow(
                                    title = stringResource(Res.string.radio_hear_nonstop),
                                    items = heroItems,
                                    onItemClick = onItemClick,
                                    onItemLongPress = onItemLongPress,
                                )
                            }
                        }
                        if (sections.stations.isNotEmpty()) {
                            item(key = "stations") {
                                RadioStationGrid(sections.stations, onItemClick, onItemLongPress)
                            }
                        }
                        val featured = sections.stations.firstOrNull() ?: heroItems.firstOrNull()
                        featured?.let {
                            item(key = "on-air") {
                                RadioOnAirNow(
                                    item = it,
                                    onItemClick = onItemClick,
                                    onItemLongPress = onItemLongPress,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A section heading in the shared style: the same type and spacing the
 * home feed, Explore and Library use, so headings line up across tabs.
 *
 * The shared `SectionHeader` cannot be reused here: it is internal to the
 * `ui.screens` package, and this file lives in `ios`. It carries no
 * subtitle and no "Show all" — no Radio section has either.
 */
@Composable
private fun RadioSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        // Bold, as every other iOS tab's section header is; the theme's
        // titleLarge is Semibold, so the weight is set here.
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .padding(horizontal = RADIO_GUTTER, vertical = 10.dp)
            .fillMaxWidth(),
    )
}

/**
 * "Hear Nonstop Music": the personalised mixes as landscape artwork cards
 * in a sideways row, each with its own title and a "Listen Now" caption
 * underneath — the reference page's hero row.
 *
 * The title is shown under the card because the source artwork does not
 * carry the station's name the way the reference page's branded artwork
 * does; without it, cards in the row could not be told apart. The caption
 * wording matches the reference page.
 */
@Composable
private fun RadioHeroRow(
    title: String,
    items: List<ShelfItem>,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
) {
    Column(Modifier.padding(bottom = SECTION_SPACING)) {
        RadioSectionHeader(title)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // The card width is a fraction of the space, so the row shows
            // two cards and a third peeking at every width, as the
            // reference page does.
            val cardWidth = maxWidth * RADIO_HERO_CARD_FRACTION
            ShelfRow(
                contentPadding = PaddingValues(horizontal = RADIO_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(HERO_SPACING),
            ) {
                items(items, key = { it.browseId ?: it.title }) { item ->
                    RadioHeroCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RadioHeroCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(HERO_CORNER)
    Column(
        modifier = modifier
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(HEADER_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(HERO_ASPECT)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )
        Text(
            text = stringResource(Res.string.radio_listen_now),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The named mixes as square tiles, three across (six on a wide screen), the
 * way the reference page opens its station grid.
 *
 * Copied from the shared screen's `StationGrid` / `StationTile`, which are
 * private to that file and cannot be reused from `ios`. Kept identical on
 * purpose: the blurred-artwork wash, the mark in the middle, and the name
 * along the foot are the station look both screens share.
 */
@Composable
private fun RadioStationGrid(
    items: List<ShelfItem>,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = RADIO_GUTTER)
            .padding(bottom = SECTION_SPACING),
    ) {
        val columns = if (maxWidth >= WIDE_GRID_WIDTH) 6 else 3
        Column(verticalArrangement = Arrangement.spacedBy(TILE_SPACING)) {
            items.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(TILE_SPACING)) {
                    row.forEach { item ->
                        RadioStationTile(
                            item = item,
                            onClick = { onItemClick(item) },
                            onLongPress = onItemLongPress?.let { { it(item) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Keeps a short last row's tiles the same size as the rest.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * One named mix, as a station: its artwork blurred down to colour alone, the
 * app mark in the middle, and its name along the foot.
 *
 * The blur is had twice over. The artwork is loaded tiny, so stretching it to
 * the tile already loses every edge — which is the whole effect on Android
 * below 12, where [blur] draws nothing. On 12 and up the blur on top smooths
 * the stretched pixels into a wash. It is scaled past the tile so the blur's
 * soft rim falls outside the clip.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RadioStationTile(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(TILE_CORNER)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(TILE_BLUR_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = TILE_BLUR_OVERSCAN
                    scaleY = TILE_BLUR_OVERSCAN
                }
                .blur(TILE_BLUR_RADIUS),
        )
        // A light veil, so a pale wash still carries the white mark and name.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = TILE_VEIL_ALPHA)),
        )
        // The mark is centred in the room the name leaves above it, not in the
        // whole tile, so it sits in the middle of what is actually empty.
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_logo),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .fillMaxWidth(TILE_LOGO_FRACTION)
                        .aspectRatio(LOGO_ASPECT),
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = 9.dp),
            )
        }
    }
}

/**
 * "On Air Now": the featured station as one large station tile, full
 * width — its artwork blurred down to colour alone, the app mark in the
 * middle — with its name and description underneath: the reference
 * page's featured slot, which is a branded identity card (a large glyph
 * with the station lockup), never a photograph.
 *
 * A tile, not a photo card, because the service's mix artwork is a bare
 * gradient with a baked-in wordmark: shown raw at full width, that
 * wordmark renders at display size and the card reads as an empty slab.
 * The code cannot tell that gradient apart from real cover art — both
 * arrive as a non-null thumbnail URL — so the card does not branch on
 * the artwork at all. It uses the station tile's own recipe, exactly as
 * the shared screen treats every station: the blur takes the baked-in
 * wordmark out of legibility, the mark gives the card its identity at
 * the reference glyph's scale, and with no artwork the same box renders
 * the semantic surface, the veil, and the mark. The proportions do not
 * change: full width at [ON_AIR_ASPECT], so a station with real
 * photographic artwork still fills the same slot, as its own colour wash.
 *
 * The heading names the slot; no live badge is drawn, because the data
 * carries no on-air state — the featured item is the first station (or the
 * first mix when there is no named station), and the same item also appears
 * in the grid or the row above, exactly as the reference page repeats its
 * featured station. Its subtitle is shown as the service reports it: the
 * shared subtitle localiser is internal to `ui.screens` and not visible
 * from `ios`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RadioOnAirNow(
    item: ShelfItem,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
) {
    val shape = RoundedCornerShape(FEATURE_CORNER)
    Column(Modifier.padding(bottom = SECTION_SPACING)) {
        RadioSectionHeader(stringResource(Res.string.radio_on_air_now))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = RADIO_GUTTER)
                .longPressMenuClickable(
                    onClick = { onItemClick(item) },
                    onLongClick = onItemLongPress?.let { { it(item) } },
                )
                .contextClick(onItemLongPress?.let { { it(item) } }),
        ) {
            // A station tile at featured size, not a photo card: the
            // artwork blurred to a wash, the mark in the middle — the
            // reference slot's own anatomy. The raw artwork stays out of
            // the card, so a gradient wordmark can never render at
            // display size here.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ON_AIR_ASPECT)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = item.thumbnailUrl.artworkAt(TILE_BLUR_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = TILE_BLUR_OVERSCAN
                            scaleY = TILE_BLUR_OVERSCAN
                        }
                        .blur(TILE_BLUR_RADIUS),
                )
                // A light veil, so a pale wash still carries the white mark.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = TILE_VEIL_ALPHA)),
                )
                // The mark, centred in the whole card: the reference
                // slot's glyph is 121 pt tall on a 372 pt card, and the
                // tile's fraction lands the mark at the same scale here.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_logo),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .fillMaxWidth(TILE_LOGO_FRACTION)
                            .aspectRatio(LOGO_ASPECT),
                    )
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * The page's side margin, as measured on the reference page: 20 pt on a
 * 440 pt page, where the shared `PAGE_GUTTER` is 16 dp. Radio-local on
 * purpose — the other tabs keep the shared gutter, and their references
 * are their own groups' to measure.
 */
private val RADIO_GUTTER = 20.dp

/** Space below each section, matching the shared screen's sections. */
private val SECTION_SPACING = 26.dp

private val TILE_SPACING = 12.dp
private val TILE_CORNER = 22.dp
private val WIDE_GRID_WIDTH = 600.dp

/** Small enough that stretching it to a tile leaves only colour. */
private const val TILE_BLUR_ART_PX = 48
private val TILE_BLUR_RADIUS = 24.dp

/** How far past the tile the blurred art is drawn, so its soft rim is clipped off. */
private const val TILE_BLUR_OVERSCAN = 1.5f
private const val TILE_VEIL_ALPHA = 0.18f

/** The mark's width against the tile's; the mark is taller than it is wide. */
private const val TILE_LOGO_FRACTION = 0.26f

/** ic_logo's viewport, 219.55 x 281.52 — see HomeTitle. */
private const val LOGO_ASPECT = 219.55f / 281.52f

/**
 * The reference cards are 180 pt wide on a 440 pt page — about
 * two-fifths of the width, with a third card peeking — so the width is
 * a fraction of the space, not a fixed size.
 */
private const val RADIO_HERO_CARD_FRACTION = 0.41f

/** The gap between hero cards, as measured on the reference page. */
private val HERO_SPACING = 12.dp
private val HERO_CORNER = 6.dp

/** Landscape hero card, 16:9 as measured on the reference page. */
private const val HERO_ASPECT = 16f / 9f

private val FEATURE_CORNER = 14.dp

/** The featured card, about the reference page's On Air Now proportions. */
private const val ON_AIR_ASPECT = 4f / 3f
