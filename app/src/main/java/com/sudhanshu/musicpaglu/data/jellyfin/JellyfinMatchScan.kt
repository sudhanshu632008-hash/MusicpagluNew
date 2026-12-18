package com.sudhanshu.musicpaglu.data.jellyfin

import com.sudhanshu.musicpaglu.data.plex.LibraryMatchScan

/**
 * The match scan of the Jellyfin library: Plex's, the same in every way
 * (albums first, the shared pace and back-off, resumable, the no-match list,
 * the pick by hand), read from [JellyfinLibrary] and kept under `jellyfin/`.
 */
object JellyfinMatchScan : LibraryMatchScan("jellyfin", { JellyfinLibrary.songs() }, { JellyfinLibrary.albumArtistOf(it) })
