package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

/** The album page's credit skeleton: never a crash for a line height not in sp. */
class CreditLineHeightTest {
    private val density = Density(2.75f, fontScale = 1f)

    @Test
    fun aLineHeightInSpIsItsOwnHeight() {
        assertEquals(24.dp, creditLineHeight(24.sp, density))
    }

    @Test
    fun aLineHeightInEmOrNoneFallsBackInsteadOfThrowing() {
        assertEquals(24.dp, creditLineHeight(1.3.em, density))
        assertEquals(24.dp, creditLineHeight(TextUnit.Unspecified, density))
    }
}
