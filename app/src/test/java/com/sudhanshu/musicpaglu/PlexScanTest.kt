package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.model.BrowseItem
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.plex.MatchEngine
import com.sudhanshu.musicpaglu.data.plex.PlexAlbumMatch
import com.sudhanshu.musicpaglu.data.plex.PlexConfig
import com.sudhanshu.musicpaglu.data.plex.ScanPacer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class PlexScanTest {

    private var nextKey = AtomicInteger(1000)

    private fun plex(title: String, artist: String, album: String?, number: Int? = null, duration: String? = null): Song {
        val key = nextKey.incrementAndGet().toString() + System.nanoTime()
        return Song(
            videoId = PlexConfig.idFor("srv", key),
            title = title,
            artist = artist,
            thumbnailUrl = null,
            durationText = duration,
            albumName = album,
            localUri = PlexConfig.uriFor("srv", key),
            trackNumber = number,
        )
    }

    private fun yt(id: String, title: String, artist: String, duration: String? = null) = Song(
        videoId = id,
        title = title,
        artist = artist,
        thumbnailUrl = null,
        durationText = duration,
        artistId = "UC$id",
        albumId = "MPREb_$id",
    )

    private val abbeyRoad = BrowseItem("MPREb_abbey", "Abbey Road (Remastered)", "Album • The Beatles • 1969", null, BrowseType.ALBUM)

    // ── Album grouping ──

    @Test
    fun albumsWithTwoOrMoreSongsAreBatched() {
        val a1 = plex("Come Together", "The Beatles", "Abbey Road")
        val a2 = plex("Something", "The Beatles", "abbey road")
        val lone = plex("Help!", "The Beatles", "Help!")
        val none = plex("Demo", "Me", null)
        val batches = PlexAlbumMatch.group(listOf(a1, lone, a2, none)) { null }
        assertEquals(1, batches.albums.size)
        assertEquals(listOf(a1, a2), batches.albums.single().songs)
        assertEquals(setOf(lone, none), batches.singles.toSet())
    }

    @Test
    fun sameAlbumTitleByOtherArtistsIsTwoAlbums() {
        val a = listOf(plex("A", "Queen", "Greatest Hits"), plex("B", "Queen", "Greatest Hits"))
        val b = listOf(plex("C", "ABBA", "Greatest Hits"), plex("D", "ABBA", "Greatest Hits"))
        assertEquals(2, PlexAlbumMatch.group(a + b) { null }.albums.size)
    }

    @Test
    fun albumArtistKeepsACompilationTogether() {
        val songs = listOf(plex("A", "Artist 1", "Hits 2020"), plex("B", "Artist 2", "Hits 2020"))
        val batches = PlexAlbumMatch.group(songs) { "Various Artists" }
        assertEquals(1, batches.albums.size)
        // A compilation is searched by its title alone.
        assertEquals("Hits 2020", PlexAlbumMatch.query(batches.albums.single()))
    }

    // ── Picking the album ──

    @Test
    fun picksTheAlbumByTitleAndArtist() {
        val batch = PlexAlbumMatch.AlbumBatch("The Beatles", "Abbey Road", emptyList())
        val results = listOf(
            SearchResult.Browse(BrowseItem("MPREb_x", "Abbey Road", "Album • Some Tribute Band • 2001", null, BrowseType.ALBUM)),
            SearchResult.Browse(abbeyRoad),
        )
        assertEquals("MPREb_abbey", PlexAlbumMatch.pick(results, batch)?.browseId)
        assertEquals("Abbey Road The Beatles", PlexAlbumMatch.query(batch))
        assertNull(PlexAlbumMatch.pick(results.take(1), batch))
    }

    @Test
    fun aShortTitleMustBeWhole() {
        assertTrue(PlexAlbumMatch.sameTitle("Abbey Road", "Abbey Road (Super Deluxe Edition)"))
        assertTrue(PlexAlbumMatch.sameTitle("Rumours", "Rumours - 2004 Remaster Edition"))
        assertFalse(PlexAlbumMatch.sameTitle("Live", "Live at Leeds"))
        assertFalse(PlexAlbumMatch.sameTitle("Abbey Road", "Let It Be"))
    }

    // ── Songs to the album's tracks ──

    @Test
    fun songMatchesItsTrackByTitleAndRunTime() {
        val tracks = listOf(
            yt("v1", "Come Together", "", "4:20"),
            yt("v2", "Something", "", "3:03"),
        )
        val song = plex("Something", "The Beatles", "Abbey Road", number = 2, duration = "3:02")
        val match = PlexAlbumMatch.matchOnAlbum(song, tracks, abbeyRoad, "The Beatles")
        assertEquals("v2", match?.videoId)
        // The album page's blank artist is the album's.
        assertEquals("The Beatles", match?.artist)
    }

    @Test
    fun trackNumberDecidesBetweenTwoEqualTracks() {
        val tracks = listOf(yt("first", "Intro", "Band", "1:00"), yt("second", "Intro", "Band", "1:00"))
        val song = plex("Intro", "Band", "Record", number = 2, duration = "1:00")
        val album = BrowseItem("MPREb_r", "Record", "Album • Band", null, BrowseType.ALBUM)
        assertEquals("second", PlexAlbumMatch.matchOnAlbum(song, tracks, album, "Band")?.videoId)
    }

    @Test
    fun aSongMissingFromTheAlbumOrTooLongIsNotMatched() {
        val tracks = listOf(yt("v1", "Come Together", "The Beatles", "4:20"))
        val missing = plex("Bonus Demo", "The Beatles", "Abbey Road", duration = "2:00")
        assertNull(PlexAlbumMatch.matchOnAlbum(missing, tracks, abbeyRoad, "The Beatles"))
        val longer = plex("Come Together", "The Beatles", "Abbey Road", duration = "9:40")
        assertNull(PlexAlbumMatch.matchOnAlbum(longer, tracks, abbeyRoad, "The Beatles"))
        assertNull(PlexAlbumMatch.matchOnAlbum(longer, emptyList(), abbeyRoad, "The Beatles"))
    }

    // ── The pace ──

    @Test
    fun oneSharedRateForAllWorkers() {
        var now = 0L
        val pacer = ScanPacer(startPerSecond = 3.0, now = { now })
        assertEquals(0L, pacer.reserve())
        // The next turn, whoever asks, is a third of a second on.
        assertEquals(333L, pacer.reserve())
        assertEquals(333L, pacer.reserve())
        now = 333
        assertEquals(0L, pacer.reserve())
    }

    @Test
    fun aRateLimitBacksOffAtOnceAndSlowsDown() {
        var now = 0L
        val pacer = ScanPacer(startPerSecond = 3.0, now = { now })
        val decision = pacer.failed(ScanPacer.Kind.RATE_LIMITED)
        assertEquals(ScanPacer.Decision.BackOff(30_000), decision)
        // Everyone waits out the pause.
        assertEquals(30_000L, pacer.reserve())
        assertEquals(666L, pacer.intervalMs)
        now = 30_000
        assertEquals(0L, pacer.reserve())
    }

    @Test
    fun otherErrorsBackOffOnTheThirdInARow() {
        val pacer = ScanPacer(now = { 0L })
        assertEquals(ScanPacer.Decision.Go, pacer.failed(ScanPacer.Kind.OTHER))
        assertEquals(ScanPacer.Decision.Go, pacer.failed(ScanPacer.Kind.OTHER))
        assertTrue(pacer.failed(ScanPacer.Kind.OTHER) is ScanPacer.Decision.BackOff)
        pacer.succeeded()
        assertEquals(ScanPacer.Decision.Go, pacer.failed(ScanPacer.Kind.OTHER))
    }

    @Test
    fun backOffsDoubleToTenMinutesThenStop() {
        val pacer = ScanPacer(now = { 0L })
        val waits = (1..5).map { (pacer.failed(ScanPacer.Kind.BLOCKED) as ScanPacer.Decision.BackOff).ms }
        assertEquals(listOf(30_000L, 60_000L, 120_000L, 240_000L, 480_000L), waits)
        assertEquals(ScanPacer.Decision.Stop, pacer.failed(ScanPacer.Kind.BLOCKED))
        assertTrue(pacer.stopped)
        assertEquals(-1L, pacer.reserve())
        // The rate never drops below its floor.
        assertEquals(2000L, pacer.intervalMs)
    }

    @Test
    fun aSuccessEndsTheRunOfBackOffs() {
        val pacer = ScanPacer(now = { 0L })
        repeat(4) { pacer.failed(ScanPacer.Kind.RATE_LIMITED) }
        pacer.succeeded()
        assertEquals(ScanPacer.Decision.BackOff(30_000), pacer.failed(ScanPacer.Kind.RATE_LIMITED))
    }

    @Test
    fun readsTheKindOfRefusal() {
        assertEquals(ScanPacer.Kind.RATE_LIMITED, ScanPacer.kindOf(Exception("Client request invalid: 429 Too Many Requests")))
        assertEquals(ScanPacer.Kind.BLOCKED, ScanPacer.kindOf(Exception("403 Forbidden")))
        assertEquals(ScanPacer.Kind.BLOCKED, ScanPacer.kindOf(Exception("redirect to consent.youtube.com")))
        assertEquals(ScanPacer.Kind.OTHER, ScanPacer.kindOf(java.io.IOException("Software caused connection abort")))
    }

    // ── The engine ──

    @Test
    fun anAlbumIsTwoRequestsAndAMissingTrackFallsBackToItsOwnSearch() = runTest {
        val come = plex("Come Together", "The Beatles", "Abbey Road", 1, "4:20")
        val something = plex("Something", "The Beatles", "Abbey Road", 2, "3:03")
        val demo = plex("Her Majesty (Demo)", "The Beatles", "Abbey Road", 17, "0:25")
        val asked = mutableListOf<String>()
        val engine = MatchEngine(
            pacer = ScanPacer(startPerSecond = 1_000_000.0),
            search = { query, filter ->
                asked += "${filter.name}:$query"
                if (filter == SearchFilter.ALBUMS) {
                    Result.success(listOf(SearchResult.Browse(abbeyRoad)))
                } else {
                    Result.success(emptyList())
                }
            },
            albumTracks = {
                asked += "album:$it"
                Result.success(listOf(yt("c1", "Come Together", "", "4:20"), yt("s1", "Something", "", "3:03")))
            },
            trackLinks = { Result.failure(IllegalStateException("not asked")) },
            onBlocked = {},
        )
        val outcomes = mutableMapOf<String, MatchEngine.Outcome>()
        val finished = engine.run(PlexAlbumMatch.group(listOf(come, something, demo)) { "The Beatles" }) { song, outcome ->
            outcomes[song.title] = outcome
        }
        assertTrue(finished)
        assertEquals(MatchEngine.Outcome.MATCHED, outcomes["Come Together"])
        assertEquals(MatchEngine.Outcome.MATCHED, outcomes["Something"])
        assertEquals(MatchEngine.Outcome.NO_MATCH, outcomes["Her Majesty (Demo)"])
        assertEquals("c1", LocalLinks.linkFor(come)?.videoId)
        assertEquals("s1", LocalLinks.linkFor(something)?.videoId)
        // One album search and one album read for the two found; only the demo searched alone.
        assertEquals("ALBUMS:Abbey Road The Beatles", asked[0])
        assertEquals("album:MPREb_abbey", asked[1])
        assertTrue(asked.drop(2).all { it.startsWith("SONGS:") && it.contains("majesty", ignoreCase = true) })
    }

    @Test
    fun tooManyBackOffsStopTheScanAndLeaveTheRest() = runTest {
        val songs = (1..4).map { plex("Song $it", "Artist", null) }
        val engine = MatchEngine(
            pacer = ScanPacer(startPerSecond = 1_000_000.0, now = { testScheduler.currentTime }),
            workers = 1,
            search = { _, _ -> Result.failure(Exception("429 Too Many Requests")) },
            albumTracks = { Result.success(emptyList()) },
            trackLinks = { Result.failure(Exception("x")) },
            onBlocked = {},
        )
        val reported = mutableListOf<MatchEngine.Outcome>()
        val finished = engine.run(PlexAlbumMatch.Batches(emptyList(), songs)) { _, outcome -> reported += outcome }
        assertFalse(finished)
        // Nothing was put on the no-match list.
        assertTrue(MatchEngine.Outcome.NO_MATCH !in reported)
        assertNotNull(engine)
    }
}
