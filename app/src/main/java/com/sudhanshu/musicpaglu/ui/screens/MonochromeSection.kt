package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.auth.MonochromeSocial
import com.sudhanshu.musicpaglu.data.monochrome.MonochromeStore
import com.sudhanshu.musicpaglu.data.monochrome.MonochromeSync
import com.sudhanshu.musicpaglu.ui.components.AlertAction
import com.sudhanshu.musicpaglu.ui.components.AlertRule
import com.sudhanshu.musicpaglu.ui.components.GlassAlert
import com.sudhanshu.musicpaglu.ui.components.IosSwitch
import com.sudhanshu.musicpaglu.ui.components.PillTextField
import com.sudhanshu.musicpaglu.ui.components.maskedUsername
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import kotlinx.coroutines.launch

/**
 * The Monochrome card in Accounts and Integrations: sign-in, the one-time
 * library copy, the like sync switch, and the state of the last sync.
 */
@Composable
internal fun MonochromeSection(hideUserInfo: Boolean) {
    val email by MonochromeStore.signedInEmail.collectAsStateWithLifecycle()
    val likeSync by MonochromeStore.likeSync.collectAsStateWithLifecycle()
    val lastSync by MonochromeStore.lastSync.collectAsStateWithLifecycle()
    val lastError by MonochromeStore.lastError.collectAsStateWithLifecycle()
    val copy by MonochromeSync.copy.collectAsStateWithLifecycle()
    val polling by MonochromeSync.polling.collectAsStateWithLifecycle()
    var showSignIn by remember { mutableStateOf(false) }
    var confirmCopy by remember { mutableStateOf(false) }
    var showCopy by remember { mutableStateOf(false) }

    if (showSignIn) MonochromeSignInAlert(onDismiss = { showSignIn = false })
    if (confirmCopy) {
        GlassAlert(title = stringResource(R.string.monochrome_copy_confirm_title), onDismiss = { confirmCopy = false }) {
            Text(
                text = stringResource(R.string.monochrome_copy_confirm_body),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = LocalContentColor.current,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            AlertRule()
            AlertAction(
                label = stringResource(R.string.monochrome_copy_start),
                emphasised = true,
                onClick = {
                    confirmCopy = false
                    MonochromeSync.startCopy()
                    showCopy = true
                },
            )
        }
    }
    val state = copy
    if (showCopy && state != null) {
        GlassAlert(
            title = stringResource(R.string.monochrome_copy),
            onDismiss = {
                showCopy = false
                MonochromeSync.dismissCopy()
            },
        ) {
            val ink = LocalContentColor.current
            Text(
                text = copyLine(state),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = if (state.stage == MonochromeSync.Stage.FAILED) destructiveRed() else ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.unmatched.isNotEmpty() && state.stage != MonochromeSync.Stage.MATCHING) {
                Text(
                    text = stringResource(R.string.monochrome_copy_unmatched, state.unmatched.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                )
                state.unmatched.take(MAX_UNMATCHED_SHOWN).forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = ink.copy(alpha = 0.75f),
                    )
                }
                if (state.unmatched.size > MAX_UNMATCHED_SHOWN) {
                    Text(
                        text = "+${state.unmatched.size - MAX_UNMATCHED_SHOWN}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ink.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }

    SettingsGroup(header = stringResource(R.string.monochrome)) {
        if (email == null) {
            SettingsRow(
                icon = BitChordIcons.Monochrome,
                title = stringResource(R.string.monochrome),
                subtitle = stringResource(R.string.tap_to_sign_in),
                onClick = { showSignIn = true },
            )
        } else {
            SettingsRow(
                icon = BitChordIcons.Monochrome,
                title = stringResource(R.string.monochrome),
                subtitle = email?.takeIf { it.isNotBlank() }
                    ?.let { stringResource(R.string.signed_in_as, it.maskedUsername(hideUserInfo)) }
                    ?: stringResource(R.string.monochrome_signed_in),
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.LibraryAdd,
                title = stringResource(R.string.monochrome_copy),
                subtitle = state?.let { copyLine(it) } ?: stringResource(R.string.monochrome_copy_summary),
                onClick = {
                    if (MonochromeSync.copying || state != null) showCopy = true else confirmCopy = true
                },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.FavoriteBorder,
                title = stringResource(R.string.monochrome_like_sync),
                subtitle = stringResource(R.string.monochrome_like_sync_summary),
                trailing = { IosSwitch(checked = likeSync, onCheckedChange = MonochromeSync::setLikeSync) },
                onClick = { MonochromeSync.setLikeSync(!likeSync) },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = stringResource(R.string.monochrome_sync_now),
                subtitle = when {
                    polling -> stringResource(R.string.monochrome_syncing)
                    lastError.isNotBlank() -> stringResource(R.string.monochrome_last_error, lastError)
                    lastSync > 0 -> stringResource(
                        R.string.monochrome_last_sync,
                        android.text.format.DateUtils.getRelativeTimeSpanString(
                            lastSync,
                            System.currentTimeMillis(),
                            android.text.format.DateUtils.MINUTE_IN_MILLIS,
                        ).toString(),
                    )
                    else -> stringResource(R.string.monochrome_never_synced)
                },
                enabled = likeSync && !polling,
                onClick = { MonochromeSync.pollNow() },
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
            DestructiveRow(
                label = stringResource(R.string.sign_out),
                danger = true,
                onClick = { MonochromeSync.signOut() },
            )
        }
    }
}

private const val MAX_UNMATCHED_SHOWN = 60

@Composable
private fun copyLine(state: MonochromeSync.CopyState): String = when (state.stage) {
    MonochromeSync.Stage.LOADING -> stringResource(R.string.monochrome_copy_loading)
    MonochromeSync.Stage.MATCHING -> stringResource(R.string.monochrome_copy_matching, state.done, state.total)
    MonochromeSync.Stage.SAVING -> stringResource(R.string.monochrome_copy_saving)
    MonochromeSync.Stage.DONE -> stringResource(R.string.monochrome_copy_done, state.songsAdded, state.playlistsAdded)
    MonochromeSync.Stage.FAILED -> stringResource(R.string.monochrome_copy_failed, state.error.orEmpty())
}

/** Email and password, or one of the social sign-ins in a WebView (see [MonochromeSocial]). */
@Composable
private fun MonochromeSignInAlert(onDismiss: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val canSignIn = !loading && email.isNotBlank() && password.isNotBlank()
    val signIn = {
        if (canSignIn) {
            loading = true
            error = null
            scope.launch {
                MonochromeSync.signInEmail(email, password)
                    .onSuccess {
                        loading = false
                        MonochromeSync.pollNow()
                        onDismiss()
                    }
                    .onFailure {
                        loading = false
                        error = it.message ?: it.javaClass.simpleName
                    }
            }
        }
    }
    GlassAlert(title = stringResource(R.string.monochrome_sign_in_title), onDismiss = onDismiss) {
        val ink = LocalContentColor.current
        Text(
            text = error?.let { stringResource(R.string.monochrome_social_failed, it) }
                ?: stringResource(R.string.monochrome_sign_in_body),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = if (error != null) destructiveRed() else ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
        PillTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = stringResource(R.string.monochrome_email),
            enabled = !loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(8.dp))
        PillTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = stringResource(R.string.password),
            enabled = !loading,
            isPassword = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { signIn() }),
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth()) {
            AlertRule()
            AlertAction(
                label = stringResource(if (loading) R.string.signing_in else R.string.sign_in),
                emphasised = true,
                enabled = canSignIn,
                onClick = { signIn() },
            )
            AlertRule()
            Text(
                text = stringResource(R.string.monochrome_or),
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
            for ((provider, label) in MonochromeSocial.PROVIDERS) {
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.monochrome_continue_with, label),
                    emphasised = false,
                    enabled = !loading,
                    onClick = {
                        onDismiss()
                        MonochromeSocial.start(provider)
                    },
                )
            }
        }
    }
}
