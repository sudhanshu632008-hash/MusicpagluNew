package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.AudioFx
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.screens.SegmentedControl
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * One visit to Audio Effects: what was set when it opened ([before], with its
 * two switches), what it is set to now ([draft], heard at once through
 * [preview]), and the one place it ends: [save] keeps the draft and both
 * switches, [dismiss] puts back what was there (switches included). [reset]
 * is all of it to normal, still a draft until saved, the switches as they are.
 *
 * - [lock]: always apply to this song (its own effects, kept per song).
 * - [chain]: keep between songs (the effects carry on to the next ones).
 */
class AudioFxSession(
    private val before: AudioFx,
    chainBefore: Boolean,
    lockBefore: Boolean,
    private val preview: (AudioFx) -> Unit,
    /** Keeps the draft with the chain and the lock: see [com.sudhanshu.musicpaglu.data.settings.AppSettings.saveAudioFx]. */
    private val keep: (fx: AudioFx, chain: Boolean, lock: Boolean) -> Unit,
) {
    var draft by mutableStateOf(before)
        private set
    var lock by mutableStateOf(lockBefore)
        private set
    var chain by mutableStateOf(chainBefore)
        private set

    fun change(fx: AudioFx) {
        if (fx == draft) return
        draft = fx
        preview(fx)
    }

    fun toggleLock() {
        lock = !lock
    }

    fun toggleChain() {
        chain = !chain
    }

    fun reset() = change(AudioFx.NORMAL)

    fun save() = keep(draft, chain, lock)

    fun dismiss() = preview(before)
}

/**
 * Audio Effects: the window a hold on the player's Play button (or the
 * player's ⋯ menu) opens. [open] with where the button is on screen, for the
 * window to grow out of it and shrink back into it.
 */
object AudioEffects {
    var session by mutableStateOf<AudioFxSession?>(null)
        private set
    var visible by mutableStateOf(false)
        private set
    var anchor by mutableStateOf<Rect?>(null)
        private set

    fun open(from: Rect?) {
        if (visible) return
        anchor = from
        // The song playing as the window opens: whose lock it shows and saves.
        val songId = com.sudhanshu.musicpaglu.data.settings.SongAudioFx.playingId
        session = AudioFxSession(
            before = AppSettings.audioFx(),
            chainBefore = AppSettings.playbackFxChain.value,
            lockBefore = com.sudhanshu.musicpaglu.data.settings.SongAudioFx.of(songId) != null,
            preview = AppSettings::previewAudioFx,
            keep = { fx, chain, lock -> AppSettings.saveAudioFx(fx, chain, lock, songId) },
        )
        visible = true
    }

    /** Closes, keeping the draft when [saved], else putting back what was there. */
    fun close(saved: Boolean) {
        val now = session ?: return
        if (!visible) return
        if (saved) now.save() else now.dismiss()
        visible = false
    }

    internal fun gone() {
        if (!visible) session = null
    }

    /** Hands the player's Play button the way here. */
    fun install() {
        com.sudhanshu.musicpaglu.ui.player.PlayFx.openWindow = { open(it) }
    }
}

/**
 * [AudioEffectsWindow] as [AudioEffects] has it: drawn over everything, the
 * player included. It is opened from the player (its Play button, or a row in
 * its "…" menu), so it wears the player's style as that menu does, not the
 * app's: Settings' player style (Glass, Frost or Solid, or the app's), and
 * the Material You player's accent fill.
 */
@Composable
fun AudioEffectsHost(hazeState: HazeState) {
    val session = AudioEffects.session ?: return
    CompositionLocalProvider(
        LocalStyleOverride provides playerStyle(),
        LocalMenuFill provides com.sudhanshu.musicpaglu.ui.player.materialYouMenuFill(),
    ) {
        AudioEffectsWindow(session, AudioEffects.visible, AudioEffects.anchor, hazeState)
    }
}

/**
 * The window: grows out of the Play button ([anchor], on screen) on a spring
 * with its corners easing from round to the window's own, the page dimming
 * behind, its lines coming in one after another; shrinks back into the button
 * on Save, a tap outside or back (a predictive back swipe draws it toward the
 * button as it goes). In the Google theme Material 3's look in the page's (or
 * song's) colours, with Save in the second accent; elsewhere the app style's
 * glass, frost or solid.
 */
