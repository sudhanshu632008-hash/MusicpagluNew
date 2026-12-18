package com.sudhanshu.musicpaglu.data.canvas

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParser
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.download.DownloadFolder
import com.sudhanshu.musicpaglu.download.DownloadStore
import java.io.File
import java.io.OutputStream

/**
 * What goes beside a downloaded song's audio file under
 * Music/Dial/Artist/Album/Song: its Canvas as a video file, its cover and its
 * lyrics. The album's cover and the album's animated cover are in the album's
 * folder, one copy for all of its songs; the song's own folder has its lyrics
 * and any art that is this song's alone. [SongFolderLayout] has the rule.
 * "Download canvases" asks for full file access to do it: the media
 * library Dial saves through takes only audio files in the Music folder.
 *
 * The Canvas is read back out of the saved copy the player uses offline (see
 * [CanvasDownloads]), so nothing is fetched twice: an Apple clip's HLS pieces
 * one after the other (its init segment, then each part) make one MP4.
 *
 * These files are for the listener and for other apps. Dial itself plays a
 * Canvas from its saved copy and draws a cover from the audio file's own, so
 * nothing here is read back, and a file moved or deleted by hand breaks nothing.
 */
@OptIn(UnstableApi::class)
internal object SongFolderExtras {

    private const val TAG = "BitChord"

    /** Which clip each album folder's Canvas file was written from: the folder's path to the clip's url. */
    private const val PREFS = "song_folder_art"

    // Songs of one album finish together, and each brings the same cover and
    // the same clip: one at a time decides where its own goes and writes it.
    private val coverLock = Any()
    private val canvasLock = Any()

    private fun albumFolderOf(songFolder: File, albumName: String?): File? = SongFolderLayout.albumFolder(
        songFolder,
        albumName?.takeIf { it.isNotBlank() }?.let(DownloadStore::folderNameFor),
        DownloadStore.activeFolder().substringAfterLast('/').ifEmpty { DownloadStore.FOLDER },
    )

