package com.sudhanshu.musicpaglu.ui.wrapped

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.replay.cacheForSharing
import com.sudhanshu.musicpaglu.ui.replay.formatListening
import com.sudhanshu.musicpaglu.ui.replay.grouped
import com.sudhanshu.musicpaglu.ui.replay.localizedLabel
import com.sudhanshu.musicpaglu.ui.replay.saveToGallery
import com.sudhanshu.musicpaglu.ui.replay.sendIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class WrappedPosterAspect(val width: Int, val height: Int, val previewRatio: Float) {
    STORY_9_16(1080, 1920, 9f / 16f),
    FEED_1_1(1080, 1080, 1f),
}

/**
 * Renders an exportable high-res **Dial Wrapped** Bento Summary Card in either
 * **9:16 Stories (`1080×1920`)** or **1:1 Feed (`1080×1080`)**, pulling its
 * dynamic color palette from the user's #1 album/song artwork.
 */
suspend fun renderWrappedBentoPoster(
    context: Context,
    deck: WrappedDeck,
    holder: String,
    aspect: WrappedPosterAspect,
): Bitmap = coroutineScope {
    val summary = deck.summary
    val topArtists = summary.artists.take(5)
    val topSongs = summary.songs.take(5)
    val urls = buildList {
        summary.songs.firstOrNull()?.song?.thumbnailUrl?.let(::add)
        topArtists.mapNotNullTo(this) { it.artworkUrl }
        topSongs.mapNotNullTo(this) { it.song.thumbnailUrl }
    }.distinct()

    val bitmaps = urls.associateWith { url ->
        async(Dispatchers.IO) { loadSoftBitmap(context, url) }
    }.mapValues { it.value.await() }

    withContext(Dispatchers.Default) {
        val w = aspect.width
        val h = aspect.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)

        val heroArt = summary.songs.firstOrNull()?.song?.thumbnailUrl?.let { bitmaps[it] }
            ?: topArtists.firstOrNull()?.artworkUrl?.let { bitmaps[it] }
        val (bg1, bg2, accent) = extractBentoColors(heroArt)

        // 1. Dynamic artwork-derived gradient backdrop + ambient glow blobs
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bg1, bg2, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.82f,
                h * 0.16f,
                w * 0.72f,
                ColorUtils.setAlphaComponent(accent, 115),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        val pad = 56f
        val isSquare = aspect == WrappedPosterAspect.FEED_1_1
        val contentW = w - pad * 2f

        // 2. Header: DIAL WRAPPED badge + Period + Holder
        val kickerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = if (isSquare) 28f else 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isSquare) 56f else 74f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 185)
            textSize = if (isSquare) 26f else 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        var y = if (isSquare) 96f else 148f
        c.drawText("MUSIC PAGLU WRAPPED", pad, y, kickerPaint)
        y += if (isSquare) 60f else 82f
        c.drawText(summary.localizedLabel(context), pad, y, titlePaint)
        if (holder.isNotBlank()) {
            y += if (isSquare) 38f else 48f
            c.drawText(holder, pad, y, subPaint)
        }
        y += if (isSquare) 36f else 54f

        // 3. Bento Row 1: Total Minutes Card + Top Song Hero Art Card
        val heroCardH = if (isSquare) 186f else 270f
        val gap = 24f
        val leftW = contentW * 0.56f
        val rightW = contentW - leftW - gap

        val minutesRect = RectF(pad, y, pad + leftW, y + heroCardH)
        drawGlassCard(c, minutesRect, 32f)
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isSquare) 68f else 92f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(grouped(summary.minutes), minutesRect.left + 32f, minutesRect.top + (if (isSquare) 96f else 132f), numPaint)
        c.drawText(
            context.getString(R.string.minutes_listened).lowercase(Locale.getDefault()),
            minutesRect.left + 34f,
            minutesRect.top + (if (isSquare) 136f else 182f),
            subPaint,
        )
        c.drawText(
            "${grouped(summary.totalPlays.toLong())} ${context.getString(R.string.stats_plays).lowercase(Locale.getDefault())} · ${summary.activeDays}d",
            minutesRect.left + 34f,
            minutesRect.bottom - 26f,
            TextPaint(subPaint).apply { color = accent; textSize = if (isSquare) 22f else 26f; typeface = Typeface.DEFAULT_BOLD },
        )

        val artRect = RectF(minutesRect.right + gap, y, pad + contentW, y + heroCardH)
        drawGlassCard(c, artRect, 32f)
        val thumbSize = if (isSquare) 110f else 156f
        val thumbRect = RectF(
            artRect.left + 26f,
            artRect.centerY() - thumbSize * 0.5f,
            artRect.left + 26f + thumbSize,
            artRect.centerY() + thumbSize * 0.5f,
        )
        drawRoundedBitmap(c, heroArt, thumbRect, 20f, circular = false, fallbackColor = accent)
        val topLabelX = thumbRect.right + 22f
        val topMaxW = (artRect.right - 22f - topLabelX).coerceAtLeast(60f)
        val leadSong = summary.songs.firstOrNull()
        c.drawText(
            "#1 SONG",
            topLabelX,
            thumbRect.top + 32f,
            TextPaint(kickerPaint).apply { textSize = if (isSquare) 20f else 24f },
        )
        val leadTitle = TextUtils.ellipsize(
            leadSong?.song?.title.orEmpty(),
            TextPaint(titlePaint).apply { textSize = if (isSquare) 28f else 34f },
            topMaxW,
            TextUtils.TruncateAt.END,
        ).toString()
        c.drawText(
            leadTitle,
            topLabelX,
            thumbRect.top + (if (isSquare) 70f else 84f),
            TextPaint(titlePaint).apply { textSize = if (isSquare) 28f else 34f },
        )
        val leadArtist = TextUtils.ellipsize(
            leadSong?.song?.artist.orEmpty(),
            TextPaint(subPaint).apply { textSize = if (isSquare) 22f else 26f },
            topMaxW,
            TextUtils.TruncateAt.END,
        ).toString()
        c.drawText(
            leadArtist,
            topLabelX,
            thumbRect.top + (if (isSquare) 102f else 124f),
            TextPaint(subPaint).apply { textSize = if (isSquare) 22f else 26f },
        )

        y += heroCardH + gap

        // 4. Bento Row 2: Top 5 Artists + Top 5 Songs side by side
        val listCardH = if (isSquare) 444f else 840f
        val colW = (contentW - gap) * 0.5f
        val artistsRect = RectF(pad, y, pad + colW, y + listCardH)
        val songsRect = RectF(artistsRect.right + gap, y, pad + contentW, y + listCardH)

        drawGlassCard(c, artistsRect, 32f)
        drawGlassCard(c, songsRect, 32f)

        drawRankedPosterList(
            canvas = c,
            rect = artistsRect,
            heading = context.getString(R.string.top_artists).uppercase(Locale.getDefault()),
            accent = accent,
            isSquare = isSquare,
            circular = true,
            rows = topArtists.map { Triple(it.title, formatListening(context, it.ms), bitmaps[it.artworkUrl]) },
        )
        drawRankedPosterList(
            canvas = c,
            rect = songsRect,
            heading = context.getString(R.string.top_songs).uppercase(Locale.getDefault()),
            accent = accent,
            isSquare = isSquare,
            circular = false,
            rows = topSongs.map { Triple(it.song.title, it.song.artist, bitmaps[it.song.thumbnailUrl]) },
        )

        y += listCardH + gap

        // 5. Bento Row 3: Standout Personality Pill + Watermark
        val footerRect = RectF(pad, y, pad + contentW, (h - pad).coerceAtLeast(y + 110f))
        drawGlassCard(c, footerRect, 28f)
        val personaStr = context.getString(
            when (deck.clockPersona) {
                ClockPersona.EARLY_BIRD -> R.string.stats_persona_morning
                ClockPersona.AFTERNOON_GROOVER -> R.string.stats_persona_afternoon
                ClockPersona.EVENING_LISTENER -> R.string.stats_persona_evening
                ClockPersona.NIGHT_OWL -> R.string.stats_persona_night
            },
        )
        val footerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isSquare) 30f else 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerY = footerRect.centerY() + (if (isSquare) 10f else 13f)
        c.drawText(personaStr, footerRect.left + 32f, footerY, footerTitlePaint)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 165)
            textSize = if (isSquare) 24f else 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        c.drawText("MUSIC PAGLU", footerRect.right - 32f, footerY, brandPaint)

        out
    }
}

