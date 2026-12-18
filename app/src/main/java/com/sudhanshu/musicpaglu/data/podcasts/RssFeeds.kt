package com.sudhanshu.musicpaglu.data.podcasts

import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.model.EpisodeInfo
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.ConcurrentHashMap

/**
 * The podcasts added by their RSS feed on the Subscriptions page: the list of
 * feed addresses (in the settings, so it syncs and is backed up like them),
 * and each feed read and kept for half an hour. A feed's episodes play
 * straight from their audio files.
 */
object RssFeeds {
    /** What a feed card's and page's id starts with. */
    const val PREFIX = "rss:"

    private const val FRESH_MS = 30L * 60 * 1000

    private val cache = ConcurrentHashMap<String, Pair<Long, RssShow>>()
    private val _shows = MutableStateFlow<Map<String, RssShow>>(emptyMap())

    /** The shows read so far, by feed address: what the cards show. */
    val shows: StateFlow<Map<String, RssShow>> = _shows.asStateFlow()

    val feeds: StateFlow<List<String>> get() = CustomizationSettings.rssFeeds

    fun idFor(feedUrl: String): String = PREFIX + feedUrl

    fun feedOf(id: String): String? = id.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)

    /**
     * The address typed or pasted, made one to fetch: trimmed, https where it
     * names no scheme, the common tracking parameters taken off. Null when it
     * is not a web address at all. Pure, for the tests.
     */
    fun normalize(raw: String): String? {
        var text = raw.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return null
        if (text.startsWith("feed://")) text = "https://" + text.removePrefix("feed://")
        if (!text.contains("://")) text = "https://$text"
        val uri = runCatching { java.net.URI(text) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (uri.host.isNullOrBlank() || !uri.host.contains('.')) return null
        val query = uri.rawQuery?.split('&')?.filterNot { part ->
            val key = part.substringBefore('=').lowercase()
            key.startsWith("utm_") || key == "fbclid" || key == "gclid"
        }?.joinToString("&")?.ifBlank { null }
        return java.net.URI(scheme, uri.rawAuthority, uri.rawPath, null, null).toString()
            .let { base -> if (query != null) "$base?$query" else base }
    }

    /**
     * Adds the feed at [raw]: read first, so only a feed that works is kept,
     * and kept at the front. The show it read, or why not.
     */
    suspend fun add(raw: String): Result<RssShow> {
        val url = normalize(raw) ?: return Result.failure(RssException(RssException.Reason.NOT_A_FEED))
        if (url in feeds.value) return Result.failure(AlreadyAdded())
        return runCatching { fetch(url, force = true) }.onSuccess {
            CustomizationSettings.setRssFeeds(listOf(url) + feeds.value)
        }
    }

    fun remove(url: String) {
        CustomizationSettings.setRssFeeds(feeds.value - url)
        cache.remove(url)
        _shows.value = _shows.value - url
    }

    /** The feed at [url], read again where it is older than half an hour (or [force]). */
    suspend fun fetch(url: String, force: Boolean = false): RssShow {
        val now = System.currentTimeMillis()
        if (!force) cache[url]?.takeIf { now - it.first < FRESH_MS }?.let { return it.second }
        val xml = withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            runCatching {
                Http.client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw RssException(RssException.Reason.NETWORK, "HTTP ${response.code}")
                    response.body?.string().orEmpty()
                }
            }.getOrElse { e -> if (e is RssException) throw e else throw RssException(RssException.Reason.NETWORK, e.message) }
        }
        val show = RssParser.parse(xml, url)
        cache[url] = now to show
        _shows.value = _shows.value + (url to show)
        return show
    }

    /** Reads every feed not yet in hand, quietly: for the cards. */
    suspend fun loadAll() {
        feeds.value.filter { it !in _shows.value }.forEach { url -> runCatching { fetch(url) } }
    }

    /**
     * The cards for the Subscriptions page's Podcasts tab: the feeds in the
     * order added (newest first), then the library's own podcasts, none twice
     * by title and author. A feed not read yet shows its address. Pure.
     */
    fun cards(feeds: List<String>, shows: Map<String, RssShow>, library: List<ShelfItem>, rssLabel: String): List<ShelfItem> {
        val rss = feeds.map { url ->
            val show = shows[url]
            ShelfItem(
                title = show?.title ?: url.substringAfter("://").substringBefore('/'),
                subtitle = listOfNotNull(rssLabel, show?.author).joinToString(" · "),
                thumbnailUrl = show?.imageUrl,
                videoId = null,
                browseId = idFor(url),
            )
        }
        val seen = rss.mapTo(HashSet()) { it.title.lowercase() }
        return rss + library.filterNot { it.title.lowercase() in seen && it.browseId?.startsWith(PREFIX) != true }
    }

    /** [show]'s episodes as songs Dial plays: the audio file is the id, the show the artist. */
    fun songs(show: RssShow): List<Song> = show.episodes.map { episode ->
        Song(
            videoId = episode.audioUrl,
            title = episode.title,
            artist = show.author ?: show.title,
            thumbnailUrl = episode.imageUrl ?: show.imageUrl,
            durationText = episode.durationSeconds?.let(::clock),
            albumName = show.title,
            episode = EpisodeInfo(
                description = episode.description,
                released = episode.published?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) },
                showId = idFor(show.feedUrl),
            ),
        )
    }

    private fun clock(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    /** A plain browser's agent: some podcast hosts refuse an unknown one. */
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0 Mobile Safari/537.36"

    /** The feed is in the list already. */
    class AlreadyAdded : Exception("already added")
}
