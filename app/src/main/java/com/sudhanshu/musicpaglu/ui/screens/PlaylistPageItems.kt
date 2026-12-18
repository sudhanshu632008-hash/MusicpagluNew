package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.PODCAST_SHOW_PREFIX
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.isPodcast
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylist
import com.sudhanshu.musicpaglu.data.spotify.isSpotifyDj
import kotlin.random.Random

/** The library shelf that holds the shows the account follows. */
private const val PODCASTS_SHELF = "Podcasts"

/**
 * The account's playlists for the Playlists page, from the library's
 * [shelves], without the podcast ones: YouTube Music's own "New episodes" and
 * "Episodes for later" lists, a show or an episode ([isPodcast]), and a
 * playlist that is one of the shows the account follows (the show "MPSPPL…"
 * is also the playlist "VLPL…"). The Podcasts page is their place. Pure.
 */
fun musicPlaylists(shelves: List<HomeShelf>): List<ShelfItem> {
    val followedShows = shelves.firstOrNull { it.title == PODCASTS_SHELF }?.items.orEmpty()
        .mapNotNull { show -> show.browseId?.takeIf { it.startsWith(PODCAST_SHOW_PREFIX) } }
        .mapTo(HashSet()) { "VL" + it.removePrefix(PODCAST_SHOW_PREFIX) }
    return shelves.firstOrNull { it.title == YtMusicRepository.PLAYLISTS_SHELF }?.items.orEmpty()
        .filterNot { it.isPodcast || it.browseId in followedShows }
}

/** A Spotify playlist as a card of the Playlists page; [spotify] stands in for an owner it does not name. Pure. */
fun SpotifyPlaylist.toShelfItem(spotify: String): ShelfItem = ShelfItem(
    title = name,
    subtitle = owner ?: spotify,
    thumbnailUrl = imageUrl,
    videoId = null,
    // The id its page opens with, so a dial tile opens it too.
    browseId = SPOTIFY_PAGE_PREFIX + id,
)

/**
 * The playlist the page's Shuffle button plays: one of [items] at random, and
 * not the one that is [playing] when there is another. A podcast list is never
 * picked. Null when there is nothing to pick. Pure.
 */
fun randomPlaylist(items: List<ShelfItem>, playing: String?, random: Random = Random): ShelfItem? {
    val playlists = items.filter { it.browseId != null && !it.isPodcast }
    return playlists.filter { it.browseId != playing }.ifEmpty { playlists }.randomOrNull(random)
}

/** The Spotify playlist behind a card, or null for any other card. Pure. */
fun ShelfItem.toSpotifyPlaylist(): SpotifyPlaylist? {
    val id = browseId?.takeIf { it.startsWith(SPOTIFY_PAGE_PREFIX) }?.removePrefix(SPOTIFY_PAGE_PREFIX) ?: return null
    return SpotifyPlaylist(id, title, subtitle.takeIf { it.isNotBlank() }, thumbnailUrl)
}

/**
 * The cards of the pinned Spotify playlists, in pin order. Each looks as
 * Spotify's last list has it ([latest]), or else as it was [saved] when it was
 * pinned. [pinned] also holds the other playlists' ids, which are passed over. Pure.
 */
fun pinnedSpotifyCards(
    pinned: List<String>,
    saved: List<SpotifyPlaylist>,
    latest: List<SpotifyPlaylist>,
    spotify: String,
): List<ShelfItem> {
    if (pinned.none { it.startsWith(SPOTIFY_PAGE_PREFIX) }) return emptyList()
    val byId = (saved + latest).filterNot(::isSpotifyDj).associateBy { SPOTIFY_PAGE_PREFIX + it.id }
    return pinned.mapNotNull { byId[it]?.toShelfItem(spotify) }
}
