package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LikeSource
import com.sudhanshu.musicpaglu.data.LikesToLibrary
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Count
import com.sudhanshu.musicpaglu.data.LikesToLibrary.End
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Liked
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Source
import com.sudhanshu.musicpaglu.data.model.SongMenu
import com.sudhanshu.musicpaglu.data.plex.PlexJson
import com.sudhanshu.musicpaglu.data.plex.PlexTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Sync likes to library": [LikesToLibrary] with a fake library and fake sources. */
@OptIn(ExperimentalCoroutinesApi::class)
class LikesToLibraryTest {

    /** A YouTube Music library in memory. [refuse] ids fail to add; [limited] ids answer 429 that many times first. */
    private class FakeLibrary(
        saved: Set<String> = emptySet(),
        /** In the library, but missing from the list read at the start (the list was short). */
        val hidden: Set<String> = emptySet(),
        val noToken: Set<String> = emptySet(),
        val refuse: Set<String> = emptySet(),
        val failLookup: Set<String> = emptySet(),
        limited: Map<String, Int> = emptyMap(),
    ) : LikesToLibrary.Library {
        val library = (saved + hidden).toMutableSet()
        private val listed = saved
        val lookups = mutableListOf<String>()
        val adds = mutableListOf<String>()
        private val limits = limited.toMutableMap()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun savedIds(): Set<String> = listed

        override suspend fun lookup(videoId: String): Result<SongMenu> {
            lookups += videoId
            gate?.await()
            if (videoId in failLookup) return Result.failure(IllegalStateException("no menu"))
            val left = limits[videoId] ?: 0
            if (left > 0) {
                limits[videoId] = left - 1
                return Result.failure(IllegalStateException("HTTP 429 Too Many Requests"))
            }
            return Result.success(
                SongMenu(
                    likeStatus = null,
                    inLibrary = videoId in library,
                    addToLibraryToken = if (videoId in noToken) null else "add-$videoId",
                    removeFromLibraryToken = if (videoId in noToken) null else "remove-$videoId",
                ),
            )
        }

        override suspend fun add(videoId: String, menu: SongMenu): Result<SongMenu> {
            adds += videoId
            if (videoId in refuse) return Result.failure(IllegalStateException("YouTube still says inLibrary=false"))
            library += videoId
            return Result.success(menu.copy(inLibrary = true))
        }
    }

    private fun youtube(vararg ids: String) =
        Source(LikeSource.YOUTUBE, connected = { true }, read = { ids.map { Liked(it, it) } })

    private val pace = LikesToLibrary.Pace(lookupGapMs = 10, addGapMs = 20, firstBackoffMs = 1_000, maxBackoffMs = 8_000)

    private suspend fun run(
        sources: List<Source>,
        library: LikesToLibrary.Library,
        signedIn: Boolean = true,
        states: MutableList<LikesToLibrary.State> = mutableListOf(),
    ) = LikesToLibrary.run(sources, library, signedIn, pace) { states += it }

    @Test
    fun `adds songs not in the library and skips those already there`() = runTest {
        val library = FakeLibrary(saved = setOf("a", "b"))
        val end = run(listOf(youtube("a", "b", "c", "d")), library)
        assertEquals(End.DONE, end.end)
        assertFalse(end.running)
        assertEquals(listOf("c", "d"), library.adds)
        // A song the list read at the start already has is never looked up.
        assertEquals(listOf("c", "d"), library.lookups)
        assertEquals(Count(added = 2, already = 2), end.counts[LikeSource.YOUTUBE])
    }

    @Test
    fun `a song the lookup finds in the library is not toggled`() = runTest {
        val library = FakeLibrary(hidden = setOf("x"))
        val end = run(listOf(youtube("x")), library)
        assertTrue(library.adds.isEmpty())
        assertEquals(Count(already = 1), end.counts[LikeSource.YOUTUBE])
    }

