package com.sudhanshu.musicpaglu.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

/**
 * The mini player the expanded player docks into, for a host that has one.
 *
 * Opening and closing the player is one movement on screen: the sheet's
 * artwork travels between its own place and the mini player's cover while the
 * rest of the player fades — see the sleeve in [NowPlayingScreen]. The two are
 * in different windows on a phone (the player is a modal sheet over the page),
 * so nothing here is shared layout; it is the two ends of the movement, each
 * reported by the side that owns it, and met in screen coordinates.
 *
 * Read in layout and draw only. Nothing in it is worth a recomposition: a
 * frame of the sheet's travel moves the artwork and re-tints a layer, and that
 * is all it does.
 */
@Stable
class PlayerDock {
    /**
     * The mini player's cover, as last laid out. Held as coordinates rather than
     * as a rect, and only turned into one when the player asks: the bar moves
     * on every scroll that folds it, and working out a screen position for each
     * of those frames would be paid for by a player that isn't open.
     */
    private var miniArt: LayoutCoordinates? = null
    private var miniArtCorner: Dp = 8.dp

    /**
     * The mini player's cover when it is cut to its turning cookie (the
     * circular mini player), or null: the flying cover keeps that shape, still
     * turning, for the first of the way up and the last of the way down.
     */
    var miniArtCookie: com.sudhanshu.musicpaglu.ui.components.CookieArtState? = null
    private var miniArtBordered = false

    /**
     * How far the player sheet sits below fully open, in pixels. Set by the
     * host while the sheet is up, null while it is not. `NaN` before the sheet
     * has been laid out.
     */
    var sheetOffset: (() -> Float)? by mutableStateOf(null)

    /** How far the sheet travels from fully open to gone, in pixels. */
    var sheetTravel by mutableFloatStateOf(0f)

    /**
     * Whether the player on screen takes part. Only its portrait shape does —
     * a landscape player has no sleeve that could become a cover, and keeps
     * the plain slide.
     */
    var attached by mutableStateOf(false)
        internal set

    /**
     * Whether the player has a cover in flight this frame: one with its
     * picture, drawn. The mini player's own cover stands aside only then. A
     * player just composed has no picture for a frame or two, and a cover
     * hidden for those frames was a hole in the pill, with the flying cover
     * then appearing in it all at once.
     */
    var artFlying by mutableStateOf(false)
        internal set

    /**
     * The flying cover this frame, on screen, or null with none. Written as
     * the player draws, and read in drawing after it: no state.
     */
    internal var flyingArt: Rect? = null

    /**
     * How far the flying cover reaches past the mini player's cover on the
     * side its words are on, in pixels: the words on the pill move over by
     * this much, so the cover never grows across them. Read when drawing.
     */
    fun artOverhang(rtl: Boolean = false): Float {
        // Read first, whatever comes of it: what calls this redraws with the trip.
        val open = openFraction()
        if (open <= 0f || !artFlying) return 0f
        val flying = flyingArt ?: return 0f
        val mini = miniArtOnScreen() ?: return 0f
        return (if (rtl) mini.left - flying.left else flying.right - mini.right).coerceAtLeast(0f)
    }

    // ---- The song's name and artist ----
    // They are on the pill and in the player, the same words: the player's
    // fly to the pill's and back with the cover, and the two fade into each
    // other where they meet.
    private var miniText: LayoutCoordinates? = null
    private var frozenText: Rect? = null

    private var miniTitleFont = 0f
    private var miniTitleLine = 0f
    private var miniArtistFont = 0f
    private var miniArtistLine = 0f
    private var miniTitleWidth = 0f

    /**
     * How much larger than laid out the pill's words are on screen: the glass
     * bar draws its player scaled. Measured with the words (see [liveText]).
     */
    private var miniTextScale = 1f

    /** The size of the pill's song name on screen, and the height of its line, in pixels. */
    internal val miniTitleFontPx: Float get() = miniTitleFont * miniTextScale
    internal val miniTitleLinePx: Float get() = miniTitleLine * miniTextScale

    /** The same for the pill's artist line; 0 where the pill has none (the inline bar). */
    internal val miniArtistFontPx: Float get() = miniArtistFont * miniTextScale
    internal val miniArtistLinePx: Float get() = miniArtistLine * miniTextScale

    /** How wide the pill's name is on screen, whole; 0 where not known. */
    internal val miniTitleWidthPx: Float get() = miniTitleWidth * miniTextScale

