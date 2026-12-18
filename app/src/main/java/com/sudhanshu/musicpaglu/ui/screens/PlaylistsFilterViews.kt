package com.sudhanshu.musicpaglu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.plex.PlexLibrary
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.sharedui.resources.Res
import com.sudhanshu.musicpaglu.sharedui.resources.spotify_logo
import com.sudhanshu.musicpaglu.ui.components.PlaylistsFilter
import com.sudhanshu.musicpaglu.ui.components.PlaylistsSource
import com.sudhanshu.musicpaglu.ui.components.pageAccent
import com.sudhanshu.musicpaglu.ui.components.rememberPlaylistsFilter
import com.sudhanshu.musicpaglu.ui.components.rememberPlaylistsFilterChoices
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CancellationException

/**
 * What the Playlists page's filter button opens: the Library's own menu (see
 * [LibraryMenu]), with a row for each service whose playlists the page can show.
 */
@Composable
fun PlaylistsFilterMenu(signedIn: Boolean, hazeState: HazeState) {
    BackHandler(enabled = PlaylistsSource.menuOpen) { PlaylistsSource.menuOpen = false }
    val selected = rememberPlaylistsFilter()
    val choices = rememberPlaylistsFilterChoices()
    val plex by PlexStore.choice.collectAsStateWithLifecycle()
    val jellyfin by JellyfinStore.choice.collectAsStateWithLifecycle()
    val accent = pageAccent()
    GlassMenuPanel(visible = PlaylistsSource.menuOpen, hazeState = hazeState, onDismiss = { PlaylistsSource.menuOpen = false }) {
        MenuHeading(stringResource(R.string.choose_library))
        choices.forEach { filter ->
            val tint = if (filter == selected) accent else LocalContentColor.current
            SourceMenuRow(
                icon = { PlaylistsFilterIcon(filter, tint, Modifier.size(26.dp)) },
                label = filter.label(),
                subtitle = when (filter) {
                    PlaylistsFilter.ALL -> stringResource(R.string.playlists_filter_all_subtitle)
                    PlaylistsFilter.YOUTUBE_MUSIC -> stringResource(
                        if (signedIn) {
                            R.string.library_source_youtube_music_subtitle
                        } else {
                            R.string.library_source_youtube_music_signed_out
                        },
                    )
                    PlaylistsFilter.SPOTIFY -> stringResource(R.string.playlists_filter_spotify_subtitle)
                    PlaylistsFilter.PLEX -> plex?.serverName ?: stringResource(R.string.plex_library_subtitle)
                    PlaylistsFilter.JELLYFIN -> jellyfin?.serverName ?: stringResource(R.string.jellyfin_library_subtitle)
                    PlaylistsFilter.LOCAL -> stringResource(R.string.library_source_local_subtitle)
                },
                selected = filter == selected,
                accent = accent,
                onClick = {
                    PlaylistsSource.chosen = filter
                    PlaylistsSource.menuOpen = false
                },
            )
        }
    }
}

/** The library this filter shows the playlists of; null for Spotify, which is not one of the Library's. */
private val PlaylistsFilter.librarySource: LibrarySource?
    get() = when (this) {
        PlaylistsFilter.ALL -> LibrarySource.ALL
        PlaylistsFilter.YOUTUBE_MUSIC -> LibrarySource.YOUTUBE_MUSIC
        PlaylistsFilter.PLEX -> LibrarySource.PLEX
        PlaylistsFilter.JELLYFIN -> LibrarySource.JELLYFIN
        PlaylistsFilter.LOCAL -> LibrarySource.LOCAL
        PlaylistsFilter.SPOTIFY -> null
    }

@Composable
private fun PlaylistsFilter.label(): String = librarySource?.label() ?: stringResource(R.string.spotify)

@Composable
private fun PlaylistsFilterIcon(filter: PlaylistsFilter, tint: Color, modifier: Modifier) {
    val source = filter.librarySource
    if (source != null) {
        LibrarySourceIcon(source = source, tint = tint, modifier = modifier)
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(
                painter = org.jetbrains.compose.resources.painterResource(Res.drawable.spotify_logo),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * A Plex or Jellyfin server's playlists in the Playlists page's grid. Those in
 * hand are up at once, and the server is asked again each time the view opens.
 */
@Composable
fun ServerPlaylistsGrid(
    source: LibrarySource,
    columns: Int,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val items = libraryPlaylistItems(source, emptyList(), emptyList())
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(source, attempt) {
        loading = true
        failed = false
        try {
            if (source == LibrarySource.PLEX) PlexLibrary.loadPlaylists() else JellyfinLibrary.loadPlaylists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
        loading = false
    }
    if (items.isEmpty()) {
        Box(modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator()
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = stringResource(if (failed) R.string.couldnt_load_tracks else R.string.library_source_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (failed) TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.retry)) }
                }
            }
        }
        return
    }
    LibraryGridPage(
        shelf = HomeShelf(source.label(), items),
        gridState = rememberLazyGridState(),
        onItemClick = onItemClick,
        onItemLongPress = onItemLongPress,
        contentPadding = contentPadding,
        columns = columns,
        modifier = modifier,
    )
}

/** The Playlists page with nothing in the filter picked. */
@Composable
fun NoPlaylists(contentPadding: PaddingValues) {
    Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.library_source_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
