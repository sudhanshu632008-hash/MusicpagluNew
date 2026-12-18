package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LikeSource
import com.sudhanshu.musicpaglu.data.LikesMissed
import com.sudhanshu.musicpaglu.data.LikesSyncResults
import com.sudhanshu.musicpaglu.data.LikesToLibrary
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Count
import com.sudhanshu.musicpaglu.data.LikesToLibrary.End
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Liked
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Outcome
import com.sudhanshu.musicpaglu.data.LikesToLibrary.Source
import com.sudhanshu.musicpaglu.data.model.SongMenu
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The results page of "Sync likes to library": the kept list, picks by hand, and Rescan. */
@OptIn(ExperimentalCoroutinesApi::class)
class LikesSyncResultsTest {

    private class FakeLibrary(
        saved: Set<String> = emptySet(),
        val noToken: Set<String> = emptySet(),
        val refuse: Set<String> = emptySet(),
    ) : LikesToLibrary.Library {
        val library = saved.toMutableSet()
        val lookups = mutableListOf<String>()
        val adds = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun savedIds(): Set<String> = emptySet()

        override suspend fun lookup(videoId: String): Result<SongMenu> {
            lookups += videoId
            gate?.await()
            return Result.success(
                SongMenu(null, videoId in library, if (videoId in noToken) null else "add", if (videoId in noToken) null else "remove"),
            )
        }

        override suspend fun add(videoId: String, menu: SongMenu): Result<SongMenu> {
            adds += videoId
            if (videoId in refuse) return Result.failure(IllegalStateException("not confirmed"))
            library += videoId
            return Result.success(menu.copy(inLibrary = true))
        }
    }

    private val pace = LikesToLibrary.Pace(lookupGapMs = 1, addGapMs = 1, firstBackoffMs = 10, maxBackoffMs = 100)

    private fun spotify(key: String, failed: Boolean = false, videoId: String? = null) =
        LikesMissed(LikeSource.SPOTIFY, key, "Song $key", "Artist", durationText = "3:00", videoId = videoId, failed = failed)

    private fun plex(key: String) = LikesMissed(LikeSource.PLEX, key, "Plex $key", "Band", songId = "plexid-$key")

    @Test
    fun `the list keeps songs with no match and failed songs, not added ones`() {
        val item = Liked("sp1", null, "Title", "Artist")
        assertEquals(false, LikesSyncResults.missedOf(LikeSource.SPOTIFY, item, null, Outcome.NOT_FOUND)?.failed)
        assertEquals(true, LikesSyncResults.missedOf(LikeSource.SPOTIFY, item, "v1", Outcome.FAILED)?.failed)
        assertEquals("v1", LikesSyncResults.missedOf(LikeSource.SPOTIFY, item, "v1", Outcome.FAILED)?.videoId)
        assertNull(LikesSyncResults.missedOf(LikeSource.SPOTIFY, item, "v1", Outcome.ADDED))
        assertNull(LikesSyncResults.missedOf(LikeSource.SPOTIFY, item, "v1", Outcome.ALREADY))
        assertNull(LikesSyncResults.missedOf(LikeSource.SPOTIFY, item, "v1", Outcome.DUPLICATE))
        // A YouTube video with no add token: nothing to match, so not listed.
        assertNull(LikesSyncResults.missedOf(LikeSource.YOUTUBE, Liked("v2", "v2"), "v2", Outcome.NOT_FOUND))
        // A YouTube add that failed: listed, for Rescan.
        assertEquals(true, LikesSyncResults.missedOf(LikeSource.YOUTUBE, Liked("v3", "v3"), "v3", Outcome.FAILED)?.failed)
    }

    @Test
    fun `a whole sync gives the list through its outcomes`() = runTest {
        val missed = mutableListOf<LikesMissed>()
        val source = Source(
            LikeSource.SPOTIFY,
            connected = { true },
            read = { listOf(Liked("a", null, "A", "X"), Liked("b", null, "B", "X")) },
            match = { Result.success(if (it.key == "a") "va" else null) },
        )
        LikesToLibrary.run(listOf(source), FakeLibrary(), true, pace, onOutcome = { s, item, videoId, outcome ->
            LikesSyncResults.missedOf(s, item, videoId, outcome)?.let { missed += it }
        }) {}
        assertEquals(listOf("b"), missed.map { it.key })
    }

