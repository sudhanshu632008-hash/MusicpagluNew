package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.addOutline
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.isSpecified
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.layout.safeDrawing
import com.sudhanshu.musicpaglu.data.SongInfo
import com.sudhanshu.musicpaglu.data.SongInfoRepository
import com.sudhanshu.musicpaglu.data.countLabel
import com.sudhanshu.musicpaglu.ui.components.ThumbDownIcon
import com.sudhanshu.musicpaglu.ui.components.LikeHeart
import com.sudhanshu.musicpaglu.ui.components.ThumbUpIcon
import com.sudhanshu.musicpaglu.ui.components.rememberLikeAnimation
import com.sudhanshu.musicpaglu.ui.components.optimizedHazeEffect
import com.sudhanshu.musicpaglu.ui.components.rememberThumbDownAnimation
import com.sudhanshu.musicpaglu.ui.components.rememberThumbUpAnimation
import com.sudhanshu.musicpaglu.ui.components.thumbDownImpactOverlay
import com.sudhanshu.musicpaglu.ui.components.thumbUpConfettiOverlay
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlinx.coroutines.delay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import androidx.compose.ui.unit.lerp
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.canvas.CanvasArtwork
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.isEpisode
import com.sudhanshu.musicpaglu.sharedui.resources.*
import com.sudhanshu.musicpaglu.ui.components.ExplicitSongTitle
import com.sudhanshu.musicpaglu.ui.components.PlayPauseGlyph
import com.sudhanshu.musicpaglu.ui.components.menuAnchor
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.min
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

// The player's YT Music layout: the cover, the title, a row of option chips
// that scrolls sideways, the seek bar and the transport, and the queue in a
// sheet at the foot of the screen. The first swipe up puts the queue in the
// lower part of the screen, and the second opens it over the whole screen.
//
// The portrait player only. [NowPlayingScreen] owns the song's state (the
// cover, the Canvas, the lyrics, the drawers) and gives it to this layout,
// as it gives it to the landscape one.

/** The space at each side of the main player's content. */
private val YT_GUTTER = 24.dp

/** The height of the bar at the top: the close button, the caption, the output and the menu. */
private val YT_TOP_BAR = 52.dp

/** The height of the small header that stays above the sheet when the sheet is fully open. */
private val YT_MINI_HEADER = 64.dp

/** How much of the sheet shows at the foot of the screen when it is closed, above the navigation bar. */
private val YT_PEEK_HEIGHT = 60.dp

/** The strip at the top of the sheet that holds the handle. */
private val YT_HANDLE_STRIP = 18.dp

/** The row under the handle that holds the sheet's title. */
private val YT_SHEET_TITLE_ROW = 42.dp

/** Where the sheet's top edge is at the half rest, as a share of the player's height. */
private const val YT_HALF_TOP = 0.54f

/** The least room the cover and the controls keep above a half-open sheet. */
private val YT_HALF_MIN_ABOVE = 372.dp

/** The widest the content gets. A tablet held upright centres it. */
private val YT_MAX_WIDTH = 620.dp

/** How far the bar is drawn above its place, to sit as far under the lyric line as the line is under the chips. */
private val YT_BAR_LIFT = 3.5.dp

/**
 * With no lyric line, the bar as far under the chips as the chips are under
 * the artist's name: the line's place closes, and this opens in its stead.
 * On the line's own timing, so the bar moves once, not twice.
 */
@Composable
private fun YtNoLineRoom(noLine: Boolean, modifier: Modifier = Modifier) {
    val room by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (noLine) YT_NO_LINE_ROOM else 0.dp,
        // The lyric line's row opens and closes on the chips' timing: this
        // keeps step with it, so the two always add up (see [YtLineRoomKept]).
        animationSpec = tween(YT_CHIP_MOVE_MS, easing = YtChipEasing),
        label = "ytNoLineRoom",
    )
    Spacer(modifier.height(room))
}

/** What the bar lacks under the chips, with no lyric line, to sit as far under them as they are under the name. */
private val YT_NO_LINE_ROOM = 6.dp

/** The room around the lyric line in its place: 6 dp over it and 8 under (see where it is drawn). */
private val YT_LINE_ROOM_PADS = 14.dp

/**
 * What the cover's place would gain from a song with no lyric line: the line's room, less the
 * little [YtNoLineRoom] opens in its stead.
 */
internal fun ytLineRoomKept(lineRoom: Dp, noLine: Boolean, held: Boolean): Dp =
    if (noLine && held) (lineRoom - YT_NO_LINE_ROOM).coerceAtLeast(0.dp) else 0.dp

/**
 * With no lyric line, the line's room kept over the song's name. The name, the chips and the bar
 * move down into the line's place, and the cover stays where it stands for a song with a line,
 * the same size: its place got the room before, so the cover moved down or grew, and the foot of
 * a full-bleed cover with it.
 *
 * On the line's own timing, as [YtNoLineRoom] is: what the line gives up this takes in the same
 * frames, so the cover's place does not change on the way either.
 *
 * [measuredPx] is the line's room as last laid out, none yet for a player that has shown no line;
 * a line of the strip's text stands in for it until then. Not [held] for an episode or the
 * comments, nor with the line switched off in Settings: nothing has a line there, and the cover
 * has the room.
 */
@Composable
private fun YtLineRoomKept(noLine: Boolean, held: Boolean, measuredPx: () -> Int, modifier: Modifier = Modifier) {
    val synced by PlayerSettings.syncedLyrics.collectAsStateWithLifecycle()
    val lineOn by PlayerSettings.lyricsLine.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = MaterialTheme.typography.titleMedium
    // The strip's own empty line (see [CurrentLyricStrip]): a line of text and 4 dp either side.
    val estimate = remember(measurer, style, density) {
        with(density) { measurer.measure(" ", style, maxLines = 1).size.height.toDp() } + 8.dp + YT_LINE_ROOM_PADS
    }
    val lineRoom = measuredPx().let { if (it > 0) with(density) { it.toDp() } else estimate }
    val room by androidx.compose.animation.core.animateDpAsState(
        targetValue = ytLineRoomKept(lineRoom, noLine = noLine, held = held && synced && lineOn),
        // On the lyric line's own timing, as its row opens or closes beside
        // this: on another, the two did not add up while they moved, and the
        // cover above them moved a little and back, at each skip once the
        // lyrics were known, and as the player opened.
        animationSpec = tween(YT_CHIP_MOVE_MS, easing = YtChipEasing),
        label = "ytLineRoomKept",
    )
    Spacer(modifier.height(room))
}

private val YT_SHEET_CORNER = 22.dp
private val YtSheetShape = RoundedCornerShape(topStart = YT_SHEET_CORNER, topEnd = YT_SHEET_CORNER)
internal val YT_ART_CORNER = 14.dp
private val YtArtShape = RoundedCornerShape(YT_ART_CORNER)
private val YtChipShape: CornerBasedShape = RoundedCornerShape(50)
private val YtStyleChipShape: CornerBasedShape = RoundedCornerShape(9.dp)

/** How far the queue card runs on below the foot of the screen, to keep its rim off screen. */
private val YT_SHEET_OVERHANG = 64.dp

/** A flick of the sheet, in dp a second. */
private val YT_SHEET_FLICK = 420.dp

/** How much of the full-bleed cover's height its foot fades out over. */
private const val YT_BANNER_FADE = 0.42f

/** How far the full-bleed cover runs on below the cover's place, under the title. */
private val YT_BANNER_UNDER_TITLE = 56.dp

/** How far above the title the blur behind the controls starts, over a clip. */
private val YT_CONTROLS_BLUR_LEAD = 64.dp

/** How long the player waits on a song before it asks for its counts, so a run of skips asks for none. */
private const val YT_COUNTS_DELAY_MS = 900L

/**
 * What the layout's frosted surfaces sample: the player's backdrop. Null
 * outside the layout.
 */
private val LocalYtHaze = compositionLocalOf<HazeState?> { null }

/** The song's accent, for the chips' fill (see [YtChipTuning]). */
internal val LocalYtAccent = compositionLocalOf { Color.Unspecified }

/**
 * Held, the cover goes to the album it is the cover of: the same page the
 * album name opens. Only a hold: a tap or a swipe here is still the
 * player's own, so nothing short of a hold is consumed. Nothing for a song
 * with no album page.
 */