    @Test
    fun `the same song from two sources is handled once`() = runTest {
        val library = FakeLibrary()
        val spotify = Source(
            LikeSource.SPOTIFY,
            connected = { true },
            read = { listOf(Liked("sp1", null, "Song A", "Artist"), Liked("sp2", null, "Song E", "Artist")) },
            match = { Result.success(if (it.key == "sp1") "a" else "e") },
        )
        val end = run(listOf(youtube("a", "a", "b"), spotify), library)
        assertEquals(listOf("a", "b", "e"), library.adds)
        assertEquals(Count(added = 2), end.counts[LikeSource.YOUTUBE])
        // "a" was YouTube's: Spotify counts only "e".
        assertEquals(Count(added = 1), end.counts[LikeSource.SPOTIFY])
        assertEquals(3, end.totals.added)
    }

    @Test
    fun `a source that is not connected is skipped and not shown`() = runTest {
        val library = FakeLibrary()
        var read = false
        val plex = Source(LikeSource.PLEX, connected = { false }, read = { read = true; emptyList() })
        val end = run(listOf(youtube("a"), plex), library)
        assertFalse(read)
        assertEquals(setOf(LikeSource.YOUTUBE), end.counts.keys)
        assertEquals(End.DONE, end.end)
    }

    @Test
    fun `a source that cannot be read is marked and the rest go on`() = runTest {
        val library = FakeLibrary()
        val spotify = Source(LikeSource.SPOTIFY, connected = { true }, read = { error("expired") })
        val end = run(listOf(spotify, youtube("a")), library)
        assertEquals(Count(readFailed = true), end.counts[LikeSource.SPOTIFY])
        assertEquals(Count(added = 1), end.counts[LikeSource.YOUTUBE])
        assertEquals(End.DONE, end.end)
    }

    @Test
    fun `a server song with no match, and a song with no add token, are not found`() = runTest {
        val library = FakeLibrary(noToken = setOf("video"))
        val jellyfin = Source(
            LikeSource.JELLYFIN,
            connected = { true },
            read = { listOf(Liked("jellyfin://s/1", "m1"), Liked("jellyfin://s/2", null)) },
        )
        val end = run(listOf(youtube("video"), jellyfin), library)
        assertEquals(listOf("m1"), library.adds)
        assertEquals(Count(notFound = 1), end.counts[LikeSource.YOUTUBE])
        assertEquals(Count(added = 1, notFound = 1), end.counts[LikeSource.JELLYFIN])
    }

    @Test
    fun `not signed in sends nothing`() = runTest {
        val library = FakeLibrary()
        val end = run(listOf(youtube("a")), library, signedIn = false)
        assertEquals(End.NOT_SIGNED_IN, end.end)
        assertTrue(library.lookups.isEmpty())
    }

    @Test
    fun `a refused add counts as failed and the next song still goes`() = runTest {
        val library = FakeLibrary(refuse = setOf("b"))
        val end = run(listOf(youtube("a", "b", "c")), library)
        assertEquals(Count(added = 2, failed = 1), end.counts[LikeSource.YOUTUBE])
        assertEquals(End.DONE, end.end)
    }

    @Test
    fun `a rate limit is waited out and tried again`() = runTest {
        val library = FakeLibrary(limited = mapOf("a" to 2))
        val states = mutableListOf<LikesToLibrary.State>()
        val end = run(listOf(youtube("a")), library, states = states)
        assertEquals(Count(added = 1), end.counts[LikeSource.YOUTUBE])
        assertEquals(listOf("a", "a", "a"), library.lookups)
        assertTrue(states.any { it.step == LikesToLibrary.Step.WAITING })
        // Two waits: 1 s, then 2 s.
        assertTrue(currentTime >= 3_000)
    }

    @Test
    fun `failures in a row stop the sync and say so`() = runTest {
        val ids = (1..10).map { "f$it" }
        val library = FakeLibrary(failLookup = ids.toSet())
        val end = run(listOf(youtube(*ids.toTypedArray())), library)
        assertEquals(End.TOO_MANY_ERRORS, end.end)
        assertEquals(pace.maxFailuresInRow, library.lookups.size)
        assertEquals(Count(failed = pace.maxFailuresInRow), end.counts[LikeSource.YOUTUBE])
    }

