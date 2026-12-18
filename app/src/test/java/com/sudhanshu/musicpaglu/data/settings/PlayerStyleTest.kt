package com.sudhanshu.musicpaglu.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerStyleTest {
    @Test
    fun followAppWearsTheAppStyle() {
        for (app in AppStyle.entries) {
            assertEquals(app, PlayerStyle.FOLLOW_APP.resolve(app, glassSupported = true))
        }
    }

    @Test
    fun ownChoiceWinsOverTheApp() {
        assertEquals(AppStyle.FROST, PlayerStyle.FROST.resolve(AppStyle.GLASS, glassSupported = true))
        assertEquals(AppStyle.GLASS, PlayerStyle.GLASS.resolve(AppStyle.SOLID, glassSupported = true))
        assertEquals(AppStyle.SOLID, PlayerStyle.SOLID.resolve(AppStyle.FROST, glassSupported = true))
    }

    @Test
    fun glassFallsBackToFrostWithoutSupport() {
        assertEquals(AppStyle.FROST, PlayerStyle.GLASS.resolve(AppStyle.SOLID, glassSupported = false))
        assertEquals(listOf(PlayerStyle.FOLLOW_APP, PlayerStyle.FROST, PlayerStyle.SOLID), PlayerStyle.choices(false))
    }
}
