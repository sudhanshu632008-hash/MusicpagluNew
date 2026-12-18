package com.sudhanshu.musicpaglu.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.BuildConfig
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinAuth
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLog
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinMatchScan
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.ui.components.AlertAction
import com.sudhanshu.musicpaglu.ui.components.AlertRule
import com.sudhanshu.musicpaglu.ui.components.GlassAlert
import com.sudhanshu.musicpaglu.ui.components.PillTextField
import com.sudhanshu.musicpaglu.ui.components.SlideDownBottomSheet
import com.sudhanshu.musicpaglu.ui.components.maskedUsername

/**
 * The Jellyfin card in Accounts and Integrations, in beta: sign-in (the
 * server's address, then a user name and password or Quick Connect), the
 * music libraries read, the scan that matches the library's songs to
 * YouTube Music and the songs it found no match for (Plex's, shared), and
 * a "Copy log" for reporting a problem. Holds its own alerts and sheets.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun JellyfinSection(hideUserInfo: Boolean) {
    val context = LocalContext.current
    val signedIn by JellyfinStore.signedIn.collectAsStateWithLifecycle()
    val choice by JellyfinStore.choice.collectAsStateWithLifecycle()
    val expired by JellyfinStore.expired.collectAsStateWithLifecycle()
    val step by JellyfinAuth.step.collectAsStateWithLifecycle()
    val scan by JellyfinMatchScan.state.collectAsStateWithLifecycle()
    val unmatched by JellyfinMatchScan.unmatched.collectAsStateWithLifecycle()
    val links by LocalLinks.links.collectAsStateWithLifecycle()
    val version by JellyfinLibrary.version.collectAsStateWithLifecycle()
    var showSignIn by remember { mutableStateOf(false) }
    var showUnmatched by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<Song?>(null) }

    val stillUnmatched = remember(unmatched, links) { unmatched.count { it.k !in links } }
    val matchedCount = remember(links, version, choice, scan.running) {
        JellyfinLibrary.songsInHand().count { song -> song.localUri?.let { it in links } == true }
    }
    val libraryCount = remember(version, choice, scan.running) { JellyfinLibrary.songsInHand().size }

    JellyfinAlerts(step = step, showSignIn = showSignIn, onCloseSignIn = { showSignIn = false })

    SettingsGroup(header = stringResource(R.string.jellyfin_section), headerBadge = { BetaChip() }) {
        val busy = step is JellyfinAuth.Step.Working
        val current = choice
        if (!signedIn || current == null) {
            SettingsRow(
                iconPainter = painterResource(R.drawable.ic_jellyfin),
                title = stringResource(R.string.jellyfin),
                subtitle = when {
                    busy -> stringResource(R.string.jellyfin_working)
                    expired -> stringResource(R.string.jellyfin_expired)
                    else -> stringResource(R.string.tap_to_sign_in)
                },
                trailing = if (busy) {
                    { JellyfinSpinner() }
                } else {
                    null
                },
                onClick = { showSignIn = true },
            )
            RowDivider()
            CopyLogRow()
            return@SettingsGroup
        }
        SettingsRow(
            iconPainter = painterResource(R.drawable.ic_jellyfin),
            title = stringResource(R.string.jellyfin),
            subtitle = stringResource(
                R.string.jellyfin_signed_in,
                current.userName.maskedUsername(hideUserInfo),
                current.serverName,
            ),
        )
        RowDivider()
        SettingsRow(
            icon = Icons.Rounded.LibraryMusic,
            title = stringResource(R.string.jellyfin_libraries),
            value = if (current.libraries.isEmpty()) stringResource(R.string.jellyfin_libraries_all) else current.libraries.size.toString(),
            trailing = if (busy) {
                { JellyfinSpinner() }
            } else {
                { Chevron() }
            },
            onClick = { if (!busy) JellyfinAuth.chooseLibraries() },
        )
        RowDivider()
        SettingsRow(
            icon = Icons.Rounded.Link,
            title = stringResource(R.string.jellyfin_match),
            subtitle = when {
                scan.running && scan.total > 0 ->
                    stringResource(R.string.match_files_progress, scan.checked, scan.total)
                scan.running -> stringResource(R.string.jellyfin_working)
                scan.failed -> stringResource(R.string.match_files_failed)
                scan.noLibrary -> stringResource(R.string.jellyfin_match_no_library)
                scan.finished && scan.total == 0 -> stringResource(R.string.plex_match_none)
                scan.finished -> stringResource(R.string.plex_match_result, scan.matched, scan.noMatch)
                libraryCount > 0 -> stringResource(R.string.plex_matched_count, matchedCount, libraryCount)
                else -> stringResource(R.string.jellyfin_match_subtitle)
            },
            trailing = if (scan.running) {
                { JellyfinSpinner() }
            } else {
                null
            },
            onClick = { if (scan.running) JellyfinMatchScan.stop() else JellyfinMatchScan.start() },
        )
        RowDivider()
        SettingsRow(
            icon = Icons.Rounded.FilterAlt,
            title = stringResource(R.string.plex_unmatched),
            value = stillUnmatched.toString(),
            trailing = { Chevron() },
            onClick = { showUnmatched = true },
        )
        RowDivider()
        CopyLogRow()
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        DestructiveRow(
            label = stringResource(R.string.sign_out),
            danger = true,
            onClick = { JellyfinAuth.signOut() },
        )
    }

    if (showUnmatched) {
        SlideDownBottomSheet(
            onDismissRequest = { showUnmatched = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            com.sudhanshu.musicpaglu.ui.components.PlexUnmatchedSheet(onPick = { picking = it }, matchScan = JellyfinMatchScan)
        }
    }
    picking?.let { song ->
        SlideDownBottomSheet(
            onDismissRequest = { picking = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            com.sudhanshu.musicpaglu.ui.components.PlexMatchPickSheet(song = song, onDone = { picking = null }, matchScan = JellyfinMatchScan)
        }
    }
}

/** Copies the Jellyfin log (no tokens or passwords in it) for a bug report. */
@Composable
private fun CopyLogRow() {
    val context = LocalContext.current
    val copied = stringResource(R.string.jellyfin_log_copied)
    SettingsRow(
        icon = Icons.Rounded.BugReport,
        title = stringResource(R.string.jellyfin_copy_log),
        onClick = {
            val header = "Music Paglu ${BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE} · " +
                "signed in: ${JellyfinStore.signedIn.value} · songs: ${JellyfinLibrary.songsInHand().size}"
            val text = JellyfinLog.text(header)
            runCatching {
                context.getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText(JellyfinLog.TAG, text))
                // Android 13 and newer say so themselves.
                if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun JellyfinSpinner() {
    CircularProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        strokeWidth = 2.dp,
        modifier = Modifier.size(20.dp),
    )
}

/**
 * The one alert up at a time: the sign-in, the plain http warning, the Quick
 * Connect code, the libraries, or what went wrong.
 */
@Composable
private fun JellyfinAlerts(step: JellyfinAuth.Step, showSignIn: Boolean, onCloseSignIn: () -> Unit) {
    // The address and user name are kept while the alert is up (and filled in
    // from the account after a sign-out on the server); the password only in memory.
    val saved = JellyfinStore.account
    var address by rememberSaveable { mutableStateOf(saved?.base.orEmpty()) }
    var username by rememberSaveable { mutableStateOf(saved?.userName.orEmpty()) }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(step) {
        if (step == JellyfinAuth.Step.Done) {
            password = ""
            onCloseSignIn()
            JellyfinAuth.dismiss()
        }
    }

    when (step) {
        is JellyfinAuth.Step.ConfirmPlain -> GlassAlert(
            title = stringResource(R.string.jellyfin_plain_title),
            onDismiss = JellyfinAuth::cancel,
        ) {
            AlertBody(stringResource(R.string.jellyfin_plain_body))
            AlertRule()
            AlertAction(label = stringResource(R.string.jellyfin_continue), emphasised = false, onClick = JellyfinAuth::confirmPlain)
            AlertRule()
            AlertAction(label = stringResource(R.string.cancel), emphasised = true, onClick = JellyfinAuth::cancel)
        }
        is JellyfinAuth.Step.QuickConnect -> GlassAlert(
            title = stringResource(R.string.jellyfin_quick_connect),
            onDismiss = JellyfinAuth::cancel,
        ) {
            AlertBody(stringResource(R.string.jellyfin_quick_connect_code))
            Text(
                text = step.code,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 4.sp),
                color = LocalContentColor.current,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            AlertRule()
            AlertAction(label = stringResource(R.string.cancel), emphasised = false, onClick = JellyfinAuth::cancel)
        }
        is JellyfinAuth.Step.PickLibraries -> LibrariesAlert(step)
        else -> if (showSignIn) {
            SignInAlert(
                step = step,
                address = address,
                onAddress = { address = it },
                username = username,
                onUsername = { username = it },
                password = password,
                onPassword = { password = it },
                onDismiss = {
                    if (step == JellyfinAuth.Step.Working) JellyfinAuth.cancel() else JellyfinAuth.dismiss()
                    password = ""
                    onCloseSignIn()
                },
            )
        } else if (step is JellyfinAuth.Step.Failed) {
            GlassAlert(title = stringResource(R.string.jellyfin), onDismiss = JellyfinAuth::dismiss) {
                AlertBody(problemText(step))
            }
        }
    }
}

@Composable
private fun SignInAlert(
    step: JellyfinAuth.Step,
    address: String,
    onAddress: (String) -> Unit,
    username: String,
    onUsername: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val working = step == JellyfinAuth.Step.Working
    val canSignIn = !working && address.isNotBlank() && username.isNotBlank()
    val signIn = { if (canSignIn) JellyfinAuth.signIn(address, username, password) }
    GlassAlert(title = stringResource(R.string.jellyfin_sign_in_title), onDismiss = onDismiss) {
        val ink = LocalContentColor.current
        val failed = step as? JellyfinAuth.Step.Failed
        Text(
            text = failed?.let { problemText(it) } ?: stringResource(R.string.jellyfin_beta_note),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = if (failed != null) destructiveRed() else ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.jellyfin_report),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, textDecoration = TextDecoration.Underline),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(JellyfinConfig.ISSUES_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                .padding(bottom = 12.dp, top = 2.dp),
        )
        PillTextField(
            value = address,
            onValueChange = onAddress,
            placeholder = stringResource(R.string.jellyfin_server_address),
            enabled = !working,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(8.dp))
        PillTextField(
            value = username,
            onValueChange = onUsername,
            placeholder = stringResource(R.string.username),
            enabled = !working,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(8.dp))
        PillTextField(
            value = password,
            onValueChange = onPassword,
            placeholder = stringResource(R.string.password),
            enabled = !working,
            isPassword = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { signIn() }),
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth()) {
            AlertRule()
            if (working) {
                Box(Modifier.fillMaxWidth().heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                    JellyfinSpinner()
                }
            } else {
                AlertAction(
                    label = stringResource(R.string.sign_in),
                    emphasised = true,
                    enabled = canSignIn,
                    onClick = { signIn() },
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.jellyfin_quick_connect),
                    emphasised = false,
                    enabled = address.isNotBlank(),
                    onClick = { JellyfinAuth.quickConnect(address) },
                )
            }
        }
    }
}

