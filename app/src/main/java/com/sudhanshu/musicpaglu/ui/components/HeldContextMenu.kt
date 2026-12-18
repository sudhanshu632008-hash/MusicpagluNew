package com.sudhanshu.musicpaglu.ui.components

import android.provider.Settings
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * The menu a *held* item lifts into, in the shape Apple Music uses: the item
 * itself pops out of its list, the page behind it blurs, and the actions hang
 * off it.
 *
 * What lifts is the item exactly as it was drawn — see [HeldItem] — so a
 * grid tile comes up as that tile and a search row as that row. It sits on a
 * frosted plate so it reads as picked up rather than pasted over the blur.
 *
 * Only a hold opens this. The ⋮ keeps opening the bottom sheet — a tap on a
 * small button is a request for the full menu, while a hold on the item itself
 * is a gesture about *that item*, answered where the finger is.
 *
 * [item] and [held] come and go together: non-null while the menu is wanted,
 * null once anything has closed it. The last pair is kept here so the menu can
 * play its way back into the list after the caller has already let go of it.
 *
 * Both of the app's accessibility switches are honoured: "Reduce animation"
 * (or the system's animator scale at zero) turns the lift into a short fade
 * with nothing moving, and "Reduce dynamic blur" swaps the blurred page for a
 * plain dimming scrim, which is also the cost that setting exists to remove.
 *
 * With liquid glass on, the plate and the menu are glass, as the app's other
 * menus are. A predictive back swipe carries the item part of the way back
 * into its list as the menu shrinks toward it, and lets go if the swipe is.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun <T : Any> HeldContextMenu(
    item: T?,
    held: HeldItem?,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    /** Tapping the lifted item — open what it stands for. Null leaves it inert. */
    onPreviewClick: ((T) -> Unit)?,
    actions: @Composable (T) -> Unit,
) {
    val requested = if (item != null && held != null) item to held else null
    var last by remember { mutableStateOf<Pair<T, HeldItem>?>(null) }
    if (requested != null && requested != last) {
        SideEffect { last = requested }
    }
    val shown = requested ?: last ?: return
    val (menuItem, heldItem) = shown
    val open = requested != null

    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()

    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 140, easing = LinearEasing)
                } else {
                    // Under-damped on purpose: the small overshoot is the "pop"
                    // of the item coming off the page.
                    spring(dampingRatio = 0.52f, stiffness = 320f)
                },
            )
        } else {
            progress.animateTo(
                0f,
                tween(durationMillis = if (reduceMotion) 110 else 230, easing = FastOutSlowInEasing),
            )
            last = null
        }
    }

    // How far through a predictive back swipe the listener is, 0..1: the lift
    // runs back toward the list with it — see [BACK_SWIPE_TRAVEL].
    val backSwipe = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    PredictiveBackHandler(enabled = open) { events ->
        try {
            events.collect { event -> backSwipe.snapTo(event.progress) }
            // The exit carries on from where the swipe left the lift.
            progress.snapTo(progress.value * (1f - BACK_SWIPE_TRAVEL * backSwipe.value))
            backSwipe.snapTo(0f)
            onDismiss()
        } catch (cancelled: CancellationException) {
            scope.launch { backSwipe.animateTo(0f, spring()) }
            throw cancelled
        }
    }
    val lift = { progress.value * (1f - BACK_SWIPE_TRAVEL * backSwipe.value) }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glass = LocalLiquidGlassEnabled.current && isGlassSupported() && !reduceDynamicBlur
    // Plain white or black at half strength, so the blur shows through as
    // frost rather than the surface greys reading as a flat slab over it. With
    // no blur behind there is nothing for that to frost, so the plate firms up
    // to stay legible over the bare scrim.
    // The plate under the held item follows the theme: the Google theme's
    // second accent (toned so the item's own words read on it), the style's
    // surface without a backdrop (frost, or the solid surface), or glass.
    val google = googleTheme()
    // The ink the held item's own words are drawn in: light on a dark theme, dark on a light one.
    val ink = if (dark) Color.White else Color(0xFF1C1B1F)
    // The menu's own accent (the page's, or the song's): the plate is its
    // second colour, so the two read as one pair.
    val menuAccent = menuFill()
    val songSecond = googleSecondAccent()
    val plateTarget = when {
        !google -> null
        menuAccent != null -> remember(menuAccent, ink) {
            heldPlateTone(com.sudhanshu.musicpaglu.ui.player.squiggleSecondary(menuAccent.copy(alpha = 1f), emptyList()), ink)
        }
        songSecond != null -> remember(songSecond, ink) { heldPlateTone(songSecond, ink) }
        else -> null
    }
    val plate = plateTarget?.let {
        androidx.compose.animation.animateColorAsState(it, tween(750), label = "heldPlate").value
    } ?: heldStylePlate(dark, reduceDynamicBlur)
    val plateGlass = glass && plateTarget == null
    val hairline = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    // The scrim does less work when the blur is there to push the page back,
    // and more when it is the only thing doing it.
    val scrimColor = when {
        reduceDynamicBlur && dark -> Color.Black.copy(alpha = 0.62f)
        reduceDynamicBlur -> Color.Black.copy(alpha = 0.36f)
        dark -> Color.Black.copy(alpha = 0.30f)
        else -> Color.Black.copy(alpha = 0.10f)
    }
    // What the glass is laid on: the page frosted with the background and
    // dimmed, which its backdrop (the page as it is) does not record.
    val glassUnderlay = scrimColor.compositeOver(MaterialTheme.colorScheme.background.copy(alpha = 0.35f))
    val cardShape = RoundedCornerShape(20.dp)
    // The menu is the iOS panel the ⋮ opens too — see [IosMenuPopover].
    val menuShape = IosMenuShape
    val menuColors = iosMenuColors()
    // The Google theme (and the Material You player): solid, in the accent,
    // with the options in Material 3's grouped containers, as the ⋮ menus.
    val accentFill = menuFill()
    val menuFill = if (accentFill != null) accentFill.copy(alpha = 1f) else menuColors.fill.copy(alpha = if (reduceDynamicBlur) 1f else 0.82f)
    val menuGlass = glass && accentFill == null
    val segments = segmentedMenuGroups(solid = accentFill != null)
    // The room at the menu's top and foot, kept inside its scrolling list
    // where it has one: the list then runs to the panel's rounded edge and is
    // cut by it, not by a straight line 8 dp inside it. See [menuScrollPadding].
    val scrollRoom = remember { MenuPanelRequest() }
    val platePadding = 8.dp

    val insets = WindowInsets.safeDrawing
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    val fullStatusBar = WindowInsets.statusBarsIgnoringVisibility
    val cameraCutout = WindowInsets.displayCutout
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }
    /** The menu's height while it was last open, for its exit: see the layout. */
    val openMenuHeight = remember(heldItem) { intArrayOf(0) }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() }
            // Once it is on its way out nothing on it answers any more — a
            // second tap on a row mid-exit would run its action twice.
            .then(if (open) Modifier else Modifier.pointerInput(Unit) { swallowAll() }),
        content = {
            // The page, pushed back. One alpha fades the whole of it rather
            // than a blur radius being animated per frame.
            val backdropAlpha = { lift().coerceIn(0f, 1f) }
            Spacer(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (reduceDynamicBlur) {
                            Modifier
                        } else {
                            Modifier.optimizedHazeEffect(
                                state = hazeState,
                                style = HazeMaterials.ultraThin(MaterialTheme.colorScheme.background),
                            ) {
                                blurRadius = MENU_BACKDROP_BLUR
                                alpha = backdropAlpha()
                            }
                        },
                    )
                    .graphicsLayer { alpha = backdropAlpha() }
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = open,
                        onClick = onDismiss,
                    ),
            )
            // The held item, on its plate. Sized by the layout below to the
            // item's own bounds plus the plate's margin.
            Box(
                Modifier
                    .then(if (reduceMotion) Modifier else Modifier.shadow(20.dp, cardShape, clip = false))
                    .pointerInput(Unit) {}
                    .clip(cardShape)
                    .menuGround(plateGlass, cardShape, plate, if (plateTarget != null) Color.Transparent else hairline, glassUnderlay)
                    .then(
                        if (onPreviewClick != null) {
                            Modifier.clickable(enabled = open) { onPreviewClick(menuItem) }
                        } else {
                            Modifier
                        },
                    )
                    .padding(platePadding),
            ) {
                heldItem.image?.let { image ->
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                Modifier
                    // Taps between rows land on the menu, not the scrim under it.
                    .pointerInput(Unit) {}
                    .clip(menuShape)
                    .menuGround(menuGlass, menuShape, menuFill, menuColors.rim, glassUnderlay)
                    .segmentPanel(segments)
                    .padding(vertical = if (scrollRoom.padsItself) 0.dp else 8.dp),
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalSegmentGroups provides segments,
                    LocalMenuScrollRoom provides scrollRoom,
                ) {
                    if (accentFill != null) AccentMenuTheme(accentFill) { actions(menuItem) } else actions(menuItem)
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 12.dp.roundToPx()
        val gap = 10.dp.roundToPx()
        val pad = platePadding.roundToPx()
        // Below the status bar's full height and the camera even with the bar hidden: see [menuSafeTop].
        val top = menuSafeTop(insets.getTop(this), fullStatusBar.getTop(this), cameraCutout.getTop(this)) + 8.dp.roundToPx()
        val bottom = height - insets.getBottom(this) - 8.dp.roundToPx()

        val backdrop = measurables[0].measure(Constraints.fixed(width, height))

        // The held item, in this layout's own coordinates.
        val itemBounds = heldItem.bounds.translate(-overlayOffset)
        // The plate at the item's own size, so at rest the picture on it is
        // pixel for pixel what was held; a full-width row is then scaled down
        // just enough for the plate to clear the screen edges.
        val plateW = (itemBounds.width.roundToInt() + pad * 2).coerceAtLeast(1)
        val plateH = (itemBounds.height.roundToInt() + pad * 2).coerceAtLeast(1)
        val card = measurables[1].measure(Constraints.fixed(plateW, plateH))
        val liftScale = ((width - margin * 2f) / plateW).coerceAtMost(1f)
        val visualW = plateW * liftScale
        val visualH = plateH * liftScale

        val menuWidth = (width - margin * 2).coerceAtMost(IosMenuWidth.roundToPx()).coerceAtLeast(0)
        val menuMaxHeight = (bottom - top - visualH.roundToInt() - gap).coerceAtLeast(0)
        // Held at the height it opened at while it closes. The rows can change
        // under a closing menu (a dial's own rows go as soon as it is let go
        // of), and a shorter menu could fit on the other side of the item:
        // it jumped there for the last frames of its exit.
        val openHeight = openMenuHeight[0]
        val menu = measurables[2].measure(
            if (!open && openHeight > 0) {
                Constraints.fixed(menuWidth, openHeight.coerceAtMost(menuMaxHeight))
            } else {
                Constraints(minWidth = menuWidth, maxWidth = menuWidth, maxHeight = menuMaxHeight)
            },
        )
        if (open) openMenuHeight[0] = menu.height

        // Where the lifted item rests. It stays where it was held whenever the
        // menu fits beside it; the menu goes below by preference and above
        // when the item is low on screen, and only when neither fits does the
        // item climb to make room.
        val visualLeft = (itemBounds.center.x - visualW / 2f)
            .coerceIn(margin.toFloat(), (width - margin - visualW).coerceAtLeast(margin.toFloat()))
        var visualTop = (itemBounds.center.y - visualH / 2f)
            .coerceIn(top.toFloat(), (bottom - visualH).coerceAtLeast(top.toFloat()))
        val menuBelow: Boolean
        when {
            visualTop + visualH + gap + menu.height <= bottom -> menuBelow = true
            visualTop - gap - menu.height >= top -> menuBelow = false
            else -> {
                menuBelow = true
                visualTop = (bottom - menu.height - gap - visualH).coerceAtLeast(top.toFloat())
            }
        }
        val visualCenterX = visualLeft + visualW / 2f
        val visualCenterY = visualTop + visualH / 2f

        // The menu hangs off the item's nearer edge: its start for an item on
        // the left of the screen, its end for one on the right — a grid's
        // right-hand column keeps its menu under itself.
        val alignEnd = visualCenterX > width / 2f
        val menuX = (if (alignEnd) visualLeft + visualW - menuWidth else visualLeft).roundToInt()
            .coerceIn(margin, (width - margin - menuWidth).coerceAtLeast(margin))
        val menuY = if (menuBelow) {
            (visualTop + visualH + gap).roundToInt()
        } else {
            (visualTop - gap - menu.height).roundToInt()
        }

        // The card is placed at its natural size and scaled about its centre,
        // so its centre is where the visual rectangle's is.
        val cardX = (visualCenterX - plateW / 2f).roundToInt()
        val cardY = (visualCenterY - plateH / 2f).roundToInt()
        // How far the card travels back to sit over what was held. At rest
        // in the list it is unscaled, so the picture lands exactly on the item.
        val fromDx = itemBounds.center.x - visualCenterX
        val fromDy = itemBounds.center.y - visualCenterY

        layout(width, height) {
            backdrop.place(0, 0)
            card.placeWithLayer(cardX, cardY) {
                val p = lift()
                if (reduceMotion) {
                    scaleX = liftScale
                    scaleY = liftScale
                    alpha = p.coerceIn(0f, 1f)
                } else {
                    val scale = lerp(1f, liftScale, p)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, p)
                    translationY = lerp(fromDy, 0f, p)
                    // Quick, because it starts over the very item it copies:
                    // only the plate and shadow arriving are new.
                    alpha = (p * 3f).coerceIn(0f, 1f)
                }
            }
            menu.placeWithLayer(menuX, menuY) {
                val p = lift()
                alpha = ((p - 0.1f) / 0.9f).coerceIn(0f, 1f)
                if (!reduceMotion) {
                    // Grows out of the corner nearest the item, and travels
                    // with it.
                    transformOrigin = TransformOrigin(
                        pivotFractionX = if (alignEnd) 1f else 0f,
                        pivotFractionY = if (menuBelow) 0f else 1f,
                    )
                    val scale = lerp(0.55f, 1f, p)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, p)
                    translationY = lerp(fromDy, 0f, p)
                }
            }
        }
    }
}

