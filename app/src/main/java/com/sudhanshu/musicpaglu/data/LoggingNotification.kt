package com.sudhanshu.musicpaglu.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.sudhanshu.musicpaglu.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * While Settings' "Enable logging" is on, a silent notification says so, with
 * Stop logging (and Share log) on it: the log can be ended from the shade
 * without going back to Settings. Its own low-importance channel, so no sound,
 * no vibration and no heads-up. A tap on it opens Settings where the switch
 * is. Shown by [LogRecorder] whenever a session starts or carries on at
 * launch, taken away when it ends.
 */
object LoggingNotification {
    private const val CHANNEL_ID = "logging"
    private const val NOTIFICATION_ID = 4417

    /** The Stop logging action's broadcast; see [LoggingStopReceiver]. */
    const val ACTION_STOP = "com.steeben.dial.logging.STOP"

    /** Set on the tap's intent: open Settings where the logging switch is. */
    const val EXTRA_OPEN_LOGGING = "bitchord.openLogging"

    private val _openRequested = MutableStateFlow(false)

    /** A tap on the notification asked for the logging settings. Cleared by [handled]. */
    val openRequested: StateFlow<Boolean> = _openRequested.asStateFlow()

    /** Reads an incoming intent: whether it is the notification's tap. */
    fun consume(intent: Intent?): Boolean {
        if (intent == null || !intent.getBooleanExtra(EXTRA_OPEN_LOGGING, false)) return false
        intent.removeExtra(EXTRA_OPEN_LOGGING)
        _openRequested.value = true
        return true
    }

    fun handled() {
        _openRequested.value = false
    }

    /** Shows (or keeps) the notification for a session writing to [file]. Nothing without the permission. */
    fun show(context: Context, file: File?) {
        val app = context.applicationContext
        runCatching {
            val manager = app.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, app.getString(R.string.logging_notification_channel), NotificationManager.IMPORTANCE_LOW).apply {
                        setSound(null, null)
                        enableVibration(false)
                        setShowBadge(false)
                    },
                )
            }
            val launch = app.packageManager.getLaunchIntentForPackage(app.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                ?.putExtra(EXTRA_OPEN_LOGGING, true)
            val open = launch?.let {
                PendingIntent.getActivity(app, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val stop = PendingIntent.getBroadcast(
                app,
                1,
                Intent(app, LoggingStopReceiver::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val builder = NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle(app.getString(R.string.logging_notification_title))
                .setContentText(app.getString(R.string.logging_notification_text))
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(open)
                .addAction(0, app.getString(R.string.logging_stop), stop)
            // Share: the log as it stands, while it goes on recording.
            file?.takeIf { it.exists() }?.let { log ->
                val share = PendingIntent.getActivity(
                    app,
                    2,
                    LogRecorder.shareIntent(app, log).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                builder.addAction(0, app.getString(R.string.share_log), share)
            }
            NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, builder.build())
        }
    }

    fun hide(context: Context) {
        runCatching { NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID) }
    }
}

/**
 * The notification's Stop logging: ends the session as the switch in Settings
 * does (the switch reads the same state, so it turns off at once if Settings
 * is open), with the app's window open or not, and takes the notification away.
 */
class LoggingStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LoggingNotification.ACTION_STOP) return
        LogRecorder.stop(context)
    }
}
