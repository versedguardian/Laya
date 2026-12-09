// Destination: sharedUi/src/iosMain/kotlin/com/music/laya/ios/IosLayaSettings.kt
package com.music.laya.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close

import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.IconButton
import androidx.compose.material3.rememberModalBottomSheetState

import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.laya.data.model.Account
import com.music.laya.data.scrobbling.LastFM
import com.music.laya.data.settings.AppSettings
import com.music.laya.sharedui.resources.*
import com.music.laya.ui.components.PillTextField
import com.music.laya.ui.components.thumbnailBorder
import com.music.laya.ui.screens.AccountCard
import com.music.laya.ui.screens.DestructiveRow
import com.music.laya.ui.screens.LocalIosSettingsStyle
import com.music.laya.ui.screens.SettingsPages
import com.music.laya.ui.screens.RowDivider
import com.music.laya.ui.screens.SettingsGroup
import com.music.laya.ui.screens.SettingsRow
import com.music.laya.ui.screens.settingsBodyStyle
import com.music.laya.ui.screens.settingsCardBackground
import com.music.laya.ui.screens.settingsLinkColor
import com.music.laya.ui.screens.settingsProfileDividerInset
import com.music.laya.ui.screens.settingsRowInset
import com.music.laya.ui.screens.settingsSecondaryStyle
import com.music.laya.ui.screens.settingsSwitchColors
@@ END

import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The account section at the top of the merged "Laya Settings" sheet: who
 * is signed in, with the way out, and the Spotify connection — the content
 * the separate account page used to hold, now the sheet's first section, in
 * the reference sheet's pattern of a profile card above grouped rows. It is
 * not a page any more: it draws inside the sheet's own scroll, so it takes
 * no padding and keeps no scroll state of its own.
 *
 * [query] is the sheet's search text. Each group answers for itself, so a
 * query for one service shows that group without dragging the others along.
 */
@Composable
internal fun IosAccountSection(
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSpotify: () -> Unit,
    onSpotifyDisconnect: () -> Unit,
    query: String,
) {
    val spotifyConnected = AppSettings.spotifySpdcToken.collectAsState().value.isNotBlank()
    val autoHide by AppSettings.spotifyCanvasAutoHide.collectAsState()
    val prioritize by AppSettings.prioritizeSpotifyCanvas.collectAsState()
    @Composable
    fun Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) = SettingsRow(
        title = title,
        subtitle = subtitle,
        trailing = { Switch(checked = checked, onCheckedChange = onChange, colors = settingsSwitchColors()) },
        onClick = { onChange(!checked) },
    )
    fun matches(vararg keywords: String?): Boolean =
        query.isBlank() || keywords.any { it?.contains(query.trim(), ignoreCase = true) == true }
    Column(Modifier.fillMaxWidth()) {
        if (matches(account?.name, account?.email, "account", "sign in", "sign out", "add account", "profile")) {
            if (!signedIn) {
                SettingsGroup(topSpacing = 0.dp) {
                    AccountCard(signedIn = false, account = account, onSignIn = onSignIn, grouped = true)
                }
            } else {
                IosAccountsGroup(onAddAccount = onSignIn, onRemoveActive = onSignOut)
            }
        }
        if (matches("spotify", "canvas")) {
            SettingsGroup(header = stringResource(Res.string.spotify), footer = stringResource(Res.string.spotify_connect_subtitle)) {
                SettingsRow(
                    iconPainter = painterResource(Res.drawable.spotify_logo),
                    title = stringResource(Res.string.spotify),
                    subtitle = stringResource(if (spotifyConnected) Res.string.connected else Res.string.tap_to_connect),
                    onClick = onSpotify,
                )
                if (spotifyConnected) {
                    RowDivider()
                    Toggle(stringResource(Res.string.spotify_canvas_auto_hide), stringResource(Res.string.spotify_canvas_auto_hide_subtitle), autoHide, AppSettings::setSpotifyCanvasAutoHide)
                    RowDivider(start = settingsRowInset())
                    Toggle(stringResource(Res.string.prioritize_spotify_canvas), stringResource(Res.string.prioritize_spotify_canvas_subtitle), prioritize, AppSettings::setPrioritizeSpotifyCanvas)
                    RowDivider(start = settingsRowInset())
                    DestructiveRow(label = stringResource(Res.string.spotify_disconnect), onClick = onSpotifyDisconnect)
@@ END

                }
            }
        }
        if (AppSettings.scrobblingAvailable && matches("scrobbling", "last.fm", "listenbrainz")) IosScrobblingGroup()
    }
}

