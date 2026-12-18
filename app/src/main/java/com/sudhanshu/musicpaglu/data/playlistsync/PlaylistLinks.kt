package com.sudhanshu.musicpaglu.data.playlistsync

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Which playlists are synced, and the changes still to be sent to their copies.
 *
 * The links are one key per playlist in a file of their own, which Cloud Sync
 * and backups carry. The changes waiting are this device's own: two devices
 * sending the same ones would do them twice.
 */
object PlaylistLinks {
    private const val FILE = "dial_playlist_links"
    private const val QUEUE_FILE = "dial_playlist_queue"
    private const val KEY_QUEUE = "changes"

    private val json = Json { ignoreUnknownKeys = true }
    private var prefs: SharedPreferences? = null
    private var queuePrefs: SharedPreferences? = null

    private val _links = MutableStateFlow<List<PlaylistLink>>(emptyList())
    val links: StateFlow<List<PlaylistLink>> = _links.asStateFlow()

    /** Held here, as the preferences only keep a weak reference: a sync or a restore writes behind our back. */
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reload() }

    fun init(context: Context) {
        val app = context.applicationContext
        prefs = app.getSharedPreferences(FILE, Context.MODE_PRIVATE).also {
            it.registerOnSharedPreferenceChangeListener(listener)
        }
        queuePrefs = app.getSharedPreferences(QUEUE_FILE, Context.MODE_PRIVATE)
        reload()
    }

    private fun reload() {
        _links.value = prefs?.all.orEmpty().values.mapNotNull { value ->
            runCatching { json.decodeFromString(PlaylistLink.serializer(), value as String) }.getOrNull()
        }.sortedBy { it.youTubeId }
    }

    @Synchronized
    fun update(transform: (List<PlaylistLink>) -> List<PlaylistLink>) {
        val before = _links.value
        val after = transform(before)
        _links.value = after.sortedBy { it.youTubeId }
        val store = prefs ?: return
        store.edit().apply {
            val kept = after.mapTo(HashSet()) { it.youTubeId }
            before.filterNot { it.youTubeId in kept }.forEach { remove(it.youTubeId) }
            after.filterNot { it in before }.forEach { putString(it.youTubeId, json.encodeToString(PlaylistLink.serializer(), it)) }
        }.apply()
    }

    @Synchronized
    fun queue(): List<PlaylistChange> = queuePrefs?.getString(KEY_QUEUE, null)?.let { saved ->
        runCatching { json.decodeFromString(ListSerializer(PlaylistChange.serializer()), saved) }.getOrNull()
    }.orEmpty()

    @Synchronized
    fun updateQueue(transform: (List<PlaylistChange>) -> List<PlaylistChange>) {
        val after = transform(queue())
        queuePrefs?.edit()?.putString(KEY_QUEUE, json.encodeToString(ListSerializer(PlaylistChange.serializer()), after))?.apply()
    }
}
