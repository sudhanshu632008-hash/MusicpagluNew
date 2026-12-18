package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** The Accent die's three colours: its ground, a lit square and an unlit one. */
data class AccentDieColors(val ground: Color, val lit: Color, val unlit: Color)

/** WCAG's contrast ratio between two colours, 1 (none) to 21 (black on white). */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

/**
 * The Accent die: a solid ground in [secondary], the lit squares in
 * [primary], with no glow. The ground keeps its hue and moves away in
 * lightness from the squares (darker under light squares, lighter under dark
 * ones) until the two are [MIN_DIE_CONTRAST] apart; if the ground alone
 * cannot get there, the squares move the other way too. An unlit square is
 * the ground a little way toward the lit colour: there to see, but dim.
 */
fun accentDieColors(primary: Color, secondary: Color): AccentDieColors {
    var lit = primary.copy(alpha = 1f)
    val darkenGround = lit.luminance() >= 0.18f
    val (h, s, l0) = hsl(secondary.copy(alpha = 1f))
    var l = l0
    var ground = Color.hsl(h, s, l.coerceIn(0f, 1f))
    var steps = 0
    while (contrastRatio(ground, lit) < MIN_DIE_CONTRAST && steps < 40) {
        l = if (darkenGround) l - 0.025f else l + 0.025f
        if (l <= 0.04f || l >= 0.96f) {
            // The ground is as far as it goes: push the squares the other way.
            lit = lerp(lit, if (darkenGround) Color.White else Color.Black, 0.15f)
            l = l.coerceIn(0.04f, 0.96f)
        }
        ground = Color.hsl(h, s, l.coerceIn(0f, 1f))
        steps++
    }
    return AccentDieColors(ground = ground, lit = lit, unlit = lerp(ground, lit, UNLIT_SHARE))
}

/** The least contrast between the ground and a lit square: WCAG's 4.5:1 for text. */
const val MIN_DIE_CONTRAST: Float = 4.5f

/** How far an unlit square is from the ground toward the lit colour. */
private const val UNLIT_SHARE = 0.2f

private fun hsl(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val l = (mx + mn) / 2f
    val d = mx - mn
    if (d == 0f) return Triple(0f, 0f, l)
    val s = (d / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    val h = when (mx) {
        r -> 60f * (((g - b) / d) % 6f)
        g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
    return Triple((h + 360f) % 360f, s, l)
}