private fun drawRankedPosterList(
    canvas: Canvas,
    rect: RectF,
    heading: String,
    accent: Int,
    isSquare: Boolean,
    circular: Boolean,
    rows: List<Triple<String, String, Bitmap?>>,
) {
    val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        textSize = if (isSquare) 22f else 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }
    canvas.drawText(heading, rect.left + 28f, rect.top + (if (isSquare) 46f else 58f), headPaint)

    val startY = rect.top + (if (isSquare) 72f else 98f)
    val rowHeight = ((rect.bottom - 24f - startY) / 5f).coerceAtLeast(56f)
    val artSize = if (isSquare) 52f else 84f

    val rankPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(Color.WHITE, 140)
        textSize = if (isSquare) 24f else 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = if (isSquare) 24f else 31f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(Color.WHITE, 165)
        textSize = if (isSquare) 18f else 23f
    }

    rows.forEachIndexed { idx, (title, sub, bmp) ->
        val cy = startY + idx * rowHeight + rowHeight * 0.5f
        rankPaint.color = if (idx == 0) accent else ColorUtils.setAlphaComponent(Color.WHITE, 140)
        canvas.drawText("${idx + 1}", rect.left + 28f, cy + 10f, rankPaint)

        val artLeft = rect.left + (if (isSquare) 62f else 72f)
        val artRect = RectF(artLeft, cy - artSize * 0.5f, artLeft + artSize, cy + artSize * 0.5f)
        drawRoundedBitmap(canvas, bmp, artRect, if (circular) artSize * 0.5f else 12f, circular, accent)

        val textX = artRect.right + 16f
        val maxW = (rect.right - 22f - textX).coerceAtLeast(40f)
        val cleanTitle = TextUtils.ellipsize(title, namePaint, maxW, TextUtils.TruncateAt.END).toString()
        val cleanSub = TextUtils.ellipsize(sub, subPaint, maxW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(cleanTitle, textX, cy - (if (isSquare) 2f else 4f), namePaint)
        canvas.drawText(cleanSub, textX, cy + (if (isSquare) 21f else 26f), subPaint)
    }
}