@Composable
private fun AudioEffectsWindow(session: AudioFxSession, visible: Boolean, anchor: Rect?, hazeState: HazeState) {
    val reduceMotion = AppSettings.reduceAnimation.collectAsStateWithLifecycle().value
    val haptics = rememberHaptics()
    val progress = remember { Animatable(0f) }
    val back = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(visible) {
        if (visible) {
            progress.animateTo(1f, if (reduceMotion) tween(160) else spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow))
        } else {
            progress.animateTo(0f, if (reduceMotion) tween(140) else tween(220))
            back.snapTo(0f)
            AudioEffects.gone()
        }
    }
    PredictiveBackHandler(enabled = visible) { events ->
        try {
            events.collect { back.snapTo(it.progress) }
            AudioEffects.close(saved = false)
        } catch (cancelled: CancellationException) {
            scope.launch { back.animateTo(0f, spring()) }
            throw cancelled
        }
    }

    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val google = googleTheme()
    val menuAccent = menuFill()?.copy(alpha = 1f)
    // The Material You player's accent fill (see [AudioEffectsHost]), as its "…" menu has it.
    val playerFill = LocalMenuFill.current?.copy(alpha = 1f)
    val second = if (playerFill != null) com.sudhanshu.musicpaglu.ui.player.materialYouSecondaryFor(playerFill) else null
    val accent = (com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current ?: scheme.primary).copy(alpha = 1f)
    // The accent window, its grouped lines and Material's bars are the
    // Material You player's own; the Apple Music and YT Music players keep
    // their style's plain window and their own bars (see [FxBars]).
    val windowFill = playerFill
    val accentLook = windowFill != null
    val layout = AppSettings.playerLayout.collectAsStateWithLifecycle().value
    val bars = when (layout) {
        com.sudhanshu.musicpaglu.data.settings.PlayerLayout.MATERIAL_YOU -> FxBars.MATERIAL
        com.sudhanshu.musicpaglu.data.settings.PlayerLayout.APPLE_MUSIC -> FxBars.APPLE
        else -> FxBars.YT
    }
    val ink = windowFill?.let { remember(it) { tonalInk(it) } } ?: popupContentColor()
    val lineFill = windowFill?.let { remember(it, dark) { lerp(it, if (dark) Color.Black else Color.White, 0.22f) } }
    val active = if (accentLook) (second ?: accent) else accent
    val saveFill = if (accentLook) (second ?: accent) else accent
    val saveInk = remember(saveFill) { tonalInk(saveFill) }

    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val shape = RoundedCornerShape(28.dp)
    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionOnScreen() },
        content = {
            // The page behind, dimmed; a tap on it puts things back as they were.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) * (1f - 0.4f * back.value) }
                    .background(if (dark) Color.Black.copy(alpha = 0.48f) else Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = visible,
                    ) { AudioEffects.close(saved = false) },
            )
            Box(
                Modifier
                    .graphicsLayer {
                        val p = progress.value
                        val shrink = 1f - 0.12f * back.value
                        alpha = p.coerceIn(0f, 1f)
                        if (!reduceMotion) {
                            scaleX = (0.25f + 0.75f * p) * shrink
                            scaleY = (0.25f + 0.75f * p) * shrink
                        }
                        transformOrigin = AudioEffectsOrigin.value
                        // Rounder while small, as the button it came out of.
                        this.shape = RoundedCornerShape(lerpDp(48f, 28f, p.coerceIn(0f, 1f)).dp)
                        clip = true
                    }
                    .clip(shape)
                    .then(if (windowFill != null) Modifier.background(windowFill) else Modifier.popupSurface(shape, hazeState))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = visible) {},
            ) {
                CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink, LocalFxBars provides bars) {
                    AudioEffectsBody(
                        session = session,
                        visible = visible,
                        ink = ink,
                        lineFill = lineFill,
                        active = active,
                        saveFill = saveFill,
                        saveInk = saveInk,
                        reduceMotion = reduceMotion,
                        onSaved = {
                            haptics.play(Haptic.Select)
                            AudioEffects.close(saved = true)
                        },
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 16.dp.roundToPx()
        val scrim = measurables[0].measure(Constraints.fixed(width, height))
        val cardWidth = minOf(width - margin * 2, 420.dp.roundToPx())
        val card = measurables[1].measure(
            Constraints(minWidth = cardWidth, maxWidth = cardWidth, maxHeight = (height - margin * 4).coerceAtLeast(1)),
        )
        // Over the button where there is room, centred on it, kept on screen.
        val local = anchor?.let { Rect(it.topLeft - origin, it.size) }
        val centreX = local?.center?.x ?: (width / 2f)
        val x = (centreX - card.width / 2f).roundToInt().coerceIn(margin, (width - margin - card.width).coerceAtLeast(margin))
        val y = when {
            local == null -> (height - card.height) / 2
            local.top - margin - card.height >= margin * 2 -> (local.top - margin - card.height).roundToInt()
            else -> ((height - card.height) / 2).coerceAtLeast(margin)
        }.coerceIn(margin, (height - margin - card.height).coerceAtLeast(margin))
        // Grows out of the button: its centre, in the card's own terms.
        AudioEffectsOrigin.value = if (local != null && card.width > 0 && card.height > 0) {
            TransformOrigin(
                ((local.center.x - x) / card.width).coerceIn(-0.5f, 1.5f),
                ((local.center.y - y) / card.height).coerceIn(-0.5f, 1.5f),
            )
        } else {
            TransformOrigin(0.5f, 1f)
        }
        layout(width, height) {
            scrim.place(0, 0)
            card.place(x, y)
        }
    }
}

