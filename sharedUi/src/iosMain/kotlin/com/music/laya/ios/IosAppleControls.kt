package com.music.laya.ios

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * The three Apple button forms, by role — one prominent action per view
 * at most (`buttons.md › Style`).
 *
 * - [Primary]: the filled pill — the Play pill, Retry, Share. Filled
 *   `primary` (White in dark, Black in light) with `onPrimary` content,
 *   which is the reference Play pill exactly.
 * - [Secondary]: the grey pill — Shuffle beside Play. Filled
 *   `surfaceVariant` (`secondarySystemBackground`), the reference's grey
 *   Shuffle pill.
 * - [Outlined]: the small outlined pair — the Library action row, the
 *   Search top-result pair. Transparent container, 1 dp semantic `outline`
 *   border (the Material3 `OutlinedButton` default), label-colored text.
 */
internal enum class AppleButtonStyle {
    Primary,
    Secondary,
    Outlined,
}

/**
 * An Apple-style button drawn in Compose: a stadium pill, a 44 pt minimum
 * touch target (40 pt for the small [AppleButtonStyle.Outlined] form —
 * above the 28 pt minimum, `accessibility.md › Mobility`), 20 dp side
 * padding, and a `titleMedium` Semibold label enforced by the component
 * rather than left to each call site. The press state is Material3's
 * built-in ripple/state layer (`buttons.md › Best practices`: "Always
 * include a press state for a custom button").
 *
 * This is not a recolored Material button: the shape, the minimum height,
 * the padding and the label style are all set here, so a call site cannot
 * drift back into a 48/56 dp filled `surfaceVariant` pill by passing a
 * different color. An explicit height in the caller's modifier still wins
 * over the minimum (Play/Shuffle pass 50 dp, Share passes 52 dp).
 */
@Composable
internal fun AppleButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: AppleButtonStyle = AppleButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
    val minHeight = if (style == AppleButtonStyle.Outlined) 40.dp else 44.dp
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
    when (style) {
        AppleButtonStyle.Primary -> Button(
            onClick = onClick,
            modifier = modifier.heightIn(min = minHeight),
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
            contentPadding = contentPadding,
            content = content,
        )
        AppleButtonStyle.Secondary -> Button(
            onClick = onClick,
            modifier = modifier.heightIn(min = minHeight),
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.surfaceVariant,
                contentColor = colors.onSurface,
            ),
            contentPadding = contentPadding,
            content = content,
        )
        AppleButtonStyle.Outlined -> OutlinedButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = minHeight),
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.onSurface,
            ),
            contentPadding = contentPadding,
            content = content,
        )
    }
}
