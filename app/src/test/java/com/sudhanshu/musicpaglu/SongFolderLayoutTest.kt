package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.canvas.CanvasDownloads
import com.sudhanshu.musicpaglu.data.canvas.SongFolderLayout
import com.sudhanshu.musicpaglu.data.canvas.SongFolderLayout.Place
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.download.DownloadStore
import com.sudhanshu.musicpaglu.download.SavedSongMetadata
import com.sudhanshu.musicpaglu.download.idsOfAlbum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Where a downloaded song's cover and Canvas are saved under Music/Dial/Artist/Album/Song:
 * the album's in the album's folder, one copy for all of its songs, and a song's own in the
 * song's folder. And what a deleted song takes with it.
 */
class SongFolderLayoutTest {

    @get:Rule
    val disk = TemporaryFolder()

    private val root = DownloadStore.FOLDER

    private fun songFolder(artist: String = "Artist", album: String = "Album", song: String = "Song"): File =
        File(disk.root, "Music/$root/$artist/$album/$song").also { it.mkdirs() }

    private fun File.put(name: String, text: String = name): File = File(this, name).also { it.writeText(text) }

    // ---- Which folder is the album's ------------------------------------------------------

    @Test
    fun `the album's folder is the one above the song's`() {
        val song = songFolder()
        assertEquals(song.parentFile, SongFolderLayout.albumFolder(song, "Album", root))
    }

    @Test
    fun `a song with no album has no album folder`() {
        // Filed as its own release: Artist/Title/Title.
        val single = songFolder(album = "Song")
        assertNull(SongFolderLayout.albumFolder(single, null, root))
        assertNull(SongFolderLayout.albumFolder(single, "", root))
    }

    @Test
    fun `a song filed under another name than its album's has no album folder`() {
        // The download did not know the album and filed the song as its own release.
        val single = songFolder(album = "Song")
        assertNull(SongFolderLayout.albumFolder(single, "Album", root))
    }

    @Test
    fun `a file saved before the folders has no album folder`() {
        val flat = File(disk.root, "Music/$root").also { it.mkdirs() }
        assertNull(SongFolderLayout.albumFolder(flat, "Music", root))
        val elsewhere = File(disk.root, "Other/Artist/Album/Song").also { it.mkdirs() }
        assertNull(SongFolderLayout.albumFolder(elsewhere, "Album", root))
    }

    @Test
    fun `the album folder's name is the one the download filed the song under`() {
        val song = Song(videoId = "v", title = "Song?", artist = "AC/DC", thumbnailUrl = null, albumName = "Who Made Who: Live. ")
        val filedUnder = DownloadStore.foldersFor(song).split("/")
        assertEquals(filedUnder[1], DownloadStore.folderNameFor(song.albumName!!))
    }

    // ---- The cover ------------------------------------------------------------------------

    @Test
    fun `the first song of an album puts the cover in the album's folder`() {
        val album = songFolder().parentFile!!
        assertEquals(Place.ALBUM, SongFolderLayout.coverPlace(album, "cover".toByteArray()))
    }

    @Test
    fun `the next song with the same cover saves no second copy`() {
        val album = songFolder().parentFile!!
        album.put(SongFolderLayout.COVER, "cover")
        assertEquals(Place.SHARED, SongFolderLayout.coverPlace(album, "cover".toByteArray()))
    }

    @Test
    fun `a song with a cover of its own keeps it in its own folder`() {
        val album = songFolder().parentFile!!
        album.put(SongFolderLayout.COVER, "cover")
        assertEquals(Place.SONG, SongFolderLayout.coverPlace(album, "the single's sleeve".toByteArray()))
        // The same length is not the same picture.
        assertEquals(Place.SONG, SongFolderLayout.coverPlace(album, "COVER".toByteArray()))
    }

    @Test
    fun `a song with no album keeps its cover in its own folder`() {
        assertEquals(Place.SONG, SongFolderLayout.coverPlace(null, "cover".toByteArray()))
    }

    // ---- The Canvas -----------------------------------------------------------------------

    @Test
    fun `the first song of an album puts the animated cover in the album's folder`() {
        val album = songFolder().parentFile!!
        assertEquals(Place.ALBUM, SongFolderLayout.canvasPlace(album, ofTheAlbum = true, url = "a", albumUrl = null))
        // A note of a file that is no longer there counts for nothing.
        assertEquals(Place.ALBUM, SongFolderLayout.canvasPlace(album, ofTheAlbum = true, url = "a", albumUrl = "a"))
    }

    @Test
    fun `the next song with the same animated cover saves no second copy`() {
        val album = songFolder().parentFile!!
        album.put("Canvas.mp4")
        assertEquals(Place.SHARED, SongFolderLayout.canvasPlace(album, ofTheAlbum = true, url = "a", albumUrl = "a"))
    }