@Composable
private fun rememberHoldToOpen(
    albumId: String?,
    onOpen: (String) -> Unit,
    /** A finger that has moved past the touch slop is dragging, not holding: the hold is let go. */
    cancelOnMove: Boolean = false,
): Modifier {
    val haptics = rememberHaptics()
    val open by rememberUpdatedState(onOpen)
    if (albumId == null) return Modifier
    return Modifier.pointerInput(albumId, cancelOnMove) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var released = false
            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                if (!cancelOnMove) {
                    waitForUpOrCancellation()
                    released = true
                    return@withTimeoutOrNull
                }
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || change.isConsumed || !change.pressed ||
                        (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                    ) {
                        released = true
                        return@withTimeoutOrNull
                    }
                }
            }
            if (released) return@awaitEachGesture
            haptics.play(Haptic.Expand)
            open(albumId)
            // The rest of the hold is this gesture's, not a tap's.
            do {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/**
 * A tap target with no ripple circle: the layout's buttons and chips answer a
 * tap with what they do (and a haptic), as YouTube Music's do, not a circle.
 */
@Composable
private fun Modifier.ytClick(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier =
    clickable(
        interactionSource = interactionSource ?: remember { MutableInteractionSource() },
        indication = null,
        enabled = enabled,
        onClick = onClick,
    )



/**
 * The portrait player in its YT Music layout — see the note at the top of
 * this file.
 */
@Composable
internal fun YtMusicPlayer(
    song: Song,
    isPlaying: Boolean,
    /** While the stream resolves and buffers, a play glyph would be wrong. */
    isLoading: Boolean,
    queue: List<Song>,
    queueIndex: Int,
    hasNext: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    /** Whether the song can be liked: an account is signed in, or the song is on the device. */
    canLike: Boolean,
    liked: Boolean,
    /** A party's host has the controls: only play and pause stay. */
    controlsLocked: Boolean,
    /** "Playing from …"; null where Settings hides it. */
    caption: String?,
    art: PlayerArtwork,
    /** The looping clip that plays where the cover is, if the song has one. */
    canvas: CanvasArtwork?,
    canvasRendered: Boolean,
    onCanvasRenderedChange: (Boolean) -> Unit,
    /** The song is a music video that plays as a video, in the cover's place. */
    videoMode: Boolean,
    videoRendered: Boolean,
    onVideoRenderedChange: (Boolean) -> Unit,
    onVideoFullscreen: () -> Unit,
    /** See [OutgoingArtwork]. */
    lastCoverHidden: () -> Boolean,
    /** See [OutgoingArtwork]: the new song's clip on its way, and the clip up over the cover. */
    holdCoverForClip: () -> Boolean = { false },
    clipOverCover: () -> Boolean = { false },
    /** "Full-screen cover art" is on: the cover runs edge to edge at the top of the screen. */
    fullBleed: Boolean,
    /**
     * The clip that runs under the whole screen, as in the Apple Music
     * layout: a Spotify Canvas, or a music video in its place. Null when
     * the song has none; [canvas] is then the clip in the cover, if any.
     */
    backdropClip: (@Composable (Modifier) -> Unit)?,
    /**
     * What is drawn for the clips, where it is not [backdropClip] itself: this
     * song's clip with the last song's fading out over it. Set while either is
     * up, so the last song's clip can fade out over a song with no clip.
     */
    clipLayer: (@Composable (Modifier) -> Unit)? = null,
    /** Records the backdrop for the drawers' frost and for the glass buttons. */
    backdropSource: Modifier,
    /**
     * What records the player's backdrop for the chips' glass to bend: the
     * backdrop and the blur laid over it, whole. Kept apart from
     * [backdropSource], which the blur samples: recorded together, the chips
     * saw the sharp canvas under the blur.
     */
    glassSource: Modifier = Modifier,
    /**
     * How far the controls have stood down over a clip that has the whole
     * screen, 0 to 1: only the title, the lyric line and previous, play and
     * next stay, low on the screen. Read in layout and draw.
     */
    compact: () -> Float,
    /** The song's accent, as the seek bar wears it: the play button's fill. */
    accent: Color,
    /** A tap on the clip: the controls stand down, or come back. Null with no clip. */
    onClipTap: (() -> Unit)?,
    /**
     * The controls have stood down over the clip (a tap, or left alone). The
     * queue at its half rest goes down with them: it stood over the clip
     * with nothing else left of the player.
     */
    controlsAway: Boolean = false,
    /** Whether the queue is at its half rest, or on its way there, rather than all the way up. */
    onQueueHalfChange: (Boolean) -> Unit = {},
    /** What the frosted surfaces of this layout sample. */
    haze: HazeState,
    disliked: Boolean,
    /** The song has lyrics, or they are not found yet. False takes the Lyrics chip away. */
    lyricsAvailable: Boolean,
    /** The lyrics search for this song is over (found, none, or instrumental): see [rememberYtChipFacts]. */
    lyricsSearched: Boolean = true,
    /** Opens the comments of the song's upload. Null where it has none to read. */
    onOpenComments: (() -> Unit)?,
    statusBarTop: Dp,
    /** The menu's glyph is the undo arrow for a moment after a quality upgrade. */
    showRevertCue: Boolean,
    /** The playing song is a podcast episode: it has comments and no lyrics. */
    comments: Boolean,
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    onOpenLyrics: () -> Unit,
    /** A long press on the lyrics chip: the lyrics sources and their settings. */
    onLyricsSources: (() -> Unit)? = null,
    onCloseLyrics: () -> Unit,
    onQueueOpenChange: (Boolean) -> Unit,
    /** Skips the song with a sideways swipe on the cover. */
    artGesture: Modifier,
    /** How far that swipe has moved the cover, in pixels. */
    artOffset: () -> Float,
    quickActions: PlayerQuickActions?,
    autoplayStyles: PlayerAutoplayStyles?,
    onToggleLike: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveInQueue: (Int, Int) -> Unit,
    onQueueDragActiveChange: (Boolean) -> Unit,
    onLoadMoreQueue: (() -> Unit)?,
    onClearQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (browseId: String?, name: String) -> Unit,
    onOpenCaption: () -> Unit,
    onOpenOutput: () -> Unit,
    onListenTogether: () -> Unit,
    onOpenListenTogetherMembers: () -> Unit,
    /** The blurred cover the whole layout stands on. */
    backdrop: @Composable (Modifier) -> Unit,
    scrubber: @Composable () -> Unit,
    /** The one line of lyrics above the seek bar; null where Settings hides it. */
    lyricStrip: (@Composable () -> Unit)?,
    /** The lyrics, for the sheet. */
    lyricsPane: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    /** A landscape window: the cover and controls on the left, the queue on the right. */
    landscape: Boolean = false,
    /** The status bar is hidden: the landscape layout takes its room. */
    statusBarHidden: Boolean = false,
    /**
     * A tablet on its side with the song's music video behind the player:
     * left alone, the player stands down to the cover, the song and the
     * artist in the corner, and a tap brings it back.
     */
    cornerVideo: Boolean = false,
    /** A tablet on its side: see [YtMusicLandscape]'s own. */
    tabletSplit: Boolean = false,
    /**
     * The song's Canvas had the screen when the player was last up, and is a
     * moment from having it again: the player is arranged for it already.
     */
    clipAwaited: Boolean = false,
    /**
     * The width-to-height of the clip behind the player where it is a music
     * video (0 for a Canvas or none): in Material You it is then not cropped
     * to the whole screen, see [ytClipBoxHeight].
     */
    clipAspect: Float = 0f,
) {
    // Material You: the song's accent as the one palette has it this frame
    // ([SongPalette]), so the buttons, chips, queue and ground all move with
    // the play button and the app in one ease, never on their own.
    @Suppress("NAME_SHADOWING")
    val accent = if (isMaterialYouPlayer()) MaterialYouSongColors.primary ?: accent else accent
    // This layout leads the song change: the colours wait for its cover (see [SongChange]).
    androidx.compose.runtime.DisposableEffect(Unit) {
        SongChange.leaders++
        onDispose { SongChange.leaders-- }
    }
    // The cover is in and the words have changed: if no fade of the cover
    // says so (a clip over it), the colours are let go here.
    val artInNow = art.loaded || art.previewLoaded
    androidx.compose.runtime.LaunchedEffect(song.videoId, artInNow) {
        if (!artInNow || SongChange.artInFor == song.videoId) return@LaunchedEffect
        delay(SONG_CHANGE_HOLD_MS + SONG_CHANGE_MS)
        if (SongChange.artInFor != song.videoId) SongChange.artInFor = song.videoId
    }
    if (landscape) {
        YtMusicLandscape(
            song = song, isPlaying = isPlaying, isLoading = isLoading, queue = queue, queueIndex = queueIndex,
            hasNext = hasNext, repeatMode = repeatMode, shuffleEnabled = shuffleEnabled,
            autoplayEnabled = autoplayEnabled, canLike = canLike, liked = liked, disliked = disliked,
            controlsLocked = controlsLocked, caption = caption, art = art, canvas = canvas,
            canvasRendered = canvasRendered, onCanvasRenderedChange = onCanvasRenderedChange,
            videoMode = videoMode, videoRendered = videoRendered, onVideoRenderedChange = onVideoRenderedChange,
            onVideoFullscreen = onVideoFullscreen, lastCoverHidden = lastCoverHidden,
            backdropClip = backdropClip, clipLayer = clipLayer, backdropSource = backdropSource.then(glassSource), accent = accent, haze = haze,
            lyricsAvailable = lyricsAvailable, lyricsSearched = lyricsSearched,
            onOpenComments = onOpenComments, statusBarTop = statusBarTop,
            showRevertCue = showRevertCue, comments = comments, lyricsOpen = lyricsOpen,
            onOpenLyrics = onOpenLyrics, onLyricsSources = onLyricsSources,
            onCloseLyrics = onCloseLyrics, onQueueOpenChange = onQueueOpenChange,
            artGesture = artGesture, artOffset = artOffset, quickActions = quickActions,
            autoplayStyles = autoplayStyles, onToggleLike = onToggleLike, onPlayPause = onPlayPause,
            onNext = onNext, onPrevious = onPrevious, onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat, onToggleAutoplay = onToggleAutoplay, onJumpTo = onJumpTo,
            onRemoveFromQueue = onRemoveFromQueue, onMoveInQueue = onMoveInQueue,
            onQueueDragActiveChange = onQueueDragActiveChange, onLoadMoreQueue = onLoadMoreQueue,
            onClearQueue = onClearQueue, onOpenMenu = onOpenMenu, onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist, onOpenCaption = onOpenCaption, onOpenOutput = onOpenOutput,
            onListenTogether = onListenTogether, onOpenListenTogetherMembers = onOpenListenTogetherMembers,
            backdrop = backdrop, scrubber = scrubber, lyricStrip = lyricStrip, lyricsPane = lyricsPane,
            modifier = modifier, statusBarHidden = statusBarHidden, cornerVideo = cornerVideo,
            tabletSplit = tabletSplit,
        )
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val density = LocalDensity.current
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val heightPx = constraints.maxHeight.toFloat()
        val scope = rememberCoroutineScope()
        val sheet = remember {
            YtQueueSheet(
                initial = when {
                    lyricsOpen -> YT_SHEET_FULL
                    queueOpen -> YT_SHEET_HALF
                    else -> YT_SHEET_PEEK
                },
                scope = scope,
            )
        }
        // The cover and the words on their way to the small header and back: see [YtQueueFlier].
        val queueFlight = remember { YtQueueFlight() }
        // Written before anything below reads them. They change only with the window.
        with(density) {
            val fullTop = (statusBarTop + YT_MINI_HEADER).toPx()
            val peekTop = max(fullTop, heightPx - (YT_PEEK_HEIGHT + navBottom).toPx())
            sheet.fullTop = fullTop
            sheet.peekTop = peekTop
            sheet.halfTop = max(heightPx * YT_HALF_TOP, (statusBarTop + YT_HALF_MIN_ABOVE).toPx())
                .coerceIn(fullTop, peekTop)
            sheet.flick = YT_SHEET_FLICK.toPx()
        }

        // The sheet and the player's own two flags say the same thing two ways:
        // the lyrics and the queue are "open" for the back gesture and for the
        // screen the player comes back to. Each follows the other.
        LaunchedEffect(sheet.target) { onQueueHalfChange(sheet.target == YT_SHEET_HALF) }
        // Taken down with the controls, the half queue comes back up with them.
        // On the controls' own timing, so the two go as one: on its spring the
        // queue came up faster than the controls and ran into the song's name.
        var queueTakenDown by remember { mutableStateOf(false) }
        LaunchedEffect(controlsAway) {
            val withControls = tween<Float>(
                SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            )
            if (controlsAway && sheet.target == YT_SHEET_HALF) {
                queueTakenDown = true
                sheet.animateTo(YT_SHEET_PEEK, spec = withControls)
            } else if (!controlsAway && queueTakenDown) {
                queueTakenDown = false
                if (sheet.target == YT_SHEET_PEEK) sheet.animateTo(YT_SHEET_HALF, spec = withControls)
            }
        }
        // Moved by hand in between (opened, say): that is where it stays.
        LaunchedEffect(sheet.target) { if (sheet.target != YT_SHEET_PEEK) queueTakenDown = false }
        LaunchedEffect(sheet.target) {
            if (sheet.target == YT_SHEET_PEEK) {
                if (lyricsOpen) onCloseLyrics()
                onQueueOpenChange(false)
            } else if (!lyricsOpen) {
                onQueueOpenChange(true)
            }
        }
        LaunchedEffect(lyricsOpen, queueOpen) {
            when {
                lyricsOpen -> if (sheet.target == YT_SHEET_PEEK) sheet.animateTo(YT_SHEET_FULL)
                !queueOpen -> if (sheet.target != YT_SHEET_PEEK) sheet.animateTo(YT_SHEET_PEEK)
                sheet.target == YT_SHEET_PEEK -> sheet.animateTo(YT_SHEET_HALF)
            }
        }
        // Back from the queue goes one rest down: the full queue to the half
        // one, and the half one to the player. Predictive: while the swipe is
        // held the sheet goes part of the way down with it, and a swipe let go
        // short brings it back up. Ahead of the player's own back for the
        // queue, which took the full queue all the way down in one step.
        // Not for the lyrics, which back closes as before.
        val backFrom = sheet.target
        PlayerPredictiveBackHandler(
            enabled = !lyricsOpen && backFrom > YT_SHEET_PEEK,
            onProgress = { progress -> sheet.followBack(backFrom, progress) },
            onCancel = { sheet.animateTo(backFrom) },
        ) {
            sheet.animateTo(if (backFrom > YT_SHEET_HALF) YT_SHEET_HALF else YT_SHEET_PEEK)
        }

        // Composed once for each side of a threshold, not for each frame of the sheet.
        val mainShown by remember { derivedStateOf { sheet.value < 1.7f } }
        // From the half rest up: the cover and the words leaving the player
        // need the header's places to fly to (see [YtQueueFlier]).
        // Kept while a drag on it is under way, too: taken away under the
        // finger, the rest of the drag went on to the panel, which put the
        // player away.
        var headerDragging by remember { mutableStateOf(false) }
        val miniShown by remember { derivedStateOf { sheet.value > YT_SHEET_HALF || headerDragging } }

        val mainScroll = remember(sheet) { ytSheetScroll(sheet, keepLeftover = false) }
        // How the small header asks the queue to scroll back to the playing song.
        val queueRecenter = remember { QueueRecenter() }
        val listScroll = remember(sheet) { ytSheetScroll(sheet, keepLeftover = true, opensTo = YT_SHEET_HALF) }

        // The full-bleed cover takes the cover's place when the setting is on
        // and no clip has the whole screen.
        // Also while a clip that will have the whole screen is still on its way:
        // the cover is there until the clip's first frame, not a dark screen.
        // Kept under a clip once it is up, as well: the clip comes in over the
        // cover with its own sweep, and the cover taken away at its first
        // frame left a dark screen until the sweep had run.
        val banner = fullBleed && !videoMode
        val artInPlace = !banner && backdropClip == null && !clipAwaited
        // The cover's own fade in and out of its place, for the cover in
        // flight to the mini player, which is drawn outside that fade.
        val artShown = animateFloatAsState(
            targetValue = if (artInPlace) 1f else 0f,
            animationSpec = tween(320),
            label = "ytArtShown",
        )
        // The foot of the cover's place, in this layout's pixels. Written when
        // that place is laid out and read in layout, so the sheet's travel
        // moves the banner without a recomposition.
        val artFoot = remember { mutableFloatStateOf(0f) }
        // The same, as it is with the controls up: what the still cover is
        // sized by. The controls stand down over a clip and come back as it
        // goes, and the foot moves with them; a cover sized by that grew
        // under the eye for half a second after each skip from a clip.
        val artFootRest = remember { mutableFloatStateOf(0f) }
        // [0] the backdrop's box, [1] the cover's place. Both are kept, and the
        // foot is worked out when either is placed: the two are placed in no
        // set order, and the cover's place, placed first, was never asked again.
        val placed = remember { arrayOfNulls<LayoutCoordinates>(2) }
        val measureFoot: () -> Unit = {
            val base = placed[0]?.takeIf { it.isAttached }
            val place = placed[1]?.takeIf { it.isAttached }
            if (base != null && place != null) {
                val foot = base.localPositionOf(place, Offset(0f, place.size.height.toFloat())).y
                artFoot.floatValue = foot
                artFootRest.floatValue = ytBannerRestFoot(artFootRest.floatValue, foot, compact())
            }
        }
        // The counts, the Lyrics chip and the lyric line, changed together
        // once all of it is known for the song: see [rememberYtChipFacts].
        // The words wait for the next song's cover and colours: see [SongChange].
        val creditsSong = rememberSongHeldForArt(song, art) { SongChange.paletteReadyFor == song.videoId }
        val chipFacts = rememberYtChipFacts(
            song, lyricsAvailable, lyricsSearched, lyricRow = lyricStrip != null,
            handedOver = creditsSong.videoId == song.videoId,
        )
        val counts = chipFacts.counts
        // The dim on a clip and the blur behind the controls come in as the
        // clip does, and go out when it goes: not on and off in one frame.
        // Held through a change of song from one clip to the next: the leaving
        // clip is no longer "rendered" for the frames before the next one is,
        // and the dim and the band behind the controls went out and came back
        // in that gap, a washed-out flash at every skip between Canvas songs.
        val clipUp = backdropClip != null && canvasRendered
        var clipDimHeld by remember { mutableStateOf(clipUp) }
        // On to a song with no clip at all, the dim goes with the clip, as it
        // fades out over the cover: held and then faded after it, the cover
        // sat grey for over a second and then brightened, as if it changed.
        val clipComing = backdropClip != null
        LaunchedEffect(clipUp, clipComing) {
            if (!clipUp) delay(ytClipDimHoldMs(clipComing))
            clipDimHeld = clipUp
        }
        val clipDim = animateFloatAsState(
            targetValue = if (clipUp || clipDimHeld) 1f else 0f,
            animationSpec = tween(if (clipComing) YT_CLIP_DIM_MS else YT_CLIP_DIM_WITH_CLIP_MS),
            label = "ytClipDim",
        )
        val clipDimOn by remember { derivedStateOf { clipDim.value > 0f } }

        CompositionLocalProvider(
            LocalYtHaze provides haze,
            LocalYtAccent provides accent,
            LocalYtQueueFlight provides queueFlight,
            LocalSongChangeId provides song.videoId,
        ) {
        Box(Modifier.fillMaxSize().then(glassSource)) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    placed[0] = it
                    measureFoot()
                }
                .then(backdropSource),
        ) {
            backdrop(Modifier.fillMaxSize())
            // The cover's top shade is for the status bar's glyphs: it eases
            // out as "Hide status bar" takes the bar away, and back with it.
            val statusBarShade = animateFloatAsState(
                targetValue = if (statusBarHidden) 0f else 1f,
                animationSpec = tween(YT_BAR_AWAY_MS),
                label = "ytBannerStatusShade",
            )
            // Faded in and out: a song with a music video in the cover's
            // place has no banner, and the one after it has.
            AnimatedVisibility(
                visible = banner,
                enter = fadeIn(tween(320)),
                exit = fadeOut(tween(320)),
                modifier = Modifier.fillMaxSize(),
            ) {
                YtBanner(
                    art = art,
                    // The clip behind the whole player plays the clip: not here too.
                    // Kept up under the queue drawn to the top, as a Canvas
                    // behind the whole player is: taken away there, the
                    // animated cover cut to the still one in one frame.
                    canvas = canvas.takeIf { backdropClip == null },
                    canvasRendered = canvasRendered && backdropClip == null,
                    isPlaying = isPlaying,
                    onCanvasRenderedChange = onCanvasRenderedChange,
                    lastCoverHidden = lastCoverHidden,
                    holdForClip = holdCoverForClip,
                    clipOver = clipOverCover,
                    foot = { artFoot.floatValue + YT_BANNER_UNDER_TITLE.toPx() },
                    coverFoot = { (artFootRest.floatValue.takeIf { it > 0f } ?: artFoot.floatValue) + YT_BANNER_UNDER_TITLE.toPx() },
                    // To the mini player's cover and back, as the cover in its
                    // place does; not from under the lyrics or the queue.
                    flies = !lyricsOpen && !queueOpen,
                    statusBarShown = { statusBarShade.value },
                    // The lyrics, or the queue drawn to the top, over the whole
                    // banner: its clip holds its frame there.
                    covered = { sheet.value >= YT_SHEET_FULL - 0.001f },
                )
            }
            val clips = clipLayer ?: backdropClip
            if (clips != null) {
                // Material You: a video's box runs from the top of the screen
                // to where the solid colour under the controls begins, or lower
                // as its shape asks, never narrower than the screen (no bars at
                // its sides): the foot is under the colour anyway, and cropped
                // to the whole height a wide video was zoomed far into.
                val boxed = isMaterialYouPlayer() && clipAspect > 0f
                clips(
                    if (boxed) {
                        Modifier
                            .fillMaxWidth()
                            .layout { measurable, constraints ->
                                val screen = constraints.maxHeight.toFloat()
                                // Down past where the band's fade has turned
                                // solid, so the video's foot is under the colour
                                // and not seen over the fade.
                                val opaque = ytBandOpaqueTop(
                                    bandTop = artFoot.floatValue - YT_CONTROLS_BLUR_LEAD.toPx(),
                                    screen = screen,
                                ) + YT_CLIP_UNDER_BAND.toPx()
                                // With the controls stood down there is no band to
                                // go under, only the soft shade at the foot: the
                                // video runs to the foot of the screen.
                                val height = ytClipBoxHeightAt(
                                    boxed = ytClipBoxHeight(
                                        width = constraints.maxWidth.toFloat(),
                                        aspect = clipAspect,
                                        bandTop = opaque,
                                        screen = screen,
                                    ),
                                    screen = screen,
                                    compact = compact(),
                                ).roundToInt()
                                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                            }
                    } else {
                        Modifier.fillMaxSize()
                    },
                )
            }
            // Darker to the foot, where the title and the controls are read.
            if (clipDimOn) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = clipDim.value }
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.28f),
                                0.4f to Color.Black.copy(alpha = 0.12f),
                                1f to Color.Black.copy(alpha = 0.62f),
                            ),
                        ),
                )
            }
        }
        // Over a clip, the blur behind the controls, as the Apple Music layout has.
        // Inside what the glass records, but not what it samples itself from.
        if (clipDimOn) YtControlsBlur(haze = haze, top = { artFoot.floatValue }, shown = { clipDim.value }, compact = compact)
        }

        // The foot of the main column: the top of the sheet, down to the half
        // rest. With the controls stood down the sheet goes off the foot of the
        // screen, and the column runs on to the navigation bar.
        fun mainFoot(height: Float, nav: Float): Float {
            val withSheet = max(sheet.top(), sheet.halfTop)
            val c = compact()
            return withSheet + (height - nav - withSheet) * c
        }

        // ---- The main player: everything above the sheet ----
        Box(
            modifier = Modifier
                .fillMaxSize()
                // The foot of this column is the top of the sheet, down to the
                // half rest. Above that the sheet goes over it.
                .layout { measurable, constraints ->
                    val foot = mainFoot(constraints.maxHeight.toFloat(), navBottom.toPx()).roundToInt()
                        .coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = foot))
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                }
                .drawWithContent {
                    // Not drawn under the sheet, which is not opaque. With the
                    // sheet closed nothing is cut: there is only its handle and
                    // label there, and while the controls stood down or came
                    // back the cut ran across the foot of the play button.
                    // Nor while the controls stand down over a clip and take
                    // the half queue with them: the song's name comes down
                    // past the sheet's falling top, and cut there, it showed
                    // a band over it until the sheet was all the way down.
                    if (sheet.value <= 0.001f || compact() > 0f) {
                        drawContent()
                    } else {
                        clipRect(bottom = sheet.top()) { this@drawWithContent.drawContent() }
                    }
                }
                .graphicsLayer {
                    alpha = (1f - (sheet.value - YT_SHEET_HALF) / 0.6f).coerceIn(0f, 1f)
                }
                // A move up on the player opens the queue. A move down that the
                // sheet does not use goes on to the panel around the player,
                // which puts the player away.
                .nestedScroll(mainScroll)
                .scrollable(
                    state = rememberScrollableState { 0f },
                    orientation = Orientation.Vertical,
                    enabled = mainShown,
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            // The status bar gone ("Hide status bar"): eased, so the buttons
            // at the top glide up into its room and back.
            val barAway = animateFloatAsState(
                targetValue = if (statusBarHidden) 1f else 0f,
                animationSpec = tween(YT_BAR_AWAY_MS),
                label = "ytBarAway",
            )
            Column(
                modifier = Modifier
                    .widthIn(max = YT_MAX_WIDTH)
                    .fillMaxSize(),
            ) {
                // Status-bar padding sits inside the top-chrome wrapper so
                // buttons lifted into the status bar's room (when it is hidden)
                // stay inside the layer recorded over a flying full-bleed cover.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .dockTopChrome(active = !lyricsOpen && !queueOpen)
                        .padding(top = statusBarTop),
                ) {
                    YtTopBar(
                        modifier = Modifier.graphicsLayer {
                            alpha = 1f - compact()
                            // Faded without a layer of its own: a layer is cut to
                            // the bar, and the buttons raised into the status bar's
                            // room above it were cut off as the fade began.
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        },
                        // Up into the status bar's room while the bar is hidden.
                        buttonsLift = {
                            (statusBarTop - YT_TOP_BUTTONS_EDGE).coerceAtLeast(0.dp).toPx() * barAway.value
                        },
                        caption = caption,
                        showRevertCue = showRevertCue,
                        onOpenCaption = onOpenCaption,
                        onOpenOutput = onOpenOutput,
                        onOpenMenu = onOpenMenu,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned {
                            placed[1] = it
                            measureFoot()
                        }
                        .padding(horizontal = YT_GUTTER, vertical = 10.dp)
                        .then(artGesture)
                        .then(rememberHoldToOpen(song.albumId, onOpenAlbum))
                        .then(
                            if (onClipTap != null) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onClipTap,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    // Empty under a full-bleed cover or a clip: the picture is
                    // behind the player then, and this place takes the swipes.
                    SideEffect { queueFlight.mainArtShown = artInPlace && !videoMode }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = artInPlace,
                        enter = fadeIn(tween(320)),
                        exit = fadeOut(tween(320)),
                        modifier = Modifier
                            .fillMaxSize()
                            .reportsMainArt(queueFlight)
                            // On its way to the header above the full queue, the copy is the one on screen.
                            .graphicsLayer {
                                val away = ytQueueFlightAt(sheet.value) > 0f && queueFlight.miniArt.width > 0f
                                alpha = if (away && !videoMode) 0f else 1f
                            },
                    ) {
                        YtArtwork(
                            song = song,
                            isPlaying = isPlaying,
                            art = art,
                            // Kept playing under the queue, so it carries on, not
                            // from its start, when the queue goes back down.
                            canvas = canvas,
                            canvasRendered = canvasRendered,
                            onCanvasRenderedChange = onCanvasRenderedChange,
                            videoMode = videoMode && mainShown,
                            videoRendered = videoRendered,
                            onVideoRenderedChange = onVideoRenderedChange,
                            onVideoFullscreen = onVideoFullscreen,
                            lastCoverHidden = lastCoverHidden,
                            offset = artOffset,
                            // Not from under the lyrics or the queue.
                            flies = !lyricsOpen && !queueOpen,
                            flightAlpha = { artShown.value },
                        )
                    }
                    YtChipTuner(Modifier.align(Alignment.Center))
                }
                // The lyric line's room, for a song that has no line: here,
                // over the name, so the cover above keeps its place and size.
                // It folds as the line's own place does, under the queue and
                // when the controls stand down over a clip.
                val lineRoomPx = remember { mutableIntStateOf(0) }
                YtLineRoomKept(
                    noLine = !chipFacts.lyricRow,
                    held = !song.isEpisode && !comments,
                    measuredPx = { lineRoomPx.intValue },
                    modifier = Modifier
                        .foldAway { sheet.value.coerceIn(YT_SHEET_PEEK, YT_SHEET_HALF) }
                        .foldAway { compact() },
                )
                YtCredits(
                    song = creditsSong,
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                    modifier = Modifier
                        .padding(horizontal = YT_GUTTER)
                        .graphicsLayer {
                            alpha = if (ytQueueFlightAt(sheet.value) > 0f && queueFlight.miniText.height > 0f) 0f else 1f
                        },
                    // Once the Canvas is in: it has the cover's place. So does an
                    // animated cover playing in the full-bleed cover: the small
                    // still cover stands beside the name, and flies with it.
                    cover = ytCreditsCoverShown(
                        clipBehindUp = backdropClip != null && canvasRendered,
                        animatedCoverUp = banner && canvas != null && canvasRendered,
                        awaited = clipAwaited,
                    ),
                    flies = !lyricsOpen && !queueOpen,
                    // Held while the words are up over the queue: they show it there.
                    held = { ytQueueFlightAt(sheet.value) > 0f },
                )
                // The chips and the lyric line give their room to the queue as
                // the sheet comes up to the half rest. The chips also go when
                // the controls stand down over a clip; the lyric line stays.
                Column(Modifier.foldAway { sheet.value.coerceIn(YT_SHEET_PEEK, YT_SHEET_HALF) }) {
                    Column(
                        Modifier
                            .foldAway { compact() }
                            // The chips shrink as their room folds away over a
                            // clip, and grow back as it opens.
                            .graphicsLayer {
                                val scale = 1f - YT_CHIPS_SHRINK * compact()
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
                            },
                    ) {
                    Spacer(Modifier.height(14.dp))
                    YtOptionChips(
                        canLike = canLike,
                        liked = liked,
                        disliked = disliked,
                        likeCount = countLabel(counts?.likes),
                        commentCount = countLabel(counts?.comments),
                        lyricsAvailable = chipFacts.lyrics && !comments,
                        pending = chipFacts.pending,
                        lyricsPending = chipFacts.lyricsPending,
                        autoplayEnabled = autoplayEnabled,
                        controlsLocked = controlsLocked,
                        quickActions = quickActions,
                        onToggleLike = onToggleLike,
                        onOpenLyrics = onOpenLyrics,
                        onLyricsSources = onLyricsSources,
                        onOpenComments = onOpenComments,
                        onToggleAutoplay = onToggleAutoplay,
                        onListenTogether = onListenTogether,
                        onOpenListenTogetherMembers = onOpenListenTogetherMembers,
                        episode = song.isEpisode,
                    )
                    }
                    // The line opens its room and fades in when a song has
                    // lyrics, and closes it when the next has none. The last
                    // line is kept to draw while it goes.
                    val keptStrip = remember { androidx.compose.ui.node.Ref<@Composable () -> Unit>() }
                    if (lyricStrip != null) keptStrip.value = lyricStrip
                    // Opens and closes with the chips' fill-in, not on its own.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = chipFacts.lyricRow,
                        enter = androidx.compose.animation.expandVertically(tween(YT_CHIP_MOVE_MS, easing = YtChipEasing)) +
                            fadeIn(tween(YT_CHIP_MOVE_MS - 60, delayMillis = 60)),
                        exit = androidx.compose.animation.shrinkVertically(tween(YT_CHIP_MOVE_MS, easing = YtChipEasing)) +
                            fadeOut(tween(YT_CHIP_MOVE_MS / 2)),
                        // A song with no lyrics, or marked instrumental: the
                        // line's place is empty, so it folds away with the
                        // chips as the controls stand down over a clip, and
                        // the song's name comes down into it.
                        modifier = if (lyricsAvailable && !comments) Modifier else Modifier.foldAway { compact() },
                    ) {
                        // Room under the line: the strip draws itself 6dp below its
                        // own place (see [CurrentLyricStrip]), and the fold around it
                        // clips to its bounds, which cut off the feet of g, y and p.
                        Box(
                            Modifier
                                // Held open while the next song's lyrics are looked
                                // for, with nothing in it: its room, not the last song's line.
                                // Kept as it closes too: let go on the closing frame, the
                                // row dropped to its bare padding in one step before it
                                // folded, and the cover and the clip above moved with it.
                                .then(
                                    if (lyricStrip == null) {
                                        Modifier.heightIn(min = with(LocalDensity.current) { lineRoomPx.intValue.toDp() })
                                    } else {
                                        Modifier
                                    },
                                )
                                // The line's whole room, for [YtLineRoomKept].
                                .onSizeChanged { lineRoomPx.intValue = it.height }
                                .padding(horizontal = YT_GUTTER)
                                .padding(top = 6.dp, bottom = 8.dp),
                        ) {
                            (lyricStrip ?: keptStrip.value?.takeUnless { chipFacts.lyricRow })?.invoke()
                        }
                    }
                    // Folds with the chips over a clip: it is their room.
                    YtNoLineRoom(noLine = !chipFacts.lyricRow, modifier = Modifier.foldAway { compact() })
                }
                // The bar as far under the lyric line as the line is under
                // the chips. The line's text box is 12 dp under the chips (6
                // of room, and the line drawn 6 lower); the bar sat 21.5 under
                // it (2 of room left under the line, a 6 dp gap, and the bar
                // 13.5 into the slider's touch area). The gap goes, and the
                // bar comes up the 3.5 left over: the times go with it.
                Column(Modifier.foldAway { compact() }) {
                    Box(
                        Modifier
                            .padding(horizontal = YT_GUTTER)
                            .offset(y = -YT_BAR_LIFT),
                    ) { scrubber() }
                    // Room between the quality line under the bar and the
                    // play button: the bar and all above it sit this much higher.
                    Spacer(Modifier.height(YT_QUALITY_ROOM))
                }
                // "Canvas Controls" off in Settings: previous, play and next
                // go with the rest as the controls stand down over a clip,
                // and the song's name and its lyric line sit at the foot.
                val canvasControls by PlayerSettings.canvasControls.collectAsStateWithLifecycle()
                Box(Modifier.foldAway { if (canvasControls) 0f else compact() }) {
                YtTransport(
                    compact = compact,
                    accent = accent,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    hasNext = hasNext,
                    repeatMode = repeatMode,
                    shuffleEnabled = shuffleEnabled,
                    controlsLocked = controlsLocked,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    modifier = Modifier.padding(horizontal = YT_GUTTER - 12.dp),
                    artworkUrl = song.thumbnailUrl,
                )
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // ---- The small header, above a sheet that is fully open ----
        // On a band: the backdrop half as bright under light text, or half way
        // to white under dark text, from the top of the screen to the sheet.
        // A tap on it scrolls the queue back to the playing song.
        if (miniShown) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Whole down to where the sheet's top is now, and fading
                    // out under it, so the fade is under the sheet and there
                    // is no line where the band ends above it.
                    // One height for as long as the sheet is on its way, and
                    // the mask below does the cutting: sized to the sheet's
                    // top on every frame, the band's frost and its buffer were
                    // made again at a new size on every frame of the last of
                    // the way up and the first of the way down, which is
                    // where the sheet stuttered. At rest fully open it is
                    // only as tall as it shows, so there is no more of the
                    // picture under it to blur than there was.
                    .layout { measurable, constraints ->
                        val atRest = sheet.value == YT_SHEET_FULL
                        val foot = if (atRest) sheet.top() else sheet.halfTop
                        val h = (foot + YT_SHEET_CORNER.toPx() + YT_BAND_FADE.toPx()).roundToInt()
                            .coerceIn(1, constraints.maxHeight.coerceAtLeast(1))
                        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, h))
                        layout(constraints.maxWidth, h) { placeable.place(0, 0) }
                    }
                    .graphicsLayer {
                        alpha = ((sheet.value - 1.4f) / 0.6f).coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        // Solid past the card's top edge, behind its round
                        // corners: the fade starts only where the card is over it.
                        val solid = sheet.top() + YT_SHEET_CORNER.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startY = solid,
                                endY = solid + YT_BAND_FADE.toPx(),
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .ytFrostedBand(haze, accent)
                    // A drag on the header (and the status bar's room above
                    // it) moves the queue, as the queue's own header does:
                    // left to the player around it, a drag down here put the
                    // whole player away.
                    .draggable(
                        state = rememberDraggableState { delta -> sheet.dragBy(delta) },
                        orientation = Orientation.Vertical,
                        onDragStarted = { headerDragging = true },
                        onDragStopped = { velocity ->
                            headerDragging = false
                            sheet.settle(velocity)
                        },
                    )
                    .padding(top = statusBarTop),
                contentAlignment = Alignment.TopCenter,
            ) {
                YtMiniHeader(
                    song = song,
                    art = art,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    onPlayPause = onPlayPause,
                    onOpenPlayer = {
                        // Back to the playing song; already there, back to the player.
                        if (queueRecenter.action?.invoke() != true) sheet.animateTo(YT_SHEET_PEEK)
                    },
                    modifier = Modifier
                        .widthIn(max = YT_MAX_WIDTH)
                        .height(YT_MINI_HEADER),
                    flight = queueFlight,
                    // Not until the sheet is fully open: on the way, the travelling copies are.
                    flying = { sheet.value < YT_SHEET_FULL },
                    travel = {
                        val words = queueFlight.mainText
                        val place = queueFlight.miniText
                        if (words.height <= 0f || place.height <= 0f) {
                            0f
                        } else {
                            // The middle of the travelling words (see
                            // [YtQueueFlier]), less the header's own middle.
                            val t = ytQueueFlightAt(sheet.value)
                            val top = androidx.compose.ui.util.lerp(words.top, place.top, t)
                            val middle = top + words.height * androidx.compose.ui.util.lerp(1f, YT_HEADER_TEXT_SCALE, t) / 2f
                            val atRest = place.top + words.height * YT_HEADER_TEXT_SCALE / 2f
                            middle - atRest
                        }
                    },
                )
            }
        }

        // ---- The sheet: the queue, or the lyrics ----
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Always its full height, and moved: the list in it is laid out
                // once, not on each frame of the sheet's travel.
                .layout { measurable, constraints ->
                    val height = (constraints.maxHeight - sheet.fullTop).roundToInt().coerceAtLeast(0)
                    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val away = compact() * (constraints.maxHeight - sheet.peekTop)
                        placeable.place(0, (sheet.top() + away).roundToInt())
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = YT_MAX_WIDTH).fillMaxSize()) {
            // The card is not there with the sheet closed: only the handle and
            // the label are. It comes in as the sheet is pulled up.
            // No card at the half rest, as YouTube Music has it: the list
            // stands on the player. It comes in on the way to full.
            // Solid and Material You: the card comes in as soon as the sheet is
            // pulled, so the queue is never laid over the player see-through.
            val cardShown = ytSheetCardShown { sheet.value }
            YtSheetSurface(
                haze = haze,
                accent = accent,
                shown = cardShown,
                open = { (sheet.value / YT_SHEET_HALF).coerceIn(0f, 1f) },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(YtSheetShape),
            ) {
                val sheetDrag = rememberDraggableState { delta -> sheet.dragBy(delta) }
                val haptics = rememberHaptics()
                val headerOnCard by remember { derivedStateOf { sheet.value > (YT_SHEET_HALF + YT_SHEET_FULL) / 2f } }
                YtSheetHeader(
                    accent = accent,
                    onCard = headerOnCard,
                    title = queueTitle(song),
                    lyrics = lyricsOpen,
                    autoplayEnabled = autoplayEnabled,
                    open = { (sheet.value / YT_SHEET_HALF).coerceIn(0f, 1f) },
                    full = { ((sheet.value - YT_SHEET_HALF) / (YT_SHEET_FULL - YT_SHEET_HALF)).coerceIn(0f, 1f) },
                    onToggleAutoplay = onToggleAutoplay,
                    onCloseLyrics = onCloseLyrics,
                    modifier = Modifier
                        .draggable(
                            state = sheetDrag,
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity -> sheet.settle(velocity) },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            // A tap opens a closed sheet, as the first swipe does.
                            if (sheet.target == YT_SHEET_PEEK) {
                                haptics.play(Haptic.Expand)
                                sheet.animateTo(YT_SHEET_HALF)
                            }
                        },
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = PLAYER_GUTTER),
                ) {
                    // Light on the dark card; at the half rest, with no card,
                    // the player's own ink over the player.
                    val cardUp by remember { derivedStateOf { sheet.value > (YT_SHEET_HALF + YT_SHEET_FULL) / 2f } }
                    YtDarkSurfaceInk(accent, onCard = cardUp, cardShown = cardShown) {
                    Crossfade(
                        targetState = lyricsOpen,
                        animationSpec = tween(240),
                        label = "ytSheetPage",
                    ) { showLyrics ->
                    if (showLyrics) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .nestedScroll(listScroll)
                                .padding(bottom = navBottom + 8.dp),
                        ) { lyricsPane() }
                    } else {
                        // No chips while a party's host has the queue.
                        val styles = autoplayStyles?.takeUnless { controlsLocked }
                        InlineQueue(
                            queue = queue,
                            currentIndex = queueIndex,
                            autoplayEnabled = autoplayEnabled,
                            controlsLocked = controlsLocked,
                            onJumpTo = onJumpTo,
                            onRemove = onRemoveFromQueue,
                            onMove = onMoveInQueue,
                            onClear = onClearQueue,
                            onDragActiveChange = onQueueDragActiveChange,
                            modifier = Modifier.fillMaxSize(),
                            showTitle = false,
                            listScroll = listScroll,
                            autoplayStyleLoading = styles?.loadingId != null,
                            // Lighter at the half rest, where the list is on the
                            // player with no card; near solid on the card.
                            playingBandAlpha = animateFloatAsState(
                                targetValue = if (cardUp) 0.92f else 0.35f,
                                animationSpec = tween(260),
                                label = "ytPlayingBand",
                            ).value,
                            autoplayStyles = if (styles != null) {
                                { heading ->
                                    // Asked for only when the queue is open
                                    // and this place in it is near the screen.
                                    val open by remember { derivedStateOf { sheet.value > 0.05f } }
                                    LaunchedEffect(styles.songId, open) { if (open) styles.onShown() }
                                    // A song that offers no styles keeps the heading.
                                    YtAutoplayHeadingOrChips(styles, heading)
                                }
                            } else {
                                null
                            },
                            bottomInset = navBottom + 16.dp,
                            swipeRows = true,
                            recenter = queueRecenter,
                            shortTopFade = 14.dp,
                            isPlaying = isPlaying,
                            onNearEnd = onLoadMoreQueue,
                        )
                    }
                    }
                    }
                }
            }
            }
        }

        // ---- The cover and the words on their way to the header and back ----
        YtQueueFlier(
            flight = queueFlight,
            song = song,
            art = art,
            sheetValue = { sheet.value },
            sheetTop = { sheet.top() },
        )
        }
    }
}

