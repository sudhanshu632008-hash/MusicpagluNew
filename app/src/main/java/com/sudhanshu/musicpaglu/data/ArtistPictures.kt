package com.sudhanshu.musicpaglu.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The artists' own pictures for the library's Artists lists, which are made
 * from the songs and so had only an album cover to show for each artist.
 *
 * Looked up on YouTube Music by the artist's exact name, signed out, only for
 * the rows on screen and a couple at a time; kept on the device, an artist
 * with no exact match too, so each name is asked about once.
 */
object ArtistPictures {
    private const val PREFS = "artist_pictures"

    /** By [keyOf] name: the picture's address, or "" for an artist YouTube Music has none for. Observed. */
    private val known = mutableStateMapOf<String, String>()
    private val asking = HashSet<String>()
    private val gate = Semaphore(2)
    private var loaded = false

    internal fun keyOf(name: String): String = name.trim().lowercase(Locale.ROOT)

    internal fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.forEach { (key, value) ->
            if (value is String) known[key] = value
        }
    }

    /** The picture known for [name]: its address, "" for none, null while not yet asked. */
    fun cached(name: String): String? = known[keyOf(name)]

    internal suspend fun fetch(context: Context, name: String) {
        val key = keyOf(name)
        if (key.isEmpty() || key in known || !synchronized(asking) { asking.add(key) }) return
        try {
            gate.withPermit {
                // A failed request is asked again another time; an answer of none is kept.
                val result = YtMusicRepository.artistPicture(name)
                if (result.isFailure) return@withPermit
                val answer = result.getOrNull().orEmpty()
                known[key] = answer
                withContext(Dispatchers.IO) {
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, answer).apply()
                }
            }
        } finally {
            synchronized(asking) { asking.remove(key) }
        }
    }

    /** What a row shows for [name]: the artist's own picture where known, else [fallback] (a cover of theirs). Pure. */
    internal fun shown(picture: String?, fallback: String?): String? = picture?.takeIf { it.isNotEmpty() } ?: fallback
}

/**
 * The artist's own picture for a library row, asked for while the row is on
 * screen; [fallback] (one of their covers) until it comes, and where YouTube
 * Music has no artist of that exact name.
 */
@Composable
fun rememberArtistPicture(name: String, fallback: String?): String? {
    val context = LocalContext.current.applicationContext
    val picture = ArtistPictures.cached(name)
    LaunchedEffect(name) {
        if (ArtistPictures.cached(name) == null) {
            ArtistPictures.ensureLoaded(context)
            if (ArtistPictures.cached(name) == null) ArtistPictures.fetch(context, name)
        }
    }
    return ArtistPictures.shown(picture, fallback)
}
