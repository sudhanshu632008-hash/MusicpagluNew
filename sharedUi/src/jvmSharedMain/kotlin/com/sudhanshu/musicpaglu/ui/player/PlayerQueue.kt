package com.sudhanshu.musicpaglu.ui.player

import com.sudhanshu.musicpaglu.ui.components.trackArtSize
import androidx.compose.ui.layout.ContentScale
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.components.ExplicitSongTitle

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.alpha
import kotlin.math.abs
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.ui.components.thumbnailBorder
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import com.sudhanshu.musicpaglu.data.model.QueueTier
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.playback.autoplaySectionStart
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Swallows whatever scroll the queue list itself didn't use. The player is a
 * ModalBottomSheet, and the sheet's own nested-scroll handler reads that
 * leftover as "drag me down" — so scrolling the queue would slide the player
 * away. Consuming it here keeps the gesture inside the list.
 *
 * A downward *fling* has to be caught in the pre-phase, before the sheet sees
 * it, but only at the top of the list — otherwise the queue could never fling.
 */
internal fun keepScrollInList(listState: LazyListState) = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = available

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (available.y > 0f && !listState.canScrollBackward) available else Velocity.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/**
 * How a queue row moves when the running order changes under it.
 *
 * Placement only — the fades are off deliberately. A row Compose treats as
 * removed or inserted goes on being drawn at the slot it used to hold for as
 * long as it takes to fade, and a queue row's background is transparent: the
 * fading copy and whichever row is sliding through that slot both draw their
 * title and artist into the same few pixels, which reads as one song's name
 * printed over another's rather than as anything moving. Without the fades a
 * row that leaves is gone the moment it leaves, so movement is the only thing
 * left to see.
 *
 * Bounded rather than the default spring for a related reason: every track
 * change moves the section boundary — see [autoplaySectionStart] — so the
 * newly current row and the AutoPlay heading trade places, and a low-stiffness
 * spring is still visibly settling that trade long after the track changed.
 */
private val QUEUE_ROW_MOTION = tween<IntOffset>(durationMillis = 200, easing = FastOutSlowInEasing)

/**
 * The drop's glide: the copy closes on its slot by this time constant, in
 * seconds (most of the way in three of them), and lands no sooner than the
 * lift has faded and no later than the longest a drop should take.
 */
private const val QUEUE_DROP_EASE_S = 0.07f
private const val QUEUE_DROP_MIN_S = 0.2f
private const val QUEUE_DROP_MAX_S = 0.6f

/** The room a finger has to take a row by its handle: see [InlineQueueRow]. */
private val QUEUE_HANDLE_REACH_HEIGHT = 44.dp
private val QUEUE_HANDLE_REACH_START = 28.dp

/** How long a held row waits for its last trade of places to show in the list before it goes on. */
private const val SWAP_WAIT_NANOS = 500_000_000L

/** How much bigger a held row is while it is lifted out of the list. */
private const val QUEUE_LIFT_GROWTH = 0.03f

/** Softens the list where it meets the header and the scrubber. */
internal fun Modifier.fadingEdges(top: Boolean = true, topFade: Dp = 28.dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fade = 28.dp.toPx()
        if (top) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = 0f,
                    endY = topFade.toPx(),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Black, Color.Transparent),
                startY = size.height - fade,
                endY = size.height,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * The top of the YT Music queue: nothing at all is drawn in the room above
 * the first row ([room]), so the song before the playing one does not show
 * there. Once the list is scrolled ([soft] going to 1), rows fade out over
 * [fade] as they reach that room, rather than ending on a line.
 */
private fun Modifier.queueTopMask(room: Dp, fade: Dp, soft: () -> Float): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val top = room.toPx()
        val end = top + fade.toPx()
        val s = soft().coerceIn(0f, 1f)
        drawRect(Color.Transparent, size = androidx.compose.ui.geometry.Size(size.width, top), blendMode = BlendMode.Clear)
        if (s > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 1f - s), Color.Black),
                    startY = top,
                    endY = end,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(0f, top),
                size = androidx.compose.ui.geometry.Size(size.width, end - top),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/** One track in [InlineQueue], and where it sits in the player's timeline. */
private data class QueueTrack(val timelineIndex: Int, val song: Song, val key: String)

/** The groups of the queue's rows; see [queueTradableKeys] for where a drag can take a row. */
private enum class QueueSection { PLAYED, USER, CONTEXT, AUTOPLAY }

/**
 * The rows a held row can trade places with, by key, in the order they are
 * listed. [played] is what has played and the playing song; [upcoming] is
 * each group of what is next (the listener's own queue, the album or
 * playlist, AutoPlay), in the order they are listed.
 *
 * Any row goes past the playing song, both ways: a song that is next can be
 * put before it, and a played one after it. What is next stays in its own
 * group, because the list shows each group together: a song put among
 * another group's would be listed back with its own.
 */
internal fun queueTradableKeys(held: String, played: List<String>, upcoming: List<List<String>>): List<String> {
    if (held in played) return played + (upcoming.firstOrNull { it.isNotEmpty() } ?: emptyList())
    val own = upcoming.firstOrNull { held in it } ?: return emptyList()
    return played + own
}

/** The queue as [InlineQueue] lists it: what's playing, then each section in running order. */
private class QueueTracks(
    /** Already played, oldest first: above the playing track, out of view until scrolled up to. */
    val history: List<QueueTrack>,
    val nowPlaying: QueueTrack?,
    val user: List<QueueTrack>,
    val context: List<QueueTrack>,
    val autoplay: List<QueueTrack>,
) {
    /** Every row, in running order. */
    val all: List<QueueTrack> by lazy(LazyThreadSafetyMode.NONE) {
        history + listOfNotNull(nowPlaying) + user + context + autoplay
    }

    operator fun get(section: QueueSection): List<QueueTrack> = when (section) {
        // What has played and what is playing are one list, and a row moves within it.
        QueueSection.PLAYED -> history + listOfNotNull(nowPlaying)
        QueueSection.USER -> user
        QueueSection.CONTEXT -> context
        QueueSection.AUTOPLAY -> autoplay
    }

    companion object {
        val EMPTY = QueueTracks(emptyList(), null, emptyList(), emptyList(), emptyList())
    }
}

