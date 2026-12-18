package com.sudhanshu.musicpaglu.playback

import android.content.Context
import android.net.wifi.WifiManager
import androidx.media3.common.Player

/**
 * Keeps the Wi-Fi radio fully awake only while a player that is meant to play
 * is loading from the network.
 *
 * The players used to hold `WAKE_MODE_NETWORK`: a Wi-Fi lock for all the time
 * that a track was meant to play. The buffer fills far ahead, so for most of a
 * song nothing loads, and the radio stayed in its high-power mode for no
 * reason. The players now hold only the CPU lock (`WAKE_MODE_LOCAL`), and this
 * lock covers the loads and the stalls.
 */
internal class StreamWifiLock(context: Context) {
    @Suppress("DEPRECATION")
    private val lock: WifiManager.WifiLock? = runCatching {
        (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)
            ?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Dial:stream")
            ?.apply { setReferenceCounted(false) }
    }.getOrNull()

    /** Holds or lets go of the lock for the state of [players]. */
    fun update(vararg players: Player?) {
        set(players.any { it != null && needsNetwork(it.playWhenReady, it.isLoading, it.playbackState) })
    }

    fun release() = set(false)

    private fun set(held: Boolean) {
        val lock = lock ?: return
        runCatching {
            if (held && !lock.isHeld) lock.acquire()
            else if (!held && lock.isHeld) lock.release()
        }
    }

    companion object {
        /** True while a player meant to play loads, or waits for data. */
        fun needsNetwork(playWhenReady: Boolean, isLoading: Boolean, playbackState: Int): Boolean =
            playWhenReady && (isLoading || playbackState == Player.STATE_BUFFERING)
    }
}
