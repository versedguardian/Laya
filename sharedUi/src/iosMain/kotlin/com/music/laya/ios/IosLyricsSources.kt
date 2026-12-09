// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosLyricsSources.kt
package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.music.laya.data.lyrics.LyricsSource
import com.music.laya.data.settings.AppSettings
import com.music.laya.sharedui.resources.*
import com.music.laya.ui.screens.DestructiveRow
import com.music.laya.ui.screens.RowDivider
import com.music.laya.ui.screens.SettingsGroup
import com.music.laya.ui.screens.SettingsRow
import com.music.laya.ui.screens.settingsLinkColor
import com.music.laya.ui.screens.settingsPageBackground
import com.music.laya.ui.screens.settingsRowInset
import com.music.laya.ui.screens.settingsSwitchColors
@@ END

import org.jetbrains.compose.resources.stringResource

/**
 * The lyrics-sources page on iOS: which lyric databases the player may ask,
 * in the order it asks them, and the rule for what counts as good enough.
 *
 * The Android counterpart is `LyricsSourcesDialog` (drag-reorder + enable /
 * disable + "Prioritize syllable lyrics" toggle + Reset); the desktop one is
 * `DesktopLyricsSourcesUi`. This page copies their behaviour — same settings,
 * same setters, same last-source guard — in the iOS shape: the shared
 * `SourcesPage` pattern of up/down arrows instead of a drag handle (a drag
 * handle needs the Android-only reorderable list), a checkmark instead of a
 * checkbox, and the shared `SettingsGroup` / `SettingsRow` rows the other iOS
 * settings sub-pages already use.
 *
 * Priority and participation are different questions, as on Android:
 * reordering never enables or disables a source, and toggling one never
 * moves it.
 */
@Composable
internal fun IosLyricsSourcesPage(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val selected by AppSettings.lyricsSources.collectAsState()
    val savedOrder by AppSettings.lyricsSourceOrder.collectAsState()
    val prioritizeSyllableSync by AppSettings.prioritizeSyllableSync.collectAsState()

    fun move(source: LyricsSource, by: Int) {
        val ids = savedOrder.toMutableList()
        val at = ids.indexOf(source)
        if (at + by !in ids.indices) return
        ids.add(at + by, ids.removeAt(at))
        AppSettings.setLyricsSourceOrder(ids)
    }

    fun toggle(source: LyricsSource) {
        val checked = source in selected
        // The last one standing can't be unchecked — an empty list is
        // indistinguishable from switching lyrics off, and there is already
        // a switch for that on the settings page above this one. Same guard
        // as the Android dialog.
        if (checked && selected.size <= 1) return
        AppSettings.setLyricsSources(
            if (checked) selected - source else selected + source,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .background(settingsPageBackground()),
    ) {
        Text(
            text = stringResource(Res.string.lyrics_sources),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
        )
        SettingsGroup(
            header = stringResource(Res.string.lyrics_sources),
            footer = stringResource(Res.string.lyrics_sources_order),
        ) {
            savedOrder.forEach { source ->
                val checked = source in selected
                SettingsRow(
                    title = source.label,
                    subtitle = source.detail,
                    // The last one enabled reads disabled, as in the Android
                    // dialog, rather than looking clickable and doing nothing.
                    enabled = checked || selected.size > 1,
                    onClick = { toggle(source) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val at = savedOrder.indexOf(source)
                            IconButton(onClick = { move(source, -1) }, enabled = at > 0, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.drag_to_reorder))
                            }
                            IconButton(onClick = { move(source, 1) }, enabled = at < savedOrder.lastIndex, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.drag_to_reorder))
                            }
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = settingsLinkColor(),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
@@ END

                        }
                    },
                )
                if (source != savedOrder.last()) RowDivider(start = settingsRowInset())
@@ END

            }
        }
        SettingsGroup {
            SettingsRow(
                title = stringResource(Res.string.prioritize_syllable_lyrics),
                subtitle = stringResource(Res.string.prioritize_syllable_lyrics_subtitle),
                trailing = {
                    Switch(
                        checked = prioritizeSyllableSync,
                        onCheckedChange = { AppSettings.setPrioritizeSyllableSync(it) },
                        colors = settingsSwitchColors(),
                    )
                },
                onClick = { AppSettings.setPrioritizeSyllableSync(!prioritizeSyllableSync) },
            )
            RowDivider(start = settingsRowInset())
            DestructiveRow(
                label = stringResource(Res.string.reset_to_default),
                onClick = AppSettings::resetLyricsSourceSettings,
            )
@@ END
        }
        Spacer(Modifier.height(32.dp))
    }
}
