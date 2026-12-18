package com.sudhanshu.musicpaglu

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.unit.Dp
import com.sudhanshu.musicpaglu.ui.components.glassAccentFill
import com.sudhanshu.musicpaglu.ui.components.liquidGlass
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.data.model.HomeChip
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.settings.AppStyle
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.ui.components.LocalAmbientAccent
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.tourAnchor
import com.sudhanshu.musicpaglu.ui.components.appStyle
import com.sudhanshu.musicpaglu.ui.components.styleSurfaceWithoutBackdrop
import com.sudhanshu.musicpaglu.ui.components.lightweightLiquidGlass
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import coil3.SingletonImageLoader
import com.sudhanshu.musicpaglu.ui.screens.SpeedDialIntro
import com.sudhanshu.musicpaglu.ui.screens.speedDialArtRequest
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Home filtered to one of YouTube Music's category chips ("Relax",
 * "Energize", "Workout" ...). Kept here and not as locals of the app's main
 * composable: every local one of that composable's lambdas reads is one more
 * argument to it, and those are counted (see MainActivityClassSizeTest).
 *
 * While a chip is selected, Home is drawn from YouTube Music's Home feed for
 * that chip, which is made for the signed-in account: the dial holds only that
 * feed's picks (no pins, no die, no history tile), and the shelves under it are
 * that feed's. Selecting the chip again, or a tap on the mark, goes back to
 * the whole of Home. A selection is not kept from one launch to the next.
 */
internal object HomeCategory {
    /** The chip Home is filtered to, or null for the whole of Home. */
    var selected: HomeChip? by mutableStateOf<HomeChip?>(null)
        private set

    /** The selected chip's feed: its shelves, in YouTube's order. */
    var feed: UiState<List<HomeShelf>> by mutableStateOf<UiState<List<HomeShelf>>>(UiState.Loading)
        private set

    /** Whether the next page of [feed] is being read. */
    var loadingMore by mutableStateOf(false)
        private set

    val active: Boolean get() = selected != null

    /**
     * The chip row's height in px, as last measured, or 0 with no chips. The
     * held row ([HomeCategoryPinnedRow]) takes this much room under the top
     * bar, so Home's feed comes to rest below it, not under it. Read only
     * when a fling settles, so it is not state.
     */
    var rowHeightPx: Int = 0

    private val scope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    private var job: Job? = null
    private var moreJob: Job? = null
    private var continuation: String? = null
    private val seenTitles = HashSet<String>()

    /** The chips the last Home read carried, kept for the next launch to show at once. */
    private var savedChips by mutableStateOf<List<HomeChip>>(emptyList())
    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null

    /** Selects [chip], or, when it is the one selected, goes back to the whole of Home. */
    fun toggle(chip: HomeChip) {
        if (selected?.params == chip.params) {
            clear()
        } else {
            selected = chip
            feed = UiState.Loading
            load(chip)
        }
    }

    /** Back to the whole of Home. */
    fun clear() {
        job?.cancel()
        moreJob?.cancel()
        // The whole of Home's dial comes back in the same sweep; its art is
        // still in memory from before.
        if (selected != null) SpeedDialIntro.requestSweep()
        selected = null
        feed = UiState.Loading
        continuation = null
        loadingMore = false
        seenTitles.clear()
    }

    /**
     * Reads the selected chip's feed again: a pull to refresh, or a retry.
     * The feed showing stays until the new one is in.
     */
    fun reload() {
        val chip = selected ?: return
        load(chip)
    }

    private fun load(chip: HomeChip) {
        job?.cancel()
        moreJob?.cancel()
        loadingMore = false
        job = scope.launch {
            val page = YtMusicRepository.homeCategory(chip.params).getOrElse { failure ->
                if (selected?.params == chip.params && feed !is UiState.Success) {
                    feed = UiState.Error(failure.message ?: failure.javaClass.simpleName)
                }
                return@launch
            }
            if (selected?.params != chip.params) return@launch
            val seen = HashSet<String>()
            val shelves = page.shelves.filter { seen.add(it.title.lowercase(Locale.ROOT)) }
            // The dial's first page of art into memory before the dial shows,
            // so its tiles all come in together, in one sweep.
            preloadDialArt(shelves)
            if (selected?.params != chip.params) return@launch
            seenTitles.clear()
            seenTitles.addAll(seen)
            continuation = page.continuation
            SpeedDialIntro.requestSweep()
            feed = UiState.Success(shelves)
        }
    }

