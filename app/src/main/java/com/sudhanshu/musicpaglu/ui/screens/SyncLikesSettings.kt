package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.LikesLibrarySync
import com.sudhanshu.musicpaglu.data.LikesMissed
import com.sudhanshu.musicpaglu.data.LikesSyncResults
import com.sudhanshu.musicpaglu.data.LikesToLibrary
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.ui.components.MatchPickSheet
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.SlideDownBottomSheet
import com.sudhanshu.musicpaglu.ui.components.SongRow
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint

/**
 * Miscellaneous's "Sync likes to library". Before the first sync a tap asks
 * once, then runs [LikesLibrarySync]. After it (or while it runs) a tap opens
 * the results page ([SyncLikesResultsSheet]): the counts, and the songs that
 * have no match, to pick by hand or to Rescan. The sync goes on when
 * Settings closes; the row shows it again when Settings opens.
 */
@Composable
internal fun SyncLikesToLibraryRow(title: String) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { LikesLibrarySync.init(context) }
    val state by LikesLibrarySync.state.collectAsStateWithLifecycle()
    val results by LikesLibrarySync.results.collectAsStateWithLifecycle()
    var confirming by rememberSaveable { mutableStateOf(false) }
    var showResults by rememberSaveable { mutableStateOf(false) }
    val kept = results
    SettingsRow(
        icon = Icons.Rounded.LibraryAdd,
        title = title,
        subtitle = stringResource(R.string.sync_likes_to_library_subtitle),
        subtitleContent = when {
            state.running -> {
                { StatusLines(runningLines(state)) }
            }
            state.end == LikesToLibrary.End.NOT_SIGNED_IN -> {
                { StatusLines(listOf(stringResource(R.string.sync_likes_sign_in))) }
            }
            kept != null -> {
                { StatusLines(listOf(endLine(kept.end), totalsLine(kept.totals))) }
            }
            else -> null
        },
        trailing = if (state.running) {
            { TextButton(onClick = LikesLibrarySync::cancel) { Text(stringResource(R.string.cancel)) } }
        } else {
            null
        },
        onClick = { if (state.running || kept != null) showResults = true else confirming = true },
    )
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(title) },
            text = { Text(stringResource(R.string.sync_likes_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    LikesLibrarySync.start(context)
                }) { Text(stringResource(R.string.sync_likes_start)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (showResults) {
        SyncLikesResultsPage(onDismiss = { showResults = false })
    }
}

/** The results page, and the pick sheet a tap on one of its songs opens. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SyncLikesResultsPage(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf<LikesMissed?>(null) }
    SlideDownBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        SyncLikesResultsSheet(onPick = { picking = it })
    }
    picking?.let { entry ->
        SlideDownBottomSheet(
            onDismissRequest = { picking = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            MatchPickSheet(song = rowSong(entry, subtitle = entry.artist)) { track ->
                LikesLibrarySync.pick(context, entry, track)
                picking = null
            }
        }
    }
}

/**
 * The last sync's results: what it did per source, and the songs it could
 * not add. A tap on a Spotify, Plex or Jellyfin song picks its match.
 * Rescan (top right) tries only these songs again; "Sync all likes again"
 * runs the whole sync.
 */
@Composable
private fun SyncLikesResultsSheet(onPick: (LikesMissed) -> Unit) {
    val context = LocalContext.current
    val state by LikesLibrarySync.state.collectAsStateWithLifecycle()
    val results by LikesLibrarySync.results.collectAsStateWithLifecycle()
    val accent = LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    val kept = results ?: LikesSyncResults()
    val missed = kept.missed

    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.sync_likes_results_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (state.running || missed.isNotEmpty()) {
                Text(
                    text = stringResource(if (state.running) R.string.cancel else R.string.plex_rescan),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    modifier = Modifier
                        .clickable {
                            if (state.running) LikesLibrarySync.cancel() else LikesLibrarySync.rescan(context)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
        val lines = if (state.running) {
            runningLines(state)
        } else {
            listOf(endLine(kept.end)) + kept.counts.map { (source, c) -> sourceLine(source.label, c) }
        }
        Column(Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 4.dp, bottom = 8.dp)) {
            StatusLines(lines)
        }
        if (!state.running) {
            Text(
                text = stringResource(R.string.sync_likes_sync_again),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                modifier = Modifier
                    .padding(start = PAGE_GUTTER - 12.dp)
                    .clickable { LikesLibrarySync.start(context) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
        // While a sync runs, an empty list says nothing yet: the sync is not done.
        if (missed.isNotEmpty() || !state.running) {
            Text(
                text = stringResource(if (missed.isEmpty()) R.string.sync_likes_results_empty else R.string.sync_likes_results_about),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 8.dp, bottom = 12.dp),
            )
        }
        if (missed.isNotEmpty()) {
            val noMatch = stringResource(R.string.sync_likes_missed_no_match)
            val failed = stringResource(R.string.sync_likes_missed_failed)
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                items(missed, key = { it.id }) { entry ->
                    val song = remember(entry) {
                        rowSong(
                            entry,
                            subtitle = listOf(entry.artist, entry.source.label, if (entry.failed) failed else noMatch)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                        )
                    }
                    SongRow(
                        song = song,
                        onClick = { if (entry.pickable && !state.running) onPick(entry) },
                        showMore = false,
                        showLiked = false,
                        downloadedTint = null,
                        rowBackground = Color.Transparent,
                    )
                }
            }
        }
    }
}

/** A list row for [entry]: its own names and cover, [subtitle] as the artist line. */
private fun rowSong(entry: LikesMissed, subtitle: String) = Song(
    videoId = entry.videoId ?: entry.songId ?: entry.id,
    title = entry.title,
    artist = subtitle,
    thumbnailUrl = entry.thumb,
    durationText = entry.durationText,
    albumName = entry.album,
)

@Composable
private fun runningLines(state: LikesToLibrary.State): List<String> {
    val source = state.source?.label
    val t = state.totals
    return listOf(
        when {
            state.step == LikesToLibrary.Step.WAITING -> stringResource(R.string.sync_likes_waiting)
            source == null -> stringResource(R.string.sync_likes_reading_library)
            state.step == LikesToLibrary.Step.CHECKING ->
                stringResource(R.string.sync_likes_checking, source, state.done, state.total)
            else -> stringResource(R.string.sync_likes_reading, source)
        },
        stringResource(R.string.sync_likes_totals, t.added, t.already, t.notFound, t.failed),
    )
}

@Composable
private fun endLine(end: LikesToLibrary.End?): String = stringResource(
    when (end) {
        LikesToLibrary.End.CANCELLED -> R.string.sync_likes_cancelled
        LikesToLibrary.End.TOO_MANY_ERRORS -> R.string.sync_likes_too_many_errors
        LikesToLibrary.End.NOT_SIGNED_IN -> R.string.sync_likes_sign_in
        else -> R.string.sync_likes_done
    },
)

@Composable
private fun totalsLine(t: LikesToLibrary.Count): String =
    stringResource(R.string.sync_likes_totals, t.added, t.already, t.notFound, t.failed)

@Composable
private fun sourceLine(label: String, c: LikesToLibrary.Count): String =
    if (c.readFailed) {
        stringResource(R.string.sync_likes_source_read_failed, label)
    } else {
        stringResource(R.string.sync_likes_source_result, label, c.added, c.already, c.notFound, c.failed)
    }

@Composable
private fun StatusLines(lines: List<String>) {
    Column {
        lines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
