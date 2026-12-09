package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
 * A text field as the native sheets draw it: a rounded filled box, no
 * Material underline or filled-container chrome. The Material [TextField]
 * is a filled box with an indicator line; iOS fields are plain rounded
 * rectangles in the grouped fill.
 */
@Composable
private fun IosSheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            decorationBox = { inner ->
                if (value.isEmpty() && placeholder != null) {
                    Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                inner()
            },
        )
    }
}

/** A picker row: 44 dp minimum, pressed fill, no Material ripple. */
@Composable
private fun IosPickerRow(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent,
                RoundedCornerShape(8.dp),
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        content = content,
    )
}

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
                IosPickerRow(onClick = { creating = true }) {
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
                    IosPickerRow(onClick = {
                        val added = LocalPlaylists.addSong(playlist.id, song)
                        onDismiss()
                        scope.launch {
                            notify(
                                if (added) getString(Res.string.added_to_local_playlist, playlist.title)
                                else getString(Res.string.already_in_playlist, playlist.title),
                            )
                        }
                    }) {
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
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) { Text(stringResource(Res.string.cancel), style = MaterialTheme.typography.bodyLarge) }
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
            IosSheetTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = stringResource(Res.string.playlist_name),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text(stringResource(Res.string.cancel), style = MaterialTheme.typography.bodyLarge) }
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { onCreate(name.trim()) },
                    modifier = Modifier.heightIn(min = 44.dp),
                ) { Text(stringResource(Res.string.create_playlist), style = MaterialTheme.typography.bodyLarge) }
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
            IosSheetTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = null,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text(stringResource(Res.string.cancel), style = MaterialTheme.typography.bodyLarge) }
                TextButton(
                    enabled = name.isNotBlank() && name != playlist.title,
                    onClick = { onRename(name.trim()) },
                    modifier = Modifier.heightIn(min = 44.dp),
                ) { Text(stringResource(Res.string.save_name), style = MaterialTheme.typography.bodyLarge) }
            }
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) { Text(stringResource(Res.string.delete_playlist), style = MaterialTheme.typography.bodyLarge) }
            Spacer(Modifier.height(4.dp))
        }
    }
}
