package com.sudhanshu.musicpaglu.ui.screens

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLink
import com.sudhanshu.musicpaglu.data.playlistsync.PlaylistLinks
import com.sudhanshu.musicpaglu.data.playlistsync.SyncService
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.plex.PlexLibrary
import com.sudhanshu.musicpaglu.data.plex.PlexStore
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylistsStore
import com.sudhanshu.musicpaglu.ui.components.PlaylistsFilter
import com.sudhanshu.musicpaglu.ui.components.rememberPlaylistsFilter
import kotlinx.coroutines.CancellationException

/** The playlists the Playlists page shows now, for the filter picked. */
@Composable
fun rememberPlaylistsOnPage(shelves: List<HomeShelf>, device: List<ShelfItem>): List<ShelfItem> =
    when (val filter = rememberPlaylistsFilter()) {
        PlaylistsFilter.SPOTIFY -> {
            val kept by SpotifyPlaylistsStore.state.collectAsStateWithLifecycle()
            val spotify = stringResource(R.string.spotify)
            remember(kept.playlists, spotify) { kept.playlists.map { it.toShelfItem(spotify) } }
        }
        PlaylistsFilter.PLEX -> libraryPlaylistItems(LibrarySource.PLEX, emptyList(), emptyList())
        PlaylistsFilter.JELLYFIN -> libraryPlaylistItems(LibrarySource.JELLYFIN, emptyList(), emptyList())
        PlaylistsFilter.ALL, PlaylistsFilter.YOUTUBE_MUSIC, PlaylistsFilter.LOCAL ->
            rememberOwnPlaylists(shelves, device, filter)
    }

/**
 * The playlists of the page's own grid, for [filter]. All has every service's:
 * the account's on YouTube Music (from the library's [shelves]), this device's
 * ([device]), Spotify's and those of the Plex and Jellyfin servers, with one
 * card for playlists that are synced with each other. YouTube Music and Local
 * have their own part of it.
 */
@Composable
fun rememberOwnPlaylists(shelves: List<HomeShelf>, device: List<ShelfItem>, filter: PlaylistsFilter): List<ShelfItem> {
    val youTube = remember(shelves) { musicPlaylists(shelves) }
    if (filter != PlaylistsFilter.ALL) {
        return remember(youTube, device, filter) { ownPlaylists(filter, youTube, device, emptyList()) }
    }
    val others = rememberOtherServicesPlaylists()
    val links by PlaylistLinks.links.collectAsStateWithLifecycle()
    val pinned by AppSettings.pinnedPlaylists.collectAsStateWithLifecycle()
    val plex by PlexStore.choice.collectAsStateWithLifecycle()
    val jellyfin by JellyfinStore.choice.collectAsStateWithLifecycle()
    return remember(youTube, device, others, links, pinned, plex, jellyfin) {
        oneCardEach(
            ownPlaylists(filter, youTube, device, others),
            links,
            pinned,
            plexServer = PlexStore.serverId.orEmpty(),
            jellyfinServer = JellyfinStore.serverId.orEmpty(),
        )
    }
}

/** [rememberOwnPlaylists]'s choice of lists. Pure, for the tests. */
internal fun ownPlaylists(
    filter: PlaylistsFilter,
    youTube: List<ShelfItem>,
    device: List<ShelfItem>,
    otherServices: List<ShelfItem>,
): List<ShelfItem> = when (filter) {
    PlaylistsFilter.ALL -> youTube + device + otherServices
    PlaylistsFilter.YOUTUBE_MUSIC -> youTube
    PlaylistsFilter.LOCAL -> device
    // Their lists are not the page's own.
    PlaylistsFilter.SPOTIFY, PlaylistsFilter.PLEX, PlaylistsFilter.JELLYFIN -> emptyList()
}

/**
 * [items] with each card once, and one card only for playlists that [links]
 * keeps the same: the pinned one where one of them is pinned, else YouTube
 * Music's, else the first of Spotify's, Plex's and Jellyfin's. A copy on a
 * server other than the connected one is not the playlist of that id here. Pure.
 */
internal fun oneCardEach(
    items: List<ShelfItem>,
    links: List<PlaylistLink>,
    pinned: List<String>,
    plexServer: String,
    jellyfinServer: String,
): List<ShelfItem> {
    val cards = items.distinctBy { it.browseId ?: it.title }
    val onPage = cards.mapNotNullTo(HashSet()) { it.browseId }
    // Two links that share a playlist are one group.
    var groups = emptyList<List<String>>()
    for (link in links) {
        val ids = link.pageIds(plexServer, jellyfinServer).filter { it in onPage }
        if (ids.isEmpty()) continue
        val (joined, apart) = groups.partition { group -> group.any { it in ids } }
        groups = apart + listOf((joined.flatten() + ids).distinct())
    }
    val hidden = groups.flatMapTo(HashSet()) { group ->
        group - (pinned.firstOrNull { it in group } ?: group.minBy(::serviceRank))
    }
    return cards.filterNot { it.browseId in hidden }
}

