// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosAppleMusicMood.kt
package com.music.laya.ios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.laya.data.model.HomeShelf
import com.music.laya.data.model.MoodGenre
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.nothing_to_explore
import com.music.laya.sharedui.resources.retry
import com.music.laya.ui.components.PAGE_GUTTER
import com.music.laya.ui.components.ShelfRow
import com.music.laya.ui.components.feedSkeleton
import com.music.laya.ui.screens.MOOD_CARD_ASPECT
import com.music.laya.ui.screens.MoodGenreSleeve
import com.music.laya.ui.screens.ShelfCard
import com.music.laya.ui.screens.localizeShelfSubtitle
import com.music.laya.ui.screens.localizeShelfTitle
import org.jetbrains.compose.resources.stringResource

/**
 * A mood / genre page on iOS: the large title, the category's own coloured
 * tile as a hero, then the playlist shelves in feed order — the reference
 * genre page, filled only with this app's own data.
 *
 * The shared `MoodGenrePlaylistsScreen` stays for the other platforms; this
 * screen replaces it on iOS only. It takes the same shelves state, the same
 * item-tap callback and the same retry, plus the category itself (for the
 * hero) and the playing track (for the playing mark on its card). A shelf
 * renders only when it has items; a feed with no non-empty shelf shows the
 * shared empty state instead of a bare title.
 *
 * No pull-to-refresh, no pagination and no long-press menu here: the shared
 * screen has none of those either, so there is nothing to carry over.
 */
@Composable
internal fun IosAppleMusicMoodScreen(
    item: MoodGenre,
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    onItemClick: (ShelfItem) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "title") {
            Text(
                text = item.title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                // Large titles wrap; the shared screen clipped to one line.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                // The shared screen's exact spacing, so the heading stays put
                // when switching between the pages that carry one.
                modifier = Modifier.padding(
                    start = PAGE_GUTTER,
                    end = PAGE_GUTTER,
                    top = 8.dp,
                    bottom = 14.dp,
                ),
            )
        }
        // The category's own tile, full width: its tint, fanned covers and
        // name are the page's identity, as the reference page's header art
        // is. It is not tappable — it already is the page being shown.
        item(key = "hero") {
            MoodGenreSleeve(
                item = item,
                titleStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(horizontal = PAGE_GUTTER)
                    .padding(bottom = MOOD_PAGE_SECTION_GAP)
                    .aspectRatio(MOOD_CARD_ASPECT)
                    .clip(MOOD_HERO_SHAPE),
            )
        }
        when (state) {
            // The real hero tile is already drawn above, so the skeleton
            // skips its own hero — two heroes would stack while loading.
            UiState.Loading -> feedSkeleton(firstIsHero = false)
            is UiState.Error -> item(key = "error") {
                MoodShowAllStateMessage(state.message, onRetry = onRetry)
            }
            is UiState.Success -> {
                val shelves = state.data.filter { it.items.isNotEmpty() }
                shelves.forEach { shelf ->
                    item(key = "shelf|${shelf.title}") {
                        Column(Modifier.padding(bottom = MOOD_PAGE_SECTION_GAP)) {
                            MoodShelfHeader(title = shelf.title, subtitle = shelf.subtitle)
                            ShelfRow(
                                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(shelf.items) { shelfItem ->
                                    val isCurrent = shelfItem.videoId != null &&
                                        shelfItem.videoId == currentSong?.videoId
                                    ShelfCard(
                                        item = shelfItem,
                                        onClick = { onItemClick(shelfItem) },
                                        onLongPress = null,
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && isPlaying,
                                    )
                                }
                            }
                        }
                    }
                }
                if (shelves.isEmpty()) {
                    item(key = "empty") {
                        MoodShowAllStateMessage(stringResource(Res.string.nothing_to_explore))
                    }
                }
            }
        }
    }
}

/**
 * A shelf heading: the shared feed's size, one weight bolder, as the
 * reference screen's headings are, with the shelf's strapline under it
 * when it has one. No chevron: a mood shelf has no full-list destination
 * behind it, so none is drawn.
 */
@Composable
private fun MoodShelfHeader(
    title: String,
    subtitle: String = "",
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
    ) {
        Text(
            text = localizeShelfTitle(title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val displaySubtitle = localizeShelfSubtitle(subtitle)
        if (displaySubtitle.isNotBlank()) {
            Text(
                text = displaySubtitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A centred state message for these two pages, with an optional Retry.
 * Not the shared `MessageState`: its retry is a default Material button,
 * and these pages' controls must read as iOS. The retry here is the iOS
 * prominent-button pattern — filled with the system accent, pill-shaped,
 * 44 dp tall — the same treatment the detail pages use for their Play /
 * Shuffle pills. The message itself is plain centred secondary text, as
 * Apple's empty states are. Shared by the ShowAll screen (same package).
 */
@Composable
internal fun MoodShowAllStateMessage(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER + 6.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(
                    text = stringResource(Res.string.retry),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Space after the hero and after a section's last row, before the next header. */
private val MOOD_PAGE_SECTION_GAP = 26.dp

/** The hero tile's corners, as the shared mood card frames them. */
private val MOOD_HERO_SHAPE = RoundedCornerShape(14.dp)