/**
 * The YT Music layout in a landscape window, after YouTube Music's tablet
 * player: the cover and the controls on the left, with the cover as large
 * as that side allows, and the queue on the right. The lyrics take the
 * queue's place when they are open.
 *
 * A tap on the cover shows the song's clip (a Canvas, or its music video)
 * behind the whole player, when it has one, and a second tap the cover again.
 */
@Composable
private fun YtMusicLandscape(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    queue: List<Song>,
    queueIndex: Int,
    hasNext: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    canLike: Boolean,
    liked: Boolean,
    disliked: Boolean,
    controlsLocked: Boolean,
    caption: String?,
    art: PlayerArtwork,
    canvas: CanvasArtwork?,
    canvasRendered: Boolean,
    onCanvasRenderedChange: (Boolean) -> Unit,
    videoMode: Boolean,
    videoRendered: Boolean,
    onVideoRenderedChange: (Boolean) -> Unit,
    onVideoFullscreen: () -> Unit,
    lastCoverHidden: () -> Boolean,
    backdropClip: (@Composable (Modifier) -> Unit)?,
    clipLayer: (@Composable (Modifier) -> Unit)?,
    backdropSource: Modifier,
    accent: Color,
    haze: HazeState,
    lyricsAvailable: Boolean,
    lyricsSearched: Boolean,
    onOpenComments: (() -> Unit)?,
    statusBarTop: Dp,
    showRevertCue: Boolean,
    comments: Boolean,
    lyricsOpen: Boolean,
    onOpenLyrics: () -> Unit,
    onLyricsSources: (() -> Unit)?,
    onCloseLyrics: () -> Unit,
    onQueueOpenChange: (Boolean) -> Unit,
    artGesture: Modifier,
    artOffset: () -> Float,
    quickActions: PlayerQuickActions?,
    autoplayStyles: PlayerAutoplayStyles?,
    onToggleLike: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveInQueue: (Int, Int) -> Unit,
    onQueueDragActiveChange: (Boolean) -> Unit,
    onLoadMoreQueue: (() -> Unit)?,
    onClearQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (browseId: String?, name: String) -> Unit,
    onOpenCaption: () -> Unit,
    onOpenOutput: () -> Unit,
    onListenTogether: () -> Unit,
    onOpenListenTogetherMembers: () -> Unit,
    backdrop: @Composable (Modifier) -> Unit,
    scrubber: @Composable () -> Unit,
    lyricStrip: (@Composable () -> Unit)?,
    lyricsPane: @Composable () -> Unit,
    modifier: Modifier,
    statusBarHidden: Boolean,
    cornerVideo: Boolean = false,
    /**
     * A tablet or an open foldable on its side: the cover and the controls
     * stand in the middle with the queue away, pulled up from the controls'
     * foot to take its side (see [YT_SPLIT_SHARE]). A phone on its side keeps
     * the queue always up beside them.
     */
    tabletSplit: Boolean = false,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // With the status bar hidden, the top bar and the queue's header go up
    // into its room, eased as in portrait: they jumped up in one frame as
    // the bar went.
    val topInset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (statusBarHidden) 0.dp else statusBarTop,
        animationSpec = tween(YT_BAR_AWAY_MS),
        label = "ytLandscapeTop",
    )
    // On a phone on its side the queue is always up on the right: it is not a
    // place that Back has to leave first. On a tablet it is pulled up from the
    // controls, and Back puts it away (see [paneOpen]).
    var paneOpen by remember { mutableStateOf(false) }
    LaunchedEffect(tabletSplit, paneOpen) { onQueueOpenChange(tabletSplit && paneOpen) }
    // The lyrics are the pane too: opened, they take the queue's place.
    LaunchedEffect(lyricsOpen) { if (lyricsOpen) paneOpen = false }
    PlayerBackHandler(enabled = tabletSplit && paneOpen && !lyricsOpen) { paneOpen = false }
    // How far the pane is up, 0 (the cover and the controls in the middle, the
    // queue away) to 1 (they stand to the left, the queue up on the right).
    // Plain state driven by an animation and by a finger, as the portrait
    // layout's sheet is: read only in layout and draw.
    val paneUp = !tabletSplit || paneOpen || lyricsOpen
    val pane = remember { mutableFloatStateOf(if (paneUp) 1f else 0f) }
    var paneDragging by remember { mutableStateOf(false) }
    LaunchedEffect(paneUp, paneDragging) {
        if (paneDragging) return@LaunchedEffect
        val to = if (paneUp) 1f else 0f
        val from = pane.floatValue
        if (from == to) return@LaunchedEffect
        androidx.compose.animation.core.animate(
            initialValue = from,
            targetValue = to,
            animationSpec = tween(
                (YT_PANE_MS * kotlin.math.abs(to - from)).roundToInt().coerceAtLeast(120),
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
        ) { value, _ -> pane.floatValue = value }
    }
    val paneNow: () -> Float = { pane.floatValue }
    // The share of the width the cover and the controls have.
    val share = if (tabletSplit) YT_SPLIT_SHARE else 0.5f
    // A music video or a clip always plays behind the whole player here. A
    // tap on its place takes the controls and the queue away, so that only
    // the picture shows, and a tap anywhere brings them back.
    val clipShown = backdropClip != null
    var bare by remember(song.videoId) { mutableStateOf(false) }
    LaunchedEffect(clipShown) { if (!clipShown) bare = false }
    val autoHide by PlayerSettings.spotifyCanvasAutoHide.collectAsStateWithLifecycle()
    // Over a clip on a tablet, the player stands down by itself once it is
    // left alone (over any clip with "Auto-hide player controls" on, over a
    // music video always), the lyrics up or not. Each touch starts the wait
    // again. One channel for the two waits below: the first needs a clip and
    // the second needs none, so only one of them is ever listening.
    val touches = remember { Channel<Unit>(Channel.CONFLATED) }
    LaunchedEffect(cornerVideo, tabletSplit, autoHide, clipShown, bare, isPlaying, lyricsOpen) {
        val standsDown = if (tabletSplit) cornerVideo || autoHide else cornerVideo
        if (!standsDown || !clipShown || bare || !isPlaying || (lyricsOpen && !tabletSplit)) return@LaunchedEffect
        touches.awaitQuiet(VIDEO_CORNER_IDLE_MS)
        bare = true
    }
    // How far the player has stood down over the clip, 0 to 1.
    val bareT = animateFloatAsState(
        targetValue = if (bare) 1f else 0f,
        animationSpec = tween(YT_BARE_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "ytLandscapeBare",
    )
    // The rest of the player is gone over the first part of that, the words
    // travelling to the corner over all of it.
    val chromeAway: () -> Float = { (bareT.value * 1.8f).coerceIn(0f, 1f) }
    val chrome by animateFloatAsState(
        targetValue = if (bare) 0f else 1f,
        animationSpec = tween(320),
        label = "ytLandscapeChrome",
    )
    // A music video in the cover's place: the controls stand down over it as
    // they do over a clip upright, on a tap on the picture or once the player
    // is left alone, and the queue or the lyrics on the right go off to the
    // right, so the picture has the screen. A tap on it brings them back.
    val videoCanStandDown = videoMode && !clipShown
    var videoAway by remember(song.videoId) { mutableStateOf(false) }
    LaunchedEffect(videoCanStandDown) { if (!videoCanStandDown) videoAway = false }
    LaunchedEffect(videoCanStandDown, videoAway, autoHide, isPlaying, lyricsOpen) {
        if (!videoCanStandDown || videoAway || !autoHide || !isPlaying || lyricsOpen) return@LaunchedEffect
        touches.awaitQuiet(VIDEO_CORNER_IDLE_MS)
        videoAway = true
    }
    // Told to a tablet's full screen button: it stands down with the controls.
    SideEffect { PlayerSubviews.sidewaysAway = bare || videoAway }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { PlayerSubviews.sidewaysAway = false } }
    val away = animateFloatAsState(
        targetValue = if (videoAway) 1f else 0f,
        animationSpec = tween(YT_LANDSCAPE_AWAY_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "ytLandscapeAway",
    )
    val awayNow: () -> Float = { away.value }
    // Previous, play and next stay with "Canvas controls" on, as upright.
    val canvasControls by PlayerSettings.canvasControls.collectAsStateWithLifecycle()
    val creditsSong = rememberSongHeldForArt(song, art) { SongChange.paletteReadyFor == song.videoId }
    val chipFacts = rememberYtChipFacts(
        song, lyricsAvailable, lyricsSearched, lyricRow = false,
        handedOver = creditsSong.videoId == song.videoId,
    )
    val counts = chipFacts.counts
    val haptics = rememberHaptics()
    // The dim on the clip comes in as the clip does: see the portrait layout.
    val clipDim = animateFloatAsState(
        targetValue = if (clipShown && canvasRendered) 1f else 0f,
        animationSpec = tween(520),
        label = "ytLandscapeClipDim",
    )
    val clipDimOn by remember { derivedStateOf { clipDim.value > 0f } }

    // ---- A tablet: the queue pulled up from the controls' foot ----
    val density = LocalDensity.current
    // On a wide tablet the song's name, the artist and the small cover are
    // made bigger: from nothing at the split's own width to YT_CREDITS_GROW
    // (with the controls up) or YT_CREDITS_GROW_BARE (stood down over a clip)
    // at YT_CREDITS_GROW_TO_DP or more, by the window's width.
    val windowWidthDp = with(density) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width.toDp().value }
    val creditsRamp = if (!tabletSplit) 0f else
        ((windowWidthDp - YT_CREDITS_GROW_FROM_DP) / (YT_CREDITS_GROW_TO_DP - YT_CREDITS_GROW_FROM_DP)).coerceIn(0f, 1f)
    val creditsScale = 1f + YT_CREDITS_GROW * creditsRamp
    // From the size with the controls up to the size in the corner: a move
    // of the words' own layer, not a new layout at each frame of it.
    val cornerBoost = (1f + YT_CREDITS_GROW_BARE * creditsRamp) / creditsScale
    // The player's own box in the window, and the words' place in it: where
    // the song's name stands, to start the blur behind it there, and to take
    // it to the corner when the player stands down over a clip.
    val playerBox = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val leftBox = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val creditsBox = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val creditsTop = remember { mutableFloatStateOf(-1f) }
    val measureCredits: () -> Unit = {
        val left = leftBox[0]?.takeIf { it.isAttached }
        val words = creditsBox[0]?.takeIf { it.isAttached }
        if (left != null && words != null) {
            creditsTop.floatValue = left.localPositionOf(words, Offset.Zero).y
        }
    }
    val sideInset = WindowInsets.safeDrawing.asPaddingValues()
        .calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current)
    val paneDrag = Modifier.ytPaneDrag(
        pane = paneNow,
        onStart = { paneDragging = true },
        onDelta = { dy ->
            val travel = (playerBox[0]?.size?.height ?: 0) * YT_PANE_DRAG_TRAVEL
            if (travel > 0f) pane.floatValue = (pane.floatValue - dy / travel).coerceIn(0f, 1f)
        },
        onEnd = { velocity ->
            val flick = with(density) { YT_SHEET_FLICK.toPx() }
            val open = when {
                velocity < -flick -> true
                velocity > flick -> false
                else -> pane.floatValue > 0.5f
            }
            paneDragging = false
            if (open) {
                if (!lyricsOpen) paneOpen = true
            } else {
                paneOpen = false
                if (lyricsOpen) onCloseLyrics()
            }
        },
    )
    // What the lyrics are over a clip the controls have stood down from: not
    // the pane's whole side but its foot, at the bottom right.
    val lyricsCorner: () -> Float = { if (tabletSplit && lyricsOpen) bareT.value else 0f }
    // The rest of the controls, as far as they are gone.
    val chromeGone: () -> Float = { if (tabletSplit) chromeAway() else 0f }

    CompositionLocalProvider(LocalYtHaze provides haze, LocalYtAccent provides accent, LocalSongChangeId provides song.videoId) {
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { playerBox[0] = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        touches.trySend(Unit)
                    }
                }
            },
    ) {
        Box(Modifier.fillMaxSize().then(backdropSource)) {
            backdrop(Modifier.fillMaxSize())
            // The cover on the left side, here so that the blur behind the
            // controls can see it. It stays under a clip, which comes in over
            // it: taken away when the clip was only on its way, it left the
            // side empty until the clip was up.
            androidx.compose.animation.AnimatedVisibility(
                visible = !videoMode,
                enter = fadeIn(tween(320)),
                exit = fadeOut(tween(320)),
                modifier = Modifier.fillMaxHeight().ytLandscapeSplit(false, share, paneNow, awayNow),
            ) {
                YtSideCover(
                    art = art,
                    // The clip behind the whole player plays the clip: not here too.
                    canvas = canvas.takeIf { !clipShown },
                    canvasRendered = canvasRendered && !clipShown,
                    isPlaying = isPlaying,
                    onCanvasRenderedChange = onCanvasRenderedChange,
                    lastCoverHidden = lastCoverHidden,
                    offset = artOffset,
                    // In the middle, with the queue away: the cover's own edge
                    // is the one soft enough to stand on the backdrop.
                    middle = if (tabletSplit) ({ 1f - paneNow() }) else ({ 0f }),
                )
            }
            (clipLayer ?: backdropClip)?.invoke(Modifier.fillMaxSize())
            if (clipDimOn) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = chrome * clipDim.value }
                        .background(Color.Black.copy(alpha = 0.35f)),
                )
            }
        }
        // Over a clip on a tablet, the player stands down to the song's name
        // in the corner, on a soft shade from the corner for a bright picture:
        // a wash well past the words, out to nothing before its own edge.
        if (tabletSplit) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = bareT.value
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                    .drawBehind {
                        if (bareT.value <= 0f) return@drawBehind
                        val corner = Offset(0f, size.height)
                        val reach = YT_CORNER_SHADE.toPx()
                        drawRect(
                            Brush.radialGradient(
                                0f to Color.Black.copy(alpha = 0.55f),
                                0.45f to Color.Black.copy(alpha = 0.32f),
                                0.75f to Color.Black.copy(alpha = 0.1f),
                                1f to Color.Transparent,
                                center = corner,
                                radius = reach,
                            ),
                        )
                    },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                // A phone on its side: the whole player fades. A tablet's goes
                // piece by piece, so the song's name can stay and travel.
                .then(if (tabletSplit) Modifier else Modifier.graphicsLayer { alpha = chrome }),
        ) {
            // ---- Left: the cover and the controls ----
            // The cover fills this side, behind the controls, and fades out
            // at its foot and toward the queue. A music video keeps its own
            // picture in the place between the top bar and the title. With
            // the controls stood down over it, this side takes the screen.
            Box(
                Modifier
                    .fillMaxHeight()
                    .ytLandscapeSplit(false, share, paneNow, awayNow)
                    .onGloballyPositioned {
                        leftBox[0] = it
                        measureCredits()
                    },
            ) {
            // Behind the title and the controls: the cover blurred, and darker
            // under light text or lighter under dark text, coming in from
            // just above the song's name.
            YtControlsBackdrop(
                haze = haze,
                top = { creditsTop.floatValue },
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - chromeGone()
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
                // Soft at its sides with the queue away, where it has the
                // backdrop either side of it.
                sides = if (tabletSplit) ({ 1f - paneNow() }) else ({ 0f }),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = navBottom),
            ) {
                YtTopBar(
                    modifier = Modifier.graphicsLayer {
                        alpha = (1f - away.value) * (1f - chromeGone())
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                    caption = caption,
                    showRevertCue = showRevertCue,
                    onOpenCaption = onOpenCaption,
                    onOpenOutput = onOpenOutput,
                    onOpenMenu = onOpenMenu,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = YT_GUTTER, vertical = 8.dp)
                        .then(artGesture)
                        .then(rememberHoldToOpen(song.albumId, onOpenAlbum, cancelOnMove = tabletSplit))
                        // A tablet: a move up on the cover brings the queue
                        // (or the lyrics) in, a move down puts it away.
                        .then(if (tabletSplit) paneDrag else Modifier)
                        .then(
                            if (backdropClip != null) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    haptics.play(Haptic.Tap)
                                    bare = true
                                }
                            } else if (videoCanStandDown) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    haptics.play(Haptic.Tap)
                                    videoAway = !videoAway
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    // Only a music video is drawn here: the cover is behind.
                    if (!clipShown && videoMode) {
                        YtArtwork(
                            song = song,
                            isPlaying = isPlaying,
                            art = art,
                            canvas = canvas,
                            canvasRendered = canvasRendered,
                            onCanvasRenderedChange = onCanvasRenderedChange,
                            videoMode = videoMode,
                            videoRendered = videoRendered,
                            onVideoRenderedChange = onVideoRenderedChange,
                            onVideoFullscreen = onVideoFullscreen,
                            lastCoverHidden = lastCoverHidden,
                            offset = artOffset,
                        )
                    }
                    YtChipTuner(Modifier.align(Alignment.Center))
                }
                // The song's name, and the controls under it: pulled up on a
                // tablet, to bring the queue up beside them.
                Column(if (tabletSplit) paneDrag else Modifier) {
                YtCredits(
                    song = creditsSong,
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                    scale = creditsScale,
                    modifier = Modifier
                        .padding(horizontal = YT_GUTTER)
                        // Made bigger for the corner, the words must still end
                        // where this side does, not under the lyrics.
                        .fillMaxWidth(1f / cornerBoost)
                        .onGloballyPositioned {
                            creditsBox[0] = it
                            measureCredits()
                        }
                        // The words are the one thing of the player that stays
                        // over a clip, small, in the corner: the same words
                        // moved and made smaller, not a copy of them coming in
                        // as the rest goes.
                        .graphicsLayer {
                            val t = if (tabletSplit) bareT.value else 0f
                            if (t <= 0f) return@graphicsLayer
                            val words = creditsBox[0]?.takeIf { it.isAttached } ?: return@graphicsLayer
                            val whole = playerBox[0]?.takeIf { it.isAttached } ?: return@graphicsLayer
                            val at = whole.localPositionOf(words, Offset.Zero)
                            val toLeft = sideInset.toPx() + YT_CORNER_MARGIN.toPx()
                            val toBottom = whole.size.height - navBottom.toPx() - YT_CORNER_MARGIN.toPx()
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f)
                            translationX = (toLeft - at.x) * t
                            translationY = (toBottom - (at.y + words.size.height)) * t
                            val scale = 1f + (cornerBoost - 1f) * t
                            scaleX = scale
                            scaleY = scale
                        },
                    cover = clipShown && canvasRendered && !videoMode,
                    flies = true,
                )
                // Under the bigger words, more room before the chips: up to
                // YT_CREDITS_CHIPS_GAP_EXTRA more, by the same ramp, to be as
                // far from the chips as the chips are from the scrubber.
                Spacer(Modifier.height(10.dp + YT_CREDITS_CHIPS_GAP_EXTRA * creditsRamp))
                Column(
                    Modifier.graphicsLayer {
                        alpha = 1f - chromeGone()
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                ) {
                Column(Modifier.foldAway(awayNow)) {
                YtOptionChips(
                    canLike = canLike,
                    liked = liked,
                    disliked = disliked,
                    likeCount = countLabel(counts?.likes),
                    commentCount = countLabel(counts?.comments),
                    lyricsAvailable = chipFacts.lyrics && !comments,
                    pending = chipFacts.pending,
                    lyricsPending = chipFacts.lyricsPending,
                    autoplayEnabled = autoplayEnabled,
                    controlsLocked = controlsLocked,
                    quickActions = quickActions,
                    onToggleLike = onToggleLike,
                    onOpenLyrics = { if (lyricsOpen) onCloseLyrics() else onOpenLyrics() },
                    onLyricsSources = onLyricsSources,
                    onOpenComments = onOpenComments,
                    onToggleAutoplay = onToggleAutoplay,
                    onListenTogether = onListenTogether,
                    onOpenListenTogetherMembers = onOpenListenTogetherMembers,
                    episode = song.isEpisode,
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.padding(horizontal = YT_GUTTER)) { scrubber() }
                }
                Box(Modifier.foldAway { if (canvasControls) 0f else away.value }) {
                YtTransport(
                    compact = { 0f },
                    accent = accent,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    hasNext = hasNext,
                    repeatMode = repeatMode,
                    shuffleEnabled = shuffleEnabled,
                    controlsLocked = controlsLocked,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    modifier = Modifier.padding(horizontal = YT_GUTTER - 12.dp),
                    artworkUrl = song.thumbnailUrl,
                )
                }
                if (tabletSplit) {
                    // The handle and the name of what is playing from, as the
                    // closed queue has them upright: the hint that the queue
                    // is pulled up from here, and a tap on it does the same.
                    YtSheetHeader(
                        accent = accent,
                        onCard = false,
                        title = queueTitle(song),
                        lyrics = false,
                        autoplayEnabled = autoplayEnabled,
                        open = { 0f },
                        onToggleAutoplay = {},
                        onCloseLyrics = {},
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = 1f - paneNow()
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                haptics.play(Haptic.Expand)
                                paneOpen = true
                            },
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                }
                }
                }
            }
            }
            // ---- Right: the queue, or the lyrics ----
            // Off to the right and faded with the controls stood down. On a
            // tablet it is away below until it is pulled up, and over a clip
            // the lyrics are all of it that stays: at the bottom right.
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .ytLandscapeSplit(true, share, paneNow, awayNow, lyricsCorner)
                    .graphicsLayer {
                        val corner = lyricsCorner()
                        alpha = (1f - away.value) * (1f - chromeGone() * (1f - corner))
                        // Offscreen while the lyrics stand alone in the corner,
                        // for the soft fade at their top below.
                        compositingStrategy =
                            if (corner > 0f) CompositingStrategy.Offscreen else CompositingStrategy.ModulateAlpha
                        if (tabletSplit) translationY = (1f - paneNow()) * size.height
                    }
                    .drawWithContent {
                        drawContent()
                        // The lyrics have no card to stop at: their top lines
                        // melt away, with no edge to cut them off.
                        val corner = lyricsCorner()
                        if (corner > 0f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 1f - corner),
                                    YT_LYRICS_CORNER_FADE to Color.Black,
                                    1f to Color.Black,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
            ) {
                // The queue's dark frost, which goes as the lyrics stand alone
                // over a clip: a soft blur and a vignette come in for it.
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = 1f - lyricsCorner()
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        },
                ) { YtPaneSurface(haze, accent) }
                if (tabletSplit) {
                    YtLyricsCornerBackdrop(
                        haze = haze,
                        corner = lyricsCorner,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                YtDarkSurfaceInk(accent) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .ytTopRoom(topInset, lyricsCorner),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            // Folded away over a clip, with the lyrics alone left.
                            .foldAway(lyricsCorner)
                            // Pulled down, the pane goes away again.
                            .then(if (tabletSplit) paneDrag else Modifier)
                            .padding(start = PLAYER_GUTTER, end = PLAYER_GUTTER - 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Crossfade(
                            targetState = if (lyricsOpen) stringResource(Res.string.open_lyrics) else queueTitle(song),
                            animationSpec = tween(220),
                            modifier = Modifier.weight(1f),
                            label = "ytPaneTitle",
                        ) { heading ->
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = PlayerInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Crossfade(targetState = lyricsOpen, animationSpec = tween(220), label = "ytPaneButton") { lyrics ->
                            if (lyrics) {
                                YtIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = stringResource(Res.string.close_lyrics),
                                    onClick = onCloseLyrics,
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    YtIconButton(
                                        icon = BitChordIcons.Infinity,
                                        contentDescription = stringResource(
                                            if (autoplayEnabled) Res.string.autoplay_on else Res.string.autoplay_off,
                                        ),
                                        onClick = onToggleAutoplay,
                                        tint = PlayerInk.copy(alpha = if (autoplayEnabled) 1f else YT_TOGGLE_OFF_ALPHA),
                                        haptic = if (autoplayEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
                                    )
                                    // The way back to the player, where the queue is up beside it.
                                    if (tabletSplit) {
                                        YtIconButton(
                                            icon = Icons.Rounded.Close,
                                            contentDescription = stringResource(Res.string.queue),
                                            onClick = { paneOpen = false },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = PLAYER_GUTTER),
                    ) {
                        Crossfade(
                            targetState = lyricsOpen,
                            animationSpec = tween(240),
                            label = "ytPanePage",
                        ) { showLyrics ->
                        if (showLyrics) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .ytEndInset(YT_LYRICS_END_MARGIN, lyricsCorner)
                                    .padding(bottom = navBottom + 8.dp),
                            ) {
                                // Over a clip the lyrics stand alone: no toggles
                                // and no source line under them.
                                CompositionLocalProvider(LocalLyricsFootHidden provides lyricsCorner) { lyricsPane() }
                            }
                        } else {
                            val styles = autoplayStyles?.takeUnless { controlsLocked }
                            InlineQueue(
                                queue = queue,
                                currentIndex = queueIndex,
                                autoplayEnabled = autoplayEnabled,
                                controlsLocked = controlsLocked,
                                onJumpTo = onJumpTo,
                                onRemove = onRemoveFromQueue,
                                onMove = onMoveInQueue,
                                onClear = onClearQueue,
                                onDragActiveChange = onQueueDragActiveChange,
                                modifier = Modifier.fillMaxSize(),
                                showTitle = false,
                                autoplayStyleLoading = styles?.loadingId != null,
                                autoplayStyles = if (styles != null) {
                                    { heading ->
                                        LaunchedEffect(styles.songId) { styles.onShown() }
                                        YtAutoplayHeadingOrChips(styles, heading)
                                    }
                                } else {
                                    null
                                },
                                bottomInset = navBottom + 16.dp,
                                swipeRows = true,
                                isPlaying = isPlaying,
                                onNearEnd = onLoadMoreQueue,
                            )
                        }
                        }
                    }
                }
                }
            }
        }
        // Only the picture: a tap anywhere brings the player back.
        if (bare) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        haptics.play(Haptic.Tap)
                        bare = false
                    },
            )
        }
    }
    }
}

