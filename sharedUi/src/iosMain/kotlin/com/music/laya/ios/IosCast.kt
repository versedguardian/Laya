package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.cast
import com.music.laya.sharedui.resources.cast_casting
import com.music.laya.sharedui.resources.cast_connecting
import com.music.laya.sharedui.resources.cast_searching
import com.music.laya.sharedui.resources.cast_searching_hint
import com.music.laya.sharedui.resources.cast_stop_casting
import com.music.laya.sharedui.resources.cast_subtitle
import com.music.laya.ui.components.ExplicitSongTitle
import com.music.laya.ui.haptics.Haptic
import com.music.laya.ui.haptics.rememberHaptics
import com.music.laya.ui.player.CastUi
import com.music.laya.ui.player.PlayerDrawer
import com.music.laya.ui.player.PlayerPlatform
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.stringResource

/**
 * Google Cast, implemented in Swift on the Cast SDK (iosApp/iosApp/CastNative.swift) and handed
 * to Kotlin through `MainViewController`. Same split as Android's CastController / CastPlayback:
 * the phone keeps the queue, the receiver owns the clock ([IosPlayer] mirrors it).
 * Main thread only, both ways.
 */
interface CastNative {
    fun setListener(listener: CastNativeListener?)

    /** True while the device list is on screen: scan hard instead of listening. */
    fun discover(active: Boolean)
    fun connect(id: String)
    fun disconnect()

    /** Replace the receiver's queue with [item]. */
    fun load(item: CastItem, positionMs: Long, autoplay: Boolean)

    /** Media ids queued after the track the receiver is on. */
    fun aheadIds(): List<String>
    fun trimAhead(keep: Int)
    fun append(item: CastItem)

    /** Jump to a track the receiver already holds; false when it does not. */
    fun jumpTo(mediaId: String): Boolean
    fun currentMediaId(): String?
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setVolume(level: Float)
}

/** A stream the receiver can open by itself, and what to show for it. */
class CastItem(
    val url: String,
    val mimeType: String,
    val mediaId: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val artworkUrl: String?,
)

interface CastNativeListener {
    /** The SDK is up: the Cast row may be drawn. */
    fun onReady()
    fun onDevices(ids: List<String>, names: List<String>)

    /** [state]: 0 none, 1 connecting, 2 connected. */
    fun onSession(state: Int, name: String?, resumed: Boolean)

    /** [state]: 0 idle, 1 playing, 2 paused, 3 buffering, 4 finished, 5 error. */
    fun onStatus(mediaId: String?, positionMs: Long, durationMs: Long, state: Int)
    fun onVolume(level: Float)
}

internal class CastDevice(val id: String, val name: String)

internal object IosCast : CastNativeListener {
    var native: CastNative? = null
    var player: IosPlayer? = null
    val ui = MutableStateFlow(CastUi())
    val devices = MutableStateFlow(emptyList<CastDevice>())

    /** The receiver is the speaker. */
    var active = false
        private set

    /** Set by "Stop casting": the listener wants the music back on this phone, playing. */
    var resumeHere = false

    fun install(cast: CastNative) {
        native = cast
        cast.setListener(this)
    }

    override fun onReady() { ui.value = ui.value.copy(supported = true) }

    override fun onDevices(ids: List<String>, names: List<String>) {
        devices.value = ids.zip(names).map { (id, name) -> CastDevice(id, name) }.sortedBy { it.name.lowercase() }
    }

    override fun onSession(state: Int, name: String?, resumed: Boolean) {
        val was = active
        active = state == 2
        ui.value = ui.value.copy(connectedName = name.takeIf { active }, connecting = state == 1)
        if (active && !was) player?.castBegan(resumed)
        if (!active && was) { player?.castEnded(resumeHere); resumeHere = false }
    }

    override fun onStatus(mediaId: String?, positionMs: Long, durationMs: Long, state: Int) {
        if (active) player?.castStatus(mediaId, positionMs, durationMs, state)
    }

    override fun onVolume(level: Float) { if (active) IosVolume.level.value = level }
}

/**
 * The device picker the output sheet's Cast row opens (Android's
 * CastDialog), restyled to the output picker's pattern: the track card
 * above the rows, capsule rows, and a checkmark on the receiver the
 * music is on. Discovery, connect, auto-dismiss on connect, and the
 * resume-here handover are unchanged.
 */
@Composable
internal fun IosCastDialog(hazeState: HazeState, onDismiss: () -> Unit) {
    val cast by IosCast.ui.collectAsStateWithLifecycle()
    val devices by IosCast.devices.collectAsStateWithLifecycle()
    // Closes itself when the tapped receiver connects, but not when opened while already casting.
    var picked by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        IosCast.native?.discover(true)
        onDispose { IosCast.native?.discover(false) }
    }
    LaunchedEffect(cast.connectedName, picked) { if (picked && cast.connectedName != null) onDismiss() }
    PlayerDrawer(hazeState = hazeState, title = stringResource(Res.string.cast), onDismiss = onDismiss) {
        CastTrackCard()
        Text(
            stringResource(Res.string.cast_subtitle),
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 10.dp, bottom = 10.dp),
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (devices.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.cast_searching), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.W600)
                    Text(
                        stringResource(Res.string.cast_searching_hint),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            devices.forEach { d ->
                val here = cast.casting && cast.connectedName == d.name
                CastDeviceRow(
                    name = d.name,
                    status = if (here) stringResource(Res.string.cast_casting) else if (cast.connecting) stringResource(Res.string.cast_connecting) else "",
                    active = here,
                    enabled = !here,
                    onClick = { picked = true; IosCast.native?.connect(d.id) },
                )
            }
            if (cast.casting) {
                CastDeviceRow(
                    name = stringResource(Res.string.cast_stop_casting),
                    status = "",
                    active = false,
                    enabled = true,
                    destructive = true,
                    onClick = { IosCast.resumeHere = true; IosCast.native?.disconnect(); onDismiss() },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * The track the picker is about: artwork, title, artist, above the
 * receivers — as the output picker draws it. Draws nothing when the
 * host has no track.
 */
@Composable
private fun CastTrackCard() {
    val track = PlayerPlatform.host.nowPlayingTrack() ?: return
    val artwork = PlayerPlatform.host.rememberRemoteArtworkUrl(track)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (artwork != null) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Box(
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(track, MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), Color.White)
            Spacer(Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * One receiver: a capsule row, lit with a checkmark while the music is
 * on it. The stop row is the same capsule in red — the destructive
 * action, prominent, as the action-sheet guidance asks.
 */
@Composable
private fun CastDeviceRow(
    name: String,
    status: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = if (active) 0.10f else 0.05f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
            ) {
                haptics.play(Haptic.Select)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (active) 0.16f else 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Cast,
                contentDescription = null,
                tint = if (destructive) Color(0xFFFF3B30) else Color.White.copy(alpha = if (active) 1f else 0.7f),
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (destructive) Color(0xFFFF3B30) else Color.White.copy(alpha = if (active) 1f else 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (status.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private val CastUi.casting get() = connectedName != null
