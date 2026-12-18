package com.sudhanshu.musicpaglu.data.jellyfin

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
 * Signing in to Jellyfin, step by step: the server's address is tried
 * (https first), an address without https is said yes to once, then the
 * user name and password, or Quick Connect. Then which music libraries to
 * read (all, until the listener picks).
 *
 * Runs on its own scope, so a sign-in is not lost with the alert that
 * started it. The password is held only for the call that sends it.
 */
object JellyfinAuth {
    enum class Problem { BAD_ADDRESS, NO_SERVER, BAD_LOGIN, QUICK_CONNECT_OFF, NO_MUSIC, OTHER }

    sealed interface Step {
        data object Idle : Step

        /** Trying the address, or signing in. */
        data object Working : Step

        /** [base] has no https: the "not encrypted" warning, before anything is sent to it. */
        data class ConfirmPlain(val base: String) : Step

        /** Quick Connect: the listener types [code] on another signed-in device. */
        data class QuickConnect(val code: String) : Step

        /** Which music libraries to read; [chosen] empty means all. */
        data class PickLibraries(val views: List<JellyfinView>, val chosen: Set<String>) : Step

        data class Failed(val problem: Problem, val detail: String = "") : Step

        data object Done : Step
    }

    private const val QUICK_CONNECT_POLL_MS = 3_000L
    private const val QUICK_CONNECT_WAIT_MS = 5 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    /** What to do with the address once the listener says yes to plain http. */
    private var afterConfirm: (suspend (String) -> Unit)? = null

    private val _step = MutableStateFlow<Step>(Step.Idle)
    val step: StateFlow<Step> = _step.asStateFlow()

    /** Signs in with a user name and password at what the listener [typed] as the address. */
    fun signIn(typed: String, username: String, password: String) {
        start(typed) { base -> passwordSignIn(base, username.trim(), password) }
    }

    /** Signs in with Quick Connect at what the listener [typed] as the address. */
    fun quickConnect(typed: String) {
        start(typed) { base -> quickConnectSignIn(base) }
    }

    /** The listener said yes to the address without https. */
    fun confirmPlain() {
        val step = _step.value as? Step.ConfirmPlain ?: return
        val next = afterConfirm ?: return
        afterConfirm = null
        JellyfinLog.i("Plain http allowed for the server the listener typed")
        JellyfinHttp.allowPlainHttp(step.base)
        _step.value = Step.Working
        job = scope.launch { runStep { reach(step.base); next(step.base) } }
    }

    /** Stops a sign-in, or closes a question. */
    fun cancel() {
        job?.cancel()
        afterConfirm = null
        // Back to what the saved account allows, if anything.
        JellyfinHttp.allowPlainHttp(JellyfinStore.account?.takeIf { it.plainHttpAllowed }?.base)
        _step.value = Step.Idle
    }

    fun dismiss() {
        if (_step.value !is Step.Working && _step.value !is Step.QuickConnect) _step.value = Step.Idle
    }

    private fun start(typed: String, then: suspend (String) -> Unit) {
        job?.cancel()
        afterConfirm = null
        val candidates = JellyfinConfig.candidates(typed)
        if (candidates.isEmpty()) {
            _step.value = Step.Failed(Problem.BAD_ADDRESS)
            return
        }
        _step.value = Step.Working
        job = scope.launch {
            runStep {
                // https first; plain http only after the listener says yes.
                for (base in candidates.filterNot(JellyfinConfig::isPlainHttp)) {
                    if (runCatching { JellyfinApi.publicInfo(base) }.isSuccess) {
                        then(base)
                        return@runStep
                    }
                }
                val plain = candidates.firstOrNull(JellyfinConfig::isPlainHttp)
                if (plain == null) {
                    _step.value = Step.Failed(Problem.NO_SERVER)
                    return@runStep
                }
                if (JellyfinHttp.plainHttpAllowedFor(plain)) {
                    reach(plain)
                    then(plain)
                } else {
                    afterConfirm = then
                    _step.value = Step.ConfirmPlain(plain)
                }
            }
        }
    }

    /** Throws when nothing that speaks Jellyfin answers at [base]. */
    private fun reach(base: String) {
        runCatching { JellyfinApi.publicInfo(base) }.getOrElse { throw NoServer(it) }
    }

    private class NoServer(cause: Throwable) : Exception(cause)

    private suspend fun passwordSignIn(base: String, username: String, password: String) {
        val result = try {
            JellyfinApi.authenticate(base, username, password)
        } catch (e: JellyfinHttpException) {
            _step.value = Step.Failed(if (e.code == 401 || e.code == 400) Problem.BAD_LOGIN else Problem.OTHER, e.message.orEmpty())
            return
        }
        finish(base, result)
    }

