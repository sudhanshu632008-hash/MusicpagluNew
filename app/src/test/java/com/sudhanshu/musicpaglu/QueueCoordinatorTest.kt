package com.sudhanshu.musicpaglu

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.sudhanshu.musicpaglu.data.model.PlaybackSourceType
import com.sudhanshu.musicpaglu.data.model.QueueTier
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.playback.QueueCoordinator
import com.sudhanshu.musicpaglu.playback.QueueCoordinator.asQueueEntry
import com.sudhanshu.musicpaglu.playback.QueueShuffle
import com.sudhanshu.musicpaglu.playback.QueueSource
import com.sudhanshu.musicpaglu.playback.QueueTimeline
import com.sudhanshu.musicpaglu.playback.queueEntryId
import com.sudhanshu.musicpaglu.playback.queueTier
import com.sudhanshu.musicpaglu.playback.toMediaItem
import com.sudhanshu.musicpaglu.playback.canonicalIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Proxy

class QueueCoordinatorTest {

    private fun testSong(
        id: String,
        tier: QueueTier = QueueTier.CONTEXT,
        entryId: String? = null,
        source: String? = null,
    ) = Song(
        videoId = id,
        title = "Title $id",
        artist = "Artist $id",
        thumbnailUrl = null,
        queueTier = tier,
        queueEntryId = entryId,
        playbackSource = source,
    )

    private fun createFakePlayer(
        items: MutableList<MediaItem>,
        currentIndex: () -> Int = { 0 },
    ): Player {
        return Proxy.newProxyInstance(
            Player::class.java.classLoader,
            arrayOf(Player::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getCurrentMediaItemIndex" -> currentIndex()
                "getMediaItemCount" -> items.size
                "getMediaItemAt" -> items[args[0] as Int]
                "getCurrentMediaItem" -> items.getOrNull(currentIndex())
                "removeMediaItem" -> {
                    val index = args[0] as Int
                    items.removeAt(index)
                    null
                }
                "removeMediaItems" -> {
                    val from = args[0] as Int
                    val to = args[1] as Int
                    for (i in (to - 1) downTo from) {
                        items.removeAt(i)
                    }
                    null
                }
                else -> null
            }
        } as Player
    }

    @Test
    fun `asQueueEntry generates unique immutable entryId if null`() {
        val song = testSong("song1")
        val entry = song.asQueueEntry(QueueTier.USER_QUEUE)

        assertNotNull(entry.queueEntryId)
        assertEquals(QueueTier.USER_QUEUE, entry.queueTier)
    }

    @Test
    fun `asQueueEntry preserves existing entryId immutably`() {
        val song = testSong("song1", entryId = "entry-123")
        val entry = song.asQueueEntry(QueueTier.CONTEXT)

        assertEquals("entry-123", entry.queueEntryId)
        assertEquals(QueueTier.CONTEXT, entry.queueTier)
    }

    @Test
    fun `buildContextQueue preserves sequential order, user queue behind selected, and sets correct startIndex`() {
        // Current timeline: [Track 0 (playing)] + [User Q 1] + [User Q 2] + [Old Autoplay]
        val userQ1 = testSong("u1", tier = QueueTier.USER_QUEUE, entryId = "entry-u1")
        val userQ2 = testSong("u2", tier = QueueTier.USER_QUEUE, entryId = "entry-u2")
        val currentTimeline = listOf(
            testSong("now", tier = QueueTier.CONTEXT),
            userQ1,
            userQ2,
            testSong("old-auto", tier = QueueTier.AUTOPLAY),
        )

        val albumSongs = listOf(
            testSong("album-1"),
            testSong("album-2"),
            testSong("album-3"),
        )

        val result = QueueCoordinator.buildContextQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            newContextSongs = albumSongs,
            selectedIndex = 1, // User tapped album-2 (middle track)
            contextSource = QueueSource("Abbey Road", PlaybackSourceType.BROWSE, "album-id"),
        )

        // Expected: [album-1] (preceding) + [album-2] (selected) + [userQ1, userQ2] + [album-3] (following)
        // startIndex = 1 (album-2)
        assertEquals(1, result.startIndex)
        assertEquals(5, result.timeline.size)

        assertEquals("album-1", result.timeline[0].videoId)
        assertEquals(QueueTier.CONTEXT, result.timeline[0].queueTier)
        assertEquals("Abbey Road", result.timeline[0].playbackSource)

        assertEquals("album-2", result.timeline[1].videoId)
        assertEquals(QueueTier.CONTEXT, result.timeline[1].queueTier)
        assertEquals("Abbey Road", result.timeline[1].playbackSource)

        assertEquals("u1", result.timeline[2].videoId)
        assertEquals("entry-u1", result.timeline[2].queueEntryId)
        assertEquals(QueueTier.USER_QUEUE, result.timeline[2].queueTier)

        assertEquals("u2", result.timeline[3].videoId)
        assertEquals("entry-u2", result.timeline[3].queueEntryId)
        assertEquals(QueueTier.USER_QUEUE, result.timeline[3].queueTier)

