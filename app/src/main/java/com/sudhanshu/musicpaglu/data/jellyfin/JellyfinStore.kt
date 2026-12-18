package com.sudhanshu.musicpaglu.data.jellyfin

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Who Dial is signed in to Jellyfin as, on which server, and which of its
 * music libraries it reads. One account.
 *
 * All of it, the server's address included, lives in
 * [com.sudhanshu.musicpaglu.auth.AuthStore] (encrypted, out of every backup, the
 * Export and Cloud Sync): see [Backing]. The password is never kept. Nothing
 * here is ever logged.
 */
object JellyfinStore {
    /** Where the account is kept: AuthStore on the device, memory in tests. */
    interface Backing {
        var account: String?
        var deviceId: String?
    }

    @Serializable
    data class Account(
        /** The address in use: scheme, host, port, base path. */
        val base: String,
        val serverId: String,
        val serverName: String,
        val userId: String,
        val userName: String,
        /** Empty once the server turned it down (signed out on the server). */
        val token: String,
        /** The listener said yes to an address without https. */
        val plainHttpAllowed: Boolean = false,
        /** The music libraries read; empty for all of them. */
        val libraries: List<String> = emptyList(),
    ) {
        override fun toString(): String = "Account(serverId=$serverId, user=$userId, libraries=${libraries.size})"
    }

    /** What the screens show: signed in, to what. */
    data class Choice(val serverId: String, val serverName: String, val userName: String, val libraries: Set<String>)

    private var backing: Backing? = null

    @Volatile var account: Account? = null
        private set

    private val _signedIn = MutableStateFlow(false)

    /** Signed in, with a token the server still takes. */
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _choice = MutableStateFlow<Choice?>(null)

    /** The server and libraries read, or null when not signed in. */
    val choice: StateFlow<Choice?> = _choice.asStateFlow()

    private val _expired = MutableStateFlow(false)

    /** The server turned the token down mid-session: "Signed out. Sign in again." */
    val expired: StateFlow<Boolean> = _expired.asStateFlow()

    val serverId: String? get() = account?.takeIf { it.token.isNotBlank() }?.serverId

    /** A random id made once per install: how the server tells this phone's Dial apart. */
    val deviceId: String
        get() {
            val b = backing ?: return "dial-unset"
            b.deviceId?.takeIf { it.isNotBlank() }?.let { return it }
            val made = UUID.randomUUID().toString()
            b.deviceId = made
            return made
        }

    fun init(store: Backing) {
        backing = store
        account = store.account?.let { raw ->
            runCatching { JellyfinJson.json.decodeFromString(Account.serializer(), raw) }.getOrNull()
        }
        _expired.value = account?.token?.isBlank() == true
        publish()
    }

    fun save(next: Account) {
        account = next
        backing?.account = JellyfinJson.json.encodeToString(Account.serializer(), next)
        if (next.token.isNotBlank()) _expired.value = false
        publish()
    }

    fun setLibraries(ids: List<String>) {
        val current = account ?: return
        save(current.copy(libraries = ids.distinct()))
    }

    /**
     * The server said 401: the token is dropped, the address and the user
     * name stay so the sign-in is filled in. Nothing else is touched.
     */
    fun markExpired() {
        val current = account ?: return
        if (current.token.isBlank()) return
        JellyfinLog.w("The server turned the token down (401): signed out")
        save(current.copy(token = ""))
        _expired.value = true
    }

    /** Forgets the account entirely (Sign out). */
    fun clear() {
        account = null
        backing?.account = null
        _expired.value = false
        publish()
    }

    private fun publish() {
        val a = account?.takeIf { it.token.isNotBlank() }
        _signedIn.value = a != null
        _choice.value = a?.let { Choice(it.serverId, it.serverName, it.userName, it.libraries.toSet()) }
        JellyfinHttp.allowPlainHttp(account?.takeIf { it.plainHttpAllowed }?.base)
    }
}