    /**
     * Reported by the pill's name and artist whenever they are placed: the
     * type of the name's line, and of the artist's under it (0 for none).
     */
    fun reportMiniText(
        coordinates: LayoutCoordinates,
        titleFontPx: Float,
        titleLinePx: Float,
        artistFontPx: Float = 0f,
        artistLinePx: Float = 0f,
        /** How wide the name's words are, whole, at the pill's size (0: not known). */
        titleWidthPx: Float = 0f,
    ) {
        miniText = coordinates
        miniTitleWidth = titleWidthPx
        miniTitleFont = titleFontPx
        miniTitleLine = titleLinePx
        miniArtistFont = artistFontPx
        miniArtistLine = artistLinePx
    }

    /**
     * One line of the pill's words inside their block [text] (on screen): the
     * name's line at its top, the artist's under it, the block's height shared
     * between them as their type's lines share it. Null for an artist line the
     * pill does not have.
     */
    internal fun miniLine(text: Rect, artist: Boolean): Rect? =
        miniLineIn(text, miniTitleLinePx, miniArtistLinePx, artist)

    fun releaseMiniText(coordinates: LayoutCoordinates) {
        if (miniText === coordinates) miniText = null
    }

    private fun liveText(): Rect? {
        val coordinates = miniText?.takeIf { it.isAttached } ?: return null
        val size = coordinates.size.toSize()
        if (size.width <= 0f || size.height <= 0f) return null
        val rect = Rect(
            coordinates.localToScreen(Offset.Zero),
            coordinates.localToScreen(Offset(size.width, size.height)),
        )
        miniTextScale = (rect.height / size.height).takeIf { it.isFinite() && it > 0f } ?: 1f
        return rect
    }

    /** The pill's name and artist where the pill has them at rest: see [miniArtAtRest]. */
    internal fun miniTextAtRest(): Rect? = frozenText ?: liveText()

    /** The pill's name and artist on screen, carried with the panel as its cover is. */
    internal fun miniTextOnScreen(): Rect? {
        val text = frozenText ?: return liveText()
        val pill = miniPillInWindow() ?: return text
        val window = panelWindow.takeIf { it.width > 0f && it.height > 0f } ?: return text
        val bounds = panelBounds(window)
        return text.translate(bounds.left - pill.left, bounds.top - pill.top)
    }

    /**
     * How far open the panel is when the last of the pill's own row has
     * faded off it. Set by the panel, which draws that row.
     */
    var pillRowUntil = 0.2f

    /** The player's name and artist: see [Modifier.dockCredits]. */
    internal val textFlight = CoverFlight()

    /**
     * The player's name and its artist, each its own line on its own way to
     * the pill's same line and back: see [Modifier.dockCreditsLine]. One of
     * each on screen all the way, each from its own size to the pill's.
     */
    internal val titleFlight = CoverFlight()
    internal val artistFlight = CoverFlight()

    /**
     * How far the flying words are from the pill's own this frame, in
     * pixels, or null with none flying. Written as the player draws; the
     * pill's words on the panel are drawn that far over, so the two are in
     * one place while they fade into each other.
     */
    internal var flyingTextDrift: Offset? = null

    /** How much larger than its own the pill's words are drawn this frame, with the flying words. */
    internal var flyingTextScale = 1f

    /**
     * Whether the player's words are on their way this trip. State: the
     * panel keeps the pill's words up for as long as the two cross, which
     * is longer than the rest of the pill's row stays.
     */
    var wordsFlying by mutableStateOf(false)
        internal set

    /**
     * Where the pill's words are drawn from their place this frame: with
     * the flying words, or else aside for the flying cover (see
     * [artOverhang]). Read when drawing.
     */
    fun textShift(rtl: Boolean = false): Offset {
        // Read first, whatever comes of it: what calls this redraws with the trip.
        val open = openFraction()
        val drift = flyingTextDrift
        if (open > 0f && drift != null) return drift
        val over = artOverhang(rtl)
        return Offset(if (rtl) -over else over, 0f)
    }

    /** How much larger than laid out the pill's words are drawn this frame, about their top start corner. */
    fun textScale(): Float {
        val open = openFraction()
        return if (open > 0f && flyingTextDrift != null) flyingTextScale else 1f
    }

    /**
     * How much of the pill's row the panel draws this frame, for [part] of it.
     * The row is whole on the pill and gone by [pillRowUntil]; while the words
     * fly they are kept out of that fade and go on their own, into the
     * player's, so the row as a whole is not faded then, only its other parts.
     */
    fun pillRowAlpha(part: PillRowPart): Float {
        val open = openFraction()
        val row = (1f - open / pillRowUntil).coerceIn(0f, 1f)
        val flying = open > 0f && flyingTextDrift != null
        return when (part) {
            PillRowPart.ROW -> if (flying) 1f else row
            PillRowPart.OTHERS -> if (flying) row else 1f
            PillRowPart.WORDS -> if (flying) 1f - dockTextCrossAt(open) else 1f
        }
    }

