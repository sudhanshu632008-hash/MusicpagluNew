package com.sudhanshu.musicpaglu.ui.screens

import androidx.annotation.StringRes
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.data.OfflinePlaylists
import com.sudhanshu.musicpaglu.download.Downloads

/** Where a playlist comes from: what its page calls it, beside the track count. */
enum class PlaylistKind(@StringRes val label: Int) {
    YOUTUBE_MUSIC(R.string.playlist_kind_youtube),
    SPOTIFY(R.string.playlist_kind_spotify),
    PLEX(R.string.playlist_kind_plex),
    JELLYFIN(R.string.playlist_kind_jellyfin),
    LOCAL(R.string.playlist_kind_local),
    DOWNLOADED(R.string.playlist_kind_downloaded),
    SYNCED(R.string.playlist_kind_synced),
}

/**
 * The kind of the playlist page [browseId], or null where none of them is
 * known to fit. [synced]: it is kept the same as a copy on another service,
 * which says more than where it started.
 */
fun playlistKindOf(browseId: String, synced: Boolean = false): PlaylistKind? = when {
    synced -> PlaylistKind.SYNCED
    browseId.startsWith(SPOTIFY_PAGE_PREFIX) -> PlaylistKind.SPOTIFY
    PlexConfig.playlistKeyOf(browseId) != null -> PlaylistKind.PLEX
    JellyfinConfig.playlistIdOf(browseId) != null -> PlaylistKind.JELLYFIN
    browseId.startsWith(OfflinePlaylists.PREFIX) -> PlaylistKind.LOCAL
    // A download record shares its prefix with the playlists imported to the device.
    Downloads.recordIdOf(browseId) != null -> PlaylistKind.DOWNLOADED
    browseId.startsWith(Downloads.PLAYLIST_PREFIX) -> PlaylistKind.LOCAL
    browseId.startsWith("VL") || browseId.startsWith("PL") || browseId == "LM" -> PlaylistKind.YOUTUBE_MUSIC
    else -> null
}