    @Test
    fun `a song with an animated cover of its own keeps it in its own folder`() {
        val album = songFolder().parentFile!!
        album.put("Canvas.mp4")
        assertEquals(Place.SONG, SongFolderLayout.canvasPlace(album, ofTheAlbum = true, url = "b", albumUrl = "a"))
        // Not known which clip the album's file is: a second file, never a wrong one left out.
        assertEquals(Place.SONG, SongFolderLayout.canvasPlace(album, ofTheAlbum = true, url = "a", albumUrl = null))
    }

    @Test
    fun `a Spotify Canvas or a music video is the song's own`() {
        val album = songFolder().parentFile!!
        assertEquals(Place.SONG, SongFolderLayout.canvasPlace(album, ofTheAlbum = false, url = "a", albumUrl = null))
        album.put("Canvas.webm")
        assertEquals(Place.SONG, SongFolderLayout.canvasPlace(album, ofTheAlbum = false, url = "a", albumUrl = "a"))
    }

    @Test
    fun `a song with no album keeps its Canvas in its own folder`() {
        assertEquals(Place.SONG, SongFolderLayout.canvasPlace(null, ofTheAlbum = true, url = "a", albumUrl = null))
    }

    @Test
    fun `the album's clip is the one most of its songs share, not one song's own`() {
        assertEquals("album", SongFolderLayout.albumClip(listOf("own", "album", "album", "album")))
        assertEquals("only", SongFolderLayout.albumClip(listOf("only")))
        assertNull(SongFolderLayout.albumClip(emptyList()))
    }

    // ---- A song is deleted ----------------------------------------------------------------

    @Test
    fun `a deleted song takes its own files and leaves the album's art for the other songs`() {
        val first = songFolder(song = "First")
        val second = songFolder(song = "Second")
        val album = first.parentFile!!
        album.put(SongFolderLayout.COVER)
        album.put("Canvas.mp4")
        // The audio file of First is gone; this is what was beside it.
        first.put(SongFolderLayout.LYRICS)
        first.put(SongFolderLayout.COVER, "its own")
        first.put("Canvas.webm")
        first.put(".Canvas.mp4.part")
        second.put("Artist - Second.flac")
        second.put(SongFolderLayout.LYRICS)

        val removed = SongFolderLayout.removeLeftBehind(first, root)

        assertEquals(4, removed.size)
        assertFalse(first.exists())
        assertTrue(File(album, SongFolderLayout.COVER).isFile)
        assertTrue(File(album, "Canvas.mp4").isFile)
        assertEquals(setOf("Artist - Second.flac", SongFolderLayout.LYRICS), second.list()!!.toSet())
    }

    @Test
    fun `an album's last song takes the album's art and the empty folders with it`() {
        val only = songFolder()
        val album = only.parentFile!!
        val artist = album.parentFile!!
        album.put(SongFolderLayout.COVER)
        album.put("Canvas.mp4")
        only.put(SongFolderLayout.LYRICS)

        SongFolderLayout.removeLeftBehind(only, root)

        assertFalse(album.exists())
        assertFalse(artist.exists())
        // The downloads folder itself is never removed.
        assertTrue(File(disk.root, "Music/$root").isDirectory)
    }

    // ---- The album's art goes only when no other song uses it ----------------------------------

    /** An album folder with its cover and Canvas, and a song folder whose audio file was just deleted. */
    private fun albumWithDeletedSong(): Pair<File, File> {
        val deleted = songFolder(song = "Deleted")
        val album = deleted.parentFile!!
        album.put(SongFolderLayout.COVER)
        album.put("Canvas.mp4")
        deleted.put(SongFolderLayout.LYRICS)
        return album to deleted
    }

    @Test
    fun `a song with its own cover and Canvas does not keep the album's`() {
        val (album, deleted) = albumWithDeletedSong()
        val other = songFolder(song = "Other")
        other.put("Artist - Other.flac")
        other.put(SongFolderLayout.COVER, "its own")
        other.put("Canvas.webm", "its own")

        SongFolderLayout.removeLeftBehind(deleted, root, listOf(SongFolderLayout.Other(other, ownCanvas = true)))

        assertFalse(File(album, SongFolderLayout.COVER).exists())
        assertFalse(File(album, "Canvas.mp4").exists())
        // The other song, and what is its own, is as it was.
        assertEquals(setOf("Artist - Other.flac", SongFolderLayout.COVER, "Canvas.webm"), other.list()!!.toSet())
        assertEquals(listOf("Other"), album.list()!!.toList())
    }

