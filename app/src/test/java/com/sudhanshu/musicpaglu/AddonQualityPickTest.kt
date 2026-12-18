package com.sudhanshu.musicpaglu

import com.sudhanshu.musicpaglu.data.sources.SourceConfig
import com.sudhanshu.musicpaglu.data.sources.SourceKind
import com.sudhanshu.musicpaglu.data.sources.addon.AddonManifest
import com.sudhanshu.musicpaglu.data.sources.addon.AddonQualityOption
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The addon quality picker: the choices a manifest offers, and the pick sent on each network. */
class AddonQualityPickTest {
    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun manifest(settings: String) = json.decodeFromString(
        AddonManifest.serializer(),
        """{"id":"x","name":"X","resources":["search","stream"],"settings":$settings}""",
    )

    @Test
    fun `quality select lists its options with their labels`() {
        val m = manifest(
            """[{"key":"quality","type":"select","default":"high","options":[{"value":"lossless","label":"FLAC"},{"value":"high","label":"320 kbps"},{"value":"low"}]}]""",
        )
        assertEquals(
            listOf(AddonQualityOption("lossless", "FLAC"), AddonQualityOption("high", "320 kbps"), AddonQualityOption("low", "low")),
            m.qualityOptions,
        )
    }

    @Test
    fun `no choice to offer gives no options`() {
        assertTrue(manifest("[]").qualityOptions.isEmpty())
        assertTrue(manifest("""[{"key":"quality","options":[{"value":"high"}]}]""").qualityOptions.isEmpty())
        assertTrue(manifest("""[{"key":"region","options":[{"value":"us"},{"value":"uk"}]}]""").qualityOptions.isEmpty())
    }

    private val options = listOf(AddonQualityOption("lossless", "FLAC"), AddonQualityOption("high", "320 kbps"))

    @Test
    fun `each network has its own pick`() {
        val config = SourceConfig(kind = SourceKind.ADDON, qualityOptions = options, qualityWifi = "lossless", qualityMobile = "high")
        assertEquals("lossless", config.pickedQuality(metered = false))
        assertEquals("high", config.pickedQuality(metered = true))
        assertEquals("lossless", config.pickedQuality(metered = null))
    }

    @Test
    fun `automatic and dropped picks give null`() {
        val config = SourceConfig(kind = SourceKind.ADDON, qualityOptions = options, qualityMobile = "gone")
        assertNull(config.pickedQuality(metered = false))
        assertNull(config.pickedQuality(metered = true))
        assertNull(config.qualityLabel(config.qualityMobile))
        assertEquals("320 kbps", config.qualityLabel("high"))
    }

    @Test
    fun `old stored configs without picks still read`() {
        val config = json.decodeFromString(SourceConfig.serializer(), """{"id":"a","kind":"ADDON","baseUrl":"https://a.example"}""")
        assertTrue(config.qualityOptions.isEmpty())
        assertNull(config.qualityWifi)
        assertNull(config.qualityMobile)
    }
}
