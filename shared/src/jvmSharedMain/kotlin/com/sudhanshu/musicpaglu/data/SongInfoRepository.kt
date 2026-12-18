package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.innertube.Innertube
import com.sudhanshu.musicpaglu.data.innertube.InnertubeParser
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.isEpisode
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import org.jsoup.Jsoup
import java.time.LocalDate

data class SongInfo(
    val album: String? = null,
    val releaseYear: String? = null,
    val releaseDate: String? = null,
    val views: String? = null,
    val likes: String? = null,
    val comments: String? = null,
    val failed: Boolean = false,
    /**
     * The upload [comments] belong to, for opening them: the song's own, or
     * its music video's (see [SongInfoRepository.counts]). Null where none.
     */
    val commentsVideoId: String? = null,
    /** [likes] or [comments] are its music video's, the song's own having none. */
    val fromMusicVideo: Boolean = false,
)

/**
 * A song's counts from its own upload ([ownId], [own]), with what that has
 * not (no likes shown, comments turned off) taken from its music video
 * ([videoId], [video]) where there is one. Each count is the song's own
 * first. Null when neither was read. Pure.
 */
fun mergedCounts(ownId: String?, own: SongInfo?, videoId: String?, video: SongInfo?): SongInfo? {
    val mine = own?.copy(commentsVideoId = ownId.takeIf { own.comments != null })
    if (videoId == null || video == null || videoId == ownId) return mine
    val likes = mine?.likes ?: video.likes
    val comments = mine?.comments ?: video.comments
    val likesFromVideo = mine?.likes == null && video.likes != null
    val commentsFromVideo = mine?.comments == null && video.comments != null
    if (!likesFromVideo && !commentsFromVideo) return mine
    return (mine ?: SongInfo()).copy(
        likes = likes,
        comments = comments,
        commentsVideoId = if (commentsFromVideo) videoId else mine?.commentsVideoId,
        fromMusicVideo = true,
    )
}

/** Both counts read from the song's own upload: its music video is not asked. Pure. */
fun countsComplete(info: SongInfo?): Boolean = info?.likes != null && info.comments != null

/**
 * YouTube-style short form of a raw count: 950 → "950", 1234 → "1.2K",
 * 100000 → "100K", 2345678 → "2.3M". Truncated rather than rounded, as YouTube
 * does, so 999999 never shows as "1000K". Text that isn't a plain number is
 * returned unchanged.
 */
fun compactCount(raw: String): String {
    val n = raw.toLongOrNull()?.takeIf { it >= 0 } ?: return raw
    val (unit, suffix) = when {
        n >= 1_000_000_000 -> 1_000_000_000L to "B"
        n >= 1_000_000 -> 1_000_000L to "M"
        n >= 1_000 -> 1_000L to "K"
        else -> return n.toString()
    }
    val whole = n / unit
    if (whole >= 10) return "$whole$suffix"
    val tenth = n % unit * 10 / unit
    val separator = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
    return if (tenth == 0L) "$whole$suffix" else "$whole$separator$tenth$suffix"
}

/**
 * The number in a count as YouTube words it, short: "5.7K" from "5.7K",
 * "21" from "21 Comments", "1.2K" from "1,234 likes". Null when [raw] has no
 * number in it.
 */
fun countLabel(raw: String?): String? {
    val found = COUNT_IN_TEXT.find(raw ?: return null) ?: return null
    val number = found.groupValues[1]
    val suffix = found.groupValues[2]
    // "5.7K" is short already. A plain number can have group separators.
    return if (suffix.isNotEmpty()) number + suffix.uppercase() else compactCount(number.filter(Char::isDigit))
}

private val COUNT_IN_TEXT = Regex("""(\d[\d.,\u00A0\u202F ]*\d|\d)\s?([KMBkmb]?)(?![A-Za-z])""")

