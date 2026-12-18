package com.sudhanshu.musicpaglu.debug

import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.DialSettings
import com.sudhanshu.musicpaglu.data.settings.LuckyDieStyle
import com.sudhanshu.musicpaglu.data.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The debug settings command: its table covers every setting, reads its values, and sets through the real setters. */
class DebugSettingsTableTest {
    /** Setters left out on purpose: secrets, and ones that set something other than their name says. */
    private val leftOut = setOf("web_dav_url", "web_dav_username", "web_dav_password", "lyrics_offset_song", "pin_art_refreshed")

    @Test
    fun everyOneValueSetterHasAnEntry() {
        val missing = mutableListOf<String>()
        for (owner in listOf(AppSettings::class.java, CustomizationSettings::class.java, DialSettings::class.java)) {
            for (method in owner.declaredMethods) {
                if (!method.name.startsWith("set") || method.parameterCount != 1 || method.name.contains('$')) continue
                if (!java.lang.reflect.Modifier.isPublic(method.modifiers)) continue
                val type = method.parameterTypes[0]
                val simple = type == java.lang.Boolean.TYPE || type == Integer.TYPE || type == java.lang.Float.TYPE ||
                    type == java.lang.Long.TYPE || type == String::class.java || type.isEnum
                if (!simple) continue
                val prop = method.name.removePrefix("set").replaceFirstChar { it.lowercase() }
                val key = prop.replace(Regex("(?<!^)(?=[A-Z])"), "_").lowercase()
                if (key in leftOut) continue
                if (DebugSettingsTable.byKey[key] == null && DebugSettingsTable.byKey.keys.none { it.endsWith(".$key") }) {
                    missing += "${owner.simpleName}.${method.name} ($key)"
                }
            }
        }
        if (missing.isNotEmpty()) fail("No debug settings entry for:\n" + missing.joinToString("\n"))
    }

    @Test
    fun valuesParseAsTheSettingsTakeThem() {
        assertTrue(parseBoolean("on"))
        assertFalse(parseBoolean("0"))
        assertEquals(ThemeMode.VIBRANT, parseEnum(ThemeMode.entries, "vibrant"))
        assertEquals(LuckyDieStyle.ACCENT, parseEnum(LuckyDieStyle.entries, "Accent"))
        try {
            parseBoolean("maybe")
            fail("took a non-boolean")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun setGoesThroughTheSettingsOwnSetter() {
        DialSettings.setLuckyDieStyle(LuckyDieStyle.CLASSIC)
        val out = runDebugCommand("set", "lucky_die_style", "accent")
        assertEquals(LuckyDieStyle.ACCENT, DialSettings.luckyDieStyle.value)
        assertTrue(out, out.startsWith("lucky_die_style: CLASSIC -> ACCENT"))
        assertEquals("lucky_die_style = ACCENT", runDebugCommand("get", "lucky_die_style", null))
        DialSettings.setLuckyDieStyle(LuckyDieStyle.CLASSIC)
    }

    @Test
    fun setSaysWhenTheSetterKeptOrChangedTheValue() {
        var flag = false
        var locked = 3
        var clamped = 0
        val table = listOf(
            bool("flag", { flag }) { flag = it },
            int("locked", { locked }) { },
            int("clamped", { clamped }) { clamped = it.coerceAtMost(10) },
        ).associateBy { it.key }
        // "on" is true: no note, though the words differ.
        assertEquals("flag: false -> true", runDebugCommand("set", "flag", "on", table))
        assertEquals("locked: 3 -> 3 (unchanged: a rule kept it)", runDebugCommand("set", "locked", "5", table))
        assertEquals("clamped: 0 -> 10 (the setter changed the value given)", runDebugCommand("set", "clamped", "40", table))
    }

    @Test
    fun listNamesEachKeyWithItsValues() {
        val list = runDebugCommand("list", null, null)
        assertTrue(list.contains("lucky_die_style : classic|accent"))
        assertTrue(list.contains("app_style : glass|frost|solid"))
    }
}
