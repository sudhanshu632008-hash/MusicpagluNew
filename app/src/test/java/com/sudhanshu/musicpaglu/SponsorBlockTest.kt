package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.sponsorblock.SkipState
import com.sudhanshu.musicpaglu.data.sponsorblock.SponsorBlock
import com.sudhanshu.musicpaglu.data.sponsorblock.SponsorBlock.Segment
import com.sudhanshu.musicpaglu.data.sponsorblock.SponsorBlockStore
import com.sudhanshu.musicpaglu.playback.SponsorBlockSkipper
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.MessageDigest

/** SponsorBlock: the private lookup, its answers, and the skipping. */
class SponsorBlockTest {
    private val video = "dQw4w9WgXcQ"

    // ── The lookup ──

    @Test
    fun onlyAShortHashOfTheIdIsSent() {
        val full = MessageDigest.getInstance("SHA-256").digest(video.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val prefix = SponsorBlock.hashPrefix(video)
        assertEquals(SponsorBlock.HASH_PREFIX_LENGTH, prefix.length)
        assertTrue(full.startsWith(prefix))
        val url = SponsorBlock.lookupUrl(video, listOf("sponsor", "music_offtopic"))
        assertTrue(url, url.startsWith("https://sponsor.ajay.app/api/skipSegments/$prefix?"))
        assertFalse("the id itself is never in the address", video in url)
        assertTrue(url.contains("actionTypes=%5B%22skip%22%5D"))
        assertTrue(url.contains("categories=%5B%22music_offtopic%22%2C%22sponsor%22%5D"))
    }

    @Test
    fun theAnswerIsReadForOurVideoOnlyAndLeniently() {
        val text = """[
          {"videoID":"someoneElse","segments":[{"segment":[0,30],"category":"sponsor","UUID":"x","actionType":"skip"}]},
          {"videoID":"$video","segments":[
            {"segment":[0.0,12.5],"category":"music_offtopic","UUID":"a","actionType":"skip","votes":3},
            {"segment":[100,110],"category":"sponsor","UUID":"b","actionType":"mute"},
            {"segment":[200,190],"category":"sponsor","UUID":"bad"},
            {"segment":["x"],"category":"sponsor","UUID":"bad2"},
            {"segment":[300,320],"category":"intro","UUID":"c"},
            {"segment":[400,420],"UUID":"nocat"},
            "junk"
          ]}
        ]"""
        val parts = SponsorBlock.parse(text, video, listOf("music_offtopic", "sponsor"))
        assertEquals(listOf(Segment(0, 12_500, "music_offtopic", "a")), parts)
        assertTrue(SponsorBlock.parse("<html>", video, listOf("sponsor")).isEmpty())
        assertTrue(SponsorBlock.parse("[]", video, listOf("sponsor")).isEmpty())
    }

    @Test
    fun thePlanMergesOverlapsDropsTinyPartsAndKeepsCategoriesOn() {
        val parts = listOf(
            Segment(10_000, 20_000, "sponsor", "a"),
            Segment(19_000, 25_000, "selfpromo", "b"),
            Segment(25_300, 30_000, "interaction", "c"),
            Segment(50_000, 50_600, "sponsor", "tiny"),
            Segment(60_000, 70_000, "intro", "off"),
        )
        val plan = SponsorBlock.plan(parts, setOf("sponsor", "selfpromo", "interaction"))
        assertEquals(listOf(Segment(10_000, 30_000, "sponsor", "a")), plan)
        assertTrue(SponsorBlock.plan(parts, emptySet()).isEmpty())
    }

    @Test
    fun partsMarkedOnAnotherLengthAreNotTrusted() {
        val parts = listOf(Segment(0, 21_800, "music_offtopic", "a", videoMs = 281_000))
        // The video itself: skipped.
        assertTrue(SponsorBlock.timingsMatch(parts, 282_000))
        // Its song version, a minute shorter: not.
        assertFalse(SponsorBlock.timingsMatch(parts, 228_000))
        // No length said: taken as they are.
        assertTrue(SponsorBlock.timingsMatch(listOf(Segment(0, 5_000, "sponsor", "b")), 100_000))
        // The answer carries the length.
        val text = """[{"videoID":"$video","segments":[{"segment":[0,21.8],"category":"music_offtopic","UUID":"a","videoDuration":281.5}]}]"""
        assertEquals(281_500L, SponsorBlock.parse(text, video, listOf("music_offtopic")).single().videoMs)
    }

    @Test
    fun theCategoriesStartAsDialOffersThem() {
        assertEquals(setOf("music_offtopic", "sponsor", "selfpromo", "interaction"), SponsorBlock.Category.defaultKeys)
    }

    // ── Skipping ──

    @Test
    fun aPartIsSkippedOnceAsItIsEntered() {
        val s = SkipState(listOf(Segment(30_000, 45_000, "sponsor", "a")))
        assertNull(s.at(10_000, 200_000))
        val action = s.at(30_100, 200_000)
        assertEquals(SkipState.Action.SeekTo(45_000, Segment(30_000, 45_000, "sponsor", "a")), action)
        // Not again in this play.
        assertNull(s.at(30_500, 200_000))
    }

    @Test
    fun theListenerSeekingIntoAPartOrUndoingHearsIt() {
        val part = Segment(30_000, 45_000, "sponsor", "a")
        val sought = SkipState(listOf(part))
        sought.soughtTo(35_000)
        assertNull(sought.at(35_200, 200_000))
        val undone = SkipState(listOf(part))
        assertTrue(undone.at(30_000, 200_000) is SkipState.Action.SeekTo)
        undone.undo("a")
        assertNull(undone.at(30_000, 200_000))
    }

    @Test
    fun aPartAtTheStartIsSkippedAndOneRunningToTheEndEndsTheTrack() {
        val start = SkipState(listOf(Segment(0, 8_000, "music_offtopic", "intro")))
        assertEquals(start.parts.first(), start.startPart())
        assertTrue(start.at(0, 180_000) is SkipState.Action.SeekTo)
        val end = SkipState(listOf(Segment(170_000, 179_800, "music_offtopic", "outro")))
        assertTrue(end.at(170_100, 180_000) is SkipState.Action.EndTrack)
    }

    @Test
    fun listeningTimeLeavesOutWhatWasSkipped() {
        val skipped = listOf(Segment(30_000, 45_000, "sponsor", "a"))
        assertEquals(60_000 - 15_000L, SkipState.heardMs(0, 60_000, skipped))
        assertEquals(10_000L, SkipState.heardMs(0, 10_000, skipped))
        assertEquals(0L, SkipState.heardMs(30_000, 45_000, skipped))
    }

    @Test
    fun onlyYouTubeIdsAreLookedUp() {
        assertTrue(SponsorBlockSkipper.isYouTubeId("dQw4w9WgXcQ"))
        assertFalse(SponsorBlockSkipper.isYouTubeId("jellyfin:server:item"))
        assertFalse(SponsorBlockSkipper.isYouTubeId("local:file.mp3"))
        assertFalse(SponsorBlockSkipper.isYouTubeId("plex://server/1"))
        assertFalse(SponsorBlockSkipper.isYouTubeId("12345"))
    }

    // ── The store, against a fake server ──

    private lateinit var server: MockWebServer
    private var answer: MockResponse = MockResponse().setResponseCode(404)
    private val asked = mutableListOf<String>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                asked += request.path.orEmpty()
                return answer
            }
        }
        server.start()
        SponsorBlockStore.reset()
        SponsorBlockStore.apiBase = server.url("/api").toString().trimEnd('/')
        SponsorBlockStore.now = { 1_000_000L }
    }

    @After
    fun tearDown() {
        server.shutdown()
        SponsorBlockStore.apiBase = SponsorBlock.API
        SponsorBlockStore.now = System::currentTimeMillis
        SponsorBlockStore.reset()
    }

    @Test
    fun theStoreAsksOnceAndKeepsTheAnswerForAWeek() = runBlocking {
        answer = MockResponse().setBody(
            """[{"videoID":"$video","segments":[{"segment":[5,15],"category":"sponsor","UUID":"a","actionType":"skip"}]}]""",
        )
        val first = SponsorBlockStore.parts(video)
        assertEquals(1, first.size)
        assertEquals(1, asked.size)
        assertFalse("the id is never sent", asked.single().contains(video))
        assertTrue(asked.single().startsWith("/api/skipSegments/${SponsorBlock.hashPrefix(video)}"))
        SponsorBlockStore.parts(video)
        assertEquals("kept: not asked again", 1, asked.size)
        // A week later it has gone stale.
        SponsorBlockStore.now = { 1_000_000L + SponsorBlockStore.TTL_MS + 1 }
        assertNull(SponsorBlockStore.cached(video))
    }

    @Test
    fun noPartsAndFailuresPlayTheSongAsItIs() = runBlocking {
        answer = MockResponse().setResponseCode(404)
        assertTrue(SponsorBlockStore.parts(video).isEmpty())
        assertEquals(emptyList<Segment>(), SponsorBlockStore.cached(video))
        // A 429: nothing, and nothing more is asked for a while.
        answer = MockResponse().setResponseCode(429)
        assertTrue(SponsorBlockStore.parts("aaaaaaaaaaa").isEmpty())
        val before = asked.size
        assertTrue(SponsorBlockStore.parts("bbbbbbbbbbb").isEmpty())
        assertEquals("backed off", before, asked.size)
    }
}
