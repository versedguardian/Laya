package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.laya.data.listentogether.ListenTogether
import com.music.laya.data.listentogether.PartyPreview
import com.music.laya.sharedui.resources.Res
import com.music.laya.sharedui.resources.cancel
import com.music.laya.sharedui.resources.listen_together_code_hint
import com.music.laya.sharedui.resources.listen_together_create
import com.music.laya.sharedui.resources.listen_together_create_action
import com.music.laya.sharedui.resources.listen_together_create_sheet_subtitle
import com.music.laya.sharedui.resources.listen_together_creating
import com.music.laya.sharedui.resources.listen_together_custom_server_dialog_message
import com.music.laya.sharedui.resources.listen_together_custom_server_dialog_title
import com.music.laya.sharedui.resources.listen_together_custom_server_switch_and_join
import com.music.laya.sharedui.resources.listen_together_full
import com.music.laya.sharedui.resources.listen_together_join
import com.music.laya.sharedui.resources.listen_together_join_action
import com.music.laya.sharedui.resources.listen_together_join_question
import com.music.laya.sharedui.resources.listen_together_join_question_unnamed
import com.music.laya.sharedui.resources.listen_together_joining
import com.music.laya.sharedui.resources.listen_together_listening
import com.music.laya.sharedui.resources.listen_together_nickname_hint
import com.music.laya.sharedui.resources.listen_together_not_now
import com.music.laya.sharedui.resources.listen_together_official_server_dialog_message
import com.music.laya.sharedui.resources.listen_together_official_server_dialog_title
import com.music.laya.sharedui.resources.listen_together_party_size
import com.music.laya.sharedui.resources.listen_together_party_size_subtitle
import com.music.laya.sharedui.resources.listen_together_preview_footer
import com.music.laya.ui.components.PillTextField
import com.music.laya.ui.screens.ICON_GAP
import com.music.laya.ui.screens.MemberAvatarStack
import com.music.laya.ui.screens.PartyCodeField
import org.jetbrains.compose.resources.stringResource

/**
 * The Listen Together create, join-code, and confirm sheets, and the
 * server-switch confirm, restyled for iOS. There is no Apple Music
 * reference for any of these — Listen Together is a Laya feature, not an
 * Apple Music one — so the source is the iOS Settings / SharePlay standard
 * design: centred titles, inset grouped cards for the fields, a filled
 * pill for the one primary action, and a plain Cancel for the way out.
 *
 * These are content only. The sheet chrome (grabber, drag to dismiss) is
 * the `ModalBottomSheet` `ListenTogetherScreen` hosts them in — the same
 * host as the restyled invite sheet — except for the server-switch
 * confirm, which arrives outside that host and so draws its own sheet.
 * They replace the shared sheet contents on iOS alone (patches 80–84);
 * Android/desktop keep the shared sheets. Every action stays wired to
 * the same function the shared sheet calls.
 *
 * The code cells and the member avatar stack are the shared ones
 * ([PartyCodeField], [MemberAvatarStack]): the cells already are the
 * six-cell iOS pattern, and the stack already is the overlapped-faces
 * pattern, so redrawing either would only risk diverging the two.
 */

/** The inset grouped card the fields sit in, as the Settings rows do. */
private val SheetGroupShape = RoundedCornerShape(14.dp)