    /** The small cover beside the song's name over a Canvas: see [CoverFlight]. */
    internal val creditsFlight = CoverFlight()

    /** The player's large cover, where it is not the Apple Music layout's sleeve. */
    internal val artFlight = CoverFlight()

    /**
     * Top-bar chrome drawn over a flying cover (e.g. YT Music / Material You's
     * Cast and "…" buttons) so a full-bleed expanding cover never paints over
     * them until the animation ends.
     */
    internal val topChrome = TopChromeOverlay()

    /**
     * Reported by the mini player's cover whenever it is placed, and as its
     * shape changes: its corner, and its turning [cookie] when it is cut to
     * one (null when it is not). The cookie goes with the cover that reports
     * it: a cookie left by a round mini player no longer on screen cut the
     * flying cover round under a square one.
     */
    fun reportMiniArt(
        coordinates: LayoutCoordinates,
        corner: Dp,
        bordered: Boolean = false,
        cookie: com.sudhanshu.musicpaglu.ui.components.CookieArtState? = null,
    ) {
        miniArt = coordinates
        miniArtCorner = corner
        miniArtBordered = bordered
        miniArtCookie = cookie
    }

    /** From the cover leaving composition, so a stale rect (or cookie) is never flown to. */
    fun releaseMiniArt(coordinates: LayoutCoordinates) {
        if (miniArt === coordinates) {
            miniArt = null
            miniArtCookie = null
        }
    }

    internal fun hasMiniArt(): Boolean = frozenArt != null || miniArt?.isAttached == true

    /**
     * Both corners mapped through every transform above the cover, not its
     * position plus its laid-out size: the glass bar draws its player scaled,
     * and the artwork landed on a cover a fifth bigger than the one on screen.
     */
    internal fun miniArtOnScreen(): Rect? {
        val art = frozenArt ?: return liveArt()
        // Carried along with the panel's top-left corner: the pill's row rides
        // there as the panel grows and shrinks, and the cover lands in that
        // row, not where the pill was left behind. Back on the pill, exactly
        // where it was, once the panel is.
        val pill = miniPillInWindow() ?: return art
        val window = panelWindow.takeIf { it.width > 0f && it.height > 0f } ?: return art
        val bounds = panelBounds(window)
        return art.translate(bounds.left - pill.left, bounds.top - pill.top)
    }

    /**
     * The cover where the pill has it at rest, not carried with the panel:
     * the end of a flight that goes straight there (see [CoverFlight.straight]).
     */
    internal fun miniArtAtRest(): Rect? = frozenArt ?: liveArt()

    private fun liveArt(): Rect? {
        val coordinates = miniArt?.takeIf { it.isAttached } ?: return null
        val size = coordinates.size.toSize()
        return Rect(
            coordinates.localToScreen(Offset.Zero),
            coordinates.localToScreen(Offset(size.width, size.height)),
        )
    }

    internal fun miniArtCorner(): Dp = miniArtCorner

    /**
     * How much of the mini player's hairline round its cover the player's
     * artwork wears this frame, 0 to 1: all of it on the cover, none by the
     * time it is [COVER_EDGE_UNTIL] of the way open. The artwork has no such
     * line of its own, and the cover's showed up whole the moment the artwork
     * handed back to it. 0 for a cover that has no line.
     */
    internal fun miniArtEdge(): Float =
        if (miniArtBordered) coverEdgeAt(openFraction()) else 0f

    /** The sheet's offset this frame, or null with no sheet laid out. */
    internal fun offset(): Float? = sheetOffset?.invoke()?.takeUnless { it.isNaN() }

    // ---- The one panel: the mini player's pill and the full player ----
    // The pill's rect (at rest) is where the player starts and ends: the
    // player's panel grows from that pill to the whole window as it opens and
    // shrinks back into it as it closes — see PlayerPanel in the app.
    private var miniPill: LayoutCoordinates? = null
    private var miniPillCorner: Dp? = null

    /** Where the panel's window starts on screen, and its size. */
    private var windowOrigin: Offset = Offset.Zero
    private var panelWindow: Size = Size.Zero

    /**
     * The pill and the cover where they were as the panel came up. Held for
     * as long as the panel is: the bar the pill sits in slides away under
     * the opening player, and both ends of the movement have to stay put.
     */
    private var frozenPill: Rect? = null
    private var frozenArt: Rect? = null

