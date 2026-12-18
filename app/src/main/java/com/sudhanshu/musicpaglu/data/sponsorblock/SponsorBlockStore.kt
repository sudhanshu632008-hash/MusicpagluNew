package com.sudhanshu.musicpaglu.data.sponsorblock

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * SponsorBlock's parts for each video, asked once and kept: in memory for
 * the session, on disk for [TTL_MS] (at most [MAX_DISK] videos), so a song
 * played again, or offline from a download, skips the same way.
 *
 * Asked with a client of its own: no cookies, no account, a short timeout.
 * A failure plays the song as it is: "none" is kept for the session, and
 * after an error (a 429 above all) nothing is asked for [BACKOFF_MS]. The
 * answer kept is every skip category, so turning a category on later needs
 * no new ask; [SponsorBlock.plan] picks the ones on.
 */
object SponsorBlockStore {
    const val TTL_MS = 7L * 24 * 60 * 60 * 1000
    const val MAX_DISK = 500
    const val BACKOFF_MS = 5L * 60 * 1000
    private const val FILE = "sponsorblock.json"

    @Serializable
    private data class Entry(val at: Long, val parts: List<SponsorBlock.Segment>)

    private val serializer = MapSerializer(String.serializer(), Entry.serializer())
    private val memory = ConcurrentHashMap<String, Entry>()

    /** Videos the server could not be asked about this session: played as they are, not asked again. */
    private val failed = ConcurrentHashMap.newKeySet<String>()
    private val mutex = Mutex()
    private var file: File? = null
    private var loaded = false

    @Volatile private var pausedUntil = 0L

    /** For tests: where the API is, and the clock. */
    @Volatile internal var apiBase: String = SponsorBlock.API
    @Volatile internal var now: () -> Long = System::currentTimeMillis

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .callTimeout(4, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    fun init(context: Context) {
        file = File(context.filesDir, FILE)
    }

    /** The parts kept for [videoId] (every category), or null when not asked yet (or expired). */
    fun cached(videoId: String): List<SponsorBlock.Segment>? {
        val entry = memory[videoId] ?: return null
        return entry.parts.takeIf { now() - entry.at < TTL_MS }
    }

    /**
     * The parts of [videoId], every skip category: kept, or asked of the
     * server. Empty when there are none or the server could not be reached.
     */
    suspend fun parts(videoId: String): List<SponsorBlock.Segment> = withContext(Dispatchers.IO) {
        loadDisk()
        cached(videoId)?.let { return@withContext it }
        if (videoId in failed || now() < pausedUntil) return@withContext emptyList()
        val all = SponsorBlock.Category.entries.map { it.key }
        val url = SponsorBlock.lookupUrl(videoId, all).replaceFirst(SponsorBlock.API, apiBase)
        val request = Request.Builder().url(url).header("Accept", "application/json").get().build()
        val parts = runCatching {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> emptyList()
                    response.isSuccessful -> SponsorBlock.parse(response.body.string(), videoId, all)
                    else -> {
                        // 429 or a server error: leave it be for a while.
                        pausedUntil = now() + BACKOFF_MS
                        null
                    }
                }
            }
        }.getOrElse {
            pausedUntil = now() + BACKOFF_MS
            null
        }
        if (parts == null) {
            // "None" for the session, never on disk.
            failed += videoId
            return@withContext emptyList()
        }
        memory[videoId] = Entry(now(), parts)
        saveDisk()
        parts
    }

    /** Whether asking about [videoId] failed this session. */
    fun failedFor(videoId: String): Boolean = videoId in failed

    /** Drops what is kept (tests). */
    internal fun reset() {
        memory.clear()
        failed.clear()
        pausedUntil = 0L
        loaded = true
    }

    private suspend fun loadDisk() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            loaded = true
            val f = file ?: return
            runCatching {
                if (!f.exists()) return
                val stored = SponsorBlock.json.decodeFromString(serializer, f.readText())
                val fresh = stored.filterValues { now() - it.at < TTL_MS }
                fresh.forEach { (k, v) -> memory.putIfAbsent(k, v) }
            }
        }
    }

    private suspend fun saveDisk() {
        val f = file ?: return
        mutex.withLock {
            runCatching {
                val keep = memory.entries
                    .filter { now() - it.value.at < TTL_MS }
                    .sortedByDescending { it.value.at }
                    .take(MAX_DISK)
                    .associate { it.key to it.value }
                val tmp = File(f.parentFile, "$FILE.tmp")
                tmp.writeText(SponsorBlock.json.encodeToString(serializer, keep))
                tmp.renameTo(f)
            }
        }
    }
}
