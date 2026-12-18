package com.sudhanshu.musicpaglu

import android.content.SharedPreferences
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.sync.SyncPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/** Each Library page has its own Small/Large value; a page with none starts from the old shared one. */
class LibraryGridSizePerPageTest {
    private val songs = "custom_library_grid_columns_songs"
    private val artists = "custom_library_grid_columns_artists"
    private val albums = "custom_library_grid_columns_albums"
    private val shared = "custom_library_grid_columns"

    private fun read(vararg saved: Pair<String, Int>) = saved.toMap().let { map ->
        CustomizationSettings.readLibraryGridColumns { map[it] }
    }

    @Test
    fun `nothing saved gives Large on every page`() {
        assertEquals(listOf(2, 2, 2), read())
    }

    @Test
    fun `a page with no value of its own takes the old shared value`() {
        assertEquals(listOf(3, 3, 3), read(shared to 3))
        assertEquals(listOf(2, 2, 2), read(shared to 2))
    }

    @Test
    fun `a value of its own wins over the shared one, for that page only`() {
        assertEquals(listOf(2, 3, 3), read(shared to 3, songs to 2))
        assertEquals(listOf(3, 2, 3), read(shared to 3, artists to 2))
        assertEquals(listOf(2, 3, 2), read(artists to 3))
        assertEquals(listOf(3, 2, 3), read(songs to 3, artists to 2, albums to 3, shared to 2))
    }

    @Test
    fun `a value out of range is kept in range`() {
        assertEquals(listOf(3, 2, 3), read(songs to 9, artists to 0, albums to 3))
    }

    @Test
    fun `the keys are one for each page and are device only`() {
        assertEquals(listOf(songs, artists, albums), CustomizationSettings.LIBRARY_GRID_COLUMNS_KEYS)
        assertEquals(CustomizationSettings.LIBRARY_GRID_PAGES, CustomizationSettings.LIBRARY_GRID_COLUMNS_KEYS.size)
        (CustomizationSettings.LIBRARY_GRID_COLUMNS_KEYS + shared + "custom_playlists_grid_columns").forEach {
            assertTrue("$it is not device only", it in SyncPolicy.DEVICE_ONLY)
        }
    }

    @Test
    fun `a change on one page is saved under its own key and leaves the others`() {
        val saved = mutableMapOf<String, Any?>(shared to 3, "custom_playlists_grid_columns" to 3)
        CustomizationSettings.init(prefs(saved))
        assertEquals(listOf(3, 3, 3), CustomizationSettings.libraryTabGridColumns.value)

        CustomizationSettings.setLibraryTabGridColumns(1, 2)
        assertEquals(listOf(3, 2, 3), CustomizationSettings.libraryTabGridColumns.value)
        assertEquals(2, saved[artists])
        assertFalse(saved.containsKey(songs))
        assertFalse(saved.containsKey(albums))
        // What the earlier versions saved is not touched, and the Playlists page is its own.
        assertEquals(3, saved[shared])
        assertEquals(3, saved["custom_playlists_grid_columns"])
        assertEquals(3, CustomizationSettings.playlistsGridColumns.value)

        // The next launch reads it back the same way.
        CustomizationSettings.init(prefs(saved))
        assertEquals(listOf(3, 2, 3), CustomizationSettings.libraryTabGridColumns.value)
    }

    @Test
    fun `the Playlists page keeps its own value when a Library page changes`() {
        val saved = mutableMapOf<String, Any?>()
        CustomizationSettings.init(prefs(saved))
        assertEquals(3, CustomizationSettings.playlistsGridColumns.value)
        CustomizationSettings.setLibraryTabGridColumns(0, 3)
        assertEquals(3, CustomizationSettings.playlistsGridColumns.value)
        CustomizationSettings.setPlaylistsGridColumns(2)
        // Each is its own: the Playlists change did not move the Library page.
        assertEquals(listOf(3, 2, 2), CustomizationSettings.libraryTabGridColumns.value)
        assertEquals(2, CustomizationSettings.playlistsGridColumns.value)
        assertEquals(2, saved["custom_playlists_grid_columns"])
    }

    @Test
    fun `a page that does not exist is ignored`() {
        val saved = mutableMapOf<String, Any?>()
        CustomizationSettings.init(prefs(saved))
        CustomizationSettings.setLibraryTabGridColumns(3, 3)
        CustomizationSettings.setLibraryTabGridColumns(-1, 3)
        assertEquals(listOf(2, 2, 2), CustomizationSettings.libraryTabGridColumns.value)
        assertTrue(CustomizationSettings.LIBRARY_GRID_COLUMNS_KEYS.none { saved.containsKey(it) })
    }

    @After
    fun reset() {
        CustomizationSettings.init(prefs(mutableMapOf()))
    }

    /** Preferences kept in [data]; every write lands there at once. */
    private fun prefs(data: MutableMap<String, Any?>): SharedPreferences {
        val editor = Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(SharedPreferences.Editor::class.java),
        ) { proxy, method, args ->
            when (method.name) {
                "putInt", "putString", "putBoolean", "putLong", "putFloat", "putStringSet" -> {
                    data[args[0] as String] = args[1]
                    proxy
                }
                "remove" -> { data.remove(args[0] as String); proxy }
                "clear" -> { data.clear(); proxy }
                "commit" -> true
                else -> null
            }
        } as SharedPreferences.Editor
        return Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(SharedPreferences::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getInt" -> (data[args[0]] as? Number)?.toInt() ?: args[1]
                "getLong" -> (data[args[0]] as? Number)?.toLong() ?: args[1]
                "getFloat" -> (data[args[0]] as? Number)?.toFloat() ?: args[1]
                "getBoolean" -> data[args[0]] as? Boolean ?: args[1]
                "getString" -> data[args[0]] as? String ?: args[1]
                "getStringSet" -> data[args[0]] ?: args[1]
                "contains" -> data.containsKey(args[0])
                "getAll" -> HashMap(data)
                "edit" -> editor
                else -> null
            }
        } as SharedPreferences
    }
}
