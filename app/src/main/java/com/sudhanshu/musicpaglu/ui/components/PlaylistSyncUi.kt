package com.sudhanshu.musicpaglu.ui.components

import com.sudhanshu.musicpaglu.data.spotify.SpotifyLibrary
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.playlistsync.linkTouching
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLinks
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistDeletion
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistSync
import com.sudhanshu.musicpaglu.data.playlistsync.ServicePlaylist
import com.sudhanshu.musicpaglu.data.playlistsync.ownsSpotifyPlaylist
import com.sudhanshu.musicpaglu.data.playlistsync.syncedWith
import com.sudhanshu.musicpaglu.data.playlistsync.youTubeKey
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylistsStore
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.data.playlistsync.linkOf
import dev.chrisbanes.haze.HazeState

/** The sync row of a playlist's menu: its words, and what it does. */
class SyncMenuRow(val label: String, val onClick: () -> Unit)

/**
 * The sync row for the playlist [browseId]: one of YouTube Music's is synced to
 * other services, one of Spotify's to YouTube Music. Null where neither can be.
 * [onDone] puts the menu away.
 */
@Composable
fun syncMenuRow(browseId: String?, title: String, youTubeSignedIn: Boolean, onDone: () -> Unit): SyncMenuRow? {
    val links by PlaylistLinks.links.collectAsStateWithLifecycle()
    val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    if (browseId == null) return null
    if (browseId.startsWith(SPOTIFY_PAGE_PREFIX)) {
        if (spotifyToken.isBlank()) return null
        if (links.linkTouching(browseId) != null) {
            return SyncMenuRow(stringResource(R.string.sync_details)) {
                onDone()
                PlaylistSync.page.value = PlaylistSync.Page(title, spotifyId = browseId.removePrefix(SPOTIFY_PAGE_PREFIX))
            }
        }
        if (!youTubeSignedIn) return null
        return SyncMenuRow(stringResource(R.string.sync_to_youtube)) {
            onDone()
            PlaylistSync.copyFromSpotify(browseId.removePrefix(SPOTIFY_PAGE_PREFIX), title)
        }
    }
    if (!youTubeSignedIn || !canSyncFromYouTube(browseId)) return null
    if (links.linkOf(browseId) != null) {
        return SyncMenuRow(stringResource(R.string.sync_details)) {
            onDone()
            PlaylistSync.page.value = PlaylistSync.Page(title, youTubeId = youTubeKey(browseId))
        }
    }
    return SyncMenuRow(stringResource(R.string.sync_playlist)) {
        onDone()
        PlaylistSync.choosing.value = PlaylistSync.Choosing(browseId, title)
    }
}

/**
 * Delete in the menu of the playlist [browseId], where it opens a window of
 * its own: a YouTube Music playlist of the account's ([ownYouTube]) that is
 * synced, or one the account made on Spotify. Null for every other, whose menu
 * asks by itself. [onDone] puts the menu away.
 */
@Composable
fun deleteWindowFor(browseId: String?, title: String, ownYouTube: Boolean, onDone: () -> Unit): (() -> Unit)? {
    val links by PlaylistLinks.links.collectAsStateWithLifecycle()
    val spotify by SpotifyPlaylistsStore.state.collectAsStateWithLifecycle()
    val spotifyName by PlaylistSync.spotifyName.collectAsStateWithLifecycle()
    val signIn by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val spotifyId = browseId?.takeIf { it.startsWith(SPOTIFY_PAGE_PREFIX) }?.removePrefix(SPOTIFY_PAGE_PREFIX)
    LaunchedEffect(spotifyId, signIn) { if (spotifyId != null) PlaylistSync.readSpotifyName() }
    val playlist = when {
        spotifyId != null -> {
            val owner = spotify.playlists.firstOrNull { it.id == spotifyId }?.owner
            val account = spotifyName?.takeIf { it.first == signIn }?.second
            ServicePlaylist(SyncService.SPOTIFY, spotifyId, title)
                .takeIf { ownsSpotifyPlaylist(spotifyId, owner, account) }
        }
        ownYouTube && browseId != null ->
            ServicePlaylist(SyncService.YOUTUBE_MUSIC, youTubeKey(browseId), title)
                .takeIf { links.syncedWith(it).isNotEmpty() }
        else -> null
    } ?: return null
    return {
        onDone()
        PlaylistSync.askToDelete(playlist)
    }
}