/** Android's AccountAndScrobblingScreen scrobbling card: ListenBrainz and Last.fm, driven by [IosScrobbler]. */
@Composable
private fun IosScrobblingGroup() {
    val lastfmEnabled by AppSettings.lastfmEnabled.collectAsState()
    val lastfmUsername by AppSettings.lastfmUsername.collectAsState()
    val lastfmSessionKey by AppSettings.lastfmSessionKey.collectAsState()
    val lastfmScrobble by AppSettings.lastfmScrobbleEnabled.collectAsState()
    val lastfmNowPlaying by AppSettings.lastfmNowPlaying.collectAsState()
    val lastfmPrimaryOnly by AppSettings.lastfmPrimaryArtistOnly.collectAsState()
    val lbEnabled by AppSettings.listenBrainzEnabled.collectAsState()
    val lbToken by AppSettings.listenBrainzToken.collectAsState()
    val lbPrimaryOnly by AppSettings.listenBrainzPrimaryArtistOnly.collectAsState()
    var showLastfmLogin by remember { mutableStateOf(false) }
    var showLbToken by remember { mutableStateOf(false) }

    @Composable
    fun Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) = SettingsRow(
        title = title,
        subtitle = subtitle,
        trailing = { Switch(checked = checked, onCheckedChange = onChange, colors = settingsSwitchColors()) },
        onClick = { onChange(!checked) },
    )

    SettingsGroup(header = stringResource(Res.string.scrobbling), footer = stringResource(Res.string.scrobbling_footer)) {
        SettingsRow(
            title = "ListenBrainz",
            subtitle = stringResource(if (lbEnabled && lbToken.isNotBlank()) Res.string.connected else Res.string.enter_token_to_enable),
            trailing = {
                Switch(
                    checked = lbEnabled,
                    onCheckedChange = { checked ->
                        if (checked && lbToken.isBlank()) showLbToken = true else AppSettings.setListenBrainzEnabled(checked)
                    },
                    colors = settingsSwitchColors(),
                )
            },
            onClick = { showLbToken = true },
        )
        if (lbEnabled && lbToken.isNotBlank()) {
            RowDivider(start = settingsRowInset())
            Toggle(
@@ END

                stringResource(Res.string.scrobble_primary_artist_only),
                stringResource(Res.string.scrobble_primary_artist_only_subtitle),
                lbPrimaryOnly,
                AppSettings::setListenBrainzPrimaryArtistOnly,
            )
        }
        RowDivider(start = settingsRowInset())
        SettingsRow(
            title = "Last.fm",
@@ END

            subtitle = if (lastfmSessionKey.isNotBlank()) {
                stringResource(Res.string.signed_in_as, lastfmUsername)
            } else {
                stringResource(Res.string.tap_to_sign_in)
            },
            trailing = {
                Switch(
                    checked = lastfmEnabled,
                    onCheckedChange = { checked ->
                        if (checked && lastfmSessionKey.isBlank()) showLastfmLogin = true else AppSettings.setLastfmEnabled(checked)
                    },
                    colors = settingsSwitchColors(),
                )
            },
            onClick = {
                // As Android: a tap on a signed-in row signs out, otherwise it opens the login.
                if (lastfmSessionKey.isNotBlank()) {
                    AppSettings.setLastfmSessionKey("")
                    AppSettings.setLastfmUsername("")
                    AppSettings.setLastfmEnabled(false)
                    AppSettings.setLastfmScrobbleEnabled(false)
                    AppSettings.setLastfmNowPlaying(false)
                } else {
                    showLastfmLogin = true
                }
            },
        )
        if (lastfmEnabled && lastfmSessionKey.isNotBlank()) {
            RowDivider(start = settingsRowInset())
            Toggle(
                stringResource(Res.string.scrobble_tracks),
@@ END

                stringResource(Res.string.scrobble_tracks_subtitle),
                lastfmScrobble,
                AppSettings::setLastfmScrobbleEnabled,
            )
            RowDivider(start = settingsRowInset())
            Toggle(
                stringResource(Res.string.scrobble_primary_artist_only),
                stringResource(Res.string.scrobble_primary_artist_only_subtitle),
                lastfmPrimaryOnly,
                AppSettings::setLastfmPrimaryArtistOnly,
            )
            RowDivider(start = settingsRowInset())
            Toggle(
                stringResource(Res.string.now_playing),
@@ END

                stringResource(Res.string.lastfm_now_playing_subtitle),
                lastfmNowPlaying,
                AppSettings::setLastfmNowPlaying,
            )
        }
    }

    if (showLbToken) ListenBrainzTokenDialog(onDismiss = { showLbToken = false })
    if (showLastfmLogin) LastfmLoginDialog(onDismiss = { showLastfmLogin = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListenBrainzTokenDialog(onDismiss: () -> Unit) {
    var token by remember { mutableStateOf(AppSettings.listenBrainzToken.value) }
    fun save() {
        AppSettings.setListenBrainzToken(token.trim())
        AppSettings.setListenBrainzEnabled(token.isNotBlank())
        onDismiss()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (LocalIosSettingsStyle.current) {
            settingsCardBackground()
        } else {
            MaterialTheme.colorScheme.background
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text(
                text = stringResource(Res.string.listenbrainz_token),
@@ END

                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(
                text = stringResource(Res.string.listenbrainz_token_description),
                style = settingsSecondaryStyle(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            PillTextField(
                value = token,
                onValueChange = { token = it },
                placeholder = stringResource(Res.string.api_token),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.cancel), style = settingsBodyStyle(), color = settingsLinkColor())
                }
                TextButton(onClick = ::save) {
                    Text(
                        stringResource(Res.string.save),
                        style = settingsBodyStyle(),
                        color = settingsLinkColor(),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
@@ END

            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LastfmLoginDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    // A release build bakes Laya's own Last.fm app credentials in; a build without them
    // asks the listener for their own API account's key and secret as well, as on desktop.
    val needsOwnKey = AppSettings.lastfmApiKey.value.isBlank() || AppSettings.lastfmSecret.value.isBlank()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val failedText = stringResource(Res.string.login_failed)
    val canSignIn = username.isNotBlank() && password.isNotBlank() &&
        (!needsOwnKey || (apiKey.isNotBlank() && secret.isNotBlank()))

    fun signIn() {
        loading = true
        error = null
        scope.launch {
            try {
                if (needsOwnKey) {
                    AppSettings.setLastfmApiKey(apiKey.trim())
                    AppSettings.setLastfmSecret(secret.trim())
                }
                LastFM.initialize(AppSettings.lastfmApiKey.value, AppSettings.lastfmSecret.value)
                LastFM.getMobileSession(username.trim(), password)
                    .onSuccess { auth ->
                        AppSettings.setLastfmSessionKey(auth.session.key)
                        AppSettings.setLastfmUsername(auth.session.name)
                        AppSettings.setLastfmEnabled(true)
                        onDismiss()
                    }
                    .onFailure { error = it.message ?: failedText }
            } catch (e: Exception) {
                error = e.message ?: failedText
            } finally {
                loading = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = if (LocalIosSettingsStyle.current) {
            settingsCardBackground()
        } else {
            MaterialTheme.colorScheme.background
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text(
                text = stringResource(Res.string.lastfm_login),
@@ END

                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(
                text = error ?: stringResource(Res.string.lastfm_login_description),
                style = settingsSecondaryStyle(),
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            PillTextField(
                value = username,
                onValueChange = { username = it },
                placeholder = stringResource(Res.string.username),
                enabled = !loading,
            )
            Spacer(Modifier.height(8.dp))
            PillTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = stringResource(Res.string.password),
                enabled = !loading,
                isPassword = true,
            )
            if (needsOwnKey) {
                Text(
                    text = stringResource(Res.string.lastfm_own_credentials),
                    style = settingsSecondaryStyle(),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                PillTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    placeholder = stringResource(Res.string.lastfm_api_key),
                    enabled = !loading,
                )
                Spacer(Modifier.height(8.dp))
                PillTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    placeholder = stringResource(Res.string.lastfm_api_secret),
                    enabled = !loading,
                    isPassword = true,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss, enabled = !loading) {
                    Text(stringResource(Res.string.cancel), style = settingsBodyStyle(), color = settingsLinkColor())
                }
                TextButton(onClick = ::signIn, enabled = canSignIn && !loading) {
                    Text(
                        stringResource(Res.string.sign_in),
                        style = settingsBodyStyle(),
                        color = settingsLinkColor(),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
@@ END
            }
        }
    }
}

/**
 * Every Google login and its Personal / Brand profiles, Android's AccountProfileSelector as a
 * settings group: tap one to act as it, add another login, or remove the one in use.
 */
@Composable
private fun IosAccountsGroup(onAddAccount: () -> Unit, onRemoveActive: () -> Unit) {
    val accounts by IosAuth.accounts.collectAsState()
    val activeAccountId by IosAuth.activeAccountId.collectAsState()
    SettingsGroup(
        header = stringResource(Res.string.accounts),
        footer = stringResource(Res.string.account_profiles_help),
        topSpacing = 0.dp,
    ) {
        accounts.forEachIndexed { index, login ->
            if (index > 0) RowDivider(start = settingsProfileDividerInset())
            login.profiles.forEachIndexed { profileIndex, profile ->
                if (profileIndex > 0) RowDivider(start = settingsProfileDividerInset())
                IosProfileRow(
                    profile = profile,
                    login = login,
                    active = login.id == activeAccountId && profile.id == login.activeProfile?.id,
                    primary = index == 0 && profileIndex == 0,
                    onClick = { IosAuth.select(login.id, profile.id) },
                )
            }
        }
        RowDivider(start = settingsProfileDividerInset())
        SettingsRow(icon = Icons.Rounded.Add, title = stringResource(Res.string.add_account), onClick = onAddAccount)
@@ END

        RowDivider()
        DestructiveRow(label = stringResource(Res.string.sign_out), onClick = onRemoveActive)
    }
}

@Composable
private fun IosProfileRow(profile: IosProfile, login: IosAccount, active: Boolean, primary: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(
            horizontal = if (LocalIosSettingsStyle.current) settingsRowInset() else 14.dp,
            vertical = if (LocalIosSettingsStyle.current) 11.dp else 10.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // One leading slot for every profile, 60 pt on iOS: the first
        // profile's avatar fills it, later ones sit in it at 40 pt, so
        // every profile name — and every divider between them — starts at
        // the same edge, as on the reference sheet.
        val slot = if (LocalIosSettingsStyle.current) 60.dp else 40.dp
        val avatarSize = if (LocalIosSettingsStyle.current && primary) 60.dp else 40.dp
        val avatar = Modifier.size(avatarSize).clip(CircleShape).thumbnailBorder(CircleShape)
        Box(Modifier.size(slot), contentAlignment = Alignment.CenterStart) {
            if (profile.avatar != null) {
                AsyncImage(profile.avatar, null, avatar, contentScale = ContentScale.Crop)
            } else {
                Box(avatar.background(MaterialTheme.colorScheme.surfaceVariant), Alignment.Center) {
                    Icon(Icons.Rounded.Person, null, Modifier.size(if (LocalIosSettingsStyle.current && primary) 32.dp else 22.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                profile.name,
                style = if (LocalIosSettingsStyle.current && primary) MaterialTheme.typography.titleLarge else settingsBodyStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
@@ END

            Text(
                if (profile.brand) stringResource(Res.string.brand_account) else login.email.ifBlank { profile.handle },
                style = settingsSecondaryStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) Icon(Icons.Rounded.Check, null, tint = settingsLinkColor(), modifier = Modifier.size(22.dp))
@@ END
    }
}
/**
 * The settings surface as a true modal sheet: a full-height sheet over the
 * tabs, with a close control top-end and swipe to dismiss. The sheet is the
 * only way the settings surface opens — it never draws as a page under the
 * floating chrome. A category page open inside the sheet closes first, as
 * the back control does; the next close dismisses the sheet.
 *
 * The sheet has a single full detent, so it carries no grabber: the close
 * control and the swipe are its ways out. Its container is the system
 * background, so the grouped cards inside read against it as they do in the
 * reference sheet. The close control is the same circle the sign-in header
 * uses, so every modal close in the app reads as one control.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IosSettingsSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Box(Modifier.fillMaxSize()) {
            content()
            IconButton(
                onClick = {
                    if (!SettingsPages.closePage()) onDismiss()
                },
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 16.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape),
            ) {
                Icon(Icons.Rounded.Close, stringResource(Res.string.close))
            }
        }
    }
}
