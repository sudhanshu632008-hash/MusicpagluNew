package com.sudhanshu.musicpaglu.data.plex

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Signing in to Plex, step by step: a PIN, the listener signing in on
 * plex.tv in the browser, then a server and a music library to read.
 *
 * Runs on its own scope: the listener leaves the app for the browser, and
 * the wait for the PIN must not end with the screen that started it.
 */
object PlexAuth {
    sealed interface Step {
        data object Idle : Step

        /** Asking plex.tv for a PIN, or for the servers. */
        data object Working : Step

        /** The browser is open on [url]; Dial asks every two seconds whether the sign-in is done. */
        data class Waiting(val url: String) : Step

        data class PickServer(val servers: List<PlexServer>) : Step

        data class PickLibrary(val serverName: String, val sections: List<PlexSection>) : Step

        /** The chosen server has no music library. */
        data class NoMusic(val serverName: String) : Step

        data object NoServers : Step

        data class Failed(val message: String) : Step

        data object Done : Step
    }

    private const val POLL_MS = 2_000L

    /** Plex gives a PIN about 30 minutes; the wait gives up well before. */
    private const val MAX_WAIT_MS = 10 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private val _step = MutableStateFlow<Step>(Step.Idle)
    val step: StateFlow<Step> = _step.asStateFlow()

    /** Starts a sign-in; [openUrl] opens plex.tv's sign-in page in the browser. */
    fun start(openUrl: (String) -> Unit) {
        job?.cancel()
        _step.value = Step.Working
        job = scope.launch {
            val pin = runCatching { PlexApi.createPin() }.getOrElse {
                _step.value = Step.Failed(it.message.orEmpty())
                return@launch
            }
            val url = PlexConfig.authUrl(PlexStore.clientId, pin.code)
            _step.value = Step.Waiting(url)
            kotlinx.coroutines.withContext(Dispatchers.Main) { openUrl(url) }
            val limit = minOf(MAX_WAIT_MS, (pin.expiresInSeconds ?: 1800L) * 1000L)
            val until = System.currentTimeMillis() + limit
            var token: String? = null
            while (System.currentTimeMillis() < until) {
                delay(POLL_MS)
                token = runCatching { PlexApi.checkPin(pin.id).authToken }.getOrNull()
                if (token != null) break
            }
            if (token == null) {
                _step.value = Step.Idle
                return@launch
            }
            PlexStore.saveAccountToken(token)
            chooseServer()
        }
    }

    /** Stops waiting for the browser sign-in, or closes a picker. */
    fun cancel() {
        job?.cancel()
        _step.value = Step.Idle
    }

    /** Lists the account's servers again: picks the only one, or asks which. */
    fun chooseServer() {
        job?.cancel()
        _step.value = Step.Working
        job = scope.launch {
            val token = PlexStore.accountToken() ?: run {
                _step.value = Step.Idle
                return@launch
            }
            val servers = runCatching { PlexApi.servers(token) }.getOrElse {
                _step.value = Step.Failed(it.message.orEmpty())
                return@launch
            }
            when (servers.size) {
                0 -> _step.value = Step.NoServers
                1 -> pickServerNow(servers.single())
                else -> _step.value = Step.PickServer(servers.sortedByDescending { it.owned })
            }
        }
    }

    fun pickServer(server: PlexServer) {
        job?.cancel()
        _step.value = Step.Working
        job = scope.launch { pickServerNow(server) }
    }

    private suspend fun pickServerNow(server: PlexServer) {
        val sections = runCatching { PlexApi.sections(server) }.getOrElse {
            _step.value = Step.Failed(it.message.orEmpty())
            return
        }
        if (server.id != PlexStore.pendingServer()?.first) {
            PlexLibrary.clear()
            PlexMatchScan.forgetList()
        }
        PlexStore.saveServer(server)
        when (sections.size) {
            0 -> _step.value = Step.NoMusic(server.name)
            1 -> pickLibrary(sections.single())
            else -> _step.value = Step.PickLibrary(server.name, sections)
        }
    }

    fun pickLibrary(section: PlexSection) {
        val before = PlexStore.choice.value
        PlexStore.saveSection(section)
        if (before?.sectionKey != section.key) PlexLibrary.clear()
        _step.value = Step.Done
        // The library is read now, so the Library page opens on it.
        scope.launch { runCatching { PlexLibrary.songs() } }
    }

    fun dismiss() {
        if (_step.value !is Step.Waiting && _step.value !is Step.Working) _step.value = Step.Idle
    }

    /** Signs out: the tokens, server, library copy and the no-match list go. Matches stay. */
    fun signOut() {
        job?.cancel()
        PlexMatchScan.stop()
        PlexStore.clear()
        PlexLibrary.clear()
        PlexMatchScan.forgetList()
        _step.value = Step.Idle
        val settings = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
        if (settings.librarySource.value == com.sudhanshu.musicpaglu.data.settings.LibrarySource.PLEX) {
            settings.setLibrarySource(com.sudhanshu.musicpaglu.data.settings.LibrarySource.ALL)
        }
    }
}
