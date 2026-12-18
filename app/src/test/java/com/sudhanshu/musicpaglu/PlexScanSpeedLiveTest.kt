package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.MatchEngine
import com.sudhanshu.musicpaglu.data.plex.PlexAlbumMatch
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Measures the Plex match scan against the real YouTube Music, signed out:
 * the old way (one song at a time, 250 ms apart) and the new (albums, three
 * at once). Skipped unless DIAL_LIVE_SPEED=1 is set: it uses the network.
 * The list is a sample of well-known albums, not anyone's library.
 */
class PlexScanSpeedLiveTest {

    private val albums = mapOf(
        "The Beatles" to ("Abbey Road" to listOf("Come Together", "Something", "Here Comes the Sun", "Octopus's Garden", "Because")),
        "Fleetwood Mac" to ("Rumours" to listOf("Dreams", "Go Your Own Way", "The Chain", "Don't Stop", "Songbird")),
        "Michael Jackson" to ("Thriller" to listOf("Billie Jean", "Beat It", "Thriller", "Human Nature", "P.Y.T. (Pretty Young Thing)")),
        "Nirvana" to ("Nevermind" to listOf("Smells Like Teen Spirit", "In Bloom", "Come as You Are", "Lithium", "Polly")),
        "Radiohead" to ("OK Computer" to listOf("Airbag", "Paranoid Android", "Karma Police", "No Surprises", "Lucky")),
        "Adele" to ("21" to listOf("Rolling in the Deep", "Rumour Has It", "Turning Tables", "Set Fire to the Rain", "Someone Like You")),
        "Daft Punk" to ("Random Access Memories" to listOf("Give Life Back to Music", "Instant Crush", "Lose Yourself to Dance", "Get Lucky", "Contact")),
        "Taylor Swift" to ("1989" to listOf("Blank Space", "Style", "Out of the Woods", "Shake It Off", "Wildest Dreams")),
        "Kendrick Lamar" to ("DAMN." to listOf("DNA.", "HUMBLE.", "LOYALTY.", "LOVE.", "XXX.")),
        "Pink Floyd" to ("The Dark Side of the Moon" to listOf("Breathe (In the Air)", "Time", "Money", "Us and Them", "Brain Damage")),
        "Amy Winehouse" to ("Back to Black" to listOf("Rehab", "You Know I'm No Good", "Back to Black", "Tears Dry on Their Own", "Love Is a Losing Game")),
        "Billie Eilish" to ("When We All Fall Asleep, Where Do We Go?" to listOf("bad guy", "xanny", "you should see me in a crown", "when the party's over", "bury a friend")),
    )

    private val singles = listOf(
        "Bohemian Rhapsody" to "Queen", "Hey Ya!" to "Outkast", "Africa" to "Toto", "Wonderwall" to "Oasis",
        "Take On Me" to "a-ha", "Mr. Brightside" to "The Killers", "Hallelujah" to "Jeff Buckley",
        "Royals" to "Lorde", "Zombie" to "The Cranberries", "Creep" to "Radiohead",
    )

    private fun library(run: String): List<Song> {
        var n = 0
        fun song(title: String, artist: String, album: String?, number: Int?): Song {
            val key = "$run-${n++}"
            return Song(
                videoId = PlexConfig.idFor("live", key),
                title = title,
                artist = artist,
                thumbnailUrl = null,
                albumName = album,
                localUri = PlexConfig.uriFor("live", key),
                trackNumber = number,
            )
        }
        return albums.flatMap { (artist, pair) -> pair.second.map { song(it, artist, pair.first, null) } } +
            singles.map { (title, artist) -> song(title, artist, null, null) }
    }

    @Test
    fun measure() {
        assumeTrue(System.getenv("DIAL_LIVE_SPEED") == "1")
        runBlocking {
            // Before: one song at a time, as plex-test-1 did.
            val old = library("old")
            var oldMatched = 0
            val oldStart = System.currentTimeMillis()
            for (song in old) {
                val result = LocalLinks.lookUpWith(
                    song,
                    { query -> YtMusicRepository.searchSignedOut(query, SearchFilter.SONGS) },
                    { track -> LocalLinks.withIdsFrom(track) { YtMusicRepository.trackLinksSignedOut(it) } },
                )
                if (result is LocalLinks.Lookup.Matched) oldMatched++
                delay(250)
            }
            val oldMs = System.currentTimeMillis() - oldStart

            // After: albums, three at once, one shared limit.
            val new = library("new")
            var newMatched = 0
            val engine = MatchEngine()
            val newStart = System.currentTimeMillis()
            engine.run(PlexAlbumMatch.group(new) { null }) { _, outcome ->
                if (outcome == MatchEngine.Outcome.MATCHED) newMatched++
            }
            val newMs = System.currentTimeMillis() - newStart

            fun perMinute(count: Int, ms: Long) = count * 60_000.0 / ms
            println(
                "PLEX-SPEED songs=${old.size} " +
                    "before: ${oldMs / 1000.0}s matched=$oldMatched rate=${"%.0f".format(perMinute(old.size, oldMs))}/min | " +
                    "after: ${newMs / 1000.0}s matched=$newMatched requests=${engine.requests} " +
                    "rate=${"%.0f".format(perMinute(new.size, newMs))}/min",
            )
        }
    }
}