/**
 * The cover filling the left side of the landscape layout, behind its
 * controls: cropped to fill, faded out over its lower half so the title and
 * the controls stand on the backdrop, and toward the queue's side. A clip
 * that plays in the cover plays here, under the same fades.
 */
@Composable
private fun YtSideCover(
    art: PlayerArtwork,
    canvas: CanvasArtwork?,
    canvasRendered: Boolean,
    isPlaying: Boolean,
    onCanvasRenderedChange: (Boolean) -> Unit,
    lastCoverHidden: () -> Boolean,
    offset: () -> Float,
    /**
     * How much the cover stands in the middle of the window, 0 to 1: its
     * side toward the window's edge then fades out as the other does, where
     * it was the edge of the screen itself.
     */
    middle: () -> Float = { 0f },
) {
    // Held on its frame while the player travels to or from the mini player.
    val dock = LocalPlayerDock.current
    val clipHeld by remember(dock) { derivedStateOf { dock?.fullyOpenOrNull() == false } }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black,
                        0.38f to Color.Black,
                        0.92f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.78f to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
                val soft = middle()
                if (soft > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 1f - soft),
                            0.22f to Color.Black,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    ) {
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = offset() }) {
            AsyncImage(
                model = art.request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = art::onState,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent { if (art.loaded || !canvasRendered) drawContent() },
            )
            OutgoingArtwork(art, Modifier.fillMaxSize(), lastCoverHidden = lastCoverHidden)
            canvas?.let { clip ->
                CanvasArtworkPlayer(
                    canvas = clip,
                    isPlaying = isPlaying,
                    pausedForTransition = clipHeld,
                    onRenderedChanged = onCanvasRenderedChange,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // Under the top bar's buttons.
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent))),
        )
    }
}

/**
 * The blur and the wash behind the landscape layout's title and controls,
 * coming in over the middle of the left side and whole at its foot. Only
 * the wash where blur is reduced.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
private fun YtControlsBackdrop(
    haze: HazeState,
    /**
     * Where the song's name starts, from the top of this side, in pixels; a
     * negative number while that is not known yet. The blur and the wash come
     * in from just above it, not from the middle of the side: well above the
     * name they were a band of blur over the cover for nothing to read.
     */
    top: () -> Float = { -1f },
    modifier: Modifier = Modifier,
    /**
     * How much this side has the backdrop either side of it, 0 to 1 (the
     * cover and the controls in the middle of the window): the wash is then
     * soft at its two sides, with no edge to see.
     */
    sides: () -> Float = { 0f },
) {
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val light = LocalPlayerInkDark.current
    val wash = if (light) Color.White else Color.Black
    val density = LocalDensity.current
    // From the name's top (less a lead for the soft start) to a little below it.
    val named = top()
    val fromY = if (named >= 0f) named - with(density) { YT_BLUR_LEAD.toPx() } else -1f
    val toY = if (named >= 0f) named + with(density) { YT_BLUR_FULL_BELOW.toPx() } else -1f
    val mask = remember(fromY, toY) {
        if (fromY < 0f) {
            Brush.verticalGradient(0f to Color.Transparent, 0.32f to Color.Transparent, 0.62f to Color.Black)
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(0f to Color.Transparent, 1f to Color.Black),
                startY = fromY,
                endY = toY,
            )
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val soft = sides()
                if (soft > 0f) {
                    val edge = YT_BACKDROP_SIDE_FADE.toPx() / size.width
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 1f - soft),
                            edge to Color.Black,
                            1f - edge to Color.Black,
                            1f to Color.Black.copy(alpha = 1f - soft),
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    ) {
        if (!reduceDynamicBlur && renderEffectBlurSupported) {
            Box(
                Modifier
                    .fillMaxSize()
                    .optimizedHazeEffect(
                        state = haze,
                        style = HazeStyle(
                            backgroundColor = Color.Transparent,
                            tints = emptyList(),
                            blurRadius = 24.dp,
                            noiseFactor = 0f,
                            fallbackTint = HazeTint(Color.Transparent),
                        ),
                    ) {
                        inputScale = HazeInputScale.Fixed(0.25f)
                        canDrawArea = { true }
                        this.mask = mask
                    },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val startAt = if (fromY >= 0f) fromY / size.height else 0.3f
                    val midAt = if (fromY >= 0f) toY / size.height else 0.62f
                    val a = startAt.coerceIn(0f, 0.98f)
                    val b = midAt.coerceIn(a + 0.01f, 0.99f)
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            a to Color.Transparent,
                            b to wash.copy(alpha = if (light) 0.34f else 0.38f),
                            1f to wash.copy(alpha = if (light) 0.46f else 0.52f),
                        ),
                    )
                },
        )
    }
}

/**
 * Behind the lyrics at the bottom right, over a clip the controls have stood
 * down from: no card, a soft blur of the picture and a vignette from the
 * corner, both out to nothing before the block's own edges. [corner] is 0 to
 * 1, how far the lyrics stand alone.
 */
@Composable
private fun YtLyricsCornerBackdrop(
    haze: HazeState,
    corner: () -> Float,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val light = LocalPlayerInkDark.current
    val wash = if (light) Color.White else Color.Black
    Box(
        modifier
            .graphicsLayer {
                alpha = corner()
                compositingStrategy = CompositingStrategy.Offscreen
            }
            // The blur and the wash both come in from nothing at the top and at
            // the start of the block, and are whole toward the corner: no edge.
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.12f to Color.Black.copy(alpha = 0.25f),
                        0.4f to Color.Black,
                        1f to Color.Black,
                    ),
                    blendMode = BlendMode.DstIn,
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.12f to Color.Black.copy(alpha = 0.3f),
                        0.4f to Color.Black,
                        1f to Color.Black,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        if (!reduceDynamicBlur && renderEffectBlurSupported) {
            Box(
                Modifier
                    .fillMaxSize()
                    .optimizedHazeEffect(
                        state = haze,
                        style = HazeStyle(
                            backgroundColor = Color.Transparent,
                            tints = emptyList(),
                            blurRadius = 28.dp,
                            noiseFactor = 0f,
                            fallbackTint = HazeTint(Color.Transparent),
                        ),
                    ) {
                        inputScale = HazeInputScale.Fixed(0.25f)
                        canDrawArea = { true }
                    },
            )
        }
        // The vignette: a little darker toward the corner, on top of the blur.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to wash.copy(alpha = if (light) 0.52f else 0.62f),
                            0.55f to wash.copy(alpha = if (light) 0.34f else 0.42f),
                            1f to wash.copy(alpha = if (light) 0.22f else 0.28f),
                            center = Offset(size.width, size.height),
                            radius = kotlin.math.max(size.width, size.height) * 1.15f,
                        ),
                    )
                },
        )
    }
}

/** How far down the lyrics' block their top lines melt away over a clip, as a share of its height. */
private const val YT_LYRICS_CORNER_FADE = 0.16f

/** How much bigger, at most, the song's name, the artist and the small cover are on a wide tablet. */
private const val YT_CREDITS_GROW = 0.5f

/** More room, at the full growth, between the song's words and the chips under them. */
private val YT_CREDITS_CHIPS_GAP_EXTRA = 12.dp

/** The same, with the controls stood down over a clip, the words in the corner. */
private const val YT_CREDITS_GROW_BARE = 0.75f

/** Room kept at the lyrics' right side, over a clip, so that their text is not at the edge of the screen. */
private val YT_LYRICS_END_MARGIN = 20.dp

/** The window width, in dp, where the growth starts: the tablet split's own width. */
private const val YT_CREDITS_GROW_FROM_DP = 840f

/** The window width, in dp, from which the growth is whole. */
private const val YT_CREDITS_GROW_TO_DP = 1290f

/** How far above the song's name the blur behind the landscape controls starts to come in. */
private val YT_BLUR_LEAD = 36.dp

/** How far below the top of the song's name the blur is whole. */
private val YT_BLUR_FULL_BELOW = 20.dp

/** How soft the sides of the controls' backdrop are, with the player in the middle of the window. */
private val YT_BACKDROP_SIDE_FADE = 72.dp

/**
 * The right-hand pane of the landscape layout: the queue's dark frost
 * ([ytDarkFrost]), from the top of the screen to its foot.
 */
@Composable
private fun BoxScope.YtPaneSurface(haze: HazeState, accent: Color) {
    Box(
        Modifier
            .matchParentSize()
            .ytDarkFrost(haze, accent)
            // Only its edge toward the controls has a rim.
            .drawBehind {
                drawRect(
                    color = Color.White.copy(alpha = 0.10f),
                    size = androidx.compose.ui.geometry.Size(0.6.dp.toPx(), size.height),
                )
            },
    )
}

/**
 * The band behind the small header at the top of the full queue: the song's
 * [accent] taken [YT_BAND_DEPTH] of the way to black under the player's
 * light ink, or to white under its dark ink. Solid, for contrast with the
 * header's text over any cover.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
private fun Modifier.ytFrostedBand(haze: HazeState, accent: Color): Modifier = background(
    // Material You: the top of the open queue, a darker tone of its fill.
    if (isMaterialYouPlayer()) {
        val dark = materialYouDark()
        remember(accent, dark) { materialYouQueueHeaderFill(materialYouTabFill(accent, dark)) }
    } else {
        androidx.compose.ui.graphics.lerp(
            accent.copy(alpha = 1f),
            if (LocalPlayerInkDark.current) Color.White else Color.Black,
            YT_BAND_DEPTH,
        )
    },
)

/** How far the band's colour is from the accent: 85% of the way to black. */
private const val YT_BAND_DEPTH = 0.85f

/**
 * The dark wash of the queue, its small header and the landscape pane: near
 * black with a cast of the song's [accent], as YouTube Music's queue is dark
 * whatever the cover. Frosted over the backdrop where blur is on.
 */
private fun ytDarkWash(accent: Color): Color =
    androidx.compose.ui.graphics.lerp(Color(0xFF0B0B0D), accent, 0.20f)

/**
 * The frost of [ytDarkWash] on [this]: the backdrop blurred under the wash,
 * or the wash alone, nearly solid, where blur is reduced.
 */
@Composable
private fun Modifier.ytDarkFrost(haze: HazeState, accent: Color): Modifier {
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val wash = ytDarkWash(accent)
    return if (reduceDynamicBlur || !renderEffectBlurSupported) {
        // Opaque: nothing of the player shows through the queue.
        background(wash)
    } else {
        optimizedHazeEffect(
            state = haze,
            style = HazeStyle(
                backgroundColor = wash,
                tints = listOf(HazeTint(wash.copy(alpha = 0.72f))),
                blurRadius = 28.dp,
                noiseFactor = 0f,
                fallbackTint = HazeTint(wash.copy(alpha = 0.94f)),
            ),
        )
    }
}

/**
 * The wash of the dark card under a chip, and how much of the card is there.
 * A chip's glass or frost samples the player's recording of the cover, which
 * does not hold the card drawn over it, so on the card it came out far
 * brighter than the dimmed ground round it: the wash is laid under it too.
 */
private class YtCardWash(val wash: Color, val shown: () -> Float)

private val LocalYtCardWash = androidx.compose.runtime.staticCompositionLocalOf<YtCardWash?> { null }

/** How much of its wash the card lays over what is behind it: see [ytDarkFrost]. */
private const val YT_CARD_WASH_ALPHA = 0.72f

/**
 * The player's light ink, with its faint cast of [accent], for what stands on
 * [ytDarkWash]: the queue is dark over every cover, so its text is light even
 * where the player's own is dark over a bright one.
 */
@Composable
private fun YtDarkSurfaceInk(
    accent: Color,
    /**
     * How much of the dark card is under it, 0 to 1, where the card fades in
     * rather than being there or not (the queue coming up): the glass of a
     * chip on it is laid on the card's wash by that much. By default all of it
     * with [onCard], none without.
     */
    cardShown: (() -> Float)? = null,
    /**
     * Whether the dark card is under it now. Off (the queue at its half rest,
     * with no card), the player's own ink, light or dark as the cover asks;
     * the change eases from one to the other.
     */
    onCard: Boolean = true,
    content: @Composable () -> Unit,
) {
    val light = remember(accent) { androidx.compose.ui.graphics.lerp(Color.White, accent, 0.10f) }
    // Material You: the queue is on the controls' accent, so its words are
    // colour flipped onto that, and their second lines are the second accent.
    val materialYou = isMaterialYouPlayer()
    val myDark = materialYouDark()
    val myFill = remember(accent, myDark) { materialYouTabFill(accent, myDark) }
    val myInk = if (materialYou) remember(myFill) { tonalInk(myFill) } else null
    val mySub = if (materialYou) materialYouSubtextFor(myFill) else null
    // The playing song's row a lighter tone of the queue: see [materialYouPlayingFill].
    val myPlaying = if (myInk != null) remember(myFill, myInk) { materialYouPlayingFill(myFill, myInk) } else null
    val myPlayingSub = if (myPlaying != null && mySub != null) remember(mySub, myPlaying) { materialYouPlayingSubtext(mySub, myPlaying) } else null
    val ink by androidx.compose.animation.animateColorAsState(
        targetValue = myInk ?: if (onCard) light else PlayerInk,
        animationSpec = tween(260),
        label = "ytSurfaceInk",
    )
    // One shape whether or not the card is under it: [content] is never put
    // somewhere else in the tree. Moved, it was made again, and the queue in
    // it lost its place and flickered as the sheet came up.
    val shownNow by androidx.compose.runtime.rememberUpdatedState(cardShown ?: { if (onCard) 1f else 0f })
    val wash = remember(accent) { YtCardWash(ytDarkWash(accent)) { shownNow() } }
    CompositionLocalProvider(
        LocalYtCardWash provides wash,
        LocalPlayerInk provides ink,
        LocalQueueSubtext provides mySub,
        LocalQueuePlayingFill provides myPlaying,
        LocalQueuePlayingSubtext provides myPlayingSub,
        LocalQueuePlayingInk provides myPlaying?.let { remember(it) { tonalInk(it) } },
        LocalPlayerInkDark provides (myInk?.let { it.luminance() < 0.5f } ?: if (onCard) false else LocalPlayerInkDark.current),
        LocalPlayerInkLift provides (if (onCard) 0f else LocalPlayerInkLift.current),
        LocalPlayerInkVeil provides (if (onCard) 0f else LocalPlayerInkVeil.current),
        LocalPlayerControlsScrim provides (if (onCard) 0f else LocalPlayerControlsScrim.current),
        LocalPlayerControlsVeil provides (if (onCard) 0f else LocalPlayerControlsVeil.current),
        content = content,
    )
}

/**
 * How strong shuffle, repeat and AutoPlay are when off: on, they are whole.
 * Plain ink at this alpha, not [playerInk]: that lifts faded tones toward
 * full over a dimmed backdrop, and lifted, off read almost as on.
 */
private const val YT_TOGGLE_OFF_ALPHA = 0.3f

/** How much smaller the chips get as the controls stand down over a clip. */
private const val YT_CHIPS_SHRINK = 0.25f

/** How strong the artist's name under the title is. */
internal const val YT_ARTIST_ALPHA = 0.5f

/** How far the queue's top band fades out, under the top of the sheet. */
private val YT_BAND_FADE = 40.dp

/**
 * What reads on a surface filled with [ink]: black on the light ink the
 * player has over most covers, white on the dark ink it has over a bright
 * one. Asked of the ink as it is drawn, because the ink changes over most of
 * a second: asked of the verdict, the play glyph was white on an ink that was
 * still nearly white.
 */
private fun inkContrast(ink: Color): Color = if (ink.luminance() > 0.5f) Color.Black else Color.White

/** What the queue is called at the top of its sheet: where the music is playing from. */
@Composable
private fun queueTitle(song: Song): String =
    song.radioName?.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.radio_named, it) }
        ?: song.playbackSource?.takeIf { it.isNotBlank() }
        ?: song.albumName?.takeIf { it.isNotBlank() }
        ?: stringResource(Res.string.up_next)

/**
 * Gives a block's height away as [fraction] goes from 0 to 1, and fades it
 * out ahead of that. Read in layout and draw, so the fold does not recompose.
 */
/**
 * One side of the landscape player: the left one [share] of the width, the
 * right one the rest. With [away] (0 to 1) the left side grows to the whole
 * width while the right one moves off past the right edge. With the [pane]
 * (0 to 1) down the left side stands in the middle of the width, the queue's
 * side away, and slides to the left edge as the pane comes up. With [corner]
 * (0 to 1) the right side is only as tall as its lower part, at the bottom
 * right (the lyrics over a clip the controls have stood down from).
 */
private fun Modifier.ytLandscapeSplit(
    right: Boolean,
    share: Float,
    pane: () -> Float,
    away: () -> Float,
    corner: () -> Float = { 0f },
): Modifier = layout { measurable, constraints ->
    val whole = constraints.maxWidth
    val high = constraints.maxHeight
    val leftWidth = (whole * share).roundToInt()
    val a = away().coerceIn(0f, 1f)
    val grown = (leftWidth + (whole - leftWidth) * a).roundToInt()
    if (right) {
        val c = corner().coerceIn(0f, 1f)
        val height = (high * (1f - YT_LYRICS_CORNER_DROP * c)).roundToInt()
        val placeable = measurable.measure(Constraints.fixed(whole - leftWidth, height))
        layout(whole, high) { placeable.place(grown, high - height) }
    } else {
        val placeable = measurable.measure(Constraints.fixed(grown, high))
        val x = ((whole - grown) / 2f * (1f - pane().coerceIn(0f, 1f))).roundToInt()
        layout(whole, high) { placeable.place(x, 0) }
    }
}

/**
 * Room at the top for the status bar, less and less of it as [corner] (0 to
 * 1) takes the block to the foot of the screen.
 */
private fun Modifier.ytEndInset(inset: Dp, amount: () -> Float): Modifier = layout { measurable, constraints ->
    val room = (inset.toPx() * amount().coerceIn(0f, 1f)).roundToInt()
    val width = (constraints.maxWidth - room).coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
}

private fun Modifier.ytTopRoom(top: Dp, corner: () -> Float): Modifier = layout { measurable, constraints ->
    val room = (top.toPx() * (1f - corner().coerceIn(0f, 1f))).roundToInt()
    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, (constraints.maxHeight - room).coerceAtLeast(0)))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, room) }
}

/**
 * A move up on this block pulls the queue's pane up, and a move down puts it
 * away: [onDelta] is given the pixels moved, down positive, and [onEnd] the
 * speed it was let go at. A move down with the pane away is not taken: it is
 * left for whatever is under (the panel that puts the player away).
 */
@Composable
private fun Modifier.ytPaneDrag(
    pane: () -> Float,
    onStart: () -> Unit,
    onDelta: (Float) -> Unit,
    onEnd: (Float) -> Unit,
): Modifier {
    val start by rememberUpdatedState(onStart)
    val delta by rememberUpdatedState(onDelta)
    val end by rememberUpdatedState(onEnd)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var first = 0f
            val slop = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                if (over < 0f || pane() > 0.001f) {
                    change.consume()
                    first = over
                }
            } ?: return@awaitEachGesture
            start()
            delta(first)
            val finished = verticalDrag(slop.id) { change ->
                tracker.addPosition(change.uptimeMillis, change.position)
                delta(change.positionChange().y)
                change.consume()
            }
            end(if (finished) tracker.calculateVelocity().y else 0f)
        }
    }
}

/** How long the landscape controls take to stand down over a music video, and to come back. */
private const val YT_LANDSCAPE_AWAY_MS = 420

/** The cover and the controls' share of a tablet's width: the queue and the lyrics have the rest. */
private const val YT_SPLIT_SHARE = 0.65f

/** How long the queue takes to come up beside the controls, and to go away. */
private const val YT_PANE_MS = 420

/** How far up the screen the pane's whole travel is: a pull this far up brings it all the way. */
private const val YT_PANE_DRAG_TRAVEL = 0.45f

/** How long the controls take to stand down over a clip on a tablet, and the words to reach the corner. */
private const val YT_BARE_MS = 460

/** How far the words keep from the window's edges in the corner, and how much smaller they are there. */
private val YT_CORNER_MARGIN = 28.dp
private const val YT_CORNER_SHRINK = 0.12f

/** How far the soft shade behind the words in the corner reaches. */
private val YT_CORNER_SHADE = 520.dp

/** How much of the right side's height the lyrics give up, over a clip the controls have stood down from. */
private const val YT_LYRICS_CORNER_DROP = 0.45f

private fun Modifier.foldAway(fraction: () -> Float): Modifier = this
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val height = (placeable.height * (1f - fraction().coerceIn(0f, 1f))).roundToInt()
        layout(placeable.width, height) { placeable.place(0, 0) }
    }
    .graphicsLayer {
        alpha = (1f - fraction() * 2f).coerceIn(0f, 1f)
        // A layer of its own only while folding, for the soft foot to erase
        // into: open, it cut off what is drawn past the block (a lyric's glow).
        compositingStrategy = if (fraction() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    // To the height that is left, not to the block's own, and with a soft
    // foot: a hard clip drew a line across the chips as they went.
    .drawWithContent {
        drawContent()
        val f = fraction().coerceIn(0f, 1f)
        if (f <= 0f) return@drawWithContent
        val left = size.height * (1f - f)
        // Always out to nothing at the edge, so there is never a line there,
        // and as tall as the fold has gone over its first part: whole on the
        // first frame, it dimmed the foot of the chips in one step as the fold
        // began, and lifted in one as it ended.
        val strength = (f / FOLD_FADE_IN).coerceIn(0f, 1f)
        val fade = min(left, FOLD_FADE.toPx() * strength)
        if (fade > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = left - fade,
                    endY = left,
                ),
                topLeft = Offset(0f, left - fade),
                size = androidx.compose.ui.geometry.Size(size.width, fade),
                blendMode = BlendMode.DstIn,
            )
        }
        drawRect(
            color = Color.Black,
            topLeft = Offset(0f, left),
            size = androidx.compose.ui.geometry.Size(size.width, size.height - left),
            blendMode = BlendMode.Clear,
        )
    }

