package com.sudhanshu.musicpaglu.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import kotlinx.coroutines.flow.first
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * How long a toast stays and how it is drawn: a quick confirmation, a status
 * (a little longer), or one with an action, drawn as the floating snackbar.
 */
enum class ToastKind { CONFIRMATION, STATUS, ACTION }

/** One toast: its words, its kind, an action ("Undo", "Retry") and whether it tells of an error. */
data class DialToastMessage(
    val id: Long,
    val text: String,
    val kind: ToastKind = ToastKind.CONFIRMATION,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val error: Boolean = false,
    /** Where it came up: at the top (over the open player) or at the foot, and where it stays. */
    val atTop: Boolean = false,
    /** The mark before the words: see [ToastGlyph]. An error's own mark wins. */
    val glyph: ToastGlyph = ToastGlyph.NONE,
)

/**
 * The mark a toast leads with, for what it says has happened. None where no
 * mark fits.
 */
enum class ToastGlyph {
    NONE,

    /** Done, added, saved or switched on: a filled green circle with a white check. */
    DONE,

    /** Taken out or deleted: a red trash can. */
    REMOVED,

    /** Something that was going has stopped: a red square, as on a stop button. */
    STOPPED,

    /** It failed. The same as [DialToasts.show]'s `error`: the red "!" mark. */
    ERROR,

    /** An artist is blocked: a red circle with a line through it. */
    BLOCKED,

    /** A download starts. */
    DOWNLOAD,

    /** A job starts and runs on in the background. */
    SYNC,

    /** Shuffle starts. */
    SHUFFLE,

    /** A part of the song was skipped. */
    SKIPPED,

    /** Only part of it worked, or a limit is reached: an orange triangle. */
    WARNING,

    /** Nothing to do, it is so already: a plain "i". */
    INFO,

    /** Only the party's host may: a lock. */
    LOCK,

    /** The same for everyone in the party: two people. */
    PEOPLE,

    /** Held back until there is Wi-Fi: an orange Wi-Fi with a line through it. */
    WIFI_OFF,

    /** I'm Feeling Lucky: a die. */
    DICE,
}

/** The most characters a failed load's own words may have to be a toast. */
internal const val TOAST_TEXT_LIMIT = 40

/**
 * [message] where it is short enough for a toast, else [fallback]. For a
 * failed load, whose message can be two sentences or a network library's
 * own text. Pure, for the tests.
 */
internal fun shortToastText(message: String?, fallback: String): String =
    message?.takeIf { it.isNotBlank() && it.length <= TOAST_TEXT_LIMIT } ?: fallback

/**
 * A glyph's colour on a toast whose container is [lightContainer]: iOS's
 * system green, red and orange, the light-mode shade on a light container and the
 * dark-mode one on a dark container, so each reads on its own ground.
 * Unspecified for the neutral glyphs, which take the colour of the words.
 * Pure, for the tests.
 */
internal fun toastGlyphColor(glyph: ToastGlyph, lightContainer: Boolean): Color = when (glyph) {
    ToastGlyph.DONE -> if (lightContainer) Color(0xFF34C759) else Color(0xFF30D158)
    ToastGlyph.REMOVED, ToastGlyph.STOPPED, ToastGlyph.ERROR, ToastGlyph.BLOCKED ->
        if (lightContainer) Color(0xFFFF3B30) else Color(0xFFFF453A)
    ToastGlyph.WARNING, ToastGlyph.WIFI_OFF -> if (lightContainer) Color(0xFFFF9500) else Color(0xFFFF9F0A)
    ToastGlyph.NONE, ToastGlyph.DOWNLOAD, ToastGlyph.SYNC, ToastGlyph.SHUFFLE, ToastGlyph.SKIPPED,
    ToastGlyph.INFO, ToastGlyph.LOCK, ToastGlyph.PEOPLE, ToastGlyph.DICE,
    -> Color.Unspecified
}

/**
 * The app's one toast at a time. A new toast takes the place of the one up,
 * at once: it has a new id, which restarts the wait before it goes (see
 * [DialToastHost]), so the old one's wait can never take the new one away.
 * Shown by the host while the app is on screen; with it off screen (a
 * message from playback with the app in the background) the system's own
 * toast says it instead.
 */
object DialToasts {
    private val _current = MutableStateFlow<DialToastMessage?>(null)
    val current: StateFlow<DialToastMessage?> = _current.asStateFlow()