/** The shared head of every sheet here: a title, and an optional line under it. */
@Composable
private fun IosSheetHeader(title: String, subtitle: String? = null) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    if (subtitle != null) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Why the last attempt from this sheet did not work, said inside the sheet. */
@Composable
private fun IosSheetError(message: String?) {
    if (message.isNullOrBlank()) return
    Spacer(Modifier.height(14.dp))
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The avatar as the sheets draw it — larger than a settings row's glyph. */
@Composable
private fun IosPartySheetAvatar(url: String?, size: Dp = 40.dp) {
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.size(size).clip(CircleShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/**
 * One end of the party-size stepper: a 32 dp circle on a 44 dp hit
 * target, as the iOS stepper draws its ends. The row itself is the
 * control; the circles are only where the finger lands.
 */
@Composable
private fun IosStepperButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Name and size, asked once, before a party exists. The nickname and the
 * size sit in one grouped card with a hairline between them, rather than
 * as two bare rows: on iOS a pair of related fields in a sheet is a
 * group, and the group is what says they belong to the same step.
 * The nickname field keeps the page background's fill (`surface`), not
 * the card's — a field the colour of the card it sits in is a field
 * nobody can see.
 */
@Composable
internal fun IosCreatePartySheet(
    avatarUrl: String?,
    nickname: String,
    onNicknameChange: (String) -> Unit,
    maxMembers: Int,
    onMaxMembersChange: (Int) -> Unit,
    busy: Boolean,
    enabled: Boolean,
    error: String?,
    onCreate: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IosSheetHeader(
            title = stringResource(Res.string.listen_together_create),
            subtitle = stringResource(Res.string.listen_together_create_sheet_subtitle),
        )
        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SheetGroupShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IosPartySheetAvatar(url = avatarUrl)
                Spacer(Modifier.width(ICON_GAP))
                PillTextField(
                    value = nickname,
                    onValueChange = onNicknameChange,
                    placeholder = stringResource(Res.string.listen_together_nickname_hint),
                    container = MaterialTheme.colorScheme.surface,
                    enabled = enabled,
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.listen_together_party_size),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(Res.string.listen_together_party_size_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IosStepperButton("−", enabled = enabled && maxMembers > 2) {
                    onMaxMembersChange(maxMembers - 1)
                }
                Text(
                    "$maxMembers",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(32.dp),
                    textAlign = TextAlign.Center,
                )
                IosStepperButton("+", enabled = enabled && maxMembers < 10) {
                    onMaxMembersChange(maxMembers + 1)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onCreate,
            enabled = enabled && !busy,
            shape = RoundedCornerShape(percent = 50),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                text = stringResource(
                    if (busy) Res.string.listen_together_creating else Res.string.listen_together_create_action,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        IosSheetError(error)
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * Six characters, and the button that looks them up. The cells are the
 * shared [PartyCodeField] — six cells over one invisible field — and
 * the sheet around them is the iOS one: centred title and hint, filled
 * pill, error inside the sheet next to the control that produced it.
 */
@Composable
internal fun IosJoinPartySheet(
    code: String,
    onCodeChange: (String) -> Unit,
    busy: Boolean,
    enabled: Boolean,
    error: String?,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IosSheetHeader(
            title = stringResource(Res.string.listen_together_join),
            subtitle = stringResource(Res.string.listen_together_code_hint),
        )
        Spacer(Modifier.height(22.dp))
        PartyCodeField(
            code = code,
            onCodeChange = onCodeChange,
            enabled = enabled && !busy,
            onSubmit = onSubmit,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onSubmit,
            enabled = enabled && !busy && code.length == ListenTogether.CODE_LENGTH,
            shape = RoundedCornerShape(percent = 50),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                text = stringResource(
                    if (busy) Res.string.listen_together_joining else Res.string.listen_together_join_action,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        IosSheetError(error)
        Spacer(Modifier.height(16.dp))
    }
}

/**
 * The last step before a device slot is committed: who is in there, and
 * a way out that is not the back button. The nickname sits in its own
 * grouped card, as the create sheet's does; the Join pill, the "Not
 * now" way out, and the footer keep their places and their order.
 */
@Composable
internal fun IosJoinConfirmSheet(
    preview: PartyPreview,
    avatarUrl: String?,
    nickname: String,
    onNicknameChange: (String) -> Unit,
    busy: Boolean,
    error: String?,
    onJoin: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MemberAvatarStack(
            members = preview.members.map { it.displayName to it.avatarUrl },
            total = preview.memberCount,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = preview.hostName.takeIf { it.isNotBlank() }
                ?.let { stringResource(Res.string.listen_together_join_question, it) }
                ?: stringResource(Res.string.listen_together_join_question_unnamed),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        // Only when the server actually told us. A party looked up on a
        // server with no preview endpoint comes back as a code and nothing
        // else, and "0 of 5 listening" would be this screen inventing a
        // fact about a party it cannot see into.
        if (preview.memberCount > 0) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        Res.string.listen_together_listening,
                        preview.memberCount,
                        preview.maxMembers,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SheetGroupShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IosPartySheetAvatar(url = avatarUrl)
            Spacer(Modifier.width(ICON_GAP))
            PillTextField(
                value = nickname,
                onValueChange = onNicknameChange,
                placeholder = stringResource(Res.string.listen_together_nickname_hint),
                container = MaterialTheme.colorScheme.surface,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onJoin,
            enabled = !busy && !preview.isFull,
            shape = RoundedCornerShape(percent = 50),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                text = stringResource(
                    when {
                        preview.isFull -> Res.string.listen_together_full
                        busy -> Res.string.listen_together_joining
                        else -> Res.string.listen_together_join_action
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        IosSheetError(error)
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text(
                text = stringResource(Res.string.listen_together_not_now),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.listen_together_preview_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * The server-switch confirm as a sheet, not an alert: the same title,
 * message, and two actions the dialog had — consent to talk to a
 * different server, then the confirm sheet — with the confirm as the
 * one filled pill and Cancel as the plain way out beneath it. An alert
 * is for an unexpected problem; this is a choice the listener asked for
 * by tapping an invite, so it is a sheet.
 *
 * This one draws its own `ModalBottomSheet` because it arrives outside
 * the sheet host the other three live in.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun IosServerSwitchSheet(
    code: String,
    server: String,
    isSwitchToOfficial: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(
                    if (isSwitchToOfficial) {
                        Res.string.listen_together_official_server_dialog_title
                    } else {
                        Res.string.listen_together_custom_server_dialog_title
                    },
                ),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isSwitchToOfficial) {
                    stringResource(Res.string.listen_together_official_server_dialog_message, code)
                } else {
                    stringResource(
                        Res.string.listen_together_custom_server_dialog_message,
                        server,
                        code,
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(
                    text = stringResource(Res.string.listen_together_custom_server_switch_and_join),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(
                    text = stringResource(Res.string.cancel),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * The host-only switch in its iOS colours: green track (#34C759, the
 * system switch green) with a white thumb when on, system gray
 * (#787880) when off. The rest of the app's switches still render in
 * the theme's monochrome primary — that is the phase-2 follow-up, not
 * this flow — so this is the first green switch in the app; adopting
 * the green app-wide, or bringing this one back to monochrome for
 * consistency, is a coordinator call, recorded here rather than
 * decided silently.
 *
 * The switch keeps its Material3 shape (51x31 pt, the iOS switch's own
 * size); Compose has no UIKit `UISwitch` binding to call, and drawing
 * the track and thumb by hand would lose the switch's drag, semantics,
 * and VoiceOver behaviour.
 */
@Composable
internal fun IosHostOnlySwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Color(0xFF34C759),
            checkedThumbColor = Color.White,
            checkedBorderColor = Color(0xFF34C759),
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFF787880),
            uncheckedBorderColor = Color(0xFF787880),
        ),
    )
}