private fun splitQueue(queue: List<Song>, currentIndex: Int, showHistory: Boolean = true): QueueTracks {
    if (currentIndex !in queue.indices) return QueueTracks.EMPTY
    // Keyed by the entry's own id, so a row keeps its identity through a reorder.
    // Entries without one (a party's tracks, a queue restored from before ids
    // existed) fall back to the song plus how many times it has come up so far
    // — never its position, which changes on every swap and would end the drag.
    val seen = HashMap<String, Int>()
    val occurrence = IntArray(queue.size) { i ->
        val id = queue[i].videoId
        seen.getOrDefault(id, 0).also { seen[id] = it + 1 }
    }
    // A lazy list throws on a repeated key, and two rows can share an entry id
    // (a queue restored twice, an add replayed); the repeat gets a suffix
    // instead of taking the whole player down.
    val usedKeys = HashSet<String>()
    fun track(index: Int, @Suppress("UNUSED_PARAMETER") prefix: String): QueueTrack {
        val song = queue[index]
        // Not by section: a song that moves from one to the next (AutoPlay's
        // next song coming up, and going above the chips) keeps its row, and
        // the list slides it there rather than taking it out and putting it in.
        val base = "q_" + (song.queueEntryId ?: "${song.videoId}#${occurrence[index]}")
        var key = base
        var repeat = 1
        while (!usedKeys.add(key)) key = base + "~" + repeat++
        return QueueTrack(index, song, key)
    }
    val history = if (showHistory) (0 until currentIndex).map { track(it, "played") } else emptyList()
    val user = ArrayList<QueueTrack>()
    val context = ArrayList<QueueTrack>()
    val autoplay = ArrayList<QueueTrack>()
    // By place, so the list reads in the order it plays: "Next in queue" is the
    // hand-queued rows directly under the playing one, and AutoPlay is all from
    // its first row down. A hand-queued row further down (one the playhead had
    // passed, ahead again after a step back) is listed where it stands.
    var section = QueueTier.USER_QUEUE
    for (index in currentIndex + 1 until queue.size) {
        val tier = queue[index].queueTier
        section = when {
            section == QueueTier.AUTOPLAY || tier == QueueTier.AUTOPLAY -> QueueTier.AUTOPLAY
            section == QueueTier.USER_QUEUE && tier == QueueTier.USER_QUEUE -> QueueTier.USER_QUEUE
            else -> QueueTier.CONTEXT
        }
        when (section) {
            QueueTier.USER_QUEUE -> user += track(index, "user")
            QueueTier.CONTEXT -> context += track(index, "context")
            QueueTier.AUTOPLAY -> autoplay += track(index, "autoplay")
        }
    }
    return QueueTracks(history, track(currentIndex, "np"), user, context, autoplay)
}

/**
 * How the player asks the queue to scroll back to where it opened. Set by
 * [InlineQueue]; [action] answers whether there was anywhere to scroll.
 */
internal class QueueRecenter {
    var action: (() -> Boolean)? = null
}

/**
 * A row's motion in the list; see [QUEUE_ROW_MOTION]. With [fades] (the YT
 * Music layout), a row that is new to the queue fades in and one that leaves
 * fades out. That is safe there, and was not before: rows are now keyed by
 * their entry and not by their section, so a song that only changes section
 * moves, and the only rows that fade are ones that came or went.
 */
private fun LazyItemScope.queueMotion(fades: Boolean = false): Modifier =
    Modifier.animateItem(
        fadeInSpec = if (fades) tween(durationMillis = 280) else null,
        fadeOutSpec = if (fades) tween(durationMillis = 140) else null,
        placementSpec = QUEUE_ROW_MOTION,
    )