    private suspend fun quickConnectSignIn(base: String) {
        if (!JellyfinApi.quickConnectEnabled(base)) {
            _step.value = Step.Failed(Problem.QUICK_CONNECT_OFF)
            return
        }
        val request = JellyfinApi.quickConnectStart(base)
        _step.value = Step.QuickConnect(request.code)
        val until = System.currentTimeMillis() + QUICK_CONNECT_WAIT_MS
        while (System.currentTimeMillis() < until) {
            delay(QUICK_CONNECT_POLL_MS)
            if (runCatching { JellyfinApi.quickConnectDone(base, request.secret) }.getOrDefault(false)) {
                _step.value = Step.Working
                finish(base, JellyfinApi.authenticateQuickConnect(base, request.secret))
                return
            }
        }
        _step.value = Step.Idle
    }

    private fun finish(base: String, result: JellyfinAuthResult) {
        val info = runCatching { JellyfinApi.publicInfo(base) }.getOrNull()
        val serverId = result.serverId?.takeIf { it.isNotBlank() } ?: info?.id ?: base
        val before = JellyfinStore.account
        val sameLibrary = before?.serverId == serverId && before.userId == result.userId
        JellyfinStore.save(
            JellyfinStore.Account(
                base = base,
                serverId = serverId,
                serverName = info?.name ?: "Jellyfin",
                userId = result.userId,
                userName = result.userName,
                token = result.token,
                plainHttpAllowed = JellyfinConfig.isPlainHttp(base),
                libraries = if (sameLibrary) before?.libraries.orEmpty() else emptyList(),
            ),
        )
        if (!sameLibrary) {
            JellyfinLibrary.clear()
            JellyfinMatchScan.forgetList()
        }
        JellyfinLog.i("Signed in (server ${info?.version ?: "version unknown"})")
        _step.value = Step.Done
        // The library is read now, so the Library page opens on it.
        scope.launch {
            runCatching { JellyfinLibrary.songs() }
                .onFailure { JellyfinLog.w("First library read failed: ${it.javaClass.simpleName}") }
        }
    }

    /** Lists the user's music libraries to pick from. */
    fun chooseLibraries() {
        job?.cancel()
        _step.value = Step.Working
        job = scope.launch {
            runStep {
                val views = JellyfinApi.musicViews()
                _step.value = if (views.isEmpty()) {
                    Step.Failed(Problem.NO_MUSIC)
                } else {
                    Step.PickLibraries(views, JellyfinStore.account?.libraries.orEmpty().toSet())
                }
            }
        }
    }

    /** Keeps [chosen] (all of them, or none, both mean every library). */
    fun pickLibraries(views: List<JellyfinView>, chosen: Set<String>) {
        val ids = views.map { it.id }.filter { it in chosen }
        val keep = if (ids.size == views.size) emptyList() else ids
        val before = JellyfinStore.account?.libraries.orEmpty()
        JellyfinStore.setLibraries(keep)
        _step.value = Step.Idle
        if (before.sorted() != keep.sorted()) {
            JellyfinLibrary.clear()
            scope.launch { runCatching { JellyfinLibrary.songs() } }
        }
    }

    /** Signs out: the session on the server, the account, the library copy and the no-match list go. Matches stay. */
    fun signOut() {
        job?.cancel()
        afterConfirm = null
        JellyfinMatchScan.stop()
        val account = JellyfinStore.account
        JellyfinStore.clear()
        // The plain http permit goes with the account, after the sign-out call has reached the server.
        if (account != null) {
            if (account.plainHttpAllowed) JellyfinHttp.allowPlainHttp(account.base)
            scope.launch {
                JellyfinApi.logout(account)
                JellyfinHttp.allowPlainHttp(JellyfinStore.account?.takeIf { it.plainHttpAllowed }?.base)
            }
        }
        JellyfinLibrary.clear()
        JellyfinMatchScan.forgetList()
        _step.value = Step.Idle
        val settings = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
        if (settings.librarySource.value == com.sudhanshu.musicpaglu.data.settings.LibrarySource.JELLYFIN) {
            settings.setLibrarySource(com.sudhanshu.musicpaglu.data.settings.LibrarySource.ALL)
        }
    }

    private suspend fun runStep(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: NoServer) {
            JellyfinLog.w("No Jellyfin server answered at the address typed")
            _step.value = Step.Failed(Problem.NO_SERVER)
        } catch (e: Exception) {
            JellyfinLog.w("Sign-in step failed: ${e.javaClass.simpleName}")
            _step.value = Step.Failed(Problem.OTHER, e.message.orEmpty())
        }
    }
}
