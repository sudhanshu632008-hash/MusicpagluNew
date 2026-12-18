package com.sudhanshu.musicpaglu.ui.player

import com.sudhanshu.musicpaglu.ui.components.PlayPauseGlyph
import com.sudhanshu.musicpaglu.ui.rememberIsForeground
import com.sudhanshu.musicpaglu.ui.components.pressPulse
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import com.sudhanshu.musicpaglu.data.model.ArtistCredit
import com.sudhanshu.musicpaglu.data.model.CreditSegment
import com.sudhanshu.musicpaglu.data.model.creditSegments
import com.sudhanshu.musicpaglu.sharedui.resources.*

import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.sudhanshu.musicpaglu.ui.components.LikeHeart
import com.sudhanshu.musicpaglu.ui.components.rememberLikeAnimation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import androidx.compose.ui.composed
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.NerdStats
import com.sudhanshu.musicpaglu.data.listentogether.PartyMember
import com.sudhanshu.musicpaglu.data.settings.TrackAnalysisState
import com.sudhanshu.musicpaglu.data.settings.AudioQuality
import com.sudhanshu.musicpaglu.data.model.Song
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * How long the shuffle glyph ignores further taps after one lands.
 *
 * Toggling shuffle replaces the upcoming stretch of the live queue. A second
 * tap while that command is crossing the session boundary could otherwise ask
 * to undo work that has not landed yet. One tap is all a toggle can usefully
 * mean in that window, so the rest are dropped rather than queued behind it.
 */
private const val SHUFFLE_TAP_WINDOW_MS = 400L
/**
 * The same gate for AutoPlay, held longer because its work is heavier: the
 * toggle crosses to the playback service, tears down the in-flight suggestion
 * load, and then either strips AutoPlay's tracks out of the queue or goes back
 * to the network for a fresh set of them.
 */
private const val AUTOPLAY_TAP_WINDOW_MS = 700L

/**
 * "Playing from …", "Played by …" or the radio station — what the player is
 * playing *out of*, in the words the caption uses.
 */
@Composable
internal fun playbackOriginText(song: Song, playedBy: String?): String =
    playedBy?.let {
        stringResource(Res.string.played_by, it)
    } ?: song.radioName?.let {
        stringResource(Res.string.playing_radio, it)
    } ?: stringResource(
        Res.string.playing_from,
        song.playbackSource ?: song.albumName ?: stringResource(Res.string.queue),
    )

/**
 * The small caption naming what the player is playing out of — see
 * [playbackOriginText]. Tappable, back to that place.
 */
@Composable
internal fun PlaybackOriginCaption(
    text: String,
    onClick: () -> Unit,
    textAlign: TextAlign,
    /** Inside the touch target, so it widens what a finger can hit. */
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.55f),
                offset = Offset(0f, 1f),
                blurRadius = 4f,
            ),
        ),
        color = PlayerInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier
            .clickable {
                haptics.play(Haptic.Tap)
                onClick()
            }
            .padding(contentPadding),
    )
}

/**
 * What a long press on the line under the seek bar (the times and the quality
 * badge between them) does. Set by the host that has somewhere to go from
 * there; null leaves the line as it was.
 */
object QualityLongPress {
    var handler by mutableStateOf<(() -> Unit)?>(null)
}

/**
 * The seek bar, with elapsed and remaining either side under it and
 * [centerLabel] — the quality badge — between them.
 */
@Composable
internal fun PlayerScrubber(
    /**
     * Where the handle is, read in here so the playhead's tick recomposes the
     * bar and its two times rather than the player the bar sits in. The bar's
     * own drawing follows it between the ticks: see [rememberPlayheadGlide].
     */
    shown: ScrubberPlayhead,
    durationMs: Long,
    /** A version switch's wait, drawn along the bar — see [ThinSlider.loading]. */
    loading: Boolean,
    /** An analysed Automix handoff, drawn as a travelling sheen. */
    mixing: Boolean,
    transitionWindow: ClosedFloatingPointRange<Float>?,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    /** One UI 9's wave style instead of the plain bar, coloured off [waveArtwork]. */
    waves: Boolean = false,
    /** The OnePlus-style glow bar instead of the plain bar, coloured off [waveArtwork]. Wins over [waves]. */
    glow: Boolean = false,
    waveArtwork: String? = null,
    /** Whether the music is moving, so the waves drift; paused, they settle into the line. */
    playing: Boolean = false,
    /**
     * How strong the unplayed part of the bar is, as plain ink, where the
     * layout sets it (the YT Music layout's 20%). Null keeps the player's own.
     */
    unplayedAlpha: Float? = null,
    centerLabel: @Composable BoxScope.() -> Unit = {},
) {
    val playhead = shown
    val shown = shown()
    // Held as a State and read only inside the bar's draw: the blend republishes
    // every fade tick, and collecting it by value here would recompose the
    // scrubber and its labels thirty times a second for a change only the
    // canvas needs.
    val mixBlend = PlayerSettings.smartMixBlend.collectAsStateWithLifecycle()
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    // One clock for the bar and the "Mixing" label, so they breathe on the same beat.
    val mixPulse = rememberMixPulse({ mixBlend.value }, enabled = !reduceAnimation)
    // Read here rather than in the player around the bar: the accent crossfades on every skip.
    // The Squiggle style is read here, not passed down: every layout's bar is this one.
    val squiggleOn by PlayerSettings.squiggleProgressBar.collectAsStateWithLifecycle()
    val squiggle = squiggleOn && !glow
    val accented = waves || glow
    val accents = rememberWaveAccents(waveArtwork.takeIf { accented }).takeIf { accented }
    val squiggleColors = if (squiggle) rememberSquiggleColors(waveArtwork) else null
    val glowLean = remember { GlowLean() }
    // The bar is drawn where the song is now, not where the last reading left
    // it: read in its draw, so the glide between two readings recomposes nothing.
    val glide = rememberPlayheadGlide(playhead, enabled = !reduceAnimation)
    val drawn = remember(playhead, glide) { { playhead.at(glide.longValue) } }
    Column(
        Modifier
            .fillMaxWidth()
            // The glow style's bar and its times lean with a drag and stretch past either end.
            .graphicsLayer { translationX = if (glow) glowLean.value else 0f },
    ) {
        ThinSlider(
            value = shown,
            drawnValue = drawn,
            onValueChange = onScrub,
            onValueChangeFinished = onScrubFinished,
            loading = loading,
            mixing = mixing,
            mixPulse = mixPulse,
            transitionWindow = transitionWindow,
            waves = accents.takeIf { waves && !glow },
            wavesPlaying = playing,
            animateWaves = !reduceAnimation,
            glow = accents.takeIf { glow },
            glowLean = glowLean.takeIf { glow && !reduceAnimation },
            squiggle = squiggleColors,
            // The plain bar wears the player's own ink, like the times and controls around it.
            activeColor = playerInk(alpha = 0.92f),
            inactiveColor = unplayedAlpha?.let { PlayerInk.copy(alpha = it) } ?: playerInk(alpha = 0.26f),
            markerColor = playerInk(alpha = 0.5f),
        )
        val onLongPress = QualityLongPress.handler
        val haptics = rememberHaptics()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // The slider's touch target extends well past the drawn bar,
                // so pull the labels back up under it.
                .offset(y = (-9).dp)
                // Held on the times or the badge: where the sound comes from.
                .then(
                    if (onLongPress == null) {
                        Modifier
                    } else {
                        Modifier.pointerInput(onLongPress) {
                            detectTapGestures(onLongPress = {
                                haptics.play(Haptic.Expand)
                                onLongPress()
                            })
                        }
                    },
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatTime((shown * durationMs).toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    color = playerInk(alpha = 0.55f),
                )
                Text(
                    text = "-" + formatTime(durationMs - (shown * durationMs).toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    color = playerInk(alpha = 0.55f),
                )
            }
            // Pinned to the box's own centre rather than squeezed into the gap
            // between the two timestamps: that gap's width changes by a digit's
            // worth every time a minute rolls over. Cross-faded with "Mixing"
            // for as long as a blend holds the bar.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 1f - mixPulse.cover },
            ) {
                centerLabel()
            }
            val mixingShown by remember { derivedStateOf { mixPulse.cover > 0f } }
            if (mixingShown) {
                MixingLabel(
                    mixPulse,
                    // Its own height, as the quality badge's (see there).
                    Modifier.align(Alignment.Center).wrapContentHeight(Alignment.CenterVertically, unbounded = true),
                )
            }
        }
    }
}

/**
 * "Mixing", in the quality badge's place while an Automix blend runs, breathing on the same
 * beat as the bar above it. Its opacity is read in a graphics layer, so the pulse redraws the
 * label every frame without recomposing it. Plain text in the badge's own type, no icon and
 * no glow: over artwork, a white haze reads as grey fog rather than light.
 */
@Composable
private fun MixingLabel(pulse: MixPulse, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    Text(
        text = stringResource(Res.string.mixing),
        modifier = modifier
            // Opens the mix view. Plain text that takes taps: no padding, no
            // ripple, so it lays out exactly as the label always did and
            // nothing around it moves when it appears.
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) {
                haptics.play(Haptic.Tap)
                MixViewRequest.open = true
            }
            .graphicsLayer { alpha = pulse.cover * pulse.alpha(1f, restShare = MIXING_LABEL_REST) },
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = (MaterialTheme.typography.labelMedium.fontSize.value + 1).sp,
        ),
        color = playerInk(alpha = 0.85f),
        maxLines = 1,
    )
}