    private var nextId = 0L

    /**
     * Whether a toast that comes up now comes up at the top: the full player
     * is open over the bars. Kept up to date by the app; read only as a toast
     * is shown, so a toast keeps the place it came up in.
     */
    @Volatile
    var showAtTop: Boolean = false

    /** How many hosts are on screen to show toasts (one, or none); kept by [DialToastHost]. */
    private val hosts = java.util.concurrent.atomic.AtomicInteger(0)
    internal val hostShown: Boolean get() = hosts.get() > 0
    internal fun hostUp() { hosts.incrementAndGet() }
    internal fun hostDown() { hosts.updateAndGet { (it - 1).coerceAtLeast(0) } }

    /** Shows [text]; false where no host is on screen to (the caller then has the system say it). */
    fun show(
        text: String,
        kind: ToastKind = ToastKind.CONFIRMATION,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        error: Boolean = false,
        glyph: ToastGlyph = ToastGlyph.NONE,
    ): Boolean {
        if (!hostShown || text.isBlank()) return false
        _current.value = replaceToast(_current.value, nextId++, text, kind, actionLabel, onAction, error, showAtTop, glyph)
        return true
    }

    /** Shows [text] with [glyph] before it. */
    fun show(text: String, glyph: ToastGlyph): Boolean = show(text, kind = ToastKind.CONFIRMATION, glyph = glyph)

    /** Takes [message] away, if it is still the one up. */
    fun dismiss(message: DialToastMessage) {
        if (_current.value?.id == message.id) _current.value = null
    }
}

/** The toast that replaces [current]: always the new one, with its own [id]. Pure, for the tests. */
internal fun replaceToast(
    current: DialToastMessage?,
    id: Long,
    text: String,
    kind: ToastKind,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    error: Boolean,
    atTop: Boolean = false,
    glyph: ToastGlyph = ToastGlyph.NONE,
): DialToastMessage = DialToastMessage(
    id = id,
    text = text,
    kind = if (actionLabel != null && onAction != null) ToastKind.ACTION else kind,
    actionLabel = actionLabel,
    onAction = onAction,
    error = error || glyph == ToastGlyph.ERROR,
    atTop = atTop,
    glyph = glyph,
)

/**
 * How long a toast stays, in milliseconds: a confirmation 2.5 s, a status 3 s,
 * one with an action 4.3 s. [recommended], the accessibility manager's answer
 * for that time (longer with TalkBack and the like on), wins where it is
 * longer. Pure, for the tests.
 */
internal fun toastMillis(kind: ToastKind, recommended: (Long) -> Long = { it }): Long {
    val own = when (kind) {
        ToastKind.CONFIRMATION -> TOAST_CONFIRMATION_MS
        ToastKind.STATUS -> TOAST_STATUS_MS
        ToastKind.ACTION -> TOAST_ACTION_MS
    }
    return maxOf(own, recommended(own))
}

internal const val TOAST_CONFIRMATION_MS = 2_500L
internal const val TOAST_STATUS_MS = 3_000L
internal const val TOAST_ACTION_MS = 4_300L

/** How long a toast takes to go: fade and shrink. */
internal const val TOAST_EXIT_MS = 180

/**
 * Stands in for [android.widget.Toast.makeText] across the app: the same call,
 * shown as Dial's own toast while the app is on screen and as the system's
 * toast otherwise. A long toast is a status ([ToastKind.STATUS]).
 */
object DialToast {
    class Request(
        private val context: Context,
        private val text: CharSequence,
        private val duration: Int,
        private val glyph: ToastGlyph,
    ) {
        fun show() {
            val kind = if (duration == android.widget.Toast.LENGTH_LONG) ToastKind.STATUS else ToastKind.CONFIRMATION
            if (!DialToasts.show(text.toString(), kind, glyph = glyph)) {
                android.widget.Toast.makeText(context, text, duration).show()
            }
        }
    }

    fun makeText(context: Context, text: CharSequence, duration: Int, glyph: ToastGlyph = ToastGlyph.NONE): Request =
        Request(context, text, duration, glyph)

    fun makeText(context: Context, resId: Int, duration: Int, glyph: ToastGlyph = ToastGlyph.NONE): Request =
        Request(context, context.getString(resId), duration, glyph)
}

/** The toast's colours: its container, its words, and its accent (icon and action). */
internal data class ToastColors(val container: Color, val ink: Color, val accent: Color)