/** The live queue, in the player itself. */
@Composable
internal fun InlineQueue(
    queue: List<Song>,
    currentIndex: Int,
    autoplayEnabled: Boolean,
    /**
     * Read-only: the party's running order is the host's while this is set, so
     * the queue is here to be looked at and scrolled, not worked.
     */
    controlsLocked: Boolean,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    onScrollingChange: (Boolean) -> Unit = {},
    onDragActiveChange: (Boolean) -> Unit = {},
    /** Phone only: let queue scrolling dismiss/restore the lower half player. */
    collapsePlayerOnScroll: Boolean = false,
    onRevealPlayer: () -> Unit = {},
    onHidePlayer: () -> Unit = {},
    /**
     * Whether the list leads with the playing track. Off where the player's
     * own header right above the list already shows it.
     */
    showNowPlaying: Boolean = true,
    /** Lets the player scroll the list back to where it opened. */
    recenter: QueueRecenter? = null,
    /**
     * How much of the list's foot lies under the player's control deck, where
     * the list runs on under it (see [runsUnderDeck]). Null where it does not.
     */
    underDeck: (() -> Dp)? = null,
    modifier: Modifier = Modifier,
    /** Off where the caller draws its own heading above the list. */
    showTitle: Boolean = true,
    /**
     * Where the list sends the scroll it does not use, in place of
     * [keepScrollInList]: the sheet the list is in, which moves with it.
     */
    listScroll: NestedScrollConnection? = null,
    /**
     * Drawn where AutoPlay's songs begin, in place of the AutoPlay heading:
     * the chips that select how AutoPlay finds more songs. It is given the
     * heading, to draw when it has no chips. Null keeps the heading.
     */
    autoplayStyles: (@Composable (heading: @Composable () -> Unit) -> Unit)? = null,
    /** A chip was picked and its songs are on their way: see [autoplayStyles]. */
    autoplayStyleLoading: Boolean = false,
    /**
     * How strong the band behind the playing song is, 0 to 1, where the
     * layout sets it: the YT Music queue's half rest, with no card, has it
     * lighter. Null keeps the list's own.
     */
    playingBandAlpha: Float? = null,
    /** Room below the last row, for a list that runs to the foot of the screen. */
    bottomInset: Dp = 0.dp,
    /**
     * The rows of the YT Music layout: the handle is at the end of the row,
     * and a swipe to the side removes the row.
     */
    swipeRows: Boolean = false,
    /** The music is moving: the bars on the playing song's cover move with it. */
    isPlaying: Boolean = false,
    /**
     * The list is scrolled to its end, and more songs are wanted there. Null
     * where nothing can add more.
     */
    onNearEnd: (() -> Unit)? = null,
    /**
     * Whether the list fades out at its top. Off where the playing song
     * stands at the top of the list on its own band, which the fade
     * washed out.
     */
    fadeTop: Boolean = true,
    /**
     * A shorter fade at the top, with as much room above the first row: a
     * row at the top of the list then sits just below the fade, and only
     * rows scrolled up past it fade out. Null keeps the usual fade.
     */
    shortTopFade: Dp? = null,
) {
    // Opened at the playing song from its first frame. Opened at the top and
    // then scrolled there a frame later, the songs played before it showed
    // for that one frame each time the queue came up, as a flicker.
    val showHistoryAtStart = PlayerSettings.showQueueHistory.value
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = if (showHistoryAtStart) currentIndex.coerceAtLeast(0) else 0,
    )
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect(onScrollingChange)
    }
    val keepScroll = remember(listState) { keepScrollInList(listState) }
    val controlsOnScroll = rememberPlayerControlsOnScroll(
        enabled = collapsePlayerOnScroll,
        onReveal = onRevealPlayer,
        onHide = onHidePlayer,
    )
    val showHistory by PlayerSettings.showQueueHistory.collectAsStateWithLifecycle()
    val tracks = remember(queue, currentIndex, showHistory) { splitQueue(queue, currentIndex, showHistory) }
    val drag = rememberQueueDrag(listState, tracks, onMove, onDragActiveChange)
    // A row let go glides into its place rather than snapping there. Its
    // place is read again on every frame, not once: the last trade of places
    // can land in the list after the finger lifts, and the rows round it are
    // still sliding, so a glide aimed at where the slot was went most of the
    // way and then jumped to where it is. Eased toward wherever the slot is
    // now, a move of the slot mid-glide only bends the glide.
    LaunchedEffect(drag.dropping) {
        if (!drag.dropping) return@LaunchedEffect
        var previous = withFrameNanos { it }
        var elapsed = 0f
        while (true) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
            previous = now
            elapsed += seconds
            val target = drag.slotTop()
            if (target == null) {
                // Out of view: the copy fades where it is (see its alpha).
                if (elapsed > QUEUE_DROP_MIN_S) break
                continue
            }
            val gap = target - drag.heldTop
            // Close enough that the row in the list and the copy are one.
            if (kotlin.math.abs(gap) < 0.5f && elapsed > QUEUE_DROP_MIN_S) {
                drag.moveHeldTo(target)
                break
            }
            if (elapsed > QUEUE_DROP_MAX_S) {
                drag.moveHeldTo(target)
                break
            }
            val step = 1f - kotlin.math.exp(-seconds / QUEUE_DROP_EASE_S)
            drag.moveHeldTo(drag.heldTop + gap * step)
        }
        drag.finish()
    }
    val nowPlaying = tracks.nowPlaying
    val contextSong = tracks.context.firstOrNull()?.song
    val contextTitle = contextSong?.playbackSource?.takeIf { it.isNotBlank() }
        ?: contextSong?.albumName?.takeIf { it.isNotBlank() }
        ?: nowPlaying?.song?.playbackSource?.takeIf { it.isNotBlank() }
        ?: nowPlaying?.song?.albumName?.takeIf { it.isNotBlank() }

    // Where the list opens: at the playing song, with what has already played
    // above it for scrolling back up to. There are no headings above it.
    val anchor = tracks.history.size
    val currentAnchor by rememberUpdatedState(anchor)
    val recenterScope = rememberCoroutineScope()
    DisposableEffect(recenter, listState) {
        recenter?.action = {
            val away = listState.firstVisibleItemIndex != currentAnchor ||
                listState.firstVisibleItemScrollOffset != 0
            if (away) recenterScope.launch { listState.animateScrollToItem(currentAnchor) }
            away
        }
        onDispose { recenter?.action = null }
    }

    // Back to that point on a track change — snapped the first time, animated
    // after — but never mid-drag, which would pull the list from under the finger.
    var hasScrolledOnce by remember { mutableStateOf(false) }
    // Keyed on the entry too, because trimming history can leave the index unchanged.
    // Only for a new song, though: the playing song moved by a drag (or the
    // played songs above it trimmed) changes its place in the list, not the
    // song, and the list then stays where the finger left it. Pulled back to
    // the song after a drop, it jumped under the finger.
    val anchoredKey = remember { arrayOfNulls<String>(1) }
    LaunchedEffect(currentIndex, nowPlaying?.key, showHistory) {
        val sameSong = hasScrolledOnce && anchoredKey[0] != null && anchoredKey[0] == nowPlaying?.key
        anchoredKey[0] = nowPlaying?.key
        if (sameSong) return@LaunchedEffect
        val scrolledAway = listState.firstVisibleItemIndex != anchor || listState.firstVisibleItemScrollOffset != 0
        if (drag.held == null && nowPlaying != null && (scrolledAway || !hasScrolledOnce)) {
            if (hasScrolledOnce) {
                listState.animateScrollToItem(anchor)
            } else {
                listState.scrollToItem(anchor)
                hasScrolledOnce = true
            }
        }
    }

    // More songs as the end of the list comes into view, as YouTube Music
    // loads them. Asked once for each length of the queue.
    val currentNearEnd by rememberUpdatedState(onNearEnd)
    // Shown a moment after the ask, so an answer that comes at once does not
    // flash it.
    val loadingMore by QueueLoadingMore.loading.collectAsState()
    var showLoadingMore by remember { mutableStateOf(false) }
    LaunchedEffect(loadingMore) {
        if (loadingMore) {
            kotlinx.coroutines.delay(200)
            showLoadingMore = true
            // Never for good, should an answer not come.
            kotlinx.coroutines.delay(20_000)
            showLoadingMore = false
        } else {
            showLoadingMore = false
        }
    }
    // The playing song's row is lit in the song's accent, as YouTube Music lights it.
    val accentTint = com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    // On the YT Music layout's dark queue, the playing song stands on a dark
    // tone of the accent, near solid, for the light text on it. Elsewhere,
    // the accent at a third.
    // Material You sets its own: a lighter tone of its queue (see [materialYouPlayingFill]).
    val myPlaying = LocalQueuePlayingFill.current
    val playingAccent = if (myPlaying != null) {
        myPlaying
    } else if (swipeRows) {
        androidx.compose.ui.graphics.lerp(accentTint, Color.Black, 0.62f).copy(alpha = playingBandAlpha ?: 0.92f)
    } else {
        accentTint.copy(alpha = playingBandAlpha ?: 0.32f)
    }
    // At rest with the playing song at the top, nothing fades: the song sits
    // just below the room at the top. Scrolled, the rows fade there.
    val atRest by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex == currentAnchor && listState.firstVisibleItemScrollOffset == 0
        }
    }
    val topSoft by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (atRest) 0f else 1f,
        animationSpec = tween(150),
        label = "queueTopSoft",
    )
    LaunchedEffect(listState, queue.size) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3 && listState.canScrollBackward
        }.distinctUntilChanged().collect { atEnd -> if (atEnd) currentNearEnd?.invoke() }
    }

    Column(modifier.fillMaxWidth()) {
        if (showTitle) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.queue),
                    style = MaterialTheme.typography.titleLarge,
                    color = PlayerInk,
                    modifier = Modifier.weight(1f),
                )
                if (tracks.user.isNotEmpty()) {
                    QueueClearButton(MaterialTheme.typography.titleMedium, controlsLocked, onClear)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .bleedHorizontally(PLAYER_GUTTER)
                .fadingEdges(top = fadeTop && shortTopFade == null)
                .then(
                    if (shortTopFade != null) {
                        Modifier.queueTopMask(room = shortTopFade, fade = shortTopFade) { topSoft }
                    } else {
                        Modifier
                    },
                ),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    // Without this the sheet treats the list's leftover scroll as a
                    // drag on itself and slides the whole player away.
                    .nestedScroll(listScroll ?: keepScroll)
                    .then(if (collapsePlayerOnScroll) Modifier.nestedScroll(controlsOnScroll) else Modifier),
                contentPadding = if (underDeck != null) {
                    remember(underDeck) { underDeckPadding(PLAYER_GUTTER, underDeck) }
                } else {
                    PaddingValues(
                        start = PLAYER_GUTTER,
                        end = PLAYER_GUTTER,
                        top = shortTopFade ?: 0.dp,
                        bottom = bottomInset,
                    )
                },
            ) {
                // What has played and what is playing: one list, with no
                // headings. The played songs are dimmed; the playing one has
                // the moving bars on its cover, and a tap
                // on it brings it back to the top of the list.
                // Every row and heading is an entry of one list, in one block.
                // A row's song changes section as it is dragged past the
                // playing song. In a block of its own for each section, the
                // row was then made again, and the drag on its handle ended.
                val styleLoading = autoplayStyleLoading
                val entries = buildList {
                    // What has played and what is playing: no headings. The
                    // played songs are dimmed; the playing one has the moving
                    // bars on its cover.
                    (if (showNowPlaying) tracks[QueueSection.PLAYED] else tracks.history)
                        .forEach { add(QueueRowEntry(it, QueueSection.PLAYED)) }
                    if (tracks.user.isNotEmpty()) {
                        add(QueueMarkEntry(QUEUE_KEY_USER_HEADING))
                        tracks.user.forEach { add(QueueRowEntry(it, QueueSection.USER)) }
                    }
                    // No "Next from" line: the album or playlist runs on from
                    // the playing song.
                    tracks.context.forEach { add(QueueRowEntry(it, QueueSection.CONTEXT)) }
                    // The YT Music layout's chips go where AutoPlay's songs begin,
                    // and so only once there are some: not after the last song of
                    // a playlist that is put in the queue a few songs at a time.
                    // Kept while a chip's songs are on their way, too: taken out
                    // with the old songs, the chips went and the list jumped.
                    if (tracks.autoplay.isNotEmpty() || (autoplayEnabled && autoplayStyles == null) || styleLoading) {
                        add(QueueMarkEntry(QUEUE_KEY_AUTOPLAY_HEADING))
                        tracks.autoplay.forEach { add(QueueRowEntry(it, QueueSection.AUTOPLAY)) }
                    }
                }
                items(
                    items = entries,
                    key = { it.key },
                    contentType = { if (it is QueueRowEntry) 0 else it.key },
                ) { entry ->
                    when {
                        entry is QueueRowEntry -> QueueRowItem(
                            track = entry.track,
                            section = entry.section,
                            drag = drag,
                            locked = controlsLocked,
                            swipeRows = swipeRows,
                            onJumpTo = onJumpTo,
                            onRemove = onRemove,
                            currentKey = nowPlaying?.key,
                            isPlaying = isPlaying,
                            highlight = playingAccent,
                            // A tap on the playing song brings it back to the top of the list.
                            onCurrentClick = { recenterScope.launch { listState.animateScrollToItem(currentAnchor) } },
                        )
                        entry.key == QUEUE_KEY_USER_HEADING -> QueueHeading(
                            title = stringResource(Res.string.next_in_queue),
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 6.dp)
                                .then(queueMotion(swipeRows)),
                        ) {
                            QueueClearButton(MaterialTheme.typography.labelLarge, controlsLocked, onClear)
                        }
                        else -> if (autoplayStyles != null) {
                            val hasTracks = tracks.autoplay.isNotEmpty()
                            Box(queueMotion(swipeRows)) { autoplayStyles { AutoplayHeading(hasTracks = hasTracks) } }
                        } else {
                            AutoplayHeading(hasTracks = tracks.autoplay.isNotEmpty(), modifier = queueMotion(swipeRows))
                        }
                    }
                }
                // More songs on their way to the foot of the list.
                // While a chip's songs are on their way, it holds the room the
                // old ones had, so the list does not jump up to fill it.
                if ((showLoadingMore && onNearEnd != null) || autoplayStyleLoading) {
                    item(key = "loading-more") {
                        // AutoPlay just switched on, none of its songs in yet:
                        // the spinner sits in the middle of the room they will fill.
                        val firstAutoplay = autoplayEnabled && tracks.autoplay.isEmpty() && !autoplayStyleLoading
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .then(if (autoplayStyleLoading) Modifier.fillParentMaxHeight(0.8f) else Modifier)
                                .then(if (firstAutoplay) Modifier.heightIn(min = QUEUE_AUTOPLAY_LOADING_ROOM) else Modifier)
                                .padding(vertical = 18.dp)
                                .then(queueMotion(swipeRows)),
                            contentAlignment = if (firstAutoplay) Alignment.Center else Alignment.TopCenter,
                        ) {
                            // No spinner while a chip's songs are on their
                            // way: the chip itself shows that it is loading.
                            if (!autoplayStyleLoading) QueueLoadingSpinner()
                        }
                    }
                }
            }
            // The held row, drawn over the list where the finger is. Positioned
            // from the finger alone, so nothing the list does underneath — a
            // swap, a relayout, a scroll — can move it.
            // Lifted as it is picked up, and set down as it glides into its
            // place, so its card and its size come and go in step with it.
            val lift by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (drag.held != null && !drag.dropping) 1f else 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "queueRowLift",
            )
            drag.held?.let { held ->
                Box(Modifier.matchParentSize().padding(horizontal = PLAYER_GUTTER)) {
                    InlineQueueRow(
                        song = held.song,
                        // The playing song keeps its dim and its moving bars
                        // in the finger's hand, as it has them in its row.
                        isCurrent = held.key == nowPlaying?.key,
                        isPlaying = isPlaying,
                        onClick = {},
                        onRemove = {},
                        draggable = true,
                        lifted = true,
                        liftAmount = lift,
                        swipeToRemove = swipeRows,
                        modifier = Modifier
                            // A row's place is counted from under the room at
                            // the top of the list (its content padding), and
                            // this box starts above that room. Without it the
                            // copy was that much too high, and the row jumped
                            // down by it when the copy handed over on a drop.
                            .offset {
                                IntOffset(0, (drag.heldTop - listState.layoutInfo.viewportStartOffset).roundToInt())
                            }
                            .graphicsLayer {
                                val grown = 1f + QUEUE_LIFT_GROWTH * lift
                                scaleX = grown
                                scaleY = grown
                                // Let go with its place scrolled out of view:
                                // it fades out here, it does not vanish.
                                alpha = if (drag.dropping && drag.slotTop() == null) lift else 1f
                            },
                    )
                }
            }
        }
    }
}

