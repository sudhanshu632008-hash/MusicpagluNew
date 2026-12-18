package com.sudhanshu.musicpaglu.jellyfin

import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinApi
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinAuth
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinHttp
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinHttpException
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLibrary
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinLog
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinStore
import com.sudhanshu.musicpaglu.data.jellyfin.JellyfinTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.net.UnknownHostException

/**
 * The Jellyfin client against [FakeJellyfinServer]: sign-in (password and
 * Quick Connect), the plain http route, paging, a sign-out by the server
 * (401), the played mark and the log.
 */
class JellyfinServerTest {
    private class Memory : JellyfinStore.Backing {
        override var account: String? = null
        override var deviceId: String? = null
    }

    private val memory = Memory()
    private lateinit var fake: FakeJellyfinServer

    @Before
    fun setUp() {
        JellyfinLog.toLogcat = false
        JellyfinLog.clear()
        JellyfinStore.init(memory)
        JellyfinStore.clear()
        JellyfinAuth.cancel()
    }

    @After
    fun tearDown() {
        JellyfinAuth.cancel()
        JellyfinStore.clear()
        JellyfinHttp.allowPlainHttp(null)
        if (::fake.isInitialized) fake.close()
    }

    private fun start(songs: Int = 12, sparse: Boolean = false): FakeJellyfinServer =
        FakeJellyfinServer(songs, sparse).start().also { fake = it }

    private fun signInDirect(server: FakeJellyfinServer) {
        JellyfinHttp.allowPlainHttp(server.base)
        val result = JellyfinApi.authenticate(server.base, FakeJellyfinServer.USER, FakeJellyfinServer.PASSWORD)
        JellyfinStore.save(
            JellyfinStore.Account(
                base = server.base,
                serverId = result.serverId!!,
                serverName = "Fake",
                userId = result.userId,
                userName = result.userName,
                token = result.token,
                plainHttpAllowed = true,
            ),
        )
    }

    private suspend fun awaitStep(predicate: (JellyfinAuth.Step) -> Boolean): JellyfinAuth.Step =
        withTimeout(10_000) { JellyfinAuth.step.first(predicate) }

    @Test
    fun aPasswordSignInAsksAboutPlainHttpFirstThenKeepsTheTokenOnTheDeviceOnly() = runBlocking {
        val server = start()
        JellyfinAuth.signIn(server.base, FakeJellyfinServer.USER, FakeJellyfinServer.PASSWORD)
        val ask = awaitStep { it is JellyfinAuth.Step.ConfirmPlain }
        assertEquals(server.base, (ask as JellyfinAuth.Step.ConfirmPlain).base)
        // Nothing was sent to the plain address before the yes.
        assertTrue(server.requests.isEmpty())
        JellyfinAuth.confirmPlain()
        awaitStep { it == JellyfinAuth.Step.Done }

        val account = JellyfinStore.account!!
        assertEquals(FakeJellyfinServer.TOKEN, account.token)
        assertEquals(FakeJellyfinServer.SERVER_ID, account.serverId)
        assertEquals(FakeJellyfinServer.USER_ID, account.userId)
        assertTrue(account.plainHttpAllowed)
        assertTrue(JellyfinStore.signedIn.value)
        // Kept where the device keeps it, and never the password.
        val stored = memory.account!!
        assertTrue(FakeJellyfinServer.TOKEN in stored)
        assertFalse(FakeJellyfinServer.PASSWORD in stored.replace("\"plainHttpAllowed\"", ""))
        assertFalse(FakeJellyfinServer.TOKEN in account.toString())

        // The password went in the body; no request carried a token or secret in its address.
        server.requests.forEach { r ->
            val path = r.path.orEmpty()
            assertFalse(path, "api_key" in path || FakeJellyfinServer.TOKEN in path || FakeJellyfinServer.PASSWORD in path)
            assertTrue(r.getHeader("Authorization").orEmpty().startsWith("MediaBrowser Client=\"Music Paglu\""))
            // Sent through the alias, with the real name in Host.
            assertEquals("127.0.0.1:${server.server.port}", r.getHeader("Host"))
        }
    }

