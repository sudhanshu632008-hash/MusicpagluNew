package com.sudhanshu.musicpaglu.data.canvas

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.download.DownloadStore
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Storage's "Hide from Google Photos": the covers and Canvas videos saved
 * beside exported downloads in `Music/Dial` go by hidden names (`.Cover.jpg`,
 * `.Canvas.mp4`), which Android's media scanner skips, so gallery apps such as
 * Google Photos do not show them. The music itself keeps its names and stays
 * in every app's library. No `.nomedia` file: that would hide the music too,
 * from other players and from Dial's own Downloads.
 *
 * New art is written under the name the switch says ([SongFolderLayout.coverName],
 * [SongFolderLayout.canvasName]); [reconcile] renames what is there already,
 * either way, in the background. A pass cut short (the app closed half way)
 * is picked up again at the next start: a rename is the same whether it is
 * the first or the second time it is asked for, and the pass is only marked
 * done once it has gone through the whole folder.
 */
object FolderArt {
    private const val PREFS = "dial_folder_art"
    private const val KEY_APPLIED = "applied_hidden"
    private const val TAG = "FolderArt"

    private val running = AtomicBoolean(false)

    /** Whether new covers and Canvas videos go by hidden names now. */
    val hidden: Boolean get() = AppSettings.hideFolderArt.value

    /**
     * Brings the folder in line with the switch, in the background, when the
     * last pass done was for the other state (or never finished). Nothing to
     * do, and nothing done, when they agree.
     */
    fun reconcile(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wanted = hidden
        if (prefs.contains(KEY_APPLIED) && prefs.getBoolean(KEY_APPLIED, false) == wanted) return
        // Never switched and nothing to undo: the plain names are what is there.
        if (!prefs.contains(KEY_APPLIED) && !wanted) return
        if (!running.compareAndSet(false, true)) return
        Thread {
            try {
                val target = hidden
                val renamed = renameAll(app, target)
                prefs.edit().putBoolean(KEY_APPLIED, target).commit()
                TrackLog.i(TAG, "folder art ${if (target) "hidden" else "shown"}: $renamed renamed")
                // The switch moved again while this ran: once more, for the latest.
                if (hidden != target) {
                    running.set(false)
                    reconcile(app)
                    return@Thread
                }
            } catch (e: Exception) {
                TrackLog.w(TAG, "couldn't rename the folder art: ${e.message}")
            } finally {
                running.set(false)
            }
        }.apply { name = "folder-art"; isDaemon = true }.start()
    }

    /**
     * Every cover and Canvas under `Music/Dial` renamed to its [hide] name,
     * the media library told of both the old name (gone) and the new (skipped
     * when hidden). Where both names are there, the one already in place
     * wins and the other goes. Returns how many were renamed.
     */
    private fun renameAll(context: Context, hide: Boolean): Int {
        @Suppress("DEPRECATION")
        val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        val activeSub = DownloadStore.activeFolder()
        val root = if (activeSub.isEmpty()) musicDir else File(musicDir, activeSub)
        if (!root.isDirectory) return 0
        val changed = ArrayList<String>()
        var count = 0
        root.walkTopDown().filter { it.isFile }.forEach { file ->
            val name = SongFolderLayout.artName(file.name, hide) ?: return@forEach
            if (name == file.name) return@forEach
            val target = File(file.parentFile, name)
            val done = if (target.exists()) file.delete() else file.renameTo(target)
            if (done) {
                count++
                changed += file.absolutePath
                if (target.exists()) changed += target.absolutePath
            } else {
                TrackLog.w(TAG, "couldn't rename ${file.path}")
            }
        }
        if (changed.isNotEmpty()) MediaScannerConnection.scanFile(context, changed.toTypedArray(), null, null)
        return count
    }
}