    private suspend fun preloadDialArt(shelves: List<HomeShelf>) {
        val context = appContext ?: return
        if (!CustomizationSettings.speedDials.value) return
        val firstPage = (arrange(UiState.Success(shelves), speedDialsOn = true) as? UiState.Success)
            ?.data?.firstOrNull()?.items.orEmpty()
            .take(SPEED_DIAL_COLUMNS * CustomizationSettings.speedDialRows.value)
        val loader = SingletonImageLoader.get(context)
        withTimeoutOrNull(DIAL_ART_WAIT_MS) {
            coroutineScope {
                firstPage.forEach { item -> launch { loader.execute(speedDialArtRequest(context, item.thumbnailUrl)) } }
            }
        }
    }

    /** The next page of the selected chip's feed, as the list nears its end. */
    fun loadMore() {
        val chip = selected ?: return
        val token = continuation ?: return
        if (loadingMore) return
        loadingMore = true
        moreJob = scope.launch {
            YtMusicRepository.moreHome(token).onSuccess { page ->
                if (selected?.params != chip.params) return@onSuccess
                val existing = (feed as? UiState.Success)?.data.orEmpty()
                val added = page.shelves.filter { seenTitles.add(it.title.lowercase(Locale.ROOT)) }
                // A page with nothing new: the feed has come round again.
                continuation = page.continuation.takeIf { added.isNotEmpty() }
                if (added.isNotEmpty()) feed = UiState.Success(existing + added)
            }
            if (selected?.params == chip.params) loadingMore = false
        }
    }

    /** Reads the chips saved by the last launch, once. */
    fun attach(context: Context) {
        if (prefs != null) return
        appContext = context.applicationContext
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        savedChips = readChips(p.getString(KEY_CHIPS, null))
    }

    /** Keeps [chips] for the next launch, when they differ from what is kept. */
    fun save(chips: List<HomeChip>) {
        if (chips.isEmpty() || chips == savedChips) return
        savedChips = chips
        prefs?.edit()?.putString(KEY_CHIPS, writeChips(chips))?.apply()
    }

    /** The chips to show: this launch's, or until Home has been read, the last launch's. */
    fun chips(live: List<HomeChip>): List<HomeChip> = live.ifEmpty { savedChips }

    /**
     * Home as it is drawn while a chip is selected: a dial of the feed's picks
     * (when the dials are on), then the feed's shelves.
     */
    fun arrange(feed: UiState<List<HomeShelf>>, speedDialsOn: Boolean): UiState<List<HomeShelf>> {
        if (feed !is UiState.Success) return feed
        val shelves = feed.data.filterNot { it.title.equals(CustomizationSettings.SPEED_DIAL_TITLE, ignoreCase = true) }
        val dial = if (speedDialsOn) CustomizationSettings.assembleDial(emptyList(), dialPicks(shelves)) else emptyList()
        return UiState.Success(
            if (dial.isEmpty()) shelves else listOf(HomeShelf(CustomizationSettings.SPEED_DIAL_TITLE, dial)) + shelves,
        )
    }

    /**
     * The dial's picks from a chip's shelves: one from each shelf in turn, in
     * the feed's order, so the mixes, the songs and the playlists all have a
     * place on the dial's first page.
     */
    fun dialPicks(shelves: List<HomeShelf>): List<ShelfItem> {
        val longest = shelves.maxOfOrNull { it.items.size } ?: 0
        val picks = ArrayList<ShelfItem>()
        for (round in 0 until longest) {
            shelves.forEach { shelf -> shelf.items.getOrNull(round)?.let(picks::add) }
        }
        return picks
    }