/** The soft foot of a block that [foldAway] is giving away. */
private val FOLD_FADE = 28.dp

/** How far into the fold its soft foot is fully on. */
private const val FOLD_FADE_IN = 0.25f

/** As wide as the room allows at [aspect] (width over height), and in the middle of it. */
private fun Modifier.fitAspect(aspect: Float): Modifier = layout { measurable, constraints ->
    val width = min(constraints.maxWidth.toFloat(), constraints.maxHeight * aspect).roundToInt().coerceAtLeast(0)
    val height = (width / aspect).roundToInt().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place((constraints.maxWidth - width) / 2, (constraints.maxHeight - height) / 2)
    }
}

@Composable
private fun YtIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PlayerInk,
    haptic: Haptic = Haptic.Tap,
    enabled: Boolean = true,
    iconSize: Dp = 24.dp,
    /** A disc in the app's style under the glyph, for a button that stands on the artwork. */
    disc: Boolean = false,
) {
    val haptics = rememberHaptics()
    // On or off (shuffle, repeat, AutoPlay) is how strong the glyph is, and a
    // change of state is a change of glyph for some: both ease, not snap.
    val strength by animateFloatAsState(tint.alpha, tween(200), label = "ytIconStrength")
    Box(
        modifier = modifier
            .size(44.dp)
            .then(if (disc) Modifier.padding(3.dp).ytSurface(CircleShape) else Modifier.clip(CircleShape))
            .ytClick(enabled = enabled) {
                haptics.play(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = icon, animationSpec = tween(180), label = "ytIconGlyph") { glyph ->
            Icon(
                glyph,
                contentDescription = contentDescription,
                tint = tint.copy(alpha = strength),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/** The bar at the top: close, what the music is playing from, the output and the menu. */
@Composable
private fun YtTopBar(
    modifier: Modifier = Modifier,
    caption: String?,
    showRevertCue: Boolean,
    onOpenCaption: () -> Unit,
    onOpenOutput: () -> Unit,
    onOpenMenu: () -> Unit,
    /** How far up, in px, the two buttons stand from their place: see the caller. */
    buttonsLift: androidx.compose.ui.unit.Density.() -> Float = { 0f },
) {
    val cast by PlayerPlatform.host.castState.collectAsStateWithLifecycle()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(YT_TOP_BAR)
            .padding(horizontal = YT_GUTTER - 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // As wide as the two buttons on the other side, so the caption stays
        // in the middle. A swipe down puts the player away.
        Spacer(Modifier.width(88.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Crossfade(targetState = caption, animationSpec = tween(240), label = "ytCaption") { shown ->
                if (shown != null) {
                    PlaybackOriginCaption(
                        text = shown,
                        onClick = onOpenCaption,
                        textAlign = TextAlign.Center,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    )
                }
            }
        }
        val lifted = Modifier.offset { IntOffset(0, -buttonsLift().roundToInt()) }
        YtIconButton(
            icon = if (cast.supported) Icons.Rounded.Cast else Icons.Rounded.Speaker,
            contentDescription = stringResource(Res.string.audio_output),
            onClick = onOpenOutput,
            modifier = lifted,
        )
        // The menu hangs off this button — see [menuAnchor].
        Box(lifted.menuAnchor()) {
            YtIconButton(
                icon = if (showRevertCue) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.MoreVert,
                contentDescription = stringResource(Res.string.more),
                onClick = onOpenMenu,
            )
        }
    }
}

/** What is left between the top of the screen and the buttons once they have gone up. */
private val YT_TOP_BUTTONS_EDGE = 6.dp

/** The cover, the clip that plays over it, or the music video in its place. */
@Composable
private fun YtArtwork(
    song: Song,
    isPlaying: Boolean,
    art: PlayerArtwork,
    canvas: CanvasArtwork?,
    canvasRendered: Boolean,
    onCanvasRenderedChange: (Boolean) -> Unit,
    videoMode: Boolean,
    videoRendered: Boolean,
    onVideoRenderedChange: (Boolean) -> Unit,
    onVideoFullscreen: () -> Unit,
    lastCoverHidden: () -> Boolean,
    offset: () -> Float,
    /** Whether the cover flies to the mini player's and back with the player: see [CoverFlight]. */
    flies: Boolean = false,
    /** How much of the cover shows where it stands, for its picture in flight. */
    flightAlpha: () -> Float = { 1f },
) {
    val dock = LocalPlayerDock.current
    // A song with a music video after one with a cover, or the other way:
    // the two fade into each other.
    Crossfade(targetState = videoMode, animationSpec = tween(320), label = "ytArtwork") { video ->
    if (video) {
        val videoAspect by PlayerPlatform.host.musicVideoAspect.collectAsStateWithLifecycle()
        Box(
            modifier = Modifier
                .fitAspect(videoAspect.coerceIn(1f, 2.4f))
                .graphicsLayer { translationX = offset() }
                .clip(YtArtShape),
        ) {
            // Black with a spinner under the picture until its first frame,
            // and fading away under the picture as that comes in.
            AnimatedVisibility(
                visible = !videoRendered,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(420)),
                modifier = Modifier.fillMaxSize(),
            ) {
                VideoLoadingBackdrop(Modifier.fillMaxSize())
            }
            MusicVideoSurface(
                videoId = song.videoId,
                onRenderedChanged = onVideoRenderedChange,
                modifier = Modifier.fillMaxSize(),
            )
            VideoCornerControls(
                fullscreen = false,
                onToggleFullscreen = onVideoFullscreen,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            )
        }
    } else {
        val flight = dock?.artFlight?.takeIf { flies }
        // In flight the cover is drawn small, and its corner with it: the
        // corner is made that much larger, so on screen it rounds off from
        // its own to the mini player's cover's.
        val shape: () -> Shape = remember(dock, flight) {
            {
                val open = dock?.openFraction() ?: 1f
                val cookie = dock?.miniArtCookie
                if (dock != null && flight != null && flight.flying && cookie != null && open < COOKIE_FLIGHT_UNTIL) {
                    // The mini player's turning cookie, its scallops smoothing out
                    // as it grows, before it rounds off into the player's cover.
                    com.sudhanshu.musicpaglu.ui.components.CookieArtShape(
                        cookie.depth * (1f - open / COOKIE_FLIGHT_UNTIL),
                        cookie.angle,
                    )
                } else if (dock != null && flight != null && flight.flying && open < 1f) {
                    RoundedCornerShape(
                        lerp(dock.miniArtCorner(), YT_ART_CORNER, open) / flight.scale.coerceAtLeast(0.02f),
                    )
                } else {
                    YtArtShape
                }
            }
        }
        // The mini player's own thumbnail until the large copy is in: it is
        // in memory, so a player just opened has a picture to fly at once.
        var thumbLoaded by remember(art) { mutableStateOf(false) }
        LandscapeArtwork(
            artRequest = art.request,
            artLoaded = art.loaded,
            onArtState = art::onState,
            canvas = canvas,
            canvasRendered = canvasRendered && canvas != null,
            isPlaying = isPlaying,
            onCanvasRenderedChange = onCanvasRenderedChange,
            sleeveShape = shape,
            // No shadow in the pill: it goes on the way down, and comes back.
            shadowFraction = { if (flight != null && flight.flying) dock?.openFraction() ?: 1f else 1f },
            outgoingArt = {
                if (flight != null && !art.loaded) {
                    AsyncImage(
                        model = art.url.artworkAt(ROW_ART_PX),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { thumbLoaded = it is coil3.compose.AsyncImagePainter.State.Success },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                OutgoingArtwork(art, Modifier.fillMaxSize(), lastCoverHidden = lastCoverHidden)
            },
            modifier = Modifier
                .fitAspect(1f)
                .dockFlier(
                    dock, flight, YT_ART_CORNER,
                    loaded = art.loaded || thumbLoaded,
                    clips = false,
                    alpha = flightAlpha,
                )
                .graphicsLayer { translationX = offset() },
        )
    }
    }
}

/** The title and the artists, at the start of the line as YouTube Music has them. */
@Composable
private fun YtCredits(
    song: Song,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (browseId: String?, name: String) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * A Canvas has the screen, so the cover is not shown: it stands here,
     * small, before the song's name. It fades in and slides in from the
     * start as the Canvas comes in, and the name moves over for it.
     */
    cover: Boolean = false,
    /** Whether the words fly to the mini player's and back with the player: see `dockCredits`. */
    flies: Boolean = false,
    /**
     * Read each frame: the words are up in the header over the queue (or on
     * their way), so the crawl holds where it is and goes on from there when
     * they come back down. See [MarqueeShare].
     */
    held: (() -> Boolean)? = null,
    /**
     * How much bigger the words and the small cover are made, 1 for as they
     * are: the sizes in them (dp and sp alike) are taken times this, and the
     * row's width is not.
     */
    scale: Float = 1f,
) {
    val queueMarquee = LocalYtQueueFlight.current
    val outerDensity = LocalDensity.current
    val scaledDensity = remember(outerDensity, scale) {
        if (scale == 1f) outerDensity else androidx.compose.ui.unit.Density(outerDensity.density * scale, outerDensity.fontScale)
    }
    // As tall as the small cover whether it is there or not, wherever it may
    // come: the row was the words' height without it and the cover's with
    // it, so the name moved a few pixels as the cover came and went, and the
    // full-bleed cover above (which ends where this row begins) grew or shrank
    // with it, by most of a percent on a wide cover. See [ytCreditsRowMin].
    val coverWanted by PlayerSettings.canvasCoverThumbnail.collectAsStateWithLifecycle()
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = ytCreditsRowMin(coverWanted, song.isEpisode) * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
    CanvasCreditsCover(song = song, visible = cover, onOpenAlbum = onOpenAlbum)
    Crossfade(
        targetState = song.title to song.artist,
        // With the cover's fade and the colours: see [SongChange].
        animationSpec = tween(durationMillis = SONG_CHANGE_MS, easing = SongChangeEasing),
        modifier = Modifier.weight(1f),
        label = "ytCredits",
    ) {
        val titleStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        // The words alone, after the cover beside them: where their copy
        // leaves from for the header above the full queue.
        val queueFlight = LocalYtQueueFlight.current
        // Each line to the mini player's same line and back: see `dockCreditsLine`.
        val artistStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W500)
        Column(
            Modifier
                .then(if (queueFlight != null) Modifier.reportsMainText(queueFlight) else Modifier),
        ) {
            var titleOverflowing by remember { mutableStateOf(false) }
            MarqueeText(
                text = song.title,
                style = titleStyle,
                color = PlayerInk,
                onOverflowChange = { titleOverflowing = it },
                leading = if (song.isExplicit == true) {
                    { ExplicitBadge(PlayerInk) }
                } else {
                    null
                },
                modifier = Modifier
                    .dockCreditsLine(titleStyle, artist = false, flies = flies)
                    .opensPage(song.albumId, onOpenAlbum),
                paused = held,
                share = queueMarquee?.titleMarquee,
            )
            Spacer(Modifier.height(2.dp))
            ArtistCreditsMarquee(
                paused = held,
                share = queueMarquee?.artistMarquee,
                text = song.artist,
                credits = remember(song.artist, song.artists, song.artistId) {
                    artistCredits(song.artist, song.artists, song.artistId)
                },
                modifier = Modifier.dockCreditsLine(artistStyle, artist = true, flies = flies),
                style = artistStyle,
                // Plain ink at this alpha: see [YT_TOGGLE_OFF_ALPHA].
                color = PlayerInk.copy(alpha = YT_ARTIST_ALPHA),
                startDelayMillis = if (titleOverflowing) MARQUEE_ARTIST_STAGGER_MS else 0L,
                onOpenArtist = onOpenArtist,
                trailing = {
                    // The AI badge, after the artist, when one is marked or listed.
                    val aiFlags = com.sudhanshu.musicpaglu.ui.components.rememberAiFlags()
                    com.sudhanshu.musicpaglu.ui.components.AiBadgeAfterName(
                        show = remember(song, aiFlags) { com.sudhanshu.musicpaglu.data.aimusic.AiMusicFilter.isFlagged(song) },
                        color = PlayerInk.copy(alpha = YT_ARTIST_ALPHA),
                        fontSize = artistStyle.fontSize,
                    )
                },
            )
        }
    }
    }
    }
}

/**
 * The cover, small, before the song's name while a Canvas has the player's
 * screen (in either layout): it fades in and slides in from the start, and
 * the name moves over for it. Nothing while "Cover beside the title over a
 * Canvas" is off in Player settings.
 */
@Composable
internal fun CanvasCreditsCover(song: Song, visible: Boolean, onOpenAlbum: (String) -> Unit) {
    val coverWanted by PlayerSettings.canvasCoverThumbnail.collectAsStateWithLifecycle()
    val dock = LocalPlayerDock.current
    // Over a clip this is the cover the player shows: it is the one that
    // travels up into the header above the full queue (see [YtQueueFlier]).
    val queueFlight = LocalYtQueueFlight.current
    val shown = visible && coverWanted && !song.isEpisode
    if (queueFlight != null) SideEffect { queueFlight.creditsArtShown = shown }
    androidx.compose.animation.AnimatedVisibility(
        // Not for a podcast episode: its picture is the episode, and its cover
        // beside the name is only the show's logo over again.
        visible = shown,
        enter = fadeIn(tween(YT_CREDITS_COVER_MS, delayMillis = 60)) +
            expandHorizontally(
                tween(YT_CREDITS_COVER_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                expandFrom = Alignment.Start,
                clip = false,
            ) +
            androidx.compose.animation.slideInHorizontally(
                tween(YT_CREDITS_COVER_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            ) { -it / 2 },
        exit = fadeOut(tween(200)) +
            shrinkHorizontally(
                tween(YT_CREDITS_COVER_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                shrinkTowards = Alignment.Start,
                clip = false,
            ) +
            androidx.compose.animation.slideOutHorizontally(
                tween(YT_CREDITS_COVER_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            ) { -it / 2 },
    ) {
        Row {
            // One song's cover into the next's, where both have a Canvas.
            Crossfade(
                targetState = rememberRemoteArtworkUrl(song),
                animationSpec = tween(300),
                label = "creditsCover",
            ) { art ->
                var pictured by remember(art) { mutableStateOf(false) }
                AsyncImage(
                    model = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = { pictured = it is coil3.compose.AsyncImagePainter.State.Success },
                    modifier = Modifier
                        .then(if (queueFlight != null) Modifier.reportsCreditsArt(queueFlight) else Modifier)
                        .size(YT_CREDITS_COVER)
                        .clip(RoundedCornerShape(YT_CREDITS_COVER_CORNER))
                        // To the mini player's cover and back, as the player
                        // goes down to it and comes up: see [CoverFlight].
                        .dockFlier(
                            dock, dock?.creditsFlight, YT_CREDITS_COVER_CORNER,
                            loaded = pictured,
                            straight = true,
                        )
                        .background(Color.White.copy(alpha = 0.08f))
                        .opensPage(song.albumId, onOpenAlbum),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
    }
}

/** The cover beside the song's name over a Canvas, and how long it takes to come and go. */
private val YT_CREDITS_COVER = 52.dp

/**
 * Whether the small cover stands beside the song's name: with a clip up
 * behind the whole player ([clipBehindUp]), an animated cover playing in the
 * full-bleed cover ([animatedCoverUp]), or a clip expected back ([awaited]).
 * With any of them the player opens and closes as with a Canvas: the small
 * cover flies with the name, and the picture behind fades with the player.
 * Pure.
 */
internal fun ytCreditsCoverShown(clipBehindUp: Boolean, animatedCoverUp: Boolean, awaited: Boolean): Boolean =
    clipBehindUp || animatedCoverUp || awaited

/**
 * The least height of the row with the song's name: the small cover's, where
 * one can stand there (the setting on, not a podcast episode), so the row is
 * one height with it and without it. Pure.
 */
internal fun ytCreditsRowMin(coverWanted: Boolean, episode: Boolean): androidx.compose.ui.unit.Dp =
    if (coverWanted && !episode) YT_CREDITS_COVER else 0.dp

/**
 * [accent], taken toward black until white reads on it: unchanged where it
 * already does. The play button's circle, under its white glyph.
 */
internal fun deepenedForWhite(accent: Color): Color {
    if (accent.luminance() <= PLAY_FILL_MAX_LUMINANCE) return accent
    var lo = 0f
    var hi = 1f
    repeat(12) {
        val mid = (lo + hi) / 2f
        if (androidx.compose.ui.graphics.lerp(accent, Color.Black, mid).luminance() > PLAY_FILL_MAX_LUMINANCE) lo = mid else hi = mid
    }
    return androidx.compose.ui.graphics.lerp(accent, Color.Black, hi)
}

/** The brightest the play button's circle may be, for its white glyph to read on it. */
private const val PLAY_FILL_MAX_LUMINANCE = 0.3f

/** How much of the accent the play button's glass or frost wears: see YtTransport. */
private const val YT_GLASS_PLAY_WASH = 0.82f
internal val YT_CREDITS_COVER_CORNER = 6.dp
private const val YT_CREDITS_COVER_MS = 450

/**
 * The surface of a chip or a round button, in the app's style: liquid glass
 * when the app has glass, the frosted blur of the backdrop when it has frost,
 * and a plain fill when it is solid (or blur is reduced).
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun Modifier.ytSurface(shape: CornerBasedShape): Modifier {
    // Material You: the chips and round buttons are solid, in the song's
    // accent as it is; their glyphs and words are colour flipped onto it
    // (see [ytChipInk]).
    if (isMaterialYouPlayer()) {
        return clip(shape).background(materialYouChipFill())
    }
    val glass = LocalPlayerGlass.current
    val haze = LocalYtHaze.current
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // Nothing laid under them. The dim over a clip is in the picture their
    // glass and frost see already, and this layout draws no scrim behind its
    // controls, so the player's scrim laid under them (as the Apple Music
    // layout does) made them far darker than the picture round them.
    val accent = LocalYtAccent.current.takeIf { it.isSpecified } ?: PlayerInk
    val darkInk = LocalPlayerInkDark.current
    val accentShare by YtChipTuning.accent.flow.collectAsStateWithLifecycle()
    val style = when {
        glass != null -> YtChipTuning.Style.GLASS
        haze != null && !reduceDynamicBlur && renderEffectBlurSupported -> YtChipTuning.Style.FROST
        else -> YtChipTuning.Style.SOLID
    }
    SideEffect { YtChipTuning.style.value = style }
    val opacity by YtChipTuning.opacity.getValue(style).flow.collectAsStateWithLifecycle()
    val lightness by YtChipTuning.lightness.getValue(style).flow.collectAsStateWithLifecycle()
    val fill = YtChipTuning.fill(style, accent, darkInk, opacity, lightness, accentShare)
    // On the queue's dark card, the card's wash under the chip as well.
    val card = LocalYtCardWash.current
    val cardShare = card?.shown?.invoke() ?: 0f
    val cardWash = card?.takeIf { cardShare > 0f }?.wash?.copy(alpha = YT_CARD_WASH_ALPHA * cardShare)
    return when (style) {
        YtChipTuning.Style.GLASS -> glass!!.surface(
            this,
            shape,
            underlay = if (cardWash != null) fill.compositeOver(cardWash) else fill,
            darkGround = !LocalPlayerInkDark.current,
            button = true,
        ).clip(shape)
        // The app's own Frost, as the mini player wears it: the backdrop
        // blurred under a see-through fill of the theme's surface, dark under
        // the player's light ink and light under its dark ink. Before, a thin
        // white frost made the chips bright where the mini player is dark.
        YtChipTuning.Style.FROST -> {
            val light = darkInk
            this
                .clip(shape)
                .optimizedHazeEffect(
                    state = haze!!,
                    style = HazeStyle(
                        backgroundColor = fill.copy(alpha = 1f),
                        tints = listOfNotNull(cardWash?.let { HazeTint(it) }, HazeTint(fill)),
                        blurRadius = 24.dp,
                        noiseFactor = 0f,
                        fallbackTint = HazeTint(fill.copy(alpha = 0.9f)),
                    ),
                )
                .border(0.6.dp, if (light) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f), shape)
        }
        YtChipTuning.Style.SOLID -> clip(shape).background(fill)
    }
}

/**
 * [loading], once it has gone on for [YT_SLOW_LOAD_MS]. Most loads are over
 * in a fraction of a second, and the spinner shown for each of them flickered
 * over the play button; it now shows only for a song that is slow to start.
 */
@Composable
private fun rememberSlowLoading(loading: Boolean): Boolean {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(YT_SLOW_LOAD_MS)
            slow = true
        } else {
            slow = false
        }
    }
    return slow && loading
}

/**
 * Whether the play button shows "playing". Between two songs the player is
 * not playing for a moment, and the button turned to play and back. So a
 * stop the listener did not ask for (with [tappedAt]) is shown only once it
 * has lasted [STEADY_HOLD_MS], and not at all while the next song loads; a
 * tap on the button shows its own change at once.
 */
@Composable
private fun rememberSteadyPlaying(isPlaying: Boolean, isLoading: Boolean, tappedAt: LongArray): Boolean {
    var shown by remember { mutableStateOf(isPlaying) }
    LaunchedEffect(isPlaying, isLoading) {
        when {
            isPlaying -> shown = true
            System.currentTimeMillis() - tappedAt[0] < TAP_WINDOW_MS -> shown = false
            isLoading -> Unit
            else -> {
                delay(STEADY_HOLD_MS)
                shown = false
            }
        }
    }
    return shown
}

/** How soon after a tap on the button a stop is the listener's own. */
private const val TAP_WINDOW_MS = 1_500L

/** How long a stop nobody asked for lasts before the button shows it. */
private const val STEADY_HOLD_MS = 700L

/** How long a load goes on before the play button shows its spinner. */
private const val YT_SLOW_LOAD_MS = 700L

/** The app's Frost surfaces: see [ytSurface]. */

/**
 * Material You's chip fill: the song's accent, solid. On the queue, which is
 * that accent too, a step toward its ink, so a chip still shows its edge.
 */
@Composable
private fun materialYouChipFill(): Color {
    val accent = (LocalYtAccent.current.takeIf { it.isSpecified } ?: PlayerInk).copy(alpha = 1f)
    val onQueue = LocalQueueSubtext.current != null
    val dark = materialYouDark()
    return remember(accent, onQueue, dark) {
        if (onQueue) materialYouChipOnQueue(accent, dark) else materialYouFill(accent, dark)
    }
}

/**
 * The ink of a chip's glyph and word: the player's, or in Material You the
 * colour-flipped ink of the chip's accent fill ([tonalInk]): dark on a bright
 * accent, light on a dark one.
 */
@Composable
private fun ytChipInk(): Color =
    if (isMaterialYouPlayer()) {
        val fill = materialYouChipFill()
        remember(fill) { tonalInk(fill) }
    } else {
        PlayerInk
    }

/** Whether [ytSurface] is a plain fill here: the app is solid, or blur is reduced. */
@Composable
private fun ytSurfaceIsPlain(): Boolean {
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    return LocalPlayerGlass.current == null &&
        (LocalYtHaze.current == null || reduceDynamicBlur || !renderEffectBlurSupported)
}

/**
 * How far a chip is pushed in by [press], 1 at rest. A quick tap is pressed
 * and let go within a frame or two (the row scrolls, so the press is reported
 * late): the push always runs all the way in before it springs back with a
 * small bounce, or a tap showed nothing at all.
 */
@Composable
private fun rememberYtPush(press: MutableInteractionSource, enabled: Boolean = true): State<Float> {
    val push = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(press, enabled) {
        if (!enabled) return@LaunchedEffect
        var down: kotlinx.coroutines.Job? = null
        press.interactions.collect { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.PressInteraction.Press -> {
                    down = launch { push.animateTo(YT_CHIP_PRESSED_SCALE, tween(YT_CHIP_PUSH_MS)) }
                }
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel -> {
                    val inward = down
                    launch {
                        inward?.join()
                        push.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 480f))
                    }
                }
            }
        }
    }
    return push.asState()
}

/** One chip: a glyph and a word. A selected chip is filled with the ink. */
@Composable
private fun YtChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    shape: CornerBasedShape = YtChipShape,
    haptic: Haptic = Haptic.Tap,
    /**
     * Picked, and its songs still on their way: the chip is part-filled, and
     * a light runs round its edge with a tail behind it, until they are in.
     * Both fade in as it starts and out as it ends. With a [progress] the
     * chip is not part-filled: see [ytChipLitWhole].
     */
    loading: Boolean = false,
    /** A long press, where the chip has one: see [YtOptionChips]. */
    onLongClick: (() -> Unit)? = null,
    /** What the long press does, for TalkBack. */
    onLongClickLabel: String? = null,
    /**
     * A download on its way, 0 to 1: the chip fills from its start as the
     * file comes in. Null for none; at the end the fill runs to the end of
     * the chip and fades out.
     */
    progress: Float? = null,
) {
    val haptics = rememberHaptics()
    val progressShown = animateFloatAsState(
        targetValue = if (progress != null) 1f else 0f,
        animationSpec = tween(if (progress != null) 200 else YT_CHIP_PROGRESS_FADE_MS),
        label = "ytChipProgressShown",
    )
    val progressFraction = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(progress) {
        val target = progress?.coerceIn(0f, 1f) ?: 1f
        // A new download starts from where it is, not from the end of the last.
        if (progress != null && progressShown.value == 0f) {
            progressFraction.snapTo(target)
        } else {
            // At an even pace, so the steps the progress is told in are not seen;
            // and never backwards (a retry starts again from where it is).
            if (target < progressFraction.value) {
                progressFraction.snapTo(target)
            } else {
                progressFraction.animateTo(target, tween(250, easing = androidx.compose.animation.core.LinearEasing))
            }
        }
    }
    val ink = ytChipInk()
    val onInk = inkContrast(ink)
    val fill by animateFloatAsState(if (selected && !loading) 1f else 0f, tween(220), label = "ytChipFill")
    // The glyph and the word change colour with the fill, not ahead of it.
    val content by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected && !loading) onInk else ink,
        animationSpec = tween(220),
        label = "ytChipContent",
    )
    // The loading look, faded in and out rather than put on and taken off.
    val loadingShown by animateFloatAsState(
        targetValue = if (loading) 1f else 0f,
        animationSpec = tween(YT_CHIP_LOADING_FADE_MS),
        label = "ytChipLoading",
    )
    // The part-fill of the whole chip, which a download does not have.
    val loadingFill by animateFloatAsState(
        targetValue = if (ytChipLitWhole(loading, progress)) 1f else 0f,
        animationSpec = tween(YT_CHIP_LOADING_FADE_MS),
        label = "ytChipLoadingFill",
    )
    val running by remember { derivedStateOf { loadingShown > 0f } }
    // Where the light is on its way round the edge, 0 to 1. Only while it shows.
    val lap = if (running) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "ytChipLap").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(YT_CHIP_LAP_MS, easing = androidx.compose.animation.core.LinearEasing),
            ),
            label = "ytChipLapPhase",
        )
    } else {
        null
    }
    // Pushed in under the finger, and back out with a small bounce. A quick
    // tap is pressed and let go within a frame or two (the row scrolls, so
    // the press is reported late): the push always runs all the way in before
    // it springs back, or a tap showed nothing at all.
    val press = remember { MutableInteractionSource() }
    val pushed by rememberYtPush(press, enabled)
    val outline = remember { androidx.compose.ui.graphics.Path() }
    val trail = remember { androidx.compose.ui.graphics.Path() }
    val measure = remember { androidx.compose.ui.graphics.PathMeasure() }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pushed
                scaleY = pushed
            }
            .height(36.dp)
            .ytSurface(shape)
            .drawBehind {
                val alpha = maxOf(0.92f * fill, YT_CHIP_LOADING_FILL * loadingFill)
                if (alpha > 0f) drawRect(ink.copy(alpha = alpha))
                // The download's progress, from the start of the chip.
                val shownNow = progressShown.value
                if (shownNow > 0f) {
                    val width = size.width * progressFraction.value
                    val left = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - width else 0f
                    drawRect(
                        color = ink.copy(alpha = YT_CHIP_PROGRESS_FILL * shownNow),
                        topLeft = androidx.compose.ui.geometry.Offset(left, 0f),
                        size = androidx.compose.ui.geometry.Size(width, size.height),
                    )
                }
            }
            .drawWithContent {
                drawContent()
                val phase = lap?.value ?: return@drawWithContent
                if (loadingShown <= 0f) return@drawWithContent
                // The edge, as a path, and a light running round it with its
                // tail fading out behind it.
                val stroke = YT_CHIP_LAP_STROKE.toPx()
                val inset = stroke / 2f
                outline.reset()
                outline.addOutline(
                    shape.createOutline(
                        androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        layoutDirection,
                        this,
                    ),
                )
                outline.translate(androidx.compose.ui.geometry.Offset(inset, inset))
                measure.setPath(outline, true)
                val length = measure.length
                if (length <= 0f) return@drawWithContent
                val tail = length * YT_CHIP_LAP_TAIL
                val head = phase * length
                val pieces = YT_CHIP_LAP_PIECES
                // One pen for every piece of the tail, not one made for each.
                val pen = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
                for (i in 0 until pieces) {
                    val from = head - tail * (i + 1) / pieces
                    val to = head - tail * i / pieces
                    // Brightest at the head, gone at the end of the tail.
                    val strength = (1f - i.toFloat() / pieces).let { it * it }
                    trail.reset()
                    // Round the start of the path, where the lap begins again.
                    if (from < 0f) {
                        measure.getSegment(length + from, length, trail, true)
                        measure.getSegment(0f, to.coerceAtLeast(0f), trail, true)
                    } else {
                        measure.getSegment(from, to, trail, true)
                    }
                    drawPath(
                        path = trail,
                        color = ink.copy(alpha = strength * loadingShown),
                        style = pen,
                    )
                }
            }
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = press,
                        indication = null,
                        enabled = enabled,
                        onLongClickLabel = onLongClickLabel,
                        onLongClick = {
                            haptics.play(Haptic.Expand)
                            onLongClick()
                        },
                    ) {
                        haptics.play(haptic)
                        onClick()
                    }
                } else {
                    Modifier.ytClick(enabled = enabled, interactionSource = press) {
                        haptics.play(haptic)
                        onClick()
                    }
                },
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Crossfade(targetState = icon, animationSpec = tween(200), label = "ytChipIcon") { glyph ->
                Icon(glyph, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(7.dp))
        }
        // A word that changes (a count, Download to Downloaded) fades to the
        // new one, and the chip grows or shrinks to it.
        androidx.compose.animation.AnimatedContent(
            targetState = label,
            transitionSpec = { ytTextSwap() },
            label = "ytChipLabel",
        ) { word ->
            if (word == YT_COUNT_LOADING) {
                YtLoadingSquiggle(content)
            } else {
                Text(
                    text = word,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W600),
                    color = content,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Stands in a chip for a count still being looked for (see [YT_COUNT_LOADING]):
 * a short wave in the chip's ink, running along, as the squiggly progress bar
 * does. As tall as the number's line and about as wide as a short count.
 */
@Composable
private fun YtLoadingSquiggle(
    ink: Color,
    height: androidx.compose.ui.unit.Dp = 18.dp,
    /** A clock shared by many waves (a list's rows), read when drawing; null runs the wave's own. */
    sharedPhase: (() -> Float)? = null,
) {
    val phase: () -> Float = sharedPhase ?: run {
        val own = androidx.compose.animation.core.rememberInfiniteTransition(label = "ytCountWave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                tween(YT_COUNT_WAVE_MS, easing = androidx.compose.animation.core.LinearEasing),
            ),
            label = "ytCountWavePhase",
        )
        val read: () -> Float = { own.value }
        read
    }
    val path = remember { androidx.compose.ui.graphics.Path() }
    androidx.compose.foundation.Canvas(Modifier.size(width = YT_COUNT_WAVE_WIDTH, height = height)) {
        val phase = phase()
        val stroke = 2.dp.toPx()
        val amplitude = 2.5.dp.toPx()
        val wavelength = size.width / 1.5f
        val mid = size.height / 2f
        path.reset()
        val steps = 24
        for (i in 0..steps) {
            val x = stroke / 2f + (size.width - stroke) * i / steps
            val y = mid + squiggleY(x, wavelength, amplitude, phase)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            color = ink,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = stroke,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            ),
        )
    }
}

