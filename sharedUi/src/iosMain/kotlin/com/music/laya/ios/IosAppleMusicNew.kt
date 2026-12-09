// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicNew.kt
package com.music.laya.ios

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.laya.data.innertube.InnertubeParser
import com.music.laya.data.model.HEADER_ART_PX
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.MoodGenre
import com.music.laya.data.model.MoodGenreSection
import com.music.laya.data.model.ROW_ART_PX
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.data.model.artworkAt
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.best_new_songs
import com.music.laya.sharedui.resources.listen_now
import com.music.laya.sharedui.resources.more
import com.music.laya.sharedui.resources.new_title
import com.music.laya.sharedui.resources.nonstop_format
import com.music.laya.sharedui.resources.nothing_to_explore
import com.music.laya.sharedui.resources.retry
import com.music.laya.ui.components.MessageState
import com.music.laya.ui.components.PlayingAccent
import com.music.laya.ui.components.PullToRefresh
import com.music.laya.ui.components.SearchPlayingBars
import com.music.laya.ui.components.ShelfRow
import com.music.laya.ui.components.contextClick
import com.music.laya.ui.components.feedSkeleton
import com.music.laya.ui.components.longPressMenuClickable
import com.music.laya.ui.icons.LayaIcons
import com.music.laya.ui.screens.MoodGenreSleeve
import com.music.laya.ui.screens.Shelf
import org.jetbrains.compose.resources.stringResource

/** The inset every New content edge sits at on iOS, measured from the reference (20 pt). The shared `PAGE_GUTTER` stays 16 dp; this file's edges use the iOS-local value. */
private val NEW_GUTTER = 20.dp

/**
 * The New tab on iOS: the featured release, the mood stations, the newest
 * songs, and the remaining explore sections, in that order — the feed order
 * of the reference screen, filled only with this app's own data.
 *
 * The shared `ExploreScreen` stays for the other platforms; this screen
 * replaces it on iOS only. It takes the same explore state and the same
 * mood-tap callback, plus the new-release shelves the home feed already
 * fetches, so no new repository call and no new source method exist behind
 * it. A section is drawn only when it has content; an empty feed shows the
 * shared empty state instead of a half-built page.
 *
 * The account avatar in the reference screen is not drawn here: the app
 * shell already draws it over every tab, top-right, and a second one would
 * sit on top of it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IosAppleMusicNewScreen(
    explore: UiState<List<MoodGenreSection>>,
    newReleases: UiState<List<HomeShelf>>,
    listState: LazyListState,
    onCategoryClick: (MoodGenre) -> Unit,
    onShelfItemClick: (ShelfItem) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onShowAll: (HomeShelf) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val content = remember(newReleases, explore) { newContent(newReleases, explore) }
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(Res.string.new_title),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    // Explore's exact spacing, so the heading stays put when
                    // switching between the tabs that carry one.
                    modifier = Modifier.padding(
                        start = NEW_GUTTER,
                        end = NEW_GUTTER,
                        top = 8.dp,
                        bottom = 14.dp,
                    ),
                )
            }
            when (explore) {
                UiState.Loading -> feedSkeleton()
                is UiState.Error -> item(key = "error") {
                    MessageState(explore.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
                is UiState.Success -> {
                    val hero = content.hero
                    if (hero != null) {
                        item(key = "hero") {
                            Column(Modifier.padding(bottom = NEW_SECTION_GAP)) {
                                NewHeroCard(
                                    hero = hero,
                                    onClick = {
                                        when (hero) {
                                            is NewHero.ShelfHero -> onShelfItemClick(hero.item)
                                            is NewHero.MoodHero -> onCategoryClick(hero.item)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (content.nonstop.isNotEmpty()) {
                        item(key = "nonstop") {
                            Column(Modifier.padding(bottom = NEW_SECTION_GAP)) {
                                NewSectionHeader(
                                    title = stringResource(
                                        Res.string.nonstop_format,
                                        content.nonstopTitle.orEmpty(),
                                    ),
                                )
                                NewMoodRow(items = content.nonstop, onCategoryClick = onCategoryClick)
                            }
                        }
                    }
                    if (content.songs.isNotEmpty()) {
                        item(key = "best-new-songs") {
                            Column(Modifier.padding(bottom = NEW_SECTION_GAP)) {
                                NewSectionHeader(
                                    title = stringResource(Res.string.best_new_songs),
                                    onClick = content.songsShelf?.let { shelf -> { onShowAll(shelf) } },
                                )
                                val songs = content.songs
                                val shown = songs.take(BEST_NEW_SONGS_ROWS)
                                shown.forEachIndexed { index, song ->
                                    NewSongRow(
                                        song = song,
                                        songs = songs,
                                        index = index,
                                        currentSong = currentSong,
                                        isPlaying = isPlaying,
                                        onSongClick = onSongClick,
                                        onSongLongPress = onSongLongPress,
                                    )
                                    if (index < shown.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = NEW_SONG_DIVIDER_INSET),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    content.sections.forEach { section ->
                        item(key = "section|${section.title}") {
                            Column(Modifier.padding(bottom = NEW_SECTION_GAP)) {
                                NewSectionHeader(title = section.title)
                                NewMoodRow(items = section.items, onCategoryClick = onCategoryClick)
                            }
                        }
                    }
                    content.otherShelves.forEach { shelf ->
                        item(key = "shelf|${shelf.title}") {
                            // The shared Shelf's defaults are the shared
                            // screens' measurements; the iOS values are
                            // passed here so these shelves match the Home
                            // tab's (patch 54).
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val cardWidth = minOf(maxWidth * 0.41f, 180.dp)
                                Shelf(
                                    shelf = shelf,
                                    // A song card plays on its own; a release card
                                    // opens its page, as the home feed does.
                                    onItemClick = { item ->
                                        item.toPlayableSong()?.let { onSongClick(listOf(it), 0) }
                                            ?: onShelfItemClick(item)
                                    },
                                    onItemLongPress = { item ->
                                        item.toPlayableSong()?.let(onSongLongPress)
                                    },
                                    cardWidth = cardWidth,
                                    artworkCorner = 7.dp,
                                    contentGutter = NEW_GUTTER,
                                    cardSpacing = 12.dp,
                                    titleFontSize = 16.sp,
                                    subtitleFontSize = 14.sp,
                                    showArtworkBorder = false,
                                    header = { NewSectionHeader(title = shelf.title) },
                                )
                            }
                        }
                    }
                    if (hero == null && content.nonstop.isEmpty() && content.songs.isEmpty() &&
                        content.sections.isEmpty() && content.otherShelves.isEmpty()
                    ) {
                        item(key = "empty") {
                            MessageState(stringResource(Res.string.nothing_to_explore))
                        }
                    }
                }
            }
        }
    }
}

/** The featured item: a release from the new-release shelves, else a mood. */
private sealed interface NewHero {
    /** [description] is the shelf's strapline; blank when the shelf has none. */
    data class ShelfHero(val item: ShelfItem, val eyebrow: String, val description: String) : NewHero
    data class MoodHero(val item: MoodGenre, val eyebrow: String) : NewHero

