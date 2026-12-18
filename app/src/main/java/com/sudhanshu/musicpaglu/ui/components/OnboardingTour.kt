package com.sudhanshu.musicpaglu.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.Onboarding
import com.sudhanshu.musicpaglu.data.OnboardingStep
import com.sudhanshu.musicpaglu.data.TourTarget
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.ui.player.tonalInk
import com.sudhanshu.musicpaglu.ui.screens.HomeJump
import com.sudhanshu.musicpaglu.ui.screens.HomeJumpTarget
import com.sudhanshu.musicpaglu.ui.screens.HomeReset
import com.sudhanshu.musicpaglu.ui.screens.OnboardingCue
import com.sudhanshu.musicpaglu.ui.screens.SpeedDialIntro
import com.sudhanshu.musicpaglu.ui.theme.AccentRed
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.SideEffect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** Wait briefly after the splash exits so the tour never collides with the dial entrance. */
private const val START_DELAY_MS = 750L
private const val ANCHOR_POLL_MS = 100L

/** How long touches are swallowed after the tour closes, so its last tap reaches nothing under it. */
private const val TOUCH_GUARD_MS = 450L

private val CARD_MAX_WIDTH = 360.dp
private val CARD_CORNER = 26.dp
private val SPOT_MARGIN = 6.dp
private val RING_WIDTH = 2.5.dp

/**
 * Screen-root bounds of controls the animated onboarding tour spotlights or
 * points gesture overlays at. Plain map (not state) so normal layouts never
 * recompose when controls move.
 */
object TourAnchors {
    val bounds = HashMap<TourTarget, Rect>()
}

/** Marks a control as a target the onboarding tour can spotlight or demonstrate on. */
fun Modifier.tourAnchor(target: TourTarget): Modifier =
    onGloballyPositioned { TourAnchors.bounds[target] = it.boundsInRoot() }

/**
 * Dial's polished, live-choreographed 8-step onboarding tour (Steps 0..7).
 *
 * Drives the real Home screen, Dial pager, `⋯` settings menu, For You feed +
 * mood badges, bottom Navigation Bar + hold-to-press FAB menu, MiniPlayer,
 * Now Playing player screen, and Audio Effects window behind a translucent
 * spotlight overlay — using Rick Astley's "Never Gonna Give You Up" as the
 * seamless fallback track when no song is playing yet.
 */
