package com.sudhanshu.musicpaglu.data

import android.content.Context
import com.sudhanshu.musicpaglu.data.mixes.MixesDeal
import com.sudhanshu.musicpaglu.data.model.ArtistRef
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.LibraryPage
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.ShelfLayout
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.data.spotify.SpotifyPlaylist
import com.sudhanshu.musicpaglu.ui.screens.LibrarySuggestion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * The account's library as the last read saw it, kept on disk so the next
 * launch shows it at once while a fresh read runs behind it (see
 * [LibraryMerge] for how the two meet).
 *
 * Three files for each listener, all gzip-compressed JSON in the app's cache
 * folder: the Library page (saved playlists, albums, artists, subscriptions,
 * podcasts, and the first page of liked and added songs), the whole list of
 * the library's songs, which the Songs, Artists and Albums pages are built
 * from, and the ids of every liked song, for the like mark on a row (the
 * Library page holds only the first page of those), with one small file that
 * says when the long lists were last read in full (see [LibraryFreshness]). Beside them, one file for
 * each library source holds the six cards at the head of the Library page, so
 * a cold start shows them at once. And one file holds the Spotify account's
 * playlists, for the Playlists page's Spotify view (see [SpotifyPlaylistsStore]
 * in `data.spotify`), and one for each listener holds Home's Mixes Dial (see
 * [com.sudhanshu.musicpaglu.data.mixes.MixesDialStore]). The cache folder is the device's own: Android does not back it up or
 * move it to another phone, and Cloud Sync only reads settings, so neither
 * carries a copy anywhere. It is also the folder the system empties first when
 * storage runs low, which costs one slower launch.
 *
 * A file that is old (another [VERSION]), cut short or not JSON gives
 * nothing, and is deleted; a failed write leaves the last good file as it was.
 * Reading and writing both belong on a background thread.
 */
object LibraryDiskCache {
    /** Changes when the format does: a file of another version is ignored. */
    const val VERSION = 1

    private fun hashOf(listener: String?): UInt = (listener ?: "guest").hashCode().toUInt()

    internal fun pageFile(dir: File, listener: String?): File =
        File(dir, "library_page_${hashOf(listener)}.json.gz")

    internal fun songsFile(dir: File, listener: String?): File =
        File(dir, "library_songs_${hashOf(listener)}.json.gz")

    fun readPage(context: Context, listener: String?): LibraryPage? = readPage(context.cacheDir, listener)

    fun writePage(context: Context, listener: String?, page: LibraryPage) =
        writePage(context.cacheDir, listener, page)

    internal fun likedFile(dir: File, listener: String?): File =
        File(dir, "library_liked_${hashOf(listener)}.json.gz")

    fun readSongs(context: Context, listener: String?): List<Song>? = readSongs(context.cacheDir, listener)

    /** The ids of the songs the account likes, as the last full read left them; null when none is held. */
    fun readLiked(context: Context, listener: String?): Set<String>? = readLiked(context.cacheDir, listener)

    fun writeLiked(context: Context, listener: String?, ids: Set<String>) =
        writeLiked(context.cacheDir, listener, ids)

    fun writeSongs(context: Context, listener: String?, songs: List<Song>) =
        writeSongs(context.cacheDir, listener, songs)

    internal fun metaFile(dir: File, listener: String?): File =
        File(dir, "library_meta_${hashOf(listener)}.json.gz")

    fun readMeta(context: Context, listener: String?): LibraryMeta? = readMeta(context.cacheDir, listener)

    /** Changes what is kept about the full reads; call it on the caches' one thread ([AccountCaches.disk]). */
    fun updateMeta(context: Context, listener: String?, change: (LibraryMeta) -> LibraryMeta) =
        writeMeta(context.cacheDir, listener, change(readMeta(context.cacheDir, listener) ?: LibraryMeta()))

    internal fun readMeta(dir: File, listener: String?): LibraryMeta? =
        readFile(metaFile(dir, listener), ::decodeMeta)

    internal fun writeMeta(dir: File, listener: String?, meta: LibraryMeta) =
        writeFile(metaFile(dir, listener)) { encodeMeta(meta) }

    internal fun topFile(dir: File, listener: String?, source: LibrarySource): File =
        File(dir, "library_top_${source.name.lowercase(Locale.ROOT)}_${hashOf(listener)}.json.gz")