    @Test
    fun aWrongPasswordSaysSoAndSavesNothing() = runBlocking {
        val server = start()
        JellyfinHttp.allowPlainHttp(server.base)
        JellyfinAuth.signIn(server.base, FakeJellyfinServer.USER, "nope")
        val failed = awaitStep { it is JellyfinAuth.Step.Failed } as JellyfinAuth.Step.Failed
        assertEquals(JellyfinAuth.Problem.BAD_LOGIN, failed.problem)
        assertNull(JellyfinStore.account)
        assertTrue(JellyfinLog.text("").contains("POST /Users/AuthenticateByName → 401"))
        assertFalse(JellyfinLog.text("").contains("nope"))
    }

    @Test
    fun anAddressWithNoServerSaysSo() = runBlocking {
        JellyfinAuth.signIn("https://127.0.0.1:1", "a", "b")
        val failed = awaitStep { it is JellyfinAuth.Step.Failed } as JellyfinAuth.Step.Failed
        assertEquals(JellyfinAuth.Problem.NO_SERVER, failed.problem)
        JellyfinAuth.signIn("not an address", "a", "b")
        assertEquals(JellyfinAuth.Problem.BAD_ADDRESS, (JellyfinAuth.step.value as JellyfinAuth.Step.Failed).problem)
    }

    @Test
    fun quickConnectShowsTheCodeThenSignsIn() = runBlocking {
        val server = start()
        server.quickConnectPolls = 1
        JellyfinHttp.allowPlainHttp(server.base)
        JellyfinAuth.quickConnect(server.base)
        val code = awaitStep { it is JellyfinAuth.Step.QuickConnect } as JellyfinAuth.Step.QuickConnect
        assertEquals(FakeJellyfinServer.QUICK_CODE, code.code)
        awaitStep { it == JellyfinAuth.Step.Done }
        assertEquals(FakeJellyfinServer.TOKEN, JellyfinStore.account?.token)
        // The Quick Connect secret is never in the log.
        assertFalse(JellyfinLog.text("").contains(FakeJellyfinServer.QUICK_SECRET))
    }

    @Test
    fun thePlainAliasResolvesOnlyForTheServerTheListenerAllowed() {
        JellyfinHttp.allowPlainHttp(null)
        try {
            JellyfinHttp.resolveForTest(JellyfinHttp.PLAIN_ALIAS)
            fail("The alias must not resolve when no server is allowed")
        } catch (_: UnknownHostException) {
        }
        JellyfinHttp.allowPlainHttp("http://127.0.0.1:8096")
        assertEquals("127.0.0.1", JellyfinHttp.resolveForTest(JellyfinHttp.PLAIN_ALIAS).single().hostAddress)
        // Only that host and port go through it; an https address, or another host, as it is.
        val allowed = JellyfinHttp.route(Request.Builder().url("http://127.0.0.1:8096/Items").build())
        assertEquals(JellyfinHttp.PLAIN_ALIAS, allowed.url.host)
        assertEquals("127.0.0.1:8096", allowed.header("Host"))
        assertEquals("127.0.0.1", JellyfinHttp.route(Request.Builder().url("http://127.0.0.1:9000/x").build()).url.host)
        assertEquals("nas", JellyfinHttp.route(Request.Builder().url("http://nas:8096/x").build()).url.host)
        assertEquals("127.0.0.1", JellyfinHttp.route(Request.Builder().url("https://127.0.0.1:8096/x").build()).url.host)
        // An https address never turns plain http on.
        JellyfinHttp.allowPlainHttp("https://nas")
        assertFalse(JellyfinHttp.plainHttpAllowedFor("http://nas"))
    }

    @Test
    fun theLibraryIsReadInPagesUntilTheTotal() {
        val server = start(songs = 1203)
        signInDirect(server)
        val tracks = JellyfinApi.readAll(idOf = JellyfinTrack::id) { start, limit ->
            JellyfinApi.tracksPage(FakeJellyfinServer.MUSIC_VIEW, start, limit)
        }
        assertEquals(1203, tracks.size)
        val pages = server.requests.filter { it.requestUrl?.encodedPath == "/Items" }
        assertEquals(listOf("0", "500", "1000"), pages.map { it.requestUrl!!.queryParameter("startIndex") })
        assertTrue(pages.all { it.requestUrl!!.queryParameter("limit") == "500" })
    }

