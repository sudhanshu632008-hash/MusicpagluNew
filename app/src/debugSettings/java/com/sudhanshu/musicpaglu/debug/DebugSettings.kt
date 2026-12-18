package com.sudhanshu.musicpaglu.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.sudhanshu.musicpaglu.data.settings.QuickTheme
import com.sudhanshu.musicpaglu.data.settings.QuickThemes
import java.util.Locale

/*
 * Changes Dial's settings from one adb command, for checking a look on a test
 * device without tapping through Settings. Only in builds made with
 * -PdebugSettings (see app/build.gradle.kts): a release build has none of it.
 *
 *   adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd list
 *
 * See docs/debug-settings.md.
 */

/** One setting the command can read and write: its key, its type's values, and the setter Settings uses. */
internal class DebugSetting(
    val key: String,
    /** What the value is, for `list`: "boolean", "int", or an enum's names. */
    val type: String,
    val read: () -> Any?,
    /** Parses [String], calls the setting's own setter with it and gives back what it parsed; throws on a value it cannot take. */
    val write: (String) -> Any?,
)

internal fun bool(key: String, read: () -> Boolean, set: (Boolean) -> Unit) =
    DebugSetting(key, "boolean", read) { parseBoolean(it).also(set) }

internal fun int(key: String, read: () -> Int, set: (Int) -> Unit) =
    DebugSetting(key, "int", read) { it.trim().toInt().also(set) }

internal fun long(key: String, read: () -> Long, set: (Long) -> Unit) =
    DebugSetting(key, "long", read) { it.trim().toLong().also(set) }

internal fun float(key: String, read: () -> Float, set: (Float) -> Unit) =
    DebugSetting(key, "float", read) { it.trim().toFloat().also(set) }

internal fun string(key: String, read: () -> String?, set: (String) -> Unit) =
    DebugSetting(key, "string", read) { it.also(set) }

internal fun stringOrNull(key: String, read: () -> String?, set: (String?) -> Unit) =
    DebugSetting(key, "string (or null)", read) { it.takeUnless { v -> v == "null" }.also(set) }

internal fun <E : Enum<E>> enumKey(key: String, values: List<E>, read: () -> E, set: (E) -> Unit) =
    DebugSetting(key, values.joinToString("|") { it.name.lowercase(Locale.ROOT) }, read) { parseEnum(values, it).also(set) }

internal fun <E : Enum<E>> enumKeyOrNull(key: String, values: List<E>, read: () -> E?, set: (E?) -> Unit) =
    DebugSetting(key, values.joinToString("|") { it.name.lowercase(Locale.ROOT) } + "|null", read) {
        (if (it == "null") null else parseEnum(values, it)).also(set)
    }

/** "true"/"false", "on"/"off", "1"/"0". */
internal fun parseBoolean(text: String): Boolean = when (text.trim().lowercase(Locale.ROOT)) {
    "true", "on", "1", "yes" -> true
    "false", "off", "0", "no" -> false
    else -> throw IllegalArgumentException("not a boolean: $text")
}

/** An enum's value by its name, in any case, with - or _ or spaces between words. */
internal fun <E : Enum<E>> parseEnum(values: List<E>, text: String): E {
    val wanted = text.trim().replace('-', '_').replace(' ', '_').uppercase(Locale.ROOT)
    return values.firstOrNull { it.name == wanted }
        ?: throw IllegalArgumentException("not one of ${values.joinToString { it.name.lowercase(Locale.ROOT) }}: $text")
}

/**
 * Runs one command and gives back what to print: `list`, `dump`, `get <key>`,
 * `set <key> <value>`, `quick <default|apple|google|custom>`. Pure but for
 * the settings it touches, for the tests.
 */
