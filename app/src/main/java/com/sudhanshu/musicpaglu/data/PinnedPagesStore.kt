package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.DetailPage
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.UiState
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The songs of the playlists the listener pinned, kept on the device, so a pin
 * opens full at once — after a restart, and with no network. What is read from
 * here is shown while the playlist is read again behind it.
 *
 * One file a playlist and listener, in the cache folder. Reading, writing and
 * deleting belong on [AccountCaches.disk].
 */
object PinnedPagesStore {
    const val MAX_SONGS = 1000

    private const val VERSION = 1
    private const val KIND = "pinned_page"

    /** [partial]: the playlist goes on past the songs held. */
    data class Kept(val listener: String?, val page: DetailPage, val savedAtMs: Long, val partial: Boolean)

    private val kept = ConcurrentHashMap<String, Kept>()

    /** Whether [browseId] is a page that is kept when pinned: a YouTube Music playlist. */
    fun keeps(browseId: String): Boolean =
        (browseId.startsWith("VL") && !browseId.startsWith("VLOLAK")) || browseId.startsWith("PL") || browseId == "LM"

    /** What is held in memory for [listener]'s [browseId]; see [load]. */
    fun get(browseId: String, listener: String?): Kept? = kept[browseId]?.takeIf { it.listener == listener }

    private fun hashOf(text: String): UInt = text.hashCode().toUInt()

    private fun prefix(listener: String?) = "pinned_page_${hashOf(listener ?: "guest")}_"

    private fun file(dir: File, listener: String?, browseId: String) =
        File(dir, "${prefix(listener)}${hashOf(browseId)}.json.gz")

    /** Brings [pinned]'s files into memory, and deletes the files of what is no longer pinned. */
    fun load(dir: File, listener: String?, pinned: Set<String>) {
        val wanted = pinned.associateBy { file(dir, listener, it).name }
        dir.listFiles()
            ?.filter { it.name.startsWith(prefix(listener)) && it.name !in wanted }
            ?.forEach { it.delete() }
        kept.entries.removeAll { it.value.listener != listener || it.key !in pinned }
        wanted.forEach { (name, browseId) ->
            if (kept[browseId] != null) return@forEach
            readGzipJson(File(dir, name), VERSION, KIND) { decode(it, listener) }
                ?.takeIf { it.page.browseId == browseId }
                ?.let { kept[browseId] = it }
        }
    }

    /** Whether what is held already says what [page] does. */
    fun holds(listener: String?, page: DetailPage): Boolean {
        val held = get(page.browseId, listener) ?: return false
        val songs = (page.songs as? UiState.Success)?.data ?: return false
        return held.page.title == page.title && held.page.subtitle == page.subtitle &&
            held.page.thumbnailUrl == page.thumbnailUrl && held.page.songs == UiState.Success(songs.take(MAX_SONGS))
    }

    fun save(dir: File, listener: String?, page: DetailPage, now: Long = System.currentTimeMillis()) {
        val songs = (page.songs as? UiState.Success)?.data?.takeIf { it.isNotEmpty() } ?: return
        val held = Kept(
            listener = listener,
            page = DetailPage(
                browseId = page.browseId,
                title = page.title,
                subtitle = page.subtitle,
                thumbnailUrl = page.thumbnailUrl,
                songs = UiState.Success(songs.take(MAX_SONGS)),
                type = page.type,
            ),
            savedAtMs = now,
            partial = page.continuation != null || songs.size > MAX_SONGS,
        )
        kept[page.browseId] = held
        writeGzipJson(file(dir, listener, page.browseId), encode(held))
    }

    /** Deletes everything kept for [listener]. */
    fun clear(dir: File, listener: String?) {
        dir.listFiles()?.filter { it.name.startsWith(prefix(listener)) }?.forEach { it.delete() }
        kept.entries.removeAll { it.value.listener == listener }
    }

    /** Empties the memory, leaving the files: what a restart does. */
    internal fun forgetMemory() = kept.clear()

    private fun encode(held: Kept): JsonObject = buildJsonObject {
        val page = held.page
        put("v", VERSION)
        put("kind", KIND)
        put("id", page.browseId)
        put("title", page.title)
        put("subtitle", page.subtitle)
        page.thumbnailUrl?.let { put("thumb", it) }
        put("type", page.type.name)
        put("at", held.savedAtMs)
        put("partial", held.partial)
        val songs: List<Song> = (page.songs as UiState.Success).data
        put("songs", buildJsonArray { songs.forEach { add(LibraryDiskCache.songJson(it)) } })
    }

    private fun decode(o: JsonObject, listener: String?): Kept {
        fun text(key: String) = o[key]?.jsonPrimitive?.contentOrNull
        val songs = o.getValue("songs").jsonArray.map { LibraryDiskCache.songFrom(it.jsonObject) }
        require(songs.isNotEmpty())
        return Kept(
            listener = listener,
            page = DetailPage(
                browseId = text("id")!!,
                title = text("title").orEmpty(),
                subtitle = text("subtitle").orEmpty(),
                thumbnailUrl = text("thumb"),
                songs = UiState.Success(songs),
                type = BrowseType.entries.firstOrNull { it.name == text("type") } ?: BrowseType.PLAYLIST,
            ),
            savedAtMs = o.getValue("at").jsonPrimitive.long,
            partial = o["partial"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
    }
}
