package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.laya.data.NerdStats
import com.music.laya.ui.player.AudioOutputDevice
import com.music.laya.ui.player.AudioOutputKind
import com.music.laya.ui.player.PlayerDrawer
import dev.chrisbanes.haze.HazeState
import platform.AVFAudio.AVAudioSessionPortAirPlay
import platform.AVFAudio.AVAudioSessionPortBluetoothA2DP
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortCarAudio
import platform.AVFAudio.AVAudioSessionPortHDMI
import platform.AVFAudio.AVAudioSessionPortHeadphones
import platform.AVFAudio.AVAudioSessionPortUSBAudio
import platform.AVKit.AVRoutePickerView
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIColor
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.audio_pipeline
import com.music.laya.sharedui.resources.mono
import com.music.laya.sharedui.resources.pipeline_bit_depth
import com.music.laya.sharedui.resources.pipeline_bitrate
import com.music.laya.sharedui.resources.pipeline_channels
import com.music.laya.sharedui.resources.pipeline_device_name
import com.music.laya.sharedui.resources.pipeline_format
import com.music.laya.sharedui.resources.pipeline_io_buffer
import com.music.laya.sharedui.resources.pipeline_io_rate
import com.music.laya.sharedui.resources.pipeline_output_device
import com.music.laya.sharedui.resources.pipeline_resampler
import com.music.laya.sharedui.resources.pipeline_route
import com.music.laya.sharedui.resources.pipeline_source
import com.music.laya.sharedui.resources.pipeline_surround_channels
import com.music.laya.sharedui.resources.pipeline_track_info
import com.music.laya.sharedui.resources.stereo
import org.jetbrains.compose.resources.stringResource
import com.music.laya.sharedui.resources.pipeline_sample_rate
import com.music.laya.sharedui.resources.ios_speaker_name

/** The audio session's current output route, as the Swift engine reports it. */
internal class RouteInfo(val name: String, val portType: String, val rateHz: Int, val channels: Int, val ioBufferMs: Int)

internal object IosRoute {
    var engine: AudioEngine? = null
    fun info(): RouteInfo? = engine?.outputRoute()?.takeIf { it.size >= 5 }?.let {
        RouteInfo(it[0], it[1], it[2].toIntOrNull() ?: 0, it[3].toIntOrNull() ?: 0, it[4].toIntOrNull() ?: 0)
    }
}

/** iOS cannot list idle outputs, so the list is the one route in use (phone speaker, Bluetooth, AirPlay, ...). */
private fun currentOutputs(): List<AudioOutputDevice> {
    val r = IosRoute.info() ?: return emptyList()
    // The session's own constants: the raw values aren't the names (A2DP is "BluetoothA2DPOutput").
    val kind = when (r.portType) {
        AVAudioSessionPortBluetoothA2DP, AVAudioSessionPortBluetoothHFP, AVAudioSessionPortBluetoothLE,
        AVAudioSessionPortAirPlay -> AudioOutputKind.BLUETOOTH
        AVAudioSessionPortHeadphones -> AudioOutputKind.WIRED
        AVAudioSessionPortUSBAudio -> AudioOutputKind.USB
        AVAudioSessionPortHDMI -> AudioOutputKind.HDMI
        AVAudioSessionPortCarAudio -> AudioOutputKind.OTHER
        else -> AudioOutputKind.PHONE
    }
    // The built-in speaker is named "Speaker"; blank lets the drawer say "This phone".
    if (kind == AudioOutputKind.PHONE) return listOf(AudioOutputDevice(0, "", kind, isActive = true))
    // As Android: the phone stays listed, unticked, above the output that is playing.
    return listOf(AudioOutputDevice(1, "", AudioOutputKind.PHONE, isActive = false), AudioOutputDevice(0, r.name, kind, isActive = true))
}

/** The route, kept current while composed. */
@Composable
internal fun rememberCurrentOutputs(): List<AudioOutputDevice> {
    var outputs by remember { mutableStateOf(currentOutputs()) }
    DisposableEffect(Unit) {
        val token = NSNotificationCenter.defaultCenter.addObserverForName("AVAudioSessionRouteChangeNotification", null, NSOperationQueue.mainQueue) {
            outputs = currentOutputs()
        }
        onDispose { NSNotificationCenter.defaultCenter.removeObserver(token) }
    }
    return outputs
}