    @Test
    fun `the cover and the Canvas are each kept for the songs that use that one`() {
        val (album, deleted) = albumWithDeletedSong()
        // Its own cover, the album's Canvas.
        val other = songFolder(song = "Other")
        other.put("Artist - Other.flac")
        other.put(SongFolderLayout.COVER, "its own")

        SongFolderLayout.removeLeftBehind(deleted, root, listOf(SongFolderLayout.Other(other, ownCanvas = false)))

        assertFalse(File(album, SongFolderLayout.COVER).exists())
        assertTrue(File(album, "Canvas.mp4").isFile)
    }

    @Test
    fun `a song whose saved clip is known to be another does not keep the album's Canvas`() {
        val (album, deleted) = albumWithDeletedSong()
        val other = songFolder(song = "Other")
        other.put("Artist - Other.flac")

        SongFolderLayout.removeLeftBehind(deleted, root, listOf(SongFolderLayout.Other(other, ownCanvas = true)))

        assertTrue(File(album, SongFolderLayout.COVER).isFile)
        assertFalse(File(album, "Canvas.mp4").exists())
    }

    @Test
    fun `a recorded song keeps the album's art whatever is in its folder`() {
        val (album, deleted) = albumWithDeletedSong()
        // The records say it is a downloaded song of the album; its folder has only its lyrics to show.
        val other = songFolder(song = "Other")
        other.put(SongFolderLayout.LYRICS)

        SongFolderLayout.removeLeftBehind(deleted, root, listOf(SongFolderLayout.Other(other, ownCanvas = false)))

        assertTrue(File(album, SongFolderLayout.COVER).isFile)
        assertTrue(File(album, "Canvas.mp4").isFile)
    }

    @Test
    fun `an audio file the records don't know keeps the album's art`() {
        val (album, deleted) = albumWithDeletedSong()
        songFolder(song = "Other").put("Artist - Other.flac")

        SongFolderLayout.removeLeftBehind(deleted, root, emptyList())

        assertTrue(File(album, SongFolderLayout.COVER).isFile)
        assertTrue(File(album, "Canvas.mp4").isFile)
    }

    @Test
    fun `a folder with no song in it and no record keeps nothing`() {
        val (album, deleted) = albumWithDeletedSong()
        // What an older build left of a song deleted long ago.
        val leftover = songFolder(song = "Leftover")
        leftover.put(SongFolderLayout.LYRICS)

        SongFolderLayout.removeLeftBehind(deleted, root, emptyList())

        assertFalse(File(album, SongFolderLayout.COVER).exists())
        assertFalse(File(album, "Canvas.mp4").exists())
        // Not Dial's to clear: the folder stays, and so the album's folder.
        assertTrue(File(leftover, SongFolderLayout.LYRICS).isFile)
    }

    @Test
    fun `a song of another album keeps nothing here`() {
        val (album, deleted) = albumWithDeletedSong()
        val elsewhere = songFolder(album = "Another", song = "Other").also { it.put("Artist - Other.flac") }

        SongFolderLayout.removeLeftBehind(deleted, root, listOf(SongFolderLayout.Other(elsewhere, ownCanvas = false)))

        assertFalse(album.exists())
        assertTrue(File(elsewhere, "Artist - Other.flac").isFile)
    }

    @Test
    fun `the deleted song's own record does not keep the art`() {
        val (album, deleted) = albumWithDeletedSong()

        SongFolderLayout.removeLeftBehind(deleted, root, listOf(SongFolderLayout.Other(deleted, ownCanvas = false)))

        assertFalse(album.exists())
    }

    @Test
    fun `a saved clip is a song's own when it is not the album folder's`() {
        // A Spotify Canvas or a music video: always the song's.
        assertTrue(SongFolderLayout.ownCanvas("https://canvas/a.mp4", ofTheAlbum = false, albumUrl = "https://apple/album.m3u8"))
        assertTrue(SongFolderLayout.ownCanvas("https://canvas/a.mp4", ofTheAlbum = false, albumUrl = null))
        // An animated cover that is not the one in the album's folder.
        assertTrue(SongFolderLayout.ownCanvas("https://apple/deluxe.m3u8", ofTheAlbum = true, albumUrl = "https://apple/album.m3u8"))
        // The album's.
        assertFalse(SongFolderLayout.ownCanvas("https://apple/album.m3u8", ofTheAlbum = true, albumUrl = "https://apple/album.m3u8"))
        // Not known which clip the folder holds, or no clip saved: the album's is left for it.
        assertFalse(SongFolderLayout.ownCanvas("https://apple/album.m3u8", ofTheAlbum = true, albumUrl = null))
        assertFalse(SongFolderLayout.ownCanvas(null, ofTheAlbum = false, albumUrl = "https://apple/album.m3u8"))
    }