/** Loaded only when requested. Counts belong to this exact upload, never a search match. */
object SongInfoRepository {
    /** The counts already read this session, by video id: see [counts]. */
    private val knownCounts = object : LinkedHashMap<String, SongInfo>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SongInfo>?): Boolean = size > 64
    }

    /**
     * Only the like and comment counts of [song]'s upload, for the player's
     * chips: one request, with no album lookup. Null for a file on the
     * device, a track with no YouTube id, and a page that cannot be read.
     */
    /** The counts of [song] already read this session, or null. Does not ask. */
    fun knownCounts(song: Song): SongInfo? {
        val id = YouTubeTwin.idOf(song)
        val own = id?.let { synchronized(knownCounts) { knownCounts[it] } }
        if (id != null && own == null) return null
        if (countsComplete(own)) return mergedCounts(id, own, null, null)
        val videoId = musicVideoIdFor(song)?.takeIf { it != id } ?: return mergedCounts(id, own, null, null)
        val video = synchronized(knownCounts) { knownCounts[videoId] } ?: return null
        return mergedCounts(id, own, videoId, video)
    }

    /**
     * The music video found for [song], or for the song a file of it is
     * matched to: the one the listener picked for it ("Search for music
     * video"), else the one the player found to stand in as its Canvas (only
     * a video that says it is the song's: see [VideoCanvases.findFor]). Not
     * for an episode.
     */
    fun musicVideoIdFor(song: Song): String? {
        if (song.isEpisode) return null
        fun of(id: String) = CanvasAudioFixes.pairedVideo(id) ?: VideoCanvases.foundFor(id)
        return of(song.videoId) ?: YouTubeTwin.idOf(song)?.takeIf { it != song.videoId }?.let(::of)
    }

    /** Where [song]'s comments are read from: its own upload, or its music video's. */
    fun commentsVideoIdFor(song: Song): String? = knownCounts(song)?.commentsVideoId

    /**
     * [song] as YouTube Music knows it: itself, or for a file matched to a
     * song there, that song. Null where it has no id there at all.
     */
    private fun asYouTubeSong(song: Song): Song? {
        val id = YouTubeTwin.idOf(song) ?: return null
        return if (id == song.videoId && song.localUri == null) song else song.copy(videoId = id, localUri = null)
    }

    /**
     * [song]'s like and comment counts: its own upload's (or, for a file
     * matched to a song, that song's), and where that has none of one or
     * the other, its music video's ([musicVideoIdFor]), marked so
     * ([SongInfo.fromMusicVideo]). Only read: nothing is rated.
     */
    suspend fun counts(song: Song): SongInfo? = withContext(Dispatchers.IO) {
        val known = asYouTubeSong(song)
        val own = known?.let { statisticsOf(it) }
        if (countsComplete(own)) return@withContext mergedCounts(known?.videoId, own, null, null)
        val videoId = musicVideoIdFor(song)?.takeIf { it != known?.videoId }
            ?: return@withContext mergedCounts(known?.videoId, own, null, null)
        val video = kotlinx.coroutines.withTimeoutOrNull(MUSIC_VIDEO_COUNTS_WAIT_MS) {
            statisticsOf(Song(videoId = videoId, title = song.title, artist = song.artist, thumbnailUrl = null))
        }
        mergedCounts(known?.videoId, own, videoId, video)
    }

    /** One upload's counts, read once a session. */
    private suspend fun statisticsOf(song: Song): SongInfo? {
        synchronized(knownCounts) { knownCounts[song.videoId] }?.let { return it }
        val info = attempt { statistics(song) }.getOrNull() ?: return null
        synchronized(knownCounts) { knownCounts[song.videoId] = info }
        return info
    }

    /** The longest the music video's counts are waited for, after the song's own. */
    private const val MUSIC_VIDEO_COUNTS_WAIT_MS = 10_000L

    private suspend fun statistics(song: Song): SongInfo {
        val response = client.get("https://www.youtube.com/watch") {
            header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
            // See [load] for the consent cookie.
            header("Cookie", "SOCS=CAI")
            parameter("v", song.videoId)
            parameter("hl", Innertube.currentLanguage)
        }
        check(response.status.value == 200)
        return SongInfoParser.parse(response.bodyAsText(), song.videoId, episode = song.isEpisode)
    }

    private val client = HttpClient(OkHttp) {
        engine { preconfigured = Http.client }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
    }

    suspend fun load(song: Song): SongInfo {
        // A file matched to a song on YouTube Music is told about as that song.
        val known = asYouTubeSong(song) ?: return SongInfo(album = song.albumName)
        return loadFor(known)
    }

    private suspend fun loadFor(song: Song): SongInfo = withContext(Dispatchers.IO) {
        if (song.localUri != null || !Regex("[A-Za-z0-9_-]{11}").matches(song.videoId)) {
            return@withContext SongInfo(album = song.albumName)
        }
        val statistics = async {
            attempt {
                val response = client.get("https://www.youtube.com/watch") {
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                    // Without a consent answer an EU request is redirected to
                    // consent.youtube.com, whose page has no player response.
                    // SOCS=CAI is "reject all": it answers the question and
                    // opts into nothing.
                    header("Cookie", "SOCS=CAI")
                    parameter("v", song.videoId)
                    parameter("hl", Innertube.currentLanguage)
                }
                check(response.status.value == 200)
                SongInfoParser.parse(response.bodyAsText(), song.videoId, episode = song.isEpisode)
            }
        }
        // A podcast episode has no album and no catalogue release: its date
        // is the day it was published, which the watch page gives.
        // YouTube Music's own text ("Nov 14, 2025") stands in if the page has none.
        if (song.isEpisode) {
            val info = statistics.await().getOrNull() ?: SongInfo(failed = true)
            return@withContext info.copy(releaseDate = info.releaseDate ?: song.episode?.released)
        }
        var album = song.albumName
        var year: String? = null
        val release = attempt {
            val linked = if (song.albumId == null) {
                YtMusicRepository.trackLinks(song.videoId).getOrThrow()
            } else song
            album = album ?: linked.albumName
            linked.albumId?.let { id ->
                val header = InnertubeParser.parseBrowseHeader(Innertube.browse(id))
                album = album ?: header?.title
                year = header?.subtitle?.split('•')?.map { it.trim() }
                    ?.firstOrNull { it.matches(Regex("(?:19|20)[0-9]{2}")) }
            }
        }
        (statistics.await().getOrNull() ?: SongInfo(failed = true)).copy(
            album = album, releaseYear = year,
        ).let { it.copy(failed = it.failed || release.isFailure) }
    }

    /**
     * What the uploader wrote under the video [videoId], or null when it
     * can't be read. Not kept: asked once per song a session, by
     * [VideoCanvases].
     */
    suspend fun description(videoId: String): String? = withContext(Dispatchers.IO) {
        if (!Regex("[A-Za-z0-9_-]{11}").matches(videoId)) return@withContext null
        attempt {
            val response = client.get("https://www.youtube.com/watch") {
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                // As in [load]: answers the consent question, opts into nothing.
                header("Cookie", "SOCS=CAI")
                parameter("v", videoId)
                parameter("hl", Innertube.currentLanguage)
            }
            check(response.status.value == 200)
            SongInfoParser.description(response.bodyAsText(), videoId)
        }.getOrNull()
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

internal object SongInfoParser {
    /** The uploader's description of [videoId] off its watch page, or null when the page carries none. */
    fun description(html: String, videoId: String): String? {
        val player = Jsoup.parse(html).select("script").map { it.data() }
            .firstNotNullOfOrNull { extract(it, "ytInitialPlayerResponse") }
            ?: error("Missing player metadata")
        val details = player.obj("videoDetails")
        check(details.str("videoId") == videoId) { "Metadata belongs to another track" }
        return details.str("shortDescription")?.takeIf { it.isNotBlank() }
    }

    /**
     * The counts and release date of [videoId] off its watch page. For an
     * [episode] the release date is the day the video was published: a
     * podcast episode is the upload itself, and has no catalogue release.
     */
    fun parse(html: String, videoId: String, episode: Boolean = false): SongInfo {
        val scripts = Jsoup.parse(html).select("script").map { it.data() }
        val player = scripts.firstNotNullOfOrNull { extract(it, "ytInitialPlayerResponse") }
            ?: error("Missing player metadata")
        val details = player.obj("videoDetails")
        check(details.str("videoId") == videoId) { "Metadata belongs to another track" }
        val data = scripts.firstNotNullOfOrNull { extract(it, "ytInitialData") }
        // Only the current video's primary renderer: recommendations also carry counts.
        val primary = data?.find("videoPrimaryInfoRenderer")?.firstOrNull()
        val oldLike = primary?.find("toggleButtonRenderer")?.firstOrNull {
            it.obj("defaultIcon").str("iconType") == "LIKE"
        }?.get("defaultText")?.text()
        val newLike = primary?.find("likeButtonViewModel")?.firstOrNull()
            ?.find("buttonViewModel")?.firstOrNull()?.str("title")
        val comments = data?.find("commentsHeaderRenderer")?.firstNotNullOfOrNull {
            it["countText"]?.text()?.withCount()
        }
            ?: data?.find("commentsEntryPointHeaderRenderer")?.firstOrNull()
                ?.get("commentCount")?.text()?.withCount()
            ?: data?.find("engagementPanelSectionListRenderer")?.firstOrNull {
                it.str("targetId") == "engagement-panel-comments-section" ||
                    it.str("panelIdentifier") == "engagement-panel-comments-section"
            }?.find("engagementPanelTitleHeaderRenderer")?.firstOrNull()
                ?.get("contextualInfo")?.text()?.withCount()
        return SongInfo(
            releaseDate = if (episode) {
                publishDate(player.obj("microformat").obj("playerMicroformatRenderer"))
            } else {
                releaseDate(details.str("shortDescription"))
            },
            views = details.str("viewCount")?.takeIf { it.toLongOrNull()?.let { n -> n >= 0 } == true },
            likes = (newLike ?: oldLike)?.withCount(),
            comments = comments,
            failed = data == null,
        )
    }

    /** Catalogue uploads explicitly state this in their description. Upload/publish dates
     * describe the video and must never substitute for a recording's release date. */
    private fun releaseDate(description: String?): String? {
        val date = description?.lineSequence()?.firstNotNullOfOrNull { line ->
            Regex("Released on:\\s*(\\d{4}-\\d{2}-\\d{2})", RegexOption.IGNORE_CASE)
                .matchEntire(line.trim())?.groupValues?.get(1)
        } ?: return null
        return runCatching { LocalDate.parse(date).toString() }.getOrNull()
    }

    /** The day a video was published, "2025-11-14", from "2025-11-14" or "2025-11-14T07:00:12-08:00". */
    private fun publishDate(microformat: JsonObject): String? {
        val raw = microformat.str("publishDate") ?: microformat.str("uploadDate") ?: return null
        return runCatching { LocalDate.parse(raw.take(10)).toString() }.getOrNull()
    }

    /** Balanced JSON extraction tolerates braces inside titles and trailing script statements. */
    private fun extract(script: String, name: String): JsonObject? {
        val assignment = Regex("(?:var\\s+)?${name}\\s*=\\s*").find(script) ?: return null
        val start = assignment.range.last + 1
        if (script.getOrNull(start) != '{') return null
        var depth = 0
        var quoted = false
        var escaped = false
        for (i in start until script.length) {
            val c = script[i]
            if (quoted) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') quoted = false
            } else when (c) {
                '"' -> quoted = true
                '{' -> depth++
                '}' -> if (--depth == 0) return runCatching {
                    Json.parseToJsonElement(script.substring(start, i + 1)) as? JsonObject
                }.getOrNull()
            }
        }
        return null
    }

    private fun JsonObject.obj(key: String) = this[key] as? JsonObject ?: JsonObject(emptyMap())
    private fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun String.withCount(): String? = takeIf { it.any(Char::isDigit) }
    private fun JsonElement.text(): String? = (this as? JsonObject)?.let {
        it.str("simpleText") ?: (it["runs"] as? JsonArray)?.joinToString("") { run ->
            (run as? JsonObject)?.str("text").orEmpty()
        }
    }?.takeIf { it.isNotBlank() }
    private fun JsonElement.find(key: String): List<JsonObject> = when (this) {
        is JsonObject -> listOfNotNull(this[key] as? JsonObject) + values.flatMap { it.find(key) }
        is JsonArray -> flatMap { it.find(key) }
        else -> emptyList()
    }
}
