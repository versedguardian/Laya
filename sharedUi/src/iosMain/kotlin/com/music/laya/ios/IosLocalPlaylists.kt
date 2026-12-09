package com.music.laya.ios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.music.laya.data.model.Song
import com.music.laya.data.playlists.LocalPlaylist
import com.music.laya.data.playlists.LocalPlaylists
import com.music.laya.sharedui.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Where a track goes on this device: the local playlists, or a new one.
 *
 * The YouTube picker stays as it is — this is the same choice for tracks
 * that live outside YouTube Music, and for listeners who are not signed in.
 * Creating here carries the track with it, so a new list is never left empty
 * behind for the track to be added to a second time.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosLocalPlaylistPicker(song: Song, onDismiss: () -> Unit, notify: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val playlists by LocalPlaylists.playlists.collectAsState()
    var creating by remember { mutableStateOf(false) }

    if (creating) {
        IosCreateLocalPlaylistDialog(
            onDismiss = { creating = false },
            onCreate = { name ->
                val playlist = LocalPlaylists.create(name)
                val added = LocalPlaylists.addSong(playlist.id, song)
                onDismiss()
                scope.launch {
                    notify(
                        if (added) getString(Res.string.added_to_local_playlist, playlist.title)
                        else getString(Res.string.already_in_playlist, playlist.title),
                    )
                }
            },
        )
        return
    }

    // A native sheet, not an alert: grabber, drag to dismiss, rows. Cancel
    // stays, as the sheet's explicit way out besides the drag.
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            SheetTitle(stringResource(Res.string.add_to_playlist))
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { creating = true }.padding(vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(Res.string.new_playlist), style = MaterialTheme.typography.bodyLarge)
                }
                if (playlists.isEmpty()) {
                    Text(
                        stringResource(Res.string.no_local_playlists),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                playlists.forEach { playlist ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            val added = LocalPlaylists.addSong(playlist.id, song)
                            onDismiss()
                            scope.launch {
                                notify(
                                    if (added) getString(Res.string.added_to_local_playlist, playlist.title)
                                    else getString(Res.string.already_in_playlist, playlist.title),
                                )
                            }
                        }.padding(vertical = 10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(playlist.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                            Text(
                                pluralStringResource(Res.plurals.song_count_plural, playlist.entries.size, playlist.entries.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            TextButton(onDismiss, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.cancel)) }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Name only: a local playlist has no visibility to choose. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosCreateLocalPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    // A native sheet, not an alert: the name field, with Create trailing
    // and Cancel beside it. The sheet's own drag is the other way out.
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            SheetTitle(stringResource(Res.string.new_playlist))
            TextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.playlist_name)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onDismiss) { Text(stringResource(Res.string.cancel)) }
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { onCreate(name.trim()) },
                ) { Text(stringResource(Res.string.create_playlist)) }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * Rename and delete for one local playlist, from its card's long press.
 * Delete is the plain text button under the field rather than a second
 * dialog: the list is on this device only, and there is nothing to undo.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosLocalPlaylistMenu(
    playlist: LocalPlaylist,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember { mutableStateOf(playlist.title) }
    // A native sheet, not an alert: the name field, Save beside Cancel,
    // and Delete as its own red row below — the destructive act reads as one.
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            SheetTitle(stringResource(Res.string.rename_playlist))
            TextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onDismiss) { Text(stringResource(Res.string.cancel)) }
                TextButton(
                    enabled = name.isNotBlank() && name != playlist.title,
                    onClick = { onRename(name.trim()) },
                ) { Text(stringResource(Res.string.save_name)) }
            }
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(Res.string.delete_playlist)) }
            Spacer(Modifier.height(4.dp))
        }
    }
}