/**
 * The inverse pair Material's toasts and snackbars wear, made from the app's
 * own colours, since the app's themes do not set Material's inverse roles: a
 * near-white container on a dark theme and a near-black one on a light theme,
 * each faintly in the [accent]'s hue; words on it at 4.5:1 or more; the accent
 * moved in lightness until it reads on the container. [error] gives the
 * accent's place to the theme's error red. Pure, for the tests.
 */
internal fun toastColors(darkTheme: Boolean, accent: Color, error: Color? = null): ToastColors {
    val container = if (darkTheme) {
        lerp(Color(0xFFF2F2F4), accent.copy(alpha = 1f), 0.08f)
    } else {
        lerp(Color(0xFF232326), accent.copy(alpha = 1f), 0.10f)
    }
    val ink = if (darkTheme) Color(0xFF1B1B1F) else Color(0xFFF4F4F6)
    val mark = com.sudhanshu.musicpaglu.ui.player.readableOn(error ?: accent, container, com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST)
    return ToastColors(container, ink, mark)
}

/**
 * Where the toasts show: the one toast up, drawn as the pill (a confirmation
 * or a status) or the floating snackbar (with an action), its wait before it
 * goes, its way in and out, and a swipe to put it away. Placed by its caller:
 * above the bars at the foot of the page, or at the top with the player open.
 */
@Composable
fun DialToastHost(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** The host at the top (over the open player): it shows the toasts that came up there. */
    atTop: Boolean = false,
    /** The page's frost, for the glass family's toast in the Frost style. */
    hazeState: dev.chrisbanes.haze.HazeState? = null,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        // Counted while the screen is started: a toast asked for with the app
        // in the background goes to the system's toast instead.
        var counted = false
        fun up() { if (!counted) { counted = true; DialToasts.hostUp() } }
        fun down() { if (counted) { counted = false; DialToasts.hostDown() } }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) up()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> up()
                Lifecycle.Event.ON_STOP -> down()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            down()
        }
    }
    if (!enabled) return
    val toast by DialToasts.current.collectAsStateWithLifecycle()
    // Each toast stays where it came up, top or foot, until it has gone:
    // the player opening or closing under it does not move it.
    val shown = toast?.takeIf { it.atTop == atTop } ?: return
    Box(modifier.fillMaxWidth(), contentAlignment = if (atTop) Alignment.TopCenter else Alignment.BottomCenter) {
        androidx.compose.runtime.key(shown.id) { ToastSurface(shown, atTop, hazeState) }
    }
}

/**
 * Lays the toast host out above what it is placed on top of, taking no room
 * from it: the bars at the foot of the page keep their height (and the page
 * its padding) whether a toast is up or not.
 */
object DialToastPlacement {
    fun Modifier.floatAboveBars(): Modifier = layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0))
        layout(placeable.width, 0) { placeable.place(0, -placeable.height) }
    }
}


/**
 * How a toast looks and moves: Material 3's pill and snackbar in the Google
 * theme, Liquid Glass's capsule everywhere else (in the app's glass, frost or
 * solid style). The same toast, the same rules; only the look and the motion
 * differ.
 */
internal enum class ToastFamily { MATERIAL, GLASS }

/** What is left of a toast's time after [step] ms: nothing goes while it is [held] under a finger. Pure, for the tests. */
internal fun toastTimeLeft(left: Long, step: Long, held: Boolean): Long =
    if (held) left else (left - step).coerceAtLeast(0L)