/** The page ids of the playlists a link keeps the same. */
private fun PlaylistLink.pageIds(plexServer: String, jellyfinServer: String): List<String> =
    listOf("VL$youTubeId") + copies.mapNotNull { copy ->
        when (copy.service) {
            SyncService.YOUTUBE_MUSIC -> "VL" + copy.playlistId
            SyncService.SPOTIFY -> SPOTIFY_PAGE_PREFIX + copy.playlistId
            SyncService.PLEX -> PlexConfig.playlistPageId(copy.playlistId)
                .takeIf { copy.server.isEmpty() || copy.server == plexServer }
            SyncService.JELLYFIN -> JellyfinConfig.playlistPageId(copy.playlistId)
                .takeIf { copy.server.isEmpty() || copy.server == jellyfinServer }
        }
    }

/** Which of a synced group's cards stands for it: the lowest. */
private fun serviceRank(pageId: String): Int = when {
    pageId.startsWith(SPOTIFY_PAGE_PREFIX) -> 1
    pageId.startsWith(PlexConfig.PLAYLIST_PREFIX) -> 2
    pageId.startsWith(JellyfinConfig.PLAYLIST_PREFIX) -> 3
    else -> 0
}

/**
 * The playlists of the services beside YouTube Music, for All: Spotify's (with
 * those pinned, which are there even before Spotify has answered) and the Plex
 * and Jellyfin servers'. The lists in hand are up at once, and each service is
 * asked again behind them, so a slow one holds nothing back.
 */
@Composable
private fun rememberOtherServicesPlaylists(): List<ShelfItem> {
    AskOtherServices()
    val pinned by AppSettings.pinnedPlaylists.collectAsStateWithLifecycle()
    val saved by AppSettings.pinnedSpotifyPlaylists.collectAsStateWithLifecycle()
    val kept by SpotifyPlaylistsStore.state.collectAsStateWithLifecycle()
    val spotify = stringResource(R.string.spotify)
    val spotifyCards = remember(pinned, saved, kept.playlists, spotify) {
        (kept.playlists.map { it.toShelfItem(spotify) } + pinnedSpotifyCards(pinned, saved, kept.playlists, spotify))
            .distinctBy { it.browseId }
    }
    val plex by PlexStore.choice.collectAsStateWithLifecycle()
    val jellyfin by JellyfinStore.choice.collectAsStateWithLifecycle()
    val plexCards = if (plex != null) libraryPlaylistItems(LibrarySource.PLEX, emptyList(), emptyList()) else emptyList()
    val jellyfinCards =
        if (jellyfin != null) libraryPlaylistItems(LibrarySource.JELLYFIN, emptyList(), emptyList()) else emptyList()
    return spotifyCards + plexCards + jellyfinCards
}

/** How long All takes a service's list in hand as fresh. */
private const val FRESH_MS = 5 * 60_000L

/** When each service was last asked for All, by the sign-in or server asked. */
private val askedAt = HashMap<Any, Long>()

private fun due(key: Any): Boolean {
    val now = SystemClock.elapsedRealtime()
    if (askedAt[key]?.let { now - it < FRESH_MS } == true) return false
    askedAt[key] = now
    return true
}

/** Asks Spotify, Plex and Jellyfin for their playlists, each at most once in [FRESH_MS]. */
@Composable
private fun AskOtherServices() {
    val spotify by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val plex by PlexStore.choice.collectAsStateWithLifecycle()
    val jellyfin by JellyfinStore.choice.collectAsStateWithLifecycle()
    LaunchedEffect(spotify) {
        if (spotify.isNotBlank() && due("spotify:$spotify")) SpotifyPlaylistsStore.refresh()
    }
    LaunchedEffect(plex) { plex?.let { askServer(it) { PlexLibrary.loadPlaylists() } } }
    LaunchedEffect(jellyfin) { jellyfin?.let { askServer(it) { JellyfinLibrary.loadPlaylists() } } }
}

/** [load], when [server] is due. One that fails or is cut off is asked again the next time. */
private suspend fun askServer(server: Any, load: suspend () -> Unit) {
    if (!due(server)) return
    try {
        load()
    } catch (e: CancellationException) {
        askedAt.remove(server)
        throw e
    } catch (e: Exception) {
        // Its own filter says so and offers to try again; All goes on without it.
        askedAt.remove(server)
    }
}
