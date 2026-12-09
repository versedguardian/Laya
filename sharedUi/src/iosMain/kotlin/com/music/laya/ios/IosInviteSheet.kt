package com.music.laya.ios

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.listen_together_invite_title
import com.music.laya.sharedui.resources.listen_together_scan_qr_join
import com.music.laya.sharedui.resources.listen_together_share_link
import com.music.laya.ui.screens.PartyPlatform
import org.jetbrains.compose.resources.stringResource

/**
 * How somebody else gets into the party, restyled to the reference SharePlay
 * sheet: a centered caption, one large QR code, the code to read aloud, and
 * the share-link button.
 *
 * The sheet chrome (grabber, drag to dismiss) is the `ModalBottomSheet`
 * `ListenTogetherScreen` hosts this in; this is only its content. It
 * replaces the shared `InviteSheet` on iOS alone (patch 21); Android keeps
 * that one.
 *
 * What the reference has that Laya does not, and so is left out: the
 * "Discoverable by Nearby Contacts" toggle — parties here are joined by
 * code or link only, there is no nearby discovery to toggle — and the "No
 * subscription required" line — Laya has no subscription at all. The QR
 * itself is the host's CoreImage rendering (black modules on a white card),
 * not the reference's inverted dotted code with a note mark: covering the
 * middle of the code with a mark risks scan failures, and the modules are
 * what a camera reads.
 */
@Composable
internal fun IosInviteSheet(
    code: String,
    link: String,
    onShareLink: () -> Unit,
    onCopyCode: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.listen_together_invite_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(Res.string.listen_together_scan_qr_join),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        // Large and centered, as the reference: the code is the way in for
        // somebody in the same room, and a small square in a corner is not
        // a thing a camera finds quickly.
        PartyPlatform.host.QrCode(content = link, size = 240.dp)
        Spacer(Modifier.height(16.dp))
        // The code under the square, because the square is useless to
        // somebody on the phone the party was made on — reading six
        // characters out is still the fastest way into a party in the
        // same room. Tapping it copies it.
        TextButton(onClick = onCopyCode) {
            Text(
                text = code,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onShareLink,
            shape = RoundedCornerShape(percent = 50),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.listen_together_share_link),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