    internal fun readChips(stored: String?): List<HomeChip> {
        if (stored.isNullOrBlank()) return emptyList()
        return runCatching {
            val json = JSONArray(stored)
            (0 until json.length()).mapNotNull { i ->
                val o = json.getJSONObject(i)
                val title = o.optString("title")
                val params = o.optString("params")
                if (title.isBlank() || params.isBlank()) null else HomeChip(title, params)
            }
        }.getOrDefault(emptyList())
    }

    internal fun writeChips(chips: List<HomeChip>): String {
        val json = JSONArray()
        chips.forEach { json.put(JSONObject().put("title", it.title).put("params", it.params)) }
        return json.toString()
    }

    private const val PREFS = "home_categories"
    private const val SPEED_DIAL_COLUMNS = 3

    /** The longest the dial waits for its art before it comes in anyway. */
    private const val DIAL_ART_WAIT_MS = 2_500L
    private const val KEY_CHIPS = "chips"
}

/**
 * Home as Home's list draws it while a chip is selected, or null while none
 * is. Another account's chips are another account's: a change of account
 * goes back to the whole of Home.
 */
@Composable
internal fun rememberCategoryHome(account: Any?, speedDialsOn: Boolean, hidden: Set<String>): UiState<List<HomeShelf>>? {
    val first = remember { arrayOf<Any?>(account) }
    LaunchedEffect(account) {
        if (first[0] != account) {
            first[0] = account
            HomeCategory.clear()
        }
    }
    val chip = HomeCategory.selected
    val feed = HomeCategory.feed
    return remember(chip, feed, speedDialsOn, hidden) {
        if (chip == null) null else HomeCategory.arrange(feed, speedDialsOn)
    }
}

/** Home's category chips, beside the mark: for [com.sudhanshu.musicpaglu.ui.screens.HomeScreen]'s mark row. */
internal val HomeCategoryRow: @Composable () -> Unit = { HomeCategoryChips(floating = false) }

/** The room the held chip row takes under the top bar, in px: for HomeScreen's feedHeldRoomPx. */
internal val HomeCategoryHeldRoom: () -> Int = { HomeCategory.rowHeightPx }

/**
 * The category chips again, held under the top bar while Home is scrolled
 * down into its feed (the "For You" part, or the category's): drawn over the
 * pages, as the mark is. [inFeed] says whether the list is down there.
 */
@Composable
internal fun BoxScope.HomeCategoryPinnedRow(inFeed: () -> Boolean, top: Dp) {
    val latest by rememberUpdatedState(inFeed)
    val shown by remember { derivedStateOf { latest() } }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(220)) + slideInVertically(tween(280)) { -it / 3 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(220)) { -it / 3 },
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(top = top),
    ) {
        HomeCategoryChips(floating = true)
    }
}

/**
 * The row of category chips: scrolls sideways, in the app style (Glass,
 * Frost or Solid). The selected chip is filled with the accent and gives a
 * small spring as it is chosen. [floating]: the row held over the pages,
 * under the top bar, rather than the one in Home's list.
 */
