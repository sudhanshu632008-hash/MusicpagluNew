package com.sudhanshu.musicpaglu.widget

import android.annotation.SuppressLint
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Dial's tile in the quick settings panel. A tap opens the full player; with no
 * song to show, it opens the app as its icon does.
 *
 * A shortcut and not a switch, so it is always drawn as off.
 */
class PlayerTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { open() } else open()
    }

    // The Intent form is the only one before Android 14.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun open() {
        // What the playback service last published, so it answers while the app
        // is closed too: the queue comes back on that song when the app starts.
        val openPlayer = MediaWidgetSnapshot.load(this).hasTrack
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val requestCode = if (openPlayer) REQUEST_OPEN_PLAYER else REQUEST_OPEN_APP
            startActivityAndCollapse(launcherPendingIntent(this, requestCode, openPlayer))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launcherIntent(this, openPlayer))
        }
    }

    private companion object {
        // Apart from the widgets' codes: see MediaWidget and MediaWidgetPill.
        const val REQUEST_OPEN_PLAYER = 4
        const val REQUEST_OPEN_APP = 5
    }
}