@Composable
private fun ToastSurface(toast: DialToastMessage, atTop: Boolean, hazeState: dev.chrisbanes.haze.HazeState?) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val family = if (googleTheme()) ToastFamily.MATERIAL else ToastFamily.GLASS
    val glass = family == ToastFamily.GLASS
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // The accent the app is wearing now (the song's, the picked one, Vibrant's;
    // the page's on a page in its own colours), else the theme's primary.
    val primary = PageChromeAccent.current
        ?: com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current
        ?: MaterialTheme.colorScheme.primary
    val colors = remember(dark, primary, toast.error, glass) {
        if (glass) {
            glassToastColors(dark, primary, if (toast.error) Color(0xFFFF453A) else null)
        } else {
            toastColors(dark, primary, if (toast.error) Color(0xFFE5484D) else null)
        }
    }
    // Material's toasts are all the compact pill, one with an action (Undo)
    // too, its action a small text button at its end: the full-width
    // snackbar was far larger than the glass capsule saying the same.
    val snackbar = false
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val away = remember { Animatable(0f) }
    // Held under a finger: the toast's time stands still until it is let go.
    var held by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) {
        enter.animateTo(
            1f,
            when {
                reduceAnimation -> tween(180)
                glass -> spring(dampingRatio = 0.78f, stiffness = GLASS_TOAST_STIFFNESS, visibilityThreshold = 0.001f)
                snackbar -> tween(300, easing = FastOutSlowInEasing)
                else -> spring(dampingRatio = 0.72f, stiffness = 380f, visibilityThreshold = 0.001f)
            },
        )
    }
    val exitMs = if (glass) GLASS_TOAST_EXIT_MS else TOAST_EXIT_MS
    // Out (a fade, a shrink, and for glass a drop of 12 dp; a fade alone with
    // Reduce animation), and only then off the holder, so the way out is seen.
    val dismiss: () -> Unit = {
        scope.launch {
            away.animateTo(1f, tween(exitMs))
            DialToasts.dismiss(toast)
        }
    }
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(Unit) {
        var left = toastMillis(toast.kind) { ms ->
            accessibility?.calculateRecommendedTimeoutMillis(
                ms,
                containsIcons = toast.error || toast.glyph != ToastGlyph.NONE,
                containsText = true,
                containsControls = toast.actionLabel != null,
            ) ?: ms
        }
        while (left > 0L) {
            if (held) {
                androidx.compose.runtime.snapshotFlow { held }.first { !it }
                continue
            }
            val step = minOf(left, TOAST_TICK_MS)
            delay(step)
            left = toastTimeLeft(left, step, held)
        }
        away.animateTo(1f, tween(exitMs))
        DialToasts.dismiss(toast)
    }
    val horizontalAway = with(density) { (if (glass) 65.dp else 64.dp).toPx() }
    val verticalAway = with(density) { (if (glass) 34.dp else 36.dp).toPx() }
    val shape: androidx.compose.foundation.shape.CornerBasedShape = if (snackbar) RoundedCornerShape(12.dp) else CircleShape
    val drop = with(density) { 12.dp.toPx() }
    val rise = with(density) { 22.dp.toPx() }
    val motion = Modifier.graphicsLayer {
        val t = enter.value
        val gone = away.value
        alpha = t.coerceIn(0f, 1f) * (1f - gone) *
            (1f - (abs(dragX.value) / (horizontalAway * 3f)).coerceIn(0f, 0.6f))
        translationX = dragX.value
        if (reduceAnimation) {
            translationY = dragY.value
            return@graphicsLayer
        }
        val from = when {
            glass -> 0.84f
            snackbar -> 1f
            else -> 0.86f
        }
        val grown = from + (1f - from) * t
        val shrink = 1f - (if (glass) 0.10f else 0.08f) * gone
        scaleX = grown * shrink
        scaleY = grown * shrink
        val enterOffset = if (glass) rise * (1f - t) else size.height * (if (snackbar) 1f / 3f else 0.5f) * (1f - t)
        val exitOffset = if (glass) drop * gone else 0f
        translationY = (if (atTop) -enterOffset else enterOffset) + exitOffset + dragY.value
    }
    val gestures = Modifier
        // Watches the finger without taking it: held, the time stands still.
        .pointerInput(toast.id) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    held = event.changes.any { it.pressed }
                }
            }
        }
        .pointerInput(toast.id) {
            detectDragGestures(
                onDragEnd = {
                    val sideways = abs(dragX.value) > horizontalAway
                    // Glass goes down past 34 dp (up is only a rubber band); Material either way past 36 dp.
                    val vertical = if (glass) dragY.value > verticalAway else abs(dragY.value) > verticalAway
                    if (sideways || vertical) {
                        dismiss()
                    } else {
                        scope.launch { dragX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                        scope.launch { dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                    }
                },
                onDragCancel = {
                    scope.launch { dragX.animateTo(0f) }
                    scope.launch { dragY.animateTo(0f) }
                },
            ) { change, amount ->
                change.consume()
                val dy = if (glass && amount.y < 0f) amount.y * GLASS_RUBBER_BAND else amount.y
                scope.launch { dragX.snapTo(dragX.value + amount.x) }
                scope.launch { dragY.snapTo(dragY.value + dy) }
            }
        }
        .semantics { liveRegion = LiveRegionMode.Polite }
    if (glass) {
        GlassToast(toast, colors, dark, hazeState, motion.then(gestures), dismiss)
    } else {
        MaterialToast(toast, colors, snackbar, shape, motion.then(gestures), dismiss)
    }
}

@Composable
private fun MaterialToast(
    toast: DialToastMessage,
    colors: ToastColors,
    snackbar: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier,
    dismiss: () -> Unit,
) {
    Surface(
        color = colors.container,
        contentColor = colors.ink,
        shape = shape,
        shadowElevation = 6.dp,
        modifier = Modifier
            .then(if (snackbar) Modifier.fillMaxWidth().padding(horizontal = 16.dp) else Modifier.widthIn(min = 120.dp, max = 360.dp))
            .then(modifier),
    ) {
        val withAction = toast.actionLabel != null && toast.onAction != null
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                start = if (snackbar) 16.dp else 18.dp,
                end = if (snackbar) 12.dp else if (withAction) 6.dp else 18.dp,
                top = if (snackbar) 12.dp else if (withAction) 4.dp else 10.dp,
                bottom = if (snackbar) 12.dp else if (withAction) 4.dp else 10.dp,
            ),
        ) {
            if (toast.error) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            } else if (toast.glyph != ToastGlyph.NONE) {
                ToastGlyphMark(toast.glyph, colors, 18.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = toast.text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = colors.ink,
                textAlign = if (snackbar || withAction) TextAlign.Start else TextAlign.Center,
                maxLines = if (snackbar || withAction) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = if (snackbar) Modifier.weight(1f) else Modifier.weight(1f, fill = false),
            )
            if (!snackbar && withAction) {
                // The pill's action: a small text button at its end, in the accent.
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = {
                        toast.onAction?.invoke()
                        DialToasts.dismiss(toast)
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Text(
                        toast.actionLabel!!,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                    )
                }
            }
            if (snackbar && toast.actionLabel != null) {
                TextButton(onClick = {
                    toast.onAction?.invoke()
                    DialToasts.dismiss(toast)
                }) {
                    Text(
                        toast.actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                    )
                }
                IconButton(onClick = dismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = androidx.compose.ui.res.stringResource(com.sudhanshu.musicpaglu.R.string.close),
                        tint = colors.ink.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Liquid Glass's capsule: the app's own glass (or its frost, or a solid
 * fill, as its style has it) under the spec's base fill, a 1 dp rim that
 * runs from bright at the top left to faint at the bottom right, a sheen at
 * the top left, and a soft deep shadow; the words 13 sp SemiBold. With an
 * action, a tinted pill at its end (Undo).
 */
@Composable
private fun GlassToast(
    toast: DialToastMessage,
    colors: ToastColors,
    dark: Boolean,
    hazeState: dev.chrisbanes.haze.HazeState?,
    modifier: Modifier,
    dismiss: () -> Unit,
) {
    val shape = CircleShape
    val withAction = toast.actionLabel != null && toast.onAction != null
    val style = appStyle()
    // Where nothing is blurred under it (Solid, or no haze), a firmer fill
    // keeps the words at 4.5:1 over whatever the page shows.
    val blurred = style != com.sudhanshu.musicpaglu.data.settings.AppStyle.SOLID && hazeState != null
    val fill = glassToastFill(dark, blurred = false)
    val rimFrom = if (dark) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.95f)
    val rimTo = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.35f)
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.55f) else Color(0xFF0F172A).copy(alpha = 0.16f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 336.dp)
            .then(modifier)
            .androidxShadow(shape, shadowColor)
            .then(
                if (blurred) {
                    // popupSurface already renders the active Glass or Frost
                    // material (blur/refraction, fill, highlight, and hairline).
                    Modifier.popupSurface(shape, hazeState!!)
                } else {
                    Modifier
                        .clip(shape)
                        .background(fill, shape)
                        .drawWithContent {
                            drawContent()
                            val stroke = 1.dp.toPx()
                            drawOutline(
                                shape.createOutline(size, layoutDirection, this),
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(rimFrom, rimTo),
                                    start = androidx.compose.ui.geometry.Offset.Zero,
                                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                                ),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                            )
                        }
                },
            )
            .padding(
                start = if (withAction) 15.dp else 18.dp,
                end = if (withAction) 9.dp else 18.dp,
                top = if (withAction) 8.dp else 10.dp,
                bottom = if (withAction) 8.dp else 10.dp,
            ),
    ) {
        if (toast.error) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
        } else if (toast.glyph != ToastGlyph.NONE) {
            ToastGlyphMark(toast.glyph, colors, 17.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = toast.text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (withAction) {
            Spacer(Modifier.width(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = if (dark) 0.24f else 0.14f))
                    .clickable {
                        toast.onAction?.invoke()
                        DialToasts.dismiss(toast)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    toast.actionLabel!!,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                )
            }
        }
    }
}

