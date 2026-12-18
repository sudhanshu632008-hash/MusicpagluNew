package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.ui.components.ExplicitSongTitle
import com.sudhanshu.musicpaglu.data.model.Song

/**
 * The cover, the song's name and its artist on their way between the
 * player and the small header above a fully open queue. As the sheet goes
 * from the half rest to full they glide up from their places on the player
 * into the header's and shrink to its size; on the way down, the other way.
 *
 * Where each of the four is, in the window: the player's two as laid out at
 * the half rest (the player above the sheet keeps that layout all the way to
 * full), and the header's two. Plain fields, read by the flight's own layers
 * on each frame of the sheet's travel, which redraws them anyway.
 */
@Stable
internal class YtQueueFlight {
    /** Where the player's name and artist are in their crawl: the header's copies stand at the same place. */
    val titleMarquee = MarqueeShare()
    val artistMarquee = MarqueeShare()

    var mainArt: Rect = Rect.Zero
    var mainText: Rect = Rect.Zero
    var miniArt: Rect = Rect.Zero
    var miniText: Rect = Rect.Zero
    var origin: Offset = Offset.Zero

    /** Whether the player shows its still cover in its own place (not a clip, not a video). */
    var mainArtShown by mutableStateOf(true)

    /** The small cover beside the name, which the player shows in its place over a clip. */
    var creditsArt: Rect = Rect.Zero
    var creditsArtShown by mutableStateOf(false)

    /** Where the travelling cover starts, and its corner there; null for none to start from. */
    fun artSource(): Pair<Rect, androidx.compose.ui.unit.Dp>? = when {
        mainArtShown && mainArt.width > 0f -> mainArt to YT_ART_CORNER
        creditsArtShown && creditsArt.width > 0f -> creditsArt to YT_CREDITS_COVER_CORNER
        else -> null
    }
}

/** The player's flight to the header, for what is drawn inside the player: null outside it. */
internal val LocalYtQueueFlight = androidx.compose.runtime.compositionLocalOf<YtQueueFlight?> { null }

internal fun Modifier.reportsCreditsArt(flight: YtQueueFlight): Modifier =
    onGloballyPositioned { flight.creditsArt = it.boundsInRoot() }

/** How far the sheet is from the half rest to full, 0 to 1. */
internal fun ytQueueFlightAt(sheetValue: Float): Float =
    ((sheetValue - YT_SHEET_HALF) / (YT_SHEET_FULL - YT_SHEET_HALF)).coerceIn(0f, 1f)

/** Whether the travelling copies are what is on screen: between the half rest and full. */
internal fun ytQueueFlying(sheetValue: Float): Boolean = ytQueueFlightAt(sheetValue).let { it > 0f && it < 1f }

/** The square a cover fitted to [bounds] takes, centred in them. */
internal fun fittedSquare(bounds: Rect): Rect {
    val side = minOf(bounds.width, bounds.height)
    return Rect(Offset(bounds.center.x - side / 2f, bounds.center.y - side / 2f), Size(side, side))
}

/** Where a travelling picture is, [t] of the way from [from] to [to]. */
internal fun flightRect(from: Rect, to: Rect, t: Float): Rect = Rect(
    lerp(from.left, to.left, t),
    lerp(from.top, to.top, t),
    lerp(from.right, to.right, t),
    lerp(from.bottom, to.bottom, t),
)

internal fun Modifier.reportsMainArt(flight: YtQueueFlight): Modifier =
    onGloballyPositioned { flight.mainArt = fittedSquare(it.boundsInRoot()) }

internal fun Modifier.reportsMainText(flight: YtQueueFlight): Modifier =
    onGloballyPositioned { flight.mainText = it.boundsInRoot() }

internal fun Modifier.reportsMiniArt(flight: YtQueueFlight): Modifier =
    onGloballyPositioned { flight.miniArt = it.boundsInRoot() }

internal fun Modifier.reportsMiniText(flight: YtQueueFlight): Modifier =
    onGloballyPositioned { flight.miniText = it.boundsInRoot() }

/**
 * Drawn over the player and the sheet while they travel, and nothing at
 * either rest, where the player's own and the header's own are up. Only
 * above the sheet's top edge, as the player is.
 */
