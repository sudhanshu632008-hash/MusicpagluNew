package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.ui.components.SQUARE_LOGO_ASPECT
import com.sudhanshu.musicpaglu.ui.components.SquareLogo
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import com.sudhanshu.musicpaglu.data.OfflinePlaylists
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.sharedui.resources.Res
import com.sudhanshu.musicpaglu.sharedui.resources.spotify_logo
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.download.Downloads
import com.sudhanshu.musicpaglu.download.SavedCollection
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.ReplayCardRowSkeleton

// The phone's halves of the shared Library page: its list of folders, what
// sits on its "On device" shelf, and the way in to Replay at its head.

/**
 * The Library menu's rows after Songs: the song cache when Settings has it
 * shown, and the two remote libraries once they are set up. The libraries
 * themselves — YouTube Music, the device, both — are picked from the logo at
 * the head of the page instead; see [LibrarySource].
 */
@Composable
fun libraryExtraLinks(): List<LibraryLink> {
    val webdavConfigured by AppSettings.webdavUrl.collectAsStateWithLifecycle()
    val smbHost by AppSettings.smbHost.collectAsStateWithLifecycle()
    val smbShare by AppSettings.smbShare.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val offlinePlaylists by OfflinePlaylists.playlists.collectAsStateWithLifecycle()
    val likedCount = offlinePlaylists.firstOrNull { it.isLiked }?.songs?.size ?: 0
    fun link(icon: ImageVector, title: String, subtitle: String, browseId: String) = LibraryLink(
        item = ShelfItem(
            title = title,
            subtitle = subtitle,
            thumbnailUrl = null,
            videoId = null,
            browseId = browseId,
        ),
        icon = icon,
    )
    return listOfNotNull(
        // Opt-in from Settings → Storage: what the song cache is holding from
        // YouTube and JioSaavn. See [com.sudhanshu.musicpaglu.playback.AudioCache.cachedSongs].
        link(
            Icons.Rounded.Storage,
            stringResource(R.string.cached_songs),
            stringResource(R.string.cached_songs_subtitle),
            CACHE_FOLDER_BROWSE_ID,
        ).takeIf { showCacheFolder },
        // Only once set up in Sources; unconfigured, they'd just be dead ends.
        link(
            Icons.Rounded.Cloud,
            stringResource(R.string.webdav),
            stringResource(R.string.webdav_subtitle),
            com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.BROWSE_ID,
        ).takeIf { webdavConfigured.isNotBlank() },
        link(
            Icons.Rounded.Lan,
            stringResource(R.string.smb),
            stringResource(R.string.smb_subtitle),
            com.sudhanshu.musicpaglu.data.smb.SmbConfig.BROWSE_ID,
        ).takeIf { smbHost.isNotBlank() && smbShare.isNotBlank() },
    )
}

/**
 * The phone's "On device" shelf: the playlists and albums downloaded whole —
 * the same promise the folders above it make, here, now, without a network.
 * Nothing is truncated: the shelf is a row that scrolls, so "all of them"
 * costs nothing.
 */
@Composable
fun libraryDeviceItems(downloadedReleases: List<SavedCollection>): List<ShelfItem> {
    val downloadedPlaylist = stringResource(R.string.downloaded_playlist)
    return downloadedReleases.map { release ->
        ShelfItem(
            title = release.title,
            // The credit the release was downloaded with, because this is also
            // what the page it opens bills itself by — see `headerLines`, which
            // reads the kind and the owner back out of it. Saying "Downloaded
            // playlist" here instead would make that header read "Downloaded
            // playlist" over "PLAYLIST • 12 SONGS", and the shelf this card is on
            // already says where it lives.
            subtitle = release.subtitle.ifBlank { if (release.playlist) downloadedPlaylist else "" },
            thumbnailUrl = release.thumbnailUrl,
            videoId = null,
            browseId = Downloads.pageIdFor(release.id),
        )
    }
}

/** The YouTube Music library folder: every song in the account's library, uploads included. */
const val YT_MUSIC_LIBRARY_BROWSE_ID = "local:ytmusic"

/** The Local library: the device's audio files and the downloads, as one list. */
const val LOCAL_LIBRARY_BROWSE_ID = "local:library"

/** The All library: YouTube Music's and the device's songs together, duplicates hidden by default. */
const val ALL_LIBRARY_BROWSE_ID = "local:everything"

/**
 * The page id an album or artist made of a library's own rows opens under —
 * see [libraryGroupId]. Opened with its songs already in hand, as a release
 * page rather than one of the tabbed device folders.
 */
const val LIBRARY_GROUP_PREFIX = "local:group:"