/** Which music libraries to read: a tick on each; all, or none, means every one. */
@Composable
private fun LibrariesAlert(step: JellyfinAuth.Step.PickLibraries) {
    var chosen by remember(step) {
        mutableStateOf(if (step.chosen.isEmpty()) step.views.map { it.id }.toSet() else step.chosen)
    }
    GlassAlert(
        title = stringResource(R.string.jellyfin_libraries),
        onDismiss = { JellyfinAuth.pickLibraries(step.views, chosen) },
    ) {
        val ink = LocalContentColor.current
        step.views.forEachIndexed { index, view ->
            if (index > 0) AlertRule()
            val on = view.id in chosen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { chosen = if (on) chosen - view.id else chosen + view.id }
                    .padding(horizontal = 8.dp),
            ) {
                Text(
                    text = view.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ink,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.size(22.dp)) {
                    if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun AlertBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
        color = LocalContentColor.current,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    )
}

@Composable
private fun problemText(step: JellyfinAuth.Step.Failed): String = when (step.problem) {
    JellyfinAuth.Problem.BAD_ADDRESS -> stringResource(R.string.jellyfin_bad_address)
    JellyfinAuth.Problem.NO_SERVER -> stringResource(R.string.jellyfin_no_server)
    JellyfinAuth.Problem.BAD_LOGIN -> stringResource(R.string.jellyfin_bad_login)
    JellyfinAuth.Problem.QUICK_CONNECT_OFF -> stringResource(R.string.jellyfin_quick_connect_off)
    JellyfinAuth.Problem.NO_MUSIC -> stringResource(R.string.jellyfin_no_music)
    JellyfinAuth.Problem.OTHER -> stringResource(R.string.jellyfin_failed, step.detail)
}