/** The deep, soft shadow under a glass toast. */
private fun Modifier.androidxShadow(shape: androidx.compose.ui.graphics.Shape, color: Color): Modifier =
    shadow(elevation = 14.dp, shape = shape, clip = false, ambientColor = color, spotColor = color)

/**
 * The glass toast's base fill over its material: the spec's (dark glass at
 * 0.42, light at 0.56) where the page is blurred under it, firmer where it
 * is not, so its words read at 4.5:1 whatever is behind. Pure, for the tests.
 */
internal fun glassToastFill(dark: Boolean, blurred: Boolean): Color = when {
    dark && blurred -> Color(22, 22, 26).copy(alpha = 0.42f)
    dark -> Color(22, 22, 26).copy(alpha = 0.92f)
    blurred -> Color.White.copy(alpha = 0.56f)
    else -> Color.White.copy(alpha = 0.94f)
}

/** The glass toast's words and accent: white words on dark glass, near-black on light; the accent made to read. Pure. */
internal fun glassToastColors(dark: Boolean, accent: Color, error: Color? = null): ToastColors {
    val ground = if (dark) Color(0xFF16161A) else Color(0xFFF5F5F7)
    val ink = if (dark) Color.White else Color(0xFF1C1C1E)
    val mark = com.sudhanshu.musicpaglu.ui.player.readableOn(error ?: accent, ground, com.sudhanshu.musicpaglu.ui.player.MIN_INK_CONTRAST)
    return ToastColors(ground, ink, mark)
}