/**
 * A count still being looked for, anywhere a count is shown (the player's
 * chips, an artist page's badges): the same short moving wave, [height] tall.
 */
@Composable
fun CountLoadingSquiggle(
    ink: Color,
    height: androidx.compose.ui.unit.Dp = 18.dp,
    /** See [YtLoadingSquiggle]: one clock for a whole list of waves. */
    sharedPhase: (() -> Float)? = null,
) = YtLoadingSquiggle(ink, height, sharedPhase)

/**
 * One wave clock for every count still loading on a page (its rows), read
 * only when drawing: a hundred rows waiting cost one animation, not a
 * hundred, and nothing recomposes as it runs. Give it to the rows as
 * [com.sudhanshu.musicpaglu.ui.components.LocalCountWaveClock]. Not running while
 * nothing is [running] (no count on its way), and standing still ([still]:
 * Reduce animation).
 */
@Composable
fun rememberCountWaveClock(still: Boolean, running: Boolean): () -> Float {
    if (still || !running) return STILL_WAVE
    val phase = androidx.compose.animation.core.rememberInfiniteTransition(label = "countWaveClock").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            tween(YT_COUNT_WAVE_MS, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "countWaveClockPhase",
    )
    return remember(phase) { { phase.value } }
}

/** A wave standing still: Reduce animation, or nothing loading. */
private val STILL_WAVE: () -> Float = { 0.25f }

/** What a chip is given for its count while the count is looked for: drawn as [YtLoadingSquiggle], never shown as text. */
internal const val YT_COUNT_LOADING = "\u0000wave"

/** The count's loading wave: how wide, and how long one wave takes to run past. */
private val YT_COUNT_WAVE_WIDTH = 22.dp
private const val YT_COUNT_WAVE_MS = 900

/** A chip's count as shown: the wave while it is looked for, the number otherwise. Pure, for the tests. */
internal fun ytShownCount(count: String?, pending: Boolean): String? = if (pending && count != null) YT_COUNT_LOADING else count

/**
 * Whether a loading chip is lit whole, under the light that runs round its edge. Radio is,
 * while its songs come: there is nothing else to show for the wait. A download is not: it
 * has its [progress], and the only fill in its chip is the part of the file that is in.
 * Lit whole, the chip looked done from the tap, and the fill growing in it could not be read.
 */
internal fun ytChipLitWhole(loading: Boolean, progress: Float?): Boolean = loading && progress == null

/** A loading chip's fill, the light round its edge, and how they come and go. See [YtChip]. */
private const val YT_CHIP_LOADING_FILL = 0.32f
private const val YT_CHIP_LOADING_FADE_MS = 260
private const val YT_CHIP_LAP_MS = 1_100
private const val YT_CHIP_LAP_TAIL = 0.32f
private const val YT_CHIP_LAP_PIECES = 16
private val YT_CHIP_LAP_STROKE = 1.6.dp

/** A download's fill in its chip, and how long it takes to fade once the file is in. */
/** The room the bar is raised by over the transport, so the quality line under it has air above the play button. */
private val YT_QUALITY_ROOM = 7.dp

private const val YT_CHIP_PROGRESS_FILL = 0.32f
private const val YT_CHIP_PROGRESS_FADE_MS = 450

/** How far in a chip goes under the finger. */
private const val YT_CHIP_PRESSED_SCALE = 0.9f

/** How long a chip takes to push in under the finger. */
private const val YT_CHIP_PUSH_MS = 90

/** One word or number giving way to another: the old one out, the new one in, the room following. */
private fun <S> androidx.compose.animation.AnimatedContentTransitionScope<S>.ytTextSwap():
    androidx.compose.animation.ContentTransform =
    (fadeIn(tween(YT_CHIP_MOVE_MS - 100, delayMillis = 100)) togetherWith fadeOut(tween(140)))
        .using(androidx.compose.animation.SizeTransform(clip = false) { _, _ -> tween(YT_CHIP_MOVE_MS, easing = YtChipEasing) })

/**
 * Material's emphasized curve, for the chips and the lyric line's row: easing
 * in as well as out, so a chip that has to move starts gently. The decelerate
 * curve it had set off at full speed.
 */
internal val YtChipEasing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** How a chip comes into the row and leaves it: its room opens, and it fades and grows in place. */
private val YtChipEnter =
    expandHorizontally(tween(YT_CHIP_MOVE_MS, easing = YtChipEasing), expandFrom = Alignment.CenterHorizontally, clip = false) +
        fadeIn(tween(YT_CHIP_MOVE_MS - 60, delayMillis = 60)) +
        scaleIn(tween(YT_CHIP_MOVE_MS, easing = YtChipEasing), initialScale = 0.85f)
private val YtChipExit =
    shrinkHorizontally(tween(YT_CHIP_MOVE_MS, easing = YtChipEasing), shrinkTowards = Alignment.CenterHorizontally, clip = false) +
        fadeOut(tween(YT_CHIP_MOVE_MS / 2)) +
        scaleOut(tween(YT_CHIP_MOVE_MS, easing = YtChipEasing), targetScale = 0.85f)

/**
 * How long a chip takes to come into the row or leave it, the row's chips
 * moving over and the lyric line's row with them: slow, on Material's
 * emphasized curve, so what moves is easy to follow.
 */
internal const val YT_CHIP_MOVE_MS = 520


/**
 * What the chips show of a song: its like and comment counts, whether it has
 * lyrics (the Lyrics chip), and whether its lyric line has a row.
 */
internal data class YtChipFacts(
    val counts: SongInfo?,
    val lyrics: Boolean,
    val lyricRow: Boolean,
    /** The counts are still being looked for: the chips keep their places, dimmed, with what they last showed. */
    val pending: Boolean = false,
    /** The lyrics are still being looked for: the Lyrics chip keeps its place, dimmed. */
    val lyricsPending: Boolean = false,
)

/**
 * The chips' counts, the Lyrics chip and the lyric line's row, changed
 * together. At a skip the last song's stay through the song change itself
 * ([YT_CHIP_FACTS_MIN_WAIT_MS]); if this song's counts have been read and
 * its lyrics searched for by then, they go straight in, in the same move.
 * Otherwise the row goes to its plain chips (the lyric line's row kept as it
 * was) until both are known, and then all of it fills in at once: the counts
 * and the lyrics came in on their own and the row moved two or three times
 * per song. Given up on after [YT_CHIP_FACTS_MAX_WAIT_MS] with what is known;
 * once a song's are up, later news about it (lyrics found late, a like)
 * shows as it comes.
 */
@Composable
private fun rememberYtChipFacts(
    song: Song,
    lyricsAvailable: Boolean,
    lyricsSearched: Boolean,
    lyricRow: Boolean,
    /** The song change has gone (see [SongChange]): the last song's facts are let go then. */
    handedOver: Boolean,
): YtChipFacts {
    val counts = rememberYtCounts(song)
    // Only this song's: for a frame or two after a skip the counts are still
    // the last song's, and read as this one's they let the row go straight
    // to "known", then drop the counts as the asking began.
    val songCounts = counts.value.takeIf { it.forId == song.videoId }
    val now = YtChipFacts(songCounts?.info, lyricsAvailable, lyricRow)
    var shown by remember { mutableStateOf(now) }
    // 0: the song change itself, the last song's facts held; 1: waiting, plain
    // chips; 2: this song's facts are up.
    var phase by remember(song.videoId) { mutableIntStateOf(if (shown == now) 2 else 0) }
    val searched by rememberUpdatedState(lyricsSearched)
    val goneOver by rememberUpdatedState(handedOver)
    LaunchedEffect(song.videoId) {
        if (phase == 2) return@LaunchedEffect
        // Through the song change itself, in its one move; and never before a
        // moment has passed, so the last song's lyrics state is not read as this one's.
        delay(YT_CHIP_FACTS_MIN_WAIT_MS)
        withTimeoutOrNull(SONG_CHANGE_HOLD_MS) { snapshotFlow { goneOver }.first { it } }
        if (counts.value.let { it.done && it.forId == song.videoId } && searched) {
            phase = 2
            return@LaunchedEffect
        }
        phase = 1
        withTimeoutOrNull(YT_CHIP_FACTS_MAX_WAIT_MS - YT_CHIP_FACTS_MIN_WAIT_MS) {
            snapshotFlow { counts.value.let { it.done && it.forId == song.videoId } && searched }.first { it }
        }
        phase = 2
    }
    val facts = ytChipFactsAt(phase, now, shown, lyricsSearched)
    if (phase == 2) SideEffect { shown = facts.copy(pending = false, lyricsPending = false) }
    return facts
}

/**
 * What the chips show at [phase] of a song change (see [rememberYtChipFacts]):
 * the last song's through the change itself; while looking, the same, marked
 * pending, so they stay and dim; once known, this song's. The Lyrics chip and
 * the lyric line's row are this song's only once its lyrics have been looked
 * for ([searched]): until then, at any phase, they stay as they were, dimmed.
 * The lookup is restarted a moment after a skip, and the row read "no
 * lyrics" in between and let the chip go between two songs that both had
 * them. Pure, for the tests.
 */
internal fun ytChipFactsAt(phase: Int, now: YtChipFacts, shown: YtChipFacts, searched: Boolean): YtChipFacts = when (phase) {
    2 -> if (searched) now else now.copy(lyrics = shown.lyrics, lyricRow = shown.lyricRow, lyricsPending = true)
    1 -> ytPendingFacts(shown)
    else -> shown
}

/** The chips while the next song's facts are looked for: as they were, marked pending. Pure, for the tests. */
internal fun ytPendingFacts(shown: YtChipFacts): YtChipFacts = shown.copy(pending = true, lyricsPending = true)

/** How long a chip takes to dim while its song's facts are looked for, and to light again. */
internal const val YT_CHIP_DIM_MS = 550

/** How far a chip dims while its song's facts are looked for. */
internal const val YT_CHIP_PENDING_ALPHA = 0.38f

/** Material's emphasized curve, for the chips dimming and lighting again. */
internal val YtChipEmphasized = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** The shortest and the longest a skip holds the chips for the next song's facts. */
internal const val YT_CHIP_FACTS_MIN_WAIT_MS = 200L
internal const val YT_CHIP_FACTS_MAX_WAIT_MS = 5_000L

/** A song's counts, and whether the asking is over (an answer or none). */
private class YtCounts(val info: SongInfo?, val done: Boolean, val forId: String)

/**
 * The like and comment counts of [song]. Counts already read this session are
 * there at once; others are asked for a moment after the song settles.
 */
@Composable
private fun rememberYtCounts(song: Song): androidx.compose.runtime.State<YtCounts> {
    // The YouTube Music song this one is known by there: its own, or for a
    // file the one it is matched to. Asked again as a match is made, changed
    // or let go (a song fix), so its counts come in or go then, not at the
    // next play.
    val links by com.sudhanshu.musicpaglu.data.YouTubeTwin.changes.collectAsStateWithLifecycle()
    val twin = remember(song, links) { com.sudhanshu.musicpaglu.data.YouTubeTwin.idOf(song) }
    // Its music video, where the song's own upload has no count of one kind
    // or the other: asked again when one is found or picked for it.
    val videoPictures by com.sudhanshu.musicpaglu.data.VideoCanvases.pictures.collectAsStateWithLifecycle()
    val canvasFixes by com.sudhanshu.musicpaglu.data.CanvasAudioFixes.state.collectAsStateWithLifecycle()
    val musicVideo = remember(song, twin, videoPictures, canvasFixes) { SongInfoRepository.musicVideoIdFor(song) }
    return produceState(
        initialValue = SongInfoRepository.knownCounts(song).let { YtCounts(it, done = it != null, forId = song.videoId) },
        song.videoId,
        twin,
        musicVideo,
    ) {
        SongInfoRepository.knownCounts(song)?.let {
            value = YtCounts(it, done = true, forId = song.videoId)
            return@produceState
        }
        // Asked again for the same song (a music video found for it late):
        // what it shows stays while the rest is read.
        val holding = value.takeIf { it.forId == song.videoId && it.info != null }?.info
        if (holding == null) {
            value = YtCounts(null, done = false, forId = song.videoId)
            delay(YT_COUNTS_DELAY_MS)
        }
        val read = runCatching { SongInfoRepository.counts(song) }.getOrNull()
        value = YtCounts(read ?: holding, done = true, forId = song.videoId)
    }
}

private class YtRatingAnchors {
    var boxPos: Offset = Offset.Unspecified
    var likeCenter: Offset = Offset.Unspecified
    var dislikeCenter: Offset = Offset.Unspecified

    fun relative(target: Offset): Offset =
        if (boxPos != Offset.Unspecified && target != Offset.Unspecified) target - boxPos else Offset.Unspecified
}

/**
 * Like and dislike in one chip, as YouTube Music has them: the thumbs-up with
 * the number of likes, a line, and the thumbs-down. YouTube does not give
 * the number of dislikes, so the thumbs-down has no number.
 *
 * The pill surface clips to [YtChipShape], so the confetti and impact bursts
 * are drawn on the outer unclipped [Box] anchored to each thumb's center.
 */
@Composable
private fun YtRatingChip(
    liked: Boolean,
    disliked: Boolean,
    likeCount: String?,
    onToggleLike: () -> Unit,
    onToggleDislike: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val ink = ytChipInk()
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val heartAnimation = rememberLikeAnimation()
    val likeAnimation = rememberThumbUpAnimation()
    val dislikeAnimation = rememberThumbDownAnimation()
    val anchors = remember { YtRatingAnchors() }
    val thumbSize = 18.dp
    // Pushed in by a tap on either half, as one.
    val likePress = remember { MutableInteractionSource() }
    val dislikePress = remember { MutableInteractionSource() }
    val likePushed by rememberYtPush(likePress)
    val dislikePushed by rememberYtPush(dislikePress)
    Box(
        modifier = modifier
            .onGloballyPositioned { anchors.boxPos = it.positionInRoot() }
            .thumbUpConfettiOverlay(
                animation = likeAnimation,
                origin = { anchors.relative(anchors.likeCenter) },
                iconSize = thumbSize,
            )
            .thumbDownImpactOverlay(
                animation = dislikeAnimation,
                origin = { anchors.relative(anchors.dislikeCenter) },
                iconSize = thumbSize,
                tint = ink,
            ),
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    val pushed = minOf(likePushed, dislikePushed)
                    scaleX = pushed
                    scaleY = pushed
                }
                .height(36.dp)
                .ytSurface(YtChipShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .ytClick(interactionSource = likePress) {
                        haptics.play(if (liked) Haptic.ToggleOff else Haptic.ToggleOn)
                        dislikeAnimation.cancel()
                        heartAnimation.onToggle(wasLiked = liked)
                        onToggleLike()
                    }
                    .padding(start = 13.dp, end = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LikeHeart(
                    liked = liked,
                    animation = heartAnimation,
                    tint = ink,
                    size = thumbSize,
                    contentDescription = stringResource(if (liked) Res.string.remove_from_liked else Res.string.like),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val p = coords.positionInRoot()
                        anchors.likeCenter = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                    },
                )
                // The number comes a moment after the song, and changes with it.
                androidx.compose.animation.AnimatedContent(
                    targetState = likeCount,
                    transitionSpec = { ytTextSwap() },
                    label = "ytLikeCount",
                ) { count ->
                    if (count != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(7.dp))
                            if (count == YT_COUNT_LOADING) {
                                YtLoadingSquiggle(ink)
                            } else {
                                Text(
                                    text = count,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W600),
                                    color = ink,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            if (onToggleDislike != null) {
                Box(Modifier.width(1.dp).height(18.dp).background(ink.copy(alpha = 0.25f)))
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .ytClick(interactionSource = dislikePress) {
                            haptics.play(if (disliked) Haptic.ToggleOff else Haptic.ToggleOn)
                            likeAnimation.cancel()
                            dislikeAnimation.onToggle(wasActive = disliked, reduceAnimation = reduceAnimation)
                            onToggleDislike()
                        }
                        .padding(start = 11.dp, end = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ThumbDownIcon(
                        disliked = disliked,
                        animation = dislikeAnimation,
                        tint = ink,
                        size = thumbSize,
                        drawBurst = false,
                        contentDescription = stringResource(Res.string.dislike),
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val p = coords.positionInRoot()
                            anchors.dislikeCenter = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                        },
                    )
                }
            }
        }
    }
}

/**
 * The row of options under the title, in YouTube Music's order but for
 * download: like and dislike, lyrics, comments, save, share and radio, then
 * Dial's own Listen together, and download at the end of the row. It scrolls
 * sideways, edge to edge.
 */
