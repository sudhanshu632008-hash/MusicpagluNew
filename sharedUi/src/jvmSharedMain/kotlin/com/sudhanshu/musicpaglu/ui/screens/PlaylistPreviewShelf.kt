package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.CARD_ART_PX
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.PlayingAccent
import com.sudhanshu.musicpaglu.ui.components.contextClick
import com.sudhanshu.musicpaglu.ui.components.longPressMenuClickable
import com.sudhanshu.musicpaglu.ui.components.thumbnailBorder
import com.sudhanshu.musicpaglu.ui.player.rememberArtworkColors
import org.jetbrains.compose.resources.stringResource

/**
 * What the playlist cards on Home do with their songs, given by the caller
 * that can play them. Provided only on For You: there each shelf of playlists
 * is drawn as [PlaylistPreviewShelf], as YouTube Music has it.
 */
@Immutable
class PlaylistPreviewActions(
    /** Plays [songs] from [index], with the playlist [item] as where they came from. */
    val onSongClick: (item: ShelfItem, songs: List<Song>, index: Int) -> Unit,
    /** A song's own menu, from the ⋮ at the end of its row. */
    val onSongMenu: (Song) -> Unit,
)

/**
 * The app's own surface for a card in a page, as its style has it (Glass,
 * Frost or Solid), tinted with the colour given. Set by the app; null for a
 * plain fill.
 */
val LocalStyledCardSurface =
    staticCompositionLocalOf<(@Composable Modifier.(androidx.compose.foundation.shape.CornerBasedShape, Color) -> Modifier)?> { null }

/** How strongly the cover's colour tints the card's glass, frost or fill. */
private const val CARD_TINT = 0.45f

/** Set by Home on For You; null elsewhere, where playlists stay ordinary cards. */
val LocalPlaylistPreviews = staticCompositionLocalOf<PlaylistPreviewActions?> { null }

/** How many of each playlist's songs its card lists. */
private const val PREVIEW_SONGS = 3

/**
 * The first page of songs of each playlist a card has shown, by browse id, for
 * as long as the app runs: a card scrolled away and back shows them at once.
 */
private object PlaylistPreviewCache {
    val songs = mutableStateMapOf<String, List<Song>>()
}

/** Whether every card on this shelf is a playlist (or a mix), which opens a page of songs. */
internal fun HomeShelf.isPlaylistShelf(): Boolean =
    items.isNotEmpty() && items.all { it.videoId == null && it.browseId?.startsWith("VL") == true }

/**
 * A shelf of playlists as YouTube Music draws "Fresh finds, old favorites":
 * one wide card for each, most of the screen across with the next one
 * showing at the side. On each card: the cover in the middle, the name and
 * the line under it with a play button, and the playlist's first three songs.
 * The card takes the colour of its cover, darkened.
 *
 * A tap on the card opens the playlist. A tap on a song plays the playlist
 * from that song; the play button plays it from the start.
 */