/** [glyph] drawn [size] across on a toast in [colors]. */
@Composable
private fun ToastGlyphMark(glyph: ToastGlyph, colors: ToastColors, size: androidx.compose.ui.unit.Dp) {
    val tint = toastGlyphColor(glyph, lightContainer = colors.container.luminance() > 0.5f)
        .takeIf { it != Color.Unspecified } ?: colors.ink
    when (glyph) {
        ToastGlyph.DONE -> Box(
            Modifier.size(size).clip(CircleShape).background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.72f))
        }
        ToastGlyph.STOPPED -> Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Box(Modifier.size(size * 0.78f).clip(RoundedCornerShape(3.dp)).background(tint))
        }
        else -> {
            val icon = when (glyph) {
                ToastGlyph.REMOVED -> Icons.Rounded.Delete
                ToastGlyph.ERROR -> Icons.Rounded.ErrorOutline
                ToastGlyph.BLOCKED -> Icons.Rounded.Block
                ToastGlyph.DOWNLOAD -> Icons.Rounded.Download
                ToastGlyph.SYNC -> Icons.Rounded.Sync
                ToastGlyph.SHUFFLE -> Icons.Rounded.Shuffle
                ToastGlyph.SKIPPED -> Icons.Rounded.SkipNext
                ToastGlyph.WARNING -> Icons.Rounded.Warning
                ToastGlyph.INFO -> Icons.Rounded.Info
                ToastGlyph.LOCK -> Icons.Rounded.Lock
                ToastGlyph.PEOPLE -> Icons.Rounded.Group
                ToastGlyph.WIFI_OFF -> Icons.Rounded.WifiOff
                ToastGlyph.DICE -> Icons.Rounded.Casino
                ToastGlyph.NONE, ToastGlyph.DONE, ToastGlyph.STOPPED -> return
            }
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size + 1.dp))
        }
    }
}

/** Liquid Glass's spring: iOS's response 0.42 s, as Compose's stiffness ((2π / 0.42)²). */
private const val GLASS_TOAST_STIFFNESS = 224f
private const val GLASS_TOAST_EXIT_MS = 220
private const val GLASS_RUBBER_BAND = 0.22f
private const val TOAST_TICK_MS = 100L
