package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.GridSize
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.data.settings.rememberPlaylistsGridSize
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylistsStore
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The Playlists page's top right, where the ⋯ goes on the other pages: the
 * filter that picks whose playlists the page shows, then the grid's thumbnail
 * size, one tap switching between small (three across on a phone) and large
 * (two across); the glyph shows the layout a tap gives.
 */

/** Whose playlists the Playlists page shows, in the order the filter lists them. */
enum class PlaylistsFilter { ALL, YOUTUBE_MUSIC, SPOTIFY, PLEX, JELLYFIN, LOCAL }

/** The filters offered: Spotify once signed in, Plex and Jellyfin once connected, the rest always. Pure. */
internal fun playlistsFilterChoices(spotify: Boolean, plex: Boolean, jellyfin: Boolean): List<PlaylistsFilter> =
    PlaylistsFilter.entries.filter {
        when (it) {
            PlaylistsFilter.SPOTIFY -> spotify
            PlaylistsFilter.PLEX -> plex
            PlaylistsFilter.JELLYFIN -> jellyfin
            PlaylistsFilter.ALL, PlaylistsFilter.YOUTUBE_MUSIC, PlaylistsFilter.LOCAL -> true
        }
    }

/** [chosen], or All where its account is not among the [choices] any more. Pure. */
internal fun effectivePlaylistsFilter(chosen: PlaylistsFilter, choices: List<PlaylistsFilter>): PlaylistsFilter =
    if (chosen in choices) chosen else PlaylistsFilter.ALL

/** Whether Spotify is signed in: its web player cookie is there. */
@Composable
fun spotifySignedIn(): Boolean = AppSettings.spotifySpdcToken.collectAsStateWithLifecycle().value.isNotBlank()

/**
 * The Playlists page's filter. Held for the session only: the app starts on All.
 */
object PlaylistsSource {
    var chosen by mutableStateOf(PlaylistsFilter.ALL)

    /** Whether the filter's menu is open. */
    var menuOpen by mutableStateOf(false)

    /** What the page shows now, for code outside composition; in it, [rememberPlaylistsFilter]. */
    val showing: PlaylistsFilter
        get() = effectivePlaylistsFilter(
            chosen,
            playlistsFilterChoices(
                spotify = AppSettings.spotifySpdcToken.value.isNotBlank(),
                plex = PlexStore.choice.value != null,
                jellyfin = JellyfinStore.choice.value != null,
            ),
        )

    val isFiltered: Boolean get() = showing != PlaylistsFilter.ALL

    /** Back to All. */
    fun reset() {
        chosen = PlaylistsFilter.ALL
    }

    /** The drag of a pull-down on the Spotify view; the page's heading shows it. */
    @OptIn(ExperimentalMaterial3Api::class)
    val pull = PullToRefreshState()

    /** How far the Spotify view is pulled down; 0 when it is not up. */
    @OptIn(ExperimentalMaterial3Api::class)
    fun pullFraction(): Float = if (showing == PlaylistsFilter.SPOTIFY) pull.distanceFraction else 0f
}

/** The filters the menu offers now. */
@Composable
fun rememberPlaylistsFilterChoices(): List<PlaylistsFilter> {
    val spotify = spotifySignedIn()
    val plex by PlexStore.choice.collectAsStateWithLifecycle()
    val jellyfin by JellyfinStore.choice.collectAsStateWithLifecycle()
    return playlistsFilterChoices(spotify, plex != null, jellyfin != null)
}

/** What the Playlists page shows now. */
@Composable
fun rememberPlaylistsFilter(): PlaylistsFilter =
    effectivePlaylistsFilter(PlaylistsSource.chosen, rememberPlaylistsFilterChoices())

/** Whether a pull-down refresh of the Spotify view is running. */
@Composable
fun playlistsSpotifyRefreshing(): Boolean {
    val pulled by remember { SpotifyPlaylistsStore.state.map { it.pulled }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(false)
    return pulled && rememberPlaylistsFilter() == PlaylistsFilter.SPOTIFY
}

/** The Playlists page's heading: [label], or the name of the one service the page shows. */
@Composable
fun playlistsHeading(label: String): String = when (rememberPlaylistsFilter()) {
    PlaylistsFilter.SPOTIFY -> stringResource(R.string.spotify)
    PlaylistsFilter.PLEX -> stringResource(R.string.plex)
    PlaylistsFilter.JELLYFIN -> stringResource(R.string.jellyfin)
    // "YouTube Music" is too long beside the buttons: its mark says it.
    PlaylistsFilter.ALL, PlaylistsFilter.YOUTUBE_MUSIC, PlaylistsFilter.LOCAL -> label
}

/** The mark beside the heading, as the Library's heading has it. Spotify keeps the app's own. */
@Composable
fun playlistsHeadingMark(): LibrarySource = when (rememberPlaylistsFilter()) {
    PlaylistsFilter.YOUTUBE_MUSIC -> LibrarySource.YOUTUBE_MUSIC
    PlaylistsFilter.LOCAL -> LibrarySource.LOCAL
    PlaylistsFilter.PLEX -> LibrarySource.PLEX
    PlaylistsFilter.JELLYFIN -> LibrarySource.JELLYFIN
    PlaylistsFilter.ALL, PlaylistsFilter.SPOTIFY -> LibrarySource.ALL
}

/** The Playlists page's body for the filter picked, one fading into the next. */
@Composable
fun PlaylistsPageSwitch(
    spotify: @Composable () -> Unit,
    server: @Composable (LibrarySource) -> Unit,
    own: @Composable (PlaylistsFilter) -> Unit,
) {
    Crossfade(targetState = rememberPlaylistsFilter(), label = "playlistsSource") { filter ->
        when (filter) {
            PlaylistsFilter.SPOTIFY -> spotify()
            PlaylistsFilter.PLEX -> server(LibrarySource.PLEX)
            PlaylistsFilter.JELLYFIN -> server(LibrarySource.JELLYFIN)
            PlaylistsFilter.ALL, PlaylistsFilter.YOUTUBE_MUSIC, PlaylistsFilter.LOCAL -> own(filter)
        }
    }
}

/** The buttons themselves: the filter left of the columns toggle. */
@Composable
fun PlaylistsTopActions() {
    val ink = MaterialTheme.colorScheme.onSurface
    val haptics = com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics()
    val filtered = rememberPlaylistsFilter() != PlaylistsFilter.ALL
    IconButton(onClick = {
        haptics.play(com.sudhanshu.musicpaglu.ui.haptics.Haptic.Select)
        PlaylistsSource.menuOpen = true
    }) {
        Icon(
            androidx.compose.material.icons.Icons.Rounded.FilterList,
            contentDescription = stringResource(R.string.choose_library),
            // In the page's accent while only some of the playlists are on screen.
            tint = if (filtered) pageAccent() else ink,
        )
    }
    val next = rememberPlaylistsGridSize().other
    IconButton(onClick = {
        haptics.play(com.sudhanshu.musicpaglu.ui.haptics.Haptic.Select)
        CustomizationSettings.setPlaylistsGridColumns(next.columns)
    }) {
        // The layout a tap gives: four big squares for large, nine small ones for small.
        Crossfade(targetState = next, label = "gridSize") { target ->
            Icon(
                if (target == GridSize.LARGE) BitChordIcons.GridView else androidx.compose.material.icons.Icons.Rounded.Apps,
                contentDescription = stringResource(
                    if (target == GridSize.LARGE) R.string.grid_show_large else R.string.grid_show_small,
                ),
                tint = ink,
            )
        }
    }
}