@Composable
private fun HomeCategoryChips(
    floating: Boolean,
    /**
     * Drawn over the pages rather than in Home's list, so the chips are the
     * real glass (or frost) of what scrolls under them, as the bars are.
     */
    overPage: Boolean = floating,
    /**
     * Room before the first chip that is the row's own: the chips scroll out
     * through it, to the row's edge, and are not cut where the first one
     * rests. The row held over Home starts a page margin before its first
     * chip, so at the page's edge its chips go right off the screen.
     */
    leadIn: Dp = if (floating) PAGE_GUTTER else 0.dp,
    /**
     * How much the chips fade out as they scroll into the lead-in, 0 to 1,
     * or null for a row that never does: see [chipRowLeadFade]. Read as the
     * row is drawn.
     */
    leadFade: (() -> Float)? = null,
) {
    val context = LocalContext.current
    remember(context) { HomeCategory.attach(context) }
    val live by YtMusicRepository.homeChips.collectAsStateWithLifecycle()
    LaunchedEffect(live) { HomeCategory.save(live) }
    val chips = HomeCategory.chips(live)
    if (chips.isEmpty()) {
        SideEffect { HomeCategory.rowHeightPx = 0 }
        return
    }
    val selected = HomeCategory.selected
    val haptics = rememberHaptics()
    val rowState = rememberLazyListState()
    // The chosen chip is brought into view: the held row puts it first.
    LaunchedEffect(selected?.params) {
        val at = chips.indexOfFirst { it.params == selected?.params }
        if (at < 0) return@LaunchedEffect
        if (floating) {
            rowState.scrollToItem(at)
            return@LaunchedEffect
        }
        val shown = rowState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == at }
        val end = rowState.layoutInfo.viewportEndOffset
        if (shown == null || shown.offset < 0 || shown.offset + shown.size > end) rowState.animateScrollToItem(at)
    }
    LazyRow(
        state = rowState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(start = leadIn, end = PAGE_GUTTER),
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { HomeCategory.rowHeightPx = it.height }
            // Where the mood badges are, for the onboarding tour's spotlight.
            .tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.MOOD_CHIPS)
            .then(if (leadFade == null) Modifier else Modifier.chipRowLeadFade(rowState, leadIn, leadFade)),
    ) {
        items(chips, key = { it.params }) { chip ->
            CategoryChip(
                title = chip.title,
                selected = chip.params == selected?.params,
                overPage = overPage,
                onClick = {
                    haptics.play(Haptic.Select)
                    HomeCategory.toggle(chip)
                },
            )
        }
    }
}

@Composable
private fun CategoryChip(title: String, selected: Boolean, overPage: Boolean, onClick: () -> Unit) {
    // The accent the tab bar's selected tab wears; in the Google theme its
    // second accent, in the tone the mini player and the die wear (white words).
    val google = com.sudhanshu.musicpaglu.ui.components.googleTheme()
    val accent = if (google) {
        com.sudhanshu.musicpaglu.ui.player.rememberSecondaryAccentTone()
    } else {
        LocalAmbientAccent.current ?: LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    }
    val style = appStyle()
    // Glass and Frost let a touch of their blur through the accent, so the
    // chosen chip reads as tinted glass and not as paint on it.
    val fillAlpha = if (style == AppStyle.SOLID) 1f else CHIP_GLASS_FILL
    val fill by animateColorAsState(
        targetValue = accent.copy(alpha = if (selected) fillAlpha else 0f),
        animationSpec = tween(CHIP_FILL_MS),
        label = "chipFill",
    )
    val ink by animateColorAsState(
        targetValue = when {
            !selected -> MaterialTheme.colorScheme.onBackground
            google -> Color.White
            accent.luminance() > 0.5f -> Color.Black
            else -> Color.White
        },
        animationSpec = tween(CHIP_FILL_MS),
        label = "chipInk",
    )
    // Chosen, the chip dips and springs back; let go, it only loses its fill.
    val scale = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !seen) {
            scale.snapTo(CHIP_PRESS_SCALE)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        seen = selected
    }
    // In Home's list, Frost and Solid take the held row's own fill and
    // hairline; Glass keeps its lightweight look (null).
    val inList = Modifier.styleSurfaceWithoutBackdrop(CHIP_SHAPE, carriesText = true)
    // The Google theme: the bars' flat fill, no rim, held or in the list.
    val googleFill = com.sudhanshu.musicpaglu.ui.components.googleSurfaceHigh()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .then(
                if (googleFill != null) {
                    Modifier.clip(CHIP_SHAPE).background(googleFill)
                } else if (overPage) {
                    // Over the pages, as the bars are: the real glass (or
                    // frost, or solid fill) of the page scrolling under it.
                    Modifier.liquidGlass(CHIP_SHAPE, carriesText = true, extra = true)
                } else {
                    // In Home's list, which is what the bars' glass samples,
                    // so nothing is sampled here: Glass gives the bars' tint,
                    // light and rim. Frost and Solid give the same fill and
                    // hairline as the held row, so the chips do not change
                    // as Home scrolls from the dial into its feed (a pale
                    // veil here made them bright beside the held ones).
                    inList ?: Modifier.lightweightLiquidGlass(
                        CHIP_SHAPE,
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    )
                },
            )
            // The accent is laid on the glass under its light and rim; an
            // opaque fill over the glass hid both on the held row.
            .glassAccentFill(CHIP_SHAPE, fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = title,
            color = ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.W600,
            maxLines = 1,
        )
    }
}


