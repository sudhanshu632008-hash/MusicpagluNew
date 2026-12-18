package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.Song

/**
 * The YouTube Music song a track is known by, for what only YouTube Music
 * can answer about it: its like and comment counts, its comments.
 *
 * A stream or a download has an id of its own. A file on the device has
 * none, but may be matched to its song there (the app's local links); the
 * app sets [resolver] to that lookup, and a matched file then gets the same
 * answers as the song it is, while its audio stays the file's.
 */
object YouTubeTwin {
    /** A matched file's YouTube Music id, or null. Set by the app. */
    @Volatile
    var resolver: (Song) -> String? = { null }

    /**
     * Changes when a file is matched to a song or let go of one (the app's
     * links): what asks of the matched song (the counts, the comments) asks
     * again. Set by the app.
     */
    @Volatile
    var changes: kotlinx.coroutines.flow.StateFlow<Any?> = kotlinx.coroutines.flow.MutableStateFlow(null)

    /**
     * The id of the song [song] is matched to (a file, or an upload of the
     * listener's), else [song]'s own YouTube Music id. Null where there is
     * neither.
     */
    fun idOf(song: Song): String? = resolver(song)?.takeIf { it.isYouTubeId() } ?: song.videoId.takeIf { it.isYouTubeId() }

    private fun String.isYouTubeId(): Boolean = length == 11 && all { it.isLetterOrDigit() || it == '_' || it == '-' }
}