private fun drawGlassCard(canvas: Canvas, rect: RectF, radius: Float) {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(122, 10, 10, 14)
    }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(56, 255, 255, 255)
    }
    canvas.drawRoundRect(rect, radius, radius, fill)
    canvas.drawRoundRect(rect, radius, radius, stroke)
}

private fun drawRoundedBitmap(
    canvas: Canvas,
    bitmap: Bitmap?,
    rect: RectF,
    radius: Float,
    circular: Boolean,
    fallbackColor: Int,
) {
    if (bitmap == null) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(fallbackColor, 180) }
        if (circular) {
            canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.5f, p)
        } else {
            canvas.drawRoundRect(rect, radius, radius, p)
        }
        return
    }
    val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    val scale = maxOf(rect.width() / bitmap.width, rect.height() / bitmap.height)
    val dx = rect.left + (rect.width() - bitmap.width * scale) * 0.5f
    val dy = rect.top + (rect.height() - bitmap.height * scale) * 0.5f
    shader.setLocalMatrix(Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) })
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
    if (circular) {
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.5f, paint)
    } else {
        canvas.drawRoundRect(rect, radius, radius, paint)
    }
}

private fun extractBentoColors(bitmap: Bitmap?): Triple<Int, Int, Int> {
    if (bitmap == null) {
        return Triple(Color.rgb(22, 18, 38), Color.rgb(12, 10, 18), Color.rgb(255, 78, 106))
    }
    val p = Palette.from(bitmap).generate()
    val vibrant = p.vibrantSwatch?.rgb ?: p.lightVibrantSwatch?.rgb ?: Color.rgb(255, 78, 106)
    val darkMuted = p.darkMutedSwatch?.rgb ?: p.darkVibrantSwatch?.rgb ?: Color.rgb(20, 18, 30)
    val bg1 = ColorUtils.blendARGB(darkMuted, Color.BLACK, 0.35f)
    val bg2 = ColorUtils.blendARGB(vibrant, Color.BLACK, 0.78f)
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(vibrant, hsl)
    hsl[1] = hsl[1].coerceIn(0.62f, 0.92f)
    hsl[2] = hsl[2].coerceIn(0.56f, 0.72f)
    val accent = ColorUtils.HSLToColor(hsl)
    return Triple(bg1, bg2, accent)
}

