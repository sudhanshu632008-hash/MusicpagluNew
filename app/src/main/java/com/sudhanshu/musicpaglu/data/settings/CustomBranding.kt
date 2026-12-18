package com.sudhanshu.musicpaglu.data.settings

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.sudhanshu.musicpaglu.AppIcon
import com.sudhanshu.musicpaglu.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/**
 * Stores optional user-chosen custom branding:
 * - A gallery image cropped & scaled to 512x512 PNG in [context.filesDir]
 * - A custom display name (blank falls back to default "Music Paglu")
 * - Pinned home-screen shortcut creation via [ShortcutManagerCompat]
 */
object CustomBranding {
    private const val PREFS_NAME = "musicpaglu_custom_branding"
    private const val KEY_APP_NAME = "custom_app_name"
    private const val ICON_FILE = "custom_app_icon.png"

    val appName = MutableStateFlow("")
    val iconRevision = MutableStateFlow(0)

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        appName.value = prefs.getString(KEY_APP_NAME, "").orEmpty()
    }

    fun resolvedName(defaultName: String = "Music Paglu"): String =
        appName.value.trim().ifBlank { defaultName }

    fun setAppName(context: Context, name: String) {
        val cleaned = name.trim().take(32)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_NAME, cleaned)
            .apply()
        appName.value = cleaned
    }

    fun iconFile(context: Context): File = File(context.filesDir, ICON_FILE)

    fun hasCustomIcon(context: Context): Boolean = iconFile(context).exists()

    fun loadCustomBitmap(context: Context): Bitmap? {
        val file = iconFile(context)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun saveCustomIcon(context: Context, uri: Uri): Boolean = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return false
        val size = minOf(raw.width, raw.height)
        val x = (raw.width - size) / 2
        val y = (raw.height - size) / 2
        val square = Bitmap.createBitmap(raw, x, y, size, size)
        val scaled = Bitmap.createScaledBitmap(square, 512, 512, true)
        iconFile(context).outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (square !== raw) square.recycle()
        if (scaled !== square) scaled.recycle()
        raw.recycle()
        iconRevision.value++
        true
    }.getOrDefault(false)

    fun clearCustomIcon(context: Context) {
        runCatching { iconFile(context).delete() }
        iconRevision.value++
    }

    fun pinCustomShortcut(context: Context): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val label = resolvedName()
        val bmp = loadCustomBitmap(context)
        val icon = if (bmp != null) {
            IconCompat.createWithAdaptiveBitmap(bmp)
        } else {
            IconCompat.createWithResource(context, AppIcon.current(context).iconRes)
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "musicpaglu_custom_home")
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }
}