    @Test
    fun `results read back the same after a restart`() {
        val results = LikesSyncResults(
            at = 123,
            end = End.CANCELLED,
            counts = mapOf(LikeSource.YOUTUBE to Count(added = 2, already = 5), LikeSource.PLEX to Count(notFound = 1)),
            missed = listOf(spotify("s1"), plex("plex://srv/1"), spotify("s2", failed = true, videoId = "v")),
        )
        assertEquals(results, LikesSyncResults.decode(LikesSyncResults.encode(results)))
        assertNull(LikesSyncResults.decode(null))
        assertNull(LikesSyncResults.decode("not json"))
    }

    @Test
    fun `a pick that is added leaves the list and moves the count`() {
        val entry = spotify("s1")
        val before = LikesSyncResults(counts = mapOf(LikeSource.SPOTIFY to Count(added = 1, notFound = 2)), missed = listOf(entry, spotify("s2")))
        val after = LikesSyncResults.afterPick(before, entry, "v1", Outcome.ADDED)
        assertEquals(listOf("s2"), after.missed.map { it.key })
        assertEquals(Count(added = 2, notFound = 1), after.counts[LikeSource.SPOTIFY])
    }

    @Test
    fun `a pick already in the library counts as already there`() {
        val entry = plex("plex://srv/1")
        val before = LikesSyncResults(counts = mapOf(LikeSource.PLEX to Count(notFound = 1)), missed = listOf(entry))
        val after = LikesSyncResults.afterPick(before, entry, "v1", Outcome.ALREADY)
        assertTrue(after.missed.isEmpty())
        assertEquals(Count(already = 1), after.counts[LikeSource.PLEX])
    }

    @Test
    fun `a pick that cannot be added leaves the list, counts unchanged`() {
        val entry = spotify("s1")
        val before = LikesSyncResults(counts = mapOf(LikeSource.SPOTIFY to Count(notFound = 1)), missed = listOf(entry))
        val after = LikesSyncResults.afterPick(before, entry, "v1", Outcome.NOT_FOUND)
        assertTrue(after.missed.isEmpty())
        assertEquals(Count(notFound = 1), after.counts[LikeSource.SPOTIFY])
    }

    @Test
    fun `a pick whose add fails stays as failed, with its song`() {
        val entry = spotify("s1")
        val before = LikesSyncResults(counts = mapOf(LikeSource.SPOTIFY to Count(notFound = 1)), missed = listOf(entry))
        val after = LikesSyncResults.afterPick(before, entry, "v1", Outcome.FAILED)
        assertEquals(1, after.missed.size)
        assertTrue(after.missed[0].failed)
        assertEquals("v1", after.missed[0].videoId)
        assertEquals(Count(failed = 1), after.counts[LikeSource.SPOTIFY])
    }

    @Test
    fun `the pick add sends nothing for a song already in the library`() = runTest {
        val library = FakeLibrary(saved = setOf("v1"), noToken = setOf("video"))
        assertEquals(Outcome.ALREADY, LikesToLibrary.addOne("v1", library, pace))
        assertEquals(Outcome.NOT_FOUND, LikesToLibrary.addOne("video", library, pace))
        assertEquals(Outcome.ADDED, LikesToLibrary.addOne("v2", library, pace))
        assertEquals(listOf("v2"), library.adds)
    }

    @Test
    fun `rescan reads only the list, YouTube songs as they are and the rest matched again`() {
        val items = LikesSyncResults.rescanItems(
            listOf(
                spotify("s1", failed = true, videoId = "old"),
                LikesMissed(LikeSource.YOUTUBE, "yt1", "Y", "Z", videoId = "yt1", failed = true),
                plex("p1"),
            ),
        )
        assertEquals(listOf(LikeSource.YOUTUBE, LikeSource.SPOTIFY, LikeSource.PLEX), items.keys.toList())
        assertEquals("yt1", items.getValue(LikeSource.YOUTUBE).single().videoId)
        assertNull(items.getValue(LikeSource.SPOTIFY).single().videoId)
        assertNull(items.getValue(LikeSource.PLEX).single().videoId)
        assertEquals("plexid-p1", items.getValue(LikeSource.PLEX).single().songId)
    }