    /**
     * Reported by the mini player's whole pill whenever it is placed. [corner]
     * is its corner radius, or null for a pill rounded to half its height.
     */
    fun reportMiniPill(coordinates: LayoutCoordinates, corner: Dp?) {
        miniPill = coordinates
        miniPillCorner = corner
    }

    fun releaseMiniPill(coordinates: LayoutCoordinates) {
        if (miniPill === coordinates) miniPill = null
    }

    private fun livePill(): Rect? {
        val c = miniPill?.takeIf { it.isAttached } ?: return null
        val size = c.size.toSize()
        if (size.width <= 0f || size.height <= 0f) return null
        return Rect(c.localToScreen(Offset.Zero), c.localToScreen(Offset(size.width, size.height)))
    }

    /** The pill in the panel window's own pixels, or null with no pill on screen. */
    fun miniPillInWindow(): Rect? = (frozenPill ?: livePill())?.translate(-windowOrigin)

    /** The pill's corner radius in pixels, at [density]. */
    fun miniPillCornerPx(density: Float): Float? = miniPillCorner?.let { it.value * density }

    /**
     * How far the player travels between fully open and docked on the pill:
     * down to the pill's top edge, where the panel has shrunk to the pill.
     * The whole window's height with no pill to grow from.
     */
    fun travel(): Float {
        val top = miniPillInWindow()?.top
        return if (top != null && top > 1f) top else sheetTravel
    }

    /**
     * How much the pill is swollen by the finger pressing it, 1 at rest; read
     * when drawing. The panel takes over a pill that is still swollen from the
     * press that started the pull, and wears the same swell as it eases off
     * rather than dropping straight to the pill's resting size.
     */
    var pillPress: () -> Float = { 1f }

    /**
     * True while the panel stands where the mini player's pill is, so the pill
     * itself stands aside instead of showing as a second panel.
     */
    var panelShown by mutableStateOf(false)
        private set

    /** From the panel's root, once placed: where its window starts on screen. */
    fun panelPlaced(coordinates: LayoutCoordinates) {
        windowOrigin = coordinates.localToScreen(Offset.Zero)
        panelWindow = coordinates.size.toSize()
        if (!panelShown) {
            freezeEnds()
            panelShown = true
        }
    }

    /**
     * Holds the pill and its cover where they are now, as the two ends of the
     * movement that is about to start. Called by whoever starts it, before
     * anything has moved: a pull lifts the bar, and a pill measured a frame
     * later was measured lifted. A no-op if they are already held.
     */
    /**
     * Measures the cover again, as the player starts back down to it: a tap
     * on the pill swells it for a moment, and a cover measured during that
     * swell was a few pixels off where the pill's own comes back.
     */
    fun refreshArt() {
        val held = frozenPill ?: return
        val pill = livePill() ?: return
        val art = liveArt() ?: return
        // The bar may have slid away since; the pill moves with it, so the
        // cover is put back by however far the pill has gone.
        frozenArt = art.translate(held.left - pill.left, held.top - pill.top)
        liveText()?.let { frozenText = it.translate(held.left - pill.left, held.top - pill.top) }
    }

    fun freezeEnds() {
        if (frozenPill == null) frozenPill = livePill()
        if (frozenArt == null) frozenArt = liveArt()
        if (frozenText == null) frozenText = liveText()
    }

    /** The pill comes back. Called as the panel goes, not after it has. */
    fun releasePanel() {
        panelShown = false
        frozenPill = null
        frozenArt = null
        frozenText = null
    }

    /**
     * The panel's rect this frame, in the window's own pixels. At the bottom
     * of its travel it is the pill's rect; fully open, the whole window. In
     * between its left and right close in on the pill a little ahead of the
     * rise, its top follows the player's offset, and its bottom drops to the
     * screen's well ahead of that: one shape changing size. With no pill to
     * grow from it is the whole window, sliding as one.
     */
    fun panelBounds(window: Size): Rect {
        val offset = offset() ?: 0f
        val pill = miniPillInWindow()
        if (pill == null || pill.top <= 1f) {
            return Rect(0f, offset, window.width, window.height + offset)
        }
        val progress = (1f - offset / pill.top).coerceIn(0f, 1f)
        val wide = panelWideEase(progress)
        val left = pill.left * (1f - wide)
        val right = window.width - (window.width - pill.right) * (1f - wide)
        // The artwork grows out of the pill faster than the panel climbs, and
        // a bottom that only kept pace with the climb cut the cover's foot off.
        // Eased at the pill's end as well: the last of the way home is slow,
        // and a bottom that was still well below the pill's for all of it made
        // the pill land tall and then shrink.
        val deep = (progress / PANEL_DEEP_AT).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        val bottom = pill.bottom + (window.height - pill.bottom) * deep
        return Rect(left, offset, right.coerceAtLeast(left + 1f), bottom.coerceAtLeast(offset + 1f))
    }

