package com.sudhanshu.musicpaglu.data.canvas

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sudhanshu.musicpaglu.data.AccountCaches
import com.sudhanshu.musicpaglu.data.DebugLog as Log
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.runCatchingCancellable
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Finds the looping video that belongs behind a track's or a release's cover
 * art — Spotify's Canvas, Apple's motion artwork.
 *
 * Four sources, asked in turn until one answers. They cover genuinely
 * different ground rather than being four routes to the same catalogue:
 * Apple has the most, Tidal has square covers on a lot of what Apple misses,
 * the community index is the only one that reaches back catalogue, and
 * Spotify has the original Canvas but needs the listener's own session
 * cookie to reach (see [SpotifyCanvas]) and is a free no-op without one.
 * Spotify goes last by default even once it's set up: it's the heaviest of the
 * four to reach (an offscreen WebView, not just a request) and the other three
 * between them already cover most of what it would have answered. The Spotify
 * integration setting can deliberately put it first when its original Canvas
 * is more important to the listener than that lookup cost.
 *
 * Every one of them is a public endpoint belonging to someone else, reached
 * without an account, and all of them will confidently answer a search with
 * the wrong record. So the shape of this is: ask, then re-check the answer
 * against what was asked for ([CanvasArtwork.matches]), and treat any failure
 * — network, parse, mismatch — as simply no canvas. The still art is always
 * underneath, so nothing here can break the player or the album page.
 *
 * Results are cached, misses included: nothing having a canvas is the common
 * case, and without negative caching every revisit would pay for three
 * lookups again to learn the same thing. They are kept on disk too
 * ([CanvasLookupStore]), so the song a start restores has its clip at once.
 */
object CanvasRepository {

    private const val TAG = "CanvasRepository"
    private const val CACHE_SIZE = CanvasLookupStore.CAP

    /** How long after the last new answer the file is written. */
    private const val SAVE_AFTER_MS = 2_000L

    /**
     * A settled answer for one track or release.
     *
     * [withAlbum] records whether the album name was known when this was
     * worked out. It is the one thing that can turn a miss into a hit later:
     * the album is what makes the catalogue searches land, and on the player
     * it resolves a beat after the track starts. A miss reached without it is
     * therefore provisional; everything else is final.
     */
    private class Entry(
        val artwork: CanvasArtwork?,
        val withAlbum: Boolean,
        /** Whether [artwork] is of the kind ranked first: nothing can beat it. */
        val best: Boolean,
        val atMs: Long = System.currentTimeMillis(),
        /** False for an answer that is not to be written down: "no clip", found with no network. */
        val keep: Boolean = true,
    )