/** A row or a heading of the queue's list: see [InlineQueue]'s entries. */
private sealed interface QueueEntry {
    val key: String
}

private class QueueRowEntry(val track: QueueTrack, val section: QueueSection) : QueueEntry {
    override val key: String get() = track.key
}

/** A heading, by its key. */
private class QueueMarkEntry(override val key: String) : QueueEntry

private const val QUEUE_KEY_USER_HEADING = "header-user-queue"
private const val QUEUE_KEY_AUTOPLAY_HEADING = "autoplay-heading"

/**
 * One row of the queue. The row being dragged stays in the list as an
 * invisible stand-in: it keeps the gesture and trades slots with its
 * neighbours, which slide aside, while the copy the user sees is drawn over
 * the list by [InlineQueue].
 */
@Composable
private fun LazyItemScope.QueueRowItem(
    track: QueueTrack,
    section: QueueSection,
    drag: QueueDrag,
    locked: Boolean,
    swipeRows: Boolean,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    /** The playing song's row. */
    currentKey: String?,
    isPlaying: Boolean,
    highlight: Color,
    onCurrentClick: () -> Unit,
) {
        val current = track.key == currentKey
        // Before the playing song in the played list: already played.
        val played = section == QueueSection.PLAYED && !current
        val held = drag.held?.key == track.key
        // A row keeps its place in the list when its song starts or ends
        // (see [splitQueue]), so its look eases from one state to the next:
        // the band of the playing song comes in and goes, and a played song dims.
        val dim = androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (played) 0.6f else 1f,
            animationSpec = tween(280),
            label = "queueRowDim",
        )
        val band = androidx.compose.animation.core.animateFloatAsState(
            // Off while the row is held: it fades back in once it has landed.
            targetValue = if (current && !held) 1f else 0f,
            animationSpec = tween(280),
            label = "queueRowBand",
        )
        if (held) {
            // Scrolled far enough to be disposed, the row takes its gesture
            // with it and neither drag-end callback runs — end the drag here.
            DisposableEffect(Unit) { onDispose { drag.end(track.key) } }
        }
        InlineQueueRow(
            song = track.song,
            isCurrent = current,
            isPlaying = isPlaying,
            onClick = if (current) onCurrentClick else ({ onJumpTo(track.timelineIndex) }),
            onRemove = { onRemove(track.timelineIndex) },
            locked = locked,
            draggable = !locked,
            swipeToRemove = swipeRows,
            onDragStart = { drag.start(track.key) },
            onDrag = drag::drag,
            onDragEnd = { drag.end(track.key) },
            modifier = if (held) {
                Modifier.alpha(0f)
            } else {
                // The band is outside the dim's layer: that layer is cut to the
                // row, and the band runs past it to the edges of the screen.
                queueMotion(swipeRows)
                    .playingBand(highlight) { band.value }
                    .graphicsLayer { alpha = dim.value }
            },
        )
}