/**
 * The system route picker (Bluetooth, AirPlay, speaker). iOS has no API to list or switch outputs, and a hidden
 * picker whose button is "pressed" from code never lays out or presents, so the real, transparent control is
 * placed over the output row and receives the tap itself.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun IosRoutePicker(modifier: Modifier) {
    UIKitView(
        factory = {
            AVRoutePickerView().apply {
                tintColor = UIColor.clearColor
                activeTintColor = UIColor.clearColor
                backgroundColor = UIColor.clearColor
                opaque = false
                alpha = 0.02 // invisible but still hit-testable (< 0.01 is not)
            }
        },
        modifier = modifier,
        // Above the Compose canvas: behind it the view punches a hole that shows the window's white.
        properties = UIKitInteropProperties(placedAsOverlay = true),
    )
}

private fun rateText(hz: Int) = "${((hz / 100.0).toInt() / 10.0).toString().removeSuffix(".0")} kHz"

/** The session's output rate, for the pipeline row and dialog. */
internal fun outputRateHz(): Int? = IosRoute.info()?.rateHz?.takeIf { it > 0 }

internal fun outputSummary(): String = outputRateHz()?.let(::rateText) ?: ""

/** Audio Pipeline on iOS: what the engine and session actually know. Sections that Android fills from Android-only telemetry (decoder, DSP, USB, Bluetooth codec) are left out rather than faked. */
@Composable
internal fun IosAudioPipeline(hazeState: HazeState, onDismiss: () -> Unit) {
    val stats by NerdStats.current.collectAsStateWithLifecycle()
    val outputs = rememberCurrentOutputs()
    val route = IosRoute.info()
    val none = "—"
    val inRate = stats?.sampleRateHz
    val outRate = outputRateHz()
    val lossless = stats?.isLossless == true
    PlayerDrawer(hazeState = hazeState, title = stringResource(Res.string.audio_pipeline), onDismiss = onDismiss) {
        Section(
            stringResource(Res.string.pipeline_track_info),
            listOf(
                stringResource(Res.string.pipeline_source) to (stats?.sourceName ?: none),
                stringResource(Res.string.pipeline_format) to (NerdStats.codecLabel(stats?.mimeType) ?: stats?.mimeType ?: none),
                stringResource(Res.string.pipeline_bit_depth) to (if (lossless) stats?.bitDepth?.let { "$it-bit" } ?: none else none),
                stringResource(Res.string.pipeline_sample_rate) to (inRate?.let(::rateText) ?: none),
                stringResource(Res.string.pipeline_bitrate) to (stats?.bitrateKbps?.let { "$it kbps" } ?: none),
                stringResource(Res.string.pipeline_channels) to when (val c = stats?.channels) { null -> none; 1 -> stringResource(Res.string.mono); 2 -> stringResource(Res.string.stereo); else -> stringResource(Res.string.pipeline_surround_channels, c) },
            ),
        )
        Section(
            stringResource(Res.string.pipeline_resampler),
            listOf(
                stringResource(Res.string.pipeline_io_rate) to (if (inRate != null && outRate != null) "${rateText(inRate)} → ${rateText(outRate)}" else none),
            ),
        )
        Section(
            stringResource(Res.string.pipeline_output_device),
            listOf(
                stringResource(Res.string.pipeline_device_name) to (outputs.firstOrNull { it.isActive }?.let { it.name.ifBlank { stringResource(Res.string.ios_speaker_name) } } ?: none),
                stringResource(Res.string.pipeline_route) to (route?.portType?.ifBlank { null } ?: none),
                stringResource(Res.string.pipeline_sample_rate) to (outRate?.let(::rateText) ?: none),
                stringResource(Res.string.pipeline_channels) to (route?.channels?.takeIf { it > 0 }?.toString() ?: none),
                stringResource(Res.string.pipeline_io_buffer) to (route?.ioBufferMs?.takeIf { it > 0 }?.let { "$it ms" } ?: none),
            ),
        )
    }
}

/**
 * One diagnostics group: a footnote section header over an inset grouped
 * card of label/value rows, as the Settings rows draw them. The old
 * version ran each pair as one inline "Label: value" line at 12.5 sp
 * with no separation between pairs; a readout is a list, and a list on
 * iOS is grouped rows with the value on the trailing side.
 */
@Composable
private fun Section(title: String, rows: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Text(
            title.uppercase(),
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f)),
        ) {
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 14.dp),
                        thickness = 0.5.dp,
                        color = Color.White.copy(alpha = 0.08f),
                    )
                }
                PipelineRow(label, value)
            }
        }
    }
}

@Composable
private fun PipelineRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
