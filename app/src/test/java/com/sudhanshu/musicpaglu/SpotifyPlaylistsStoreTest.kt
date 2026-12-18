package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LibraryDiskCache
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylist
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylistsHolder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SpotifyPlaylistsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val liked = SpotifyPlaylist("liked", "Liked Songs", null, "https://x/liked.png")
    private val old = SpotifyPlaylist("a", "Old \"mix\" ✓", "Me", null)
    private val new = SpotifyPlaylist("b", "New", "Me", "https://x/b.png")

    /** Spotify's answers, one for each read; a read waits until its answer is given. */
    private val answers = mutableListOf<CompletableDeferred<List<SpotifyPlaylist>>>()
    private val account = MutableStateFlow("cookie-1")

    private fun TestScope.holder(): Pair<SpotifyPlaylistsHolder, CoroutineScope> {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(dispatcher + Job())
        val holder = SpotifyPlaylistsHolder(folder.root, account, scope, dispatcher) {
            CompletableDeferred<List<SpotifyPlaylist>>().also { answers += it }.await()
        }
        holder.start()
        return holder to scope
    }

    @Test
    fun `the playlists come back as they were written`() {
        LibraryDiskCache.writeSpotify(folder.root, "cookie-1", listOf(liked, old, new))
        assertEquals(listOf(liked, old, new), LibraryDiskCache.readSpotify(folder.root, "cookie-1"))
        assertNull(LibraryDiskCache.readSpotify(folder.root, "cookie-2"))
    }

    @Test
    fun `the cookie is not in the file name`() {
        assertFalse(LibraryDiskCache.spotifyFile(folder.root, "secret-cookie").name.contains("secret"))
    }

    @Test
    fun `the kept list is there at once, and the fresh read replaces it`() = runTest {
        LibraryDiskCache.writeSpotify(folder.root, "cookie-1", listOf(liked, old))
        val (holder, scope) = holder()
        advanceUntilIdle()
        assertEquals(listOf(liked, old), holder.state.value.playlists)

        holder.refresh()
        runCurrent()
        assertEquals(listOf(liked, old), holder.state.value.playlists)
        assertFalse(holder.state.value.loading)

        answers.single().complete(listOf(liked, new, new))
        advanceUntilIdle()
        // A playlist that Spotify gives twice is held once.
        assertEquals(listOf(liked, new), holder.state.value.playlists)
        assertEquals(listOf(liked, new), LibraryDiskCache.readSpotify(folder.root, "cookie-1"))
        scope.cancel()
    }

    @Test
    fun `with nothing kept the first read shows as loading`() = runTest {
        val (holder, scope) = holder()
        advanceUntilIdle()
        holder.refresh()
        assertTrue(holder.state.value.loading)
        runCurrent()
        // A second request while one runs does not start another.
        holder.refresh()
        runCurrent()
        assertEquals(1, answers.size)
        scope.cancel()
    }

    @Test
    fun `a read that fails leaves the kept list`() = runTest {
        LibraryDiskCache.writeSpotify(folder.root, "cookie-1", listOf(liked, old))
        val (holder, scope) = holder()
        advanceUntilIdle()
        holder.refresh()
        runCurrent()
        answers.single().completeExceptionally(IllegalStateException("offline"))
        advanceUntilIdle()
        assertEquals(listOf(liked, old), holder.state.value.playlists)
        assertEquals("offline", holder.state.value.error)
        assertEquals(listOf(liked, old), LibraryDiskCache.readSpotify(folder.root, "cookie-1"))
        scope.cancel()
    }

    @Test
    fun `a pull shows until its read is done`() = runTest {
        val (holder, scope) = holder()
        advanceUntilIdle()
        holder.refresh(byPull = true)
        runCurrent()
        assertTrue(holder.state.value.pulled)
        answers.single().complete(listOf(liked))
        advanceTimeBy(100)
        assertTrue(holder.state.value.pulled)
        advanceUntilIdle()
        assertFalse(holder.state.value.pulled)
        scope.cancel()
    }

    @Test
    fun `sign-out deletes the list, and a read that lands late is dropped`() = runTest {
        LibraryDiskCache.writeSpotify(folder.root, "cookie-1", listOf(liked, old))
        val (holder, scope) = holder()
        advanceUntilIdle()
        holder.refresh()
        runCurrent()

        account.value = ""
        advanceUntilIdle()
        answers.single().complete(listOf(liked, new))
        advanceUntilIdle()

        assertTrue(holder.state.value.playlists.isEmpty())
        assertTrue(folder.root.listFiles().orEmpty().isEmpty())
        scope.cancel()
    }

    @Test
    fun `another account does not see the first one's list`() = runTest {
        LibraryDiskCache.writeSpotify(folder.root, "cookie-1", listOf(liked, old))
        val (holder, scope) = holder()
        advanceUntilIdle()
        account.value = "cookie-2"
        advanceUntilIdle()
        assertTrue(holder.state.value.playlists.isEmpty())
        assertNull(LibraryDiskCache.readSpotify(folder.root, "cookie-1"))
        scope.cancel()
    }
}