@Composable
private fun YtOptionChips(
    canLike: Boolean,
    liked: Boolean,
    disliked: Boolean,
    likeCount: String?,
    commentCount: String?,
    lyricsAvailable: Boolean,
    /**
     * The next song's lyrics and counts are still being looked for (see
     * [rememberYtChipFacts]): the Lyrics and comments chips stay where they
     * are, dimmed, rather than leaving and coming back.
     */
    pending: Boolean = false,
    /** The same for the Lyrics chip alone. */
    lyricsPending: Boolean = pending,
    autoplayEnabled: Boolean,
    controlsLocked: Boolean,
    quickActions: PlayerQuickActions?,
    onToggleLike: () -> Unit,
    onOpenLyrics: () -> Unit,
    onLyricsSources: (() -> Unit)?,
    onOpenComments: (() -> Unit)?,
    onToggleAutoplay: () -> Unit,
    onListenTogether: () -> Unit,
    onOpenListenTogetherMembers: () -> Unit,
    /** A podcast episode: the Video switch takes Radio's place. */
    episode: Boolean = false,
) {
    val showParty by PlayerSettings.showListenTogetherButton.collectAsStateWithLifecycle()
    val party by PlayerPlatform.host.party.collectAsStateWithLifecycle()
    // Each chip carries the gap after it, so a chip that comes and goes takes
    // its gap with it, and the chips after it slide rather than jump.
    val gap = Modifier.padding(end = 8.dp)
    // Dimmed while the next song's are looked for, and lit again once they
    // are in, slowly: see [YT_CHIP_DIM_MS].
    val lookup by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pending) YT_CHIP_PENDING_ALPHA else 1f,
        animationSpec = tween(YT_CHIP_DIM_MS, easing = YtChipEmphasized),
        label = "ytChipLookup",
    )
    val dimmed = Modifier.graphicsLayer { alpha = lookup }
    val lyricsLookup by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (lyricsPending) YT_CHIP_PENDING_ALPHA else 1f,
        animationSpec = tween(YT_CHIP_DIM_MS, easing = YtChipEmphasized),
        label = "ytLyricsLookup",
    )
    val lyricsDimmed = Modifier.graphicsLayer { alpha = lyricsLookup }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = YT_GUTTER, end = YT_GUTTER - 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Every chip that one song has and the next has not comes and goes
        // the same way: see [YtChipEnter].
        AnimatedVisibility(visible = canLike, enter = YtChipEnter, exit = YtChipExit) {
            YtRatingChip(
                modifier = gap.then(dimmed),
                liked = liked,
                disliked = disliked,
                likeCount = ytShownCount(likeCount, pending),
                onToggleLike = onToggleLike,
                onToggleDislike = quickActions?.onToggleDislike,
            )
        }
        AnimatedVisibility(
            visible = lyricsAvailable,
            // Not clipped while it opens: a clip drew a hard edge across the
            // chip. It fades and grows in place as its room opens.
            enter = YtChipEnter,
            exit = YtChipExit,
        ) {
            YtChip(
                label = stringResource(Res.string.open_lyrics),
                icon = Icons.Rounded.FormatQuote,
                onClick = onOpenLyrics,
                onLongClick = onLyricsSources,
                haptic = Haptic.Expand,
                modifier = gap.then(lyricsDimmed),
            )
        }
        // Only for a song whose upload takes comments and has some: the count
        // is what says so, and it comes a moment after the song.
        // While the next song's count is looked for, the chip stays, with the
        // count it had.
        val lastCount = remember { arrayOf<String?>(null) }
        if (commentCount != null) lastCount[0] = commentCount
        val commentsShown = onOpenComments != null && (commentCount != null || (pending && lastCount[0] != null))
        AnimatedVisibility(
            visible = commentsShown,
            enter = YtChipEnter,
            exit = YtChipExit,
        ) {
            YtChip(
                // Kept while the chip leaves, so it does not change as it goes.
                label = ytShownCount(commentCount ?: lastCount[0].orEmpty(), pending).orEmpty(),
                icon = BitChordIcons.Comments,
                onClick = { onOpenComments?.invoke() },
                haptic = Haptic.Expand,
                modifier = gap.then(dimmed),
            )
        }
        AnimatedVisibility(visible = quickActions?.onSave != null, enter = YtChipEnter, exit = YtChipExit) {
            YtChip(
                label = stringResource(Res.string.save_to_playlist),
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                onClick = { quickActions?.onSave?.invoke() },
                // The playlist window grows out of this chip — see [menuAnchor].
                modifier = gap.menuAnchor(),
            )
        }
        AnimatedVisibility(visible = quickActions?.onShare != null, enter = YtChipEnter, exit = YtChipExit) {
            YtChip(
                label = stringResource(Res.string.share),
                icon = Icons.Rounded.Share,
                onClick = { quickActions?.onShare?.invoke() },
                modifier = gap,
            )
        }
        // An episode has no radio to start; its video, or the sound alone, in its place.
        AnimatedVisibility(visible = episode, enter = YtChipEnter, exit = YtChipExit) {
            val videoOn by com.sudhanshu.musicpaglu.data.EpisodeVideo.on.collectAsStateWithLifecycle()
            YtChip(
                label = stringResource(Res.string.episode_video),
                icon = if (videoOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                selected = videoOn,
                onClick = { com.sudhanshu.musicpaglu.data.EpisodeVideo.set(!videoOn) },
                modifier = gap,
            )
        }
        AnimatedVisibility(visible = !episode && quickActions?.onStartRadio != null, enter = YtChipEnter, exit = YtChipExit) {
            YtChip(
                label = stringResource(Res.string.start_radio),
                icon = Icons.Rounded.Radio,
                onClick = { quickActions?.onStartRadio?.invoke() },
                loading = quickActions?.radioLoading == true,
                enabled = !controlsLocked,
                modifier = gap,
            )
        }
        // No AutoPlay chip: AutoPlay is the button in the queue's heading.
        AnimatedVisibility(visible = showParty, enter = YtChipEnter, exit = YtChipExit) {
            YtChip(
                label = stringResource(Res.string.listen_together),
                icon = Icons.Rounded.Group,
                selected = party.inParty,
                // In a party, who is in it is worth a look before its settings.
                onClick = if (party.inParty) onOpenListenTogetherMembers else onListenTogether,
                modifier = gap,
            )
        }
        // Download is the last chip of the row, after Radio and Dial's own.
        AnimatedVisibility(visible = quickActions?.onDownload != null, enter = YtChipEnter, exit = YtChipExit) {
            val downloaded = quickActions?.downloaded == true
            YtChip(
                label = stringResource(if (downloaded) Res.string.downloaded else Res.string.download),
                icon = if (downloaded) Icons.Rounded.DownloadDone else BitChordIcons.Download,
                onClick = { quickActions?.onDownload?.invoke() },
                progress = quickActions?.downloadProgress,
                // The light round the edge while it is under way, as Radio
                // has while its songs come: the tap shows at once, before
                // the file has a length to fill by. Only the light: the chip
                // is filled by the download's progress and nothing else.
                loading = quickActions?.downloadProgress != null,
                // Held: the file manager, where the download is saved; or,
                // not downloaded yet, the choice of where to download it from.
                onLongClick = quickActions?.onRevealDownload,
                onLongClickLabel = quickActions?.downloadLongPressLabel,
                modifier = gap,
            )
        }
    }
}

/**
 * The cover at the top of the screen, edge to edge, down to [foot] pixels:
 * the layout's "Full-screen cover art". Its foot fades into the backdrop,
 * and the title stands on that fade. A clip that plays in the cover plays
 * here, with the same fade.
 */
@Composable
private fun YtBanner(
    art: PlayerArtwork,
    canvas: CanvasArtwork?,
    canvasRendered: Boolean,
    isPlaying: Boolean,
    onCanvasRenderedChange: (Boolean) -> Unit,
    lastCoverHidden: () -> Boolean,
    /** See [OutgoingArtwork]: the new song's whole-screen clip on its way, and up over the cover. */
    holdForClip: () -> Boolean = { false },
    clipOver: () -> Boolean = { false },
    foot: androidx.compose.ui.unit.Density.() -> Float,
    /** Where the still cover is sized to end, in pixels: [foot] with the controls up (see [ytBannerRestFoot]). */
    coverFoot: androidx.compose.ui.unit.Density.() -> Float = foot,
    /** Whether the cover flies to the mini player's and back with the player: see [YtBannerFlier]. */
    flies: Boolean = false,
    /** How much the status bar is there, 0 to 1, eased as "Hide status bar" takes it away and back: the top shade goes with it. */
    statusBarShown: () -> Float = { 1f },
    /** Whether a sheet (the lyrics, or the queue at the top) is over the whole banner now. */
    covered: () -> Boolean = { false },
) {
    // How much of the still cover the clip hides, 0 to 1 (see
    // CanvasArtworkPlayer's onCoverChanged): the still goes as the clip comes.
    // Left under it, the still showed through the clip's faded foot (a second
    // title under the clip's own) and through the clip as it faded in.
    val clipCover = remember { mutableFloatStateOf(0f) }
    val dock = LocalPlayerDock.current
    // The clip holds its frame under a sheet that covers it, and while the
    // player travels to or from the mini player, as the other players' do.
    val currentCovered by rememberUpdatedState(covered)
    val clipHeld by remember(dock) {
        derivedStateOf { currentCovered() || dock?.fullyOpenOrNull() == false }
    }
    Box(
        Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val height = foot().roundToInt().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                // The cover may be laid out past the foot (below): cut to it.
                .clipToBounds()
                // While the cover flies to the mini player or back it is the
                // one picture: this one, in its place, stands aside until it
                // lands here (see [YtBannerFlier]). Left up, a second cover
                // went up and down with the player under the flying one.
                .graphicsLayer { alpha = if (ytBannerStandsAside(flies, dock?.artFlight?.flying == true, dock?.openFraction() ?: 1f)) 0f else 1f }
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black,
                            1f - YT_BANNER_FADE to Color.Black,
                            1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            // Cropped to the foot as it is with the controls up, whatever
            // they are doing: the cover holds its size and place as they
            // come back after a clip, rather than grow with them.
            Box(
                Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        val height = coverFoot().roundToInt().coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                    },
            ) {
                AsyncImage(
                    model = art.request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = art::onState,
                    // Not drawn under a clip that is up and has no cover yet.
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - clipCover.floatValue.coerceIn(0f, 1f) }
                        .drawWithContent { if (art.loaded || !canvasRendered) drawContent() },
                )
                // The last song's cover held, whole, while this song's Canvas
                // comes (behind the whole player, or in this banner), so its
                // own still cover is never seen on its own on the way.
                OutgoingArtwork(
                    art,
                    Modifier.fillMaxSize(),
                    lastCoverHidden = lastCoverHidden,
                    holdForClip = { holdForClip() || (canvas != null && clipCover.floatValue < 1f) },
                    clipOver = { clipOver() || (canvas != null && clipCover.floatValue >= 1f) },
                )
            }
        }
        // The last song's animated cover, fading out over the next song's
        // picture (its cover, or its own animated one) rather than cut the
        // moment the song changes, which put the next cover up all at once.
        // Decided in the pass that hands over the song, so there is no frame
        // without it; as the clip behind the whole player hands over.
        val lastClip = remember { arrayOfNulls<CanvasArtwork>(1) }
        var leavingClip by remember { mutableStateOf<CanvasArtwork?>(null) }
        val handingOff = leavingClip ?: ytBannerLeavingClip(lastClip[0], canvas)
        SideEffect {
            ytBannerLeavingClip(lastClip[0], canvas)?.let { last ->
                if (leavingClip == null) leavingClip = last
                lastClip[0] = null
            }
            if (canvas != null && canvasRendered) lastClip[0] = canvas
        }
        val leavingFade = remember(leavingClip) { androidx.compose.animation.core.Animatable(1f) }
        LaunchedEffect(leavingClip) {
            if (leavingClip == null) return@LaunchedEffect
            // Held until the next song's picture is in, a moment at most.
            withTimeoutOrNull(YT_BANNER_CLIP_HANDOFF_WAIT_MS) {
                snapshotFlow { art.loaded || canvasRendered }.first { it }
            }
            leavingFade.animateTo(0f, tween(YT_BANNER_CLIP_HANDOFF_FADE_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            leavingClip = null
        }
        for (clip in listOfNotNull(canvas, handingOff?.takeIf { it.url != canvas?.url })) {
            androidx.compose.runtime.key(clip.url) {
                val leavingNow = clip.url != canvas?.url
                CanvasArtworkPlayer(
                    canvas = clip,
                    isPlaying = isPlaying,
                    pausedForTransition = clipHeld,
                    onRenderedChanged = { if (!leavingNow) onCanvasRenderedChange(it) },
                    onCoverChanged = { if (!leavingNow) clipCover.floatValue = it },
                    presentationAlpha = { if (leavingNow) leavingFade.value else 1f },
                    leaving = leavingNow,
                    bottomFade = YT_BANNER_FADE,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (canvas == null) SideEffect { clipCover.floatValue = 0f }
        // Over a clip that is up, the small cover beside the song's name is
        // the one that flies (see [DockFrame.creditsFly]): this one waits.
        if (flies) YtBannerFlier(art, statusBarShown)
        // A slight shade at the top, under the status bar's glyphs, and only
        // while the bar is there: nothing else over the cover. It comes and
        // goes with the player (none at the mini player, all of it open) and
        // with the bar, never at once; while the cover flies it stands aside
        // with the picture, and the flying cover wears it (see [YtBannerFlier]).
        // A clip playing here keeps the shade it had: under the status bar
        // and the top buttons alike, as it always was.
        if (canvas != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(YT_CLIP_TOP_SHADE_HEIGHT)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = YT_CLIP_TOP_SHADE), Color.Transparent))),
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(YT_BANNER_TOP_SHADE_HEIGHT)
                    .graphicsLayer {
                        val open = dock?.openFraction() ?: 1f
                        alpha = if (ytBannerStandsAside(flies, dock?.artFlight?.flying == true, open)) {
                            0f
                        } else {
                            ytBannerTopShadeShown(open, statusBarShown())
                        }
                    }
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = YT_BANNER_TOP_SHADE), Color.Transparent))),
            )
        }
    }
}

/**
 * The full-bleed cover's end of the trip to the mini player and back: the
 * cover, square, where the banner crops it from (see [ytBannerCoverSquare]),
 * drawn only while it flies. The mini player's square cover grows into it
 * and lands on the banner's own picture; on the way down the banner's
 * picture shrinks back into the pill. Without it the cover was nowhere to fly
 * to, and the pill's cover faded out with the pill.
 *
 * The banner's fading foot comes on as the player opens, so the cover leaves
 * the pill whole and lands faded as the banner is.
 */
@Composable
private fun YtBannerFlier(art: PlayerArtwork, statusBarShown: () -> Float) {
    val dock = LocalPlayerDock.current ?: return
    val flight = dock.artFlight
    // The mini player's own thumbnail until the large copy is in: in memory,
    // so a player just opened has a picture to fly at once.
    var thumbLoaded by remember(art) { mutableStateOf(false) }
    // The banner's height, as last laid out: where its foot fades.
    val bannerHeight = remember { FloatArray(1) }
    Box(
        Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                bannerHeight[0] = constraints.maxHeight.toFloat()
                val square = ytBannerCoverSquare(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                val side = square.width.roundToInt()
                val placeable = measurable.measure(Constraints.fixed(side, side))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(square.left.roundToInt(), square.top.roundToInt())
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .dockFlier(dock, flight, 0.dp, loaded = art.loaded || thumbLoaded)
                // Only in flight: at rest the banner is the picture.
                .drawWithContent { if (flight.flying && dock.openFraction() < 1f) drawContent() }
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val open = dock.openFraction()
                    val foot = ytBannerFootInSquare(bannerHeight[0], size.height)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black,
                            1f to Color.Black.copy(alpha = ytBannerFlightFoot(open)),
                            startY = foot.first,
                            endY = foot.second,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                    // The shade the banner has under the status bar and the
                    // top buttons, coming on as the cover nears its place, so
                    // it is there when it lands rather than appearing then
                    // (and going at once as it took off).
                    val shade = YT_BANNER_TOP_SHADE * ytBannerTopShadeShown(open, statusBarShown())
                    if (shade > 0f) {
                        val top = -(bannerHeight[0] - size.height) / 2f
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = shade), Color.Transparent),
                                startY = top,
                                endY = top + YT_BANNER_TOP_SHADE_HEIGHT.toPx(),
                            ),
                        )
                    }
                },
        ) {
            if (!art.loaded) {
                AsyncImage(
                    model = art.url.artworkAt(ROW_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = { thumbLoaded = it is coil3.compose.AsyncImagePainter.State.Success },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            AsyncImage(
                model = art.request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Where the banner's cover is, square, in a banner [width] by [height]: as
 * [ContentScale.Crop] draws a square picture there, as large as the longer
 * side and centred, its overhang cut off.
 */
internal fun ytBannerCoverSquare(width: Float, height: Float): androidx.compose.ui.geometry.Rect {
    val side = max(width, height)
    return androidx.compose.ui.geometry.Rect(
        left = (width - side) / 2f,
        top = (height - side) / 2f,
        right = (width + side) / 2f,
        bottom = (height + side) / 2f,
    )
}

/**
 * The banner's fading foot, from where it starts to its end, in the flying
 * square's own pixels: a banner [height] tall, the square [side] wide and
 * centred on it (see [ytBannerCoverSquare]).
 */
internal fun ytBannerFootInSquare(height: Float, side: Float): Pair<Float, Float> {
    val top = (height - side) / 2f
    return (height * (1f - YT_BANNER_FADE) - top) to (height - top)
}

/** How long the banner's leaving animated cover waits for the next song's picture, at most, and then takes to fade out over it. */
private const val YT_BANNER_CLIP_HANDOFF_WAIT_MS = 1_200L
private const val YT_BANNER_CLIP_HANDOFF_FADE_MS = 650

/** The animated cover leaving the banner: the one last up, when the banner now has another or none. */
internal fun ytBannerLeavingClip(last: CanvasArtwork?, now: CanvasArtwork?): CanvasArtwork? =
    last?.takeIf { it.url != now?.url }

/**
 * The foot the still cover is sized by: the cover's place as it is with the
 * controls up ([compact] 0), kept from the last time they were, while they
 * stand down over a clip or come back after one. Pure, for the tests.
 */
internal fun ytBannerRestFoot(kept: Float, foot: Float, compact: Float): Float =
    if (compact <= 0f || kept <= 0f) foot else kept

/** Whether the banner's own picture is hidden: while its cover is in flight, the flying one is the picture. */
internal fun ytBannerStandsAside(flies: Boolean, flying: Boolean, open: Float): Boolean = flies && flying && open < 1f

/**
 * The full-bleed cover's one shade: slight, at the top, under the status
 * bar's glyphs (the old shade was darker, 0.30, and stood over the top
 * buttons too). How dark at its top, and how far down it reaches.
 */
internal const val YT_BANNER_TOP_SHADE = 0.22f
private val YT_BANNER_TOP_SHADE_HEIGHT = 96.dp

/** The shade over a clip playing in the cover's place, as it was. */
private const val YT_CLIP_TOP_SHADE = 0.30f
private val YT_CLIP_TOP_SHADE_HEIGHT = 120.dp

/**
 * How much of the top shade shows, 0 to 1: as far as the player is open
 * ([open], none at the mini player) and as much as the status bar is there
 * ([statusBarShown], eased as "Hide status bar" takes it away and back).
 */
internal fun ytBannerTopShadeShown(open: Float, statusBarShown: Float): Float =
    open.coerceIn(0f, 1f) * statusBarShown.coerceIn(0f, 1f)

/** How much of the banner's foot shows on the flying cover, [open] of the way up: whole on the pill, faded out on landing. */
internal fun ytBannerFlightFoot(open: Float): Float = 1f - open.coerceIn(0f, 1f)

/** See [YtControlsBlur]: one pixel of its blur's input, at a tenth of the resolution. */
private const val BLUR_STEP_PX = 10

/**
 * The blur behind the title and the controls when a clip has the whole
 * screen: the clip is sharp above it and comes in soft from [top] down.
 * Nothing where blur is reduced; the dim on the clip does the work alone.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
private fun YtControlsBlur(
    haze: HazeState,
    top: () -> Float,
    /** 0 to 1: how far the blur has come in. It comes and goes with the clip. */
    shown: () -> Float = { 1f },
    /** How far the controls have stood down over the clip: see [YtMusicPlayer]'s compact. */
    compact: () -> Float = { 0f },
) {
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    if (reduceDynamicBlur || !renderEffectBlurSupported) {
        // No blur to lay under the controls over a clip: in Material You, and
        // with the Color ground, a band of that solid colour instead. It
        // follows the same top as the blur would, so it goes down with the
        // controls when they shrink to the foot over a Canvas.
        val theme by PlayerSettings.playerTheme.collectAsStateWithLifecycle()
        if (isMaterialYouPlayer() || theme == com.sudhanshu.musicpaglu.data.settings.PlayerTheme.COLOR) {
            YtControlsColorBand(top, shown, compact)
        }
        return
    }
    val mask = remember {
        Brush.verticalGradient(0f to Color.Transparent, 0.25f to Color.Black, 1f to Color.Black)
    }
    Box(
        Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                // On a step of 10 px, the blur's own pixel at a tenth of the
                // resolution: a height between two steps moved the scaled-down
                // picture under the blur by part of a pixel on every frame of
                // the controls' stand-down, and its foot flickered.
                val free = (top() - YT_CONTROLS_BLUR_LEAD.toPx()).roundToInt().coerceIn(0, constraints.maxHeight)
                val step = BLUR_STEP_PX
                val y = (constraints.maxHeight - ((constraints.maxHeight - free) / step) * step)
                    .coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    Constraints.fixed(constraints.maxWidth, constraints.maxHeight - y),
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, y) }
            }
            .graphicsLayer { alpha = shown() }
            .optimizedHazeEffect(
                state = haze,
                style = HazeStyle(
                    backgroundColor = Color.Transparent,
                    tints = emptyList(),
                    blurRadius = 26.dp,
                    noiseFactor = 0f,
                    fallbackTint = HazeTint(Color.Transparent),
                ),
            ) {
                // At this radius a tenth of the resolution is all that is left.
                inputScale = HazeInputScale.Fixed(0.10f)
                canDrawArea = { true }
                this.mask = mask
                // Faded by the blur itself: the layer's alpha round it did not
                // reach it, so the blur stayed whole as the clip and its dim
                // went, then went in one frame when it was taken away, and the
                // cover above the controls seemed to jump as the soft copy of it
                // left. Read here, the blur follows [shown] frame by frame.
                alpha = shown().coerceIn(0f, 1f)
            },
    )
}

/**
 * The Color ground as a band behind the controls over a clip: from a little
 * above [top] (faded in over its first part) to the foot of the screen.
 */
@Composable
private fun YtControlsColorBand(top: () -> Float, shown: () -> Float, compact: () -> Float) {
    val controls = LocalYtAccent.current.takeIf { it.isSpecified } ?: return
    val materialYou = isMaterialYouPlayer()
    val dark = materialYouDark()
    val ground = remember(controls, materialYou, dark) { controlsGround(controls, materialYou, dark) }
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val alpha = shown()
                val small = compact().coerceIn(0f, 1f)
                if (alpha <= 0f) return@drawBehind
                // Standing down over the clip, the band slides down and turns
                // into a soft shade behind the song's name at the foot (see
                // [ytCompactShade]): the solid band fades out as the shade fades in.
                val full = (top() - YT_CONTROLS_BLUR_LEAD.toPx()).coerceIn(0f, size.height)
                val shadeTop = size.height * (1f - YT_COMPACT_SHADE_SHARE)
                val from = androidx.compose.ui.util.lerp(full, shadeTop, small)
                if (from >= size.height) return@drawBehind
                val bandAlpha = alpha * (1f - small)
                if (bandAlpha > 0f) {
                    // The fade and the solid band in one brush, one rectangle:
                    // drawn as two, their edges met part way through a pixel
                    // and left a faint line across the screen where they joined.
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = ytBandStops(ground, bandAlpha),
                            startY = from,
                            endY = size.height,
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, from),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - from),
                    )
                }
                val shadeAlpha = alpha * small
                if (shadeAlpha > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = ytCompactShade(ground, shadeAlpha),
                            startY = from,
                            endY = size.height,
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, from),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - from),
                    )
                }
            },
    )
}

/**
 * The band behind the controls over a clip, top to foot: clear, fading in
 * over its first [YT_BAND_FADE_SHARE], then [ground] at [alpha] to the foot.
 */
internal fun ytBandStops(ground: Color, alpha: Float): Array<Pair<Float, Color>> = arrayOf(
    0f to ground.copy(alpha = 0f),
    YT_BAND_FADE_SHARE to ground.copy(alpha = alpha),
    1f to ground.copy(alpha = alpha),
)

/**
 * How tall a music video's box is behind the Material You player: as tall as
 * its shape at the screen's [width], but reaching at least down to [bandTop]
 * (where the solid colour under the controls begins) and at most the
 * [screen]. A wide video fills down to the band and is cropped at its sides;
 * a tall one keeps the screen's width and runs on under the band.
 */