internal fun runDebugCommand(cmd: String, key: String?, value: String?, table: Map<String, DebugSetting> = DebugSettingsTable.byKey): String =
    when (cmd.lowercase(Locale.ROOT)) {
        "list" -> table.values.joinToString("\n") { "${it.key} : ${it.type}" }
        "dump" -> table.values.joinToString("\n") { "${it.key} = ${it.read()}" }
        "get" -> {
            val setting = table[key] ?: error("unknown key: $key (try cmd=list)")
            "${setting.key} = ${setting.read()}"
        }
        "set" -> {
            val setting = table[key] ?: error("unknown key: $key (try cmd=list)")
            requireNotNull(value) { "set needs --es value" }
            val quickBefore = QuickThemes.active(
                com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.quickThemeSelected.value,
                QuickThemes.current(),
            )
            val before = setting.read()
            val given = setting.write(value)
            val after = setting.read()
            val quickAfter = QuickThemes.active(
                com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.quickThemeSelected.value,
                QuickThemes.current(),
            )
            buildString {
                append("${setting.key}: $before -> $after")
                if (after.toString() != given.toString()) {
                    // The setter kept the old value (a lock or rule) or put another in its place.
                    append(if (after.toString() == before.toString()) " (unchanged: a rule kept it)" else " (the setter changed the value given)")
                }
                if (quickBefore != quickAfter) {
                    append("; quick theme ${quickBefore?.name?.lowercase(Locale.ROOT) ?: "custom"} -> ${quickAfter?.name?.lowercase(Locale.ROOT) ?: "custom"}")
                }
            }
        }
        "quick" -> {
            val name = requireNotNull(key ?: value) { "quick needs --es key <default|apple|google|custom>" }
            if (name.equals("custom", ignoreCase = true)) {
                QuickThemes.selectCustom()
            } else {
                QuickThemes.select(parseEnum(QuickTheme.entries, name))
            }
            "quick theme: ${QuickThemes.active(com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.quickThemeSelected.value, QuickThemes.current())?.name?.lowercase(Locale.ROOT) ?: "custom"}"
        }
        "drive_fake" -> {
            // Stands in for Google in Cloud Sync's Google step: pending, cancelled, blocked,
            // developer, api_off, scope, network, success; off gives Google back.
            val name = requireNotNull(key ?: value) { "drive_fake needs --es value <pending|cancelled|blocked|developer|api_off|scope|network|success|off>" }
            com.sudhanshu.musicpaglu.data.sync.GoogleDriveAuth.debugFake =
                if (name.equals("off", ignoreCase = true)) null else parseEnum(com.sudhanshu.musicpaglu.data.sync.GoogleDriveAuth.DebugFake.entries, name)
            "drive fake: ${com.sudhanshu.musicpaglu.data.sync.GoogleDriveAuth.debugFake?.name?.lowercase(Locale.ROOT) ?: "off"}"
        }
        // Logging as Settings turns it on, and off as the notification's Stop does: the
        // same broadcast to LoggingStopReceiver, sent from inside the app.
        "logging" -> {
            val app = requireNotNull(DebugSettings.appContext) { "not installed yet" }
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> com.sudhanshu.musicpaglu.data.LogRecorder.start(app)
                "stop" -> app.sendBroadcast(
                    Intent(com.sudhanshu.musicpaglu.data.LoggingNotification.ACTION_STOP)
                        .setClass(app, com.sudhanshu.musicpaglu.data.LoggingStopReceiver::class.java),
                )
                null, "get" -> Unit
                else -> error("logging needs --es value <on|stop|get>")
            }
            "logging: ${if (com.sudhanshu.musicpaglu.data.LogRecorder.recording.value) "on" else "off"}"
        }
        // The nav bar's changes kept in memory only (not written, so not synced), for
        // trying the More menu's swap on a synced device; a restart brings the saved bar back.
        "nav_unsaved" -> {
            val settings = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> settings.keepNavTabsUnsaved(true)
                "off" -> settings.keepNavTabsUnsaved(false)
                null, "get" -> Unit
                else -> error("nav_unsaved needs --es value <on|off|get>")
            }
            "nav_unsaved: ${settings.navTabsUnsaved()}; bar: " +
                settings.navTabs.value.joinToString { "${it.item.name.lowercase(Locale.ROOT)}${if (it.enabled) "" else "(off)"}" }
        }
        // Speed, pitch and reverb heard but not written (so not synced), for
        // trying the Play button's hold control on a synced device.
        "fx_unsaved" -> {
            val settings = com.sudhanshu.musicpaglu.data.settings.AppSettings
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> settings.keepPlaybackFxUnsaved(true)
                "off" -> settings.keepPlaybackFxUnsaved(false)
                null, "get" -> Unit
                else -> error("fx_unsaved needs --es value <on|off|get>")
            }
            "fx_unsaved: ${settings.playbackFxUnsaved()}; ${settings.audioFx()}; chain ${settings.playbackFxChain.value}; " +
                "song ${com.sudhanshu.musicpaglu.data.settings.SongAudioFx.playingId} own ${com.sudhanshu.musicpaglu.data.settings.SongAudioFx.of(com.sudhanshu.musicpaglu.data.settings.SongAudioFx.playingId)}"
        }
        // SponsorBlock's settings changed in memory only (not written, so not synced):
        // "on" also turns SponsorBlock itself on for this run, for trying it on a synced device.
        "sponsorblock_unsaved" -> {
            val settings = com.sudhanshu.musicpaglu.data.settings.AppSettings
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> {
                    settings.keepSponsorBlockUnsaved(true)
                    settings.setSponsorBlockEnabled(true)
                }
                "off" -> settings.keepSponsorBlockUnsaved(false)
                null, "get" -> Unit
                else -> error("sponsorblock_unsaved needs --es value <on|off|get>")
            }
            "sponsorblock_unsaved: ${settings.sponsorBlockUnsaved()}; enabled: ${settings.sponsorBlockEnabled.value}; " +
                "categories: ${settings.sponsorBlockCategories.value.sorted()}; last: ${com.sudhanshu.musicpaglu.playback.SponsorBlockSkipper.lastEvent}"
        }
        // Seeks the player heard to --es value <ms>, as a listener's seek would.
        "player_seek" -> {
            val ms = requireNotNull(value?.toLongOrNull()) { "player_seek needs --es value <ms>" }
            val seek = requireNotNull(com.sudhanshu.musicpaglu.playback.SponsorBlockSkipper.debugSeek) { "no player yet" }
            android.os.Handler(android.os.Looper.getMainLooper()).post { seek(ms) }
            "player_seek: $ms"
        }
        // The Library's source picked in memory only (not written, so not synced), for
        // trying a server's library (Plex, Jellyfin) on a synced device.
        "library_unsaved" -> {
            val settings = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> settings.keepLibrarySourceUnsaved(true)
                "off" -> settings.keepLibrarySourceUnsaved(false)
                null, "get" -> Unit
                else -> error("library_unsaved needs --es value <on|off|get>")
            }
            "library_unsaved: ${settings.librarySourceUnsaved()}; source: ${settings.librarySource.value}"
        }
        // Podcast RSS feeds added and removed in memory only (not written, so not synced).
        "rss_unsaved" -> {
            val settings = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> settings.keepRssFeedsUnsaved(true)
                "off" -> settings.keepRssFeedsUnsaved(false)
                null, "get" -> Unit
                else -> error("rss_unsaved needs --es value <on|off|get>")
            }
            "rss_unsaved: ${settings.rssFeedsUnsaved()}; feeds: ${settings.rssFeeds.value}"
        }
        // The onboarding tour from its first step, as a preview: its theme picks are
        // only drawn and finishing it leaves the tour's "seen" flag as it was.
        "onboarding_preview" -> {
            val cue = com.sudhanshu.musicpaglu.ui.screens.OnboardingCue
            cue.previewRequests++
            "onboarding_preview: started (preview ${cue.preview})"
        }
        // The player's layout and style in memory only (the flows set, nothing written,
        // so nothing synced); "off" puts back what the settings hold.
        "player_preview" -> {
            val app = com.sudhanshu.musicpaglu.data.settings.AppSettings
            val name = value?.lowercase(Locale.ROOT)
            when (name) {
                null, "get" -> Unit
                "off" -> {
                    PlayerPreview.saved?.let { (layout, style) ->
                        app.playerLayout.value = layout
                        app.playerStyle.value = style
                    }
                    PlayerPreview.saved = null
                }
                else -> {
                    // <yt_music|material_you|...>[,<follow_app|glass|frost|solid>]
                    if (PlayerPreview.saved == null) PlayerPreview.saved = app.playerLayout.value to app.playerStyle.value
                    val parts = name.split(',')
                    app.playerLayout.value = parseEnum(com.sudhanshu.musicpaglu.data.settings.PlayerLayout.entries, parts[0])
                    parts.getOrNull(1)?.let {
                        app.playerStyle.value = parseEnum(com.sudhanshu.musicpaglu.data.settings.PlayerStyle.entries, it)
                    }
                }
            }
            "player_preview: ${if (PlayerPreview.saved != null) "on" else "off"}; layout ${app.playerLayout.value}, style ${app.playerStyle.value}"
        }
        // The look drawn (Quick Theme, app style) in memory only: nothing written or synced.
        "look_preview" -> {
            val preview = com.sudhanshu.musicpaglu.ui.screens.LookPreview
            val name = value?.lowercase(Locale.ROOT)
            when (name) {
                null, "get" -> Unit
                "off" -> {
                    preview.on = false
                    preview.quick = null
                    preview.style = null
                }
                else -> {
                    // <default|apple|google|custom>[,<glass|frost|solid>]
                    val parts = name.split(',')
                    preview.quick = parts[0].takeUnless { it == "custom" }?.let { parseEnum(QuickTheme.entries, it) }
                    preview.style = parts.getOrNull(1)?.let { parseEnum(com.sudhanshu.musicpaglu.data.settings.AppStyle.entries, it) }
                    preview.on = true
                }
            }
            "look_preview: ${if (preview.on) "${preview.quick?.name ?: "CUSTOM"} ${preview.style ?: "(settings' style)"}" else "off"}"
        }
        // Explore categories pinned and unpinned in memory only (not written, so not synced).
        "explore_pins_unsaved" -> {
            val dial = com.sudhanshu.musicpaglu.data.settings.DialSettings
            when (value?.lowercase(Locale.ROOT)) {
                "on" -> dial.keepExploreCategoryPinsUnsaved(true)
                "off" -> dial.keepExploreCategoryPinsUnsaved(false)
                null, "get" -> Unit
                else -> error("explore_pins_unsaved needs --es value <on|off|get>")
            }
            "explore_pins_unsaved: ${dial.exploreCategoryPinsUnsaved()}; pins: ${dial.exploreCategoryPins.value}"
        }
        else -> error("unknown cmd: $cmd (list, dump, get, set, quick, drive_fake, logging, nav_unsaved, fx_unsaved, rss_unsaved, explore_pins_unsaved, look_preview, player_preview, onboarding_preview)")
    }