@Composable
private fun QueueHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = playerInk(alpha = 0.75f),
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
private fun QueueClearButton(style: TextStyle, locked: Boolean, onClear: () -> Unit) {
    Text(
        text = stringResource(Res.string.clear),
        style = style,
        color = playerInk(alpha = if (locked) 0.25f else 0.75f),
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(enabled = !locked, onClick = onClear)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun AutoplayHeading(hasTracks: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            BitChordIcons.Infinity,
            contentDescription = null,
            tint = playerInk(alpha = 0.75f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = stringResource(Res.string.autoplay),
                style = MaterialTheme.typography.titleMedium,
                color = PlayerInk,
            )
            Text(
                text = stringResource(
                    if (hasTracks) Res.string.autoplay_queue_description else Res.string.autoplay_empty_description,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalQueueSubtext.current ?: playerInk(alpha = 0.55f),
            )
        }
    }
}

/**
 * How far in from either end of the queue a held row starts scrolling the list,
 * and how fast it scrolls once it is all the way at the edge.
 *
 * The zone is a shade deeper than the 28.dp the list fades out over, so the
 * list is already moving by the time the row begins to disappear into the fade
 * rather than only once it has. The speed at the edge is about six rows a
 * second: quick enough to cross a long queue without waiting on it, slow
 * enough to still read the titles going past and stop on the right one.
 */
private val QUEUE_EDGE_SCROLL_ZONE = 40.dp
private val QUEUE_EDGE_SCROLL_SPEED = 340.dp

/**
 * The pace, in pixels a second, to scroll a list at while a row occupying
 * [top] to [bottom] is held in a viewport spanning [viewportStart] to
 * [viewportEnd] — negative towards the start of the list, positive towards its
 * end, and zero while the row is clear of both edges.
 *
 * Ramped by how far into the [zone] the row has reached, so how fast the queue
 * goes by stays the user's to choose — but from a fifth of [speed] rather than
 * from nothing, since a row just inside the zone should visibly move the list
 * instead of creeping a pixel a second until it is pushed further. A viewport
 * too short to hold the row clear of both edges at once scrolls neither way,
 * rather than picking one arbitrarily and running away with it.
 */
fun edgeScrollSpeed(
    top: Float,
    bottom: Float,
    viewportStart: Int,
    viewportEnd: Int,
    zone: Float,
    speed: Float,
): Float {
    if (zone <= 0f) return 0f
    val intoStart = (viewportStart + zone) - top
    val intoEnd = bottom - (viewportEnd - zone)
    val reach = when {
        intoStart > 0f && intoEnd <= 0f -> -intoStart
        intoEnd > 0f && intoStart <= 0f -> intoEnd
        else -> return 0f
    }
    val ramp = speed * (0.2f + 0.8f * (abs(reach) / zone).coerceAtMost(1f))
    return if (reach < 0f) -ramp else ramp
}

@Composable
private fun rememberQueueDrag(
    listState: LazyListState,
    tracks: QueueTracks,
    onMove: (Int, Int) -> Unit,
    onActiveChange: (Boolean) -> Unit,
): QueueDrag {
    val drag = remember(listState) { QueueDrag(listState) }
    drag.tracks = tracks
    drag.onMove = onMove
    drag.onActiveChange = onActiveChange
    val haptics = com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics()
    drag.onSwap = { haptics.play(com.sudhanshu.musicpaglu.ui.haptics.Haptic.Tick) }
    with(LocalDensity.current) {
        drag.edgeZone = QUEUE_EDGE_SCROLL_ZONE.toPx()
        drag.edgeSpeed = QUEUE_EDGE_SCROLL_SPEED.toPx()
    }
    // Held near either edge, the row scrolls the list under itself. The finger
    // stays put, so each frame's scroll is settled as if the list had moved and
    // the row hadn't — it swaps through the rows going past on the same terms.
    val direction = drag.autoScrollDir
    LaunchedEffect(drag, direction) {
        if (direction == 0) return@LaunchedEffect
        listState.scroll {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                // A dropped frame paid back in full lands as a lurch, so it isn't.
                val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
                previous = now
                // Nowhere left to scroll: let go of the list rather than spin.
                if (scrollBy(drag.autoScrollSpeed * seconds) == 0f) break
                drag.scrolled()
            }
        }
    }
    return drag
}

