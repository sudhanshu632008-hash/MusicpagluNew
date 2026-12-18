package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistCopy
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLink
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLinks
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistSync
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.data.playlistsync.SyncSides
import com.sudhanshu.musicpaglu.data.playlistsync.syncSides
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import kotlinx.coroutines.CancellationException

/** A song with no match, being picked by hand: [toYouTube] is the side that lacks it. */
private data class Picking(val youTubeId: String, val service: SyncService, val toYouTube: Boolean, val song: Song)

/** What [PlaylistSync.read] gave: the YouTube Music songs, and the copy's. */
private typealias Read = Result<Pair<List<Song>, List<Song>>>

/**
 * The sync page of a playlist, over whatever is open: how far a copy has got,
 * then for each service the songs that are synced and those with no match,
 * which can be looked for again or picked by hand.
 */
@Composable
internal fun PlaylistSyncPage(open: PlaylistSync.Page?) {
    // Kept for the way out, after the page has been closed.
    var last by remember { mutableStateOf<PlaylistSync.Page?>(null) }
    SideEffect { if (open != null) last = open }
    BackHandler(enabled = open != null) { PlaylistSync.page.value = null }
    AnimatedVisibility(
        visible = open != null,
        enter = fadeIn() + slideInVertically { it / 12 },
        exit = fadeOut(),
    ) {
        val page = open ?: last ?: return@AnimatedVisibility
        key(page) { SyncPageBody(page) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SyncPageBody(page: PlaylistSync.Page) {
    val links by PlaylistLinks.links.collectAsStateWithLifecycle()
    val copyingPage by PlaylistSync.copyingPage.collectAsStateWithLifecycle()
    val progress by PlaylistSync.progress.collectAsStateWithLifecycle()
    val searching by PlaylistSync.searching.collectAsStateWithLifecycle()
    val link = page.linkIn(links)
    val copying = copyingPage == page

    // A copy that made nothing, or a sync that was stopped, leaves nothing to show.
    LaunchedEffect(link == null, copying) {
        if (page.linkIn(PlaylistLinks.links.value) == null && PlaylistSync.copyingPage.value != page &&
            PlaylistSync.page.value == page
        ) {
            PlaylistSync.page.value = null
        }
    }

    val reads = remember { mutableStateMapOf<SyncService, Read>() }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(link?.copies?.map { it.service }, copying, attempt) {
        if (copying) return@LaunchedEffect
        val current = page.linkIn(PlaylistLinks.links.value) ?: return@LaunchedEffect
        current.copies.forEach { copy ->
            if (reads[copy.service]?.isSuccess != true) reads.remove(copy.service)
            reads[copy.service] = try {
                Result.success(PlaylistSync.read(current, copy))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    var picking by remember { mutableStateOf<Picking?>(null) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Nothing reaches the page underneath.
            .pointerInput(Unit) {},
    ) {
        LazyColumn(
            // Rows scroll away below the status bar, not under its clock.
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().widthIn(max = 720.dp).fillMaxHeight().fillMaxWidth(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "title") {
                IconButton(onClick = { PlaylistSync.page.value = null }, modifier = Modifier.padding(start = 8.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 4.dp)) {
                    Text(
                        text = stringResource(R.string.sync_page_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = page.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (copying) {
                item(key = "progress") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val running = progress
                        Text(
                            text = if (running == null) {
                                stringResource(R.string.sync_started)
                            } else {
                                stringResource(R.string.sync_progress, running.service.label, running.done, running.total)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (running == null) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(
                                progress = { running.done.toFloat() / running.total.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else if (link != null) {
                link.copies.forEach { copy ->
                    val read = reads[copy.service]
                    val sides = read?.getOrNull()?.let { syncSides(copy.tracks, it.first, it.second) }
                    copySection(
                        link = link,
                        copy = copy,
                        name = page.name,
                        loading = read == null,
                        sides = sides,
                        searching = searching,
                        onReload = { attempt++ },
                        onPick = { picking = it },
                    )
                }
                // Where a YouTube Music playlist is synced to is chosen from here once it is synced.
                if (page.youTubeId != null) {
                    item(key = "services") {
                        TextButton(
                            onClick = { PlaylistSync.choosing.value = PlaylistSync.Choosing("VL${link.youTubeId}", page.name) },
                            modifier = Modifier.padding(start = PAGE_GUTTER - 12.dp, top = 12.dp),
                        ) {
                            Text(stringResource(R.string.sync_change_services))
                        }
                    }
                }
            }
        }
    }

    picking?.let { asked ->
        val side = if (asked.toYouTube) SyncService.YOUTUBE_MUSIC else asked.service
        val target = remember(asked) { PlaylistSync.target(side) }
        // A YouTube video can stand in for a song YouTube Music does not have.
        val videoSearch: (suspend (String) -> Result<List<Song>>)? =
            if (asked.toYouTube) YtMusicRepository::searchVideos else null
        SlideDownBottomSheet(
            onDismissRequest = { picking = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            MatchPickSheet(
                song = asked.song,
                service = side.label,
                videoSearch = videoSearch,
                search = { query ->
                    try {
                        Result.success(target.search(query))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                },
            ) { picked ->
                PlaylistSync.pick(asked.youTubeId, asked.service, target, asked.song, picked)
                picking = null
            }
        }
    }
}

/** One service's part of the page: its totals, the songs with no match on either side, then the synced ones. */
private fun LazyListScope.copySection(
    link: PlaylistLink,
    copy: PlaylistCopy,
    name: String,
    loading: Boolean,
    sides: SyncSides?,
    searching: PlaylistSync.Searching?,
    onReload: () -> Unit,
    onPick: (Picking) -> Unit,
) {
    val service = copy.service
    item(key = "$service-head") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 8.dp, top = 20.dp),
        ) {
            val missing = sides?.let { it.notOnYouTube.size + it.notOnCopy.size } ?: 0
            Text(
                text = when {
                    sides == null -> service.label
                    missing > 0 -> stringResource(R.string.sync_done_missing, service.label, sides.synced.size, missing)
                    else -> stringResource(R.string.sync_done, service.label, sides.synced.size)
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { PlaylistSync.stopping.value = PlaylistSync.Stopping(link.youTubeId, service, name) }) {
                Text(stringResource(R.string.sync_stop))
            }
        }
    }
    if (sides == null) {
        item(key = "$service-wait") {
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    MatchSpinner(LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.sync_read_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onReload) { Text(stringResource(R.string.try_again)) }
                }
            }
        }
        return
    }
    listOf(true to sides.notOnYouTube, false to sides.notOnCopy).forEach { (toYouTube, songs) ->
        if (songs.isEmpty()) return@forEach
        val side = if (toYouTube) SyncService.YOUTUBE_MUSIC else service
        item(key = "$service-$toYouTube-missing") {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sync_not_found_on, side.label, songs.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    val here = searching?.takeIf {
                        it.youTubeId == link.youTubeId && it.service == service && it.toYouTube == toYouTube
                    }
                    TextButton(
                        enabled = searching == null,
                        onClick = { PlaylistSync.searchAgain(link.youTubeId, service, toYouTube, songs) },
                    ) {
                        Text(
                            if (here == null) {
                                stringResource(R.string.sync_search_again)
                            } else {
                                stringResource(R.string.sync_searching, (here.done + 1).coerceAtMost(here.total), here.total)
                            },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.sync_missing_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 4.dp),
                )
            }
        }
        items(songs, key = { "$service-$toYouTube-${it.videoId}" }) { song ->
            SyncSongRow(song) { onPick(Picking(link.youTubeId, service, toYouTube, song)) }
        }
    }
    if (sides.synced.isEmpty()) return
    item(key = "$service-synced") {
        Text(
            text = stringResource(R.string.sync_synced_count, sides.synced.size),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 20.dp, bottom = 4.dp),
        )
    }
    items(sides.synced, key = { "$service-synced-${it.videoId}" }) { song -> SyncSongRow(song, onClick = {}) }
}

@Composable
private fun SyncSongRow(song: Song, onClick: () -> Unit) {
    SongRow(
        song = song,
        onClick = onClick,
        showMore = false,
        showLiked = false,
        downloadedTint = null,
        rowBackground = Color.Transparent,
    )
}
