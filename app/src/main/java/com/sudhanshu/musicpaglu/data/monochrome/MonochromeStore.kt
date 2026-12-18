package com.sudhanshu.musicpaglu.data.monochrome

import android.content.Context
import android.content.SharedPreferences
import com.sudhanshu.musicpaglu.auth.EncryptedPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.File

/**
 * What the Monochrome sync keeps on the device.
 *
 *  - The session token, in its own encrypted file (see [EncryptedPrefs]):
 *    it opens the whole account. The account's email is a plain setting.
 *  - Plain settings: the like sync switch, the time and error of the last
 *    sync, the track ids seen on Monochrome at the last poll, the Spotify
 *    liked ids seen at the last poll, and which YouTube Music playlists were
 *    already copied.
 *  - [links]: which YouTube Music song is which Monochrome track and which
 *    Spotify track, so a song is matched once.
 *  - Backups of the account as Monochrome sent it, before the first write
 *    and before each library copy, under files/monochrome_backups.
 */
internal object MonochromeStore {

    private const val KEY_TOKEN = "token"
    private const val KEY_EMAIL = "email"
    private const val KEY_SIGNED_IN = "signed_in"
    private const val KEY_LIKE_SYNC = "like_sync"
    private const val KEY_SPOTIFY_IN = "spotify_likes_in"
    private const val KEY_LAST_SYNC = "last_sync"
    private const val KEY_LAST_ERROR = "last_error"
    private const val KEY_SEEN = "seen_track_ids"
    private const val KEY_BASELINE = "baseline_done"
    private const val KEY_GOOD_COUNT = "last_good_track_count"
    private const val KEY_FIRST_BACKUP = "first_backup_done"
    private const val KEY_COPIED = "copied_playlists"
    private const val KEY_SPOTIFY_SEEN = "spotify_seen_ids"
    private const val KEY_SPOTIFY_BASELINE = "spotify_baseline_done"
    private const val KEY_PUSH_DONE = "library_copied"

    private lateinit var appContext: Context

    /**
     * Opened on first use, not at launch: each open of an encrypted store is
     * a Keystore round trip, and the first launch must not race the other
     * stores to create the shared master key (see BitChordApplication).
     */
    private val secure: SharedPreferences by lazy {
        EncryptedPrefs.open(appContext, "bitchord_monochrome", "bitchord_monochrome_plain")
    }
    private lateinit var prefs: SharedPreferences
    private lateinit var filesDir: File

    val signedInEmail = MutableStateFlow<String?>(null)
    val likeSync = MutableStateFlow(false)
    val spotifyLikesIn = MutableStateFlow(true)
    val lastSync = MutableStateFlow(0L)
    val lastError = MutableStateFlow("")
    val libraryCopied = MutableStateFlow(false)

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    lateinit var links: MonochromeLinks
        private set

    fun init(context: Context) {
        if (_ready.value) return
        val app = context.applicationContext
        appContext = app
        prefs = app.getSharedPreferences("bitchord_monochrome_state", Context.MODE_PRIVATE)
        filesDir = app.filesDir
        links = MonochromeLinks(File(filesDir, "monochrome_links.json"))
        // The email and the signed-in mark are plain, so the card can show without opening the secure store.
        signedInEmail.value = if (prefs.getBoolean(KEY_SIGNED_IN, false)) prefs.getString(KEY_EMAIL, "").orEmpty() else null
        likeSync.value = prefs.getBoolean(KEY_LIKE_SYNC, false)
        spotifyLikesIn.value = prefs.getBoolean(KEY_SPOTIFY_IN, true)
        lastSync.value = prefs.getLong(KEY_LAST_SYNC, 0L)
        lastError.value = prefs.getString(KEY_LAST_ERROR, "").orEmpty()
        libraryCopied.value = prefs.getBoolean(accountKey(KEY_PUSH_DONE), false)
        _ready.value = true
    }

    val isReady: Boolean get() = _ready.value

    /**
     * A key kept for each account: which playlists were copied stays known
     * across a sign-out, so signing in again does not copy them twice.
     */
    private fun accountKey(key: String) = "$key:${signedInEmail.value.orEmpty().lowercase()}"