    /**
     * 0 on the pill, 1 once the player's plain fill has fully covered the
     * pill's material. Still 0 for the first [PILL_HOLD] of the way: a press
     * that has only begun to lift the pill, and the last of the slide home,
     * are the pill as it is at rest. The dark fill starting with the very
     * first pixel of travel read as a shadow dropping onto the pill the
     * moment it was touched, and lifting off it only once it had landed.
     */
    fun panelFill(until: Float): Float = panelFillAt(openFraction(), until)

    /**
     * The panel's corner radius this frame: the pill's, rounding into a
     * sheet's top corners on the way up, squaring off only as it covers the
     * whole screen.
     */
    fun panelCornerPx(sheetCornerPx: Float, density: Float): Float {
        val pill = miniPillInWindow() ?: return 0f
        if (pill.top <= 1f) return 0f
        val progress = (1f - (offset() ?: 0f) / pill.top).coerceIn(0f, 1f)
        val pillCornerPx = miniPillCornerPx(density) ?: (pill.height / 2f)
        val pillCorner = pillCornerPx * (1f - progress)
        val sheetCorner = sheetCornerPx *
            (progress / PANEL_WIDE_AT).coerceIn(0f, 1f) *
            (1f - ((progress - 0.9f) / 0.1f).coerceIn(0f, 1f))
        return maxOf(pillCorner, sheetCorner)
    }

    /**
     * How far down the bar under the mini player has slid out of the way, 0
     * to 1. Only once the panel has frozen the pill where it was: the bar
     * moving under a pill still being measured would move the pill with it.
     */
    fun chromeAway(): Float = if (panelShown && frozenPill != null) openFraction() else 0f

    /**
     * 1 with the player fully open, 0 down on the mini player. 0 too while
     * there is no sheet yet, which is where an opening player starts.
     */
    fun openFraction(): Float {
        val travel = travel()
        val offset = offset() ?: return 0f
        if (travel <= 0f) return 0f
        return (1f - offset / travel).coerceIn(0f, 1f)
    }

    /**
     * Whether the player is fully open: null while the sheet cannot say (its
     * offset not read yet, or no travel measured), as happens for a frame or
     * a few at a change of song. Read as "not open", those frames brought the
     * hidden status bar back for a moment at every skip.
     */
    fun fullyOpenOrNull(): Boolean? {
        val travel = travel()
        val offset = offset() ?: return null
        if (travel <= 0f) return null
        return (1f - offset / travel) >= 1f
    }

    /**
     * Whether the mini player's own cover should stand aside, because the
     * player's is on its way to or from it. Not before the sheet has moved at
     * all: the sheet's window can land a frame after the page's, and a cover
     * hidden in that frame is a hole in the bar.
     */
    val coversMiniArt: Boolean
        get() = coversMiniArtState.value

    // Derived, so a reader hears about it twice a transition — when it flips
    // — rather than on every frame of the sheet's travel. Read straight off
    // the fraction, the cover's layer re-ran every frame of an open or a close,
    // and every one of those invalidated the page's whole window behind the
    // player: a full redraw, liquid glass and all, for a cover that hadn't
    // changed.
    private val coversMiniArtState = derivedStateOf {
        attached && artFlying && (openFraction() > 0f || panelShown)
    }
}

/**
 * A cover of the player's that flies to the mini player's cover and back,
 * where the player has no sleeve to do it: the small cover beside the song's
 * name over a Canvas, and the YT Music layout's large cover. The cover gives
 * its place and its picture (see `dockFlier`), and the player draws that
 * picture between the two places, over itself and outside its own fade.
 */
@Stable
internal class CoverFlight {
    /** The cover's picture, recorded while it flies. */
    var layer: GraphicsLayer? = null

    /** The cover where the player has laid it out. */
    var source: LayoutCoordinates? = null

    /** Its corner there. */
    var corner: Dp = 0.dp

    /** Whether it has its picture. */
    var loaded = false

    /** Set by the player for the trip this cover flies. */
    var flying = false

    /** Whether the cover has given its picture to [layer] this trip. */
    var recorded = false

