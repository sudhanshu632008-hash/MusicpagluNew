package com.sudhanshu.musicpaglu.widget

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder

/**
 * Tells the widgets the app was closed.
 *
 * The system calls a service's `onTaskRemoved` when the app is swiped away,
 * but only for a service that has been started, not one that is just bound.
 * The playback service is started only once something plays, so closing the
 * app before that (or after it had stopped) gave the widgets no word, and they
 * kept the cover. This does nothing else: the activity starts it, and when the
 * task goes it marks the app closed, redraws the widgets, and stops.
 */
class AppWindowService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onTaskRemoved(rootIntent: Intent?) {
        MediaWidgetSnapshot.markUi(this, false)
        MediaWidget.refreshNow(this)
        stopSelf()
    }

    companion object {
        fun start(context: Context) {
            // Refused if the app is not allowed to start one: nothing is lost
            // but the notice of a close.
            runCatching { context.startService(Intent(context, AppWindowService::class.java)) }
        }
    }
}