        assertEquals("album-3", result.timeline[4].videoId)
        assertEquals(QueueTier.CONTEXT, result.timeline[4].queueTier)
        assertEquals("Abbey Road", result.timeline[4].playbackSource)
    }

    @Test
    fun `buildContextQueue starting from first track has startIndex 0 and empty preceding context`() {
        val userQ = testSong("u1", tier = QueueTier.USER_QUEUE, entryId = "entry-u1")
        val currentTimeline = listOf(testSong("now"), userQ)
        val albumSongs = listOf(testSong("album-1"), testSong("album-2"), testSong("album-3"))

        val result = QueueCoordinator.buildContextQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            newContextSongs = albumSongs,
            selectedIndex = 0,
            contextSource = QueueSource("Abbey Road", PlaybackSourceType.BROWSE, "album-id"),
        )

        assertEquals(0, result.startIndex)
        assertEquals(listOf("album-1", "u1", "album-2", "album-3"), result.timeline.map { it.videoId })
    }

    @Test
    fun `buildContextQueue starting from last track has startIndex at last context item and empty following context`() {
        val userQ = testSong("u1", tier = QueueTier.USER_QUEUE, entryId = "entry-u1")
        val currentTimeline = listOf(testSong("now"), userQ)
        val albumSongs = listOf(testSong("album-1"), testSong("album-2"), testSong("album-3"))

        val result = QueueCoordinator.buildContextQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            newContextSongs = albumSongs,
            selectedIndex = 2, // Last track
            contextSource = QueueSource("Abbey Road", PlaybackSourceType.BROWSE, "album-id"),
        )

        assertEquals(2, result.startIndex)
        assertEquals(listOf("album-1", "album-2", "album-3", "u1"), result.timeline.map { it.videoId })
    }

    @Test
    fun `buildContextQueue with empty user queue preserves exact context order`() {
        val currentTimeline = listOf(testSong("now", tier = QueueTier.CONTEXT))
        val albumSongs = listOf(testSong("album-1"), testSong("album-2"), testSong("album-3"))

        val result = QueueCoordinator.buildContextQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            newContextSongs = albumSongs,
            selectedIndex = 1,
            contextSource = QueueSource("Abbey Road", PlaybackSourceType.BROWSE, "album-id"),
        )

        assertEquals(1, result.startIndex)
        assertEquals(listOf("album-1", "album-2", "album-3"), result.timeline.map { it.videoId })
    }

    @Test
    fun `buildContextQueue handles empty context and out of bounds selectedIndex safely`() {
        val emptyResult = QueueCoordinator.buildContextQueue(
            currentTimeline = emptyList(),
            currentIndex = -1,
            newContextSongs = emptyList(),
            selectedIndex = 0,
            contextSource = QueueSource("Empty", PlaybackSourceType.BROWSE),
        )
        assertEquals(0, emptyResult.startIndex)
        assertEquals(emptyList<Song>(), emptyResult.timeline)

        val albumSongs = listOf(testSong("album-1"), testSong("album-2"))
        val underflow = QueueCoordinator.buildContextQueue(
            currentTimeline = emptyList(),
            currentIndex = -1,
            newContextSongs = albumSongs,
            selectedIndex = -10,
            contextSource = QueueSource("Test", PlaybackSourceType.BROWSE),
        )
        assertEquals(0, underflow.startIndex)
        assertEquals("album-1", underflow.timeline[0].videoId)

        val overflow = QueueCoordinator.buildContextQueue(
            currentTimeline = emptyList(),
            currentIndex = -1,
            newContextSongs = albumSongs,
            selectedIndex = 50,
            contextSource = QueueSource("Test", PlaybackSourceType.BROWSE),
        )
        assertEquals(1, overflow.startIndex)
        assertEquals("album-2", overflow.timeline[1].videoId)
    }

    @Test
    fun `buildOneOffQueue preserves upcoming user queue behind tapped song`() {
        val userQ = testSong("u1", tier = QueueTier.USER_QUEUE, entryId = "entry-u1")
        val currentTimeline = listOf(
            testSong("now", tier = QueueTier.CONTEXT),
            userQ,
            testSong("old-auto", tier = QueueTier.AUTOPLAY),
        )

        val searchHit = testSong("search-song")
        val result = QueueCoordinator.buildOneOffQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            tappedSong = searchHit,
            source = QueueSource("Search", PlaybackSourceType.SEARCH),
        )

        assertEquals(2, result.size)
        assertEquals("search-song", result[0].videoId)
        assertEquals(QueueTier.CONTEXT, result[0].queueTier)
        assertEquals("Search", result[0].playbackSource)

        assertEquals("u1", result[1].videoId)
        assertEquals("entry-u1", result[1].queueEntryId)
        assertEquals(QueueTier.USER_QUEUE, result[1].queueTier)
    }

    @Test
    fun `findUserQueueInsertionIndex for playNext inserts at currentIndex + 1`() {
        val timeline = listOf(
            testSong("song0"),
            testSong("u1", tier = QueueTier.USER_QUEUE),
            testSong("c1", tier = QueueTier.CONTEXT),
        )

        val index = QueueCoordinator.findUserQueueInsertionIndex(timeline, currentIndex = 0, isNext = true)
        assertEquals(1, index)
    }

    @Test
    fun `findUserQueueInsertionIndex for addToQueue inserts after last user queue item`() {
        val timeline = listOf(
            testSong("song0"),
            testSong("u1", tier = QueueTier.USER_QUEUE),
            testSong("u2", tier = QueueTier.USER_QUEUE),
            testSong("c1", tier = QueueTier.CONTEXT),
            testSong("a1", tier = QueueTier.AUTOPLAY),
        )

        val index = QueueCoordinator.findUserQueueInsertionIndex(timeline, currentIndex = 0, isNext = false)
        assertEquals(3, index) // Ahead of c1
    }

    @Test
    fun `findUserQueueInsertionIndex for addToQueue with no user queue inserts ahead of context`() {
        val timeline = listOf(
            testSong("song0"),
            testSong("c1", tier = QueueTier.CONTEXT),
            testSong("c2", tier = QueueTier.CONTEXT),
        )

        val index = QueueCoordinator.findUserQueueInsertionIndex(timeline, currentIndex = 0, isNext = false)
        assertEquals(1, index) // Ahead of c1
    }

    @Test
    fun `clearUserQueue removes only USER_QUEUE items after currentIndex`() {
        val songs = listOf(
            testSong("playing", tier = QueueTier.CONTEXT),
            testSong("u1", tier = QueueTier.USER_QUEUE),
            testSong("u2", tier = QueueTier.USER_QUEUE),
            testSong("c1", tier = QueueTier.CONTEXT),
            testSong("a1", tier = QueueTier.AUTOPLAY),
        )
        val items = songs.map { it.toMediaItem() }.toMutableList()
        val player = createFakePlayer(items, currentIndex = { 0 })

        QueueCoordinator.clearUserQueue(player, tierAt(songs, items))

        assertEquals(3, items.size)
        assertEquals("playing", items[0].mediaId)
        assertEquals("c1", items[1].mediaId)
        assertEquals("a1", items[2].mediaId)
    }

    @Test
    fun `clearUserQueue leaves a hand-queued row that is not directly under the playing one`() {
        // u0 has played, and u2 stands among the album's rows: neither is "Next in queue".
        val songs = listOf(
            testSong("u0", tier = QueueTier.USER_QUEUE),
            testSong("playing", tier = QueueTier.CONTEXT),
            testSong("u1", tier = QueueTier.USER_QUEUE),
            testSong("c1", tier = QueueTier.CONTEXT),
            testSong("u2", tier = QueueTier.USER_QUEUE),
            testSong("c2", tier = QueueTier.CONTEXT),
        )
        val items = songs.map { it.toMediaItem() }.toMutableList()
        val player = createFakePlayer(items, currentIndex = { 1 })

        QueueCoordinator.clearUserQueue(player, tierAt(songs, items))

        assertEquals(listOf("u0", "playing", "c1", "u2", "c2"), items.map { it.mediaId })
    }

    @Test
    fun `nextInQueueCount counts only the hand-queued rows directly under the playing one`() {
        val u = QueueTier.USER_QUEUE
        val c = QueueTier.CONTEXT
        val a = QueueTier.AUTOPLAY
        assertEquals(2, QueueTimeline.nextInQueueCount(listOf(c, u, u, c, u, a), currentIndex = 0))
        assertEquals(0, QueueTimeline.nextInQueueCount(listOf(c, c, u, c), currentIndex = 0))
        assertEquals(0, QueueTimeline.nextInQueueCount(listOf(u, c), currentIndex = 1))
        assertEquals(listOf(1, 2), QueueTimeline.upcomingUserQueueIndices(listOf(c, u, u, c, u, a), currentIndex = 0))
        assertEquals(emptyList<Int>(), QueueTimeline.upcomingUserQueueIndices(listOf(c, c, u), currentIndex = 0))
    }

    @Test
    fun `buildContextQueue produces identical queue semantics for Album and Playlist`() {
        val userQ = testSong("u1", tier = QueueTier.USER_QUEUE, entryId = "entry-u1")
        val currentTimeline = listOf(testSong("current", tier = QueueTier.CONTEXT), userQ)

        val trackSet = listOf(
            testSong("track-1"),
            testSong("track-2"),
            testSong("track-3"),
            testSong("track-4"),
            testSong("track-5"),
        )

        val albumSource = QueueSource("Abbey Road", PlaybackSourceType.BROWSE, "album-123")
        val playlistSource = QueueSource("Classic Rock", PlaybackSourceType.BROWSE, "playlist-456")

        val albumResult = QueueCoordinator.buildContextQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            newContextSongs = trackSet,
            selectedIndex = 2, // Track 3 tapped
            contextSource = albumSource,
        )

        val playlistResult = QueueCoordinator.buildContextQueue(
            currentTimeline = currentTimeline,
            currentIndex = 0,
            newContextSongs = trackSet,
            selectedIndex = 2, // Track 3 tapped
            contextSource = playlistSource,
        )

        // Queue semantics must be identical
        assertEquals(albumResult.startIndex, playlistResult.startIndex)
        assertEquals(albumResult.timeline.size, playlistResult.timeline.size)
        assertEquals(
            albumResult.timeline.map { it.videoId },
            playlistResult.timeline.map { it.videoId },
        )
        assertEquals(
            albumResult.timeline.map { it.queueTier },
            playlistResult.timeline.map { it.queueTier },
        )

        // Verify entry identity semantics
        albumResult.timeline.forEach { assertNotNull(it.queueEntryId) }
        playlistResult.timeline.forEach { assertNotNull(it.queueEntryId) }

        // Source-specific fields reflect their respective collection sources
        assertEquals(List(5) { "Abbey Road" }, albumResult.timeline.filter { it.queueTier == QueueTier.CONTEXT }.map { it.playbackSource })
        assertEquals(List(5) { "Classic Rock" }, playlistResult.timeline.filter { it.queueTier == QueueTier.CONTEXT }.map { it.playbackSource })
    }

    @Test
    fun `shuffledStartingOrder produces identical queue semantics for Album and Playlist`() {
        val tracks = listOf(
            testSong("t1", tier = QueueTier.CONTEXT),
            testSong("t2", tier = QueueTier.CONTEXT),
            testSong("t3", tier = QueueTier.CONTEXT),
            testSong("u1", tier = QueueTier.USER_QUEUE),
            testSong("a1", tier = QueueTier.AUTOPLAY),
        )

        val albumTimeline = tracks.map { it.copy(playbackSource = "Album A", playbackSourceId = "alb-1") }
        val playlistTimeline = tracks.map { it.copy(playbackSource = "Playlist B", playbackSourceId = "pl-2") }

        val albumShuffled = QueueTimeline.shuffledStartingOrder(albumTimeline, startIndex = 1)
        val playlistShuffled = QueueTimeline.shuffledStartingOrder(playlistTimeline, startIndex = 1)

        // Selected track (t2) leads at index 0 for both
        assertEquals("t2", albumShuffled[0].videoId)
        assertEquals("t2", playlistShuffled[0].videoId)

        // User queue item pinned at index 1 for both
        assertEquals("u1", albumShuffled[1].videoId)
        assertEquals("u1", playlistShuffled[1].videoId)

        // Context items present in indices 2..3 for both
        assertEquals(setOf("t1", "t3"), albumShuffled.subList(2, 4).map { it.videoId }.toSet())
        assertEquals(setOf("t1", "t3"), playlistShuffled.subList(2, 4).map { it.videoId }.toSet())

        // Autoplay at index 4 for both
        assertEquals("a1", albumShuffled[4].videoId)
        assertEquals("a1", playlistShuffled[4].videoId)

        // Size and tiers match identically
        assertEquals(albumShuffled.map { it.queueTier }, playlistShuffled.map { it.queueTier })
    }

    @Test
    fun `mid-playback shuffle restoration behaves identically for Album and Playlist`() {
        val originalIds = listOf("track-1", "track-2", "track-3", "track-4", "track-5")
        // Playing at track-2, remaining upcoming unplayed tracks are track-3, track-4, track-5
        // Shuffled order of upcoming:
        val upcomingShuffled = listOf("track-5", "track-3", "track-4")

        val albumRestoredIndices = QueueShuffle.restoreOrder(upcomingShuffled, originalIds, "track-2")
        val playlistRestoredIndices = QueueShuffle.restoreOrder(upcomingShuffled, originalIds, "track-2")

        // Both restore to the exact same relative indices [1, 2, 0] corresponding to track-3, track-4, track-5
        assertEquals(albumRestoredIndices, playlistRestoredIndices)
        val restoredIds = albumRestoredIndices.map { upcomingShuffled[it] }
        assertEquals(listOf("track-3", "track-4", "track-5"), restoredIds)
    }

    @Test
    fun `duplicate track restore resolves identically regardless of collection source`() {
        // Deluxe album with reprise or playlist with duplicate track
        val originalWithDuplicates = listOf("song-A", "song-B", "song-A", "song-C")
        val upcomingShuffled = listOf("song-C", "song-A", "song-B", "song-A")

        val restored = QueueShuffle.restoreOrder(upcomingShuffled, originalWithDuplicates)
        val restoredIds = restored.map { upcomingShuffled[it] }

        // FIFO resolution restores first song-A, then song-B, second song-A, then song-C
        assertEquals(listOf("song-A", "song-B", "song-A", "song-C"), restoredIds)
    }

    @Test
    fun `album and playlist context queues maintain identical shuffle session invariants`() {
        val tracks = listOf(
            testSong("song-A", tier = QueueTier.CONTEXT, entryId = "e-A1"),
            testSong("song-B", tier = QueueTier.CONTEXT, entryId = "e-B"),
            testSong("song-A", tier = QueueTier.CONTEXT, entryId = "e-A2"), // duplicate
            testSong("song-C", tier = QueueTier.CONTEXT, entryId = "e-C"),
        )
        val albumResult = QueueCoordinator.buildContextQueue(
            currentTimeline = emptyList(),
            currentIndex = 0,
            newContextSongs = tracks,
            selectedIndex = 0,
            contextSource = QueueSource("Album Deluxe", PlaybackSourceType.BROWSE, "alb-1"),
        )
        val playlistResult = QueueCoordinator.buildContextQueue(
            currentTimeline = emptyList(),
            currentIndex = 0,
            newContextSongs = tracks,
            selectedIndex = 0,
            contextSource = QueueSource("My Playlist", PlaybackSourceType.QUEUE, "pl-1"),
        )

        // Structure matches identically
        assertEquals(albumResult.startIndex, playlistResult.startIndex)
        assertEquals(albumResult.timeline.size, playlistResult.timeline.size)
        assertEquals(albumResult.timeline.map { it.videoId }, playlistResult.timeline.map { it.videoId })
        assertEquals(albumResult.timeline.map { it.queueTier }, playlistResult.timeline.map { it.queueTier })

        // Both duplicate occurrences retain distinct queueEntryIds
        assertNotEquals(albumResult.timeline[0].queueEntryId, albumResult.timeline[2].queueEntryId)
        assertNotEquals(playlistResult.timeline[0].queueEntryId, playlistResult.timeline[2].queueEntryId)
    }

    @Before
    fun setUp() {
        val editor = Proxy.newProxyInstance(
            android.content.SharedPreferences.Editor::class.java.classLoader,
            arrayOf(android.content.SharedPreferences.Editor::class.java),
        ) { proxy, method, _ ->
            if (method.returnType == android.content.SharedPreferences.Editor::class.java) proxy else null
        }
        val prefs = Proxy.newProxyInstance(
            android.content.SharedPreferences::class.java.classLoader,
            arrayOf(android.content.SharedPreferences::class.java),
        ) { _, method, _ ->
            if (method.name == "edit") editor else null
        } as android.content.SharedPreferences
        val field = com.sudhanshu.musicpaglu.data.settings.AppSettings::class.java.getDeclaredField("prefs")
        field.isAccessible = true
        field.set(com.sudhanshu.musicpaglu.data.settings.AppSettings, prefs)

        QueueShuffle.setEnabled(false)
        QueueShuffle.canonicalContext = emptyList()
    }

    private class TestPlayer(
        val items: MutableList<MediaItem>,
        var activeIndex: Int = 0,
        var repeatMode: Int = Player.REPEAT_MODE_OFF,
    ) {
        var seekCallCount = 0
        /** setMediaItems or replaceMediaItems: any edit to the queue's contents. */
        var queueEditCallCount = 0

        val player: Player = Proxy.newProxyInstance(
            Player::class.java.classLoader,
            arrayOf(Player::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getCurrentMediaItemIndex" -> activeIndex
                "getMediaItemCount" -> items.size
                "getMediaItemAt" -> items[args[0] as Int]
                "getCurrentMediaItem" -> items.getOrNull(activeIndex)
                "getCurrentPosition" -> 0L
                "getDuration" -> 180000L
                "isPlaying" -> false
                "getPlaybackState" -> Player.STATE_READY
                "hasPreviousMediaItem" -> activeIndex > 0
                "hasNextMediaItem" -> activeIndex < items.size - 1 || repeatMode == Player.REPEAT_MODE_ALL
                "seekToPreviousMediaItem" -> {
                    if (activeIndex > 0) activeIndex--
                    null
                }
                "seekToNextMediaItem" -> {
                    if (activeIndex < items.size - 1) {
                        activeIndex++
                    } else if (repeatMode == Player.REPEAT_MODE_ALL && items.isNotEmpty()) {
                        activeIndex = 0
                    }
                    null
                }
                "getRepeatMode" -> repeatMode
                "setRepeatMode" -> {
                    repeatMode = args[0] as Int
                    null
                }
                "replaceMediaItems" -> {
                    val from = args[0] as Int
                    val to = args[1] as Int
                    @Suppress("UNCHECKED_CAST")
                    val newItems = args[2] as List<MediaItem>
                    queueEditCallCount++
                    for (i in (to - 1) downTo from) {
                        items.removeAt(i)
                    }
                    items.addAll(from, newItems)
                    if (to <= activeIndex) {
                        activeIndex += newItems.size - (to - from)
                    }
                    null
                }
                "setMediaItems" -> {
                    @Suppress("UNCHECKED_CAST")
                    val newItems = args[0] as List<MediaItem>
                    val startIndex = args[1] as Int
                    queueEditCallCount++
                    items.clear()
                    items.addAll(newItems)
                    activeIndex = startIndex
                    null
                }
                "seekTo" -> {
                    seekCallCount++
                    activeIndex = args[0] as Int
                    null
                }
                "removeMediaItem" -> {
                    val index = args[0] as Int
                    items.removeAt(index)
                    if (activeIndex > index) activeIndex--
                    null
                }
                "prepare" -> null
                "play" -> null
                else -> null
            }
        } as Player
    }

    @Test
    fun `jumpToQueueItem to final context track seeks directly preserving complete collection in timeline`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        val testPlayer = TestPlayer(items, activeIndex = 0)

        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)

        assertEquals(1, testPlayer.seekCallCount)
        assertEquals(0, testPlayer.queueEditCallCount)
        assertEquals(4, testPlayer.activeIndex)
        assertEquals(5, testPlayer.items.size)
        assertEquals(listOf("c0", "c1", "c2", "c3", "c4"), testPlayer.items.map { it.mediaId })
        val history = (0 until testPlayer.activeIndex).map { testPlayer.items[it].mediaId }
        val upcoming = (testPlayer.activeIndex + 1 until testPlayer.items.size).map { testPlayer.items[it].mediaId }
        assertEquals(listOf("c0", "c1", "c2", "c3"), history)
        assertEquals(emptyList<String>(), upcoming)
    }

    @Test
    fun `jumpToQueueItem to middle context track seeks directly preserving history and upcoming context`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        val testPlayer = TestPlayer(items, activeIndex = 0)

        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 2)

        assertEquals(1, testPlayer.seekCallCount)
        assertEquals(0, testPlayer.queueEditCallCount)
        assertEquals(2, testPlayer.activeIndex)
        assertEquals(5, testPlayer.items.size)
        assertEquals(listOf("c0", "c1", "c2", "c3", "c4"), testPlayer.items.map { it.mediaId })
        val history = (0 until testPlayer.activeIndex).map { testPlayer.items[it].mediaId }
        val upcoming = (testPlayer.activeIndex + 1 until testPlayer.items.size).map { testPlayer.items[it].mediaId }
        assertEquals(listOf("c0", "c1"), history)
        assertEquals(listOf("c3", "c4"), upcoming)
    }

    @Test
    fun `jumpToQueueItem backward seeks directly within history without modifying timeline`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        val testPlayer = TestPlayer(items, activeIndex = 3)

        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 1)

        assertEquals(1, testPlayer.seekCallCount)
        assertEquals(0, testPlayer.queueEditCallCount)
        assertEquals(1, testPlayer.activeIndex)
        assertEquals(5, testPlayer.items.size)
        assertEquals(listOf("c0", "c1", "c2", "c3", "c4"), testPlayer.items.map { it.mediaId })
    }

    /** [c0, u1 (added by hand), c1, c2, a1] with the album's rows anchored, playing [playing]. */
    private fun playerWithAnAddedSong(playing: Int): TestPlayer {
        val songs = listOf(
            testSong("c0", QueueTier.CONTEXT, "e-c0"),
            testSong("u1", QueueTier.USER_QUEUE, "e-u1"),
            testSong("c1", QueueTier.CONTEXT, "e-c1"),
            testSong("c2", QueueTier.CONTEXT, "e-c2"),
            testSong("a1", QueueTier.AUTOPLAY, "e-a1"),
        )
        val canonical = mapOf("c0" to 0, "c1" to 1, "c2" to 2)
        val items = songs.map { s ->
            QueueShuffle.withQueueMetadata(
                s.toMediaItem(),
                newEntryId = s.queueEntryId,
                newCanonicalIndex = canonical[s.videoId],
                newTier = s.queueTier,
            )
        }.toMutableList()
        return TestPlayer(items, activeIndex = playing)
    }

    private fun TestPlayer.assertOnlyThePlayheadMoved(to: Int) {
        assertEquals(0, queueEditCallCount)
        assertEquals(1, seekCallCount)
        assertEquals(to, activeIndex)
        assertEquals(listOf("c0", "u1", "c1", "c2", "a1"), items.map { it.mediaId })
        assertEquals(listOf("e-c0", "e-u1", "e-c1", "e-c2", "e-a1"), items.map { it.queueEntryId })
        assertEquals(QueueTier.USER_QUEUE, items[1].queueTier)
    }

    @Test
    fun `a tap on a row below an added song leaves the added song where it is`() {
        val p = playerWithAnAddedSong(playing = 0)

        // c2, two rows below the song that was added
        QueueCoordinator.jumpToQueueItem(p.player, targetIndex = 3)

        p.assertOnlyThePlayheadMoved(to = 3)
    }

    @Test
    fun `a tap on a row above an added song leaves the added song where it is`() {
        // Playing c1, with the added song already passed.
        val p = playerWithAnAddedSong(playing = 2)

        QueueCoordinator.jumpToQueueItem(p.player, targetIndex = 0)

        p.assertOnlyThePlayheadMoved(to = 0)
    }

    @Test
    fun `a tap on the added song itself plays it where it is`() {
        val p = playerWithAnAddedSong(playing = 0)

        QueueCoordinator.jumpToQueueItem(p.player, targetIndex = 1)

        p.assertOnlyThePlayheadMoved(to = 1)
    }

    @Test
    fun `a tap on an AutoPlay row below an added song moves no row`() {
        val p = playerWithAnAddedSong(playing = 0)

        QueueCoordinator.jumpToQueueItem(p.player, targetIndex = 4)

        p.assertOnlyThePlayheadMoved(to = 4)
        assertEquals(QueueTier.AUTOPLAY, p.items[4].queueTier)
    }

    @Test
    fun `a tap outside the queue does nothing`() {
        val p = playerWithAnAddedSong(playing = 0)

        QueueCoordinator.jumpToQueueItem(p.player, targetIndex = 9)
        QueueCoordinator.jumpToQueueItem(p.player, targetIndex = -1)

        assertEquals(0, p.seekCallCount)
        assertEquals(0, p.activeIndex)
    }

    @Test
    fun `a tap past several added songs keeps each one in its place (Timelines A, B, C, D)`() {
        fun check(ids: String, target: Int) {
            // "c" rows belong to the album, "u" rows were added by hand.
            val songs = ids.split(" ").map { id ->
                testSong(id, if (id.startsWith("u")) QueueTier.USER_QUEUE else QueueTier.CONTEXT, "e-$id")
            }
            var nextCanonical = 0
            val items = songs.map { s ->
                QueueShuffle.withQueueMetadata(
                    s.toMediaItem(),
                    newEntryId = s.queueEntryId,
                    newCanonicalIndex = if (s.queueTier == QueueTier.CONTEXT) nextCanonical++ else null,
                    newTier = s.queueTier,
                )
            }.toMutableList()
            val p = TestPlayer(items, activeIndex = 0)

            QueueCoordinator.jumpToQueueItem(p.player, targetIndex = target)

            assertEquals(0, p.queueEditCallCount)
            assertEquals(target, p.activeIndex)
            assertEquals(ids.split(" "), p.items.map { it.mediaId })
            assertEquals(songs.map { it.queueTier }, p.items.map { it.queueTier })
        }
        check("c0 u1 c1 u2 c2", target = 4)
        check("c0 u1 u2 c1 c2", target = 4)
        check("c0 c1 u1 u2 c2 c3", target = 4)
        check("c0 u1 c1 c2 u2 c3", target = 2)
        // The second of three added songs: the first is not dropped.
        check("c0 u1 u2 u3 c1", target = 2)
    }

    @Test
    fun `jumpToQueueItem to final context track allows backward navigation through all preceding tracks`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        val testPlayer = TestPlayer(items, activeIndex = 0)

        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)
        assertEquals(4, testPlayer.activeIndex)

        assertTrue(testPlayer.player.hasPreviousMediaItem())
        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(3, testPlayer.activeIndex)
        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(2, testPlayer.activeIndex)
        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(1, testPlayer.activeIndex)
        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(0, testPlayer.activeIndex)
        assertEquals("c0", testPlayer.items[testPlayer.activeIndex].mediaId)
    }

    @Test
    fun `jumpToQueueItem to final context track enables REPEAT_MODE_ALL to loop complete collection`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        val testPlayer = TestPlayer(items, activeIndex = 0, repeatMode = Player.REPEAT_MODE_ALL)

        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)
        assertEquals(4, testPlayer.activeIndex)

        assertTrue(testPlayer.player.hasNextMediaItem())
        testPlayer.player.seekToNextMediaItem()
        assertEquals(0, testPlayer.activeIndex)
        assertEquals("c0", testPlayer.items[testPlayer.activeIndex].mediaId)
    }

    @Test
    fun `jumpToQueueItem followed by Shuffle OFF restores strictly forward canonical tracks`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        QueueShuffle.setCanonicalContext(items.toList())
        QueueShuffle.setEnabled(true)

        val testPlayer = TestPlayer(items, activeIndex = 0)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)
        assertEquals(4, testPlayer.activeIndex)

        QueueShuffle.toggle(testPlayer.player)
        assertEquals(false, QueueShuffle.enabled.value)

        val upcoming = testPlayer.items.drop(testPlayer.activeIndex + 1)
        assertEquals(emptyList<MediaItem>(), upcoming)
        assertEquals("c4", testPlayer.items[testPlayer.activeIndex].mediaId)
    }

    @Test
    fun `jumpToQueueItem followed by Shuffle ON shuffles remaining context tracks without duplicating history`() {
        val songs = (0..4).map { testSong("c$it", tier = QueueTier.CONTEXT, entryId = "entry-c$it") }
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        QueueShuffle.setCanonicalContext(items.toList())
        QueueShuffle.setEnabled(false)

        val testPlayer = TestPlayer(items, activeIndex = 0)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 2)
        assertEquals(2, testPlayer.activeIndex)

        QueueShuffle.toggle(testPlayer.player)
        assertEquals(true, QueueShuffle.enabled.value)

        val upcoming = testPlayer.items.drop(testPlayer.activeIndex + 1)
        assertEquals(2, upcoming.size)
        assertEquals(setOf(3, 4), upcoming.map { it.canonicalIndex }.toSet())

        // Timeline size is preserved (exactly 5 collection songs, zero duplicates)
        assertEquals(5, testPlayer.items.size)
    }

    @Test
    fun `jumpToQueueItem with duplicate context tracks preserves respective canonical occurrences`() {
        val songs = listOf(
            testSong("song-A", QueueTier.CONTEXT, "id-1"),
            testSong("song-B", QueueTier.CONTEXT, "id-2"),
            testSong("song-A", QueueTier.CONTEXT, "id-3"),
        )
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()

        val testPlayer = TestPlayer(items, activeIndex = 0)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 2)

        assertEquals(2, testPlayer.activeIndex)
        val active = testPlayer.items[testPlayer.activeIndex]
        assertEquals("id-3", active.queueEntryId)
        assertEquals(2, active.canonicalIndex)
        assertEquals("song-A", active.mediaId)

        val historyOccurrence = testPlayer.items[0]
        assertEquals("id-1", historyOccurrence.queueEntryId)
        assertEquals(0, historyOccurrence.canonicalIndex)
        assertEquals("song-A", historyOccurrence.mediaId)
    }

    @Test
    fun `jumpToQueueItem preserves canonicalIndex on all retained context items`() {
        val songs = listOf(
            testSong("c0", QueueTier.CONTEXT, "e-c0"),
            testSong("u1", QueueTier.USER_QUEUE, "e-u1"),
            testSong("c1", QueueTier.CONTEXT, "e-c1"),
            testSong("c2", QueueTier.CONTEXT, "e-c2"),
        )
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = if (s.queueTier == QueueTier.CONTEXT) idx else null, newTier = s.queueTier)
        }.toMutableList()

        val testPlayer = TestPlayer(items, activeIndex = 0)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 3)

        val c0 = testPlayer.items.first { it.mediaId == "c0" }
        val c1 = testPlayer.items.first { it.mediaId == "c1" }
        val c2 = testPlayer.items.first { it.mediaId == "c2" }

        assertEquals(0, c0.canonicalIndex)
        assertEquals(2, c1.canonicalIndex)
        assertEquals(3, c2.canonicalIndex)
    }

    @Test
    fun `jumpToQueueItem preserves queueEntryId on all retained items`() {
        val songs = listOf(
            testSong("c0", QueueTier.CONTEXT, "id-c0"),
            testSong("u1", QueueTier.USER_QUEUE, "id-u1"),
            testSong("c1", QueueTier.CONTEXT, "id-c1"),
            testSong("u2", QueueTier.USER_QUEUE, "id-u2"),
            testSong("c2", QueueTier.CONTEXT, "id-c2"),
        )
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = s.queueTier)
        }.toMutableList()

        val testPlayer = TestPlayer(items, activeIndex = 0)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)

        for (item in testPlayer.items) {
            val originalSong = songs.first { it.videoId == item.mediaId }
            assertEquals(originalSong.queueEntryId, item.queueEntryId)
        }
    }

    @Test
    fun `jumpToQueueItem preserves queueTier on all retained items`() {
        val songs = listOf(
            testSong("c0", QueueTier.CONTEXT, "id-c0"),
            testSong("u1", QueueTier.USER_QUEUE, "id-u1"),
            testSong("c1", QueueTier.CONTEXT, "id-c1"),
            testSong("u2", QueueTier.USER_QUEUE, "id-u2"),
            testSong("c2", QueueTier.CONTEXT, "id-c2"),
        )
        val items = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = s.queueTier)
        }.toMutableList()

        val testPlayer = TestPlayer(items, activeIndex = 0)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)

        // Every row is where it was, with the tier it had.
        assertEquals(songs.map { it.videoId }, testPlayer.items.map { it.mediaId })
        assertEquals(songs.map { it.queueTier }, testPlayer.items.map { it.queueTier })
    }

    @Test
    fun `Album and Playlist produce identical jump semantics`() {
        val albumTracks = (0..4).map {
            testSong("track-$it", QueueTier.CONTEXT, "alb-$it", source = "Album A")
        }
        val playlistTracks = (0..4).map {
            testSong("track-$it", QueueTier.CONTEXT, "pl-$it", source = "Playlist P")
        }

        val albumItems = albumTracks.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()
        val playlistItems = playlistTracks.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx, newTier = QueueTier.CONTEXT)
        }.toMutableList()

        val albumPlayer = TestPlayer(albumItems, activeIndex = 0)
        val playlistPlayer = TestPlayer(playlistItems, activeIndex = 0)

        QueueCoordinator.jumpToQueueItem(albumPlayer.player, targetIndex = 4)
        QueueCoordinator.jumpToQueueItem(playlistPlayer.player, targetIndex = 4)

        assertEquals(albumPlayer.seekCallCount, playlistPlayer.seekCallCount)
        assertEquals(albumPlayer.queueEditCallCount, playlistPlayer.queueEditCallCount)
        assertEquals(albumPlayer.activeIndex, playlistPlayer.activeIndex)
        assertEquals(albumPlayer.items.map { it.mediaId }, playlistPlayer.items.map { it.mediaId })
    }

    @Test
    fun `start with shuffle and loop all on in album then toggle OFF restores preceding tracks and allows previous without wrapping to album end`() {
        val albumTracks = (0..9).map { testSong("track-$it", QueueTier.CONTEXT, "id-$it", source = "Album A") }
        val canonicalItems = albumTracks.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx)
        }
        QueueShuffle.setCanonicalContext(canonicalItems)

        // Simulate starting with shuffle ON picking track-4 (index 4)
        val selectedIndex = 4
        val startingOrder = QueueShuffle.startingOrder(albumTracks, selectedIndex)
        assertEquals("track-4", startingOrder[0].videoId)

        val playerItems = startingOrder.map { s ->
            val cIdx = albumTracks.indexOfFirst { it.videoId == s.videoId }
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = cIdx)
        }.toMutableList()

        val testPlayer = TestPlayer(playerItems, activeIndex = 0, repeatMode = Player.REPEAT_MODE_ALL)
        QueueShuffle.setEnabled(true)

        // Turn Shuffle OFF while playing track-4
        QueueShuffle.toggle(testPlayer.player)
        assertEquals(false, QueueShuffle.enabled.value)

        // The entire album must be restored: 10 items
        assertEquals(10, testPlayer.items.size)
        // Current index must be 4 (track-4)
        assertEquals(4, testPlayer.activeIndex)
        assertEquals("track-4", testPlayer.items[testPlayer.activeIndex].mediaId)

        // History contains track-0..3 in canonical order
        assertEquals(listOf("track-0", "track-1", "track-2", "track-3"), testPlayer.items.take(4).map { it.mediaId })
        // Upcoming contains track-5..9 in canonical order
        assertEquals(listOf("track-5", "track-6", "track-7", "track-8", "track-9"), testPlayer.items.drop(5).map { it.mediaId })

        // Hitting Prev steps backwards through preceding tracks: 3 -> 2 -> 1 -> 0
        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(3, testPlayer.activeIndex)
        assertEquals("track-3", testPlayer.items[testPlayer.activeIndex].mediaId)

        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(2, testPlayer.activeIndex)
        assertEquals("track-2", testPlayer.items[testPlayer.activeIndex].mediaId)

        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(1, testPlayer.activeIndex)
        assertEquals("track-1", testPlayer.items[testPlayer.activeIndex].mediaId)

        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(0, testPlayer.activeIndex)
        assertEquals("track-0", testPlayer.items[testPlayer.activeIndex].mediaId)
    }

    @Test
    fun `start with shuffle and loop all on in playlist then toggle OFF restores preceding tracks and allows previous without wrapping to playlist end`() {
        val playlistTracks = (0..9).map { testSong("pl-$it", QueueTier.CONTEXT, "id-$it", source = "Playlist P") }
        val canonicalItems = playlistTracks.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx)
        }
        QueueShuffle.setCanonicalContext(canonicalItems)

        // Starting with shuffle ON picking pl-6 (index 6)
        val selectedIndex = 6
        val startingOrder = QueueShuffle.startingOrder(playlistTracks, selectedIndex)
        assertEquals("pl-6", startingOrder[0].videoId)

        val playerItems = startingOrder.map { s ->
            val cIdx = playlistTracks.indexOfFirst { it.videoId == s.videoId }
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = cIdx)
        }.toMutableList()

        val testPlayer = TestPlayer(playerItems, activeIndex = 0, repeatMode = Player.REPEAT_MODE_ALL)
        QueueShuffle.setEnabled(true)

        // Turn Shuffle OFF
        QueueShuffle.toggle(testPlayer.player)
        assertEquals(false, QueueShuffle.enabled.value)

        assertEquals(10, testPlayer.items.size)
        assertEquals(6, testPlayer.activeIndex)
        assertEquals("pl-6", testPlayer.items[testPlayer.activeIndex].mediaId)

        // History: pl-0..5
        assertEquals((0..5).map { "pl-$it" }, testPlayer.items.take(6).map { it.mediaId })
        // Upcoming: pl-7..9
        assertEquals((7..9).map { "pl-$it" }, testPlayer.items.drop(7).map { it.mediaId })

        // Hitting Prev steps back to pl-5
        testPlayer.player.seekToPreviousMediaItem()
        assertEquals(5, testPlayer.activeIndex)
        assertEquals("pl-5", testPlayer.items[testPlayer.activeIndex].mediaId)
    }

    @Test
    fun `jumping forward in context queue after shuffle OFF preserves entire collection for backward navigation`() {
        val songs = (0..9).map { testSong("c$it", QueueTier.CONTEXT, "id-$it") }
        val canonicalItems = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx)
        }
        QueueShuffle.setCanonicalContext(canonicalItems)

        // Started shuffled at c3
        val startingOrder = QueueShuffle.startingOrder(songs, 3)
        val playerItems = startingOrder.map { s ->
            val cIdx = songs.indexOfFirst { it.videoId == s.videoId }
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = cIdx)
        }.toMutableList()

        val testPlayer = TestPlayer(playerItems, activeIndex = 0)
        QueueShuffle.setEnabled(true)

        // Turn shuffle OFF: full album restored with c3 at index 3
        QueueShuffle.toggle(testPlayer.player)
        assertEquals(3, testPlayer.activeIndex)
        assertEquals("c3", testPlayer.items[testPlayer.activeIndex].mediaId)

        // Now user jumps forward in context queue to c7 (index 7)
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 7)
        assertEquals(7, testPlayer.activeIndex)
        assertEquals("c7", testPlayer.items[testPlayer.activeIndex].mediaId)
        assertEquals(10, testPlayer.items.size)

        // All preceding tracks (c0..c6) remain intact in history!
        assertEquals((0..6).map { "c$it" }, testPlayer.items.take(7).map { it.mediaId })

        // Hitting Prev steps backward through history: 6 -> 5 -> 4 -> 3 -> 2 -> 1 -> 0
        for (expectedIdx in 6 downTo 0) {
            testPlayer.player.seekToPreviousMediaItem()
            assertEquals(expectedIdx, testPlayer.activeIndex)
            assertEquals("c$expectedIdx", testPlayer.items[testPlayer.activeIndex].mediaId)
        }
    }

    @Test
    fun `jumping forward in queue while shuffle ON then turning shuffle OFF restores full canonical collection around jumped track`() {
        val songs = (0..9).map { testSong("c$it", QueueTier.CONTEXT, "id-$it") }
        val canonicalItems = songs.mapIndexed { idx, s ->
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = idx)
        }
        QueueShuffle.setCanonicalContext(canonicalItems)

        // Started shuffled at c2 (index 0 in player)
        val startingOrder = QueueShuffle.startingOrder(songs, 2)
        val playerItems = startingOrder.map { s ->
            val cIdx = songs.indexOfFirst { it.videoId == s.videoId }
            QueueShuffle.withQueueMetadata(s.toMediaItem(), newEntryId = s.queueEntryId, newCanonicalIndex = cIdx)
        }.toMutableList()

        val testPlayer = TestPlayer(playerItems, activeIndex = 0)
        QueueShuffle.setEnabled(true)

        // While shuffle is ON, user jumps forward to item at index 4 in the shuffled queue
        val targetItem = testPlayer.items[4]
        val targetCanonicalIdx = targetItem.canonicalIndex!!
        QueueCoordinator.jumpToQueueItem(testPlayer.player, targetIndex = 4)
        assertEquals(4, testPlayer.activeIndex)
        assertEquals(targetItem.mediaId, testPlayer.items[testPlayer.activeIndex].mediaId)

        // Now user turns shuffle OFF
        QueueShuffle.toggle(testPlayer.player)
        assertEquals(false, QueueShuffle.enabled.value)

        // Entire collection is restored around targetCanonicalIdx!
        assertEquals(10, testPlayer.items.size)
        assertEquals(targetCanonicalIdx, testPlayer.activeIndex)
        assertEquals(targetItem.mediaId, testPlayer.items[testPlayer.activeIndex].mediaId)

        // All canonical tracks are in order 0..9
        assertEquals((0..9).map { "c$it" }, testPlayer.items.map { it.mediaId })
    }

    /** Tiers looked up by song, since MediaItem metadata extras don't survive on the JVM. */
    private fun tierAt(songs: List<Song>, items: List<MediaItem>): (Int) -> QueueTier {
        val byId = songs.associate { it.videoId to it.queueTier }
        return { index -> byId.getValue(items[index].mediaId) }
    }
}