    private val cache = object : LinkedHashMap<String, Entry>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>) =
            size > CACHE_SIZE
    }

    private var context: Context? = null
    private val saves = CoroutineScope(SupervisorJob() + AccountCaches.disk)
    private var save: Job? = null

    /** Reads the answers kept from earlier runs, behind whatever has been asked since. Returns at once. */
    fun restore(appContext: Context) {
        context = appContext.applicationContext
        saves.launch {
            val kept = CanvasLookupStore.read(appContext.cacheDir)
            if (kept.isEmpty()) return@launch
            synchronized(cache) {
                // The kept ones first, so they are the first to go; one answered
                // in this run already is newer than the file's.
                val sinceStart = LinkedHashMap(cache)
                cache.clear()
                kept.forEach { cache[it.key] = Entry(it.artwork, it.withAlbum, it.best, it.atMs) }
                cache.putAll(sinceStart)
            }
        }
    }

    /** Forgets what is known about [song]'s clip, so the next look asks again. */
    fun forget(song: Song) {
        val track = "song|${song.videoId}|"
        val release = song.albumName?.cleaned()?.takeIf { it.isNotBlank() }?.let { "album|$it|${song.artist.cleaned()}|" }
        val gone = synchronized(cache) {
            cache.keys.removeAll { it.startsWith(track) || (release != null && it.startsWith(release)) }
        }
        if (gone) scheduleSave()
    }

    /**
     * Forgets every answer that led to one of [urls]: a clip the player has
     * given up on. A provider's link can expire, and the next look gets a new
     * one. Not with no network, which is no fault of the link's.
     */
    fun forgetClip(urls: Collection<String>) {
        if (!online()) return
        val gone = synchronized(cache) {
            cache.values.removeAll { entry ->
                val art = entry.artwork ?: return@removeAll false
                listOfNotNull(art.url, art.fallbackUrl, art.portraitUrl).any { it in urls }
            }
        }
        if (gone) scheduleSave()
    }

    /** Forgets every answer, in memory and on disk: at sign-out. */
    fun forgetAll(cacheDir: File) {
        synchronized(this) { save?.cancel() }
        synchronized(cache) { cache.clear() }
        runCatching { CanvasLookupStore.file(cacheDir).delete() }
    }

    @Synchronized
    private fun scheduleSave() {
        val dir = context?.cacheDir ?: return
        save?.cancel()
        save = saves.launch {
            delay(SAVE_AFTER_MS)
            val lookups = synchronized(cache) {
                cache.entries.filter { it.value.keep }.map { (key, entry) ->
                    CanvasLookupStore.Lookup(key, entry.artwork, entry.withAlbum, entry.best, entry.atMs)
                }
            }
            CanvasLookupStore.write(dir, lookups)
        }
    }

    /** Whether there is a network that reaches the internet. True before [restore]. */
    internal fun online(): Boolean {
        val connectivity = context?.getSystemService(ConnectivityManager::class.java) ?: return true
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    // Skipping through a queue fires a lookup per track. Serialising them
    // keeps three providers' worth of requests off the wire at once, and means
    // a track that was already resolved by the time its turn comes up is
    // answered from the cache instead of fetched again.
    private val lock = Mutex()

    /**
     * The canvas for [song], or null when there isn't one. Never throws.
     *
     * A local file with no catalogue identity (no [Song.videoId]) is answered
     * as a miss without a request — there is nothing to search on.  Downloaded
     * tracks carry a videoId and full metadata, so they get the same canvas
     * lookup as streaming ones; network guards live in the caller
     * ([NowPlayingScreen], which checks [AppSettings.canvasOverCellular]).
     */
    suspend fun canvasFor(song: Song): CanvasArtwork? {
        // Only skip when there is no catalogue identity to search on.
        if (song.videoId.isBlank() && (song.localUri != null || song.localPath != null)) return null

        val title = song.title.cleaned()
        val artist = song.artist.cleaned()
        if (title.isBlank() || artist.isBlank()) return null

        // Keyed on the track alone. The album is deliberately not part of
        // this: it arrives after the player opens, and keying on it made the
        // late arrival look like a different question and run the whole chain
        // a second time. [reusable] decides when the earlier answer still
        // stands instead.
        val album = song.albumName
        val kinds = AppSettings.animatedArt.value.clipOrder
        val key = cacheKey("song|${song.videoId}", kinds)

        return resolve(key, album != null, kinds.firstOrNull()) {
            firstHit(
                *kinds.flatMap<AnimatedArtKind, suspend () -> CanvasArtwork?> { kind ->
                    when (kind) {
                        AnimatedArtKind.ANIMATED_COVER -> listOf<suspend () -> CanvasArtwork?>(
                            { AppleMusicCanvas.search(title, artist, album) },
                            { TidalCanvas.search(title, artist, album) },
                            { CommunityCanvas.search(title, artist, album) },
                        )
                        AnimatedArtKind.CANVAS -> listOf<suspend () -> CanvasArtwork?>({ SpotifyCanvas.search(title, artist, album) })
                        AnimatedArtKind.MUSIC_VIDEO -> emptyList<suspend () -> CanvasArtwork?>()
                    }
                }.toTypedArray(),
            ) { it.matches(title, artist, album) }
        }
    }

    /**
     * A canvas already worked out for [song], without going near the network.
     *
     * Lets a caller paint what it knows before it starts waiting on anything —
     * reopening the player on a track resolved a minute ago should not go
     * through the settling delay again to arrive back at the same clip.
     */
    fun cached(song: Song): CanvasArtwork? {
        val key = cacheKey("song|${song.videoId}", AppSettings.animatedArt.value.clipOrder)
        return synchronized(cache) { cache[key]?.artwork }
    }

    /**
     * The animated cover of [song]'s album, or null when it has none or the
     * album isn't known. What the fix menu offers as "use the animated album
     * art", and what the player shows once that is picked.
     */
    suspend fun albumCanvasFor(song: Song): CanvasArtwork? {
        val album = song.albumName?.takeIf { it.isNotBlank() } ?: return null
        return canvasForAlbum(album, song.artist)
    }

    /** [albumCanvasFor] from the cache alone. */
    fun cachedAlbum(song: Song): CanvasArtwork? {
        val album = song.albumName?.cleaned()?.takeIf { it.isNotBlank() } ?: return null
        val key = cacheKey("album|$album|${song.artist.cleaned()}", AppSettings.animatedArt.value.clipOrder)
        return synchronized(cache) { cache[key]?.artwork }
    }

    /**
     * The canvas for a release, for the album page's header artwork.
     *
     * A separate lookup rather than the first track's: the services hang
     * motion artwork off the album, so asking for it directly is both fewer
     * requests and a better match than picking a song and hoping it sits on
     * the right edition.
     *
     * A downloaded album's saved animated cover comes first, with a network
     * or without: it is the one in the album's folder, and nothing is asked
     * or fetched for it. The services are asked only for an album with none
     * saved.
     */
    suspend fun canvasForAlbum(album: String, artist: String): CanvasArtwork? {
        val name = album.cleaned()
        val credit = artist.cleaned()
        if (name.isBlank() || credit.isBlank()) return null

        val kinds = AppSettings.animatedArt.value.clipOrder
        if (AnimatedArtKind.ANIMATED_COVER in kinds) {
            // By the names as they were given: the downloads compare them their own way.
            CanvasDownloads.storedAlbumCanvas(album, artist)?.let { return it }
        }
        return resolve(cacheKey("album|$name|$credit", kinds), withAlbum = true, best = kinds.firstOrNull()) {
            firstHit(
                *kinds.flatMap<AnimatedArtKind, suspend () -> CanvasArtwork?> { kind ->
                    when (kind) {
                        AnimatedArtKind.ANIMATED_COVER -> listOf<suspend () -> CanvasArtwork?>(
                            { AppleMusicCanvas.searchAlbum(name, credit) },
                            { TidalCanvas.searchAlbum(name, credit) },
                            { CommunityCanvas.searchAlbum(name, credit) },
                        )
                        AnimatedArtKind.CANVAS -> listOf<suspend () -> CanvasArtwork?>({ SpotifyCanvas.searchAlbum(name, credit) })
                        AnimatedArtKind.MUSIC_VIDEO -> emptyList<suspend () -> CanvasArtwork?>()
                    }
                }.toTypedArray(),
            ) { it.matches(name, credit, name) }
        }
    }

    /**
     * The kinds asked for, in order, are part of the question, so a change in
     * Appearance settings never reuses an answer to another order.
     */
    private fun cacheKey(base: String, kinds: List<AnimatedArtKind>): String =
        "$base|kinds=${kinds.joinToString(",") { it.name }}"

    private suspend fun resolve(
        key: String,
        withAlbum: Boolean,
        best: AnimatedArtKind?,
        lookUp: suspend () -> CanvasArtwork?,
    ): CanvasArtwork? = lock.withLock {
        val earlier = synchronized(cache) { cache[key] }
        if (earlier != null && earlier.reusable(withAlbum)) return@withLock earlier.artwork
        // A second look that finds nothing (a source down this time) keeps
        // what the first one found.
        val found = withContext(Dispatchers.IO) { lookUp() } ?: earlier?.artwork
        val keep = found != null || online()
        synchronized(cache) {
            cache[key] = if (found != null && found === earlier?.artwork) {
                Entry(found, withAlbum, earlier.best)
            } else {
                Entry(found, withAlbum, found != null && found.kind == best, keep = keep)
            }
        }
        if (keep) scheduleSave()
        found
    }

    /**
     * Whether this answer can stand in for a lookup that now knows [withAlbum].
     *
     * A hit of the kind ranked first is a hit — the album could only have
     * confirmed it — for [CanvasLookupStore.HIT_MS]. Any other answer stands
     * unless it was reached blind and there is now an album name to try.
     * "No clip" stands for [CanvasLookupStore.MISS_MS]. A hit of a lower kind
     * stands only for [RECHECK_MS]: the sources ranked above it answer "nothing"
     * when they are down or refuse the request, and the listener's first
     * choice was then put aside for the rest of the session (Spotify's Canvas
     * in place of the animated album art ranked above it).
     */
    private fun Entry.reusable(withAlbum: Boolean): Boolean =
        stillStands(artwork != null, best, this.withAlbum, withAlbum, System.currentTimeMillis() - atMs)

    /** The rule of [reusable], for an answer [ageMs] old. */
    internal fun stillStands(found: Boolean, best: Boolean, hadAlbum: Boolean, haveAlbum: Boolean, ageMs: Long): Boolean {
        // A negative age is a clock that was set back.
        if (ageMs < 0) return false
        if (found && best) return ageMs < CanvasLookupStore.HIT_MS
        if (!hadAlbum && haveAlbum) return false
        return ageMs < if (found) RECHECK_MS else CanvasLookupStore.MISS_MS
    }

    /** How long a clip of a kind ranked below the first stands before the higher ones are asked again. */
    private const val RECHECK_MS = 10L * 60 * 1000

    /**
     * The first source that answers with something that survives [accept].
     *
     * Sources are passed unevaluated so each is only reached — and only paid
     * for — if the ones before it came up empty. One that throws is treated as
     * one that found nothing: none of these hosts are ours, and a missing
     * canvas is not worth surfacing as an error.
     */
    private suspend fun firstHit(
        vararg sources: suspend () -> CanvasArtwork?,
        accept: (CanvasArtwork) -> Boolean,
    ): CanvasArtwork? {
        for (source in sources) {
            // Cancellable: a cancelled lookup must stop here, not go on to ask the next source.
            val found = runCatchingCancellable { source() }
                .onFailure { Log.d(TAG, "source failed: ${it.message}") }
                .getOrNull()
                ?: continue
            if (!accept(found)) {
                Log.d(TAG, "rejected '${found.title}' by '${found.artist}'")
                continue
            }
            return found
        }
        return null
    }

    /**
     * YouTube Music titles carry packaging the catalogue services never see —
     * "| Official Video", bracketed tags, "(Lyrical)". Searching with it finds
     * nothing and matching against it rejects everything, so it comes off
     * before either. Same treatment as the lyrics lookup gives it.
     */
    private fun String.cleaned(): String = replace(NOISE, " ")
        .substringBefore(" | ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { this }

    private val NOISE = Regex(
        """\((?:from|official|lyrical|video|audio)[^)]*\)|\[[^]]*]|""" +
            """\b(?:official (?:video|audio|music video)|lyrical|full song|4k video)\b""",
        RegexOption.IGNORE_CASE,
    )
}
