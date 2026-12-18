package com.sudhanshu.musicpaglu.data

import android.content.Context
import com.sudhanshu.musicpaglu.data.model.SubscriptionState
import java.io.File

/**
 * The star (subscribed or not) of each artist the dial asked about, kept on
 * disk for [FRESH_MS].
 *
 * Every launch asked for the landing page of each artist on the artists'
 * dial, three dozen requests, for a star that changes only when the listener
 * changes it. A star changed in this app is written here at once.
 */
object ArtistStarCache {
    private const val FILE = "artist_stars.tsv"

    /** How long a saved star is used without asking again. */
    const val FRESH_MS = 24 * 60 * 60_000L

    /** One saved star, and when it was read (wall clock, ms). */
    data class Saved(val state: SubscriptionState, val atMs: Long)

    private var loaded: MutableMap<String, Saved>? = null

    /** The saved star of [browseId], when it is younger than [FRESH_MS]. */
    @Synchronized
    fun fresh(context: Context, browseId: String, nowMs: Long = System.currentTimeMillis()): SubscriptionState? {
        val saved = all(context)[browseId] ?: return null
        return saved.state.takeIf { nowMs - saved.atMs in 0 until FRESH_MS }
    }

    @Synchronized
    fun put(context: Context, browseId: String, state: SubscriptionState, nowMs: Long = System.currentTimeMillis()) {
        all(context)[browseId] = Saved(state, nowMs)
        runCatching {
            val target = File(context.cacheDir, FILE)
            val temp = File(target.parentFile, target.name + ".tmp")
            temp.writeText(encode(all(context), nowMs))
            temp.renameTo(target)
        }
    }

    @Synchronized
    fun clear(context: Context) {
        loaded = mutableMapOf()
        runCatching { File(context.cacheDir, FILE).delete() }
    }

    private fun all(context: Context): MutableMap<String, Saved> = loaded ?: runCatching {
        val file = File(context.cacheDir, FILE)
        if (file.exists()) decode(file.readText()) else mutableMapOf()
    }.getOrDefault(mutableMapOf()).also { loaded = it }

    /** One artist to a line: browse id, channel id, 1 or 0, time read. Stale lines are left out. */
    internal fun encode(stars: Map<String, Saved>, nowMs: Long): String =
        stars.entries
            .filter { (_, saved) -> nowMs - saved.atMs < FRESH_MS }
            .joinToString("\n") { (id, saved) ->
                "$id\t${saved.state.channelId}\t${if (saved.state.subscribed) 1 else 0}\t${saved.atMs}"
            }

    internal fun decode(text: String): MutableMap<String, Saved> {
        val out = LinkedHashMap<String, Saved>()
        text.lineSequence().forEach { line ->
            val parts = line.split('\t')
            if (parts.size != 4 || parts[0].isEmpty()) return@forEach
            val at = parts[3].toLongOrNull() ?: return@forEach
            out[parts[0]] = Saved(SubscriptionState(parts[1], parts[2] == "1"), at)
        }
        return out
    }
}
