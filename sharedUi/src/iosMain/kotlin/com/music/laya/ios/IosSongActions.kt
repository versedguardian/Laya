package com.music.laya.ios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.music.laya.data.NerdStats
import com.music.laya.data.SongInfo
import com.music.laya.data.SongInfoRepository
import com.music.laya.data.TrackLog
import com.music.laya.data.YtMusicRepository
import com.music.laya.data.compactCount
import com.music.laya.data.model.Song
import com.music.laya.data.model.UserPlaylist
import kotlinx.coroutines.launch
import platform.UIKit.UIPasteboard
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.add_to_playlist
import com.music.laya.sharedui.resources.add_to_playlist_failed
import com.music.laya.sharedui.resources.added_to_named_playlist
import com.music.laya.sharedui.resources.after_this_song
import com.music.laya.sharedui.resources.cancel
import com.music.laya.sharedui.resources.loading
import com.music.laya.sharedui.resources.minute_count
import com.music.laya.sharedui.resources.no_playlists
import com.music.laya.sharedui.resources.sleep_timer
import com.music.laya.sharedui.resources.song_info
import com.music.laya.sharedui.resources.song_info_album
import com.music.laya.sharedui.resources.song_info_comments
import com.music.laya.sharedui.resources.song_info_likes
import com.music.laya.sharedui.resources.song_info_release_date
import com.music.laya.sharedui.resources.song_info_views
import com.music.laya.sharedui.resources.turn_off_timer
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Android's "Copy log": the same TrackLog export (header, NerdStats, the track's resolver/source/player lines) on the pasteboard. Returns the line count. */
internal suspend fun copyTrackLog(song: Song): Int {
    val text = TrackLog.forTrack(song, NerdStats.current.value)
    UIPasteboard.generalPasteboard.string = text
    return text.lines().count()
}

@Composable
private fun PickRow(label: String, onClick: () -> Unit) = ListItem(
    headlineContent = { Text(label) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = onClick),
)

/** A sheet's title, as the native sheets draw it. Shared with the local-playlist sheets, so the menu's sheets and the playlist sheets carry the same title. */
@Composable
internal fun SheetTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Sleep timer picker with Android's presets (15/30/45/60) plus "end of track" and off. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosSleepTimerDialog(player: IosPlayer, onDismiss: () -> Unit) {
    // A native sheet, not an alert: grabber, drag to dismiss, rows. The old
    // Done button goes — the sheet's own dismiss is the way out.
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            SheetTitle(stringResource(Res.string.sleep_timer))
            listOf(15, 30, 45, 60).forEach { m ->
                PickRow(pluralStringResource(Res.plurals.minute_count, m, m) + if (player.sleepMinutes == m) "  ✓" else "") { player.startSleep(m); onDismiss() }
            }
            PickRow(stringResource(Res.string.after_this_song) + if (player.sleepAfterTrack) "  ✓" else "") { player.startSleepAfterTrack(); onDismiss() }
            if (player.sleepMinutes != null || player.sleepAfterTrack) PickRow(stringResource(Res.string.turn_off_timer)) { player.cancelSleep(); onDismiss() }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Same lookup as Android's SongInfoDialog (SongInfoRepository), same five rows. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosSongInfoDialog(song: Song, onDismiss: () -> Unit) {
    val info by produceState<SongInfo?>(null, song) { value = SongInfoRepository.load(song) }
    // A native sheet, not an alert: the same five rows, under a title.
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            SheetTitle(stringResource(Res.string.song_info))
            Text(song.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
            Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
            if (info == null) Text(stringResource(Res.string.loading), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            else listOf(
                stringResource(Res.string.song_info_album) to (info?.album ?: song.albumName),
                stringResource(Res.string.song_info_release_date) to (info?.releaseDate ?: info?.releaseYear),
                stringResource(Res.string.song_info_views) to info?.views?.let(::compactCount),
                stringResource(Res.string.song_info_likes) to info?.likes,
                stringResource(Res.string.song_info_comments) to info?.comments,
            ).forEach { (k, v) ->
                ListItem(
                    headlineContent = { Text(k) },
                    trailingContent = { Text(v ?: "—") },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Lists the account's playlists (the call Android's picker makes) and adds [song] to the tapped one. */
@Composable
internal fun IosPlaylistPicker(song: Song, onDismiss: () -> Unit, notify: (String) -> Unit) =
    IosPlaylistPicker(listOf(song), onDismiss, notify)

/** The same picker for many tracks — the queue's selection. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosPlaylistPicker(songs: List<Song>, onDismiss: () -> Unit, notify: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val playlists by produceState<List<UserPlaylist>?>(null) { value = YtMusicRepository.userPlaylists().getOrDefault(emptyList()) }
    // A native sheet, not an alert: grabber, drag to dismiss, rows. Cancel
    // stays, as the sheet's explicit way out besides the drag.
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            SheetTitle(stringResource(Res.string.add_to_playlist))
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                val list = playlists
                if (list == null) Text(stringResource(Res.string.loading), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) else if (list.isEmpty()) Text(stringResource(Res.string.no_playlists), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                list?.forEach { p ->
                    PickRow(p.title) {
                        onDismiss()
                        scope.launch {
                            YtMusicRepository.addToPlaylist(p.playlistId, songs.map { it.videoId }.distinct())
                                .onSuccess { notify(getString(Res.string.added_to_named_playlist, p.title)) }
                                .onFailure { notify(getString(Res.string.add_to_playlist_failed, p.title)) }
                        }
                    }
                }
            }
            TextButton(onDismiss, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.cancel)) }
            Spacer(Modifier.height(4.dp))
        }
    }
}