/** The receiver itself: registered by [install] for adb's shell user only. */
private class DebugSettingsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val cmd = intent.getStringExtra("cmd") ?: "list"
        val key = intent.getStringExtra("key")
        val value = intent.getStringExtra("value")
        val result = runCatching { runDebugCommand(cmd, key, value) }
            .getOrElse { "error: ${it.message}" }
        result.lines().forEach { Log.i(TAG, it) }
        // Shown by `am broadcast` as data="…"
        resultData = result
    }
}

private const val TAG = "DebugSettings"

/** The action the command sends: under the app's own id. */
private const val ACTION = "com.steeben.dial.debug.SETTINGS"

/**
 * Registers the receiver, exported to adb but guarded by a permission only
 * the shell (and system) holds, so no other app can send to it. Called by
 * reflection from the app, only in builds that have this file.
 */
object DebugSettings {
    /** The app, for the commands that need one (logging). */
    @Volatile
    internal var appContext: Context? = null

    @JvmStatic
    fun install(context: Context) {
        appContext = context.applicationContext
        val filter = IntentFilter(ACTION)
        val handler = Handler(Looper.getMainLooper())
        val receiver = DebugSettingsReceiver()
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receiver, filter, "android.permission.DUMP", handler, Context.RECEIVER_EXPORTED)
        } else {
            app.registerReceiver(receiver, filter, "android.permission.DUMP", handler)
        }
        Log.i(TAG, "debug settings receiver ready: am broadcast -a $ACTION --es cmd list")
    }
}

/** What the player's layout and style were before "player_preview" changed them, to put back. */
private object PlayerPreview {
    var saved: Pair<com.sudhanshu.musicpaglu.data.settings.PlayerLayout, com.sudhanshu.musicpaglu.data.settings.PlayerStyle>? = null
}
