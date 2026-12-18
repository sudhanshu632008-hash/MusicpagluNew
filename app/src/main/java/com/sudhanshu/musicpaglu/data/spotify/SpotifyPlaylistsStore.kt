package com.sudhanshu.musicpaglu.data.spotify

import android.content.Context
import com.sudhanshu.musicpaglu.data.LibraryDiskCache
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

/** The Spotify account's playlists as they are held now. */
data class SpotifyPlaylistsState(
    /** The session cookie they belong to; blank when signed out. */
    val account: String = "",
    val playlists: List<SpotifyPlaylist> = emptyList(),
    /** A read is running and there is nothing to show yet. */
    val loading: Boolean = false,
    /** A read that the listener pulled the page down for is running. */
    val pulled: Boolean = false,
    /** Why the last read failed. */
    val error: String? = null,
)

/**
 * The Spotify account's playlists, held in memory and on disk
 * ([LibraryDiskCache]), so the Spotify view opens with them at once while a
 * fresh read runs behind it. A read that fails leaves the held list as it was.
 * Sign-out, or another account, deletes the old list.
 *
 * [account] is the Spotify session cookie. [scope] is single-threaded (the main
 * thread in the app); [disk] runs one task at a time, so a write can not land
 * after the delete of a sign-out.
 */
class SpotifyPlaylistsHolder(
    private val dir: File,
    private val account: StateFlow<String>,
    private val scope: CoroutineScope,
    private val disk: CoroutineDispatcher,
    private val fetch: suspend () -> List<SpotifyPlaylist>,
) {
    private val _state = MutableStateFlow(SpotifyPlaylistsState())
    val state: StateFlow<SpotifyPlaylistsState> = _state.asStateFlow()
    private var read: Job? = null

    /** Follows the account: loads its kept list, and deletes every other one. */
    fun start() {
        scope.launch {
            account.collect { cookie ->
                switchTo(cookie)
                val kept = withContext(disk) {
                    LibraryDiskCache.keepOnlySpotify(dir, cookie.ifBlank { null })
                    // A list kept by an older version can still hold the DJ.
                    if (cookie.isBlank()) null else LibraryDiskCache.readSpotify(dir, cookie)?.filterNot(::isSpotifyDj)
                } ?: return@collect
                _state.update {
                    if (it.account == cookie && it.playlists.isEmpty()) {
                        it.copy(playlists = kept, loading = false, error = null)
                    } else {
                        it
                    }
                }
            }
        }
    }

    /** Reads the list again, unless a read is running. [byPull]: the listener pulled the page down. */
    fun refresh(byPull: Boolean = false) {
        val cookie = account.value
        if (cookie.isBlank()) return
        switchTo(cookie)
        if (byPull) _state.update { it.copy(pulled = true) }
        if (read?.isActive == true) return
        _state.update { it.copy(loading = it.playlists.isEmpty(), error = null) }
        read = scope.launch {
            try {
                // A playlist twice would be two cards with one key.
                val fresh = fetch().distinctBy { it.id }
                if (account.value != cookie) return@launch
                _state.update { it.copy(playlists = fresh, loading = false) }
                withContext(disk) {
                    if (account.value == cookie) LibraryDiskCache.writeSpotify(dir, cookie, fresh)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (account.value != cookie) return@launch
                _state.update { it.copy(loading = false, error = e.message ?: e.javaClass.simpleName) }
            }
            if (_state.value.pulled) {
                // A very quick answer must not take the pull mark away before it is seen.
                delay(PULL_SHOWN_MS)
                _state.update { it.copy(pulled = false) }
            }
        }
    }

    /** Takes a playlist that was just deleted off the list, without waiting for Spotify to say so. */
    fun remove(id: String) {
        val cookie = account.value
        if (cookie.isBlank() || _state.value.account != cookie) return
        // A read that was running may still hold it.
        read?.cancel()
        read = null
        _state.update { state ->
            state.copy(playlists = state.playlists.filterNot { it.id == id }, loading = false, pulled = false)
        }
        val left = _state.value.playlists
        scope.launch { withContext(disk) { if (account.value == cookie) LibraryDiskCache.writeSpotify(dir, cookie, left) } }
    }

    private fun switchTo(cookie: String) {
        if (_state.value.account == cookie) return
        read?.cancel()
        read = null
        _state.value = SpotifyPlaylistsState(account = cookie)
    }

    private companion object {
        const val PULL_SHOWN_MS = 600L
    }
}

/** The app's one [SpotifyPlaylistsHolder]. */
object SpotifyPlaylistsStore {
    private lateinit var holder: SpotifyPlaylistsHolder

    val state: StateFlow<SpotifyPlaylistsState> get() = holder.state

    /** At app start, after [AppSettings.init]: the kept list is in memory before the first tap. */
    fun init(context: Context) {
        holder = SpotifyPlaylistsHolder(
            dir = context.cacheDir,
            account = AppSettings.spotifySpdcToken,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            disk = Dispatchers.IO.limitedParallelism(1),
            fetch = { SpotifyLibrary.playlists() },
        )
        holder.start()
    }

    fun refresh(byPull: Boolean = false) = holder.refresh(byPull)

    fun remove(id: String) = holder.remove(id)
}
