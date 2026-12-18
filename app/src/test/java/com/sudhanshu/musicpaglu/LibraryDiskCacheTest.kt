package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.LibraryDiskCache
import com.sudhanshu.musicpaglu.data.LibraryMeta
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.ui.screens.LibrarySuggestion
import com.sudhanshu.musicpaglu.data.model.ArtistRef
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.LibraryPage
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.ShelfLayout
import com.sudhanshu.musicpaglu.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class LibraryDiskCacheTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val full = Song(
        videoId = "v1",
        title = "Title",
        artist = "Artist & \"Friend\"",
        thumbnailUrl = "https://x/y=w544-h544",
        durationText = "3:21",
        artistId = "UC1",
        artists = listOf(ArtistRef("Artist", "UC1"), ArtistRef("Friend", null)),
        albumId = "MPRE1",
        albumName = "Album",
        isVideo = true,
        isVideoOrigin = false,
        isExplicit = true,
        trackNumber = 4,
    )
    private val plain = Song(videoId = "v2", title = "日本語 ✓", artist = "B", thumbnailUrl = null)

    private val page = LibraryPage(
        likedSongs = listOf(full),
        librarySongs = listOf(plain),
        shelves = listOf(
            HomeShelf(
                title = "Playlists",
                items = listOf(
                    ShelfItem("Mix", "Playlist", "https://t/1", null, "VLPL1"),
                    ShelfItem("Ep", "Show", null, "vid", "MPSP1", isVideo = true, durationText = "10:00", isPodcastEpisode = true, artistIds = listOf("UC9")),
                ),
                subtitle = "sub",
                moreBrowseId = "FEmore",
                moreParams = "p=1",
                layout = ShelfLayout.LIST,
            ),
            HomeShelf("Albums", listOf(ShelfItem("A", "B", null, null, "MPRE2"))),
        ),
    )

    @Test
    fun `what the full reads saw reads back, and goes at sign-out`() {
        val meta = LibraryMeta(
            likedHead = listOf("a", "b"),
            likedFullAtMs = 1_800_000_000_000L,
            songsHead = listOf("c"),
            songsFullAtMs = 1_800_000_000_001L,
            wholeHead = listOf("d", "e"),
            wholeFullAtMs = 1_800_000_000_002L,
        )
        LibraryDiskCache.writeMeta(folder.root, "acct:1", meta)
        assertEquals(meta, LibraryDiskCache.readMeta(folder.root, "acct:1"))
        LibraryDiskCache.clear(folder.root, "acct:1")
        assertNull(LibraryDiskCache.readMeta(folder.root, "acct:1"))
    }

    @Test
    fun `a record of another version is not used`() {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write("""{"v":0,"kind":"meta","likedHead":["a"],"likedAt":1}""".toByteArray()) }
        assertNull(LibraryDiskCache.decodeMeta(out.toByteArray()))
    }

    @Test
    fun `a page reads back as it was written`() {
        LibraryDiskCache.writePage(folder.root, "acct:1", page)
        assertEquals(page, LibraryDiskCache.readPage(folder.root, "acct:1"))
    }

    @Test
    fun `songs read back as they were written`() {
        val songs = listOf(full, plain)
        LibraryDiskCache.writeSongs(folder.root, "acct:1", songs)
        assertEquals(songs, LibraryDiskCache.readSongs(folder.root, "acct:1"))
    }

    @Test
    fun `each listener has its own files`() {
        LibraryDiskCache.writePage(folder.root, "a:1", page)
        assertNull(LibraryDiskCache.readPage(folder.root, "b:1"))
        assertNull(LibraryDiskCache.readPage(folder.root, null))
        assertNotNull(LibraryDiskCache.readPage(folder.root, "a:1"))
    }

    @Test
    fun `nothing written gives nothing`() {
        assertNull(LibraryDiskCache.readPage(folder.root, "x"))
        assertNull(LibraryDiskCache.readSongs(folder.root, "x"))
    }

    @Test
    fun `a file that is not a gzip file is ignored and removed`() {
        val file = LibraryDiskCache.pageFile(folder.root, "x")
        file.writeText("not a cache at all")
        assertNull(LibraryDiskCache.readPage(folder.root, "x"))
        assertFalse(file.exists())
    }

    @Test
    fun `a file cut short is ignored and removed`() {
        LibraryDiskCache.writeSongs(folder.root, "x", List(200) { Song("id$it", "T$it", "A", null) })
        val file = LibraryDiskCache.songsFile(folder.root, "x")
        file.writeBytes(file.readBytes().let { it.copyOf(it.size / 2) })
        assertNull(LibraryDiskCache.readSongs(folder.root, "x"))
        assertFalse(file.exists())
    }

    @Test
    fun `a file of another version is ignored and removed`() {
        val old = gzip("""{"v":0,"kind":"page","liked":[],"songs":[{"v":"a","t":"t","a":"a"}],"shelves":[]}""")
        val file = LibraryDiskCache.pageFile(folder.root, "x")
        file.writeBytes(old)
        assertNull(LibraryDiskCache.readPage(folder.root, "x"))
        assertFalse(file.exists())
    }

    @Test
    fun `a page file is not read as a songs file`() {
        LibraryDiskCache.writePage(folder.root, "x", page)
        val asSongs = LibraryDiskCache.songsFile(folder.root, "x")
        LibraryDiskCache.pageFile(folder.root, "x").copyTo(asSongs)
        assertNull(LibraryDiskCache.readSongs(folder.root, "x"))
    }

    @Test
    fun `json with a song missing its id is ignored`() {
        val file = LibraryDiskCache.songsFile(folder.root, "x")
        file.writeBytes(gzip("""{"v":1,"kind":"songs","songs":[{"t":"no id"}]}"""))
        assertNull(LibraryDiskCache.readSongs(folder.root, "x"))
        assertFalse(file.exists())
    }

    @Test
    fun `an empty page or list is not a cache`() {
        assertNull(LibraryDiskCache.decodePage(LibraryDiskCache.encodePage(LibraryPage(emptyList(), emptyList(), emptyList()))))
        assertNull(LibraryDiskCache.decodeSongs(LibraryDiskCache.encodeSongs(emptyList())))
    }

    @Test
    fun `a new write replaces the old file and leaves no temporary file`() {
        LibraryDiskCache.writeSongs(folder.root, "x", listOf(plain))
        LibraryDiskCache.writeSongs(folder.root, "x", listOf(full, plain))
        assertEquals(2, LibraryDiskCache.readSongs(folder.root, "x")?.size)
        assertTrue(folder.root.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
    }

    @Test
    fun `clear forgets both files of one listener only`() {
        LibraryDiskCache.writePage(folder.root, "a", page)
        LibraryDiskCache.writeSongs(folder.root, "a", listOf(plain))
        LibraryDiskCache.writePage(folder.root, "b", page)
        LibraryDiskCache.clear(folder.root, "a")
        assertNull(LibraryDiskCache.readPage(folder.root, "a"))
        assertNull(LibraryDiskCache.readSongs(folder.root, "a"))
        assertNotNull(LibraryDiskCache.readPage(folder.root, "b"))
    }

    @Test
    fun `liked ids read back as they were written`() {
        LibraryDiskCache.writeLiked(folder.root, "x", setOf("b", "a", "日本"))
        assertEquals(setOf("a", "b", "日本"), LibraryDiskCache.readLiked(folder.root, "x"))
    }

    @Test
    fun `an empty liked set is an answer, not a missing file`() {
        LibraryDiskCache.writeLiked(folder.root, "x", emptySet())
        assertEquals(emptySet<String>(), LibraryDiskCache.readLiked(folder.root, "x"))
        assertNull(LibraryDiskCache.readLiked(folder.root, "never written"))
    }

    @Test
    fun `liked ids of each listener are kept apart and a new write replaces the old`() {
        LibraryDiskCache.writeLiked(folder.root, "a", setOf("1"))
        LibraryDiskCache.writeLiked(folder.root, "b", setOf("2"))
        LibraryDiskCache.writeLiked(folder.root, "a", setOf("3", "4"))
        assertEquals(setOf("3", "4"), LibraryDiskCache.readLiked(folder.root, "a"))
        assertEquals(setOf("2"), LibraryDiskCache.readLiked(folder.root, "b"))
        assertTrue(folder.root.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
    }

    @Test
    fun `a damaged or old liked file is ignored and removed`() {
        val file = LibraryDiskCache.likedFile(folder.root, "x")
        file.writeBytes(gzip("""{"v":0,"kind":"liked","ids":["a"]}"""))
        assertNull(LibraryDiskCache.readLiked(folder.root, "x"))
        assertFalse(file.exists())
        file.writeBytes(byteArrayOf(1, 2, 3))
        assertNull(LibraryDiskCache.readLiked(folder.root, "x"))
        assertFalse(file.exists())
        file.writeBytes(gzip("""{"v":1,"kind":"liked"}"""))
        assertNull(LibraryDiskCache.readLiked(folder.root, "x"))
        assertFalse(file.exists())
        file.writeBytes(gzip("""{"v":1,"kind":"liked","ids":[""]}"""))
        assertNull(LibraryDiskCache.readLiked(folder.root, "x"))
    }

    @Test
    fun `a liked file is not read as a songs file and the reverse`() {
        LibraryDiskCache.writeLiked(folder.root, "x", setOf("a"))
        LibraryDiskCache.likedFile(folder.root, "x").copyTo(LibraryDiskCache.songsFile(folder.root, "x"))
        assertNull(LibraryDiskCache.readSongs(folder.root, "x"))
        LibraryDiskCache.writeSongs(folder.root, "y", listOf(plain))
        LibraryDiskCache.songsFile(folder.root, "y").copyTo(LibraryDiskCache.likedFile(folder.root, "y"))
        assertNull(LibraryDiskCache.readLiked(folder.root, "y"))
    }

    @Test
    fun `clear forgets the liked ids too`() {
        LibraryDiskCache.writeLiked(folder.root, "a", setOf("1"))
        LibraryDiskCache.writeLiked(folder.root, "b", setOf("2"))
        LibraryDiskCache.clear(folder.root, "a")
        assertNull(LibraryDiskCache.readLiked(folder.root, "a"))
        assertEquals(setOf("2"), LibraryDiskCache.readLiked(folder.root, "b"))
    }

    @Test
    fun `liked ids from disk show as liked and are replaced by the account's own answer`() {
        com.sudhanshu.musicpaglu.data.LikeState.clear()
        try {
            com.sudhanshu.musicpaglu.data.LikeState.setKnownLiked("disk", setOf("a", "b"))
            assertEquals(setOf("a", "b"), com.sudhanshu.musicpaglu.data.LikeState.liked.value)
            // The whole account read: "b" was unliked elsewhere.
            com.sudhanshu.musicpaglu.data.LikeState.seedLiked(setOf("a"))
            com.sudhanshu.musicpaglu.data.LikeState.setKnownLiked("disk", emptySet())
            assertEquals(setOf("a"), com.sudhanshu.musicpaglu.data.LikeState.liked.value)
            // A tap taken this session wins over what the disk held.
            com.sudhanshu.musicpaglu.data.LikeState.setKnownLiked("disk", setOf("c"))
            com.sudhanshu.musicpaglu.data.LikeState.set("c", com.sudhanshu.musicpaglu.data.model.LikeStatus.INDIFFERENT)
            assertEquals(setOf("a"), com.sudhanshu.musicpaglu.data.LikeState.liked.value)
        } finally {
            com.sudhanshu.musicpaglu.data.LikeState.clear()
        }
    }

    @Test
    fun `a big library stays small on disk`() {
        val songs = List(5000) {
            Song("videoid$it", "Song number $it", "Some Artist", "https://lh3.googleusercontent.com/abc$it=w544-h544", "3:2${it % 10}", "UCartist", albumId = "MPRE$it", albumName = "Album $it")
        }
        val bytes = LibraryDiskCache.encodeSongs(songs)
        assertTrue("size ${bytes.size}", bytes.size < 600_000)
        assertEquals(songs, LibraryDiskCache.decodeSongs(bytes))
    }

    private fun gzip(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray()) }
        return out.toByteArray()
    }

    @Test
    fun `the top cards come back as they were written`() {
        val local = Song(
            "file1", "T", "A", null,
            localUri = "content://media/1", localPath = "/music/1.flac",
            localDateAddedSeconds = 1_700_000_000L, localDateModifiedSeconds = 1_700_000_001L,
        )
        val cards = listOf(
            LibrarySuggestion(ShelfItem("Album", "Artist", "art", null, "MPREb_1")),
            LibrarySuggestion(ShelfItem("Artist", "", "art", null, "UC1"), round = true),
            LibrarySuggestion(ShelfItem("T Radio", "A", null, "vid", null), radio = true, seed = Song("vid", "T", "A", null)),
            LibrarySuggestion(
                ShelfItem("Local", "A", null, null, "local:group:album:Local|A"),
                songs = listOf(local),
                groupType = BrowseType.ALBUM,
            ),
        )
        LibraryDiskCache.writeTop(folder.root, "x", LibrarySource.ALL, cards)
        assertEquals(cards, LibraryDiskCache.readTop(folder.root, "x", LibrarySource.ALL))
    }

    @Test
    fun `the top cards are held for each source and listener, and go at sign-out`() {
        val cards = listOf(LibrarySuggestion(ShelfItem("Album", "Artist", null, null, "MPREb_1")))
        LibraryDiskCache.writeTop(folder.root, "a", LibrarySource.ALL, cards)
        LibraryDiskCache.writeTop(folder.root, "b", LibrarySource.ALL, cards)
        assertNull(LibraryDiskCache.readTop(folder.root, "a", LibrarySource.LOCAL))
        LibraryDiskCache.clear(folder.root, "a")
        assertNull(LibraryDiskCache.readTop(folder.root, "a", LibrarySource.ALL))
        assertEquals(cards, LibraryDiskCache.readTop(folder.root, "b", LibrarySource.ALL))
    }
}
