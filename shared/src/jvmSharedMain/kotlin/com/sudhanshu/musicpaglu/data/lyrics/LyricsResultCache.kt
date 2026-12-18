package com.sudhanshu.musicpaglu.data.lyrics

/**
 * What each lyrics source said about a track, kept for a while so that the
 * next lookup of the same track does not ask that source again.
 *
 * The same track is looked up more than once in normal use: by the player,
 * by the loop mix in the playback service, by the download tagger, by a pick
 * in the provider drawer, and again after a settings change. Each lookup
 * asked every enabled source over the network.
 *
 * A found answer is kept until it is pushed out (least recently used, at most
 * [capacity] answers). A miss is kept only for [missTtlMs]: a miss can be a
 * network failure, and the next try can find the lyrics.
 *
 * Thread-safe. [now] is the clock, in ms; tests give their own.
 */
internal class LyricsResultCache(
    private val capacity: Int = 96,
    private val missTtlMs: Long = 5 * 60_000L,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** One answer: [lines] null is a miss, recorded at [atMs]. */
    class Entry(val lines: List<LyricLine>?, val atMs: Long)

    private val entries = object : LinkedHashMap<String, Entry>(capacity, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, Entry>) = size > capacity
    }

    /** The answer kept for [key], or null when there is none or the miss has gone stale. */
    @Synchronized
    fun get(key: String): Entry? {
        val entry = entries[key] ?: return null
        if (entry.lines == null && now() - entry.atMs >= missTtlMs) {
            entries.remove(key)
            return null
        }
        return entry
    }

    @Synchronized
    fun put(key: String, lines: List<LyricLine>?) {
        entries[key] = Entry(lines, now())
    }

    @Synchronized
    fun clear() = entries.clear()

    companion object {
        /** The key for one source's answer about one track. */
        fun keyOf(
            source: LyricsSource,
            videoId: String,
            title: String,
            artist: String,
            durationMs: Long,
            album: String?,
        ): String = buildString {
            append(source.name).append('|').append(videoId).append('|')
            append(title).append('|').append(artist).append('|')
            append(durationMs / 1000).append('|').append(album.orEmpty())
        }
    }
}
