package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.ui.screens.PlaylistKind
import com.sudhanshu.musicpaglu.ui.screens.playlistKindOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistKindTest {
    @Test
    fun `each page id names its source`() {
        assertEquals(PlaylistKind.YOUTUBE_MUSIC, playlistKindOf("VLPL123"))
        assertEquals(PlaylistKind.YOUTUBE_MUSIC, playlistKindOf("VLLM"))
        assertEquals(PlaylistKind.SPOTIFY, playlistKindOf("spotify:playlist:abc"))
        assertEquals(PlaylistKind.PLEX, playlistKindOf("local:plexlist:42"))
        assertEquals(PlaylistKind.JELLYFIN, playlistKindOf("local:jellyfinlist:abc"))
        assertEquals(PlaylistKind.LOCAL, playlistKindOf("local:offline:liked"))
        assertEquals(PlaylistKind.LOCAL, playlistKindOf("local:playlist:sp_local_1"))
        assertEquals(PlaylistKind.DOWNLOADED, playlistKindOf("local:playlist:VLPL123"))
    }

    @Test
    fun `a synced playlist says so wherever it is from`() {
        assertEquals(PlaylistKind.SYNCED, playlistKindOf("VLPL123", synced = true))
        assertEquals(PlaylistKind.SYNCED, playlistKindOf("spotify:playlist:abc", synced = true))
    }

    @Test
    fun `a page of no known source keeps the plain word`() {
        assertNull(playlistKindOf("local:downloads"))
    }
}
