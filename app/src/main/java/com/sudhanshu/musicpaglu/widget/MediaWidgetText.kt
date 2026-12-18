package com.sudhanshu.musicpaglu.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import com.sudhanshu.musicpaglu.R
import kotlin.math.roundToInt

/**
 * The song name and artist of a widget, drawn in the app's own typeface.
 *
 * A widget's text views take their face from the layout file, and cannot be
 * told another at run time, so the text is drawn here, into a transparent bitmap
 * the size of the widget that lies over the cover, under the buttons. The places
 * are those the layouts gave the text views (see widget_media_wide and
 * widget_media_compact), so the two read as one.
 */
internal object MediaWidgetText {

    private const val PREFS = "bitchord_settings"

    /** How the app is set in type, read off disk: a widget may be drawn by a fresh process. */
    private class Face(val allo: Boolean, val weight: Int, val roundness: Int, val opticalSize: Int)

    private fun face(context: Context): Face {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Allo unless the listener chose Classic: the default of the app's setting.
        val allo = p.getString("custom_app_font", null) != "CLASSIC"
        return Face(
            allo = allo,
            weight = p.getInt("custom_allo_weight", 0).coerceIn(-300, 300),
            roundness = p.getInt("custom_allo_roundness", 50).coerceIn(0, 100),
            opticalSize = p.getInt("custom_allo_optical_size", 25).coerceIn(9, 32),
        )
    }

    private fun paint(context: Context, face: Face, weight: Int, sp: Float, scale: Float, argb: Int): TextPaint {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        paint.color = argb
        paint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            sp,
            context.resources.displayMetrics,
        ) * scale
        if (face.allo) {
            paint.typeface = ResourcesCompat.getFont(context, R.font.allo_variable)
            // The same axes the app's own text asks for (see alloFamily).
            val wght = (weight + face.weight).coerceIn(100, 900)
            paint.fontVariationSettings = "'wght' $wght, 'ROND' ${face.roundness}, 'opsz' ${face.opticalSize}"
        } else {
            paint.typeface = ResourcesCompat.getFont(
                context,
                if (weight >= 600) R.font.sf_pro_display_semibold else R.font.sf_pro_display_regular,
            ) ?: Typeface.DEFAULT
        }
        return paint
    }

    /**
     * The text layer for a widget of [widthPx] × [heightPx], or null when no text is shown.
     * [pxPerDp] and [scale] are the bitmap's, so the places hold at any size.
     */
    fun render(
        context: Context,
        title: String?,
        artist: String?,
        wide: Boolean,
        top: Boolean,
        controls: Boolean,
        align: WidgetSettings.TextAlign,
        widthPx: Int,
        heightPx: Int,
        pxPerDp: Float,
        scale: Float,
    ): Bitmap? {
        if (title == null && artist == null) return null
        val face = face(context)
        val titlePaint = paint(context, face, 600, if (wide) 14f else 13f, scale, 0xFFFFFFFF.toInt())
        val artistPaint = paint(context, face, 400, 12f, scale, 0xB3FFFFFF.toInt())
        fun dp(value: Float) = value * pxPerDp

        // The box the text goes in, and where its first line starts.
        val left: Float
        val right: Float
        val lines = listOfNotNull(title?.let { it to titlePaint }, artist?.let { it to artistPaint })
        fun lineHeight(paint: TextPaint) = paint.fontMetrics.descent - paint.fontMetrics.ascent
        val gap = dp(2f)
        val block = lines.sumOf { lineHeight(it.second).toDouble() }.toFloat() + gap * (lines.size - 1)
        val blockTop: Float
        if (wide) {
            left = dp(14f)
            if (top) {
                right = widthPx - dp(14f)
                blockTop = dp(10f)
            } else {
                right = widthPx - dp(4f + 8f) - if (controls) dp(3 * 44f) else 0f
                val band = dp(60f)
                blockTop = heightPx - band + (band - block) / 2f
            }
        } else {
            // Over the buttons, centred in the old layout: set inside the band's own inset.
            left = dp(8f + 4f)
            right = widthPx - dp(8f + 4f)
            blockTop = if (top) {
                dp(8f)
            } else {
                heightPx - dp(4f + 3f) - (if (controls) dp(40f) else 0f) - block
            }
        }
        val room = (right - left).coerceAtLeast(1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        var y = blockTop
        for ((text, paint) in lines) {
            val shown = TextUtils.ellipsize(text, paint, room, TextUtils.TruncateAt.END).toString()
            val textWidth = paint.measureText(shown)
            val x = when (align) {
                WidgetSettings.TextAlign.LEFT -> left
                WidgetSettings.TextAlign.CENTER -> left + (room - textWidth) / 2f
                WidgetSettings.TextAlign.RIGHT -> right - textWidth
            }
            canvas.drawText(shown, x, y - paint.fontMetrics.ascent, paint)
            y += lineHeight(paint) + gap
        }
        return bitmap
    }
}