/**
 * Where the row of chips held over Home starts, in px from the screen's left
 * edge: [leadInPx] before its first chip, which is beside the mark at rest
 * ([besideMarkPx]) and at the page's margin once the mark has risen into the
 * top bar ([rise] at 1). The margin is the row's lead-in, so the risen row
 * starts at the screen's edge and its chips scroll off the screen.
 */
internal fun chipRowStart(besideMarkPx: Float, leadInPx: Float, rise: Float): Float {
    val firstChip = androidx.compose.ui.util.lerp(besideMarkPx, leadInPx, rise.coerceIn(0f, 1f))
    return (firstChip - leadInPx).coerceAtLeast(0f)
}

/**
 * How wide the fade at the row's start is, in px: the lead-in before the first
 * chip, and [extraPx] more, taken up over the first [extraPx] of the scroll.
 * A row at its start so fades nothing but its own empty lead-in, and its first
 * chip is whole.
 */
internal fun chipLeadFadeWidth(leadInPx: Float, scrolledPx: Float, extraPx: Float): Float =
    leadInPx.coerceAtLeast(0f) + scrolledPx.coerceIn(0f, extraPx.coerceAtLeast(0f))

/**
 * Whether the fade is drawn at all: only where it is asked for ([strength]
 * over 0) and there is a chip in the lead-in to fade (the row is scrolled).
 */
internal fun chipLeadFadeOn(strength: Float, scrolledPx: Float): Boolean = strength > 0f && scrolledPx > 0f

/**
 * Fades the chips out at the row's start, over its lead-in, in place of the
 * sharp cut where the row ends: beside Home's mark the row ends at the mark's
 * edge, and a chip scrolled that way went under a straight line there. A quick
 * fade: [leadIn] and [CHIP_LEAD_FADE_EXTRA] wide, to nothing at the row's
 * edge. The right end is left as it is, at the screen's edge.
 *
 * [strength] is how much of it there is, 0 to 1: none where the row runs to
 * the screen's edge. Read as the row is drawn, as the row's scroll is, so a
 * scroll only redraws the mask. The row is drawn through a layer of its own
 * only while there is something to fade: at rest, and with no fade asked for,
 * it is drawn as it always was. That layer is [CHIP_FADE_BLEED] taller than
 * the row above and below, for the light the glass throws past a chip's edge.
 */
private fun Modifier.chipRowLeadFade(state: LazyListState, leadIn: Dp, strength: () -> Float): Modifier {
    fun scrolled(extraPx: Float): Float =
        if (state.firstVisibleItemIndex > 0) extraPx else state.firstVisibleItemScrollOffset.toFloat()
    return this
        .layout { measurable, constraints ->
            val bleed = CHIP_FADE_BLEED.roundToPx()
            val placeable = measurable.measure(constraints.offset(vertical = 2 * bleed))
            layout(placeable.width, (placeable.height - 2 * bleed).coerceAtLeast(0)) { placeable.place(0, -bleed) }
        }
        .graphicsLayer {
            val on = chipLeadFadeOn(strength(), scrolled(CHIP_LEAD_FADE_EXTRA.toPx()))
            compositingStrategy = if (on) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            val extra = CHIP_LEAD_FADE_EXTRA.toPx()
            val by = strength().coerceIn(0f, 1f)
            val scrolledPx = scrolled(extra)
            if (!chipLeadFadeOn(by, scrolledPx)) return@drawWithContent
            val width = chipLeadFadeWidth(leadIn.toPx(), scrolledPx, extra).coerceAtMost(size.width)
            if (width <= 0f) return@drawWithContent
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 1f - by),
                    1f to Color.Black,
                    startX = 0f,
                    endX = width,
                ),
                topLeft = Offset.Zero,
                size = Size(width, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        .layout { measurable, constraints ->
            val bleed = CHIP_FADE_BLEED.roundToPx()
            val placeable = measurable.measure(constraints.offset(vertical = -2 * bleed))
            layout(placeable.width, placeable.height + 2 * bleed) { placeable.place(0, bleed) }
        }
}