/** The label dips only to half between beats: text fading further stops reading as a word. */
private const val MIXING_LABEL_REST = 0.5f

/**
 * The quality badge between the timestamps — "Lossless", "Hi-Res", a loading
 * shimmer while a lossless source is still being looked for.
 */
@Composable
internal fun PlaybackQualityLabel(
    song: Song,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    /** Whether the song plays now: the shimmer holds still while it is paused. */
    playing: Boolean = true,
) {
    val wifiQuality by PlayerSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by PlayerSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by PlayerSettings.meteredConnection.collectAsStateWithLifecycle()
    val nerdStats by NerdStats.current.collectAsStateWithLifecycle()
    // Whether this playback session is even asking for a lossless stream — the
    // same computation SourceResolver.requestForNow() makes, mirrored here so
    // "Loading lossless" only appears when a lossless fetch is actually in
    // flight, not on every buffering YouTube track.
    val effectiveQuality = if (metered == true) cellularQuality else wifiQuality
    // Whether a module is still racing YouTube for this exact track — see
    // [NerdStats.racingLossless]. YouTube can win that race and already be
    // playing while the module lookup is still running detached, and the badge
    // should keep saying "loading" through that stretch rather than going
    // blank only to possibly say "loading" again a moment later.
    val racingLossless by NerdStats.racingLossless.collectAsStateWithLifecycle()
    LosslessOrStats(
        isLoading = isLoading,
        stillRacing = song.videoId in racingLossless,
        losslessRequested = effectiveQuality == AudioQuality.LOSSLESS,
        effectiveQuality = effectiveQuality,
        nerdStats = nerdStats,
        modifier = modifier,
        playing = playing,
    )
}

/**
 * The measured stream as Stats for nerds words it: codec, bit depth, sample
 * rate, bitrate, channels. Null while the setting is off, and until there is
 * something measured to state. Shown by [OutputCaption] in place of the
 * output's name.
 *
 * A song change clears the measurement ([NerdStats.onTrackTransition]) and
 * the next song's comes in parts a moment later. Shown as it is, each skip
 * flashed the output's name and then a short line before the full one. So
 * the line on screen is held: a cleared measurement keeps the old line for
 * up to [NERD_STATS_HOLD_MS], and a new line replaces a shown one only
 * after it is the same for [NERD_STATS_SETTLE_MS].
 */
@Composable
internal fun rememberNerdStatsLine(): String? {
    val showNerdStats by PlayerSettings.showNerdStats.collectAsStateWithLifecycle()
    if (!showNerdStats) return null
    val nerdStats by NerdStats.current.collectAsStateWithLifecycle()
    val live = nerdStats?.describe()
    var shown by remember { mutableStateOf(live) }
    LaunchedEffect(live) {
        when {
            live == null -> {
                delay(NERD_STATS_HOLD_MS)
                shown = null
            }
            shown == null -> shown = live
            live != shown -> {
                delay(NERD_STATS_SETTLE_MS)
                shown = live
            }
        }
    }
    return shown
}

/** How long a cleared Stats for nerds line stays while the next song is measured. */
private const val NERD_STATS_HOLD_MS = 3_000L

/** How long a changed line must stay the same before it is shown. */
private const val NERD_STATS_SETTLE_MS = 400L

/**
 * The Automix half of Stats for nerds, among the controls where the volume bar
 * is: what Automix's analysis is doing. The measured stream is not here: it
 * takes the output caption's place at the foot of the player, see
 * [rememberNerdStatsLine]. Nothing at all while the setting or Automix is off.
 */
@Composable
internal fun PlayerNerdStats(song: Song, modifier: Modifier = Modifier) {
    val showNerdStats by PlayerSettings.showNerdStats.collectAsStateWithLifecycle()
    if (!showNerdStats) return
    val smartFadeOn by PlayerSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    // Only when Automix is actually switched on: otherwise this would report
    // on analysis nothing is going to use, which is noise rather than a stat.
    // Returned from rather than drawn empty, so the padding the caller gives
    // this takes no room either.
    if (!smartFadeOn) return
    val smartAnalysis by PlayerSettings.smartAnalysis.collectAsStateWithLifecycle()
    val automixDetail by PlayerSettings.automixDetail.collectAsStateWithLifecycle()
    // A party doesn't mix, and doesn't analyse for one either — see
    // [com.sudhanshu.musicpaglu.playback.CrossfadeController]. So the two flows above
    // simply stop moving there, and the stats line has to say why rather than
    // leave their last values on screen as if they still described something.
    //
    // Read off the party rather than published as a third flow: it is the same
    // fact the controller and the analyzer each read for themselves, and a
    // mirror of it could only ever disagree.
    val inParty by remember {
        PlayerPlatform.host.party.map { it.inParty }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = PlayerPlatform.host.party.value.inParty)
    // A plain white line reads fine over the usual dark tile, but a light
    // stretch of an animated cover — sky, snow, a pale sleeve — washes it out
    // entirely. The shadow costs nothing on a dark background and is what
    // keeps it legible on a bright one.
    val nerdStyle = MaterialTheme.typography.labelSmall.copy(
        shadow = Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, 1f),
            blurRadius = 4f,
        ),
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            // Both sides always named, even when they agree, so the line
            // reads the same way every time and the eye can find the half
            // it wants without re-parsing the sentence.
            text = when {
                // Ahead of the video case because it is the broader one:
                // in a party nothing is analysed for any song, video or
                // not, so naming the video limitation there would describe
                // a rule that is not the one in force.
                inParty -> stringResource(Res.string.automix_stopped_in_party)
                song.isVideoOrigin ->
                    stringResource(Res.string.automix_not_supported_video)
                // The detailed line once the controller has one: each song's
                // grid, then the planned mix — the loops and what cleared them.
                automixDetail != null -> automixDetail!!
                else -> stringResource(
                    Res.string.automix_analysis_status,
                    smartAnalysis.current.localizedLabel(),
                    smartAnalysis.next.localizedLabel(),
                )
            },
            style = nerdStyle,
            // Dim: this line describes the app rather than the audio.
            color = playerInk(alpha = 0.5f),
            // The detailed line runs long on a phone: a second line rather
            // than an ellipsis through the part that says what the mix is.
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Previous, play/pause, next.
 *
 * [compact] is the landscape player on a phone, where the portrait player's
 * 100dp play target is a third of the window's height on its own.
 */
@Composable
internal fun TransportRow(
    isPlaying: Boolean,
    /** While the stream resolves and buffers, the play glyph would be a lie. */
    isLoading: Boolean,
    /**
     * Lit whenever back has something to do — a track to step to, or enough
     * elapsed to restart this one. Faded and inert, not removed, while a party
     * host holds the controls: the transport keeps its shape either way.
     */
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean = false,
) {
    val playSize = if (compact) 58.dp else 74.dp
    val playTouch = if (compact) 76.dp else 92.dp
    val skipSize = if (compact) 44.dp else PLAYER_SKIP_ICON_SIZE
    Row(
        modifier = Modifier.fillMaxWidth(),
        // SpaceAround, not SpaceEvenly: the outer margins take half a gap, so
        // the three buttons spread a little further apart from each other.
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportGlyph(
            icon = Res.drawable.ic_player_previous,
            contentDescription = stringResource(Res.string.widget_previous),
            size = skipSize,
            touchSize = PLAYER_SKIP_TOUCH_SIZE,
            heightScale = PLAYER_SKIP_HEIGHT_SCALE,
            onClick = onPrevious,
            enabled = previousEnabled,
            haptic = Haptic.SkipPrevious,
        )
        if (isLoading) {
            // Same footprint as the play/pause target — a smaller box here
            // would shunt everything below it on every load.
            Box(Modifier.size(playTouch), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = PlayerInk,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(if (compact) 30.dp else 38.dp),
                )
            }
        } else {
            TransportGlyph(
                icon = null,
                playing = isPlaying,
                contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                size = playSize,
                touchSize = playTouch,
                onClick = onPlayPause,
                haptic = if (isPlaying) Haptic.Pause else Haptic.Resume,
            )
        }
        TransportGlyph(
            icon = Res.drawable.ic_player_next,
            contentDescription = stringResource(Res.string.widget_next),
            size = skipSize,
            touchSize = PLAYER_SKIP_TOUCH_SIZE,
            heightScale = PLAYER_SKIP_HEIGHT_SCALE,
            onClick = onNext,
            enabled = nextEnabled,
            haptic = Haptic.SkipNext,
        )
    }
}