/**
 * How much of the lift a predictive back swipe undoes at its full length:
 * enough to read as the item going home, the rest is the exit once it commits.
 */
private const val BACK_SWIPE_TRAVEL = 0.35f

/**
 * How far the page behind the menu is blurred: lighter than the material's
 * default, so the page still reads as itself behind the menu. The glass plate
 * and menu frost what they bend by the same amount, so they match the page
 * around them instead of showing it sharp.
 */
private val MENU_BACKDROP_BLUR = 14.dp

/**
 * [secondary] moved, its hue kept, until words in [ink] read on it at 4.5:1:
 * lighter under dark words, darker under light ones. The held item is a
 * picture of itself, its words already drawn in the theme's ink, so the plate
 * is what gives way. Pure, for the tests.
 */
internal fun heldPlateTone(secondary: Color, ink: Color): Color {
    val solid = secondary.copy(alpha = 1f)
    if (com.sudhanshu.musicpaglu.ui.player.inkContrast(ink, solid) >= HELD_PLATE_CONTRAST) return solid
    val pole = if (ink.luminance() > 0.5f) Color.Black else Color.White
    var out = solid
    var steps = 0
    while (com.sudhanshu.musicpaglu.ui.player.inkContrast(ink, out) < HELD_PLATE_CONTRAST && steps < 40) {
        out = androidx.compose.ui.graphics.lerp(out, pole, 0.06f)
        steps++
    }
    return out
}

private const val HELD_PLATE_CONTRAST = 4.5f

/**
 * The plate in the Frost and Solid styles (and Glass with its blur off): the
 * style's own surface, light in a light theme, never plain black. Frost lets
 * the blurred page through a little; Solid and an unblurred page are opaque.
 */
@Composable
private fun heldStylePlate(dark: Boolean, reduceDynamicBlur: Boolean): Color {
    val surface = MaterialTheme.colorScheme.surface
    return when {
        reduceDynamicBlur || appStyle() == com.sudhanshu.musicpaglu.data.settings.AppStyle.SOLID -> surface.copy(alpha = 1f)
        else -> frostFill().copy(alpha = if (dark) 0.78f else 0.85f)
    }
}

/** The plate's and the menu's ground: liquid glass when it is on, frost otherwise. */
@Composable
private fun Modifier.menuGround(
    glass: Boolean,
    shape: RoundedCornerShape,
    plate: Color,
    hairline: Color,
    underlay: Color,
): Modifier = if (glass) {
    glassMenu(shape, underlay = underlay, minBlurDp = MENU_BACKDROP_BLUR.value)
} else {
    background(plate).border(0.5.dp, hairline, shape)
}

private suspend fun PointerInputScope.swallowAll() {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}