    fun eyebrow(): String = when (this) {
        is ShelfHero -> eyebrow
        is MoodHero -> eyebrow
    }

    fun title(): String = when (this) {
        is ShelfHero -> item.title
        is MoodHero -> item.title
    }

    fun subtitle(): String = when (this) {
        is ShelfHero -> item.subtitle
        // A mood carries no subtitle of its own; the eyebrow already names
        // the section it came from, so nothing is invented here.
        is MoodHero -> ""
    }

    fun description(): String = when (this) {
        is ShelfHero -> description
        is MoodHero -> ""
    }

    fun thumbnailUrl(): String? = when (this) {
        is ShelfHero -> item.thumbnailUrl
        is MoodHero -> item.thumbnailUrl
    }
}

/** Everything the feed derives from the two states, computed once per load. */
private class NewContent(
    val hero: NewHero?,
    val nonstop: List<MoodGenre>,
    val nonstopTitle: String?,
    val songsShelf: HomeShelf?,
    val songs: List<Song>,
    val sections: List<MoodGenreSection>,
    val otherShelves: List<HomeShelf>,
)

/**
 * Hero first: the first browsable release on the new-release shelves; a
 * mood from the first explore section when no shelf offers one. The
 * stations row is the first section's moods (minus the hero mood, when the
 * hero is one of them), headed "Nonstop <hero>". The newest songs are the
 * first new-release shelf that is mostly songs. The rest of the explore
 * sections follow in feed order, then the remaining browsable new-release
 * shelves. Nothing is shown for a source that failed or is still loading.
 */
private fun newContent(
    newReleases: UiState<List<HomeShelf>>,
    explore: UiState<List<MoodGenreSection>>,
): NewContent {
    val releases = (newReleases as? UiState.Success)?.data.orEmpty()
    val sections = (explore as? UiState.Success)?.data.orEmpty()
    val heroShelfAndItem = releases.firstNotNullOfOrNull { shelf ->
        shelf.items.firstOrNull { it.browseId != null && it.videoId == null }
            ?.let { shelf to it }
    }
    val firstSection = sections.firstOrNull()
    val hero: NewHero? = heroShelfAndItem?.let { (shelf, item) ->
        NewHero.ShelfHero(item, shelf.title, shelf.subtitle)
    } ?: firstSection?.items?.firstOrNull()?.let { NewHero.MoodHero(it, firstSection.title) }
    val heroMood = (hero as? NewHero.MoodHero)?.item
    val nonstop = firstSection?.items.orEmpty().filter { item ->
        heroMood == null || item.browseId != heroMood.browseId || item.params != heroMood.params
    }
    val songsShelf = releases.firstOrNull { shelf ->
        shelf.items.count { it.videoId != null } >= MIN_SONGS_FOR_BEST_NEW
    }
    return NewContent(
        hero = hero,
        nonstop = nonstop,
        nonstopTitle = hero?.title(),
        songsShelf = songsShelf,
        songs = songsShelf?.items?.mapNotNull { it.toPlayableSong() }.orEmpty(),
        sections = sections.drop(1).filter { it.items.isNotEmpty() },
        otherShelves = releases.filter { shelf ->
            shelf !== heroShelfAndItem?.first && shelf !== songsShelf &&
                shelf.items.any { it.browseId != null }
        },
    )
}