    /**
     * How small the cover is drawn this frame against its size in the player,
     * 1 in its place. Written as the player draws it; for a cover that rounds
     * its own corners, which are drawn that much smaller with it.
     */
    var scale = 1f

    /** Whether the player cuts the corners as it draws the cover; else the cover's own shape does. */
    var clips = true

    /**
     * Whether it goes in a straight line on screen between its place in the
     * player and its place on the pill, at the trip's own pace.
     *
     * The sleeve and the large cover are at the top of the player, and ride
     * up and down with the panel's top edge. The song's name, its artist
     * and the small cover beside them are low in the player: carried the
     * same way, they left their row, went up the screen to the panel's top
     * edge and came down again with it, alone above an emptying player.
     * Straight, they move the short way down the screen into the pill and
     * the panel closes round them.
     */
    var straight = false

    /** For the song's name and artist: the size of the name's type and the height of its line, in pixels. */
    var fontPx = 0f
    var linePx = 0f

    /** Whether the cover is on screen with its picture, and so can fly. */
    fun ready(): Boolean = loaded && layer != null && source?.isAttached == true

    /** The trip is over: the cover is drawn in its own place again. */
    fun land() {
        flying = false
        recorded = false
        scale = 1f
    }
}

/**
 * Top-bar chrome recorded while the player's cover is in flight so `dockHost`
 * can paint it over the flying cover at the player's own fade alpha.
 */
@Stable
internal class TopChromeOverlay {
    var layer: GraphicsLayer? = null
    var source: LayoutCoordinates? = null
    var recorded = false

    fun land() {
        recorded = false
    }
}

/**
 * Records this top-bar chrome while [PlayerDock.artFlight] is flying so
 * `dockHost` draws it above the expanding/collapsing cover instead of behind
 * it. At rest (or when [active] is false) draws inline with no extra layer.
 */
@Composable
internal fun Modifier.dockTopChrome(active: Boolean): Modifier {
    val dock = LocalPlayerDock.current ?: return this
    val overlay = dock.topChrome
    val layer = rememberGraphicsLayer()
    DisposableEffect(overlay, layer) {
        onDispose {
            if (overlay.layer === layer) {
                overlay.layer = null
                overlay.source = null
                overlay.recorded = false
            }
        }
    }
    return this
        .onGloballyPositioned {
            if (active) {
                overlay.layer = layer
                overlay.source = it
            } else if (overlay.layer === layer) {
                overlay.layer = null
                overlay.source = null
                overlay.recorded = false
            }
        }
        .drawWithContent {
            val open = dock.openFraction()
            if (active && dock.artFlight.flying && overlay.layer === layer && open < 1f) {
                layer.record { this@drawWithContent.drawContent() }
                overlay.recorded = true
            } else {
                if (overlay.layer === layer) overlay.recorded = false
                drawContent()
            }
        }
}

/**
 * Makes this the cover that [flight] flies to the mini player and back: its
 * place is the player's end of the trip, and while it flies it gives its
 * picture to the player to draw (see `dockHost` in NowPlayingScreen) instead
 * of drawing it here. [loaded]: it has a picture to give. [clips]: the player
 * rounds the flying picture's corners, from [corner] to the mini player's;
 * false for a cover that reshapes itself off [CoverFlight.scale].
 */
@Composable
internal fun Modifier.dockFlier(
    dock: PlayerDock?,
    flight: CoverFlight?,
    corner: Dp,
    loaded: Boolean,
    clips: Boolean = true,
    /** How much of the cover shows where it stands in something fading: the flying picture fades with it. */
    alpha: () -> Float = { 1f },
    /** For words: see [CoverFlight.fontPx]. */
    fontPx: Float = 0f,
    linePx: Float = 0f,
    /** See [CoverFlight.straight]. */
    straight: Boolean = false,
): Modifier {
    if (dock == null || flight == null) return this
    val layer = rememberGraphicsLayer()
    // Two of these can stand on one flight for a moment (one song's cover
    // fading into the next's): the one placed last has it, and each speaks
    // only for itself.
    val mine = remember { BooleanArray(1) }
    val type = remember { FloatArray(2) }
    SideEffect {
        mine[0] = loaded
        type[0] = fontPx
        type[1] = linePx
        if (flight.layer === layer) {
            flight.loaded = loaded
            flight.fontPx = fontPx
            flight.linePx = linePx
        }
    }
    DisposableEffect(flight, layer) {
        onDispose {
            if (flight.layer === layer) {
                flight.layer = null
                flight.source = null
                flight.loaded = false
            }
        }
    }
    return this
        .onGloballyPositioned {
            flight.layer = layer
            flight.source = it
            flight.corner = corner
            flight.clips = clips
            flight.straight = straight
            flight.loaded = mine[0]
            flight.fontPx = type[0]
            flight.linePx = type[1]
        }
        .drawWithContent {
            // Read whatever comes of it, so every frame of a trip draws this again.
            val open = dock.openFraction()
            if (flight.flying && flight.layer === layer && open < 1f) {
                layer.record { this@drawWithContent.drawContent() }
                layer.alpha = alpha().coerceIn(0f, 1f)
                flight.recorded = true
            } else {
                drawContent()
            }
        }
}

