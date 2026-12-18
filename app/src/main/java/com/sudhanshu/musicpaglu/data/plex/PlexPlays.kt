package com.sudhanshu.musicpaglu.data.plex

import com.sudhanshu.musicpaglu.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Tells the Plex server a song of its was played, so its play count and
 * "recently played" agree with Dial. Called by
 * [com.sudhanshu.musicpaglu.data.stats.ListeningRecorder] at the moment it counts
 * a play (half the song, or four minutes), the rule the scrobblers use too.
 */
object PlexPlays {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun onPlayed(song: Song) {
        val (server, ratingKey) = PlexConfig.parseUri(song.localUri ?: return) ?: return
        if (server != PlexStore.serverId) return
        scope.launch { runCatching { PlexApi.scrobble(ratingKey) } }
    }
}