    /** Whether Dial may write video and other files in the Music folder. */
    fun allowed(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

    /**
     * The song's folder on disk, from where its audio file was saved, or null
     * where that is not in shared storage (kept in the app) or can't be read.
     */
    fun folderOf(context: Context, savedUri: String?): File? {
        if (savedUri == null || DownloadFolder.isPrivate(context, savedUri)) return null
        val uri = Uri.parse(savedUri)
        if (uri.scheme == "file") return uri.path?.let { File(it).parentFile }
        val relative = DownloadFolder.relativePath(context, savedUri)
        @Suppress("DEPRECATION")
        return File(Environment.getExternalStorageDirectory(), relative)
    }

    /**
     * Writes the Canvas saved as [stored] as `Canvas.mp4` (or the music
     * video's own container), through [read], the saved copy: into the album's
     * folder when it is the album's animated cover and the folder has none, into
     * [songFolder] when it is this song's own, and nowhere when the album's
     * folder has that clip already.
     */
    fun writeCanvas(
        context: Context,
        songFolder: File,
        albumName: String?,
        stored: CanvasDownloads.Stored,
        read: DataSource.Factory,
    ) = synchronized(canvasLock) {
        runCatching {
            val albumFolder = albumFolderOf(songFolder, albumName)
            val record = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val place = SongFolderLayout.canvasPlace(
                albumFolder = albumFolder,
                ofTheAlbum = stored.musicVideoId == null && !stored.spotify,
                url = stored.url,
                albumUrl = albumFolder?.let { record.getString(it.absolutePath, null) },
            )
            val folder = when (place) {
                SongFolderLayout.Place.SHARED -> return@runCatching
                SongFolderLayout.Place.ALBUM -> albumFolder ?: songFolder
                SongFolderLayout.Place.SONG -> songFolder
            }
            if (!folder.exists()) folder.mkdirs()
            val isHls = stored.musicVideoId == null && stored.url.substringBefore('?').lowercase().endsWith(".m3u8")
            val extension = if (isHls || stored.url.contains("mp4", ignoreCase = true)) "mp4" else "webm"
            // Under the hidden name while Storage's "Hide from Google Photos" is on: see [FolderArt].
            val target = File(folder, SongFolderLayout.canvasName(extension, FolderArt.hidden))
            File(folder, SongFolderLayout.canvasName(extension, !FolderArt.hidden)).delete()
            val part = File(folder, ".Canvas.$extension.part")
            part.outputStream().use { sink ->
                if (isHls) copyHls(stored, read, sink) else copy(read, stored.musicVideoId?.let { "music-video:$it" }, stored.url, sink)
            }
            if (!part.renameTo(target)) error("could not finish ${target.name}")
            if (place == SongFolderLayout.Place.ALBUM) record.edit().putString(folder.absolutePath, stored.url).apply()
            MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), null, null)
        }.onFailure { TrackLog.w(TAG, "couldn't put the Canvas beside ${songFolder.path}: ${it.message}") }
        Unit
    }

    /**
     * Writes the lyrics as `Lyrics.lrc` in the song's [folder], and the cover
     * as `Cover.jpg`: in the album's folder for the first of its songs, nowhere
     * for a song that has the same cover, and in [folder] for a song with a
     * cover of its own or with no album.
     */
    fun writeCoverAndLyrics(context: Context, folder: File, song: Song, cover: ByteArray?, lyrics: String?) {
        runCatching {
            if (!folder.exists()) folder.mkdirs()
            lyrics?.takeIf { it.isNotBlank() }?.let { File(folder, SongFolderLayout.LYRICS).writeText(it) }
            if (cover == null) return@runCatching
            val written = synchronized(coverLock) {
                val albumFolder = albumFolderOf(folder, song.albumName)
                val into = when (SongFolderLayout.coverPlace(albumFolder, cover)) {
                    SongFolderLayout.Place.SHARED -> return@synchronized null
                    SongFolderLayout.Place.ALBUM -> albumFolder ?: folder
                    SongFolderLayout.Place.SONG -> folder
                }
                File(into, SongFolderLayout.coverName(!FolderArt.hidden)).delete()
                File(into, SongFolderLayout.coverName(FolderArt.hidden)).also { it.writeBytes(cover) }
            } ?: return@runCatching
            MediaScannerConnection.scanFile(context, arrayOf(written.absolutePath), null, null)
        }.onFailure { TrackLog.w(TAG, "couldn't put the cover or lyrics of '${song.title}' in ${folder.path}: ${it.message}") }
    }

    /**
     * The other downloaded songs filed in the album folder [songFolder] is in,
     * off the downloads' records ([saved]: a song's id to where its file is),
     * each with whether the Canvas saved for it is its own. [ids] narrows the
     * records to the ones worth asking where they are: the album's.
     */
    private fun othersIn(
        context: Context,
        songFolder: File,
        ids: Collection<String>,
        saved: Map<String, String>,
    ): List<SongFolderLayout.Other> {
        val album = songFolder.parentFile?.absoluteFile ?: return emptyList()
        val albumUrl = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(album.absolutePath, null)
        val clips = CanvasDownloads.index.value
        return ids.mapNotNull { id ->
            val folder = runCatching { folderOf(context, saved[id]) }.getOrNull() ?: return@mapNotNull null
            if (folder.parentFile?.absoluteFile != album || folder.absoluteFile == songFolder.absoluteFile) {
                return@mapNotNull null
            }
            val clip = clips[id]
            SongFolderLayout.Other(
                folder = folder,
                ownCanvas = SongFolderLayout.ownCanvas(
                    url = clip?.url,
                    ofTheAlbum = clip != null && clip.musicVideoId == null && !clip.spotify,
                    albumUrl = albumUrl,
                ),
            )
        }
    }

    /**
     * The song saved in [songFolder] was deleted: its cover, lyrics and Canvas
     * go with it. The album's cover and Canvas go only when no other downloaded
     * song uses them: [ids] are the album's other songs and [saved] where each
     * one's file is, as the downloads have them now, with the deleted song out.
     * See [SongFolderLayout.removeLeftBehind] for who uses what, and for what
     * is never touched.
     */
    fun removeLeftBehind(context: Context, songFolder: File, ids: Collection<String>, saved: Map<String, String>) {
        runCatching {
            val removed = synchronized(coverLock) {
                synchronized(canvasLock) {
                    SongFolderLayout.removeLeftBehind(
                        songFolder,
                        DownloadStore.activeFolder().substringAfterLast('/').ifEmpty { DownloadStore.FOLDER },
                        othersIn(context, songFolder, ids, saved),
                    )
                }
            }
            if (removed.isEmpty()) return@runCatching
            // An album folder that is gone has no Canvas to be the same as.
            val record = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            removed.mapNotNull { it.parentFile?.absolutePath }.distinct()
                .filter { record.contains(it) && SongFolderLayout.canvasIn(File(it)) == null }
                .takeIf { it.isNotEmpty() }
                ?.let { gone ->
                    val edit = record.edit()
                    gone.forEach { edit.remove(it) }
                    edit.apply()
                }
            // The media library listed the pictures and the video: tell it they are gone.
            MediaScannerConnection.scanFile(context, removed.map { it.absolutePath }.toTypedArray(), null, null)
        }.onFailure { TrackLog.w(TAG, "couldn't clear ${songFolder.path}: ${it.message}") }
    }

    private fun copyHls(stored: CanvasDownloads.Stored, read: DataSource.Factory, sink: OutputStream) {
        val parser = HlsPlaylistParser()
        val top = parser.parse(Uri.parse(stored.url), readAll(read, null, stored.url).inputStream())
        val media = when (top) {
            is HlsMediaPlaylist -> top
            is HlsMultivariantPlaylist -> {
                val variant = top.variants[stored.variant ?: 0]
                parser.parse(variant.url, readAll(read, null, variant.url.toString()).inputStream()) as HlsMediaPlaylist
            }
            else -> error("not a playlist")
        }
        var lastInit: String? = null
        for (segment in media.segments) {
            segment.initializationSegment?.let { init ->
                val key = init.url + "@" + init.byteRangeOffset
                if (key != lastInit) {
                    copy(read, null, resolve(media.baseUri, init.url), sink, init.byteRangeOffset, init.byteRangeLength)
                    lastInit = key
                }
            }
            copy(read, null, resolve(media.baseUri, segment.url), sink, segment.byteRangeOffset, segment.byteRangeLength)
        }
    }

    private fun resolve(base: String, url: String): String = androidx.media3.common.util.UriUtil.resolve(base, url)

    private fun readAll(read: DataSource.Factory, key: String?, url: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        copy(read, key, url, out)
        return out.toByteArray()
    }

    private fun copy(
        read: DataSource.Factory,
        key: String?,
        url: String,
        sink: OutputStream,
        offset: Long = 0L,
        length: Long = androidx.media3.common.C.LENGTH_UNSET.toLong(),
    ) {
        val source = read.createDataSource()
        val spec = DataSpec.Builder()
            .setUri(url)
            .setPosition(offset)
            .setLength(length)
            .apply { if (key != null) setKey(key) }
            .build()
        try {
            source.open(spec)
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = source.read(buffer, 0, buffer.size)
                if (n == androidx.media3.common.C.RESULT_END_OF_INPUT) break
                sink.write(buffer, 0, n)
            }
        } finally {
            source.close()
        }
    }
}
