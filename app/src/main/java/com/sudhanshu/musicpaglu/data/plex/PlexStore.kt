package com.sudhanshu.musicpaglu.data.plex

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import com.sudhanshu.musicpaglu.auth.AuthStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.util.UUID

/**
 * Who Dial is signed in to Plex as, and which server and music library it
 * reads.
 *
 * The two tokens live in [AuthStore] (encrypted, out of every backup). The
 * rest — this install's client id, the server's name and addresses, the
 * library's key — is in a plain prefs file of its own, which the backup
 * export does not read. Nothing here is ever logged.
 */
object PlexStore {
    /** A server and a music library on it, chosen: the Plex library can be read. */
    data class Choice(
        val serverId: String,
        val serverName: String,
        val sectionKey: String,
        val sectionTitle: String,
    )

    @Serializable
    private data class StoredConnection(val uri: String, val protocol: String, val local: Boolean, val relay: Boolean)

    private const val PREFS = "plex"
    private const val KEY_CLIENT_ID = "client_id"
    private const val KEY_SERVER_ID = "server_id"
    private const val KEY_SERVER_NAME = "server_name"
    private const val KEY_CONNECTIONS = "connections"
    private const val KEY_SECTION_KEY = "section_key"
    private const val KEY_SECTION_TITLE = "section_title"

    private var prefs: SharedPreferences? = null
    private var auth: AuthStore? = null

    @Volatile private var accountToken: String? = null

    /** What calls to the chosen server carry. Read by the network layer only. */
    @Volatile var serverToken: String? = null
        private set

    @Volatile var connections: List<PlexConnection> = emptyList()
        private set

    private val _signedIn = MutableStateFlow(false)

    /** Signed in to a Plex account (a server may not be chosen yet). */
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _choice = MutableStateFlow<Choice?>(null)

    /** The server and library read, or null until both are chosen. */
    val choice: StateFlow<Choice?> = _choice.asStateFlow()

    val serverId: String? get() = _choice.value?.serverId

    /** A random id made once per install: how Plex tells this phone's Dial apart. */
    val clientId: String
        get() {
            val p = prefs ?: return "dial-unset"
            p.getString(KEY_CLIENT_ID, null)?.let { return it }
            val made = UUID.randomUUID().toString()
            p.edit().putString(KEY_CLIENT_ID, made).apply()
            return made
        }

    fun init(context: Context, authStore: AuthStore) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        auth = authStore
        accountToken = authStore.plexToken
        serverToken = authStore.plexServerToken
        connections = readConnections(p.getString(KEY_CONNECTIONS, null))
        _signedIn.value = !accountToken.isNullOrBlank()
        publishChoice()
        // A new network may reach the server by another address: the one in
        // use is tested again on the next call.
        runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            cm?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = PlexLink.invalidate()
                override fun onLost(network: Network) = PlexLink.invalidate()
            })
        }
    }

    fun accountToken(): String? = accountToken

    fun saveAccountToken(token: String) {
        accountToken = token
        auth?.plexToken = token
        _signedIn.value = true
    }

    /** [server] is the one read from now on; its library is chosen next. */
    fun saveServer(server: PlexServer) {
        serverToken = server.accessToken
        auth?.plexServerToken = server.accessToken
        connections = server.connections
        prefs?.edit()
            ?.putString(KEY_SERVER_ID, server.id)
            ?.putString(KEY_SERVER_NAME, server.name)
            ?.putString(KEY_CONNECTIONS, writeConnections(server.connections))
            ?.remove(KEY_SECTION_KEY)
            ?.remove(KEY_SECTION_TITLE)
            ?.apply()
        PlexLink.invalidate()
        publishChoice()
    }

    fun saveSection(section: PlexSection) {
        prefs?.edit()
            ?.putString(KEY_SECTION_KEY, section.key)
            ?.putString(KEY_SECTION_TITLE, section.title)
            ?.apply()
        publishChoice()
    }

    /** The chosen server's name and id while its library is being picked. */
    fun pendingServer(): Pair<String, String>? {
        val p = prefs ?: return null
        val id = p.getString(KEY_SERVER_ID, null) ?: return null
        return id to (p.getString(KEY_SERVER_NAME, null) ?: id)
    }

    /** Forgets the account, the server and the library. */
    fun clear() {
        accountToken = null
        serverToken = null
        connections = emptyList()
        auth?.plexToken = null
        auth?.plexServerToken = null
        prefs?.edit()
            ?.remove(KEY_SERVER_ID)
            ?.remove(KEY_SERVER_NAME)
            ?.remove(KEY_CONNECTIONS)
            ?.remove(KEY_SECTION_KEY)
            ?.remove(KEY_SECTION_TITLE)
            ?.apply()
        PlexLink.invalidate()
        _signedIn.value = false
        _choice.value = null
    }

    private fun publishChoice() {
        val p = prefs ?: return
        val server = p.getString(KEY_SERVER_ID, null)
        val section = p.getString(KEY_SECTION_KEY, null)
        _choice.value = if (_signedIn.value && server != null && section != null && !serverToken.isNullOrBlank()) {
            Choice(
                serverId = server,
                serverName = p.getString(KEY_SERVER_NAME, null) ?: server,
                sectionKey = section,
                sectionTitle = p.getString(KEY_SECTION_TITLE, null).orEmpty(),
            )
        } else {
            null
        }
    }

    private val connectionsSerializer = ListSerializer(StoredConnection.serializer())

    private fun writeConnections(list: List<PlexConnection>): String =
        PlexJson.json.encodeToString(
            connectionsSerializer,
            list.map { StoredConnection(it.uri, it.protocol, it.local, it.relay) },
        )

    private fun readConnections(raw: String?): List<PlexConnection> = runCatching {
        if (raw.isNullOrBlank()) return emptyList()
        PlexJson.json.decodeFromString(connectionsSerializer, raw)
            .map { PlexConnection(it.uri, it.protocol, it.local, it.relay) }
    }.getOrDefault(emptyList())
}