/** Where the window grows from, worked out by its layout and read by its draw. */
private object AudioEffectsOrigin {
    var value = TransformOrigin.Center
}

private fun lerpDp(from: Float, to: Float, t: Float): Float = from + (to - from) * t

@Composable
private fun AudioEffectsBody(
    session: AudioFxSession,
    visible: Boolean,
    ink: Color,
    lineFill: Color?,
    active: Color,
    saveFill: Color,
    saveInk: Color,
    reduceMotion: Boolean,
    onSaved: () -> Unit,
) {
    val fx = session.draft
    var saving by remember { mutableStateOf(false) }
    val bitPerfect = AppSettings.bitPerfectMode.collectAsStateWithLifecycle().value != com.sudhanshu.musicpaglu.data.settings.BitPerfectMode.OFF
    Column(Modifier.padding(top = 20.dp, bottom = 16.dp)) {
        AudioEffectsHeader(session.lock, session.chain, ink, active, reduceMotion, session::toggleLock, session::toggleChain)
        if (bitPerfect) {
            Text(
                stringResource(R.string.fx_not_on_output),
                color = ink.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StaggeredLine(0, visible, reduceMotion) {
                FxLine(lineFill) {
                    FxSliderRow(
                        title = stringResource(R.string.fx_speed),
                        value = AudioFx.speedText(fx.speed),
                        position = fx.speed,
                        range = AudioFx.MIN_SPEED..AudioFx.MAX_SPEED,
                        steps = ((AudioFx.MAX_SPEED - AudioFx.MIN_SPEED) / AudioFx.SPEED_STEP).roundToInt() - 1,
                        neutral = 1f,
                        ink = ink,
                        active = active,
                    ) { session.change(fx.copy(speed = AudioFx.snapSpeed(it))) }
                    Spacer(Modifier.height(10.dp))
                    SegmentedControl(
                        options = listOf(stringResource(R.string.fx_normal), stringResource(R.string.fx_pitch_shifted)),
                        selectedIndex = if (fx.pitchShift) 1 else 0,
                        onSelect = { session.change(fx.copy(pitchShift = it == 1)) },
                    )
                }
            }
            StaggeredLine(1, visible, reduceMotion) {
                FxLine(lineFill) {
                    FxSliderRow(
                        title = stringResource(R.string.fx_reverb),
                        value = percentText(fx.reverb),
                        position = fx.reverb.toFloat(),
                        range = 0f..100f,
                        steps = 100 / AudioFx.REVERB_STEP - 1,
                        neutral = 0f,
                        ink = ink,
                        active = active,
                    ) { session.change(fx.copy(reverb = AudioFx.snapStep(it, AudioFx.REVERB_STEP))) }
                }
            }
            StaggeredLine(2, visible, reduceMotion) {
                FxLine(lineFill) {
                    FxSliderRow(
                        title = stringResource(R.string.fx_muffle),
                        value = if (fx.muffle == 0) stringResource(R.string.off) else muffleText(fx.muffle),
                        position = fx.muffle.toFloat(),
                        range = 0f..100f,
                        steps = 100 / AudioFx.MUFFLE_STEP - 1,
                        neutral = 0f,
                        ink = ink,
                        active = active,
                    ) { session.change(fx.copy(muffle = AudioFx.snapStep(it, AudioFx.MUFFLE_STEP))) }
                }
            }
            StaggeredLine(3, visible, reduceMotion) {
                FxLine(lineFill) {
                    FxSliderRow(
                        title = stringResource(R.string.fx_circle),
                        value = if (fx.circle == 0) stringResource(R.string.off) else circleText(fx.circle),
                        position = fx.circle.toFloat(),
                        range = 0f..100f,
                        steps = 100 / AudioFx.CIRCLE_STEP - 1,
                        neutral = 0f,
                        ink = ink,
                        active = active,
                    ) { session.change(fx.copy(circle = AudioFx.snapStep(it, AudioFx.CIRCLE_STEP))) }
                }
            }
        }
        StaggeredLine(4, visible, reduceMotion) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PressBounce(onClick = { session.reset() }, enabled = !fx.isNormal) { pressedScale ->
                    Text(
                        stringResource(R.string.fx_reset),
                        color = ink.copy(alpha = if (fx.isNormal) 0.4f else 1f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .graphicsLayer { scaleX = pressedScale(); scaleY = pressedScale() }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                PressBounce(
                    onClick = {
                        if (!saving) saving = true
                    },
                    enabled = visible && !saving,
                ) { pressedScale ->
                    Box(
                        Modifier
                            .graphicsLayer { scaleX = pressedScale(); scaleY = pressedScale() }
                            .clip(CircleShape)
                            .background(saveFill)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = saving,
                            transitionSpec = {
                                (fadeIn(tween(160)) + scaleIn(initialScale = 0.6f)) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.6f))
                            },
                            label = "fxSave",
                        ) { done ->
                            if (done) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = saveInk, modifier = Modifier.padding(vertical = 12.dp).size(24.dp))
                            } else {
                                Text(
                                    stringResource(R.string.save),
                                    color = saveInk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(vertical = 13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    // Save: the check, a beat, then the window goes back into the button.
    LaunchedEffect(saving) {
        if (!saving) return@LaunchedEffect
        delay(if (reduceMotion) 120 else 380)
        onSaved()
    }
}

/** What the two switches mean together, as the line under the title says it. */
internal fun fxStateLine(lock: Boolean, chain: Boolean): Int = when {
    lock && chain -> R.string.fx_always_song_and_next
    lock -> R.string.fx_always_song
    chain -> R.string.fx_lock_on
    else -> R.string.fx_lock_off
}

/**
 * The title, the line saying what the switches mean together, and the two
 * switches at the top right: the chain (keep between songs) left of the lock
 * (always apply to this song).
 */
@Composable
private fun AudioEffectsHeader(
    locked: Boolean,
    chained: Boolean,
    ink: Color,
    /** The window's accent, as its sliders and Save have it. */
    accent: Color,
    reduceMotion: Boolean,
    onToggleLock: () -> Unit,
    onToggleChain: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.audio_effects), color = ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            AnimatedContent(
                targetState = fxStateLine(locked, chained),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                    } else {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                    }
                },
                label = "fxStateLine",
            ) { line ->
                Text(stringResource(line), color = ink.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }
        FxSwitch(
            on = chained,
            onIcon = Icons.Rounded.Link,
            offIcon = Icons.Rounded.LinkOff,
            description = stringResource(R.string.fx_chain_desc),
            onTint = readableAccent(accent, ink),
            ink = ink,
            label = "fxChain",
            onToggle = onToggleChain,
        )
        Spacer(Modifier.width(4.dp))
        FxSwitch(
            on = locked,
            onIcon = Icons.Rounded.Lock,
            offIcon = Icons.Rounded.LockOpen,
            description = stringResource(R.string.fx_lock_desc),
            onTint = ink,
            ink = ink,
            label = "fxLock",
            onToggle = onToggleLock,
        )
    }
}

/** The accent where it reads against the window's ink's ground; the ink where it would not. */
private fun readableAccent(accent: Color, ink: Color): Color {
    val solid = accent.copy(alpha = 1f)
    // Ink is light on a dark window and dark on a light one: the accent has to stand off the window as the ink does.
    val inkLight = ink.luminance() > 0.5f
    val accentLight = solid.luminance() > 0.25f
    return if (inkLight == accentLight) solid else ink
}

/** One of the header's round switches: its icon morphing between [offIcon] and [onIcon] with a bounce and a haptic. */
@Composable
private fun FxSwitch(
    on: Boolean,
    onIcon: androidx.compose.ui.graphics.vector.ImageVector,
    offIcon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onTint: Color,
    ink: Color,
    label: String,
    onToggle: () -> Unit,
) {
    val haptics = rememberHaptics()
    PressBounce(
        onClick = {
            haptics.play(if (on) Haptic.ToggleOff else Haptic.ToggleOn)
            onToggle()
        },
        enabled = true,
    ) { pressedScale ->
        Box(
            Modifier
                .size(48.dp)
                .graphicsLayer { scaleX = pressedScale(); scaleY = pressedScale() }
                .clip(CircleShape)
                .background(ink.copy(alpha = if (on) 0.16f else 0.06f))
                .semantics {
                    contentDescription = description
                    toggleableState = androidx.compose.ui.state.ToggleableState(on)
                },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = on,
                transitionSpec = {
                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.5f, animationSpec = spring(dampingRatio = 0.5f))) togetherWith
                        (fadeOut(tween(90)) + scaleOut(targetScale = 0.5f))
                },
                label = label,
            ) { isOn ->
                Icon(if (isOn) onIcon else offIcon, contentDescription = null, tint = if (isOn) onTint else ink, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** One effect's line, in its own container in the Google theme (darker than the window), plain elsewhere. */
@Composable
private fun FxLine(fill: Color?, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (fill != null) Modifier.clip(RoundedCornerShape(20.dp)).background(fill) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) { content() }
}

/** A line coming in a beat after the one above it as the window opens. */
@Composable
private fun StaggeredLine(index: Int, visible: Boolean, reduceMotion: Boolean, content: @Composable () -> Unit) {
    val shown = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(visible) {
        if (!visible || reduceMotion) return@LaunchedEffect
        delay(60L + 45L * index)
        shown.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = shown.value.coerceIn(0f, 1f)
            translationY = (1f - shown.value) * 18.dp.toPx()
        },
    ) { content() }
}

/** A label and its value (sliding as it changes), over a stepped slider with a tick per step. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FxSliderRow(
    title: String,
    value: String,
    position: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    neutral: Float,
    ink: Color,
    active: Color,
    onChange: (Float) -> Unit,
) {
    val haptics = rememberHaptics()
    var last by remember { mutableStateOf(position) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(title, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn(tween(140))) togetherWith (slideOutVertically { -it / 2 } + fadeOut(tween(100)))
            },
            label = "fxValue",
        ) { shown ->
            Text(shown, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    val emit: (Float) -> Unit = { v ->
        if (v != last) {
            haptics.play(if (kotlin.math.abs(v - neutral) < 0.001f) Haptic.Bump else Haptic.Tick)
            last = v
        }
        onChange(v)
    }
    // The Apple Music and YT Music players' own bars, stepped as Material's is.
    val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
    val fraction = ((position - range.start) / span).coerceIn(0f, 1f)
    val fromFraction: (Float) -> Float = { f ->
        val segments = steps + 1
        range.start + (f.coerceIn(0f, 1f) * segments).roundToInt().toFloat() / segments * span
    }
    when (LocalFxBars.current) {
        FxBars.APPLE -> {
            com.sudhanshu.musicpaglu.ui.player.ThinSlider(
                value = fraction,
                onValueChange = { emit(fromFraction(it)) },
                idleHeight = 6.dp,
                activeHeight = 10.dp,
                activeColor = ink.copy(alpha = 0.92f),
                inactiveColor = ink.copy(alpha = 0.22f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp),
            )
            return
        }
        FxBars.YT -> {
            YtFxBar(fraction = fraction, ink = ink, onChange = { emit(fromFraction(it)) })
            return
        }
        FxBars.MATERIAL -> Unit
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val thumbScale by animateFloatAsState(if (pressed) 1.25f else 1f, spring(dampingRatio = 0.5f), label = "fxThumb")
    Slider(
        value = position,
        onValueChange = emit,
        valueRange = range,
        steps = steps,
        interactionSource = interaction,
        colors = SliderDefaults.colors(
            activeTrackColor = active,
            inactiveTrackColor = ink.copy(alpha = 0.18f),
            activeTickColor = tonalInk(active).copy(alpha = 0.55f),
            inactiveTickColor = ink.copy(alpha = 0.35f),
        ),
        thumb = {
            Box(
                Modifier
                    .size(22.dp)
                    .graphicsLayer { scaleX = thumbScale; scaleY = thumbScale }
                    .clip(CircleShape)
                    .background(active),
            )
        },
        modifier = Modifier.fillMaxWidth().height(36.dp),
    )
}

/** Which bars the window's sliders are: the player layout's own. */
private enum class FxBars {
    /** Material 3's stepped bars, on the Material You player. */
    MATERIAL,

    /** The Apple Music player's thin bar with no thumb, thicker under a finger. */
    APPLE,

    /** The YT Music player's thin track with a small round thumb. */
    YT,
}

private val LocalFxBars = androidx.compose.runtime.staticCompositionLocalOf { FxBars.MATERIAL }

/**
 * The YT Music player's bar: a thin track, filled to [fraction], with a small
 * round thumb that grows under a finger. A tap jumps, a drag follows.
 */
@Composable
private fun YtFxBar(fraction: Float, ink: Color, onChange: (Float) -> Unit) {
    var width by remember { mutableStateOf(1f) }
    var touching by remember { mutableStateOf(false) }
    val current by androidx.compose.runtime.rememberUpdatedState(onChange)
    val thumb by animateFloatAsState(if (touching) 8f else 6f, spring(dampingRatio = 0.6f), label = "ytFxThumb")
    androidx.compose.foundation.Canvas(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 10.dp)
            .onWidthPx { width = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        touching = true
                        current(it.x / width)
                        tryAwaitRelease()
                        touching = false
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { touching = true; current(it.x / width) },
                    onDragEnd = { touching = false },
                    onDragCancel = { touching = false },
                ) { change, _ -> current(change.position.x / width) }
            },
    ) {
        val y = size.height / 2f
        val track = 3.dp.toPx()
        val x = size.width * fraction.coerceIn(0f, 1f)
        drawLine(ink.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), track, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(ink.copy(alpha = 0.92f), Offset(0f, y), Offset(x, y), track, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(ink, thumb.dp.toPx(), Offset(x, y))
    }
}

private fun Modifier.onWidthPx(set: (Float) -> Unit): Modifier =
    this.then(Modifier.onGloballyPositioned { set(it.size.width.toFloat().coerceAtLeast(1f)) })

/** Press feedback for the window's own buttons: a squeeze under the finger and a spring back. */
@Composable
private fun PressBounce(onClick: () -> Unit, enabled: Boolean, content: @Composable (() -> Float) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "fxPress")
    Box(
        Modifier.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
    ) { content { scale } }
}

private fun percentText(value: Int): String = "$value%"

/** Muffle as the cutoff it leaves: "Off", "6.3 kHz", "400 Hz". */
internal fun muffleText(value: Int): String {
    val hz = com.sudhanshu.musicpaglu.playback.audio.FxFilterProcessor.cutoffFor(value / 100f)
    return if (hz >= 1000f) "${(hz / 100f).roundToInt() / 10f} kHz" else "${hz.roundToInt()} Hz"
}

/** 8D as one round's time: "12 s" at the slowest. */
internal fun circleText(value: Int): String {
    val rate = com.sudhanshu.musicpaglu.playback.audio.FxFilterProcessor.panRateHz(value / 100f)
    return "${(1f / rate).roundToInt()} s"
}