/** What a playlist page's sync button shows. */
enum class PageSyncState { OFF, COPYING, ON }

/** A playlist page's sync button: how it stands, and what a tap does. */
class PageSyncButton(val state: PageSyncState, val onClick: () -> Unit)

/**
 * The Spotify playlist behind the page [browseId] that can be synced, or null:
 * any other page, and Liked Songs, which can be copied but not synced. Pure.
 */
internal fun syncableSpotifyId(browseId: String?): String? =
    browseId?.takeIf { it.startsWith(SPOTIFY_PAGE_PREFIX) }
        ?.removePrefix(SPOTIFY_PAGE_PREFIX)
        ?.takeIf { it.isNotBlank() && it != SpotifyLibrary.LIKED_ID }

/**
 * The sync button of the Spotify playlist page [browseId], called [title]; null
 * where it has none. A tap starts the same sync the page's menu does; while it
 * runs and once synced, it opens the sync page.
 */
@Composable
fun rememberPageSync(browseId: String?, title: String): PageSyncButton? {
    val links by PlaylistLinks.links.collectAsStateWithLifecycle()
    val copyingPage by PlaylistSync.copyingPage.collectAsStateWithLifecycle()
    val signIn by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val spotifyId = syncableSpotifyId(browseId)
    if (spotifyId == null || signIn.isBlank()) return null
    val link = links.linkTouching(SPOTIFY_PAGE_PREFIX + spotifyId)
    val copying = copyingPage?.spotifyId == spotifyId
    val state = when {
        link != null -> PageSyncState.ON
        copying -> PageSyncState.COPYING
        else -> PageSyncState.OFF
    }
    return PageSyncButton(state) {
        when {
            link != null || copying -> PlaylistSync.page.value = PlaylistSync.Page(title, spotifyId = spotifyId)
            !PlaylistSync.target(SyncService.YOUTUBE_MUSIC).connected ->
                DialToast.makeText(context, R.string.sync_likes_sign_in, Toast.LENGTH_SHORT, ToastGlyph.INFO).show()
            else -> PlaylistSync.copyFromSpotify(spotifyId, title)
        }
    }
}

/** A playlist of YouTube Music's with a settled list of songs: not Liked Music, and not an endless mix. */
fun canSyncFromYouTube(browseId: String): Boolean =
    browseId.startsWith("VL") && browseId != "VLLM" && !browseId.startsWith("VLRD")

/**
 * The sync page and the windows of playlist sync: where to sync to, whether to
 * merge, how far a copy without a page has got, whether to stop a sync, and
 * what to delete.
 */
@Composable
fun PlaylistSyncHost(hazeState: HazeState) {
    val choosing by PlaylistSync.choosing.collectAsStateWithLifecycle()
    val question by PlaylistSync.question.collectAsStateWithLifecycle()
    val progress by PlaylistSync.progress.collectAsStateWithLifecycle()
    val deleting by PlaylistSync.deleting.collectAsStateWithLifecycle()
    val stopping by PlaylistSync.stopping.collectAsStateWithLifecycle()
    val page by PlaylistSync.page.collectAsStateWithLifecycle()
    val copyingPage by PlaylistSync.copyingPage.collectAsStateWithLifecycle()

    // First, so that every window below opens over it.
    PlaylistSyncPage(page)

    stopping?.let { asked ->
        key(asked) {
            val away = { PlaylistSync.stopping.value = null }
            BackHandler { away() }
            ConfirmationAlert(
                hazeState = hazeState,
                title = stringResource(R.string.sync_stop_title),
                description = stringResource(R.string.sync_stop_text, asked.name),
                confirmLabel = stringResource(R.string.yes),
                dismissLabel = stringResource(R.string.no),
                onConfirm = {
                    away()
                    PlaylistSync.stop(asked.youTubeId, asked.service)
                },
                onDismiss = away,
            )
        }
    }

    deleting?.let { asked ->
        key(asked) {
            BackHandler { PlaylistSync.deleting.value = null }
            DeletePlaylistAlert(hazeState, asked)
        }
    }

    choosing?.let { SyncDestinationsSheet(it, onDismiss = { PlaylistSync.choosing.value = null }) }

    // Put away, the copy carries on; the next one shows itself again.
    var hidden by remember { mutableStateOf(false) }
    LaunchedEffect(progress == null) { if (progress == null) hidden = false }
    val running = progress
    if (running != null && copyingPage == null && !hidden && question == null) {
        BackHandler { hidden = true }
        SyncProgressAlert(hazeState, running, onHide = { hidden = true })
    }

    question?.let { asked ->
        key(asked) {
            BackHandler { asked.answer.complete(false) }
            ConfirmationAlert(
                hazeState = hazeState,
                title = stringResource(R.string.sync_merge_title),
                description = stringResource(R.string.sync_merge_text, asked.service.label, asked.name),
                confirmLabel = stringResource(R.string.yes),
                dismissLabel = stringResource(R.string.no),
                onConfirm = { asked.answer.complete(true) },
                onDismiss = { asked.answer.complete(false) },
            )
        }
    }
}

