package com.sudhanshu.musicpaglu.jellyfin

import org.junit.Test

/**
 * Keeps [FakeJellyfinServer] up for a look at the app on a device, through
 * `adb reverse tcp:8096 tcp:<port>`. Does nothing unless the environment has
 * DIAL_FAKE_JELLYFIN_PORT (and DIAL_FAKE_JELLYFIN_HOLD_S, seconds, 600 by
 * default), so a normal test run passes straight through.
 */
class FakeJellyfinServerHold {
    @Test
    fun holdForADevice() {
        val port = System.getenv("DIAL_FAKE_JELLYFIN_PORT")?.toIntOrNull() ?: return
        val seconds = System.getenv("DIAL_FAKE_JELLYFIN_HOLD_S")?.toLongOrNull() ?: 600L
        FakeJellyfinServer(songCount = 12).start(port).use { server ->
            println("Fake Jellyfin at ${server.base} for $seconds s (user ${FakeJellyfinServer.USER} / ${FakeJellyfinServer.PASSWORD})")
            Thread.sleep(seconds * 1000)
            println("Requests: " + server.requests.joinToString { "${it.method} ${it.requestUrl?.encodedPath}" })
        }
    }
}
