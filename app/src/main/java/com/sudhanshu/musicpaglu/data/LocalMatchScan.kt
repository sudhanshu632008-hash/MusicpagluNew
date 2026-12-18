package com.sudhanshu.musicpaglu.data

import android.content.Context
import android.content.SharedPreferences
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * The scan that matches every file on the device to its song on YouTube
 * Music ([LocalLinks]), started from Settings.
 *
 * A file whose song is found is linked at once. A file whose nearest song
 * has one part in doubt (a different run time, artist, version or title) is
 * not linked: it goes on the [unsure] list, which the listener goes through
 * after the scan, accepting or refusing each one. The list is kept, so it
 * is still there the next time the app opens.
 *
 * The scan runs on its own scope, not the screen's: leaving Settings does
 * not stop it. One file at a time, with a short wait between two, so
 * YouTube Music is not asked hundreds of times in a second.
 */
object LocalMatchScan {
    /** A file and the song that may be it, with what is in doubt. */
    data class Unsure(
        /** The file's key in [LocalLinks]. */
        val key: String,
        val file: Song,
        val candidate: Song,
        val doubt: TrackMatcher.Doubt,
    )

    data class State(
        val running: Boolean = false,
        /** Files looked up so far in this scan, and how many there are. */
        val checked: Int = 0,
        val total: Int = 0,
        /** Files this scan linked. */
        val matched: Int = 0,
        /** A scan has ended in this run of the app, so its result can be shown. */
        val finished: Boolean = false,
        /** The scan stopped because YouTube Music did not answer. */
        val failed: Boolean = false,
        /** The app may not read the music files, so there was nothing to scan. */
        val noAccess: Boolean = false,
    )

    private const val PREF_NAME = "local_match_scan"
    private const val KEY_UNSURE = "unsure"
    private const val KEY_REFUSED = "refused"

    /** Between two files. */
    private const val PAUSE_MS = 200L

    /** This many searches in a row with no answer end the scan. */
    private const val FAILURES_TO_STOP = 5

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _unsure = MutableStateFlow<List<Unsure>>(emptyList())

    /** The matches to check, oldest first. */
    val unsure: StateFlow<List<Unsure>> = _unsure.asStateFlow()

    /** Files whose offered song the listener refused: not offered again. */
    private var refused: Set<String> = emptySet()

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = p
        refused = p.getStringSet(KEY_REFUSED, null).orEmpty().toSet()
        _unsure.value = runCatching { read(p.getString(KEY_UNSURE, null)) }.getOrDefault(emptyList())
            // Linked by hand since: no longer in doubt.
            .filter { LocalLinks.links.value[it.key] == null }
    }

    /** Starts a scan of every file with no link. Does nothing while one runs. */
    fun start(context: Context) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        // With no access the file list is empty, which would read as a
        // finished scan that found nothing.
        if (!LocalMediaRepository.hasStoragePermission(app)) {
            _state.value = State(finished = true, noAccess = true)
            return
        }
        _state.value = State(running = true)
        job = scope.launch {
            val files = LocalMediaRepository.getLocalMusic(app).filter { file ->
                val key = LocalLinks.keyOf(file)
                key != null && LocalLinks.linkFor(file) == null && key !in refused
            }
            var failed = false
            try {
                _state.value = State(running = true, total = files.size)
                var matched = 0
                var failuresInARow = 0
                for ((index, file) in files.withIndex()) {
                    val key = LocalLinks.keyOf(file) ?: continue
                    when (val result = LocalLinks.lookUp(file)) {
                        is LocalLinks.Lookup.Matched -> {
                            matched++
                            failuresInARow = 0
                            settled(key)
                        }
                        is LocalLinks.Lookup.Unsure -> {
                            failuresInARow = 0
                            // On the list at once, so a scan that is stopped keeps what it found.
                            setUnsure(
                                _unsure.value.filterNot { it.key == key } +
                                    Unsure(key, file, result.candidate, result.doubt),
                            )
                        }
                        LocalLinks.Lookup.None -> failuresInARow = 0
                        LocalLinks.Lookup.Failed -> failuresInARow++
                    }
                    ensureActive()
                    _state.value = State(running = true, checked = index + 1, total = files.size, matched = matched)
                    if (failuresInARow >= FAILURES_TO_STOP) {
                        failed = true
                        break
                    }
                    delay(PAUSE_MS)
                }
            } finally {
                // The one place a scan ends, stopped or not: its last count stays to be read.
                _state.value = _state.value.copy(running = false, finished = true, failed = failed)
            }
        }
    }

    /** Stops the scan. What it linked and found so far stays. */
    fun stop() {
        job?.cancel()
    }

    /** It is the same song: the file is linked to the offered one. */
    suspend fun accept(item: Unsure) {
        LocalLinks.link(item.file, LocalLinks.withIds(item.candidate))
        setUnsure(_unsure.value.filterNot { it.key == item.key })
    }

    /** It is not: taken off the list, and not offered by a later scan. */
    fun refuse(item: Unsure) {
        refused = refused + item.key
        prefs?.edit()?.putStringSet(KEY_REFUSED, refused)?.apply()
        setUnsure(_unsure.value.filterNot { it.key == item.key })
    }

    /** Off the list with no verdict: the file was linked by hand. */
    fun settled(key: String) {
        if (_unsure.value.none { it.key == key }) return
        setUnsure(_unsure.value.filterNot { it.key == key })
    }

    private fun setUnsure(items: List<Unsure>) {
        _unsure.value = items
        prefs?.edit()?.putString(KEY_UNSURE, write(items))?.apply()
    }

    private fun write(items: List<Unsure>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("k", item.key)
                    .put("d", item.doubt.name)
                    .put("f", songJson(item.file))
                    .put("c", songJson(item.candidate)),
            )
        }
        return array.toString()
    }

    private fun read(raw: String?): List<Unsure> {
        raw ?: return emptyList()
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val doubt = runCatching { TrackMatcher.Doubt.valueOf(obj.getString("d")) }.getOrNull() ?: continue
                add(Unsure(obj.getString("k"), songOf(obj.getJSONObject("f")), songOf(obj.getJSONObject("c")), doubt))
            }
        }
    }

    // Only what the list shows and what a link needs: a file's key is its uri.
    private fun songJson(song: Song): JSONObject = JSONObject()
        .put("id", song.videoId)
        .put("t", song.title)
        .put("a", song.artist)
        .putOpt("d", song.durationText)
        .putOpt("th", song.thumbnailUrl)
        .putOpt("al", song.albumName)
        .putOpt("ali", song.albumId)
        .putOpt("ari", song.artistId)
        .putOpt("u", song.localUri)

    private fun songOf(obj: JSONObject): Song = Song(
        videoId = obj.getString("id"),
        title = obj.getString("t"),
        artist = obj.optString("a"),
        durationText = obj.optString("d").takeIf { it.isNotEmpty() },
        thumbnailUrl = obj.optString("th").takeIf { it.isNotEmpty() },
        albumName = obj.optString("al").takeIf { it.isNotEmpty() },
        albumId = obj.optString("ali").takeIf { it.isNotEmpty() },
        artistId = obj.optString("ari").takeIf { it.isNotEmpty() },
        localUri = obj.optString("u").takeIf { it.isNotEmpty() },
    )
}