    @Test
    fun pagingStopsOnAShortOrRepeatedPage() {
        var calls = 0
        val short = JellyfinApi.readAll(pageSize = 10, idOf = { it: String -> it }) { start, _ ->
            calls++
            // The server says 100 but sends a short page: that is the end.
            com.sudhanshu.musicpaglu.data.jellyfin.JellyfinPage((start until start + 4).map { "s$it" }, 100, 4)
        }
        assertEquals(4, short.size)
        assertEquals(1, calls)
        calls = 0
        val stuck = JellyfinApi.readAll(pageSize = 2, idOf = { it: String -> it }) { _, _ ->
            calls++
            // A server that ignores startIndex: the same page again ends it.
            com.sudhanshu.musicpaglu.data.jellyfin.JellyfinPage(listOf("a", "b"), 1000, 2)
        }
        assertEquals(listOf("a", "b"), stuck)
        assertEquals(2, calls)
    }

    @Test
    fun theLibraryPlaylistsAndASparseServer() = runBlocking {
        val server = start(songs = 7, sparse = true)
        signInDirect(server)
        val songs = JellyfinLibrary.songs()
        assertEquals(7, songs.size)
        assertTrue(songs.all { JellyfinConfig.parseUri(it.localUri!!)?.first == FakeJellyfinServer.SERVER_ID })
        assertEquals("The Test Pattern", songs.first().artist)
        // Sparse rows: no run time, no picture, but a row all the same.
        assertNull(songs[1].durationText)
        assertNull(songs[1].thumbnailUrl)
        val lists = JellyfinLibrary.loadPlaylists()
        assertEquals(listOf(FakeJellyfinServer.PLAYLIST_ID), lists.map { it.id })
        val inList = JellyfinLibrary.playlistSongs(FakeJellyfinServer.PLAYLIST_ID)
        // Kept in its order, a song twice included.
        assertEquals(listOf(server.trackId(2), server.trackId(0), server.trackId(2)), inList.map { JellyfinConfig.itemIdOf(it.videoId) })
        JellyfinLibrary.clear()
    }

    @Test
    fun thePlayedMarkReachesTheServer() {
        val server = start()
        signInDirect(server)
        JellyfinApi.markPlayed(server.trackId(3))
        assertEquals(listOf(server.trackId(3)), server.played)
        val call = server.requests.last()
        assertEquals("POST", call.method)
        assertEquals(FakeJellyfinServer.USER_ID, call.requestUrl!!.queryParameter("userId"))
    }

    @Test
    fun aStreamAndACoverComeWithTheTokenInAHeader() {
        val server = start()
        signInDirect(server)
        val account = JellyfinStore.account!!
        val stream = JellyfinHttp.client.newCall(
            Request.Builder().url(account.base + JellyfinConfig.streamPath(server.trackId(0), account.userId, "dev", null)).build(),
        ).execute()
        stream.use {
            assertEquals(200, it.code)
            assertEquals("audio/wav", it.header("Content-Type"))
            assertTrue(it.body.bytes().size > 44)
        }
        val cover = com.sudhanshu.musicpaglu.data.jellyfin.JellyfinArt.bytes(
            JellyfinConfig.artUrl(account.serverId, "album0000000000000000000000000", "tag0")!!,
            160,
        )
        assertTrue(cover.size > 100)
        val streamCall = server.requests.first { it.requestUrl!!.encodedPath.endsWith("/universal") }
        assertTrue("Token=\"${FakeJellyfinServer.TOKEN}\"" in streamCall.getHeader("Authorization").orEmpty())
        assertNull(streamCall.requestUrl!!.queryParameter("api_key"))
    }

    @Test
    fun a401MidSessionSignsOutWithoutACrashAndKeepsTheAddress() {
        val server = start()
        signInDirect(server)
        server.tokenValid = false
        try {
            JellyfinApi.musicViews()
            fail("A 401 must throw")
        } catch (e: JellyfinHttpException) {
            assertEquals(401, e.code)
        }
        assertFalse(JellyfinStore.signedIn.value)
        assertTrue(JellyfinStore.expired.value)
        val kept = JellyfinStore.account
        assertNotNull(kept)
        assertEquals(server.base, kept!!.base)
        assertEquals("", kept.token)
        assertTrue(JellyfinLog.text("").contains("GET /UserViews → 401"))
    }

    @Test
    fun theTokenIsNeverSentToAnotherServer() {
        val server = start()
        signInDirect(server)
        FakeJellyfinServer().start().use { other ->
            JellyfinHttp.client.newCall(Request.Builder().url(other.base + "/UserViews").build()).execute().close()
            val auth = other.requests.single().getHeader("Authorization").orEmpty()
            assertFalse(auth, "Token=" in auth)
        }
    }
}