/** The volume bar between its two speaker glyphs. */
@Composable
internal fun VolumeRow(
    /**
     * Read inside the row, so the level's tween recomposes the row alone rather
     * than the whole player around it.
     */
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = null,
            tint = playerInk(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        ThinSlider(
            value = value(),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            idleHeight = 6.dp,
            activeHeight = 10.dp,
            // The player's own ink, as the seek bar wears: it follows the
            // accent and the artwork, where the slider's stock white did not.
            activeColor = playerInk(alpha = 0.92f),
            inactiveColor = playerInk(alpha = 0.26f),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Icon(
            Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = playerInk(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Lyrics, the capsule, and the queue — the row both layouts end on.
 *
 * Lyrics and queue are the two things that are true of the player in every
 * state, so they are simply always here. Only the capsule between them swaps:
 * output and party normally, the three playback modes while the queue is up,
 * since that is when they are what you are about to reach for.
 */
@Composable
internal fun PlayerActionRow(
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    autoplayEnabled: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onOpenOutput: () -> Unit,
    onListenTogether: () -> Unit,
    /** Opens [ListenTogetherMembersSheet] rather than settings directly. */
    onOpenListenTogetherMembers: () -> Unit,
    /** Held lyrics glyph: the provider drawer. Null leaves the glyph tap-only. */
    onChooseLyricsProvider: (() -> Unit)? = null,
    /**
     * A podcast episode is playing: it has comments and no lyrics, so the
     * glyph is the bubble without its quotation marks, and [onToggleLyrics]
     * opens them.
     */
    comments: Boolean = false,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Sized for the wider of the two capsules — the three-up one — in both
        // states. Computed for whichever was on screen it would change as they
        // swap, and the lyrics and queue glyphs would slide with it.
        val widestRow = BOTTOM_ACTION_SIZE * 2 + pillWidth(3)
        val edgeInset = ((maxWidth - widestRow) / 4).coerceAtLeast(0.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = edgeInset),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomGlyph(
                icon = if (comments) BitChordIcons.Comments else BitChordIcons.LyricsQuote,
                contentDescription = stringResource(
                    when {
                        comments -> Res.string.comments
                        lyricsOpen -> Res.string.close_lyrics
                        else -> Res.string.open_lyrics
                    },
                ),
                // Lyrics and the queue are two things to show in one place, so
                // opening either closes the other; lit to say which is up.
                onClick = onToggleLyrics,
                onLongClick = onChooseLyricsProvider,
                highlighted = lyricsOpen && !comments,
            )
            // One capsule for both states, so its glass and its outline stay put
            // as the queue opens and closes; only the glyphs inside it trade
            // places, the old set fading out before the new one fades in.
            Pill(glass = LocalPlayerGlass.current) {
                BottomPillSegments(
                    queueOpen = queueOpen,
                    repeatMode = repeatMode,
                    shuffleEnabled = shuffleEnabled,
                    autoplayEnabled = autoplayEnabled,
                    onCycleRepeat = onCycleRepeat,
                    onToggleShuffle = onToggleShuffle,
                    onToggleAutoplay = onToggleAutoplay,
                    onOutput = onOpenOutput,
                    onParty = onListenTogether,
                    onOpenMembers = onOpenListenTogetherMembers,
                )
            }
            BottomGlyph(
                icon = BitChordIcons.Queue,
                contentDescription = stringResource(Res.string.up_next),
                onClick = onToggleQueue,
                highlighted = queueOpen,
                haptic = if (queueOpen) Haptic.Tap else Haptic.Expand,
            )
        }
    }
}

/**
 * Translucent circular button used for the track menu and the like control.
 *
 * [active] brightens the disc rather than only the glyph: this sits on album
 * artwork of any colour, and a white icon on a white-ish sleeve has no tint
 * change left to make. The filled heart carries the state as a shape too —
 * see [BitChordIcons.HeartFilled].
 */
@Composable
internal fun CircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    haptic: Haptic = Haptic.Tap,
    /** Draws the glyph instead of [icon] — the like heart's burst. */
    glyph: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    val discAlpha by animateFloatAsState(
        targetValue = if (active) 0.34f else 0.18f,
        label = "glyphDisc",
    )
    val glass = LocalPlayerGlass.current
    // The sleeve decides the ground, not the theme: dark ink means a bright one.
    val darkGround = !LocalPlayerInkDark.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(34.dp)
            .pressPulse(interaction, color = PlayerInk, spread = 1.7f)
            .let { sized ->
                // The app's glass when it is on, the same disc for the heart
                // and the ⋯ beside it: the filled heart says it is liked, and
                // a brighter disc under it only made the pair look mismatched.
                if (glass != null) {
                    glass.surface(
                        sized,
                        CircleShape,
                        underlay = playerControlsUnderlay,
                        darkGround = darkGround,
                        button = true,
                    )
                } else {
                    sized.clip(CircleShape).background(Color.White.copy(alpha = discAlpha))
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                haptics.play(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (glyph != null) {
            glyph()
        } else {
            Crossfade(
                targetState = icon,
                animationSpec = tween(durationMillis = 180),
                label = "playerMenuGlyph",
            ) { vector ->
                Icon(
                    imageVector = vector,
                    contentDescription = contentDescription,
                    tint = PlayerInk,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/** The player's like control: [CircleGlyph] with the animated [LikeHeart]. */
@Composable
internal fun LikeCircleGlyph(
    liked: Boolean,
    contentDescription: String,
    onToggleLike: () -> Unit,
) {
    val animation = rememberLikeAnimation()
    CircleGlyph(
        icon = if (liked) BitChordIcons.HeartFilled else BitChordIcons.Heart,
        contentDescription = contentDescription,
        onClick = {
            animation.onToggle(wasLiked = liked)
            onToggleLike()
        },
        active = liked,
        haptic = if (liked) Haptic.ToggleOff else Haptic.ToggleOn,
        glyph = {
            LikeHeart(
                liked = liked,
                animation = animation,
                tint = PlayerInk,
                size = 19.dp,
                contentDescription = contentDescription,
            )
        },
    )
}

/**
 * Transport / bottom glyphs. The circular clip belongs on the touch target,
 * never on the [Icon] — clipping the icon itself shaves the corners off wide
 * glyphs like fast-forward and the queue list.
 */
@Composable
private fun TransportGlyph(
    /** Null draws [PlayPauseGlyph] instead, folding between the two by [playing]. */
    icon: DrawableResource?,
    contentDescription: String,
    size: androidx.compose.ui.unit.Dp,
    touchSize: androidx.compose.ui.unit.Dp = size,
    onClick: () -> Unit,
    enabled: Boolean = true,
    haptic: Haptic = Haptic.Tap,
    /** Vertical squash of the glyph alone; its width and touch box are untouched. */
    heightScale: Float = 1f,
    playing: Boolean = false,
) {
    val haptics = rememberHaptics()
    // Faded rather than hidden: the row keeps its shape at the ends of a queue.
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.3f,
        label = "transportAlpha",
    )
    val interaction = remember { MutableInteractionSource() }
    if (icon == null) {
        // Play/pause, held: Audio Effects, growing out of the button (see [PlayFxButton]).
        PlayFxButton(
            enabled = enabled,
            onTap = {
                haptics.play(haptic)
                onClick()
            },
            interactionSource = interaction,
        ) { hold ->
            Box(
                modifier = Modifier
                    .size(touchSize)
                    .pressPulse(interaction, color = PlayerInk, radius = size * 0.9f)
                    .then(hold),
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseGlyph(
                    isPlaying = playing,
                    tint = playerInk(alpha = alpha),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(size),
                )
            }
        }
        return
    }
    Box(
        modifier = Modifier
            .size(touchSize)
            .pressPulse(interaction, color = PlayerInk, radius = size * 0.9f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
            ) {
                haptics.play(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (icon == null) {
            PlayPauseGlyph(
                isPlaying = playing,
                tint = playerInk(alpha = alpha),
                contentDescription = contentDescription,
                modifier = Modifier.size(size),
            )
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = playerInk(alpha = alpha),
                modifier = Modifier
                    .size(size)
                    .then(if (heightScale != 1f) Modifier.graphicsLayer { scaleY = heightScale } else Modifier),
            )
        }
    }
}

/** The skip glyphs' width, and their touch box, beside the larger play button. */
private val PLAYER_SKIP_ICON_SIZE = 53.dp
private val PLAYER_SKIP_TOUCH_SIZE = 53.dp

/**
 * The skip glyphs are drawn a little flatter than they are wide, so the pair
 * reads lower and longer next to the play button without losing any width.
 */
private const val PLAYER_SKIP_HEIGHT_SCALE = 0.85f

private val BOTTOM_ACTION_SIZE = 44.dp

/**
 * One half of the output capsule — wider than it is tall, so the capsule reads
 * as a capsule rather than as two circles that have been pushed together.
 */
// The count reserve is kept on both halves, so entering a party never makes
// the capsule lopsided or shifts the queue control beside it.
private val PILL_SEGMENT_WIDTH = 64.dp

/**
 * Segment width for the Shuffle/Repeat/Autoplay capsule, which is always
 * three icons: the two-up spacing left each glyph with room the eye read as
 * empty even at two, and a third icon at the same width just multiplied that
 * empty space instead of tightening it.
 */
private val PILL_SEGMENT_WIDTH_TRIPLE = 52.dp

/**
 * Optical sizes, not equal ones.
 *
 * Headphones is a tall, narrow glyph and Person a taller, narrower one, so
 * drawn at the same nominal size the second reads as the bigger of the two.
 * These are the numbers at which they look like a matched pair.
 */
private val PILL_HEADPHONES_SIZE = 23.dp
private val PILL_PARTY_SIZE = 22.dp

/** What a segment's glyph is drawn at when it has no optical quirk to correct. */
private val PILL_ICON_SIZE = 24.dp

/** How wide a capsule of [segments] comes out, dividers included. */
private fun pillWidth(segments: Int): Dp =
    PILL_SEGMENT_WIDTH * segments + 1.dp * (segments - 1)

/**
 * A row of controls joined into one capsule.
 *
 * The join is a hairline rather than a gap, which is what makes several
 * controls read as a single object — the shape the player uses for a set of
 * choices that all answer the same question. There are two: where the sound is
 * going, and how the queue is played.
 */
@Composable
private fun Pill(
    modifier: Modifier = Modifier,
    /** Liquid glass rather than the translucent fill, when the app has glass on. */
    glass: PlayerGlass? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .height(BOTTOM_ACTION_SIZE)
            .let { sized ->
                if (glass != null) {
                    glass.surface(
                        sized,
                        CircleShape,
                        underlay = playerControlsUnderlay,
                        darkGround = !LocalPlayerInkDark.current,
                        button = true,
                    ).clip(CircleShape)
                } else {
                    sized.clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                }
            }
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun PillDivider() {
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(PlayerInk.copy(alpha = 0.20f)),
    )
}

/**
 * The bottom capsule's three slots, in both of its states: the output, shuffle
 * and Listen Together normally (AutoPlay in Listen Together's place where that
 * button is turned off), and repeat, shuffle and AutoPlay while the queue is
 * up. Shuffle is in both and stays where it is; each other slot crossfades
 * into what replaces it, and the capsule keeps its width throughout.
 */
@Composable
private fun BottomPillSegments(
    queueOpen: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    autoplayEnabled: Boolean,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onOutput: () -> Unit,
    onParty: () -> Unit,
    onOpenMembers: () -> Unit,
) {
    val badge = rememberPartyBadge()
    val partyShown by PlayerSettings.showListenTogetherButton.collectAsStateWithLifecycle()
    // Listen Together's button is hidden only outside a party: once in one,
    // it is the way to who's in it.
    val showParty = partyShown || badge.inParty
    var iconMenuOpen by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Crossfade(targetState = queueOpen, animationSpec = tween(PILL_SWAP_MS), label = "pillFirst") { queue ->
            if (queue) {
                PillSegment(
                    icon = if (repeatMode == RepeatModes.ONE) null else BitChordIcons.Repeat,
                    label = if (repeatMode == RepeatModes.ONE) "1" else null,
                    contentDescription = when (repeatMode) {
                        RepeatModes.ONE -> stringResource(Res.string.repeat_one)
                        RepeatModes.ALL -> stringResource(Res.string.repeat_all)
                        else -> stringResource(Res.string.repeat_off)
                    },
                    onClick = onCycleRepeat,
                    highlighted = repeatMode != RepeatModes.OFF,
                    haptic = when (repeatMode) {
                        RepeatModes.OFF -> Haptic.ToggleOn
                        RepeatModes.ONE -> Haptic.ToggleOff
                        else -> Haptic.Select
                    },
                    width = PILL_SEGMENT_WIDTH_TRIPLE,
                )
            } else {
                Box {
                    PillSegment(
                        icon = rememberAudioOutputIcon(),
                        iconSize = PILL_HEADPHONES_SIZE,
                        contentDescription = stringResource(Res.string.audio_output),
                        onClick = onOutput,
                        width = PILL_SEGMENT_WIDTH_TRIPLE,
                        onLongClick = { iconMenuOpen = true },
                    )
                    OutputIconMenu(expanded = iconMenuOpen, onDismiss = { iconMenuOpen = false })
                }
            }
        }
        PillDivider()
        PillSegment(
            icon = BitChordIcons.Shuffle,
            contentDescription = stringResource(
                if (shuffleEnabled) Res.string.shuffle_on else Res.string.shuffle_off,
            ),
            onClick = onToggleShuffle,
            highlighted = shuffleEnabled,
            haptic = if (shuffleEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
            tapWindowMs = SHUFFLE_TAP_WINDOW_MS,
            width = PILL_SEGMENT_WIDTH_TRIPLE,
        )
        PillDivider()
        // AutoPlay where Listen Together's button is turned off: the same
        // button, in the same state, as the queue's, so opening the queue
        // changes nothing in this slot.
        val third = if (queueOpen || !showParty) PillThird.AUTOPLAY else PillThird.PARTY
        Crossfade(targetState = third, animationSpec = tween(PILL_SWAP_MS), label = "pillThird") { slot ->
            when (slot) {
                PillThird.AUTOPLAY -> PillSegment(
                    icon = BitChordIcons.Infinity,
                    contentDescription = stringResource(
                        if (autoplayEnabled) Res.string.autoplay_on else Res.string.autoplay_off,
                    ),
                    onClick = onToggleAutoplay,
                    highlighted = autoplayEnabled,
                    haptic = if (autoplayEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
                    tapWindowMs = AUTOPLAY_TAP_WINDOW_MS,
                    width = PILL_SEGMENT_WIDTH_TRIPLE,
                )
                PillThird.PARTY -> PillSegment(
                    icon = Icons.Rounded.Person,
                    iconSize = PILL_PARTY_SIZE,
                    contentDescription = if (badge.inParty) {
                        stringResource(Res.string.listen_together_open_count, badge.members)
                    } else {
                        stringResource(Res.string.listen_together_open)
                    },
                    onClick = if (badge.inParty) onOpenMembers else onParty,
                    highlighted = badge.inParty,
                    trailingLabel = badge.members.takeIf { badge.inParty }?.toString(),
                    width = PILL_SEGMENT_WIDTH_TRIPLE,
                )
            }
        }
    }
}

/** What the bottom capsule's third slot holds: see [BottomPillSegments]. */
private enum class PillThird { AUTOPLAY, PARTY }

/** How long a slot of the bottom capsule takes to fade into its replacement. */
private const val PILL_SWAP_MS = 240

/**
 * The icons the output that is playing can wear, from a long press on the output button.
 * "Automatic" hands it back to the icon the platform suggests. The pick is kept for that
 * device ([outputIconKey]) and shows on the button and in the output drawer alike.
 */
@Composable
private fun OutputIconMenu(expanded: Boolean, onDismiss: () -> Unit) {
    val haptics = rememberHaptics()
    val active = rememberActiveAudioOutput()
    val key = outputIconKey(active)
    val chosen by PlayerSettings.outputIcons.collectAsStateWithLifecycle()
    val current = chosen[key]
    val choose: (AudioOutputIcon?) -> Unit = { icon ->
        haptics.play(Haptic.Select)
        PlayerSettings.setOutputIcon(key, icon?.name)
        onDismiss()
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(14.dp),
        containerColor = Color(0xFF2A2A2C),
        modifier = Modifier.heightIn(max = 420.dp),
    ) {
        val automatic = stringResource(Res.string.output_icon_automatic)
        OutputIconRow(
            name = automatic,
            icon = if (active != null) outputIcon(active) else AudioOutputIcon.PHONE.vector,
            checked = current == null,
            onClick = { choose(null) },
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        AudioOutputIcon.entries.forEach { option ->
            OutputIconRow(
                name = stringResource(option.label),
                icon = option.vector,
                checked = current == option.name,
                onClick = { choose(option) },
            )
        }
    }
}

@Composable
private fun OutputIconRow(name: String, icon: ImageVector, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(name, color = Color.White, fontSize = 15.sp) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        },
        trailingIcon = {
            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                if (checked) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        },
        onClick = onClick,
    )
}

/**
 * One control inside a [Pill] — [BottomGlyph]'s twin, squared off.
 *
 * Same behaviour down to the tap window, and deliberately not the same
 * composable: a glyph's highlight is a circle sized to itself, and a segment's
 * has to fill its share of the capsule edge to edge or the join stops reading
 * as one.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PillSegment(
    contentDescription: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconSize: Dp = PILL_ICON_SIZE,
    label: String? = null,
    trailingLabel: String? = null,
    highlighted: Boolean = false,
    haptic: Haptic = Haptic.Tap,
    loading: Boolean = false,
    /** See [BottomGlyph], where the same window means the same thing. */
    tapWindowMs: Long = 0L,
    /** Per-segment override — see [OutputPartySegments]'s three-up capsule. */
    width: Dp = PILL_SEGMENT_WIDTH,
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    val lastTap = remember { mutableLongStateOf(-tapWindowMs) }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .width(width)
            .height(BOTTOM_ACTION_SIZE)
            .background(
                androidx.compose.animation.animateColorAsState(
                    targetValue = if (highlighted) PlayerInk.copy(alpha = 0.14f) else PlayerInk.copy(alpha = 0f),
                    animationSpec = tween(180),
                    label = "pillSegmentHighlight",
                ).value,
            )
            // Inside the capsule's clip, so it glows within its own segment.
            .pressPulse(interaction, color = PlayerInk)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = !loading,
                onLongClick = onLongClick?.let { longClick ->
                    {
                        haptics.play(Haptic.Tap)
                        longClick()
                    }
                },
            ) {
                val now = uptimeMillis()
                if (now - lastTap.longValue >= tapWindowMs) {
                    lastTap.longValue = now
                    haptics.play(haptic)
                    onClick()
                }
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val tint = playerInk(alpha = if (highlighted) 1f else 0.75f)
        Crossfade(
            targetState = loading,
            animationSpec = tween(durationMillis = 200),
            label = "pillSegmentLoading",
        ) { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(17.dp),
                    color = PlayerInk,
                    strokeWidth = 2.dp,
                )
            } else if (icon != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Crossfade(
                        targetState = icon,
                        animationSpec = tween(durationMillis = 200),
                        label = "pillSegmentIcon",
                    ) { currentIcon ->
                        Icon(
                            imageVector = currentIcon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                    if (trailingLabel != null) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = trailingLabel,
                            color = tint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else if (label != null) {
                Text(
                    text = label,
                    color = tint,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * The line under the transport: normally the output, and the party's name
 * whenever there is one. With Stats for nerds on, the measured stream is
 * stated here instead of the output's name (the party's name still wins).
 *
 * A party overrides the output rather than sitting beside it because the two
 * are not the same kind of fact. "Kushagra's Phone" answers which speaker in
 * this room; once there are four devices playing the same song, the room is no
 * longer what the listener is checking. The tap follows the label — whichever
 * one is on screen is the thing it opens: the party, the output drawer, or for
 * the stats the audio pipeline they are a line of.
 */
@Composable
internal fun OutputCaption(
    accountName: String?,
    onOpenOutput: () -> Unit,
    /** Who's in it, before the settings page — see [ListenTogetherMembersSheet]. */
    onOpenMembers: () -> Unit,
    /**
     * The whole chain behind the stats, when it is the stats on the line.
     * Handed where the line is on screen, for the window to grow out of.
     */
    onOpenPipeline: (Offset?) -> Unit,
    /** Whether the song plays now: the shimmer holds still while it is paused. */
    playing: Boolean = true,
) {
    val haptics = rememberHaptics()
    var captionCenter by remember { mutableStateOf<Offset?>(null) }
    val badge = rememberPartyBadge()
    val outputName = rememberAudioOutputName(accountName)
    // Not in a party: there the line names the party, not the output.
    val statsLine = rememberNerdStatsLine().takeUnless { badge.inParty }
    val outputFormat by PlayerPlatform.host.outputFormat.collectAsStateWithLifecycle()
    // The shine means one thing: the DAC has this track to itself, bit-perfect
    // or at the most the DAC can take. Anything weaker — a hi-res stream on a
    // float-capable route — still passes through Android's mixer, which may
    // resample it, so it no longer earns the same mark.
    // The host's first name, exactly as the output line already shortens the
    // account's — "Kushagra's Jam" alongside "Kushagra's Phone".
    val jamName = badge.hostFirstName
        ?.let { stringResource(Res.string.listen_together_jam, it) }
        ?: stringResource(Res.string.listen_together_jam_unnamed)
    // The line is text, not a button with a surface, so a tap shows as the
    // text itself pressing in and springing back — no ripple box around it.
    val interaction = remember { MutableInteractionSource() }
    val press = remember { Animatable(1f) }
    LaunchedEffect(interaction) {
        var pressIn: Job? = null
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> pressIn = launch {
                    press.animateTo(CAPTION_PRESSED_SCALE, tween(durationMillis = 90, easing = FastOutSlowInEasing))
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    // A quick tap lets go before the press-in is done: finish
                    // it first, or the push would not show at all.
                    val pushing = pressIn
                    launch {
                        pushing?.join()
                        press.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                    }
                }
            }
        }
    }
    val captionModifier = Modifier
        // The stats run longer than a device's name: codec, depth, rate,
        // bitrate and channels have to fit on the one line.
        .fillMaxWidth(if (statsLine != null) 0.92f else 0.65f)
        .onGloballyPositioned { captionCenter = it.boundsInWindow().center }
        // Outside the scale, so the touch area stays the full line.
        .clickable(interactionSource = interaction, indication = null) {
            haptics.play(Haptic.Tap)
            when {
                badge.inParty -> onOpenMembers()
                statsLine != null -> onOpenPipeline(captionCenter)
                else -> onOpenOutput()
            }
        }
        .graphicsLayer {
            // Read here so the spring redraws without recomposing.
            scaleX = press.value
            scaleY = press.value
        }
    if (statsLine != null) {
        Text(
            text = statsLine,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = playerInk(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = captionModifier,
        )
    } else if (!badge.inParty && (outputFormat.bitPerfect || outputFormat.dacLimited)) {
        ShimmerText(
            text = outputName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            ),
            modifier = captionModifier,
            playing = playing,
        )
    } else {
        Text(
            text = if (badge.inParty) jamName else outputName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = playerInk(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = captionModifier,
        )
    }
}

/** How far [OutputCaption] pushes in while held. */
private const val CAPTION_PRESSED_SCALE = 0.9f

/** The three fields of a party the player draws — see [OutputPartySegments]. */
private data class PartyBadge(
    val inParty: Boolean,
    val members: Int,
    val hostFirstName: String?,
)

private fun PartyUi.badge(): PartyBadge = PartyBadge(
    inParty = inParty,
    members = members.size,
    hostFirstName = members.firstOrNull(PartyMember::isHost)
        ?.displayName
        ?.trim()
        ?.split(Regex("\\s+"))
        ?.firstOrNull()
        ?.takeIf { it.isNotBlank() },
)

/**
 * Whether the host has taken control of the party this device is listening in.
 *
 * Same `distinctUntilChanged` treatment as [rememberPartyBadge], and for the
 * same reason: this answer changes about twice a party, while the state it is
 * read from is replaced every few seconds.
 *
 * @see ListenTogether.State.controlsLocked
 */
@Composable
internal fun rememberControlsLocked(): Boolean {
    val locked = remember {
        PlayerPlatform.host.party.map { it.controlsLocked }.distinctUntilChanged()
    }
    return locked
        .collectAsStateWithLifecycle(initialValue = PlayerPlatform.host.party.value.controlsLocked)
        .value
}

/**
 * [PartyBadge] as it changes, and only when it actually does.
 *
 * `distinctUntilChanged` is the point of this: the party's own state is
 * replaced on every heartbeat and every position report, none of which move any
 * of these three fields.
 */
@Composable
private fun rememberPartyBadge(): PartyBadge {
    val badges = remember {
        PlayerPlatform.host.party.map { it.badge() }.distinctUntilChanged()
    }
    return badges
        .collectAsStateWithLifecycle(initialValue = PlayerPlatform.host.party.value.badge())
        .value
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomGlyph(
    icon: ImageVector?,
    contentDescription: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    haptic: Haptic = Haptic.Tap,
    label: String? = null,
    /**
     * Shortest gap between taps that both reach [onClick]. A tap inside the
     * window of the last one is dropped whole — haptic included, so a swallowed
     * tap doesn't buzz as though something happened. The default lets every tap
     * through: only the glyphs whose work is too heavy to repeat at finger speed
     * ask for a window.
     */
    tapWindowMs: Long = 0L,
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    // Read only from the click handler, never during composition, so writing it
    // costs no recomposition. Starts a full window in the past so the first tap
    // is never the one that gets swallowed.
    val lastTap = remember { mutableLongStateOf(-tapWindowMs) }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(BOTTOM_ACTION_SIZE)
            .pressPulse(interaction, color = PlayerInk)
            // No disc behind it, lit or not: being lit is the glyph going
            // from dimmed to full white.
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onLongClick = onLongClick?.let { longClick ->
                    {
                        haptics.play(Haptic.Tap)
                        longClick()
                    }
                },
            ) {
                val now = uptimeMillis()
                if (now - lastTap.longValue >= tapWindowMs) {
                    lastTap.longValue = now
                    haptics.play(haptic)
                    onClick()
                }
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val tint = playerInk(alpha = if (highlighted) 1f else 0.75f)
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        } else if (label != null) {
            Text(
                text = label,
                color = tint,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** A credit that links somewhere, when [browseId] is known. */
internal fun Modifier.opensPage(browseId: String?, onOpen: (String) -> Unit): Modifier =
    if (browseId == null) {
        this
    } else {
        composed {
            val haptics = rememberHaptics()
            clip(LinkPressShape).clickable {
                haptics.play(Haptic.Tap)
                onOpen(browseId)
            }
        }
    }

/**
 * The press shape of anything in the player that links somewhere.
 *
 * Shared with [opensPage] so a credited name inside the artist line and a whole
 * title row above it answer a finger the same way, rather than one drawing a
 * rounded ripple and the other a square one.
 */
private val LinkPressShape = RoundedCornerShape(6.dp)

/** How fast the title/artist marquee crawls — unhurried, not a ticker. */
private const val MARQUEE_DP_PER_SEC = 26f

/** Clear air between the tail of the line and the copy chasing it round. */
private val MARQUEE_GAP = 48.dp

/** How long a line sits back at its start before the next pass — the "5 seconds" rest. */
private const val MARQUEE_REST_MS = 5_000L

/** Width of the soft edge a scrolling line melts into instead of a hard cut. */
private val MARQUEE_FADE = 14.dp

/**
 * What [marqueeEdgeFade] needs to know about the line it masks, filled in from
 * inside the clipped box once the line has been measured. Everything is read at
 * draw time, so the crawl only ever redraws the mask, never recomposes.
 */
private class MarqueeFadeState {
    var offset: () -> Float = { 0f }
    var travelPx: Int by mutableStateOf(0)
    var fadePx: Float by mutableStateOf(0f)
}

/**
 * Feathers the ends of a scrolling line rather than cutting it off sharp.
 *
 * The right edge fades whenever the line overflows, since there is always more
 * text past it. The left edge fades only once the line is moving: at rest the
 * first letters sit flush at the start and should read clearly, so the left
 * fade ramps in over the first [MARQUEE_FADE] of travel and back out over the
 * last, landing at rest with no seam when the copy snaps home.
 */
private fun Modifier.marqueeEdgeFade(state: MarqueeFadeState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val travel = state.travelPx
        if (travel <= 0) return@drawWithContent
        val w = size.width
        val edge = state.fadePx.coerceAtMost(w / 2f)
        if (edge <= 0f) return@drawWithContent
        val moved = -state.offset()
        val leftStrength = (minOf(moved, travel - moved).coerceIn(0f, edge)) / edge
        if (leftStrength > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 1f - leftStrength),
                    1f to Color.Black,
                    startX = 0f,
                    endX = edge,
                ),
                topLeft = Offset.Zero,
                size = Size(edge, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Black,
                1f to Color.Transparent,
                startX = w - edge,
                endX = w,
            ),
            topLeft = Offset(w - edge, 0f),
            size = Size(edge, size.height),
            blendMode = BlendMode.DstIn,
        )
    }

/** Artist's head start is ceded to the title when both are scrolling, so they don't start as one block. */
internal const val MARQUEE_ARTIST_STAGGER_MS = 3_000L

/**
 * A single line of text that scrolls in place, only when it is too long for
 * [modifier]'s width to show in full.
 *
 * Idle text never animates — the scroll only kicks in once measurement proves
 * an ellipsis would otherwise be needed. When it does, the line is drawn twice
 * with [MARQUEE_GAP] between the copies and the pair is crawled leftwards by
 * exactly one copy-plus-gap: the trailing copy chases the leading one in from
 * the right and lands precisely where it started, so the offset reset at the
 * end of the pass falls under a copy already in position and cannot be seen.
 * The line therefore only ever travels one way — right to left, round and back
 * to its resting place — rather than bouncing back the way it came.
 *
 * A pass is: wait [startDelayMillis] (used to stagger the artist line behind
 * the title), crawl one full loop, then rest [MARQUEE_REST_MS] at the start
 * before going again. [onOverflowChange] reports whether this line is scrolling
 * at all, so a sibling line can decide whether it needs to stagger behind it.
 *
 * With [enabled] false the line is a plain ellipsised one — no copies, no
 * animation, nothing left running off screen.
 */
@Composable
internal fun MarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    /** False holds the line where it is (lyrics or the queue up); true runs it on from there. */
    enabled: Boolean = true,
    startDelayMillis: Long = 0L,
    leading: (@Composable () -> Unit)? = null,
    onOverflowChange: (Boolean) -> Unit = {},
    /** Read each frame: true holds the line where it is, as [enabled] false does, without a recomposition. */
    paused: (() -> Boolean)? = null,
    /** Where this line's crawl is, for another copy of it to show the same place: see [MarqueeShare]. */
    share: MarqueeShare? = null,
    /** Shows [share]'s place rather than crawling of its own: the header's copy of the player's line. */
    follows: Boolean = false,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(6.dp))
        }
        val marqueeFade = remember { MarqueeFadeState() }
        BoxWithConstraints(Modifier.weight(1f, fill = false).clipToBounds().marqueeEdgeFade(marqueeFade)) {
            val maxWidthPx = constraints.maxWidth
            val layout = remember(text, style, maxWidthPx) {
                textMeasurer.measure(text = text, style = style, maxLines = 1, softWrap = false)
            }
            val overflowing = layout.size.width > maxWidthPx
            LaunchedEffect(overflowing) { onOverflowChange(overflowing) }

            // One whole copy plus the gap behind it: that is the distance at
            // which the second copy is sitting exactly where the first was.
            val travelPx = if (overflowing) {
                layout.size.width + with(density) { MARQUEE_GAP.roundToPx() }
            } else {
                0
            }

            // A new line (another song, another width) starts at its start.
            val offsetX = remember(text, travelPx) { Animatable(0f) }
            val offsetNow: () -> Float = marqueeOffset(offsetX, travelPx, share, follows)
            marqueeFade.offset = offsetNow
            marqueeFade.travelPx = travelPx
            marqueeFade.fadePx = with(density) { MARQUEE_FADE.toPx() }
            if (!follows) {
                val pxPerMs = with(density) { MARQUEE_DP_PER_SEC.dp.toPx() } / 1000f
                LaunchedEffect(offsetX, travelPx, startDelayMillis, enabled) {
                    runMarquee(offsetX, travelPx, pxPerMs, startDelayMillis) { !enabled || paused?.invoke() == true }
                }
            }

            Row(
                // Measured unbounded so the copies actually lay out at their
                // full width, wider than the clipped box around them — bounded,
                // the text is truncated during its own measurement and sliding
                // it sideways just moves an already-cut string.
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .offset { IntOffset(offsetNow().roundToInt(), 0) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarqueeLine(text = text, style = style, color = color)
                if (overflowing) {
                    Spacer(Modifier.width(MARQUEE_GAP))
                    MarqueeLine(text = text, style = style, color = color)
                }
            }
        }
    }
}

/**
 * How far along its crawl a line is, 0 at its start and 1 a whole pass on,
 * for another copy of it to stand at the same place: the header over the
 * queue, and the words on their way up to it, show the player's line where it
 * is rather than from its start. Written by the line that crawls ([MarqueeText]
 * with this as its share), read by those that follow it.
 */
@androidx.compose.runtime.Stable
internal class MarqueeShare {
    var fraction: () -> Float = { 0f }
}

/**
 * This copy's offset this frame: its own crawl's, told to [share] as a
 * fraction of the way; or, for a copy that [follows], the share's fraction of
 * its own (smaller or larger) travel.
 */
private fun marqueeOffset(own: Animatable<Float, *>, travelPx: Int, share: MarqueeShare?, follows: Boolean): () -> Float {
    if (follows && share != null) return { -marqueeFractionOf(share.fraction()) * travelPx }
    if (share != null) share.fraction = { if (travelPx > 0) (-own.value / travelPx).coerceIn(0f, 1f) else 0f }
    return { own.value }
}

/** A fraction of the crawl, kept to one pass. Pure, for the tests. */
internal fun marqueeFractionOf(fraction: Float): Float = fraction.coerceIn(0f, 1f)

/**
 * Runs a line's crawl from wherever it is: on from a place part of the way
 * through, at the crawl's own pace, rather than back to its start; held where
 * it is for as long as [hold] says so (lyrics or the queue up), and on again
 * from there. A whole pass ends where the second copy stands in the first's
 * place, rests, and starts again.
 */
private suspend fun runMarquee(
    offsetX: Animatable<Float, *>,
    travelPx: Int,
    pxPerMs: Float,
    startDelayMillis: Long,
    hold: () -> Boolean,
) = kotlinx.coroutines.coroutineScope {
    if (travelPx <= 0) return@coroutineScope
    val travel = -travelPx.toFloat()
    if (offsetX.value == 0f && !hold()) delay(startDelayMillis)
    while (true) {
        androidx.compose.runtime.snapshotFlow { hold() }.first { !it }
        val left = marqueeMillisLeft(offsetX.value, travelPx, pxPerMs)
        val pass = launch { offsetX.animateTo(travel, tween(left, easing = LinearEasing)) }
        val stop = launch {
            androidx.compose.runtime.snapshotFlow { hold() }.first { it }
            pass.cancel()
        }
        pass.join()
        stop.cancel()
        if (offsetX.value <= travel + 0.5f) {
            // Invisible: the trailing copy has arrived at the leading one's
            // starting mark, so the line is already back where this puts it.
            offsetX.snapTo(0f)
            delay(MARQUEE_REST_MS)
        }
    }
}

/** How long the rest of a pass takes from [offset] at the crawl's pace. Pure, for the tests. */
internal fun marqueeMillisLeft(offset: Float, travelPx: Int, pxPerMs: Float): Int {
    val left = (travelPx + offset).coerceAtLeast(0f)
    return (left / pxPerMs).roundToInt().coerceAtLeast(if (offset == 0f) 400 else 16)
}

/** One copy of a marquee's line, laid out at its full width rather than clipped. */
@Composable
private fun MarqueeLine(text: String, style: TextStyle, color: Color) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}

/**
 * The artist line: [MarqueeText] again, with every credited name in it tappable.
 *
 * ## Why not a scrolling row of links
 *
 * It was tried, and it is the obvious thing to reach for. It cannot be made to
 * work: a scroll state has to mutate to move the text, and every mutation
 * cancels whatever the finger was doing. With the crawl advancing the row every
 * frame, a tap that landed was a tap on whatever name the crawl had moved a name
 * into the finger's place — tapping "Blacha 2115" opened "Bedoes 2115". The
 * crawl also ran a scroll mutation per frame, which is what stopped a drag from
 * ever holding the row still.
 *
 * [MarqueeText] has neither problem, because it never scrolls anything. It
 * measures the string, draws it twice, and slides the pair with an
 * `Animatable` — no scroll state, no pointer interaction, and a tap lands on the
 * name that is under it. So this is that component, unchanged in every respect
 * that can be seen: same measurement, same clip, same two copies with the same
 * gap, same travel, same pace, same rest, same stagger, same ellipsis-free
 * clipping.
 *
 * The only difference is inside the copies, where the single line of text is now
 * the stretches [creditSegments] cut it into. The stretches are laid out back to
 * back with no gap of their own, so the line measures and draws the same; only
 * the stretches that are credited carry a tap target, and a credit with no
 * channel behind it carries none.
 */
@Composable
internal fun ArtistCreditsMarquee(
    /** The credit line as the source spelled it — this is what gets drawn. */
    text: String,
    credits: List<ArtistCredit>,
    style: TextStyle,
    color: Color,
    onOpenArtist: (browseId: String?, name: String) -> Unit,
    modifier: Modifier = Modifier,
    /** See [MarqueeText]: false holds the line where it is. */
    enabled: Boolean = true,
    startDelayMillis: Long = 0L,
    paused: (() -> Boolean)? = null,
    share: MarqueeShare? = null,
    follows: Boolean = false,
    /** Drawn after the line, outside what scrolls, like the explicit tag after a title. */
    trailing: (@Composable () -> Unit)? = null,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val segments = remember(text, credits) { creditSegments(text, credits) }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val marqueeFade = remember { MarqueeFadeState() }
        BoxWithConstraints(Modifier.weight(1f, fill = false).clipToBounds().marqueeEdgeFade(marqueeFade)) {
            val maxWidthPx = constraints.maxWidth
            // Measured as one string, exactly as the single-line version measured
            // it, so the line starts crawling at the same moment and travels the
            // same distance.
            val layout = remember(text, style, maxWidthPx) {
                textMeasurer.measure(text = text, style = style, maxLines = 1, softWrap = false)
            }
            val overflowing = layout.size.width > maxWidthPx
            val travelPx = if (overflowing) {
                layout.size.width + with(density) { MARQUEE_GAP.roundToPx() }
            } else {
                0
            }

            val offsetX = remember(text, travelPx) { Animatable(0f) }
            val offsetNow: () -> Float = marqueeOffset(offsetX, travelPx, share, follows)
            marqueeFade.offset = offsetNow
            marqueeFade.travelPx = travelPx
            marqueeFade.fadePx = with(density) { MARQUEE_FADE.toPx() }
            if (!follows) {
                val pxPerMs = with(density) { MARQUEE_DP_PER_SEC.dp.toPx() } / 1000f
                LaunchedEffect(offsetX, travelPx, startDelayMillis, enabled) {
                    runMarquee(offsetX, travelPx, pxPerMs, startDelayMillis) { !enabled || paused?.invoke() == true }
                }
            }

            Row(
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .offset { IntOffset(offsetNow().roundToInt(), 0) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreditLine(segments = segments, style = style, color = color, onOpenArtist = onOpenArtist)
                if (overflowing) {
                    Spacer(Modifier.width(MARQUEE_GAP))
                    CreditLine(segments = segments, style = style, color = color, onOpenArtist = onOpenArtist)
                }
            }
        }
        trailing?.invoke()
    }
}

/**
 * One copy of the credit line: its stretches laid end to end, each credited one
 * tappable.
 *
 * No padding and no gap around a name, because any air of the project's own
 * would be air the single-line version never had — a name's tap target is its
 * glyphs, which is what the title above it does too.
 */
@Composable
private fun CreditLine(
    segments: List<CreditSegment>,
    style: TextStyle,
    color: Color,
    onOpenArtist: (browseId: String?, name: String) -> Unit,
) {
    val haptics = rememberHaptics()
    segments.forEach { segment ->
        val credit = segment.credit
        Text(
            text = segment.text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = if (credit == null) {
                Modifier
            } else {
                Modifier
                    // The same shape a whole linked row presses with, so a name
                    // answers a finger the way the title above it does.
                    .clip(LinkPressShape)
                    // Tappable even with no channel behind it. YouTube links the
                    // credited artists inconsistently — the same album leaves
                    // one name linked and another not — so a name without an id
                    // is a name the reader still expects to be able to open, and
                    // the host resolves it by asking for that exact name and
                    // opening only what answers to it exactly.
                    .clickable {
                        haptics.play(Haptic.Tap)
                        onOpenArtist(credit.browseId, credit.name)
                    }
            },
        )
    }
}

/** The small "E" pill for explicit tracks, kept outside the scrolling text. */
@Composable
internal fun ExplicitBadge(color: Color) {
    Text(
        text = "E",
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
            .padding(horizontal = 3.dp),
    )
}

/**
 * Measure a child wider than its slot by [gutter] on each side and place it back
 * over that margin, still reporting the original width to the parent.
 *
 * The lists are the only things in the player you can scroll, and the side
 * padding left a strip of bare sheet down each edge. A finger that drifted into
 * one scrolled nothing and closed the player instead. Matching content padding
 * puts every row back exactly where it was drawn, so this is invisible.
 */
internal fun Modifier.bleedHorizontally(gutter: Dp): Modifier = layout { measurable, constraints ->
    val extra = gutter.roundToPx() * 2
    val widened = if (constraints.hasBoundedWidth) {
        constraints.copy(
            minWidth = constraints.minWidth + extra,
            maxWidth = constraints.maxWidth + extra,
        )
    } else {
        constraints
    }
    val placeable = measurable.measure(widened)
    val width = (placeable.width - extra).coerceAtLeast(0)
    layout(width, placeable.height) {
        placeable.place(-(placeable.width - width) / 2, 0)
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
    return "%d:%02d".format(Locale.ROOT, minutes, seconds)
}

/**
 * The gap between the two timestamps under the seek bar: just the "Lossless"
 * badge when one applies, and nothing otherwise. The stats line that used to
 * fall back to lives inside the sleeve now (see the bottom-centre overlay on
 * the artwork Box above), so there is no tap here to swap it in — the two say
 * the same thing at different resolutions, both read off the stream being
 * decoded rather than off what a source offered to send.
 */
@Composable
private fun LosslessOrStats(
    isLoading: Boolean,
    stillRacing: Boolean,
    losslessRequested: Boolean,
    effectiveQuality: AudioQuality,
    nerdStats: NerdStats.Snapshot?,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
) {
    val badge = when {
        // Still resolving — either the player itself is buffering, or a
        // module is still racing YouTube for this track in the background
        // (see [NerdStats.racingLossless]) even though YouTube already won
        // and is audible. Either way nothing measured yet to confirm with,
        // so this is a statement of intent, not a result — no shimmer, so
        // it never reads as "confirmed" before it is.
        // [stillRacing] on its own, not gated on the lossless preference: a
        // module outranks YouTube on the strength of the source order alone,
        // so the lookup runs — and can come back lossless — with that switch
        // off. Gating this on it left the badge blank through the wait and
        // then jumped straight to "Hi-Res Lossless".
        // The [isLoading] half is gated on `nerdStats == null` rather than
        // `nerdStats?.isLossless != true`: `isLoading` is just
        // `STATE_BUFFERING`, which a seek trips for a track whose quality
        // question was already settled — swallowing back into cache still
        // rebuffers. Gating on `!= true` read that rebuffer as "resolving"
        // again and flashed "Upgrading Quality" over a track already known
        // to be, say, Hi-Quality with no lossless copy anywhere. Once
        // [nerdStats] exists there is something measured to show instead, so
        // only a genuinely unmeasured track — or a real race via
        // [stillRacing] — earns this label.
        (stillRacing && nerdStats?.isLossless != true) ||
            (isLoading && losslessRequested && nerdStats == null) ->
            // What is already true, ahead of what is still being looked for.
            // A race running over JioSaavn's 320kbps AAC and one running over
            // YouTube's 160kbps Opus were both drawn as a bare "Upgrading
            // Quality", which reads as "this is not good yet" — wrong on the
            // first, where the track is already at the top of what lossy gets
            // and the search is only chasing a lossless copy that may not
            // exist. Naming the floor first makes the label describe a track
            // rather than a wait.
            //
            // Decided on [NerdStats.Snapshot.isHiQuality] rather than on which
            // source won, for the reason that property already gives: a
            // 320kbps stream is a 320kbps stream wherever it came from. It is
            // read off the stream rather than off what the module offered, so
            // a JioSaavn AAC qualifies once its container has stated its rate;
            // YouTube's Opus sits under the threshold and keeps the plain
            // label it had.
            if (nerdStats?.isHiQuality == true) QualityBadge.HIGH_UPGRADING else QualityBadge.UPGRADING
        // Same line Tidal, Qobuz and Apple Music draw it at — see
        // [NerdStats.Snapshot.isHiRes].
        nerdStats?.isLossless == true ->
            if (nerdStats.isHiRes) QualityBadge.HI_RES_LOSSLESS else QualityBadge.LOSSLESS
        nerdStats?.isDolbyAtmos == true -> QualityBadge.DOLBY_ATMOS
        // Lossy, but the good end of lossy — a module's 320kbps tier, which
        // for a great many tracks is the best copy that exists anywhere the
        // app can reach. See [NerdStats.Snapshot.isHiQuality].
        nerdStats?.isHiQuality == true -> QualityBadge.HIGH
        effectiveQuality == AudioQuality.LOW && nerdStats?.isLowQuality == true -> QualityBadge.DATA_SAVER
        effectiveQuality == AudioQuality.MEDIUM && nerdStats?.isMediumQuality == true -> QualityBadge.MEDIUM
        else -> null
    }
    // A badge is put up at once, but taken down only once it has stayed gone
    // for a moment. The upgrade's end is two steps — the race is cleared, then
    // the new copy's stats land — and between them there is a frame or two
    // with nothing to say. Taking the badge down for that gap is what made
    // "Upgrading quality" vanish and "High quality" pop in after it, rather
    // than the one replacing the other.
    var shown by remember { mutableStateOf(badge) }
    LaunchedEffect(badge) {
        if (badge == null) delay(BADGE_GONE_GRACE_MS)
        shown = badge
    }
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    AnimatedContent(
        targetState = shown,
        // Its own height, not the timestamps' row it is centred on: a size up
        // from them, held to their height it lost the feet of g, q and y.
        modifier = modifier.wrapContentHeight(Alignment.CenterVertically, unbounded = true),
        contentAlignment = Alignment.Center,
        transitionSpec = {
            // The old label is gone before the new one shows: faded across
            // each other, the two words were read on top of one another.
            val half = BADGE_SWAP_MS / 2
            (if (reduceAnimation) {
                fadeIn(tween(half, delayMillis = half)) togetherWith fadeOut(tween(half))
            } else {
                // The old label leaves to the left as the new one arrives from
                // the right, so a change reads as the next step rather than a
                // flicker. Half the label's own width, so the travel stays
                // inside the gap between the timestamps.
                (slideInHorizontally(tween(BADGE_SWAP_MS)) { it / 2 } + fadeIn(tween(half, delayMillis = half))) togetherWith
                    (slideOutHorizontally(tween(BADGE_SWAP_MS)) { -it / 2 } + fadeOut(tween(half)))
            }) using SizeTransform(clip = false)
        },
        label = "qualityBadge",
    ) { target ->
        if (target != null) QualityBadgeLabel(target, playing)
    }
}

/**
 * What the badge under the seek bar can say. Kept as a state of its own, not
 * a string, so the swap animation can tell one label from the next — and so a
 * recomposition that lands on the same label doesn't count as a change.
 */
private enum class QualityBadge {
    UPGRADING, HIGH_UPGRADING, HI_RES_LOSSLESS, LOSSLESS, DOLBY_ATMOS, HIGH, DATA_SAVER, MEDIUM,
}

@Composable
private fun QualityBadgeLabel(badge: QualityBadge, playing: Boolean) {
    when (badge) {
        QualityBadge.UPGRADING, QualityBadge.HIGH_UPGRADING -> LosslessLabel(
            text = stringResource(
                if (badge == QualityBadge.HIGH_UPGRADING) Res.string.high_quality_upgrading else Res.string.upgrading_quality,
            ),
            // The lossless wave: what is being looked for, not what is playing.
            iconPainter = painterResource(Res.drawable.ic_lossless),
            animated = false,
            // Breathes for as long as the search runs: a wait, not a result,
            // and the one badge state that is still going to change.
            pulsing = true,
        )
        QualityBadge.HI_RES_LOSSLESS, QualityBadge.LOSSLESS -> LosslessLabel(
            text = stringResource(
                if (badge == QualityBadge.HI_RES_LOSSLESS) Res.string.hi_res_lossless else Res.string.lossless,
            ),
            iconPainter = painterResource(Res.drawable.ic_lossless),
            // Shimmer is reserved for the thing that was asked for and
            // confirmed. It is what makes the badge read as an achievement
            // rather than a label, which only one of these two is.
            animated = true,
            playing = playing,
        )
        QualityBadge.DOLBY_ATMOS -> LosslessLabel(
            text = "Dolby Atmos",
            iconPainter = painterResource(Res.drawable.ic_dolby_atmos),
            animated = true,
            playing = playing,
        )
        QualityBadge.HIGH -> LosslessLabel(text = stringResource(Res.string.high_quality), animated = false)
        QualityBadge.DATA_SAVER -> LosslessLabel(text = stringResource(Res.string.data_saver), animated = false)
        QualityBadge.MEDIUM -> LosslessLabel(text = stringResource(Res.string.medium_quality), animated = false)
    }
}

/** How long the badge waits on an empty state before taking itself down. */
private const val BADGE_GONE_GRACE_MS = 600L

/** One label leaving and the next arriving. */
private const val BADGE_SWAP_MS = 350

/** How far "Upgrading quality" dips, and how long each half of a breath takes. */
private const val UPGRADING_PULSE_LOW = 0.4f
private const val UPGRADING_PULSE_MS = 900

/**
 * A quality glyph ahead of the status label: the lossless wave for lossless
 * and the search for it, the Dolby double-D, and headphones for the lossy
 * tiers — the same glyphs the source badges in search draw.
 */
@Composable
private fun LosslessLabel(
    text: String,
    animated: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Headphones,
    iconPainter: Painter? = null,
    /** Fades the whole label in and out, for a state that is still in progress. */
    pulsing: Boolean = false,
    /** Whether the song plays now: the shimmer holds still while it is paused. */
    playing: Boolean = true,
) {
    // Only while asked for, and not at all under "Reduce animation": the
    // label then just holds still, which says "waiting" well enough. Not
    // while the app is in the background either: nobody sees the pulse then.
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val foreground = rememberIsForeground()
    val pulse = if (pulsing && !reduceAnimation && foreground) {
        rememberInfiniteTransition(label = "upgradingPulse").animateFloat(
            initialValue = 1f,
            targetValue = UPGRADING_PULSE_LOW,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = UPGRADING_PULSE_MS, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "upgradingPulseAlpha",
        )
    } else {
        null
    }
    Row(
        // Read in the layer, so a frame of the pulse is a redraw of this one
        // label — no recomposition, no relayout.
        modifier = modifier.graphicsLayer {
            alpha = pulse?.value ?: 1f
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = playerInk(alpha = if (animated) 0.7f else 0.45f)
        if (iconPainter != null) {
            // At the drawable's own size — the wave is wide, the double-D
            // nearly square, and one box squashed one of them.
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = tint,
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        if (animated) {
            ShimmerText(text = text, playing = playing)
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (MaterialTheme.typography.labelMedium.fontSize.value + 1).sp,
                ),
                color = playerInk(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The band held off the text's left edge, where the sweep starts. */
private val SHIMMER_AT_REST: State<Float> = mutableStateOf(0f)

/**
 * "Lossless", with a highlight band sweeping left to right across it every
 * three seconds — confirmed, not just claimed, so it's worth the shine.
 *
 * The band's width is measured off the text itself via [onSizeChanged]
 * rather than assumed, so the sweep always clears the word fully at both
 * ends instead of being sized for whatever length happened to be typical.
 *
 * [style] and [baseAlpha] default to the quality badge's own look; the output
 * caption under the transport passes its own so the same sweep can run across
 * a differently-sized, centred line without the badge's styling leaking in.
 */
@Composable
private fun ShimmerText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = (MaterialTheme.typography.labelMedium.fontSize.value + 1).sp,
    ),
    baseAlpha: Float = 0.55f,
    /** Whether the song plays now: the band holds still while it is paused. */
    playing: Boolean = true,
) {
    // The sweep runs only while the song plays, the app is in front and
    // "Reduce animation" is off. Otherwise the band holds off the text, so
    // the word shows in its plain base colour and no frame is drawn.
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val sweeping = playing && !reduceAnimation && rememberIsForeground()
    val progress: State<Float> = if (sweeping) {
        rememberInfiniteTransition(label = "lossless-shimmer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "lossless-shimmer-progress",
        )
    } else {
        SHIMMER_AT_REST
    }
    // The player's ink, not plain white, so the badge picks up the same accent
    // cast as the controls around it.
    val ink = PlayerInk
    val baseColor = ink.copy(alpha = baseAlpha)
    // The glyphs are laid out and drawn once, in plain white, and the moving
    // band is painted over them in the draw phase with SrcIn — which keeps the
    // glyphs' coverage and takes the gradient's colour, the same pixels a
    // brush in the text style draws. As a brush the band was part of the
    // style, so every frame of the sweep recomposed the text for the whole
    // length of a lossless track.
    Text(
        text = text,
        style = style,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val width = size.width
                val band = width * 0.6f
                val center = -band + progress.value * (width + 2 * band)
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(0f to baseColor, 0.5f to ink, 1f to baseColor),
                        start = Offset(center - band, 0f),
                        end = Offset(center + band, 0f),
                    ),
                    blendMode = BlendMode.SrcIn,
                )
            },
    )
}

/**
 * "FLAC · 24-bit · 96.0 kHz · 4608 kbps · Stereo" — whichever of those the
 * player has actually reported. A figure it hasn't is dropped rather than
 * filled in, so a short line means little was known, never that something was
 * invented.
 *
 * Bitrate is stated for a lossless stream too, and is the rate its samples
 * decode to — 1411 for 16-bit/44.1kHz, 4608 for 24-bit/96kHz. It is the same
 * figure Tidal, Qobuz and Apple Music print next to a lossless track, and the
 * one a listener can carry from track to track; a FLAC's compressed rate
 * cannot, because it says more about how compressible that recording was than
 * about the copy being played.
 */
@Composable
private fun NerdStats.Snapshot.describe(): String? {
    val parts = buildList {
        codecLabel(mimeType)?.let(::add)
        bitDepth?.let { add(stringResource(Res.string.bit_depth, it)) }
        sampleRateHz?.let { add(NerdStats.megahertzLabel(it) ?: "%.1f kHz".format(Locale.ROOT, it / 1000f)) }
        bitrateKbps?.let { add("$it kbps") }
        channels?.let {
            add(
                when (it) {
                    1 -> stringResource(Res.string.mono)
                    2 -> stringResource(Res.string.stereo)
                    else -> stringResource(Res.string.channel_count, it)
                },
            )
        }
    }
    return parts.joinToString(" · ").takeIf { it.isNotEmpty() }
}

/** The codec under its usual name rather than its MIME type. */
private fun codecLabel(mimeType: String?): String? = when {
    mimeType == null -> null
    mimeType.endsWith("opus") -> "Opus"
    mimeType.endsWith("mp4a-latm") -> "AAC"
    mimeType.endsWith("vorbis") -> "Vorbis"
    mimeType.endsWith("mpeg") -> "MP3"
    mimeType.endsWith("flac") -> "FLAC"
    mimeType.endsWith("alac") -> "ALAC"
    else -> mimeType.substringAfter('/').uppercase(Locale.ROOT)
}

/** Wording for the stats line; see [TrackAnalysisState]. */
@Composable
private fun TrackAnalysisState.localizedLabel(): String = when (this) {
    TrackAnalysisState.ANALYSED -> stringResource(Res.string.analysis_complete)
    TrackAnalysisState.REFINING -> stringResource(Res.string.analysis_refining)
    TrackAnalysisState.ANALYSING -> stringResource(Res.string.analysis_in_progress)
    TrackAnalysisState.WAITING -> stringResource(Res.string.waiting)
    TrackAnalysisState.FAILED -> stringResource(Res.string.failed)
}
