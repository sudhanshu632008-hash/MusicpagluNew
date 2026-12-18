package com.sudhanshu.musicpaglu.data.canvas

import java.io.File

/**
 * Which folder a downloaded song's cover and Canvas go in, under
 * `Music/Dial/Artist/Album/Song`:
 *
 * ```
 * Artist/Album/Cover.jpg          the album's cover, one for all of its songs
 * Artist/Album/Canvas.mp4         the album's animated cover, one for all of its songs
 * Artist/Album/Song/<audio file>
 * Artist/Album/Song/Lyrics.lrc
 * Artist/Album/Song/Cover.jpg     only a cover this one song has and the album has not
 * Artist/Album/Song/Canvas.mp4    only a clip of this one song: its Spotify Canvas, its
 *                                 music video, or an animated cover that is not the album's
 * ```
 *
 * Before, every song's folder had its own copy of the album's cover and of the
 * album's animated cover. A song's own art, where it has one, is in its own
 * folder and is that song's art; the album folder's is the album's, and every
 * other song's.
 *
 * A song off no album is filed as its own release (`Artist/Title/Title`) and
 * keeps everything in its own folder, as it always did. So does a file saved
 * before the folders, straight in `Music/Dial`.
 *
 * Only decisions and the folders themselves in here, with nothing of Android,
 * so the whole of it runs in a unit test. [SongFolderExtras] does the writing.
 */
internal object SongFolderLayout {

    const val COVER = "Cover.jpg"
    const val LYRICS = "Lyrics.lrc"

    /**
     * A cover or Canvas under the name the media scanner skips (see
     * [FolderArt]): the same name with this in front. Either name is the
     * same file to everything in here.
     */
    private const val HIDDEN = "."

    private val CANVAS = Regex("""\.?Canvas\.(mp4|webm)""")

    /** The cover's name, plain or [hidden]. */
    fun coverName(hidden: Boolean): String = if (hidden) HIDDEN + COVER else COVER

    /** The Canvas's name in [extension]'s container, plain or [hidden]. */
    fun canvasName(extension: String, hidden: Boolean): String = (if (hidden) HIDDEN else "") + "Canvas.$extension"

    /** Whether [name] is a cover's, under either name. */
    fun isCover(name: String): Boolean = name == COVER || name == HIDDEN + COVER

    /** The cover in [folder], under either name. */
    fun coverIn(folder: File): File? =
        File(folder, COVER).takeIf { it.isFile } ?: File(folder, HIDDEN + COVER).takeIf { it.isFile }

    /**
     * The name a cover or Canvas called [name] goes by when [hidden] is wanted
     * or not; null for anything else (a song, lyrics, a file being written). Pure.
     */
    fun artName(name: String, hidden: Boolean): String? = when {
        isCover(name) -> coverName(hidden)
        CANVAS.matches(name) -> canvasName(name.substringAfterLast('.'), hidden)
        else -> null
    }

    /** A Canvas whose writing was cut short: see [SongFolderExtras.writeCanvas]. */
    private val CANVAS_PART = Regex("""\.Canvas\.(mp4|webm)\.part""")

    /** Where a picture goes. */
    enum class Place {
        /** In the album's folder: the first of the album's songs to bring it. */
        ALBUM,

        /** In the song's own folder: its own art, or a song with no album folder. */
        SONG,

        /** Nowhere: the album's folder has this very picture already. */
        SHARED,
    }

    /**
     * The album's folder of the song saved in [songFolder]: the folder above it,
     * where the song is filed as `<root>/Artist/Album/Song` and that folder is
     * named for the song's album ([albumFolderName], as the downloads name it).
     * Null for a song with no album, and for a file anywhere else.
     */
    fun albumFolder(songFolder: File, albumFolderName: String?, root: String): File? {
        if (albumFolderName.isNullOrBlank()) return null
        val album = songFolder.parentFile ?: return null
        if (album.name != albumFolderName) return null
        if (album.parentFile?.parentFile?.name != root) return null
        return album
    }

    /** The Canvas file in [folder], whichever container it is in. */
    fun canvasIn(folder: File): File? = folder.listFiles()?.firstOrNull { it.isFile && CANVAS.matches(it.name) }

    /**
     * Where a song's [cover] goes. The album's folder takes the first one; a
     * song that brings the same picture adds nothing; a song that brings another
     * (a single with a sleeve of its own, filed under the album) keeps it.
     */
    fun coverPlace(albumFolder: File?, cover: ByteArray): Place {
        if (albumFolder == null) return Place.SONG
        val there = coverIn(albumFolder)
        return when {
            there == null -> Place.ALBUM
            there.length() == cover.size.toLong() && there.readBytes().contentEquals(cover) -> Place.SHARED
            else -> Place.SONG
        }
    }