/**
 * Makes these the song's name and artist that fly to the mini player's and
 * back with the player: [titleStyle] is the name's type. [flies]: they are
 * the player's main face, not a header over the lyrics or the queue.
 */
@Composable
internal fun Modifier.dockCredits(titleStyle: TextStyle, flies: Boolean): Modifier {
    val dock = LocalPlayerDock.current ?: return this
    val density = LocalDensity.current
    val fontPx = with(density) { titleStyle.fontSize.takeIf { it.isSp }?.toPx() ?: 0f }
    val linePx = with(density) {
        val line = titleStyle.lineHeight
        when {
            line.isSp -> line.toPx()
            line.isEm -> line.value * fontPx
            else -> fontPx * 1.3f
        }
    }
    return dockFlier(
        dock = dock,
        flight = dock.textFlight,
        corner = 0.dp,
        loaded = flies && fontPx > 0f,
        clips = false,
        alpha = { dockTextCrossAt(dock.openFraction()) },
        fontPx = fontPx,
        linePx = linePx,
        straight = true,
    )
}

/**
 * How much of the player's flying name and artist shows, [t] of the way
 * open; the pill's own words, which travel with them at the same place and
 * size, are the rest. The two cross in the middle of the trip, where the
 * words move fast, and not at either end: the pill's words are set in their
 * own type, and the two side by side at rest read as a second, blurred copy
 * laid over the words.
 */
