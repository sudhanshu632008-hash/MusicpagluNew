package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.DetailPage
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.playcount.PlayCountSource
import com.sudhanshu.musicpaglu.data.playcount.PlayCounts
import com.sudhanshu.musicpaglu.data.playcount.SpotifyPlayCounts
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.DialSettings
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlayCountsApi

/**
 * Where the play counts on song rows come from now: the choice in Settings,
 * and YouTube Music in place of Spotify while no Spotify account is signed in.
 */
@Composable
internal fun rememberPlayCountSource(): PlayCountSource {
    val chosen by DialSettings.playCountSource.collectAsStateWithLifecycle()
    val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    if (PlayCountDemo.on) return PlayCountSource.SPOTIFY
    return chosen.effective(spotifyToken.isNotBlank())
}

/**
 * Spotify's counts made up for a look at the rows while they load, with no
 * Spotify account: set only by the debug settings command
 * (`play_count_demo`), never kept. Each row's count comes after a wait, and
 * every third row gets none, to see the wave give way to the artist.
 */
object PlayCountDemo {
    @Volatile
    var on = false

    internal suspend fun load(rows: List<SpotifyPlayCounts.Row>) {
        kotlinx.coroutines.delay(DEMO_WAIT_MS)
        rows.forEachIndexed { index, row ->
            if (index % 3 != 2) PlayCounts.noteSpotify(row.videoId, 1_000_000L + (row.videoId.hashCode() and 0xFFFFF).toLong())
        }
    }

    private const val DEMO_WAIT_MS = 12_000L
}

/**
 * With Spotify as the source, gets Spotify's counts for the [songs] of an
 * artist page or an album page. The counts arrive in [PlayCounts]. A page of
 * a different type, and a different source, send nothing. True while the
 * counts are being looked for, for the rows to show the loading wave in
 * their place (see [playCountLabel]).
 */
@Composable
internal fun SpotifyPlayCountLoader(page: DetailPage, songs: List<Song>, source: PlayCountSource): Boolean {
    val asks = spotifyCountsAsked(source, page.type, songs.any { it.localUri == null })
    val loading = androidx.compose.runtime.remember(page.browseId, source) { androidx.compose.runtime.mutableStateOf(asks) }
    LaunchedEffect(page.browseId, page.title, page.type, source, songs) {
        if (!spotifyCountsAsked(source, page.type, songs.any { it.localUri == null })) {
            loading.value = false
            return@LaunchedEffect
        }
        loading.value = true
        val rows = songs.filter { it.localUri == null }.map { it.playCountRow() }
        try {
            if (PlayCountDemo.on) {
                PlayCountDemo.load(rows)
                return@LaunchedEffect
            }
            when (page.type) {
                BrowseType.ARTIST -> {
                    SpotifyPlayCountsApi.install()
                    SpotifyPlayCounts.loadArtist(page.title, rows)
                }
                BrowseType.ALBUM -> {
                    SpotifyPlayCountsApi.install()
                    SpotifyPlayCounts.loadAlbum(page.title, songs.first().artist, rows)
                }
                else -> Unit
            }
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
        } finally {
            // Over, counted or not: the rows with none go back to their artist.
            loading.value = false
        }
    }
    return loading.value && asks
}

/** Whether Spotify is asked for a page's counts at all: its source, an artist or album page, songs not on the device. Pure. */
internal fun spotifyCountsAsked(source: PlayCountSource, type: BrowseType, hasRemoteSongs: Boolean): Boolean =
    source == PlayCountSource.SPOTIFY && hasRemoteSongs && (type == BrowseType.ARTIST || type == BrowseType.ALBUM)

internal fun Song.playCountRow() = SpotifyPlayCounts.Row(videoId, title, artist)

/**
 * The play count that a row shows for [videoId], or null when [source] has
 * none. YouTube Music's count is in YouTube's own words, which round it
 * ("4.8M plays"): that is all YouTube Music gives for a list. Spotify's is
 * exact, and shown in full, in the phone's own digit grouping ("4,123,456").
 */
internal fun playCountLabel(
    videoId: String,
    source: PlayCountSource,
    playsFormat: String,
    /** Spotify's counts for the page are still being looked for: no count yet is the loading wave. */
    loading: Boolean = false,
): String? = when (source) {
    PlayCountSource.OFF -> null
    PlayCountSource.YOUTUBE -> PlayCounts.youtubeText(videoId)?.let(::playCountShown)
    PlayCountSource.SPOTIFY -> PlayCounts.spotifyCount(videoId)?.let { PLAY_GLYPH + fullCount(it) }
        ?: com.sudhanshu.musicpaglu.ui.components.PLAY_COUNT_LOADING.takeIf { loading }
}

/** [count] in full, grouped as the phone's language groups digits. Pure, for the tests. */
internal fun fullCount(count: Long, locale: java.util.Locale = java.util.Locale.getDefault()): String =
    java.text.NumberFormat.getIntegerInstance(locale).format(count)

/**
 * A play count as a row shows it: a filled play glyph and the short number,
 * "▶ 4.1M", the word "plays" left off. A count in YouTube's own words keeps
 * its number ("4.1M plays" is 4.1M); one with no number first is shown whole.
 */
internal fun playCountShown(text: String): String {
    // Only an English count is read for its number; one in another language is shown whole.
    val english = PlayCounts.tallyNumber(text) != null || PlayCounts.tallyNumber("$text plays") != null
    val number = PLAY_COUNT_NUMBER.find(text.trim())?.value?.trim()?.takeIf { english } ?: text.trim()
    return "$PLAY_GLYPH$number"
}

/** The mark before a count, which the row draws as the filled play icon: see [com.sudhanshu.musicpaglu.ui.components.PlayCountAwareText]. */
internal const val PLAY_GLYPH = com.sudhanshu.musicpaglu.ui.components.PLAY_COUNT_MARK

private val PLAY_COUNT_NUMBER = Regex("""^\d[\d.,\u00A0 ]*\s*[KMBkmb]?(?=\s|$)""")

/**
 * The row's second line on an artist or album page. With YouTube Music's
 * counts, the artist and then the count ("Porter Robinson · ▶︎ 4.1M"; the row
 * cuts the artist short before the count); with Spotify's, the full count
 * alone ("▶︎ 4,123,456"), the page already saying whose songs these are. The
 * artist alone where the row has no count (Play Counts off, or not known yet).
 */
internal fun playCountSubtitle(count: String?, artist: String, source: PlayCountSource): String = when {
    count == null -> artist
    // The wave alone, in the count's place: Spotify's count stands alone on the line.
    count == com.sudhanshu.musicpaglu.ui.components.PLAY_COUNT_LOADING -> count
    source == PlayCountSource.YOUTUBE && artist.isNotBlank() -> "$artist · $count"
    else -> count
}

/**
 * A release's track as its row shows it: a downloaded copy's format left off,
 * except on a page that is itself a reading of the device (see
 * [DetailScreen]'s rows).
 */
internal fun albumRowSong(song: Song, onDevicePage: Boolean): Song =
    if (onDevicePage || song.downloadFormat == null) song else song.copy(downloadFormat = null)
