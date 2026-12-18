package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER

/**
 * Plays a shelf's songs, from the one at [index] of its items, as the shelf's
 * own queue. Set by the app on Home; null where nothing can play them, and the
 * shelf then plays each card the way any other card does.
 */
val LocalShelfPlayer = staticCompositionLocalOf<((HomeShelf, Int) -> Unit)?> { null }

/** Whether this is YouTube Music's "Your daily discover", which has its own big cards. */
internal fun HomeShelf.isDailyDiscover(): Boolean =
    title.contains("daily discover", ignoreCase = true) && items.any { it.videoId != null }

/**
 * "Your daily discover" as YouTube Music draws it: a big square card for each
 * song, one to a page with the next showing at the side, the song's picture
 * edge to edge with its name, artist and plays over a dark wash at the top,
 * and a Play all beside the heading. A tap plays the shelf from that song.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DailyDiscoverShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    val player = LocalShelfPlayer.current
    val songs = shelf.items.filter { it.videoId != null }
    val play: (Int) -> Unit = { index ->
        if (player != null) player(shelf, index) else songs.getOrNull(index)?.let(onItemClick)
    }
    Column(Modifier.padding(bottom = 26.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = PAGE_GUTTER),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { SectionHeader(shelf.title, shelf.subtitle) }
            PlayAllPill(onClick = { play(0) })
        }
        BoxWithConstraints {
            // One card a page, the next showing at the side, as YouTube Music has it.
            val cardWidth = min(maxWidth - PAGE_GUTTER - DISCOVER_PEEK, DISCOVER_MAX_WIDTH)
            val pager = rememberPagerState { songs.size }
            HorizontalPager(
                state = pager,
                pageSize = PageSize.Fixed(cardWidth),
                pageSpacing = DISCOVER_GAP,
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                key = { songs[it].videoId ?: it },
            ) { page ->
                val item = songs[page]
                DailyDiscoverCard(
                    item = item,
                    // Only the card at rest in view moves: one clip at a time.
                    live = pager.settledPage == page && !pager.isScrollInProgress,
                    playing = currentSong?.videoId == item.videoId,
                    onClick = { play(page) },
                    onLongPress = onItemLongPress?.let { { it(item) } },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DailyDiscoverCard(
    item: ShelfItem,
    live: Boolean,
    playing: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(DiscoverCardShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(DISCOVER_ART_PX),
            contentDescription = null,
            // A music video's picture is wide: cropped to the square, as there.
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                // A video's still is 4:3 with the 16:9 picture between black
                // bands: drawn larger by that much, the bands are off the card.
                .then(
                    if (item.isVideo) {
                        Modifier.graphicsLayer {
                            scaleX = VIDEO_BAND_ZOOM
                            scaleY = VIDEO_BAND_ZOOM
                        }
                    } else {
                        Modifier
                    },
                ),
        )
        // The song's own moving picture over its still one, as YouTube Music's
        // cards move: its Canvas or animated cover, where it has one, looped
        // without sound on the card at rest in view. A music video has no
        // clip of its own here: its picture plays only with its sound.
        if (live) DiscoverCardClip(item)
        // The dark wash under the words at the top, gone by a third of the way down.
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.62f),
                        0.55f to Color.Black.copy(alpha = 0.28f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = if (playing) MaterialTheme.colorScheme.primary else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val line = discoverSubtitle(item.subtitle)
            if (line.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Play all", in an outlined pill, beside the heading. */
@Composable
private fun PlayAllPill(onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Text(
        text = stringResource(Res.string.play_all),
        style = MaterialTheme.typography.labelLarge,
        color = ink,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, ink.copy(alpha = 0.28f), RoundedCornerShape(50))
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

/**
 * The card's grey line: the artist and the plays or views, without the
 * "Song" or "Video" YouTube puts first on a shelf card.
 */
internal fun discoverSubtitle(subtitle: String): String {
    val parts = subtitle.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
    val kinds = setOf("song", "video", "single", "ep", "album")
    return parts.dropWhile { it.lowercase() in kinds }.joinToString(" • ")
}

private val DiscoverCardShape = RoundedCornerShape(14.dp)
private val DISCOVER_PEEK = 32.dp
private val DISCOVER_GAP = 10.dp
private val DISCOVER_MAX_WIDTH = 460.dp
private const val DISCOVER_ART_PX = 720
private const val VIDEO_BAND_ZOOM = 4f / 3f

/**
 * [item]'s Canvas or animated cover, looped silently over the card and faded
 * in once its first frame is up. Looked up only for the card in view, under
 * the same settings as the player's (Animated cover art's kinds, cellular).
 */
@Composable
private fun DiscoverCardClip(item: ShelfItem) {
    val videoId = item.videoId ?: return
    val song = androidx.compose.runtime.remember(videoId) {
        Song(
            videoId = videoId,
            title = item.title,
            artist = com.sudhanshu.musicpaglu.data.innertube.InnertubeParser.artistFromSubtitle(item.subtitle),
            thumbnailUrl = item.thumbnailUrl,
            isVideo = item.isVideo,
        )
    }
    val clip = com.sudhanshu.musicpaglu.ui.player.rememberCanvasLookup(song).canvas
        ?.takeIf { it.musicVideoId == null } ?: return
    var shown by androidx.compose.runtime.remember(clip.url) { androidx.compose.runtime.mutableStateOf(false) }
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(DISCOVER_CLIP_FADE_MS),
        label = "discoverClip",
    )
    com.sudhanshu.musicpaglu.ui.player.CanvasArtworkPlayer(
        canvas = clip,
        isPlaying = true,
        // Held on its frame while Now Playing covers Home, or the app is away.
        pausedForTransition = !LocalArtworkMotion.current,
        presentationAlpha = { alpha },
        onRenderedChanged = { shown = it },
        // A square of the clip, as the card is: a tall Canvas from its middle.
        contentMode = com.sudhanshu.musicpaglu.ui.player.CanvasContentMode.CROP,
        modifier = Modifier.fillMaxSize(),
    )
}

private const val DISCOVER_CLIP_FADE_MS = 400