/**
 * The one drag [InlineQueue] can have at a time.
 *
 * Everything turns on [heldCenter], where the finger holds the row's centre in
 * the list's viewport. Only the finger moves it. Swaps are read off the live
 * layout against it, each sent to the player the moment the row crosses a
 * neighbour, and the row itself is drawn at [heldTop] by an overlay — never
 * from its own slot, which jumps a whole row the frame a swap lands.
 */
private class QueueDrag(private val listState: LazyListState) {
    var tracks = QueueTracks.EMPTY
    var onMove: (Int, Int) -> Unit = { _, _ -> }

    /** See [PartySync.beginQueueDrag]: a jam hears about the reorder once, on drop. */
    var onActiveChange: (Boolean) -> Unit = {}

    /** Each trade of places, for its tick. */
    var onSwap: () -> Unit = {}

    /** [QUEUE_EDGE_SCROLL_ZONE] and [QUEUE_EDGE_SCROLL_SPEED], in pixels. */
    var edgeZone = 0f
    var edgeSpeed = 0f

    /** The row being moved; null at rest. */
    var held by mutableStateOf<QueueTrack?>(null)
        private set

    /** Where the held row is drawn: its top in the viewport, kept on screen. */
    var heldTop by mutableFloatStateOf(0f)
        private set

    /** -1, 0 or 1 — state, because it starts and stops the scroll loop. */
    var autoScrollDir by mutableIntStateOf(0)
        private set

    /** Signed, px a second. Not state: only the loop reads it, once a frame. */
    var autoScrollSpeed = 0f
        private set

    private var heldCenter = 0f
    private var heldSize = 0

    /**
     * The row the held one last traded places with, and whether it was below
     * the held one then. Until the list shows the two the other way round,
     * no other trade is worked out: the layout is still the old one, and the
     * same trade would be sent twice. Not for ever, though: see [SWAP_WAIT_NANOS].
     *
     * It was the place in the list the held row was to land on. A row that
     * goes past the playing song can land in another group, at another
     * place, and the wait for it then never ended: the drag was stuck.
     */
    private var awaitingKey: String? = null
    private var awaitingBelow = false
    private var awaitingSince = 0L

    // The rows the held one can trade with, kept while the queue is the same.
    private var tradableFor: Triple<QueueTracks, String, List<QueueTrack>>? = null

    /**
     * Let go, and gliding from where the finger left it into its place in the
     * list. [held] stays set until it is there, so its slot stays empty and
     * the copy is what moves; see [finish].
     */
    var dropping by mutableStateOf(false)
        private set

    fun start(key: String) {
        // A new drag while the last row is still settling: that one lands now.
        if (dropping) finish()
        val track = tracks.all.firstOrNull { it.key == key } ?: return
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        heldSize = item.size
        heldCenter = item.offset + item.size / 2f
        heldTop = item.offset.toFloat()
        awaitingKey = null
        held = track
        onActiveChange(true)
    }

    fun drag(deltaY: Float) = settle(deltaY)

    fun scrolled() = settle(0f)

    fun end(key: String) {
        if (held?.key != key || dropping) return
        awaitingKey = null
        setAutoScroll(0f)
        dropping = true
    }

    /** The top of the held row's own slot in the list, or null where it is not on screen. */
    fun slotTop(): Float? {
        val key = held?.key ?: return null
        return listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.offset?.toFloat()
    }

    /** Moves the held copy, for the glide into its slot. */
    fun moveHeldTo(top: Float) {
        heldTop = top
    }

    /** Landed: the copy goes, and the row in the list shows. */
    fun finish() {
        if (held == null) {
            dropping = false
            return
        }
        held = null
        dropping = false
        onActiveChange(false)
    }

    /** The rows the held one can trade places with: see [queueTradableKeys]. */
    private fun tradable(key: String): List<QueueTrack> {
        tradableFor?.let { (forTracks, forKey, rows) -> if (forTracks === tracks && forKey == key) return rows }
        val keys = queueTradableKeys(
            held = key,
            played = tracks[QueueSection.PLAYED].map { it.key },
            upcoming = listOf(tracks.user, tracks.context, tracks.autoplay).map { rows -> rows.map { it.key } },
        ).toHashSet()
        return tracks.all.filter { it.key in keys }.also { tradableFor = Triple(tracks, key, it) }
    }

    private fun settle(deltaY: Float) {
        if (dropping) return
        val key = held?.key ?: return
        val rows = tradable(key)
        val info = listState.layoutInfo
        val items = info.visibleItemsInfo
        val half = heldSize / 2f

        // Stopped at the ends of its own section where those are on screen,
        // rather than running on past them into rows it can't trade with.
        var center = heldCenter + deltaY
        rows.firstOrNull()?.let { first ->
            items.firstOrNull { it.key == first.key }?.let { center = center.coerceAtLeast(it.offset + half) }
        }
        rows.lastOrNull()?.let { last ->
            items.firstOrNull { it.key == last.key }?.let { center = center.coerceAtMost(it.offset + it.size - half) }
        }
        heldCenter = center
        val top = center - half
        val minTop = info.viewportStartOffset.toFloat()
        heldTop = top.coerceIn(minTop, (info.viewportEndOffset - heldSize).toFloat().coerceAtLeast(minTop))

        // Its slot is out of view: nothing to swap against until the list brings it back.
        val dragged = items.firstOrNull { it.key == key } ?: return setAutoScroll(0f)
        aimAutoScroll(top, key, rows)

        // A swap already sent but not laid out yet: deciding another off the
        // old layout would send the same one twice. Laid out, the two rows
        // are the other way round (or the other one is out of view).
        awaitingKey?.let { other ->
            val item = items.firstOrNull { it.key == other }
            val landed = item == null || (item.index > dragged.index) != awaitingBelow
            if (!landed && System.nanoTime() - awaitingSince < SWAP_WAIT_NANOS) return
            awaitingKey = null
        }
        val target = items
            .filter { item -> item.key != key && rows.any { it.key == item.key } }
            .minByOrNull { abs(it.offset + it.size / 2f - center) }
            ?: return
        // Half a row of overlap per swap, so a row isn't traded back and forth
        // over a single pixel of travel.
        if (abs(center - (target.offset + target.size / 2f)) > target.size / 2f) return
        // LazyColumn keeps its place by the key of its first visible row; move
        // that row while there's list above it and the whole list follows it
        // along by a row. Waiting a few frames for the scroll to bring in the
        // next row up avoids it.
        if (target.index == listState.firstVisibleItemIndex && listState.canScrollBackward) return
        val from = rows.firstOrNull { it.key == key }?.timelineIndex ?: return
        val to = rows.firstOrNull { it.key == target.key }?.timelineIndex ?: return
        onMove(from, to)
        onSwap()
        awaitingKey = target.key as? String
        awaitingBelow = target.index > dragged.index
        awaitingSince = System.nanoTime()
    }