@Composable
fun OnboardingHost(
    hazeState: HazeState,
    signedIn: Boolean,
    signInOpen: Boolean,
    onSignIn: () -> Unit,
    onSelectHome: () -> Unit,
    onSetDialMenuOpen: (Boolean) -> Unit,
    onSetPlayerOpen: (Boolean) -> Unit,
    onOpenAudioEffects: (Rect?) -> Unit,
    onCloseAudioEffects: () -> Unit,
    onToggleDemoMoodChip: (Boolean) -> Boolean,
    onOpenNavMoreDemo: () -> Rect?,
    onCloseNavMore: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableStateOf<OnboardingStep?>(null) }

    // Arm on first launch once the launch splash has cleared.
    LaunchedEffect(Unit) {
        if (step != null) return@LaunchedEffect
        val due = withContext(Dispatchers.IO) { Onboarding.shouldShow(context) }
        if (!due) return@LaunchedEffect
        snapshotFlow { SpeedDialIntro.canStart }.first { it }
        delay(START_DELAY_MS)
        step = OnboardingStep.SIGN_IN
    }
    // A preview (a debug build's "onboarding_preview"): the tour from its first
    // step now, with nothing it does saved; see [OnboardingCue.preview].
    LaunchedEffect(OnboardingCue.previewRequests) {
        if (OnboardingCue.previewRequests > 0) {
            OnboardingCue.preview = true
            step = OnboardingStep.SIGN_IN
        }
    }

    val current = step
    // Keep shared cue active flag synced and always clean up on dispose.
    DisposableEffect(current != null) {
        OnboardingCue.active = current != null
        onDispose {
            if (current == null) OnboardingCue.reset()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            OnboardingCue.reset()
        }
    }

    // For a moment after the tour closes, nothing under it takes a touch: the
    // tap that closed it (Start listening, Skip) must not land on the row or
    // tile that was under the card once the card is gone.
    var swallowTouches by remember { mutableStateOf(false) }
    LaunchedEffect(current == null) {
        if (current == null && swallowTouches) {
            delay(TOUCH_GUARD_MS)
            swallowTouches = false
        }
    }
    if (current == null) {
        if (swallowTouches) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                .changes.forEach { it.consume() }
                        }
                    },
            )
        }
        return
    }
    // Armed as the tour runs, so its closing frame is guarded.
    SideEffect { swallowTouches = true }

    // Keep references fresh for long-running choreography coroutines.
    val latestSelectHome by rememberUpdatedState(onSelectHome)
    val latestSetDialMenuOpen by rememberUpdatedState(onSetDialMenuOpen)
    val latestSetPlayerOpen by rememberUpdatedState(onSetPlayerOpen)
    val latestOpenAudioEffects by rememberUpdatedState(onOpenAudioEffects)
    val latestCloseAudioEffects by rememberUpdatedState(onCloseAudioEffects)
    val latestToggleDemoMoodChip by rememberUpdatedState(onToggleDemoMoodChip)
    val latestOpenNavMoreDemo by rememberUpdatedState(onOpenNavMoreDemo)
    val latestCloseNavMore by rememberUpdatedState(onCloseNavMore)

    // Auto-advance from Step 0 once the user finishes signing in via the WebView.
    var startedSignedOut by rememberSaveable { mutableStateOf(!signedIn) }
    LaunchedEffect(current, signedIn, signInOpen) {
        if (current == OnboardingStep.SIGN_IN && startedSignedOut && signedIn && !signInOpen) {
            delay(550L)
            step = OnboardingStep.QUICK_THEME
        }
    }

    // While the Google/YouTube login WebView is open, step aside so sign-in is unobstructed.
    if (signInOpen) return

    val finish: () -> Unit = {
        latestSetDialMenuOpen(false)
        latestCloseNavMore()
        latestCloseAudioEffects()
        latestSetPlayerOpen(false)
        latestToggleDemoMoodChip(false)
        OnboardingCue.reset()
        if (OnboardingCue.preview) {
            // Only looked at: the theme picked is put back, and the tour still counts as unseen or seen as it was.
            OnboardingPreviewLook.restore()
            OnboardingCue.preview = false
        } else {
            Onboarding.markSeen(context)
        }
        step = null
    }

    BackHandler {
        current.previous()?.let { step = it }
    }

    // Multi-beat sub-step state (Step 2: 0=Mixes swipe, 1=Pin & reorder; Step 6: 0=Mini swipe, 1=Expand, 2=Audio FX).
    var subBeat by remember(current) { mutableIntStateOf(0) }
    var subBeatManualKey by remember(current) { mutableIntStateOf(0) }
    var holdProgress by remember(current) { mutableStateOf(0f) }
    var holdTargetRect by remember(current) { mutableStateOf<Rect?>(null) }
    var moodChipsAvailable by remember(current) { mutableStateOf(true) }
    var confettiBurst by remember { mutableIntStateOf(0) }
    var logoCenter by remember { mutableStateOf(Offset.Unspecified) }

    // ---- Master live-UI choreography per step ----
    LaunchedEffect(current, subBeat, subBeatManualKey) {
        // Reset transient state from any previous step first.
        OnboardingCue.nudgeMixesDial = false
        OnboardingCue.miniPlayerNudgeX = 0f
        OnboardingCue.miniPlayerNudgeY = 0f
        holdProgress = 0f
        holdTargetRect = null
        OnboardingCue.demoSongActive = current.usesDemoSong

        if (current != OnboardingStep.DIAL_MENU) latestSetDialMenuOpen(false)
        if (current != OnboardingStep.NAV_BAR) latestCloseNavMore()
        if (current != OnboardingStep.FOR_YOU) latestToggleDemoMoodChip(false)
        if (current != OnboardingStep.PLAYER) {
            latestCloseAudioEffects()
            latestSetPlayerOpen(false)
        }

        when (current) {
            OnboardingStep.SIGN_IN,
            OnboardingStep.QUICK_THEME,
            -> {
                latestSelectHome()
                HomeReset.request()
            }

            OnboardingStep.DIAL -> {
                latestSelectHome()
                HomeReset.request()
                if (subBeat == 0) {
                    // Beat 2A: Nudge the real MixesDialPager to peek into the Mixes Dial!
                    delay(300L)
                    OnboardingCue.nudgeMixesDial = true
                    delay(4_200L)
                    OnboardingCue.nudgeMixesDial = false
                    if (isActive) subBeat = 1
                } else {
                    // Beat 2B: Show animated Pin & Reorder gesture over the real Speed Dial tiles!
                    OnboardingCue.nudgeMixesDial = false
                    delay(4_600L)
                    if (isActive) subBeat = 0
                }
            }

            OnboardingStep.DIAL_MENU -> {
                latestSelectHome()
                HomeReset.request()
                latestSetDialMenuOpen(false)
                // Pulse a brief tap cue on the ⋯ button, then open the REAL HomeDialMenu!
                val anchor = TourAnchors.bounds[TourTarget.DIAL_MENU]
                if (anchor != null) {
                    holdTargetRect = anchor
                    val anim = Animatable(0f)
                    anim.animateTo(1f, tween(if (reduceMotion) 180 else 580)) {
                        holdProgress = value
                    }
                } else {
                    delay(250L)
                }
                holdTargetRect = null
                holdProgress = 0f
                latestSetDialMenuOpen(true)
            }

            OnboardingStep.FOR_YOU -> {
                latestSelectHome()
                // Scroll the real Home feed down past the dials to the For You section!
                delay(280L)
                HomeJump.request(HomeJumpTarget.FOR_YOU)
                delay(750L)
                // Animate a tap onto the mood badges row and toggle a real chip if loaded.
                val chipsAnchor = TourAnchors.bounds[TourTarget.MOOD_CHIPS]
                if (chipsAnchor != null) {
                    val tapRect = Rect(
                        left = chipsAnchor.left + 16f,
                        top = chipsAnchor.top,
                        right = (chipsAnchor.left + 132f).coerceAtMost(chipsAnchor.right),
                        bottom = chipsAnchor.bottom,
                    )
                    holdTargetRect = tapRect
                    val anim = Animatable(0f)
                    anim.animateTo(1f, tween(if (reduceMotion) 160 else 650)) {
                        holdProgress = value
                    }
                    holdTargetRect = null
                    holdProgress = 0f
                }
                moodChipsAvailable = latestToggleDemoMoodChip(true)
            }

            OnboardingStep.NAV_BAR -> {
                latestSelectHome()
                HomeReset.request()
                latestCloseNavMore()
                delay(350L)
                // Show animated long-press hold ring over a replaceable tab, then pop open the REAL FAB menu!
                val tabRect = latestOpenNavMoreDemo()
                // Briefly close while animating the hold ring, then open right as hold completes.
                if (tabRect != null) {
                    latestCloseNavMore()
                    holdTargetRect = tabRect
                    val anim = Animatable(0f)
                    anim.animateTo(1f, tween(if (reduceMotion) 200 else 820, easing = FastOutSlowInEasing)) {
                        holdProgress = value
                    }
                    holdTargetRect = null
                    holdProgress = 0f
                    latestOpenNavMoreDemo()
                }
            }

            OnboardingStep.PLAYER -> {
                latestSelectHome()
                when (subBeat) {
                    0 -> {
                        // Beat 6A: Real MiniPlayer (Rick Astley fallback if empty) swiping sideways!
                        latestCloseAudioEffects()
                        latestSetPlayerOpen(false)
                        delay(320L)
                        val nudgePx = with(density) { 46.dp.toPx() }
                        val anim = Animatable(0f)
                        repeat(2) {
                            if (!reduceMotion) {
                                anim.animateTo(-nudgePx, tween(480, easing = FastOutSlowInEasing)) {
                                    OnboardingCue.miniPlayerNudgeX = value
                                }
                                delay(160L)
                                anim.animateTo(nudgePx * 0.85f, tween(560, easing = FastOutSlowInEasing)) {
                                    OnboardingCue.miniPlayerNudgeX = value
                                }
                                delay(160L)
                                anim.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) {
                                    OnboardingCue.miniPlayerNudgeX = value
                                }
                                delay(420L)
                            } else {
                                delay(1_400L)
                            }
                        }
                        if (isActive) subBeat = 1
                    }

                    1 -> {
                        // Beat 6B: Animated upward swipe on MiniPlayer -> expands REAL Now Playing screen!
                        latestCloseAudioEffects()
                        latestSetPlayerOpen(false)
                        delay(350L)
                        if (!reduceMotion) {
                            val liftPx = with(density) { 26.dp.toPx() }
                            val lift = Animatable(0f)
                            lift.animateTo(-liftPx, tween(420, easing = FastOutSlowInEasing)) {
                                OnboardingCue.miniPlayerNudgeY = value
                            }
                            OnboardingCue.miniPlayerNudgeY = 0f
                        }
                        latestSetPlayerOpen(true)
                        delay(2_600L)
                        if (isActive) subBeat = 2
                    }

                    else -> {
                        // Beat 6C: On the REAL player screen, hold Play button -> opens REAL Audio Effects!
                        latestSetPlayerOpen(true)
                        delay(520L)
                        val playRect = OnboardingCue.playButtonBounds ?: TourAnchors.bounds[TourTarget.PLAY_BUTTON]
                        if (playRect != null) {
                            holdTargetRect = playRect
                            val anim = Animatable(0f)
                            anim.animateTo(1f, tween(if (reduceMotion) 180 else 780, easing = FastOutSlowInEasing)) {
                                holdProgress = value
                            }
                            holdTargetRect = null
                            holdProgress = 0f
                        }
                        latestOpenAudioEffects(playRect)
                    }
                }
            }

            OnboardingStep.COMPLETE -> {
                latestSelectHome()
                HomeReset.request()
                confettiBurst++
            }
        }
    }

    // Track spotlight bounds for the current step's live target.
    var origin by remember { mutableStateOf(Offset.Zero) }
    var spot by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(current, subBeat) {
        spot = null
        val target = when {
            current == OnboardingStep.PLAYER && subBeat == 2 -> TourTarget.PLAY_BUTTON
            current == OnboardingStep.PLAYER && subBeat == 1 -> null
            else -> current.target
        } ?: return@LaunchedEffect
        while (true) {
            spot = when (target) {
                TourTarget.DIAL_GRID -> OnboardingCue.dialGridBounds ?: TourAnchors.bounds[target]
                TourTarget.PLAY_BUTTON -> OnboardingCue.playButtonBounds ?: TourAnchors.bounds[target]
                else -> TourAnchors.bounds[target]
            }
            delay(ANCHOR_POLL_MS)
        }
    }

    val accent = (LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary).let {
        if (it == Color.White || it == Color.Black) AccentRed else it
    }
    val ringAlpha by rememberInfiniteTransition(label = "tourRing").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "tourRingAlpha",
    )

    // Choose scrim opacity per step so live menus/themes/players stay crisp and readable.
    val scrimColor = when (current) {
        OnboardingStep.SIGN_IN,
        OnboardingStep.COMPLETE,
        -> Color.Black.copy(alpha = 0.64f)
        OnboardingStep.QUICK_THEME -> Color.Black.copy(alpha = 0.28f)
        OnboardingStep.DIAL_MENU,
        OnboardingStep.NAV_BAR,
        -> Color.Black.copy(alpha = 0.20f)
        OnboardingStep.PLAYER -> if (subBeat == 0) Color.Black.copy(alpha = 0.44f) else Color.Black.copy(alpha = 0.18f)
        else -> Color.Black.copy(alpha = 0.46f)
    }

    val cardAlignment = when (current) {
        OnboardingStep.SIGN_IN,
        OnboardingStep.COMPLETE,
        -> Alignment.Center
        OnboardingStep.NAV_BAR -> Alignment.TopCenter
        OnboardingStep.PLAYER -> Alignment.TopCenter
        else -> Alignment.BottomCenter
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            // Absorb background taps so users step cleanly through the choreography.
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            ),
    ) {
        // 1. Translucent spotlight scrim with soft rounded cutout over the active control.
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawRect(scrimColor)
            val rect = spot?.translate(-origin)
            if (rect != null && rect.width > 0f && rect.height > 0f) {
                val pad = SPOT_MARGIN.toPx()
                val isCircular = current == OnboardingStep.DIAL_MENU ||
                    (current == OnboardingStep.PLAYER && subBeat == 2)
                if (isCircular) {
                    val radius = maxOf(rect.width, rect.height) / 2f + pad
                    drawCircle(Color.Black, radius, rect.center, blendMode = BlendMode.Clear)
                    drawCircle(accent.copy(alpha = ringAlpha), radius, rect.center, style = Stroke(RING_WIDTH.toPx()))
                } else {
                    val corner = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                    val topLeft = Offset(rect.left - pad, rect.top - pad)
                    val size = Size(rect.width + pad * 2f, rect.height + pad * 2f)
                    drawRoundRect(Color.Black, topLeft, size, corner, blendMode = BlendMode.Clear)
                    drawRoundRect(accent.copy(alpha = ringAlpha), topLeft, size, corner, style = Stroke(RING_WIDTH.toPx()))
                }
            }
        }

        // 2. Live animated gesture overlays anchored directly over the real UI!
        val activeDialBounds = (OnboardingCue.dialGridBounds ?: TourAnchors.bounds[TourTarget.DIAL_GRID])?.translate(-origin)
        if (current == OnboardingStep.DIAL && activeDialBounds != null) {
            if (subBeat == 0) {
                SwipeGestureOverlay(
                    bounds = activeDialBounds,
                    direction = SwipeDirection.RIGHT,
                    instruction = stringResource(R.string.onboarding_mixes_swipe_hint),
                    accent = accent,
                    reduceMotion = reduceMotion,
                )
            } else {
                PinAndDragOverlay(
                    dialBounds = activeDialBounds,
                    instruction = stringResource(R.string.onboarding_pin_reorder_hint),
                    accent = accent,
                    reduceMotion = reduceMotion,
                )
            }
        }

        val activeMiniBounds = TourAnchors.bounds[TourTarget.MINI_PLAYER]?.translate(-origin)
        if (current == OnboardingStep.PLAYER && activeMiniBounds != null) {
            when (subBeat) {
                0 -> SwipeGestureOverlay(
                    bounds = activeMiniBounds,
                    direction = SwipeDirection.LEFT_AND_RIGHT,
                    instruction = stringResource(R.string.onboarding_mini_swipe_hint),
                    accent = accent,
                    reduceMotion = reduceMotion,
                )
                1 -> SwipeGestureOverlay(
                    bounds = activeMiniBounds,
                    direction = SwipeDirection.UP,
                    instruction = stringResource(R.string.onboarding_mini_expand_hint),
                    accent = accent,
                    reduceMotion = reduceMotion,
                )
            }
        }

        holdTargetRect?.translate(-origin)?.let { rect ->
            val holdHint = when (current) {
                OnboardingStep.DIAL_MENU -> stringResource(R.string.onboarding_dial_menu_tap_hint)
                OnboardingStep.FOR_YOU -> stringResource(R.string.onboarding_mood_tap_hint)
                OnboardingStep.NAV_BAR -> stringResource(R.string.onboarding_nav_hold_hint)
                OnboardingStep.PLAYER -> stringResource(R.string.onboarding_play_hold_hint)
                else -> ""
            }
            if (holdHint.isNotBlank()) {
                HoldGestureOverlay(
                    anchor = rect,
                    instruction = holdHint,
                    accent = accent,
                    holdFillProgress = holdProgress,
                    pillAbove = current == OnboardingStep.NAV_BAR || current == OnboardingStep.PLAYER,
                )
            }
        }

        // 3. Step 7 Confetti Cannon bursting out of the 3×4 Dial logo!
        if (current == OnboardingStep.COMPLETE) {
            DialConfettiOverlay(
                origin = logoCenter,
                accent = accent,
                burstTrigger = confettiBurst,
                reduceMotion = reduceMotion,
            )
        }

        // 4. Frosted glass onboarding card positioned cleanly out of the spotlight's way.
        CompositionLocalProvider(LocalGlassUnderlay provides scrimColor) {
            val contentColor = popupContentColor()
            val shape = RoundedCornerShape(CARD_CORNER)
            val cardModifier = Modifier
                .align(cardAlignment)
                .then(
                    when (cardAlignment) {
                        Alignment.TopCenter -> Modifier.statusBarsPadding().padding(top = 18.dp, start = 16.dp, end = 16.dp)
                        Alignment.BottomCenter -> Modifier.navigationBarsPadding().padding(bottom = 22.dp, start = 16.dp, end = 16.dp)
                        else -> Modifier.padding(horizontal = 20.dp)
                    },
                )
                .widthIn(max = CARD_MAX_WIDTH)
                .fillMaxWidth()
                .popupSurface(shape, hazeState)

            Column(modifier = cardModifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                // Header row: animated step progress pills + Skip tour button.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StepProgressDots(
                        total = OnboardingStep.totalSteps,
                        currentIndex = current.stepIndex,
                        accent = accent,
                        inactiveColor = contentColor.copy(alpha = 0.22f),
                    )
                    Spacer(Modifier.weight(1f))
                    if (current != OnboardingStep.COMPLETE) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W600),
                            color = contentColor.copy(alpha = 0.62f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = finish)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Smoothly crossfading step content.
                AnimatedContent(
                    targetState = current,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "onboardingCardContent",
                ) { activeStep ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        when (activeStep) {
                            OnboardingStep.SIGN_IN -> {
                                SquareLogo(
                                    color = accent,
                                    modifier = Modifier.height(42.dp),
                                )
                                Spacer(Modifier.height(14.dp))
                                StepHeadline(stringResource(R.string.onboarding_signin_title), contentColor)
                                StepBody(stringResource(R.string.onboarding_signin_body), contentColor)
                                Spacer(Modifier.height(16.dp))
                                if (signedIn) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFF2E7D32).copy(alpha = 0.22f))
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF66BB6A),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.onboarding_signed_in_badge),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = contentColor,
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = onSignIn,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = tonalInk(accent),
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(46.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.size(8.dp))
                                        Text(
                                            text = stringResource(R.string.onboarding_signin_button),
                                            fontWeight = FontWeight.W600,
                                        )
                                    }
                                }
                            }

                            OnboardingStep.QUICK_THEME -> {
                                StepHeadline(stringResource(R.string.onboarding_theme_title), contentColor)
                                StepBody(stringResource(R.string.onboarding_theme_body), contentColor)
                                Spacer(Modifier.height(14.dp))
                                OnboardingQuickThemePicker(contentColor = contentColor, accent = accent)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.onboarding_theme_appearance_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center,
                                )
                            }

                            OnboardingStep.DIAL -> {
                                StepHeadline(stringResource(R.string.onboarding_dial_title), contentColor)
                                StepBody(
                                    text = stringResource(
                                        if (subBeat == 0) R.string.onboarding_dial_mixes_body
                                        else R.string.onboarding_dial_pins_body,
                                    ),
                                    contentColor = contentColor,
                                )
                                Spacer(Modifier.height(12.dp))
                                DemoBeatChips(
                                    labels = listOf(
                                        stringResource(R.string.onboarding_beat_mixes),
                                        stringResource(R.string.onboarding_beat_pin_reorder),
                                    ),
                                    selectedIndex = subBeat,
                                    accent = accent,
                                    contentColor = contentColor,
                                    onSelect = {
                                        subBeat = it
                                        subBeatManualKey++
                                    },
                                )
                            }

                            OnboardingStep.DIAL_MENU -> {
                                StepHeadline(stringResource(R.string.onboarding_dial_menu_title), contentColor)
                                StepBody(stringResource(R.string.onboarding_dial_menu_body), contentColor)
                            }

                            OnboardingStep.FOR_YOU -> {
                                StepHeadline(stringResource(R.string.onboarding_foryou_title), contentColor)
                                StepBody(stringResource(R.string.onboarding_foryou_body), contentColor)
                                if (!moodChipsAvailable) {
                                    // Fallback animated chips strip when signed out / offline.
                                    Spacer(Modifier.height(12.dp))
                                    FallbackMoodBadgesPreview(accent = accent, contentColor = contentColor)
                                }
                            }

                            OnboardingStep.NAV_BAR -> {
                                StepHeadline(stringResource(R.string.onboarding_navbar_title), contentColor)
                                StepBody(stringResource(R.string.onboarding_navbar_body), contentColor)
                            }

                            OnboardingStep.PLAYER -> {
                                StepHeadline(stringResource(R.string.onboarding_player_title), contentColor)
                                StepBody(
                                    text = stringResource(
                                        when (subBeat) {
                                            0 -> R.string.onboarding_player_swipe_body
                                            1 -> R.string.onboarding_player_expand_body
                                            else -> R.string.onboarding_player_audio_body
                                        },
                                    ),
                                    contentColor = contentColor,
                                )
                                Spacer(Modifier.height(12.dp))
                                DemoBeatChips(
                                    labels = listOf(
                                        stringResource(R.string.onboarding_beat_swipe_songs),
                                        stringResource(R.string.onboarding_beat_expand),
                                        stringResource(R.string.onboarding_beat_audio_fx),
                                    ),
                                    selectedIndex = subBeat,
                                    accent = accent,
                                    contentColor = contentColor,
                                    onSelect = {
                                        subBeat = it
                                        subBeatManualKey++
                                    },
                                )
                                if (subBeat == 2) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.onboarding_player_audio_caption),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = contentColor.copy(alpha = 0.72f),
                                        )
                                    }
                                }
                            }

                            OnboardingStep.COMPLETE -> {
                                val logoScale by animateFloatAsState(
                                    targetValue = if (confettiBurst > 0) 1f else 0.75f,
                                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow),
                                    label = "completeLogoPop",
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .onGloballyPositioned { coords ->
                                            val b = coords.boundsInRoot().translate(-origin)
                                            logoCenter = b.center
                                        }
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { confettiBurst++ }
                                        .padding(10.dp)
                                        .graphicsLayer {
                                            scaleX = logoScale
                                            scaleY = logoScale
                                        },
                                ) {
                                    SquareLogo(
                                        color = accent,
                                        modifier = Modifier.height(54.dp),
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                StepHeadline(stringResource(R.string.onboarding_complete_title), contentColor)
                                StepBody(stringResource(R.string.onboarding_complete_body), contentColor)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Footer navigation actions.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    when (current) {
                        OnboardingStep.SIGN_IN -> {
                            TextButton(
                                onClick = { step = OnboardingStep.QUICK_THEME },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (signedIn) R.string.onboarding_next else R.string.onboarding_skip_for_now,
                                    ),
                                    color = if (signedIn) accent else contentColor.copy(alpha = 0.80f),
                                    fontWeight = FontWeight.W600,
                                )
                            }
                        }

                        OnboardingStep.COMPLETE -> {
                            Button(
                                onClick = finish,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = tonalInk(accent),
                                ),
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_finish),
                                    fontWeight = FontWeight.W600,
                                )
                            }
                        }

                        else -> {
                            if (current.canGoBack) {
                                TextButton(
                                    onClick = { current.previous()?.let { step = it } },
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronLeft,
                                        contentDescription = null,
                                        tint = contentColor.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.onboarding_back),
                                        color = contentColor.copy(alpha = 0.82f),
                                        fontWeight = FontWeight.W500,
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = { current.next()?.let { step = it } },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = tonalInk(accent),
                                ),
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_next),
                                    fontWeight = FontWeight.W600,
                                )
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeadline(text: String, contentColor: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.W700),
        color = contentColor,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StepBody(text: String, contentColor: Color) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
        color = contentColor.copy(alpha = 0.84f),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StepProgressDots(
    total: Int,
    currentIndex: Int,
    accent: Color,
    inactiveColor: Color,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { idx ->
            val active = idx == currentIndex
            val width by animateFloatAsState(
                targetValue = if (active) 18f else 6f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                label = "dotW_$idx",
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .size(width = width.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active -> accent
                            idx < currentIndex -> accent.copy(alpha = 0.45f)
                            else -> inactiveColor
                        },
                    ),
            )
        }
    }
}