    /** The Library page's top cards for [source], as the last deal left them; null when none are held. */
    fun readTop(context: Context, listener: String?, source: LibrarySource): List<LibrarySuggestion>? =
        readTop(context.cacheDir, listener, source)

    fun writeTop(context: Context, listener: String?, source: LibrarySource, cards: List<LibrarySuggestion>) =
        writeTop(context.cacheDir, listener, source, cards)

    internal fun readTop(dir: File, listener: String?, source: LibrarySource): List<LibrarySuggestion>? =
        readFile(topFile(dir, listener, source), ::decodeTop)

    internal fun writeTop(dir: File, listener: String?, source: LibrarySource, cards: List<LibrarySuggestion>) =
        writeFile(topFile(dir, listener, source)) { encodeTop(cards) }

    internal fun mixesFile(dir: File, listener: String?): File =
        File(dir, "mixes_dial_${hashOf(listener)}.json.gz")

    internal fun readMixes(dir: File, listener: String?): MixesDeal? =
        readFile(mixesFile(dir, listener), ::decodeMixes)

    internal fun writeMixes(dir: File, listener: String?, deal: MixesDeal) =
        writeFile(mixesFile(dir, listener)) { encodeMixes(deal) }

    private const val SPOTIFY_FILE_PREFIX = "spotify_playlists_"

    /** [account] is the Spotify session cookie; only a hash of it is in the name. */
    internal fun spotifyFile(dir: File, account: String): File =
        File(dir, "$SPOTIFY_FILE_PREFIX${hashOf(account)}.json.gz")

    internal fun readSpotify(dir: File, account: String): List<SpotifyPlaylist>? =
        readFile(spotifyFile(dir, account), ::decodeSpotify)

    internal fun writeSpotify(dir: File, account: String, playlists: List<SpotifyPlaylist>) =
        writeFile(spotifyFile(dir, account)) { encodeSpotify(playlists) }

    /** Deletes every Spotify list but [account]'s: all of them when it is null, at sign-out. */
    internal fun keepOnlySpotify(dir: File, account: String?) {
        val kept = account?.let { spotifyFile(dir, it).name }
        dir.listFiles().orEmpty()
            .filter { it.name.startsWith(SPOTIFY_FILE_PREFIX) && it.name != kept }
            .forEach { runCatching { it.delete() } }
    }

    /** Forgets what is held for [listener]: when the account signs out. */
    fun clear(context: Context, listener: String?) = clear(context.cacheDir, listener)

    internal fun readPage(dir: File, listener: String?): LibraryPage? =
        readFile(pageFile(dir, listener), ::decodePage)

    internal fun writePage(dir: File, listener: String?, page: LibraryPage) =
        writeFile(pageFile(dir, listener)) { encodePage(page) }

    internal fun readSongs(dir: File, listener: String?): List<Song>? =
        readFile(songsFile(dir, listener), ::decodeSongs)

    internal fun writeSongs(dir: File, listener: String?, songs: List<Song>) =
        writeFile(songsFile(dir, listener)) { encodeSongs(songs) }

    internal fun readLiked(dir: File, listener: String?): Set<String>? =
        readFile(likedFile(dir, listener), ::decodeLiked)

    internal fun writeLiked(dir: File, listener: String?, ids: Set<String>) =
        writeFile(likedFile(dir, listener)) { encodeLiked(ids) }

    internal fun clear(dir: File, listener: String?) {
        runCatching { likedFile(dir, listener).delete() }
        runCatching { pageFile(dir, listener).delete() }
        runCatching { songsFile(dir, listener).delete() }
        runCatching { metaFile(dir, listener).delete() }
        LibrarySource.entries.forEach { source -> runCatching { topFile(dir, listener, source).delete() } }
    }

    private fun <T> readFile(file: File, decode: (ByteArray) -> T?): T? {
        if (!file.exists()) return null
        val value = runCatching { decode(file.readBytes()) }.getOrNull()
        // A file that cannot be used is not left to be tried again at every launch.
        if (value == null) runCatching { file.delete() }
        return value
    }

