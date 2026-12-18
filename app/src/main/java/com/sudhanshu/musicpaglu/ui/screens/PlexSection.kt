package com.sudhanshu.musicpaglu.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.PlexAuth
import com.sudhanshu.musicpaglu.data.plex.PlexLibrary
import com.sudhanshu.musicpaglu.data.plex.PlexMatchScan
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import com.sudhanshu.musicpaglu.ui.components.AlertAction
import com.sudhanshu.musicpaglu.ui.components.AlertRule
import com.sudhanshu.musicpaglu.ui.components.GlassAlert
import com.sudhanshu.musicpaglu.ui.components.SlideDownBottomSheet

/**
 * The Plex card in Accounts and Integrations: sign-in (a PIN, confirmed on
 * plex.tv in the browser), the server and music library read, the scan that
 * matches the library's songs to YouTube Music, and the songs it found no
 * match for. Holds its own pickers and sheets, so the screen around it only
 * places it.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun PlexSection() {
    val context = LocalContext.current
    val signedIn by PlexStore.signedIn.collectAsStateWithLifecycle()
    val choice by PlexStore.choice.collectAsStateWithLifecycle()
    val step by PlexAuth.step.collectAsStateWithLifecycle()
    val scan by PlexMatchScan.state.collectAsStateWithLifecycle()
    val unmatched by PlexMatchScan.unmatched.collectAsStateWithLifecycle()
    val links by LocalLinks.links.collectAsStateWithLifecycle()
    val version by PlexLibrary.version.collectAsStateWithLifecycle()
    var showUnmatched by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<Song?>(null) }

    // Songs matched by hand from a song's own menu are off the list too.
    val stillUnmatched = remember(unmatched, links) { unmatched.count { it.k !in links } }
    val matchedCount = remember(links, version, choice, scan.running) {
        PlexLibrary.songsInHand().count { song -> song.localUri?.let { it in links } == true }
    }
    val libraryCount = remember(version, choice, scan.running) { PlexLibrary.songsInHand().size }

    PlexStepAlerts(step)

    SettingsGroup(header = stringResource(R.string.plex_section), headerBadge = { BetaChip() }) {
        val busy = step is PlexAuth.Step.Waiting || step is PlexAuth.Step.Working
        if (!signedIn) {
            SettingsRow(
                iconPainter = painterResource(R.drawable.ic_plex),
                title = stringResource(R.string.plex),
                subtitle = when (step) {
                    is PlexAuth.Step.Waiting -> stringResource(R.string.plex_waiting)
                    PlexAuth.Step.Working -> stringResource(R.string.plex_working)
                    else -> stringResource(R.string.tap_to_sign_in)
                },
                trailing = if (busy) {
                    { Spinner() }
                } else {
                    null
                },
                onClick = {
                    if (busy) {
                        PlexAuth.cancel()
                    } else {
                        PlexAuth.start { url ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                    }
                },
            )
            return@SettingsGroup
        }
        val current = choice
        SettingsRow(
            iconPainter = painterResource(R.drawable.ic_plex),
            title = stringResource(R.string.plex_server),
            subtitle = when {
                busy -> stringResource(R.string.plex_working)
                current != null -> listOf(current.serverName, current.sectionTitle)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                else -> stringResource(R.string.plex_choose_server)
            },
            trailing = if (busy) {
                { Spinner() }
            } else {
                { Chevron() }
            },
            onClick = { if (!busy) PlexAuth.chooseServer() },
        )
        if (current != null) {
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Link,
                title = stringResource(R.string.plex_match),
                subtitle = when {
                    scan.running && scan.total > 0 ->
                        stringResource(R.string.match_files_progress, scan.checked, scan.total)
                    scan.running -> stringResource(R.string.plex_working)
                    scan.failed -> stringResource(R.string.match_files_failed)
                    scan.noLibrary -> stringResource(R.string.plex_match_no_library)
                    scan.finished && scan.total == 0 -> stringResource(R.string.plex_match_none)
                    scan.finished -> stringResource(R.string.plex_match_result, scan.matched, scan.noMatch)
                    libraryCount > 0 -> stringResource(R.string.plex_matched_count, matchedCount, libraryCount)
                    else -> stringResource(R.string.plex_match_subtitle)
                },
                trailing = if (scan.running) {
                    { Spinner() }
                } else {
                    null
                },
                onClick = { if (scan.running) PlexMatchScan.stop() else PlexMatchScan.start() },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.FilterAlt,
                title = stringResource(R.string.plex_unmatched),
                value = stillUnmatched.toString(),
                trailing = { Chevron() },
                onClick = { showUnmatched = true },
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        DestructiveRow(
            label = stringResource(R.string.sign_out),
            danger = true,
            onClick = { PlexAuth.signOut() },
        )
    }

    if (showUnmatched) {
        SlideDownBottomSheet(
            onDismissRequest = { showUnmatched = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            com.sudhanshu.musicpaglu.ui.components.PlexUnmatchedSheet(onPick = { picking = it })
        }
    }
    picking?.let { song ->
        SlideDownBottomSheet(
            onDismissRequest = { picking = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            com.sudhanshu.musicpaglu.ui.components.PlexMatchPickSheet(song = song, onDone = { picking = null })
        }
    }
}

@Composable
private fun Spinner() {
    CircularProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        strokeWidth = 2.dp,
        modifier = Modifier.size(20.dp),
    )
}

/** The sign-in's questions (which server, which library) and what went wrong, as alerts. */
@Composable
private fun PlexStepAlerts(step: PlexAuth.Step) {
    when (step) {
        is PlexAuth.Step.PickServer -> GlassAlert(
            title = stringResource(R.string.plex_choose_server),
            onDismiss = PlexAuth::dismiss,
        ) {
            step.servers.forEachIndexed { index, server ->
                if (index > 0) AlertRule()
                AlertAction(label = server.name, emphasised = index == 0, onClick = { PlexAuth.pickServer(server) })
            }
        }
        is PlexAuth.Step.PickLibrary -> GlassAlert(
            title = stringResource(R.string.plex_choose_library),
            onDismiss = PlexAuth::dismiss,
        ) {
            step.sections.forEachIndexed { index, section ->
                if (index > 0) AlertRule()
                AlertAction(label = section.title, emphasised = index == 0, onClick = { PlexAuth.pickLibrary(section) })
            }
        }
        PlexAuth.Step.NoServers -> PlexMessage(stringResource(R.string.plex_no_servers))
        is PlexAuth.Step.NoMusic -> PlexMessage(stringResource(R.string.plex_no_music, step.serverName))
        is PlexAuth.Step.Failed -> PlexMessage(stringResource(R.string.plex_failed, step.message))
        else -> Unit
    }
}

@Composable
private fun PlexMessage(text: String) {
    GlassAlert(title = stringResource(R.string.plex), onDismiss = PlexAuth::dismiss) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
            color = LocalContentColor.current,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
        AlertRule()
        AlertAction(label = stringResource(android.R.string.ok), emphasised = true, onClick = PlexAuth::dismiss)
    }
}