internal fun ytClipBoxHeight(width: Float, aspect: Float, bandTop: Float, screen: Float): Float {
    if (aspect <= 0f || width <= 0f) return screen
    val natural = width / aspect
    return natural.coerceIn(bandTop.coerceIn(0f, screen), screen)
}

/**
 * A Material You video's box height with the controls [compact] (0 up, 1
 * stood down): its [boxed] height with the controls up, the whole [screen]
 * with them down, where only a soft shade is left behind the song's name and
 * the video was cut off above it, over the player's plain ground. Pure, for
 * the tests.
 */
internal fun ytClipBoxHeightAt(boxed: Float, screen: Float, compact: Float): Float {
    val c = compact.coerceIn(0f, 1f)
    return boxed + (screen - boxed) * c
}

/**
 * Where the band behind the controls has faded in all the way: its first
 * [YT_BAND_FADE_SHARE] (from [bandTop] to the foot of the [screen]) is the fade.
 */
internal fun ytBandOpaqueTop(bandTop: Float, screen: Float): Float {
    val top = bandTop.coerceIn(0f, screen)
    return top + (screen - top) * YT_BAND_FADE_SHARE
}

/** How far past the band's solid start a music video's box runs, so its foot is never seen. */
private val YT_CLIP_UNDER_BAND = 20.dp

/** How long the dim over a clip outlasts it, for the next song's clip to take its place. */
internal const val YT_CLIP_DIM_HOLD_MS = 900L

/** The dim's own fade, and its fade alongside a clip leaving for a song with none (as the clip's own fade out). */
private const val YT_CLIP_DIM_MS = 520
internal const val YT_CLIP_DIM_WITH_CLIP_MS = 650

/**
 * How long the dim on a clip holds once the clip is no longer up: through a
 * change of song from one clip to the next ([clipComing]), so it does not go
 * out and come back in the gap; not at all when the next song has none, so it
 * goes with the clip as that fades out over the cover.
 */
internal fun ytClipDimHoldMs(clipComing: Boolean): Long = if (clipComing) YT_CLIP_DIM_HOLD_MS else 0L

/** How much of the band (from its top) fades in. */
internal const val YT_BAND_FADE_SHARE = 0.25f

/** How much of the player''s height the shade behind the stood-down controls takes. */
private const val YT_COMPACT_SHADE_SHARE = 0.20f

/**
 * The shade behind the song''s name while the controls stand down over a
 * clip: the Color ground, top to foot, from clear to 75% (the stops of
 * Stephen''s figure: 0, 8, 24, 46, 66 and 75%), all times [alpha].
 */
internal fun ytCompactShade(ground: Color, alpha: Float): Array<Pair<Float, Color>> = arrayOf(
    0.00f to ground.copy(alpha = 0.00f * alpha),
    0.20f to ground.copy(alpha = 0.08f * alpha),
    0.40f to ground.copy(alpha = 0.24f * alpha),
    0.62f to ground.copy(alpha = 0.46f * alpha),
    0.82f to ground.copy(alpha = 0.66f * alpha),
    1.00f to ground.copy(alpha = 0.75f * alpha),
)
/** How far up the player the flying cover keeps the mini player's cookie shape. */
private const val COOKIE_FLIGHT_UNTIL = 0.5f

/** How much of the band shows at the foot while the controls stand down, and its top's rounding. */
private val YT_BAND_PEEK = 14.dp
private val YT_BAND_PEEK_CORNER = 14.dp

/**
 * The card of the queue sheet, shown by [shown] (0 to 1): the dark frost of
 * the small header above it ([ytDarkFrost]), whatever the cover, with a thin
 * light rim at its top. Not the menu glass: that samples the whole player as
 * it is drawn, and the sheet is in the player, so it sampled itself.
 */
@Composable
private fun BoxScope.YtSheetSurface(
    haze: HazeState,
    accent: Color,
    shown: () -> Float,
    /** 0 with the sheet closed, 1 from the half rest up. */
    open: () -> Float = { 1f },
) {
    // Material You: a tab in the song's accent peeks up from the foot of the
    // player, and stays that colour as it is pulled up.
    if (isMaterialYouPlayer()) {
        MaterialYouSheetSurface(accent)
        return
    }
    // Run on past the foot of the screen, as the player's drawers do, so the
    // round corners of the card show at its top only.
    Box(
        Modifier
            .matchParentSize()
            .layout { measurable, constraints ->
                val overhang = YT_SHEET_OVERHANG.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minHeight = constraints.minHeight + overhang,
                        maxHeight = constraints.maxHeight + overhang,
                    ),
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            }
            .graphicsLayer { alpha = shown() }
            .clip(YtSheetShape)
            .ytDarkFrost(haze, accent)
            .border(0.6.dp, Color.White.copy(alpha = 0.10f), YtSheetShape),
    )
}

/**
 * How much of the queue's card is there at [sheetValue]. YouTube Music's own
 * way: none at the half rest (the list stands on the player), coming in on
 * the way to full. In the Solid style the card comes in over the first part of
 * the pull instead, so the queue is never over the player see-through; in
 * Material You it is always there (closed, it is the accent tab).
 */
@Composable
private fun ytSheetCardShown(sheetValue: () -> Float): () -> Float {
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val materialYou = isMaterialYouPlayer()
    return remember(reduceDynamicBlur, materialYou) {
        when {
            materialYou -> { { 1f } }
            reduceDynamicBlur -> { { (sheetValue() / (YT_SHEET_HALF * YT_SOLID_CARD_BY)).coerceIn(0f, 1f) } }
            else -> { { ((sheetValue() - YT_SHEET_HALF) / (YT_SHEET_FULL - YT_SHEET_HALF)).coerceIn(0f, 1f) } }
        }
    }
}

/** How far toward the half rest the Solid style's card is all there. */
private const val YT_SOLID_CARD_BY = 0.4f

/**
 * Material You's queue card: solid, opaque, in the controls' [accent], the
 * same peeking up closed as pulled up open. Runs on past the foot of the
 * screen, as the other does.
 */
@Composable
private fun BoxScope.MaterialYouSheetSurface(accent: Color) {
    val dark = materialYouDark()
    val tab = remember(accent, dark) { materialYouTabFill(accent, dark) }
    Box(
        Modifier
            .matchParentSize()
            .layout { measurable, constraints ->
                val overhang = YT_SHEET_OVERHANG.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minHeight = constraints.minHeight + overhang,
                        maxHeight = constraints.maxHeight + overhang,
                    ),
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            }
            .clip(YtSheetShape)
            .drawBehind { drawRect(tab) },
    )
}

/** Shuffle, previous, play or pause, next and repeat, as YouTube Music has them. */
@Composable
private fun YtTransport(
    /** See [YtMusicPlayer]'s compact: shuffle and repeat go, and play loses its circle. */
    compact: () -> Float,
    /** The play button's fill, and its glyph's colour once the circle has gone. */
    accent: Color,
    isPlaying: Boolean,
    isLoading: Boolean,
    hasNext: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    controlsLocked: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
    /** The cover, for Material You's second accent: see [MaterialYouTransport]. */
    artworkUrl: String? = null,
) {
    val haptics = rememberHaptics()
    // Play or pause as the music is, held through the moment between two
    // songs: see [rememberSteadyPlaying].
    val tappedAt = remember { longArrayOf(0L) }
    val shownPlaying = rememberSteadyPlaying(isPlaying, isLoading, tappedAt)
    if (isMaterialYouPlayer()) {
        val palette = rememberArtworkColors(artworkUrl)
        // Both fills from the listener's scheme: see [materialYouDark].
        val dark = materialYouDark()
        val primaryFill = remember(accent, dark) { materialYouFill(accent, dark) }
        // The song's second accent as the player eases it (see [MaterialYouSongColors]).
        val songSecondary = MaterialYouSongColors.secondary ?: remember(accent, palette) { squiggleSecondary(accent, palette.art + palette.colors) }
        val secondary = remember(songSecondary, primaryFill, dark) { materialYouSecondFill(primaryFill, songSecondary, dark) }
        val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
        MaterialYouTransport(
            compact = compact,
            primary = primaryFill,
            secondary = secondary,
            shownPlaying = shownPlaying,
            slowLoading = rememberSlowLoading(isLoading),
            isPlaying = isPlaying,
            isLoading = isLoading,
            hasNext = hasNext,
            repeatMode = repeatMode,
            shuffleEnabled = shuffleEnabled,
            controlsLocked = controlsLocked,
            reduceAnimation = reduceAnimation,
            onPlayPause = {
                tappedAt[0] = System.currentTimeMillis()
                onPlayPause()
            },
            onNext = onNext,
            onPrevious = onPrevious,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            modifier = modifier,
        )
        return
    }
    val ink = accent
    // In the app's style: on glass or frost the play button is a glass or
    // frosted circle with a wash of the accent, and its glyph is in the ink;
    // in the solid style it is filled with the accent.
    val plain = ytSurfaceIsPlain()
    // In the glass and frost styles the accent is laid on thick, nearly as
    // the solid style's fill: a thin wash on glass or frost read as a dim,
    // grey button.
    val glassStyle = !plain
    // The glyph is always white: it never flips to dark over a light accent.
    // The circle's accent is deepened instead, as far as white needs to read
    // on it, and no further.
    val circleFill = remember(ink) { deepenedForWhite(ink) }
    val onInk = Color.White
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YtIconButton(
            icon = BitChordIcons.Shuffle,
            contentDescription = stringResource(if (shuffleEnabled) Res.string.shuffle_on else Res.string.shuffle_off),
            onClick = onToggleShuffle,
            tint = PlayerInk.copy(alpha = if (shuffleEnabled) 1f else YT_TOGGLE_OFF_ALPHA),
            haptic = if (shuffleEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
            enabled = !controlsLocked,
            modifier = Modifier.graphicsLayer { alpha = 1f - compact() },
        )
        YtIconButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(Res.string.widget_previous),
            onClick = onPrevious,
            tint = playerInk(alpha = if (controlsLocked) 0.3f else 1f),
            haptic = Haptic.SkipPrevious,
            enabled = !controlsLocked,
            iconSize = 40.dp,
            modifier = Modifier.size(56.dp),
        )
        // Held: Audio Effects, growing out of the button (see [PlayFxButton]).
        PlayFxButton(
            enabled = !isLoading,
            onTap = {
                haptics.play(if (shownPlaying) Haptic.Pause else Haptic.Resume)
                tappedAt[0] = System.currentTimeMillis()
                onPlayPause()
            },
        ) { hold ->
        Box(
            modifier = Modifier
                .size(72.dp)
                .then(hold)
                .clip(CircleShape)
                // The circle goes as the controls stand down, and the glyph
                // is then drawn in the ink on its own.
                .then(
                    if (plain) {
                        Modifier.drawBehind { drawRect(circleFill.copy(alpha = circleFill.alpha * (1f - compact()))) }
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!plain) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = 1f - compact() }
                        .ytSurface(CircleShape)
                        .background(circleFill.copy(alpha = if (glassStyle) YT_GLASS_PLAY_WASH else 0.34f)),
                )
            }
            // The spinner of a song that is loading and the glyph fade into
            // each other. Both in a box of one size, so each stays in the middle.
            // Only for a load that takes a while: see [rememberSlowLoading].
            val slowLoading = rememberSlowLoading(isLoading)
            Crossfade(targetState = slowLoading, animationSpec = tween(200), label = "ytPlayLoading") { loading ->
                Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    if (loading) {
                        CircularProgressIndicator(color = onInk, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                    } else {
                        // Two copies, crossfaded on the stand-down: the glyph in the
                        // circle's contrast, and the glyph in the ink, a size larger.
                        PlayPauseGlyph(
                            isPlaying = shownPlaying,
                            tint = onInk,
                            contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                            modifier = Modifier.size(38.dp).graphicsLayer { alpha = 1f - compact() },
                        )
                        // Stood down, the glyph is in the plain ink, as the skip glyphs are.
                        PlayPauseGlyph(
                            isPlaying = shownPlaying,
                            tint = PlayerInk,
                            contentDescription = null,
                            modifier = Modifier.size(46.dp).graphicsLayer { alpha = compact() },
                        )
                    }
                }
            }
        }
        }
        YtIconButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(Res.string.widget_next),
            onClick = onNext,
            tint = playerInk(alpha = if (controlsLocked || !hasNext) 0.3f else 1f),
            haptic = Haptic.SkipNext,
            enabled = !controlsLocked && hasNext,
            iconSize = 40.dp,
            modifier = Modifier.size(56.dp),
        )
        Box(contentAlignment = Alignment.Center) {
            YtIconButton(
                icon = BitChordIcons.Repeat,
                contentDescription = stringResource(
                    when (repeatMode) {
                        RepeatModes.ONE -> Res.string.repeat_one
                        RepeatModes.ALL -> Res.string.repeat_all
                        else -> Res.string.repeat_off
                    },
                ),
                onClick = onCycleRepeat,
                modifier = Modifier.graphicsLayer { alpha = 1f - compact() },
                tint = PlayerInk.copy(alpha = if (repeatMode != RepeatModes.OFF) 1f else YT_TOGGLE_OFF_ALPHA),
                haptic = when (repeatMode) {
                    RepeatModes.OFF -> Haptic.ToggleOn
                    RepeatModes.ONE -> Haptic.ToggleOff
                    else -> Haptic.Select
                },
                enabled = !controlsLocked,
            )
            // The "1" of repeat one, on the glyph's corner. It grows in and out.
            androidx.compose.animation.AnimatedVisibility(
                visible = repeatMode == RepeatModes.ONE,
                enter = scaleIn(tween(180)) + fadeIn(tween(180)),
                exit = scaleOut(tween(160)) + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.TopEnd).graphicsLayer { alpha = 1f - compact() },
            ) {
                Text(
                    text = "1",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = inkContrast(ink),
                    modifier = Modifier
                        .padding(top = 6.dp, end = 4.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(ink),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The song and play or pause, above a sheet that is fully open. A tap goes back to the player. */
@Composable
private fun YtMiniHeader(
    song: Song,
    art: PlayerArtwork,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    flight: YtQueueFlight? = null,
    flying: () -> Boolean = { false },
    travel: () -> Float = { 0f },
) {
    // Material You: on the band (the darker top of the open queue), the words
    // and the play glyph colour flipped onto it.
    val dark = materialYouDark()
    val fill = LocalYtAccent.current.takeIf { it.isSpecified && isMaterialYouPlayer() }
        ?.let { materialYouQueueHeaderFill(materialYouTabFill(it, dark)) }
    val ink = fill?.let { remember(it) { tonalInk(it) } }
    CompositionLocalProvider(LocalPlayerInk provides (ink ?: LocalPlayerInk.current)) {
        YtMiniHeaderBody(song, art, isPlaying, isLoading, onPlayPause, onOpenPlayer, modifier, flight, flying, travel)
    }
}

/** See [YtMiniHeader]. */
@Composable
private fun YtMiniHeaderBody(
    song: Song,
    art: PlayerArtwork,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    /** Where the cover and the words are told, for their copies on the way: see [YtQueueFlier]. */
    flight: YtQueueFlight? = null,
    /** Whether the copies are on screen in place of this cover and these words. */
    flying: () -> Boolean = { false },
    /** How far below its place the play button is drawn, in pixels: level with the travelling words. */
    travel: () -> Float = { 0f },
) {
    val haptics = rememberHaptics()
    val tappedAt = remember { longArrayOf(0L) }
    val shownPlaying = rememberSteadyPlaying(isPlaying, isLoading, tappedAt)
    Row(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptics.play(Haptic.Tap)
                onOpenPlayer()
            }
            .padding(start = PLAYER_GUTTER, end = PLAYER_GUTTER - 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            // The same picture as the player's, so the cover that flew up
            // here is not swapped for another copy when it lands.
            model = if (flight != null) rememberQueueFlightArt(flight, song, art) else art.previewRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .then(if (flight != null) Modifier.reportsMiniArt(flight) else Modifier)
                .graphicsLayer { alpha = if (flying()) 0f else 1f }
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.width(12.dp))
        // The next song's name fades in over the last one's.
        Crossfade(
            targetState = song,
            animationSpec = tween(260),
            modifier = Modifier
                .weight(1f)
                .then(if (flight != null) Modifier.reportsMiniText(flight) else Modifier)
                .graphicsLayer { alpha = if (flying()) 0f else 1f },
            label = "ytMiniCredits",
        ) { shown ->
            // The player's own type, smaller: the words that flew up here
            // land as they are, and do not change to another type.
            YtCreditsWords(shown, scale = YT_HEADER_TEXT_SCALE)
        }
        Crossfade(
            targetState = rememberSlowLoading(isLoading),
            animationSpec = tween(200),
            // Level with the travelling words on their way up, and up into
            // its place with them.
            modifier = Modifier.graphicsLayer { translationY = travel() },
            label = "ytMiniLoading",
        ) { loading ->
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(color = PlayerInk, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            } else {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .ytClick {
                            haptics.play(if (shownPlaying) Haptic.Pause else Haptic.Resume)
                            tappedAt[0] = System.currentTimeMillis()
                            onPlayPause()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PlayPauseGlyph(
                        isPlaying = shownPlaying,
                        tint = PlayerInk,
                        contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
        }
    }
}

/**
 * The top of the sheet: the handle, and under it the sheet's title. Closed,
 * the title is small and in the middle, as a label on the handle. Open, it is
 * the heading of the queue or of the lyrics, with that page's one button.
 */
@Composable
private fun YtSheetHeader(
    /** For the light ink of the open heading, on the dark card. */
    accent: Color,
    /** The dark card is under the heading: see [YtDarkSurfaceInk]. */
    onCard: Boolean,
    title: String,
    lyrics: Boolean,
    autoplayEnabled: Boolean,
    /** 0 with the sheet closed, 1 from the half rest up. */
    open: () -> Float,
    onToggleAutoplay: () -> Unit,
    onCloseLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    /** 0 up to the half rest, 1 fully open: Material You's heading darkens with it. */
    full: () -> Float = { 0f },
) {
    val heading = if (lyrics) stringResource(Res.string.open_lyrics) else title
    // Material You: the tab and the queue are the controls' accent, closed or
    // open, and the words on them colour flipped onto it.
    // The heading (the queue's name, repeat) is on the queue's own fill,
    // open or closed: only the small header above the open sheet is darker.
    val tabDark = materialYouDark()
    val tabInk = if (isMaterialYouPlayer()) remember(accent, tabDark) { tonalInk(materialYouTabFill(accent, tabDark)) } else null
    val headingGround = Modifier
    androidx.compose.runtime.CompositionLocalProvider(LocalPlayerInk provides (tabInk ?: LocalPlayerInk.current)) {
    Column(modifier.fillMaxWidth().then(headingGround)) {
        Box(Modifier.fillMaxWidth().height(YT_HANDLE_STRIP), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    // The hint that the sheet is pulled up: there, and quiet.
                    .background(PlayerInk.copy(alpha = YT_TOGGLE_OFF_ALPHA)),
            )
        }
        // With Stats for nerds on, the closed sheet's label is the stats line;
        // otherwise the name of what is playing, carried up into the heading.
        val statsLine = rememberNerdStatsLine()
        val labelStyle = MaterialTheme.typography.labelLarge
        val headingStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        val density = LocalDensity.current
        // The label's size as a share of the heading's.
        val small = (labelStyle.fontSize.value / headingStyle.fontSize.value)
            .takeIf { it.isFinite() && it > 0f } ?: 0.6f
        // How far the label's middle is above the heading's, in the row.
        val labelRise = with(density) {
            val labelLine = if (labelStyle.lineHeight.isSp) labelStyle.lineHeight.toPx() else if (labelStyle.fontSize.isSp) labelStyle.fontSize.toPx() * 1.4f else 16.sp.toPx() * 1.4f
            (YT_SHEET_TITLE_ROW.toPx() / 2f) - (4.dp.toPx() + labelLine / 2f)
        }
        var rowWidth by remember { mutableIntStateOf(0) }
        Box(
            Modifier
                .fillMaxWidth()
                .height(YT_SHEET_TITLE_ROW)
                .padding(start = PLAYER_GUTTER, end = PLAYER_GUTTER - 10.dp)
                .onSizeChanged { rowWidth = it.width },
        ) {
            if (statsLine != null) {
                // The label of a closed sheet: the stats, fading as it opens.
                Text(
                    text = statsLine,
                    style = labelStyle,
                    color = playerInk(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(end = 10.dp, top = 4.dp)
                        .fillMaxWidth()
                        .graphicsLayer { alpha = (1f - open() * 2.5f).coerceIn(0f, 1f) },
                )
            }
            // The heading of an open one: light ink on the dark card. Without
            // the stats it is also the closed sheet's label: small, in the
            // middle, and grown into its place at the start as the sheet comes up.
            YtDarkSurfaceInk(accent, onCard = onCard) {
            androidx.compose.runtime.CompositionLocalProvider(LocalPlayerInk provides (tabInk ?: LocalPlayerInk.current)) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Crossfade(
                    targetState = heading,
                    animationSpec = tween(220),
                    modifier = Modifier.weight(1f),
                    label = "ytSheetHeading",
                ) { name ->
                    var textWidth by remember { mutableIntStateOf(0) }
                    Text(
                        text = name,
                        style = headingStyle,
                        color = PlayerInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { textWidth = it.size.width },
                        modifier = Modifier.graphicsLayer {
                            if (statsLine != null) {
                                alpha = ((open() - 0.4f) / 0.6f).coerceIn(0f, 1f)
                                return@graphicsLayer
                            }
                            val t = open().coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                            val scale = small + (1f - small) * t
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            // In the middle of the whole row when closed, as the label was.
                            val centred = ((rowWidth - 10.dp.toPx()) - textWidth * small) / 2f
                            translationX = centred.coerceAtLeast(0f) * (1f - t)
                            translationY = -labelRise * (1f - t)
                            alpha = 0.85f + 0.15f * t
                        },
                    )
                }
                // Laid out even while the sheet is closed, so the heading's
                // room does not change under it part way up; it takes taps
                // only once it shows.
                val shown by remember { derivedStateOf { open() > 0.4f } }
                Crossfade(
                        targetState = lyrics,
                        animationSpec = tween(220),
                        modifier = Modifier.graphicsLayer { alpha = ((open() - 0.4f) / 0.6f).coerceIn(0f, 1f) },
                        label = "ytSheetButton",
                    ) { forLyrics ->
                        if (forLyrics) {
                            YtIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(Res.string.close_lyrics),
                                onClick = { if (shown) onCloseLyrics() },
                            )
                        } else {
                            YtIconButton(
                                icon = BitChordIcons.Infinity,
                                contentDescription = stringResource(
                                    if (autoplayEnabled) Res.string.autoplay_on else Res.string.autoplay_off,
                                ),
                                onClick = { if (shown) onToggleAutoplay() },
                                tint = PlayerInk.copy(alpha = if (autoplayEnabled) 1f else YT_TOGGLE_OFF_ALPHA),
                                haptic = if (autoplayEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
                            )
                        }
                    }
            }
            }
            }
        }
    }
    }
}

/**
 * The AutoPlay line until the chips are read, and then the chips, faded and
 * grown in rather than put in its place at once.
 */
@Composable
internal fun YtAutoplayHeadingOrChips(
    styles: PlayerAutoplayStyles,
    heading: @Composable () -> Unit,
    /**
     * Out to the edges of the screen, past the list's margins. False for a
     * queue that is one column of a landscape player, where past the margin
     * is the other column.
     */
    bleed: Boolean = true,
) {
    androidx.compose.animation.AnimatedContent(
        targetState = styles.chips.isNotEmpty(),
        transitionSpec = {
            (androidx.compose.animation.fadeIn(tween(260, delayMillis = 90)))
                .togetherWith(androidx.compose.animation.fadeOut(tween(120)))
                .using(androidx.compose.animation.SizeTransform(clip = false))
        },
        label = "ytAutoplayChips",
    ) { chips ->
        if (chips) YtAutoplayStyleChips(styles, bleed) else heading()
    }
}

/**
 * The chips where AutoPlay's songs begin: each selects how AutoPlay finds
 * more songs. The row scrolls sideways, edge to edge of the sheet.
 */
@Composable
private fun YtAutoplayStyleChips(styles: PlayerAutoplayStyles, bleed: Boolean = true) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (bleed) Modifier.bleedHorizontally(PLAYER_GUTTER) else Modifier)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = if (bleed) PLAYER_GUTTER else 0.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (chip in styles.chips) {
            YtChip(
                label = chip.label,
                selected = chip.id == styles.selectedId,
                loading = chip.id == styles.loadingId,
                onClick = { styles.onSelect(chip.id) },
                shape = YtStyleChipShape,
                haptic = Haptic.Select,
            )
        }
    }
}

/** How long the top of the player takes to go up into a hidden status bar's room, and back. */
private const val YT_BAR_AWAY_MS = 320
