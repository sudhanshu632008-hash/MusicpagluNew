package com.sudhanshu.musicpaglu.download

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore

/**
 * Opens the phone's file manager on the folder a download is saved in, from
 * a long press on the player's Download chip.
 */
object DownloadFolder {

    /** The folder as a path under shared storage, as "Music/Dial". */
    fun relativePath(context: Context, savedUri: String?): String {
        val fromFile = savedUri?.let { Uri.parse(it) }?.takeIf { it.scheme == "content" }?.let { uri ->
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.MediaColumns.RELATIVE_PATH),
                    null,
                    null,
                    null,
                )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            }.getOrNull()
        }
        return (fromFile ?: DownloadStore.activeRelativePath()).trim('/')
    }

    /**
     * Whether downloads are kept in this app's own storage, where no file
     * manager can reach them: [savedUri] is a file there, or, for a song not
     * saved yet, "Export compatible downloads" is off.
     */
    fun isPrivate(context: Context, savedUri: String?): Boolean {
        val uri = savedUri?.let { Uri.parse(it) }
        if (uri == null) return !com.sudhanshu.musicpaglu.data.settings.AppSettings.exportDownloads.value
        if (uri.scheme != "file") return false
        val path = uri.path ?: return false
        return path.startsWith(context.filesDir.absolutePath)
    }

    /**
     * Opens the folder of [savedUri] (or the downloads folder, for a song
     * not saved yet). Returns false when no app on the phone opens folders.
     */
    fun open(context: Context, savedUri: String?): Boolean {
        val path = relativePath(context, savedUri)
        // The system's own Files app, on the folder.
        val document = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "primary:$path",
        )
        val attempts = listOf(
            // The system's Files first, named, so no other app that claims
            // folders (an installer, say) is offered instead.
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(document, DocumentsContract.Document.MIME_TYPE_DIR)
                .setPackage("com.google.android.documentsui"),
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(document, DocumentsContract.Document.MIME_TYPE_DIR)
                .setPackage("com.android.documentsui"),
            Intent(Intent.ACTION_VIEW).setDataAndType(document, DocumentsContract.Document.MIME_TYPE_DIR),
            // Other file managers take a folder this way.
            Intent(Intent.ACTION_VIEW).setDataAndType(
                Uri.parse("file://" + Environment.getExternalStorageDirectory().absolutePath + "/" + path),
                "resource/folder",
            ),
        )
        for (intent in attempts) {
            // No read grant: the folder's uri is not this app's to grant, and
            // asking for it threw, which read as no app being able to open it.
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // The next way.
            } catch (_: SecurityException) {
                // The next way.
            } catch (_: android.os.FileUriExposedException) {
                // The next way.
            }
        }
        return false
    }
}