internal fun dockTextCrossAt(t: Float): Float {
    val x = ((t - DOCK_TEXT_CROSS_FROM) / (DOCK_TEXT_CROSS_UNTIL - DOCK_TEXT_CROSS_FROM)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

// Only the first and last of the way, where the player's words, at the pill's
// size, stand on the pill's own, line on line: the one becomes the other in
// place (their type's weight and colour), and is never two sets of words.
internal const val DOCK_TEXT_CROSS_FROM = 0.0f
const val DOCK_TEXT_CROSS_UNTIL = 0.08f

/**
 * Makes this one line of the player's song credits ([artist]: the artist's,
 * else the name's) that flies to the same line on the mini player and back:
 * [style] is its type, which sets how small it is drawn on the pill.
 */
@Composable
internal fun Modifier.dockCreditsLine(style: TextStyle, artist: Boolean, flies: Boolean): Modifier {
    val dock = LocalPlayerDock.current ?: return this
    val density = LocalDensity.current
    val fontPx = with(density) { style.fontSize.takeIf { it.isSp }?.toPx() ?: 0f }
    val linePx = with(density) {
        val line = style.lineHeight
        when {
            line.isSp -> line.toPx()
            line.isEm -> line.value * fontPx
            else -> fontPx * 1.3f
        }
    }
    return dockFlier(
        dock = dock,
        flight = if (artist) dock.artistFlight else dock.titleFlight,
        corner = 0.dp,
        loaded = flies && fontPx > 0f,
        clips = false,
        alpha = { dockTextCrossAt(dock.openFraction()) },
        fontPx = fontPx,
        linePx = linePx,
        straight = true,
    )
}

/**
 * The name's line ([artist] false) or the artist's within the pill's block of
 * words [text]: the block's height shared between the two lines as their
 * type's line heights share it. Null for an artist line where the pill has
 * none ([artistLinePx] 0), or where the block is too short to hold one.
 * Pure, for the tests.
 */
internal fun miniLineIn(text: Rect, titleLinePx: Float, artistLinePx: Float, artist: Boolean): Rect? {
    val both = titleLinePx + artistLinePx
    val hasArtist = artistLinePx > 0f && both > 0f && text.height > titleLinePx * 1.25f
    if (!hasArtist) {
        return if (artist) null else text
    }
    val titleHeight = text.height * titleLinePx / both
    return if (artist) {
        Rect(text.left, text.top + titleHeight, text.right, text.bottom)
    } else {
        Rect(text.left, text.top, text.right, text.top + titleHeight)
    }
}

/**
 * The rect of a cover in flight, [t] of the way from the mini player's cover
 * ([mini]) to its place in the open player ([open]). Its corner moves with
 * the trip; its size is eased at both ends, so for the slow last of the way
 * home it is the mini player's cover already, and only moving.
 */
internal fun dockRect(mini: Rect, open: Rect, t: Float): Rect {
    val x = t.coerceIn(0f, 1f)
    val s = x * x * (3f - 2f * x)
    val left = mini.left + (open.left - mini.left) * x
    val top = mini.top + (open.top - mini.top) * x
    return Rect(
        left = left,
        top = top,
        right = left + mini.width + (open.width - mini.width) * s,
        bottom = top + mini.height + (open.height - mini.height) * s,
    )
}

/**
 * How much of the player itself shows, [t] of the way open, on its way to and
 * from the mini player: whole for the top of the trip, where it is most of
 * the screen, then fading, and gone a little before the cover lands, so that
 * the cover lands on the pill and not on a ghost of the player. Eased at both
 * ends: nothing of it starts or stops fading in one frame.
 */
internal fun dockFadeAt(t: Float): Float {
    val x = ((t - DOCK_FADE_GONE) / (DOCK_FADE_WHOLE - DOCK_FADE_GONE)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** The player has faded out with this much of the way down still to go. */
internal const val DOCK_FADE_GONE = 0.15f

/** The player is whole from this far open. */
internal const val DOCK_FADE_WHOLE = 0.72f

/**
 * How far open the player can be, on its way up, and still have a cover take
 * off from the pill: past this the pill's own cover has faded, and a cover
 * that only then had its picture would appear in mid-air.
 */
internal const val FLIGHT_TAKEOFF_UNTIL = 0.12f

/**
 * Near enough to its end for a spring on a fraction (a scale, how far a swipe
 * has gone) to stop there. The default is a hundredth, and a hundredth of a
 * thing the size of the screen is a jump that can be seen as it stops.
 */
internal const val FRACTION_SETTLED = 0.0005f

/** The parts of the pill's row on the panel: see [PlayerDock.pillRowAlpha]. */
enum class PillRowPart { ROW, OTHERS, WORDS }

/** How far open the player is when the last of the cover's hairline has left its artwork. */
internal const val COVER_EDGE_UNTIL = 0.5f

/** [PlayerDock.miniArtEdge] for an open fraction of [open]. */
internal fun coverEdgeAt(open: Float): Float =
    (1f - open / COVER_EDGE_UNTIL).coerceIn(0f, 1f)

/** How far open the panel is before any of the player's fill comes over the pill. */
internal const val PILL_HOLD = 0.06f

/** [PlayerDock.panelFill] for an open fraction of [open]. */
internal fun panelFillAt(open: Float, until: Float): Float =
    ((open - PILL_HOLD) / until).coerceIn(0f, 1f)

/** How far the panel is open when its width has reached the screen's: gradual, not at once. */
private const val PANEL_WIDE_AT = 0.8f

/** How far the panel is open when its bottom has reached the screen's. */
private const val PANEL_DEEP_AT = 0.4f

/** The panel's width curve: 0 on the pill, 1 once it is as wide as the screen, for open fraction [t]. */
internal fun panelWideEase(t: Float): Float {
    val x = (t / PANEL_WIDE_AT).coerceIn(0f, 1f)
    return 1f - (1f - x) * (1f - x)
}

/** How far open the player is before the flying cover takes any of the controls' scrim. */
internal const val DOCK_SCRIM_FROM = 0.6f

/**
 * How much of the scrim behind the controls the flying cover wears, for an
 * open fraction of [open]: none for most of the trip, where the cover is
 * crossing the controls and would only be dimmed by it, then eased in until
 * the player is fully open, where the cover sits under the whole of it.
 */
internal fun dockScrimShare(open: Float): Float {
    val x = ((open - DOCK_SCRIM_FROM) / (1f - DOCK_SCRIM_FROM)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/**
 * What is left for the scrim under the flying cover to draw, when the cover
 * wears [over] of a scrim of [alpha]: one drawn over the other comes to
 * [alpha] exactly, so nothing seen through the cover is darkened twice.
 */
internal fun scrimUnderCover(alpha: Float, over: Float): Float {
    val a = alpha.coerceIn(0f, 1f)
    val o = over.coerceIn(0f, a)
    return if (o >= 1f) 0f else ((a - o) / (1f - o)).coerceIn(0f, 1f)
}

/** The [PlayerDock] around the player, if its host has a mini player to dock into. */
val LocalPlayerDock = staticCompositionLocalOf<PlayerDock?> { null }