/** The page holding every song in [this] library, with its Songs / Artists / Albums tabs. */
val LibrarySource.browseId: String
    get() = when (this) {
        LibrarySource.YOUTUBE_MUSIC -> YT_MUSIC_LIBRARY_BROWSE_ID
        LibrarySource.LOCAL -> LOCAL_LIBRARY_BROWSE_ID
        LibrarySource.ALL -> ALL_LIBRARY_BROWSE_ID
        LibrarySource.PLEX -> com.sudhanshu.musicpaglu.data.plex.PlexConfig.BROWSE_ID
        LibrarySource.JELLYFIN -> com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig.BROWSE_ID
    }

/** Whether [this] library has the YouTube Music account's songs and playlists in it. */
val LibrarySource.hasYouTube: Boolean
    get() = this == LibrarySource.YOUTUBE_MUSIC || this == LibrarySource.ALL

/** Whether [this] library has the device's files, downloads and the app's own playlists in it. */
val LibrarySource.hasDevice: Boolean
    get() = this == LibrarySource.LOCAL || this == LibrarySource.ALL

@Composable
fun LibrarySource.label(): String = stringResource(
    when (this) {
        LibrarySource.YOUTUBE_MUSIC -> R.string.youtube_music
        LibrarySource.LOCAL -> R.string.library_source_local
        LibrarySource.ALL -> R.string.library_source_all
        LibrarySource.PLEX -> R.string.plex
        LibrarySource.JELLYFIN -> R.string.jellyfin
    },
)

/**
 * The cards on the Playlists page for [source]: the account's playlists on
 * YouTube Music's side, the releases downloaded whole and the app's own
 * playlists on the device's, and the server's music playlists for Plex and
 * Jellyfin.
 */
@Composable
fun libraryPlaylistItems(
    source: LibrarySource,
    youTube: List<ShelfItem>,
    device: List<ShelfItem>,
): List<ShelfItem> {
    val plex by com.sudhanshu.musicpaglu.data.plex.PlexLibrary.playlists.collectAsStateWithLifecycle()
    val counts = plex.map { androidx.compose.ui.res.pluralStringResource(R.plurals.song_count_plural, it.count, it.count) }
    val jellyfin by com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary.playlists.collectAsStateWithLifecycle()
    val jellyfinCounts = jellyfin.map { androidx.compose.ui.res.pluralStringResource(R.plurals.song_count_plural, it.count, it.count) }
    return buildList {
        if (source.hasYouTube) addAll(youTube)
        if (source.hasDevice) addAll(device)
        if (source == LibrarySource.PLEX) {
            plex.forEachIndexed { index, list ->
                add(
                    ShelfItem(
                        title = list.title,
                        subtitle = counts.getOrNull(index).takeIf { list.count > 0 }.orEmpty(),
                        thumbnailUrl = com.sudhanshu.musicpaglu.data.plex.PlexStore.serverId
                            ?.let { com.sudhanshu.musicpaglu.data.plex.PlexConfig.artUrl(it, list.thumb) },
                        videoId = null,
                        browseId = com.sudhanshu.musicpaglu.data.plex.PlexConfig.playlistPageId(list.ratingKey),
                    ),
                )
            }
        }
        if (source == LibrarySource.JELLYFIN) {
            val server = com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore.serverId
            jellyfin.forEachIndexed { index, list ->
                add(
                    ShelfItem(
                        title = list.name,
                        subtitle = jellyfinCounts.getOrNull(index).takeIf { list.count > 0 }.orEmpty(),
                        thumbnailUrl = server?.let { com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig.artUrl(it, list.id.takeIf { list.artTag != null }, list.artTag) },
                        videoId = null,
                        browseId = com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig.playlistPageId(list.id),
                    ),
                )
            }
        }
    }
}

/**
 * A library's mark: YouTube Music's own for that one, the Downloads arrow for
 * the device's, and BitChord Dial's squares for both together.
 */
@Composable
fun LibrarySourceIcon(source: LibrarySource, tint: Color, modifier: Modifier = Modifier) {
    when (source) {
        LibrarySource.YOUTUBE_MUSIC -> Icon(
            painter = painterResource(R.drawable.ic_youtube_music),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
        LibrarySource.LOCAL -> Icon(
            imageVector = BitChordIcons.Download,
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
        LibrarySource.PLEX -> Icon(
            painter = painterResource(R.drawable.ic_plex),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
        LibrarySource.JELLYFIN -> Icon(
            painter = painterResource(R.drawable.ic_jellyfin),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
        LibrarySource.ALL -> Box(modifier, contentAlignment = Alignment.Center) {
            SquareLogo(
                color = tint,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(SQUARE_LOGO_ASPECT),
            )
        }
    }
}

/** The Library row that opens the connected Spotify account; handled by the app, not a browse page. */
const val SPOTIFY_BROWSE_ID = "app:spotify"

/** The Cached songs folder's page id — one of the `local:` device folders. */
const val CACHE_FOLDER_BROWSE_ID = "local:cache"