@Composable
internal fun YtQueueFlier(
    flight: YtQueueFlight,
    song: Song,
    art: PlayerArtwork,
    sheetValue: () -> Float,
    sheetTop: () -> Float,
) {
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { flight.origin = it.positionInRoot() }
            .drawWithContent {
                if (!ytQueueFlying(sheetValue())) return@drawWithContent
                clipRect(bottom = sheetTop() + 1f) { this@drawWithContent.drawContent() }
            },
    ) {
        // The player's own copy of the cover, which is in memory: the small
        // one the header shows may not be loaded yet when the trip starts.
        AsyncImage(
            model = rememberQueueFlightArt(flight, song, art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(YT_MINI_ART)
                .graphicsLayer {
                    val t = ytQueueFlightAt(sheetValue())
                    val to = flight.miniArt
                    if (to.width <= 0f) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    val source = flight.artSource()
                    val from = source?.first ?: to
                    val now = flightRect(from, to, t)
                    val s = now.width / size.width.coerceAtLeast(1f)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = s
                    scaleY = s
                    translationX = now.left - flight.origin.x
                    translationY = now.top - flight.origin.y
                    // No cover on the player to come from (a clip, a video): it comes in where it lands.
                    alpha = if (source != null) 1f else t
                    // The player's corner on its cover, the header's on its own.
                    shape = RoundedCornerShape(
                        lerp((source?.second ?: YT_MINI_ART_CORNER).toPx(), YT_MINI_ART_CORNER.toPx(), t) /
                            s.coerceAtLeast(0.02f),
                    )
                    clip = true
                }
                .background(Color.White.copy(alpha = 0.08f)),
        )
        // The name and the artist in the player's own type, drawn smaller on
        // the way up until they are the size the header sets them at.
        Box(
            Modifier
                // As wide as the player gives its words at the start and the
                // header at the end, so each ends a long name where it does.
                .layout { measurable, constraints ->
                    val t = ytQueueFlightAt(sheetValue())
                    val wide = lerp(flight.mainText.width, flight.miniText.width / YT_HEADER_TEXT_SCALE, t)
                    val w = wide.toInt().takeIf { it > 0 } ?: constraints.maxWidth
                    val placeable = measurable.measure(
                        constraints.copy(minWidth = 0, maxWidth = w.coerceAtMost(constraints.maxWidth)),
                    )
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                .graphicsLayer {
                    val t = ytQueueFlightAt(sheetValue())
                    val to = flight.miniText
                    val from = flight.mainText
                    if (to.height <= 0f || from.height <= 0f) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    val s = lerp(1f, YT_HEADER_TEXT_SCALE, t)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = s
                    scaleY = s
                    translationX = lerp(from.left, to.left, t) - flight.origin.x
                    translationY = lerp(from.top, to.top, t) - flight.origin.y
                },
        ) {
            YtCreditsWords(song)
        }
    }
}

/** The header's words are the player's, at this size. */
internal const val YT_HEADER_TEXT_SCALE = 0.72f

/** The player's title and artist type: the header has the same, smaller. */
@Composable
internal fun ytCreditsTitleStyle(): TextStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)

@Composable
internal fun ytCreditsArtistStyle(): TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W500)

/** [this] at [k] times its size. */
internal fun TextStyle.scaledBy(k: Float): TextStyle {
    if (k == 1f) return this
    fun TextUnit.times(): TextUnit = if (isSp) (value * k).sp else this
    return copy(fontSize = fontSize.times(), lineHeight = lineHeight.times(), letterSpacing = letterSpacing.times())
}

/**
 * The song's name and artist as the player sets them, at [scale] of their
 * size: the header above the full queue, and the copy on its way there.
 */
@Composable
internal fun YtCreditsWords(song: Song, modifier: Modifier = Modifier, scale: Float = 1f) {
    // Where the player's lines are in their crawl, where they crawl: these
    // copies stand at the same place, so a name part of the way along stays
    // part of the way along up here and back down again.
    val flight = LocalYtQueueFlight.current
    Column(modifier) {
        if (flight != null) {
            MarqueeText(
                text = song.title,
                style = ytCreditsTitleStyle().scaledBy(scale),
                color = PlayerInk,
                leading = if (song.isExplicit == true) {
                    { ExplicitBadge(PlayerInk) }
                } else {
                    null
                },
                share = flight.titleMarquee,
                follows = true,
            )
        } else {
            ExplicitSongTitle(song = song, style = ytCreditsTitleStyle().scaledBy(scale), color = PlayerInk)
        }
        Spacer(Modifier.height(2.dp * scale))
        if (flight != null) {
            ArtistCreditsMarquee(
                text = song.artist,
                credits = emptyList(),
                style = ytCreditsArtistStyle().scaledBy(scale),
                color = PlayerInk.copy(alpha = YT_ARTIST_ALPHA),
                onOpenArtist = { _, _ -> },
                share = flight.artistMarquee,
                follows = true,
            )
        } else {
            Text(
                text = song.artist,
                style = ytCreditsArtistStyle().scaledBy(scale),
                color = PlayerInk.copy(alpha = YT_ARTIST_ALPHA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The picture the header and the travelling cover show: the one the player
 * shows, so it is the same at both ends of the trip. Over a clip that is the
 * small cover beside the name; else the player's cover.
 */
@Composable
internal fun rememberQueueFlightArt(flight: YtQueueFlight, song: Song, art: PlayerArtwork): Any? {
    val beside = rememberRemoteArtworkUrl(song)
    return if (!flight.mainArtShown && flight.creditsArtShown && beside != null) beside else art.request
}

private val YT_MINI_ART = 44.dp
private val YT_MINI_ART_CORNER = 6.dp