    /** A Rescan as the app runs it: the engine over [LikesSyncResults.rescanItems], then [LikesSyncResults.afterRescan]. */
    private suspend fun rescan(
        before: LikesSyncResults,
        library: LikesToLibrary.Library,
        matches: Map<String, String?>,
        onState: (LikesToLibrary.State) -> Unit = {},
    ): LikesSyncResults {
        val tried = HashMap<String, Pair<Outcome, String?>>()
        val sources = LikesSyncResults.rescanItems(before.missed).map { (source, items) ->
            Source(source, { true }, { items }, { Result.success(it.videoId ?: matches[it.key]) })
        }
        val end = LikesToLibrary.run(sources, library, true, pace, onOutcome = { s, item, videoId, outcome ->
            tried["${s.name}|${item.key}"] = outcome to videoId
        }, onState = onState)
        return LikesSyncResults.afterRescan(before, tried, end.end, 1)
    }

    @Test
    fun `rescan looks up only the listed songs and updates the counts`() = runTest {
        val library = FakeLibrary()
        val before = LikesSyncResults(
            counts = mapOf(LikeSource.SPOTIFY to Count(added = 10, notFound = 2, failed = 1)),
            missed = listOf(spotify("s1"), spotify("s2"), spotify("s3", failed = true)),
        )
        val after = rescan(before, library, matches = mapOf("s1" to "v1", "s2" to null, "s3" to "v3"))
        assertEquals(listOf("v1", "v3"), library.lookups)
        assertEquals(listOf("s2"), after.missed.map { it.key })
        assertFalse(after.missed.single().failed)
        assertEquals(Count(added = 12, notFound = 1, failed = 0), after.counts[LikeSource.SPOTIFY])
        assertEquals(End.DONE, after.end)
    }

    @Test
    fun `a cancelled rescan keeps the songs it did not reach`() = runTest {
        val library = FakeLibrary()
        val before = LikesSyncResults(
            counts = mapOf(LikeSource.SPOTIFY to Count(notFound = 3)),
            missed = listOf(spotify("s1"), spotify("s2"), spotify("s3")),
        )
        var result: LikesSyncResults? = null
        val job = launch {
            val tried = HashMap<String, Pair<Outcome, String?>>()
            val sources = LikesSyncResults.rescanItems(before.missed).map { (source, items) ->
                Source(source, { true }, { items }, { Result.success("v-" + it.key) })
            }
            var end: LikesToLibrary.State? = null
            try {
                LikesToLibrary.run(sources, library, true, pace, onOutcome = { s, item, videoId, outcome ->
                    tried["${s.name}|${item.key}"] = outcome to videoId
                    // Hold the next song until the cancel.
                    if (library.gate == null) library.gate = CompletableDeferred()
                }) { end = it }
            } finally {
                result = LikesSyncResults.afterRescan(before, tried, end?.end, 1)
            }
        }
        advanceUntilIdle()
        job.cancel()
        advanceUntilIdle()
        val after = result!!
        assertEquals(listOf("v-s1"), library.adds)
        assertEquals(listOf("s2", "s3"), after.missed.map { it.key })
        assertEquals(Count(added = 1, notFound = 2), after.counts[LikeSource.SPOTIFY])
        assertEquals(End.CANCELLED, after.end)
    }

    @Test
    fun `a completed rescan keeps a stopped sync's end, a stopped rescan says so`() {
        val before = LikesSyncResults(end = End.TOO_MANY_ERRORS, missed = listOf(spotify("s1")))
        assertEquals(End.TOO_MANY_ERRORS, LikesSyncResults.afterRescan(before, emptyMap(), End.DONE, 1).end)
        assertEquals(End.CANCELLED, LikesSyncResults.afterRescan(before, emptyMap(), End.CANCELLED, 1).end)
        assertEquals(End.DONE, LikesSyncResults.afterRescan(before.copy(end = End.DONE), emptyMap(), End.DONE, 1).end)
    }

    @Test
    fun `a YouTube song with no add token leaves the list on rescan`() = runTest {
        val entry = LikesMissed(LikeSource.YOUTUBE, "yt1", "Y", "Z", videoId = "yt1", failed = true)
        val before = LikesSyncResults(counts = mapOf(LikeSource.YOUTUBE to Count(failed = 1)), missed = listOf(entry))
        val after = rescan(before, FakeLibrary(noToken = setOf("yt1")), matches = emptyMap())
        assertTrue(after.missed.isEmpty())
        assertEquals(Count(notFound = 1), after.counts[LikeSource.YOUTUBE])
    }
}