/** "Delete playlist?", with a tick for each playlist synced with it. None is ticked until the user ticks it. */
@Composable
private fun DeletePlaylistAlert(hazeState: HazeState, asked: PlaylistDeletion) {
    var ticked by remember { mutableStateOf(emptySet<ServicePlaylist>()) }
    val away = { PlaylistSync.deleting.value = null }
    AlertScaffold(hazeState = hazeState, onDismiss = away) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.delete_playlist_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.delete_playlist_text, asked.playlist.name, asked.playlist.service.label),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        asked.synced.forEach { other ->
            val on = other in ticked
            AlertRule()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = on, role = Role.Checkbox) { ticked = if (it) ticked + other else ticked - other }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.delete_also_on, other.service.label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = other.name,
                        style = MaterialTheme.typography.bodySmall,
                        // The glass behind can be bright: the quieter text colour is lost on it.
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = if (on) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        AlertRule()
        val close = LocalAlertClose.current
        AlertAction(
            label = stringResource(R.string.delete),
            emphasised = true,
            destructive = true,
            onClick = {
                close {
                    away()
                    PlaylistSync.delete(asked.chosen(ticked))
                }
            },
        )
        AlertRule()
        AlertAction(label = stringResource(R.string.cancel), emphasised = false, onClick = { close(away) })
    }
}

@Composable
private fun SyncProgressAlert(hazeState: HazeState, running: PlaylistSync.Progress, onHide: () -> Unit) {
    AlertScaffold(hazeState = hazeState, onDismiss = onHide) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = running.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.sync_progress, running.service.label, running.done, running.total),
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            val share by animateFloatAsState(running.done.toFloat() / running.total.coerceAtLeast(1), label = "sync")
            LinearProgressIndicator(progress = { share }, modifier = Modifier.fillMaxWidth())
        }
        AlertRule()
        val close = LocalAlertClose.current
        AlertAction(label = stringResource(R.string.done), emphasised = true, onClick = { close(onHide) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SyncDestinationsSheet(choosing: PlaylistSync.Choosing, onDismiss: () -> Unit) {
    val links by PlaylistLinks.links.collectAsStateWithLifecycle()
    val synced = links.linkOf(choosing.browseId)?.copies?.mapTo(HashSet()) { it.service }.orEmpty()
    val destinations = remember(synced) {
        listOf(SyncService.SPOTIFY, SyncService.PLEX, SyncService.JELLYFIN)
            .filter { it in synced || PlaylistSync.target(it).connected }
    }
    var ticked by remember { mutableStateOf<Set<SyncService>>(synced) }

    SlideDownBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text(
                    text = stringResource(R.string.sync_playlist),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = choosing.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(if (destinations.isEmpty()) R.string.sync_no_destinations else R.string.sync_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            destinations.forEach { service ->
                val on = service in ticked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = on, role = Role.Checkbox) { ticked = if (it) ticked + service else ticked - service }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = service.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (service in synced) {
                            Text(
                                text = stringResource(R.string.sync_on),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        imageVector = if (on) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            if (destinations.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        (synced - ticked).forEach { PlaylistSync.stop(choosing.browseId, it) }
                        PlaylistSync.copyFromYouTube(
                            choosing.browseId,
                            choosing.name,
                            destinations.filter { it in ticked && it !in synced },
                        )
                        onDismiss()
                    },
                    enabled = ticked != synced,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                ) {
                    // Only unticking is saving a change; a new tick starts a copy.
                    Text(stringResource(if ((ticked - synced).isEmpty() && synced.isNotEmpty()) R.string.save else R.string.sync_playlist))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