    // ---- Account -----------------------------------------------------------

    val token: String?
        get() = if (isReady && signedInEmail.value != null) {
            secure.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
        } else {
            null
        }

    fun signIn(token: String, email: String) {
        secure.edit().putString(KEY_TOKEN, token).commit()
        prefs.edit().putBoolean(KEY_SIGNED_IN, true).putString(KEY_EMAIL, email).apply()
        // A new account starts from its own baseline: nothing seen before it counts.
        prefs.edit()
            .remove(KEY_SEEN).remove(KEY_BASELINE).remove(KEY_GOOD_COUNT)
            .remove(KEY_LAST_ERROR).remove(KEY_FIRST_BACKUP)
            .apply()
        lastError.value = ""
        signedInEmail.value = email
        libraryCopied.value = prefs.getBoolean(accountKey(KEY_PUSH_DONE), false)
    }

    fun setEmail(email: String) {
        prefs.edit().putString(KEY_EMAIL, email).apply()
        signedInEmail.value = email
    }

    fun signOut() {
        secure.edit().remove(KEY_TOKEN).apply()
        prefs.edit()
            .remove(KEY_SIGNED_IN).remove(KEY_EMAIL)
            .remove(KEY_SEEN).remove(KEY_BASELINE).remove(KEY_GOOD_COUNT).remove(KEY_LAST_ERROR)
            .remove(KEY_LAST_SYNC).remove(KEY_LIKE_SYNC)
            .apply()
        signedInEmail.value = null
        likeSync.value = false
        lastSync.value = 0L
        lastError.value = ""
        libraryCopied.value = false
    }

    // ---- Settings and status -----------------------------------------------

    fun setLikeSync(on: Boolean) {
        likeSync.value = on
        // Turned on again later, the sync starts from what is there then.
        prefs.edit().putBoolean(KEY_LIKE_SYNC, on).remove(KEY_BASELINE).remove(KEY_SPOTIFY_BASELINE).apply()
    }

    fun setSpotifyLikesIn(on: Boolean) {
        spotifyLikesIn.value = on
        prefs.edit().putBoolean(KEY_SPOTIFY_IN, on).remove(KEY_SPOTIFY_BASELINE).apply()
    }

    fun setLibraryCopied() {
        libraryCopied.value = true
        prefs.edit().putBoolean(accountKey(KEY_PUSH_DONE), true).apply()
    }

    fun recordSuccess(now: Long = System.currentTimeMillis()) {
        lastSync.value = now
        lastError.value = ""
        prefs.edit().putLong(KEY_LAST_SYNC, now).remove(KEY_LAST_ERROR).apply()
    }

    fun recordError(message: String) {
        lastError.value = message
        prefs.edit().putString(KEY_LAST_ERROR, message).apply()
    }

    // ---- What was seen -----------------------------------------------------

    val baselineDone: Boolean get() = prefs.getBoolean(KEY_BASELINE, false)

    var seenTrackIds: Set<String>
        get() = prefs.getStringSet(KEY_SEEN, emptySet()).orEmpty().toSet()
        set(value) {
            prefs.edit().putStringSet(KEY_SEEN, HashSet(value)).putBoolean(KEY_BASELINE, true).apply()
        }

    fun markSeen(id: String) {
        if (!baselineDone) return
        seenTrackIds = seenTrackIds + id
    }

    fun markUnseen(id: String) {
        if (!baselineDone) return
        seenTrackIds = seenTrackIds - id
    }

    var lastGoodTrackCount: Int
        get() = prefs.getInt(KEY_GOOD_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_GOOD_COUNT, value).apply()

    val spotifyBaselineDone: Boolean get() = prefs.getBoolean(KEY_SPOTIFY_BASELINE, false)

    var spotifySeenIds: Set<String>
        get() = prefs.getStringSet(KEY_SPOTIFY_SEEN, emptySet()).orEmpty().toSet()
        set(value) {
            prefs.edit().putStringSet(KEY_SPOTIFY_SEEN, HashSet(value)).putBoolean(KEY_SPOTIFY_BASELINE, true).apply()
        }