private suspend fun loadSoftBitmap(context: Context, url: String): Bitmap? = runCatching {
    val req = ImageRequest.Builder(context)
        .data(url.artworkAt(CARD_ART_PX))
        .allowHardware(false)
        .build()
    val res = SingletonImageLoader.get(context).execute(req) as? SuccessResult ?: return null
    res.image.toBitmap()
}.getOrNull()

// ── Interactive Share Sheet with 9:16 & 1:1 Aspect Toggle ───────────────────

@Composable
internal fun WrappedShareSheet(
    deck: WrappedDeck,
    holder: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var aspect by remember { mutableStateOf(WrappedPosterAspect.STORY_9_16) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(deck, aspect) {
        saved = false
        bitmap = null
        bitmap = runCatching { renderWrappedBentoPoster(context, deck, holder, aspect) }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.wrapped_share_card),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.W800,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        // 9:16 Stories vs 1:1 Feed toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                WrappedPosterAspect.STORY_9_16 to stringResource(R.string.wrapped_aspect_story),
                WrappedPosterAspect.FEED_1_1 to stringResource(R.string.wrapped_aspect_square),
            ).forEach { (choice, label) ->
                val selected = choice == aspect
                val bg by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    tween(180),
                    label = "aspectToggle",
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .clickable {
                            if (!selected) {
                                haptics.play(Haptic.Select)
                                aspect = choice
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.W800,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Preview
        Box(
            modifier = Modifier
                .height(if (aspect == WrappedPosterAspect.STORY_9_16) 330.dp else 280.dp)
                .aspectRatio(aspect.previewRatio)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = bitmap, label = "wrappedPosterPreview") { bmp ->
                if (bmp == null) {
                    CircularProgressIndicator()
                } else {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Save + Share buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f))
                    .clickable(enabled = bitmap != null && !saved) {
                        val bmp = bitmap ?: return@clickable
                        scope.launch {
                            if (saveToGallery(context, bmp, deck.summary.label, prefix = "dial-wrapped")) {
                                haptics.play(Haptic.ToggleOn)
                                saved = true
                            }
                        }
                    }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(if (saved) R.string.saved else R.string.wrapped_save_image),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W800,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(enabled = bitmap != null) {
                        val bmp = bitmap ?: return@clickable
                        scope.launch {
                            val uri = cacheForSharing(context, bmp, fileName = "dial-wrapped.png") ?: return@launch
                            haptics.play(Haptic.Tap)
                            context.startActivity(
                                Intent.createChooser(sendIntent(uri), context.getString(R.string.dial_wrapped)),
                            )
                            onDismiss()
                        }
                    }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.share),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W800,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}