    @Test
    fun `a success between failures resets the count`() = runTest {
        val bad = setOf("f1", "f2", "f3", "f4", "f6", "f7", "f8", "f9")
        val library = FakeLibrary(failLookup = bad)
        val end = run(listOf(youtube("f1", "f2", "f3", "f4", "ok", "f6", "f7", "f8", "f9")), library)
        assertEquals(End.DONE, end.end)
        assertEquals(Count(added = 1, failed = 8), end.counts[LikeSource.YOUTUBE])
    }

    @Test
    fun `cancel stops between songs and keeps what was added`() = runTest {
        val library = FakeLibrary()
        val states = mutableListOf<LikesToLibrary.State>()
        val job = launch {
            LikesToLibrary.run(listOf(youtube("a", "b", "c")), library, true, pace) {
                states += it
                // Hold the second lookup until the cancel.
                if (it.counts[LikeSource.YOUTUBE]?.added == 1 && library.gate == null) library.gate = CompletableDeferred()
            }
        }
        advanceUntilIdle()
        job.cancel()
        advanceUntilIdle()
        assertEquals(listOf("a"), library.adds)
        val last = states.last()
        assertEquals(End.CANCELLED, last.end)
        assertFalse(last.running)
        assertEquals(1, last.totals.added)
    }

    @Test
    fun `a second run adds nothing new`() = runTest {
        val library = FakeLibrary()
        run(listOf(youtube("a", "b")), library)
        val again = FakeLibrary(saved = library.library)
        val end = run(listOf(youtube("a", "b")), again)
        assertTrue(again.adds.isEmpty())
        assertEquals(Count(already = 2), end.counts[LikeSource.YOUTUBE])
    }

    @Test
    fun `progress counts each song of a source`() = runTest {
        val states = mutableListOf<LikesToLibrary.State>()
        run(listOf(youtube("a", "b", "c")), FakeLibrary(saved = setOf("a")), states = states)
        val checking = states.filter { it.step == LikesToLibrary.Step.CHECKING && it.source == LikeSource.YOUTUBE }
        assertEquals(3, checking.maxOf { it.total })
        assertEquals(listOf(0, 1, 2, 3), checking.map { it.done }.distinct())
    }

    @Test
    fun `backoff doubles up to the cap`() {
        assertEquals(1_000, LikesToLibrary.backoff(1, pace))
        assertEquals(2_000, LikesToLibrary.backoff(2, pace))
        assertEquals(4_000, LikesToLibrary.backoff(3, pace))
        assertEquals(8_000, LikesToLibrary.backoff(10, pace))
    }

    @Test
    fun `rate limits are told from other failures`() {
        assertTrue(LikesToLibrary.isRateLimit(IllegalStateException("HTTP 429")))
        assertTrue(LikesToLibrary.isRateLimit(IllegalStateException("RESOURCE_EXHAUSTED")))
        assertFalse(LikesToLibrary.isRateLimit(IllegalStateException("no menu for x")))
        assertFalse(LikesToLibrary.isRateLimit(IllegalStateException()))
    }

    @Test
    fun `a Plex like is four stars or more`() {
        fun track(rating: Double?) = PlexTrack(ratingKey = "1", title = "t", artist = "a", userRating = rating)
        assertTrue(PlexJson.liked(track(10.0)))
        assertTrue(PlexJson.liked(track(8.0)))
        assertFalse(PlexJson.liked(track(6.0)))
        assertFalse(PlexJson.liked(track(null)))
    }

    @Test
    fun `a Plex rating is read from the track`() {
        val page = PlexJson.parseTracks(
            """{"MediaContainer":{"size":2,"Metadata":[
                {"type":"track","ratingKey":"1","title":"Liked","grandparentTitle":"A","userRating":10},
                {"type":"track","ratingKey":"2","title":"Plain","grandparentTitle":"A"}]}}""",
        )
        assertEquals(listOf(true, false), page.items.map(PlexJson::liked))
    }
}
