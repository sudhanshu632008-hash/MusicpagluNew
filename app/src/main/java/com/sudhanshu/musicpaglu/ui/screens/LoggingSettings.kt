package com.sudhanshu.musicpaglu.ui.screens

import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.LogRecorder
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.ui.components.IosSwitch
import kotlinx.coroutines.launch
import java.io.File

/**
 * Advanced's "Enable logging": a switch that records everything the app logs
 * until it is switched off, then offers the log to share or to save to the
 * phone's storage. It stays on over a launch of the app: see [LogRecorder].
 */
@Composable
internal fun EnableLoggingRow(title: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recording by LogRecorder.recording.collectAsStateWithLifecycle()
    var finished by remember { mutableStateOf<File?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { target ->
        val file = finished ?: return@rememberLauncherForActivityResult
        if (target == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = LogRecorder.saveTo(context.contentResolver, file, target)
            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                context,
                context.getString(if (saved) R.string.log_saved else R.string.log_save_failed),
                Toast.LENGTH_SHORT,
                if (saved) com.sudhanshu.musicpaglu.ui.components.ToastGlyph.DONE else com.sudhanshu.musicpaglu.ui.components.ToastGlyph.ERROR,
            ).show()
            if (saved) finished = null
        }
    }
    // Android 13 on: the notification that ends logging from the shade needs
    // the permission. Asked once, the first time logging is turned on;
    // logging goes on either way, and the notification shows once allowed.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && LogRecorder.recording.value) {
            com.sudhanshu.musicpaglu.data.LoggingNotification.show(context, LogRecorder.currentFile)
        }
    }
    val toggle: (Boolean) -> Unit = { on ->
        if (on) {
            LogRecorder.start(context)
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED &&
                LogRecorder.askNotificationsOnce(context)
            ) {
                askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            finished = LogRecorder.stop(context)
        }
    }

    SettingsRow(
        icon = Icons.Rounded.BugReport,
        title = title,
        subtitle = stringResource(if (recording) R.string.enable_logging_running else R.string.enable_logging_subtitle),
        trailing = { IosSwitch(checked = recording, onCheckedChange = { toggle(it) }) },
        onClick = { toggle(!recording) },
    )

    finished?.let { file ->
        AlertDialog(
            onDismissRequest = { finished = null },
            title = { Text(stringResource(R.string.log_ready_title)) },
            text = {
                Text(stringResource(R.string.log_ready_message, Formatter.formatShortFileSize(context, file.length())))
            },
            confirmButton = {
                TextButton(onClick = {
                    context.startActivity(LogRecorder.shareIntent(context, file))
                    finished = null
                }) { Text(stringResource(R.string.share_log)) }
            },
            dismissButton = {
                TextButton(onClick = { saveLauncher.launch(file.name) }) {
                    Text(stringResource(R.string.save_log))
                }
            },
        )
    }
}

/** Storage's "Download canvases": save each downloaded song's Canvas with it. */
@Composable
internal fun DownloadCanvasesRow(title: String) {
    val on by AppSettings.downloadCanvases.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    // Turned on, it needs full file access first: Android's own page for it
    // opens, and the setting comes on once Dial is back with it granted.
    var asked by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle, asked) {
        val watcher = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && asked) {
                asked = false
                if (fullFileAccess()) AppSettings.setDownloadCanvases(true)
            }
        }
        lifecycle.addObserver(watcher)
        onDispose { lifecycle.removeObserver(watcher) }
    }
    val turn: (Boolean) -> Unit = { wanted ->
        if (!wanted || fullFileAccess() || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) {
            AppSettings.setDownloadCanvases(wanted)
        } else {
            asked = true
            val page = android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                android.net.Uri.parse("package:${context.packageName}"),
            )
            runCatching { context.startActivity(page) }.onFailure {
                runCatching {
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            }
        }
    }
    SettingsRow(
        icon = Icons.Rounded.Movie,
        title = title,
        subtitle = stringResource(R.string.download_canvases_subtitle),
        trailing = { IosSwitch(checked = on, onCheckedChange = turn) },
        onClick = { turn(!on) },
    )
}

/**
 * Storage's "Hide from Google Photos": the covers and Canvas videos beside
 * exported downloads in Music/Dial go by hidden names, so gallery apps skip
 * them, and the music stays where every app sees it (see [com.sudhanshu.musicpaglu.data.canvas.FolderArt]).
 * Only exported downloads have that folder: with Export Compatible Downloads
 * off, the switch is greyed with a line saying so.
 */
@Composable
internal fun HideFolderArtRow(title: String) {
    val on by AppSettings.hideFolderArt.collectAsStateWithLifecycle()
    val exported by AppSettings.exportDownloads.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val turn: (Boolean) -> Unit = { wanted ->
        AppSettings.setHideFolderArt(wanted)
        com.sudhanshu.musicpaglu.data.canvas.FolderArt.reconcile(context)
    }
    SettingsRow(
        icon = Icons.Rounded.HideImage,
        title = title,
        subtitle = stringResource(if (exported) R.string.hide_folder_art_subtitle else R.string.hide_folder_art_needs_export),
        enabled = exported,
        trailing = { IosSwitch(checked = on && exported, onCheckedChange = turn, enabled = exported) },
        onClick = { turn(!on) },
    )
}

/** Whether Dial has full file access (Android 11 and up); below that it is not asked for. */
private fun fullFileAccess(): Boolean =
    android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R &&
        android.os.Environment.isExternalStorageManager()