    /** YouTube Music playlist id → the Monochrome playlist id it was copied into. */
    var copiedPlaylists: Map<String, String>
        get() {
            val text = prefs.getString(accountKey(KEY_COPIED), null) ?: return emptyMap()
            val root = runCatching { MonochromeData.json.parseToJsonElement(text) as? JsonObject }.getOrNull()
                ?: return emptyMap()
            return root.mapNotNull { (key, value) ->
                (value as? JsonPrimitive)?.contentOrNull?.let { key to it }
            }.toMap()
        }
        set(value) {
            val text = JsonObject(value.mapValues { JsonPrimitive(it.value) }).toString()
            prefs.edit().putString(accountKey(KEY_COPIED), text).apply()
        }

    // ---- Backups -------------------------------------------------------------

    private val backupDir: File get() = File(filesDir, "monochrome_backups").apply { mkdirs() }

    /**
     * Saves [raw] (a whole `GET /api/sync` answer) before the first write
     * ever. Throws if it cannot be saved, and then nothing is written.
     */
    fun backupBeforeFirstWrite(raw: String) {
        if (prefs.getBoolean(KEY_FIRST_BACKUP, false)) return
        writeBackup("first-write", raw)
        prefs.edit().putBoolean(KEY_FIRST_BACKUP, true).commit()
    }

    /** Saves [raw] before a library copy; the last three of these are kept. */
    fun backupBeforeCopy(raw: String) {
        writeBackup("before-copy", raw)
        backupDir.listFiles { file -> file.name.startsWith("before-copy-") }
            ?.sortedByDescending { it.name }
            ?.drop(3)
            ?.forEach { it.delete() }
    }

    private fun writeBackup(prefix: String, raw: String) {
        val file = File(backupDir, "$prefix-${System.currentTimeMillis()}.json")
        file.writeText(raw)
        if (file.length() == 0L && raw.isNotEmpty()) error("Could not save the Monochrome backup")
    }
}

/**
 * Which YouTube Music song is which Monochrome track and which Spotify track.
 * A small JSON file; every change is written at once.
 */
internal class MonochromeLinks(private val file: File) {

    data class Link(val videoId: String?, val monoId: String?, val spotifyId: String?)

    private val links = mutableListOf<Link>()

    init {
        val text = runCatching { file.readText() }.getOrNull()
        val root = text?.let { runCatching { MonochromeData.json.parseToJsonElement(it) as? JsonArray }.getOrNull() }
        root?.forEach { element ->
            val row = element as? JsonObject ?: return@forEach
            fun field(name: String) = (row[name] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            links += Link(field("yt"), field("mono"), field("sp"))
        }
    }

    @Synchronized
    fun monoFor(videoId: String): String? = links.firstOrNull { it.videoId == videoId }?.monoId

    @Synchronized
    fun videoFor(monoId: String): String? = links.firstOrNull { it.monoId == monoId }?.videoId

    @Synchronized
    fun videoForSpotify(spotifyId: String): String? = links.firstOrNull { it.spotifyId == spotifyId }?.videoId

    @Synchronized
    fun monoForSpotify(spotifyId: String): String? = links.firstOrNull { it.spotifyId == spotifyId }?.monoId

    /** Records that these ids are one song; a null id adds nothing to what is known. */
    @Synchronized
    fun link(videoId: String?, monoId: String?, spotifyId: String? = null) {
        val index = links.indexOfFirst {
            (videoId != null && it.videoId == videoId) ||
                (monoId != null && it.monoId == monoId) ||
                (spotifyId != null && it.spotifyId == spotifyId)
        }
        if (index >= 0) {
            val old = links[index]
            links[index] = Link(videoId ?: old.videoId, monoId ?: old.monoId, spotifyId ?: old.spotifyId)
        } else {
            links += Link(videoId, monoId, spotifyId)
        }
        save()
    }

    private fun save() {
        val array = JsonArray(links.map { link ->
            JsonObject(buildMap {
                link.videoId?.let { put("yt", JsonPrimitive(it)) }
                link.monoId?.let { put("mono", JsonPrimitive(it)) }
                link.spotifyId?.let { put("sp", JsonPrimitive(it)) }
            })
        })
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(array.toString())
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        }
    }
}