    /** Only while there's a row that way to trade with, and list left to scroll. */
    private fun aimAutoScroll(top: Float, key: String, rows: List<QueueTrack>) {
        val info = listState.layoutInfo
        val speed = edgeScrollSpeed(
            top = top,
            bottom = top + heldSize,
            viewportStart = info.viewportStartOffset,
            viewportEnd = info.viewportEndOffset,
            zone = edgeZone,
            speed = edgeSpeed,
        )
        val blocked = when {
            speed < 0f -> rows.firstOrNull()?.key == key || !listState.canScrollBackward
            speed > 0f -> rows.lastOrNull()?.key == key || !listState.canScrollForward
            else -> true
        }
        setAutoScroll(if (blocked) 0f else speed)
    }

    private fun setAutoScroll(speed: Float) {
        autoScrollSpeed = speed
        val direction = when {
            speed > 0f -> 1
            speed < 0f -> -1
            else -> 0
        }
        if (autoScrollDir != direction) autoScrollDir = direction
    }
}

@Composable
private fun InlineQueueRow(
    song: Song,
    isCurrent: Boolean,
    /** For the playing song: the music is moving, so the bars on its cover move. */
    isPlaying: Boolean = false,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    /** @see InlineQueue */
    locked: Boolean = false,
    /** Shows the handle; drags on it go to the callbacks below. */
    draggable: Boolean = false,
    /** The copy drawn under the finger while the row is being moved. */
    lifted: Boolean = false,
    /** How far the copy is lifted, 0 to 1: its card fades in and out with it. */
    liftAmount: Float = if (lifted) 1f else 0f,
    /**
     * The YT Music layout's row: no ripple, a brighter handle. In either layout a
     * swipe to the side removes the row.
     */
    swipeToRemove: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    val swipe = if (!locked && !lifted) rememberRowSwipe(onRemove) else null
    val handleDrag = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { onDragStart() },
            onDragEnd = { onDragEnd() },
            onDragCancel = { onDragEnd() },
            onDrag = { change, amount ->
                change.consume()
                onDrag(amount.y)
            },
        )
    }
    val handle: @Composable (Modifier) -> Unit = { handleModifier ->
        Icon(
            Icons.Rounded.DragHandle,
            contentDescription = stringResource(Res.string.drag_to_reorder),
            tint = playerInk(alpha = if (swipeToRemove) 0.7f else 0.4f),
            modifier = handleModifier,
        )
    }
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (lifted) {
                    // Edge to edge, as the playing song's band is: out past
                    // the row's gutters to the sides of the queue.
                    Modifier.drawBehind {
                        val bleed = PLAYER_GUTTER.toPx()
                        drawRect(
                            color = Color.White.copy(alpha = 0.08f * liftAmount),
                            topLeft = androidx.compose.ui.geometry.Offset(-bleed, 0f),
                            size = androidx.compose.ui.geometry.Size(size.width + bleed * 2, size.height),
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
    if (swipe != null) RowSwipeBackground(swipe)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(swipe?.modifier ?: Modifier)
            .clip(RoundedCornerShape(8.dp))
            // Disabled rather than ignored: a tap that ripples and then does
            // nothing reads as the app having missed it.
            // No ripple on the YT Music layout's rows: a tap plays the song.
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = if (swipeToRemove) null else androidx.compose.foundation.LocalIndication.current,
                enabled = !locked,
                onClick = onClick,
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AsyncImage(
                model = rememberRemoteArtworkUrl(song),
                contentDescription = null,
                modifier = Modifier
                    .trackArtSize(44.dp, song.isVideo)
                    .clip(RoundedCornerShape(6.dp))
                    .thumbnailBorder(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
            )
            // The bars fade in on the song that starts, and out on the one that ends.
            val bars = androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (isCurrent) 1f else 0f,
                animationSpec = tween(240),
                label = "queueRowBars",
            )
            val barsOn by remember { derivedStateOf { bars.value > 0f } }
            if (barsOn) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = bars.value }
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingBars(
                        playing = isPlaying,
                        contentDescription = stringResource(Res.string.now_playing),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) LocalQueuePlayingInk.current ?: PlayerInk else playerInk(alpha = 0.92f),
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                // On the playing song's own (lighter) row, its own shade that reads there.
                color = (if (isCurrent) LocalQueuePlayingSubtext.current else null)
                    ?: LocalQueueSubtext.current ?: playerInk(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // In every layout the handle is at the end of the row, as YouTube
        // Music's is; it goes as the row is swiped.
        run {
            if (draggable) {
                // The drag is taken on the whole end of the row, as tall as
                // the cover and well wider than the icon: on the icon's own
                // 24 dp, a finger a little off it took the list or the row's
                // swipe, and the row did not move.
                Box(
                    modifier = Modifier
                        .then(handleDrag)
                        .height(QUEUE_HANDLE_REACH_HEIGHT)
                        .padding(start = QUEUE_HANDLE_REACH_START)
                        .graphicsLayer {
                            val moved = swipe?.offset?.value ?: 0f
                            alpha = (1f - moved / 32.dp.toPx()).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    handle(Modifier.size(24.dp))
                }
            }
        }
    }
    }
}

/**
 * The band of the song's accent behind the playing song's row. Runs past the
 * list's side margins, to the edges of the screen.
 */
private fun Modifier.playingBand(color: Color, strength: () -> Float): Modifier = drawBehind {
    val shown = strength()
    if (shown <= 0f) return@drawBehind
    val bleed = PLAYER_GUTTER.toPx()
    drawRect(
        // [color] carries its own strength: see [InlineQueue]'s playingAccent.
        color = color.copy(alpha = color.alpha * shown),
        topLeft = androidx.compose.ui.geometry.Offset(-bleed, 0f),
        size = androidx.compose.ui.geometry.Size(size.width + bleed * 2, size.height),
    )
}

/**
 * Three bars that rise and fall over the playing song's cover, as YouTube
 * Music has them. Still, at a low height, while the music is paused.
 */
@Composable
private fun PlayingBars(playing: Boolean, contentDescription: String) {
    // Only while the music plays: paused, the bars stand still at one height,
    // and a transition left running asked for every frame to draw nothing new.
    val phases = if (playing) {
        val transition = rememberInfiniteTransition(label = "playingBars")
        listOf(0, 180, 360).map { delayMs ->
            transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 420, delayMillis = delayMs, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "playingBar",
            )
        }
    } else {
        null
    }
    Row(
        modifier = Modifier
            .size(18.dp)
            .semantics { this.contentDescription = contentDescription },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (bar in 0 until 3) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawBehind {
                        val share = phases?.get(bar)?.value ?: 0.3f
                        val h = size.height * share
                        drawRoundRect(
                            color = Color.White,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h),
                            size = androidx.compose.ui.geometry.Size(size.width, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2),
                        )
                    },
            )
        }
    }
}