@Composable
internal fun PlaylistPreviewShelf(
    shelf: HomeShelf,
    actions: PlaylistPreviewActions,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(shelf.title, shelf.subtitle)
        BoxWithConstraints {
            // The next card shows at the side, as on YouTube Music.
            val cardWidth = min(maxWidth - PAGE_GUTTER * 2 - 28.dp, 420.dp)
            ShelfRowForPreviews(shelf.title) {
                items(shelf.items, key = { it.browseId ?: it.title }) { item ->
                    PlaylistPreviewCard(
                        item = item,
                        actions = actions,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfRowForPreviews(
    title: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    com.sudhanshu.musicpaglu.ui.components.ShelfRow(
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun PlaylistPreviewCard(
    item: ShelfItem,
    actions: PlaylistPreviewActions,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val browseId = item.browseId
    val songs = browseId?.let { PlaylistPreviewCache.songs[it] }
    LaunchedEffect(browseId) {
        if (browseId == null || PlaylistPreviewCache.songs.containsKey(browseId)) return@LaunchedEffect
        YtMusicRepository.browseSongs(browseId).getOrNull()?.songs
            ?.filterNot { it.videoId.isBlank() }
            ?.let { PlaylistPreviewCache.songs[browseId] = it }
    }
    // The card's colour: the cover's most common colour, darkened well down
    // so white text stands on it, as YouTube Music's cards are.
    val palette = rememberArtworkColors(item.thumbnailUrl)
    // In the light theme the same hue, light, under dark text.
    val lightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val target = remember(palette, lightTheme) {
        playlistCardColor(palette.art).let {
            if (lightTheme) androidx.compose.ui.graphics.lerp(it, Color.White, 0.78f) else it
        }
    }
    val fill by animateColorAsState(
        targetValue = target,
        animationSpec = tween(400),
        label = "playlistCardFill",
    )
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            // In the app's style (Glass, Frost or Solid), tinted with the
            // cover's colour; a plain fill of that colour where the app gives none.
            .then(
                LocalStyledCardSurface.current?.invoke(Modifier, shape, fill.copy(alpha = CARD_TINT))
                    ?: Modifier.clip(shape).background(fill).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f)),
            )
            .clip(shape)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress)
            .padding(bottom = 10.dp),
    ) {
        Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.43f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .thumbnailBorder(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = localizeCardSubtitle(item.subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f))
                    .clickable(enabled = !songs.isNullOrEmpty()) {
                        songs?.let { actions.onSongClick(item, it, 0) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(Res.string.play),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        // The first songs, or room held for them while they load, so the
        // card does not grow under the finger.
        androidx.compose.animation.AnimatedContent(
            targetState = songs?.take(PREVIEW_SONGS),
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            contentKey = { it == null },
            label = "playlistCardSongs",
        ) { shown ->
            Column {
                if (shown == null) {
                    repeat(PREVIEW_SONGS) { PreviewRowPlaceholder() }
                } else {
                    shown.forEachIndexed { index, song ->
                        val current = currentSong?.videoId == song.videoId
                        PreviewSongRow(
                            song = song,
                            isCurrent = current,
                            onClick = { songs?.let { actions.onSongClick(item, it, index) } },
                            onMenu = { actions.onSongMenu(song) },
                        )
                    }
                    // A short playlist keeps the card as tall as the others.
                    repeat(PREVIEW_SONGS - shown.size) { Spacer(Modifier.height(PREVIEW_ROW_HEIGHT)) }
                }
            }
        }
    }
}

/**
 * A card's colour from its cover's [colors]: the hue of the most colourful
 * of them that is not near black or white, at a fixed depth and a held-back
 * strength, as YouTube Music's cards are. A cover with no colour to speak of
 * gives a neutral dark grey.
 */
internal fun playlistCardColor(colors: List<Color>): Color {
    var best: FloatArray? = null
    var bestScore = 0f
    for (color in colors) {
        val hsl = hslOf(color)
        // Near black and near white carry a hue only by accident.
        val usable = hsl[2] in 0.12f..0.92f
        val score = if (usable) hsl[1] * (1f - kotlin.math.abs(hsl[2] - 0.5f)) else 0f
        if (score > bestScore) {
            bestScore = score
            best = hsl
        }
    }
    val pick = best
    return if (pick == null || pick[1] < 0.08f) {
        Color.hsl(0f, 0f, CARD_LIGHTNESS)
    } else {
        Color.hsl(pick[0], pick[1].coerceIn(CARD_SATURATION_MIN, CARD_SATURATION_MAX), CARD_LIGHTNESS)
    }
}

/** Hue (0 to 360), saturation and lightness (0 to 1) of [color]. */
private fun hslOf(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    val d = max - min
    if (d < 1e-4f) return floatArrayOf(0f, 0f, l)
    val s = d / (1f - kotlin.math.abs(2f * l - 1f)).coerceAtLeast(1e-4f)
    val h = when (max) {
        r -> ((g - b) / d).mod(6f)
        g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } * 60f
    return floatArrayOf(h.mod(360f), s.coerceIn(0f, 1f), l)
}

/** How light a card is, and how strong its colour may be. */
private const val CARD_LIGHTNESS = 0.17f
private const val CARD_SATURATION_MIN = 0.28f
private const val CARD_SATURATION_MAX = 0.55f

private val PREVIEW_ROW_HEIGHT = 64.dp

@Composable
private fun PreviewSongRow(
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(PREVIEW_ROW_HEIGHT)
            .longPressMenuClickable(onClick = onClick, onLongClick = onMenu)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = song.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (isCurrent) PlayingAccent else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onMenu),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = stringResource(Res.string.more),
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** A song row's place while the playlist's songs load: the cover's square and two lines. */
@Composable
private fun PreviewRowPlaceholder() {
    Row(
        modifier = Modifier.fillMaxWidth().height(PREVIEW_ROW_HEIGHT).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)))
        Spacer(Modifier.width(12.dp))
        Column {
            Box(Modifier.width(140.dp).height(12.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f)))
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(90.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f)))
        }
    }
}