    /**
     * Where a song's Canvas goes. [ofTheAlbum] says the clip is an animated
     * cover, which belongs to the release; a Spotify Canvas or a music video is
     * the song's own. [albumUrl] is the clip the album's folder holds, as far as
     * is known: an animated cover that is not that one is this song's own too.
     */
    fun canvasPlace(albumFolder: File?, ofTheAlbum: Boolean, url: String, albumUrl: String?): Place {
        if (albumFolder == null || !ofTheAlbum) return Place.SONG
        if (canvasIn(albumFolder) == null) return Place.ALBUM
        return if (albumUrl == url) Place.SHARED else Place.SONG
    }

    /**
     * The clip that is an album's, out of the animated covers saved for its
     * songs ([urls], one for each song that has one): the one most of them
     * share. A song with a different one has its own art; the album's page
     * shows the album's.
     */
    fun albumClip(urls: List<String>): String? =
        urls.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

    private fun isAlbumArt(file: File): Boolean =
        file.isFile && (isCover(file.name) || CANVAS.matches(file.name) || CANVAS_PART.matches(file.name))

    private fun isSongExtra(file: File): Boolean = isAlbumArt(file) || (file.isFile && file.name == LYRICS)

    /**
     * Another downloaded song, as the downloads record it: the [folder] its
     * audio file is in, and whether the Canvas saved for it is known to be its
     * own ([ownCanvas]) and so not the one in the album's folder.
     */
    class Other(val folder: File, val ownCanvas: Boolean)

    /**
     * Whether the clip saved for a song is its own and not the album folder's:
     * a Spotify Canvas or a music video always is ([ofTheAlbum] false), and so
     * is an animated cover that is not the one the album's folder holds
     * ([albumUrl], as far as is known). A song with no clip saved ([url] null),
     * and one whose album folder's clip is not known, has no clip of its own
     * that anybody knows of: the album's is left for it.
     */
    fun ownCanvas(url: String?, ofTheAlbum: Boolean, albumUrl: String?): Boolean =
        url != null && (!ofTheAlbum || (albumUrl != null && url != albumUrl))

    /** Whether [folder] has something that is not a song's cover, lyrics or Canvas: an audio file, by all likelihood. */
    private fun holdsASong(folder: File): Boolean = folder.listFiles()?.any { !isSongExtra(it) } == true

    /**
     * A song's audio file was deleted out of [songFolder]: takes away what was
     * saved beside it (its cover, lyrics and Canvas) and the folder. The
     * album's cover and Canvas go only when no other downloaded song uses them,
     * each for itself; then the album's folder when nothing is left in it, and
     * then the artist's.
     *
     * Who uses the album's art: every other song of the album that the
     * downloads record ([others]) and whose folder is there, and any folder
     * beside it that still holds an audio file the records don't know. Not a
     * song that has that art of its own: one with a `Cover.jpg` in its folder
     * does not use the album's cover, and one with a Canvas in its folder, or
     * whose saved clip is known to be another ([Other.ownCanvas]), does not use
     * the album's Canvas. A folder with nothing but a cover, lyrics or a Canvas
     * left in it, and no record, is no song at all.
     *
     * Only under `<root>/Artist/Album/Song`, only the files Dial writes there by
     * name, and nothing at all while the song's folder has anything else in it:
     * another song's audio file, or a file somebody put there. A file somebody
     * put in the album's folder keeps the album's art there too. Returns what
     * was deleted.
     */
    fun removeLeftBehind(songFolder: File, root: String, others: Collection<Other> = emptyList()): List<File> {
        val album = songFolder.parentFile ?: return emptyList()
        val artist = album.parentFile ?: return emptyList()
        if (artist.parentFile?.name != root) return emptyList()
        val removed = ArrayList<File>()
        val inSong = songFolder.listFiles() ?: return emptyList()
        if (inSong.any { !isSongExtra(it) }) return emptyList()
        inSong.forEach { if (it.delete()) removed += it }
        if (!songFolder.delete()) return removed
        val inAlbum = album.listFiles() ?: return removed
        if (inAlbum.any { it.isFile && !isAlbumArt(it) }) return removed
        val recorded = others
            .filter { it.folder.parentFile?.absoluteFile == album.absoluteFile }
            .associateBy { it.folder.name }
        val songs = inAlbum.filter { it.isDirectory && (it.name in recorded || holdsASong(it)) }
        val coverUsed = songs.any { coverIn(it) == null }
        val canvasUsed = songs.any { canvasIn(it) == null && recorded[it.name]?.ownCanvas != true }
        inAlbum.filter { it.isFile }.forEach { art ->
            val used = if (isCover(art.name)) coverUsed else canvasUsed
            if (!used && art.delete()) removed += art
        }
        // Neither goes while anything is left in it.
        if (album.delete() && artist.list()?.isEmpty() == true) artist.delete()
        return removed
    }
}