/**
 * The queue's spinner: Material 3's contained loading indicator in the Google
 * theme (in the second accent's tone, as its mini player wears it), else the
 * plain ring in the player's ink.
 */
@Composable
private fun QueueLoadingSpinner() {
    val google by com.sudhanshu.musicpaglu.data.settings.DialSettings.googleTheme.collectAsState()
    if (google) {
        val container = com.sudhanshu.musicpaglu.ui.player.rememberSecondaryAccentTone()
        com.sudhanshu.musicpaglu.ui.components.ContainedLoadingIndicator(
            container = container,
            indicator = remember(container) { androidx.compose.ui.graphics.lerp(container, Color.White, 0.85f) },
        )
    } else {
        androidx.compose.material3.CircularProgressIndicator(
            color = playerInk(alpha = 0.7f),
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(26.dp),
        )
    }
}

/** The room the spinner stands in while AutoPlay's first songs load. */
private val QUEUE_AUTOPLAY_LOADING_ROOM = 160.dp

/**
 * Whether more songs are on their way to the foot of the queue: set by the
 * app around its ask, read by [InlineQueue] for its spinner.
 */
object QueueLoadingMore {
    val loading = kotlinx.coroutines.flow.MutableStateFlow(false)
}

/** How far a queue row must go to the side, as a share of its width, for the release to remove it. */
internal const val ROW_SWIPE_REMOVE_FRACTION = 0.30f

/**
 * Whether a row let go at [offsetPx] of a [widthPx] wide row is removed.
 * A row that did not go [ROW_SWIPE_REMOVE_FRACTION] of the way comes back.
 */
internal fun rowSwipeRemoves(offsetPx: Float, widthPx: Float): Boolean =
    widthPx > 0f && abs(offsetPx) >= widthPx * ROW_SWIPE_REMOVE_FRACTION

/** One queue row's sideways swipe: where the row is, and the gesture that moves it. */
private class RowSwipe(val offset: Animatable<Float, *>, val modifier: Modifier)

@Composable
private fun rememberRowSwipe(onRemove: () -> Unit): RowSwipe {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val remove by rememberUpdatedState(onRemove)
    val haptics = com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics()
    val modifier = Modifier
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    val width = size.width.toFloat()
                    scope.launch {
                        if (rowSwipeRemoves(offset.value, width)) {
                            // Off the side it was swiped to, the rest of the
                            // way, and then out of the queue.
                            val away = width + PLAYER_GUTTER.toPx()
                            offset.animateTo(if (offset.value < 0f) -away else away, tween(180))
                            remove()
                        } else {
                            offset.animateTo(0f, spring())
                        }
                    }
                },
                onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
                // Either way: the bin is on the side the row leaves.
                onHorizontalDrag = { change, amount ->
                    change.consume()
                    val width = size.width.toFloat()
                    val before = offset.value
                    val after = before + amount
                    val removesBefore = rowSwipeRemoves(before, width)
                    val removesAfter = rowSwipeRemoves(after, width)
                    if (removesBefore != removesAfter) {
                        // Into the red: a firm bump. Back out of it: a tick.
                        haptics.play(
                            if (removesAfter) {
                                com.sudhanshu.musicpaglu.ui.haptics.Haptic.Bump
                            } else {
                                com.sudhanshu.musicpaglu.ui.haptics.Haptic.Tick
                            },
                        )
                    }
                    scope.launch { offset.snapTo(after) }
                },
            )
        }
        .offset { IntOffset(offset.value.roundToInt(), 0) }
    return RowSwipe(offset, modifier)
}

/**
 * What a row leaves behind as it is swiped away, as YouTube Music has it: a
 * band from the edge of the screen that the row leaves, exactly as wide as
 * the row has gone, so nothing is there until the row moves. The bin stands
 * near that edge and the band uncovers it as it widens, the bin growing to
 * its size as the swipe nears the point where a release removes the row.
 * From there the band is red, fading to it rather than changing at once.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.RowSwipeBackground(swipe: RowSwipe) {
    var width by remember { mutableStateOf(0f) }
    val armed by remember(swipe) {
        derivedStateOf { rowSwipeRemoves(swipe.offset.value, width) }
    }
    val band by androidx.compose.animation.animateColorAsState(
        targetValue = if (armed) Color(0xFFE5484D) else Color.Black.copy(alpha = 0.45f),
        animationSpec = tween(220),
        label = "rowSwipeBand",
    )
    // The band's sides in the row's own place: from the screen's edge, past
    // the list's margin, to as far as the row has gone.
    fun androidx.compose.ui.unit.Density.bandSides(moved: Float, rowWidth: Float): Pair<Float, Float> {
        val bleed = PLAYER_GUTTER.toPx()
        return if (moved > 0f) -bleed to (-bleed + moved) else (rowWidth + bleed + moved) to (rowWidth + bleed)
    }
    Box(
        Modifier
            .matchParentSize()
            .onSizeChanged { width = it.width.toFloat() }
            .drawWithContent {
                val moved = swipe.offset.value
                if (moved == 0f) return@drawWithContent
                val (left, right) = bandSides(moved, size.width)
                drawRect(
                    color = band,
                    topLeft = androidx.compose.ui.geometry.Offset(left, 0f),
                    size = androidx.compose.ui.geometry.Size(right - left, size.height),
                )
                // The bin only where the band is.
                clipRect(left = left, top = 0f, right = right, bottom = size.height) {
                    this@drawWithContent.drawContent()
                }
            },
    ) {
        val grow: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
            val reach = (kotlin.math.abs(swipe.offset.value) / (width * ROW_SWIPE_REMOVE_FRACTION).coerceAtLeast(1f))
                .coerceIn(0f, 1f)
            val scale = 0.8f + 0.2f * reach
            scaleX = scale
            scaleY = scale
        }
        Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(Res.string.remove_from_queue),
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 18.dp - PLAYER_GUTTER)
                .size(24.dp)
                .graphicsLayer {
                    grow()
                    alpha = if (swipe.offset.value > 0f) 1f else 0f
                },
        )
        Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = PLAYER_GUTTER - 18.dp)
                .size(24.dp)
                .graphicsLayer {
                    grow()
                    alpha = if (swipe.offset.value < 0f) 1f else 0f
                },
        )
    }
}