    @Test
    fun `an artist's other album keeps the artist's folder`() {
        val only = songFolder(album = "One")
        val other = songFolder(album = "Two").also { it.put("Artist - Song.flac") }

        SongFolderLayout.removeLeftBehind(only, root)

        assertFalse(only.parentFile!!.exists())
        assertTrue(File(other, "Artist - Song.flac").isFile)
    }

    @Test
    fun `nothing is removed from a folder that still has an audio file in it`() {
        // Two songs of one name are filed in one folder: the other one is still there.
        val shared = songFolder()
        shared.put("Artist - Song (1).flac")
        shared.put(SongFolderLayout.LYRICS)
        shared.put(SongFolderLayout.COVER)

        assertTrue(SongFolderLayout.removeLeftBehind(shared, root).isEmpty())
        assertEquals(3, shared.list()!!.size)
    }

    @Test
    fun `a file somebody put in the album's folder keeps the album's art there`() {
        val only = songFolder()
        val album = only.parentFile!!
        album.put(SongFolderLayout.COVER)
        album.put("notes.txt")
        only.put(SongFolderLayout.LYRICS)

        SongFolderLayout.removeLeftBehind(only, root)

        assertFalse(only.exists())
        assertEquals(setOf(SongFolderLayout.COVER, "notes.txt"), album.list()!!.toSet())
    }

    @Test
    fun `nothing is removed outside the song folders`() {
        // A file saved before the folders, straight in Music/Dial.
        val flat = File(disk.root, "Music/$root").also { it.mkdirs() }
        flat.put(SongFolderLayout.COVER)
        flat.put("Canvas.mp4")
        assertTrue(SongFolderLayout.removeLeftBehind(flat, root).isEmpty())
        assertEquals(2, flat.list()!!.size)

        val elsewhere = File(disk.root, "Pictures/Artist/Album/Song").also { it.mkdirs() }
        elsewhere.put(SongFolderLayout.COVER)
        assertTrue(SongFolderLayout.removeLeftBehind(elsewhere, root).isEmpty())
        assertTrue(File(elsewhere, SongFolderLayout.COVER).isFile)
    }

    @Test
    fun `a single filed as its own release is removed whole`() {
        val single = songFolder(album = "Song")
        single.put(SongFolderLayout.COVER)
        single.put("Canvas.mp4")
        single.put(SongFolderLayout.LYRICS)

        SongFolderLayout.removeLeftBehind(single, root)

        assertFalse(single.parentFile!!.parentFile!!.exists())
    }

    // ---- The saved copy the player and the album's page use ---------------------------------

    private fun clip(url: String, keys: List<String> = emptyList(), video: String? = null) =
        CanvasDownloads.Stored(url = url, keys = keys, musicVideoId = video)

    @Test
    fun `deleting the song that saved the album's clip leaves the clip to the album's other songs`() {
        // Only the first song saved wrote the clip: the others play it and list no parts.
        val first = clip("album", keys = listOf("k1", "k2"))
        val remaining = mapOf("second" to clip("album"), "third" to clip("album"), "other" to clip("own", listOf("k3")))

        val after = CanvasDownloads.handOver(remaining, first)

        assertEquals(listOf("k1", "k2"), after.getValue("second").keys)
        assertEquals(listOf("k1", "k2"), after.getValue("third").keys)
        assertEquals(listOf("k3"), after.getValue("other").keys)
    }

    @Test
    fun `a clip no other song plays is handed to nobody`() {
        val remaining = mapOf("other" to clip("own", listOf("k3")), "video" to clip("album", video = "mv"))
        assertEquals(remaining, CanvasDownloads.handOver(remaining, clip("album", keys = listOf("k1"))))
        // And a song that listed no parts has none to hand on.
        assertEquals(remaining, CanvasDownloads.handOver(remaining, clip("own")))
    }

    private fun saved(id: String, album: String?, artist: String = "Beyoncé", uri: String = "content://$id") =
        SavedSongMetadata(videoId = id, title = id, artist = artist, albumName = album, uri = uri)

    @Test
    fun `an album's downloaded songs are found by its name and artist`() {
        val all = listOf(
            saved("a", "Lemonade"),
            saved("b", "LEMONADE", artist = "Beyonce & Jack White"),
            saved("c", "Lemonade", artist = "Somebody Else"),
            saved("d", "4"),
            saved("e", null),
            // The music video the same file also answers to.
            saved("a-video", "Lemonade", uri = "content://a"),
        )
        assertEquals(listOf("a", "b"), idsOfAlbum(all, "Lemonade", "Beyoncé"))
        // With no artist to go by, the name alone.
        assertEquals(listOf("a", "b", "c"), idsOfAlbum(all, "lemonade", ""))
        assertTrue(idsOfAlbum(all, "", "Beyoncé").isEmpty())
    }
}