/** A shelf row's playable track, as the app shell's own conversion reads it. */
private fun ShelfItem.toPlayableSong(): Song? = videoId?.let {
    Song(it, title, InnertubeParser.artistFromSubtitle(subtitle), thumbnailUrl)
}

/**
 * Eyebrow, title, subtitle over the artwork, description laid over the
 * artwork's foot — the reference screen's hero, with the artwork at the
 * size the detail header already requests.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewHeroCard(
    hero: NewHero,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = NEW_GUTTER)) {
        Text(
            text = hero.eyebrow().uppercase(),
            // ~12 pt Semibold, measured from the reference hero eyebrow
            // (the theme's labelLarge is 14 sp).
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = hero.title(),
            // Title 3, 20 pt bold — measured from the reference hero title
            // (the shared headlineMedium slot is 22 pt).
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val subtitle = hero.subtitle()
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                // 20 pt regular grey, measured from the reference hero
                // subtitle — the same size as the title but regular, not a
                // second bold 22 pt line.
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(NEW_HERO_ASPECT)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .longPressMenuClickable(onClick = onClick, onLongClick = null),
        ) {
            AsyncImage(
                model = hero.thumbnailUrl().artworkAt(HEADER_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            val description = hero.description()
            if (description.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                            ),
                        )
                        .padding(start = 16.dp, end = 16.dp, top = 34.dp, bottom = 14.dp),
                ) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * A section heading: the shared feed's size, one weight bolder, as the
 * reference screen's headings are. With [onClick] it carries a chevron and
 * opens the section's full list.
 */
@Composable
private fun NewSectionHeader(
    title: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NEW_GUTTER, vertical = 10.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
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
        if (onClick != null) {
            Icon(
                imageVector = LayaIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** A sideways row of mood cards, snapped per card like the feed's shelves. */
@Composable
private fun NewMoodRow(
    items: List<MoodGenre>,
    onCategoryClick: (MoodGenre) -> Unit,
    modifier: Modifier = Modifier,
) {
    ShelfRow(
        contentPadding = PaddingValues(horizontal = NEW_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        items(items, key = { "${it.browseId}|${it.params}" }) { item ->
            NewMoodCard(item = item, onClick = { onCategoryClick(item) })
        }
    }
}

/**
 * A mood card: the shared sleeve (tint, fanned covers, title) with the
 * "Listen now" caption under it, as the reference screen's station cards
 * carry it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewMoodCard(
    item: MoodGenre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(NEW_MOOD_CARD_WIDTH),
) {
    Column(modifier) {
        MoodGenreSleeve(
            item = item,
            modifier = Modifier
                // 16:9, as the reference mood cards are (180 pt wide,
                // 101 pt tall); the shared sleeve aspect (2.1) is wider
                // and shorter. The sleeve scales with its height, so its
                // covers and title hold at the taller shape.
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .longPressMenuClickable(onClick = onClick, onLongClick = null),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.listen_now),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A song row: artwork, title, artist, and the horizontal ellipsis the
 * reference screen shows. Tap plays the row in its list; hold (or the
 * ellipsis) opens the song menu. The playing row shows the feed's bars.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewSongRow(
    song: Song,
    songs: List<Song>,
    index: Int,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCurrent = currentSong?.videoId == song.videoId
    Row(
        modifier = modifier
            .fillMaxWidth()
            .longPressMenuClickable(
                onClick = { onSongClick(songs, index) },
                onLongClick = { onSongLongPress(song) },
            )
            .contextClick { onSongLongPress(song) }
            .padding(horizontal = NEW_GUTTER, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp)) {
            AsyncImage(
                model = song.thumbnailUrl.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                color = if (isCurrent) PlayingAccent else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = { onSongLongPress(song) }) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(Res.string.more),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** A mood card's width: 180 pt on the reference page, so two cards fit beside a third peeking — not one and a half. */
private val NEW_MOOD_CARD_WIDTH = 180.dp

/** The hero artwork's width over height, as the reference screen frames it (372 pt wide, 245 pt tall). */
private const val NEW_HERO_ASPECT = 1.5f

/** Space after a section's last row, before the next header. */
private val NEW_SECTION_GAP = 26.dp

/** Divider inset: gutter + artwork + gap, so the rule starts under the text. */
private val NEW_SONG_DIVIDER_INSET = NEW_GUTTER + 48.dp + 14.dp

/** Rows shown before the header's full list takes over. */
private const val BEST_NEW_SONGS_ROWS = 10

/** A shelf counts as a songs shelf only with this many playable tracks. */
private const val MIN_SONGS_FOR_BEST_NEW = 3