    private fun writeFile(target: File, encode: () -> ByteArray) {
        runCatching {
            val bytes = encode()
            val temp = File(target.parentFile, target.name + ".tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(target)) {
                target.delete()
                if (!temp.renameTo(target)) temp.delete()
            }
        }
    }

    // ---- Format ----------------------------------------------------------

    internal fun encodePage(page: LibraryPage): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "page")
            put("liked", songsJson(page.likedSongs))
            put("songs", songsJson(page.librarySongs))
            put("shelves", buildJsonArray { page.shelves.forEach { add(shelfJson(it)) } })
        },
    )

    /** The page in [bytes]; null when it is not one this version wrote, or is damaged, or empty. */
    internal fun decodePage(bytes: ByteArray): LibraryPage? {
        val root = parse(bytes, "page") ?: return null
        val page = LibraryPage(
            likedSongs = songsFrom(root["liked"]),
            librarySongs = songsFrom(root["songs"]),
            shelves = root["shelves"]?.jsonArray.orEmpty().map { shelfFrom(it.jsonObject) },
        )
        return page.takeUnless { it.isEmpty }
    }

    internal fun encodeSongs(songs: List<Song>): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "songs")
            put("songs", songsJson(songs))
        },
    )

    internal fun decodeSongs(bytes: ByteArray): List<Song>? {
        val root = parse(bytes, "songs") ?: return null
        return songsFrom(root["songs"]).takeUnless { it.isEmpty() }
    }

    internal fun encodeLiked(ids: Set<String>): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "liked")
            put("ids", buildJsonArray { ids.sorted().forEach { add(JsonPrimitive(it)) } })
        },
    )

    /** The ids in [bytes]; null when it is not a file this version wrote, or is damaged. An empty set is a real answer: nothing liked. */
    internal fun decodeLiked(bytes: ByteArray): Set<String>? {
        val root = parse(bytes, "liked") ?: return null
        return root["ids"]!!.jsonArray.mapTo(LinkedHashSet()) { it.jsonPrimitive.content.also { id -> require(id.isNotEmpty()) } }
    }

    internal fun encodeMeta(meta: LibraryMeta): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "meta")
            put("likedHead", idsJson(meta.likedHead))
            put("likedAt", meta.likedFullAtMs)
            put("songsHead", idsJson(meta.songsHead))
            put("songsAt", meta.songsFullAtMs)
            put("wholeHead", idsJson(meta.wholeHead))
            put("wholeAt", meta.wholeFullAtMs)
        },
    )

    /** What [bytes] says of the full reads; null when it is not a file this version wrote, or is damaged. */
    internal fun decodeMeta(bytes: ByteArray): LibraryMeta? {
        val root = parse(bytes, "meta") ?: return null
        return LibraryMeta(
            likedHead = idsFrom(root["likedHead"]),
            likedFullAtMs = root["likedAt"]?.jsonPrimitive?.longOrNull ?: 0,
            songsHead = idsFrom(root["songsHead"]),
            songsFullAtMs = root["songsAt"]?.jsonPrimitive?.longOrNull ?: 0,
            wholeHead = idsFrom(root["wholeHead"]),
            wholeFullAtMs = root["wholeAt"]?.jsonPrimitive?.longOrNull ?: 0,
        )
    }

    internal fun encodeMixes(deal: MixesDeal): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "mixes")
            put("at", deal.dealtAtMs)
            put("sleep", deal.sleepTime)
            put("spotify", deal.spotify)
            put("tiles", buildJsonArray { deal.tiles.forEach { add(itemJson(it)) } })
            put("named", idsJson(deal.named.sorted()))
        },
    )

    /** The Mixes Dial's deal in [bytes]; null when it is not a file this version wrote, or is damaged, or empty. */
    internal fun decodeMixes(bytes: ByteArray): MixesDeal? {
        val root = parse(bytes, "mixes") ?: return null
        val tiles = root["tiles"]!!.jsonArray.map { itemFrom(it.jsonObject) }
        if (tiles.isEmpty()) return null
        return MixesDeal(
            dealtAtMs = root["at"]!!.jsonPrimitive.longOrNull ?: return null,
            sleepTime = root.bool("sleep") ?: false,
            spotify = root.bool("spotify") ?: false,
            tiles = tiles,
            named = idsFrom(root["named"]).toSet(),
        )
    }

    private fun idsJson(ids: List<String>): JsonArray = buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } }

    private fun idsFrom(element: JsonElement?): List<String> =
        element?.jsonArray.orEmpty().map { it.jsonPrimitive.content }

    internal fun encodeTop(cards: List<LibrarySuggestion>): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "top")
            put("cards", buildJsonArray { cards.forEach { add(cardJson(it)) } })
        },
    )

    /** The cards in [bytes]; null when it is not a file this version wrote, or is damaged, or empty. */
    internal fun decodeTop(bytes: ByteArray): List<LibrarySuggestion>? {
        val root = parse(bytes, "top") ?: return null
        return root["cards"]!!.jsonArray.map { cardFrom(it.jsonObject) }.takeUnless { it.isEmpty() }
    }

    internal fun encodeSpotify(playlists: List<SpotifyPlaylist>): ByteArray = gzip(
        buildJsonObject {
            put("v", VERSION)
            put("kind", "spotify")
            put(
                "playlists",
                buildJsonArray {
                    playlists.forEach { playlist ->
                        add(
                            buildJsonObject {
                                put("id", playlist.id)
                                put("n", playlist.name)
                                playlist.owner?.let { put("o", it) }
                                playlist.imageUrl?.let { put("i", it) }
                            },
                        )
                    }
                },
            )
        },
    )

    /** The playlists in [bytes]; null when it is not a file this version wrote, or is damaged, or empty. */
    internal fun decodeSpotify(bytes: ByteArray): List<SpotifyPlaylist>? {
        val root = parse(bytes, "spotify") ?: return null
        return root["playlists"]!!.jsonArray.map {
            val o = it.jsonObject
            SpotifyPlaylist(
                id = o.str("id")?.takeIf { id -> id.isNotEmpty() } ?: error("playlist without id"),
                name = o.str("n").orEmpty(),
                owner = o.str("o"),
                imageUrl = o.str("i"),
            )
        }.takeUnless { it.isEmpty() }
    }

    private fun cardJson(card: LibrarySuggestion): JsonObject = buildJsonObject {
        put("item", itemJson(card.item))
        if (card.round) put("r", true)
        if (card.radio) put("ra", true)
        card.seed?.let { put("seed", songJson(it)) }
        card.songs?.let { put("songs", songsJson(it)) }
        card.groupType?.let { put("g", it.name) }
    }

    private fun cardFrom(o: JsonObject): LibrarySuggestion = LibrarySuggestion(
        item = itemFrom(o["item"]!!.jsonObject),
        round = o.bool("r") ?: false,
        radio = o.bool("ra") ?: false,
        seed = o["seed"]?.let { songFrom(it.jsonObject) },
        songs = o["songs"]?.let { songsFrom(it) },
        groupType = o.str("g")?.let { name -> BrowseType.entries.firstOrNull { it.name == name } },
    )

    private fun gzip(root: JsonObject): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
        return out.toByteArray()
    }

    private fun parse(bytes: ByteArray, kind: String): JsonObject? {
        val text = GZIPInputStream(bytes.inputStream()).use { it.readBytes() }.toString(Charsets.UTF_8)
        val root = Json.parseToJsonElement(text).jsonObject
        if (root["v"]?.jsonPrimitive?.intOrNull != VERSION) return null
        if (root["kind"]?.jsonPrimitive?.contentOrNull != kind) return null
        return root
    }

    private fun songsJson(songs: List<Song>): JsonArray = buildJsonArray { songs.forEach { add(songJson(it)) } }

    private fun songsFrom(element: JsonElement?): List<Song> =
        element?.jsonArray.orEmpty().map { songFrom(it.jsonObject) }

    internal fun songJson(song: Song): JsonObject = buildJsonObject {
        put("v", song.videoId)
        put("t", song.title)
        put("a", song.artist)
        song.thumbnailUrl?.let { put("i", it) }
        song.durationText?.let { put("d", it) }
        song.artistId?.let { put("ai", it) }
        if (song.artists.isNotEmpty()) {
            put(
                "ar",
                buildJsonArray {
                    song.artists.forEach { ref ->
                        add(
                            buildJsonObject {
                                put("n", ref.name)
                                ref.browseId?.let { put("b", it) }
                            },
                        )
                    }
                },
            )
        }
        song.albumId?.let { put("al", it) }
        song.albumName?.let { put("an", it) }
        if (song.isVideo) put("vi", true)
        if (song.isVideoOrigin != song.isVideo) put("vo", song.isVideoOrigin)
        song.isExplicit?.let { put("x", it) }
        song.trackNumber?.let { put("tn", it) }
        // The song's place in a playlist, which taking it out is asked by.
        song.setVideoId?.let { put("sv", it) }
        // A file on this device: only the top cards hold such songs.
        song.localUri?.let { put("lu", it) }
        song.localPath?.let { put("lp", it) }
        song.downloadFormat?.let { put("df", it) }
        song.localDateAddedSeconds?.let { put("la", it) }
        song.localDateModifiedSeconds?.let { put("lm", it) }
    }

    internal fun songFrom(o: JsonObject): Song {
        val isVideo = o.bool("vi") ?: false
        return Song(
            videoId = o.str("v") ?: error("song without id"),
            title = o.str("t").orEmpty(),
            artist = o.str("a").orEmpty(),
            thumbnailUrl = o.str("i"),
            durationText = o.str("d"),
            artistId = o.str("ai"),
            artists = o["ar"]?.jsonArray.orEmpty().map {
                val ref = it.jsonObject
                ArtistRef(name = ref.str("n").orEmpty(), browseId = ref.str("b"))
            },
            albumId = o.str("al"),
            albumName = o.str("an"),
            isVideo = isVideo,
            isVideoOrigin = o.bool("vo") ?: isVideo,
            isExplicit = o.bool("x"),
            trackNumber = o["tn"]?.jsonPrimitive?.intOrNull,
            setVideoId = o.str("sv"),
            localUri = o.str("lu"),
            localPath = o.str("lp"),
            downloadFormat = o.str("df"),
            localDateAddedSeconds = o["la"]?.jsonPrimitive?.longOrNull,
            localDateModifiedSeconds = o["lm"]?.jsonPrimitive?.longOrNull,
        )
    }

    private fun shelfJson(shelf: HomeShelf): JsonObject = buildJsonObject {
        put("t", shelf.title)
        if (shelf.subtitle.isNotEmpty()) put("s", shelf.subtitle)
        shelf.moreBrowseId?.let { put("mb", it) }
        shelf.moreParams?.let { put("mp", it) }
        if (shelf.layout != ShelfLayout.CARDS) put("l", shelf.layout.name)
        put("items", buildJsonArray { shelf.items.forEach { add(itemJson(it)) } })
    }

    private fun shelfFrom(o: JsonObject): HomeShelf = HomeShelf(
        title = o.str("t") ?: error("shelf without title"),
        items = o["items"]?.jsonArray.orEmpty().map { itemFrom(it.jsonObject) },
        subtitle = o.str("s").orEmpty(),
        moreBrowseId = o.str("mb"),
        moreParams = o.str("mp"),
        layout = o.str("l")?.let { name -> ShelfLayout.entries.firstOrNull { it.name == name } } ?: ShelfLayout.CARDS,
    )

    private fun itemJson(item: ShelfItem): JsonObject = buildJsonObject {
        put("t", item.title)
        put("s", item.subtitle)
        item.thumbnailUrl?.let { put("i", it) }
        item.videoId?.let { put("v", it) }
        item.browseId?.let { put("b", it) }
        if (item.isVideo) put("iv", true)
        item.durationText?.let { put("d", it) }
        if (item.isPodcastEpisode) put("pe", true)
        if (item.artistIds.isNotEmpty()) put("ai", buildJsonArray { item.artistIds.forEach { add(JsonPrimitive(it)) } })
    }

    private fun itemFrom(o: JsonObject): ShelfItem = ShelfItem(
        title = o.str("t").orEmpty(),
        subtitle = o.str("s").orEmpty(),
        thumbnailUrl = o.str("i"),
        videoId = o.str("v"),
        browseId = o.str("b"),
        isVideo = o.bool("iv") ?: false,
        durationText = o.str("d"),
        isPodcastEpisode = o.bool("pe") ?: false,
        artistIds = o["ai"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull },
    )

    private fun JsonObject.str(key: String): String? =
        this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull

    private fun JsonObject.bool(key: String): Boolean? =
        this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.booleanOrNull
}