@Composable
private fun DemoBeatChips(
    labels: List<String>,
    selectedIndex: Int,
    accent: Color,
    contentColor: Color,
    onSelect: (Int) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth(),
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.W700 else FontWeight.W500,
                ),
                color = if (selected) tonalInk(accent) else contentColor.copy(alpha = 0.76f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) accent else contentColor.copy(alpha = 0.10f))
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            )
        }
    }
}

/** Graceful animated mood-badges demo shown on Step 4 if no YouTube chips are loaded yet. */
@Composable
private fun FallbackMoodBadgesPreview(accent: Color, contentColor: Color) {
    val badges = listOf("Energize", "Relax", "Workout", "Focus")
    var litIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_150L)
            litIndex = (litIndex + 1) % badges.size
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth(),
    ) {
        badges.forEachIndexed { idx, label ->
            val selected = idx == litIndex
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.W600),
                color = if (selected) tonalInk(accent) else contentColor.copy(alpha = 0.8f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) accent else contentColor.copy(alpha = 0.11f))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * The look a previewed tour's theme picks are drawn in, in memory only
 * ([com.sudhanshu.musicpaglu.ui.screens.LookPreview]), and put back when it ends.
 */
internal object OnboardingPreviewLook {
    private var saved: Triple<Boolean, com.sudhanshu.musicpaglu.data.settings.QuickTheme?, com.sudhanshu.musicpaglu.data.settings.AppStyle?>? = null

    /** Draws the app in [theme] without saving it. */
    fun show(theme: com.sudhanshu.musicpaglu.data.settings.QuickTheme) {
        val look = com.sudhanshu.musicpaglu.ui.screens.LookPreview
        if (saved == null) saved = Triple(look.on, look.quick, look.style)
        look.quick = theme
        look.style = null
        look.on = true
    }

    /** Back to what was drawn before the preview. */
    fun restore() {
        val (on, quick, style) = saved ?: return
        val look = com.sudhanshu.musicpaglu.ui.screens.LookPreview
        look.on = on
        look.quick = quick
        look.style = style
        saved = null
    }
}

/**
 * What the tour changed on screen for its demonstrations, to put back after:
 * whether it picked the mood chip (it clears only its own), and the docked
 * player's full screen as it was before the tour opened it.
 */
internal object OnboardingDemo {
    var pickedChip = false
    var fullScreenBefore: Boolean? = null
}