/** The fade past the lead-in, once the row is scrolled: with the page margin, 22 dp in all. */
private val CHIP_LEAD_FADE_EXTRA = 6.dp

/** Room above and below the row in the fade's layer. */
private val CHIP_FADE_BLEED = 12.dp

private val CHIP_SHAPE = RoundedCornerShape(12.dp)
private const val CHIP_FILL_MS = 240
private const val CHIP_GLASS_FILL = 0.86f
private const val CHIP_PRESS_SCALE = 0.88f

/**
 * Home's category chips, over the page and above the blur at the top of the
 * screen, where the list had them beside the mark: they stay there as the
 * page scrolls under them, and move over to the page's edge as the mark goes
 * up into the top bar. [listState] is Home's list, [top] the top bar's
 * content padding.
 */
@Composable
internal fun BoxScope.HomeCategoryFixedRow(
    visible: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    top: Dp,
    /** How far the mark is held up into the top bar whatever the scroll: see HomeStickyLogo. */
    lift: () -> Float = { 0f },
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.align(Alignment.TopStart),
    ) {
        // The mark's figures: see HomeStickyLogo. At rest it is 20 dp above
        // [top], HOME_LOGO_LARGE high, and the chips' foot is on its foot.
        val travel = with(density) { 48.dp.toPx() }
        val rest = with(density) { com.sudhanshu.musicpaglu.ui.components.HOME_LOGO_RESERVE.toPx() }
        val besideMark = com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER +
            com.sudhanshu.musicpaglu.ui.components.HOME_LOGO_WIDTH + 14.dp
        // The row's own room before its first chip: a page margin.
        val leadIn = com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
        Box(
            Modifier
                .padding(top = top - 20.dp)
                .fillMaxWidth()
                .height(com.sudhanshu.musicpaglu.ui.components.HOME_LOGO_LARGE)
                .layout { measurable, constraints ->
                    // In from the mark's side to the page's edge as the mark rises.
                    val rise = com.sudhanshu.musicpaglu.ui.components.homeMarkRise(listState, travel, rest, lift())
                    // The first chip out to the page's own margin, and the
                    // row itself to the screen's edge: with the mark up in
                    // the top bar (the Artists page, the feed) nothing is
                    // beside the chips, and they scroll right off the screen
                    // on the left as they do on the right. The row was laid
                    // from its first chip's place, and cut them there.
                    // Beside the mark the row ends at the mark's edge, where
                    // its chips fade out: see [chipRowLeadFade].
                    val start = chipRowStart(besideMark.toPx(), leadIn.toPx(), rise).toInt()
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = 0,
                            maxWidth = (constraints.maxWidth - start).coerceAtLeast(0),
                        ),
                    )
                    layout(constraints.maxWidth, placeable.height) { placeable.place(start, 0) }
                },
            contentAlignment = Alignment.BottomStart,
        ) {
            // Held over the page as it scrolls under them: the real glass,
            // with its blur. As plain list chips they were see-through with
            // none, in the glass theme.
            HomeCategoryChips(
                floating = false,
                overPage = true,
                leadIn = leadIn,
                // Beside the mark, where the row ends at the mark's edge. Up
                // in the top bar the mark is out of the chips' way, and they
                // go to the screen's edge whole.
                leadFade = { 1f - com.sudhanshu.musicpaglu.ui.components.homeMarkRise(listState, travel, rest, lift()) },
            )
        }
    }
}
