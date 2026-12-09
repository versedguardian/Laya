package com.music.laya.ui.theme

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The iOS system green for an on switch (`UIColor.systemGreen`,
 * #34C759). UIKit's `UISwitch` draws exactly this when on; it is the
 * colour people expect a switch to turn, and the theme's monochrome
 * primary is not it.
 */
val IosSwitchGreen = Color(0xFF34C759)

/**
 * The switch tint the running platform provides, or null where the
 * platform provides none.
 *
 * iOS provides [IosSwitchGreen] at the app root (see
 * [LayaTheme.switchTint]); Android and desktop never provide one, so
 * their switches keep the Material defaults — a checked track in the
 * theme primary — byte-identical to before. The tint is a composition
 * local rather than a second theme primary because the primary is
 * shared by buttons, selection states, cursors and glows, and turning
 * all of those green would not be a switch fix.
 */
val LocalSwitchTint = compositionLocalOf<Color?> { null }

/**
 * The app's switch: Material3's [Switch] with the platform's tint
 * applied where the caller did not ask for colours of its own.
 *
 * - An explicitly passed [colors] wins verbatim on every platform.
 *   The output row's drawn-on-dark indicator keeps its black/white
 *   colours, and any caller that already chose its colours keeps them.
 * - Otherwise, when a platform tint is provided ([LocalSwitchTint]),
 *   the checked track, thumb and border use it: green track, white
 *   thumb, on iOS — and the unchecked track uses the `UISwitch` grey
 *   for the appearance actually in force (#E9E9EA light, #39393D
 *   dark), read off the applied background rather than the system
 *   setting, because the app can force light or dark itself.
 * - Otherwise the Material defaults, so Android/desktop render
 *   exactly as before.
 *
 * The state is never conveyed by colour alone: the thumb sits at
 * opposite ends of the track on and off, as a `UISwitch` does.
 * There is one visible gap against UIKit: a `UISwitch` thumb carries
 * a drop shadow, and the Material switch draws its thumb flat.
 * Nothing in the framework here draws that shadow.
 *
 * No `thumbContent` parameter: no call site in the app passes one.
 */
@Composable
fun LayaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val tint = LocalSwitchTint.current
    val resolvedColors = colors ?: if (tint != null) {
        // The appearance in force is the theme's, not the system's:
        // see LayaTheme's darkTheme parameter.
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = tint,
            checkedBorderColor = tint,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (dark) Color(0xFF39393D) else Color(0xFFE9E9EA),
            uncheckedBorderColor = if (dark) Color(0xFF39393D) else Color(0xFFE9E9EA),
        )
    } else {
        SwitchDefaults.colors()
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = resolvedColors,
        interactionSource = interactionSource,
    )
}
