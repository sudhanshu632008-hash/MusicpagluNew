package com.sudhanshu.musicpaglu.data

import android.content.Context
import android.content.SharedPreferences
import com.sudhanshu.musicpaglu.data.model.LibraryState

/**
 * Whether a release was saved, the last time its page said so, kept across
 * launches. A page opens with it, so its save button is there from the first
 * frame, a tick or a plus, rather than a bar standing in until the listing
 * comes back; the listing then states it afresh.
 */
object KnownReleaseLibrary {
    private const val FILE = "known_release_library"
    private const val MAX = 500

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    fun recall(browseId: String): LibraryState? = decode(prefs?.getString(browseId, null))

    fun remember(browseId: String, state: LibraryState?) {
        val store = prefs ?: return
        if (state == null || browseId.isBlank()) return
        val value = encode(state)
        if (store.getString(browseId, null) == value) return
        val edit = store.edit()
        // A few hundred at most: past that the oldest-looking go, any of them.
        if (store.all.size >= MAX) store.all.keys.take(MAX / 5).forEach(edit::remove)
        edit.putString(browseId, value).apply()
    }

    internal fun encode(state: LibraryState): String = (if (state.saved) "1" else "0") + state.playlistId

    internal fun decode(value: String?): LibraryState? {
        if (value.isNullOrEmpty() || value.length < 2) return null
        val saved = when (value[0]) {
            '1' -> true
            '0' -> false
            else -> return null
        }
        return LibraryState(playlistId = value.substring(1), saved = saved)
    }
}
