package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.MoodGenre
import com.sudhanshu.musicpaglu.data.model.MoodGenreSection
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.settings.ExploreCategoryPins
import com.sudhanshu.musicpaglu.data.settings.exploreCategoryKey
import com.sudhanshu.musicpaglu.ui.components.MessageState
import com.sudhanshu.musicpaglu.ui.components.PAGE_GUTTER
import com.sudhanshu.musicpaglu.ui.components.PullToRefresh
import com.sudhanshu.musicpaglu.ui.components.ShimmerBox
import com.sudhanshu.musicpaglu.ui.components.feedSkeleton
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import com.sudhanshu.musicpaglu.ui.player.PlayerSettings
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: UiState<List<MoodGenreSection>>,
    listState: LazyListState,
    onCategoryClick: (MoodGenre) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /** The big "Explore" heading; the desktop's pages carry none. */
    showTitle: Boolean = true,
    /** On the heading: the app's way of docking it into the top bar as the page scrolls. */
    titleModifier: Modifier = Modifier,
    /** Saved canonical keys ([exploreCategoryKey]) of categories pinned to the top, in order. */
    pinnedCategoryKeys: List<String> = emptyList(),
    /** Called when the user chooses Pin / Unpin from a category's long-press menu. */
    onToggleCategoryPin: ((MoodGenre) -> Unit)? = null,
    /** Called after a long-press drag finishes reordering pinned categories (keys in new order). */
    onReorderPinnedCategories: ((List<String>) -> Unit)? = null,
) {
    var draggingPinned by remember { mutableStateOf(false) }

    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = moodColumns(maxWidth)
            // Pinned first, in the order dragged to; the rest as the server gives them.
            val allItems = remember(state) {
                (state as? UiState.Success)?.data.orEmpty().flatMap(MoodGenreSection::items)
                    .distinctBy { it.exploreCategoryKey() }
            }
            val (pinnedItems, unpinnedItems) = remember(allItems, pinnedCategoryKeys) {
                ExploreCategoryPins.partition(allItems, pinnedCategoryKeys)
            }
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                userScrollEnabled = !draggingPinned,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (showTitle) {
                    item(key = "explore-title") {
                        Text(
                            text = stringResource(Res.string.explore),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            // 14dp under the title, the same gap Library leaves
                            // above its first card (8dp title + 6dp Replay row).
                            modifier = Modifier.padding(
                                start = PAGE_GUTTER,
                                end = PAGE_GUTTER,
                                top = 8.dp,
                                bottom = 14.dp,
                            ).then(titleModifier),
                        )
                    }
                }
                when (state) {
                    UiState.Loading -> item(key = "explore-loading") { ExploreSkeletonRows(columns) }
                    is UiState.Error -> item(key = "explore-error") {
                        MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                    }
                    is UiState.Success -> {

                        if (pinnedItems.isNotEmpty()) {
                            item(key = "explore-pinned-header") {
                                ExploreSectionHeader(
                                    title = stringResource(Res.string.pinned),
                                    showPinIcon = true,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = PAGE_GUTTER,
                                            end = PAGE_GUTTER,
                                            top = 2.dp,
                                            bottom = 10.dp,
                                        ),
                                )
                            }
                            item(key = "explore-pinned-grid") {
                                PinnedMoodGrid(
                                    items = pinnedItems,
                                    columns = columns,
                                    onCategoryClick = onCategoryClick,
                                    onUnpin = onToggleCategoryPin,
                                    onReorder = onReorderPinnedCategories,
                                    onDragActiveChange = { draggingPinned = it },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                            if (unpinnedItems.isNotEmpty()) {
                                item(key = "explore-all-header") {
                                    ExploreSectionHeader(
                                        title = stringResource(Res.string.explore_all_categories),
                                        showPinIcon = false,
                                        modifier = Modifier
                                            .animateItem()
                                            .padding(
                                                start = PAGE_GUTTER,
                                                end = PAGE_GUTTER,
                                                top = 8.dp,
                                                bottom = 10.dp,
                                            ),
                                    )
                                }
                            }
                        }

                        val rows = unpinnedItems.chunked(columns)
                        items(
                            items = rows,
                            key = { row -> "row-${row.first().exploreCategoryKey()}" },
                        ) { row ->
                            MoodGenreRow(
                                row = row,
                                columns = columns,
                                onCategoryClick = onCategoryClick,
                                onTogglePin = onToggleCategoryPin,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreSectionHeader(
    title: String,
    showPinIcon: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        if (showPinIcon) {
            Icon(
                imageVector = BitChordIcons.Pin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
        )
    }
}

/**
 * Interactive pinned-categories grid at the top of Explore.
 *
 * Mirrors Dial's SpeedDial hold/drag behavior:
 * - Tap opens the category with its card launch transition.
 * - Long-press lifts the card under the finger and gently jiggles sibling pins.
 * - Dragging past touch slop reorders pinned cards live with spring reflow and
 *   tactile detents, persisting the new order on release.
 * - Lifting without dragging opens the card's anchored menu (Unpin / Move to front).
 */
@Composable
private fun PinnedMoodGrid(
    items: List<MoodGenre>,
    columns: Int,
    onCategoryClick: (MoodGenre) -> Unit,
    onUnpin: ((MoodGenre) -> Unit)?,
    onReorder: ((List<String>) -> Unit)?,
    onDragActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val hapticFeedback = LocalHapticFeedback.current
    val haptics = rememberHaptics()
    val density = LocalDensity.current

    var order by remember(items) { mutableStateOf(items) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var menuKey by remember { mutableStateOf<String?>(null) }

    val latestOrder by rememberUpdatedState(order)
    val latestItems by rememberUpdatedState(items)
    val latestReorder by rememberUpdatedState(onReorder)
    val latestOnDragActiveChange by rememberUpdatedState(onDragActiveChange)

    val wiggling = dragKey != null && !reduceAnimation
    val wiggleLevel by animateFloatAsState(
        targetValue = if (wiggling) 1f else 0f,
        animationSpec = tween(WIGGLE_FADE_MS),
        label = "explorePinWiggle",
    )
    var wiggleClock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(wiggling) {
        if (!wiggling) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) withFrameMillis { wiggleClock = (it - start) / 1000f }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER)
            .padding(bottom = MOOD_SPACING),
    ) {
        val usableWidth = maxWidth
        val cardWidth = ((usableWidth - MOOD_SPACING * (columns - 1)) / columns).coerceAtLeast(1.dp)
        val cardHeight = cardWidth / MOOD_CARD_ASPECT
        val rows = ((order.size + columns - 1) / columns).coerceAtLeast(1)
        val gridHeight = cardHeight * rows + MOOD_SPACING * (rows - 1).coerceAtLeast(0)

        val cardWPx = with(density) { cardWidth.toPx() }
        val cardHPx = with(density) { cardHeight.toPx() }
        val gapPx = with(density) { MOOD_SPACING.toPx() }

        fun cellOrigin(index: Int): Offset = Offset(
            x = (index % columns) * (cardWPx + gapPx),
            y = (index / columns) * (cardHPx + gapPx),
        )

        fun hit(pos: Offset): Int? {
            if (cardWPx <= 0f || cardHPx <= 0f) return null
            val col = floor(pos.x / (cardWPx + gapPx)).toInt()
            val row = floor(pos.y / (cardHPx + gapPx)).toInt()
            if (col !in 0 until columns || row !in 0 until rows) return null
            if (pos.x - col * (cardWPx + gapPx) > cardWPx || pos.y - row * (cardHPx + gapPx) > cardHPx) {
                return null
            }
            val index = row * columns + col
            return index.takeIf { it in latestOrder.indices }
        }

        val gestureModifier = if (onReorder != null || onUnpin != null) {
            Modifier.pointerInput(columns, cardWPx, cardHPx, gapPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val endedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var done = false
                        while (!done) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            done = change == null || change.changedToUp() ||
                                event.changes.size > 1 ||
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                        }
                        true
                    }
                    if (endedEarly != null) return@awaitEachGesture

                    val hitIndex = hit(down.position) ?: return@awaitEachGesture
                    val item = latestOrder[hitIndex]
                    val itemKey = item.exploreCategoryKey()
                    val canDrag = latestReorder != null && latestOrder.size > 1

                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuKey = null

                    if (!canDrag) {
                        // Single pinned category: consume release and open its unpin menu.
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val lifted = !change.pressed
                            change.consume()
                            if (lifted) {
                                menuKey = itemKey
                                break
                            }
                        }
                        return@awaitEachGesture
                    }

                    dragKey = itemKey
                    dragPos = down.position
                    grab = down.position - cellOrigin(hitIndex)
                    latestOnDragActiveChange(true)
                    var moved = false
                    var finished = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val lifted = !change.pressed
                            change.consume()
                            if (lifted) {
                                finished = true
                                if (moved) {
                                    latestReorder?.invoke(latestOrder.map { it.exploreCategoryKey() })
                                } else {
                                    menuKey = itemKey
                                }
                                break
                            }
                            dragPos = change.position
                            if (!moved &&
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            ) {
                                moved = true
                            }
                            if (moved) {
                                val cardCenter = dragPos - grab + Offset(cardWPx * 0.5f, cardHPx * 0.5f)
                                val col = floor(cardCenter.x / (cardWPx + gapPx))
                                    .toInt()
                                    .coerceIn(0, columns - 1)
                                val row = floor(cardCenter.y / (cardHPx + gapPx))
                                    .toInt()
                                    .coerceIn(0, rows - 1)
                                val target = (row * columns + col).coerceIn(0, latestOrder.lastIndex)
                                val current = latestOrder.indexOfFirst { it.exploreCategoryKey() == itemKey }
                                if (current >= 0 && target != current) {
                                    order = latestOrder.toMutableList().apply { add(target, removeAt(current)) }
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    } finally {
                        if (!finished) order = latestItems
                        dragKey = null
                        latestOnDragActiveChange(false)
                    }
                }
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gridHeight)
                .then(gestureModifier),
        ) {
            order.forEachIndexed { index, item ->
                val itemKey = item.exploreCategoryKey()
                key(itemKey) {
                    val isDragging = dragKey == itemKey
                    val target = cellOrigin(index).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) }
                    val animatedOffset by animateIntOffsetAsState(
                        targetValue = target,
                        animationSpec = if (reduceAnimation) snap() else spring(stiffness = Spring.StiffnessMediumLow),
                        label = "pinnedMoodOffset",
                    )
                    val liftScale by animateFloatAsState(
                        targetValue = when {
                            isDragging -> if (reduceAnimation) 1.03f else 1.05f
                            dragKey != null -> 0.96f
                            else -> 1f
                        },
                        animationSpec = if (reduceAnimation) snap() else spring(stiffness = Spring.StiffnessMedium),
                        label = "pinnedMoodScale",
                    )

                    val placementOffset = if (isDragging) {
                        val free = dragPos - grab
                        IntOffset(free.x.roundToInt(), free.y.roundToInt())
                    } else {
                        animatedOffset
                    }

                    Box(
                        modifier = Modifier
                            .offset { placementOffset }
                            .width(cardWidth)
                            .height(cardHeight)
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                scaleX = liftScale
                                scaleY = liftScale
                                if (!isDragging && wiggleLevel > 0f) {
                                    val phase = index * 1.15f
                                    rotationZ = sin(wiggleClock * WIGGLE_RAD_PER_SEC + phase) *
                                        WIGGLE_DEGREES * wiggleLevel
                                }
                            }
                            .then(
                                if (isDragging) {
                                    Modifier.shadow(14.dp, MOOD_CARD_SHAPE)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        MoodGenreCard(
                            item = item,
                            pinned = true,
                            onClick = { onCategoryClick(item) },
                            // Hold on a pinned card belongs to PinnedMoodGrid's gesture handler above.
                            onLongClick = null,
                            modifier = Modifier.fillMaxSize(),
                        )

                        DropdownMenu(
                            expanded = menuKey == itemKey,
                            onDismissRequest = { menuKey = null },
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            if (onUnpin != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.unpin_from_top)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = BitChordIcons.Pin,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        menuKey = null
                                        haptics.play(Haptic.ToggleOff)
                                        onUnpin(item)
                                    },
                                )
                            }
                            if (onReorder != null && index > 0) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.move_to_front)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    onClick = {
                                        menuKey = null
                                        haptics.play(Haptic.Select)
                                        val next = order.toMutableList().apply { add(0, removeAt(index)) }
                                        order = next
                                        onReorder(next.map { it.exploreCategoryKey() })
                                    },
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
private fun MoodGenreRow(
    row: List<MoodGenre>,
    columns: Int,
    onCategoryClick: (MoodGenre) -> Unit,
    onTogglePin: ((MoodGenre) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val haptics = rememberHaptics()
    Row(
        horizontalArrangement = Arrangement.spacedBy(MOOD_SPACING),
        modifier = modifier
            .padding(horizontal = PAGE_GUTTER)
            .padding(bottom = MOOD_SPACING),
    ) {
        row.forEach { item ->
            var menuExpanded by remember(item.exploreCategoryKey()) { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                MoodGenreCard(
                    item = item,
                    pinned = false,
                    onClick = { onCategoryClick(item) },
                    onLongClick = onTogglePin?.let {
                        {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuExpanded = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onTogglePin != null) {
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.pin_to_top)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = BitChordIcons.Pin,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                haptics.play(Haptic.ToggleOn)
                                onTogglePin(item)
                            },
                        )
                    }
                }
            }
        }
        // Short rows keep their cards the size of a full row's.
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/**
 * A solid stripe down the left and the category's cover filling the rest,
 * redrawn as a duotone of the stripe's colour so every card reads as one
 * tinted sleeve rather than a photo pasted onto a swatch.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MoodGenreCard(
    item: MoodGenre,
    pinned: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tone = remember(item.stripeColor, item.title) { moodTone(item) }
    // Its page grows out of the card, as a dial tile's does.
    val launch = rememberCardLaunch(moodPageKey(item), item.thumbnailUrl, MOOD_CARD_CORNER)
    Box(
        modifier = modifier
            .aspectRatio(MOOD_CARD_ASPECT)
            .launchArt(launch)
            .clip(MOOD_CARD_SHAPE)
            .background(tone.stripe)
            .combinedClickable(
                onClick = launching(launch, onClick),
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(1f - MOOD_STRIPE_FRACTION)
                .background(tone.placeholder),
        ) {
            item.thumbnailUrl?.let { artwork ->
                AsyncImage(
                    model = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = tone.duotone,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // Pale stripes (Energize's cream, Feel good's mint) would swallow
        // white type; a soft shade under the title keeps it legible.
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .24f), .62f to Color.Transparent)),
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(
                shadow = Shadow(Color.Black.copy(alpha = .35f), offset = Offset(0f, 1f), blurRadius = 6f),
            ),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = 14.dp,
                    end = if (pinned) 38.dp else 14.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
        )
        if (pinned) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.34f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = BitChordIcons.Pin,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

private class MoodTone(val stripe: Color, val placeholder: Color, val duotone: ColorFilter)

private fun moodTone(item: MoodGenre): MoodTone {
    val base = item.stripeColor?.let { Color(it.toInt()) } ?: fallbackMoodColor(item.title)
    // YouTube's palette is already pastel; a touch of black keeps it from
    // glowing against the black page.
    val stripe = lerp(base, Color.Black, .08f)
    val shadow = lerp(base, Color.Black, .68f)
    val highlight = lerp(base, Color.White, .32f)
    return MoodTone(
        stripe = stripe,
        placeholder = lerp(shadow, highlight, .45f),
        duotone = duotone(shadow, highlight),
    )
}

/**
 * Maps each pixel's luminance onto the ramp [shadow] to [highlight]. Offsets
 * are in 0..255, which Compose honours on Skia too (it rescales them).
 */
private fun duotone(shadow: Color, highlight: Color): ColorFilter {
    fun channel(from: Float, to: Float): FloatArray {
        val span = to - from
        return floatArrayOf(span * .299f, span * .587f, span * .114f, 0f, from * 255f)
    }
    return ColorFilter.colorMatrix(
        ColorMatrix(
            channel(shadow.red, highlight.red) +
                channel(shadow.green, highlight.green) +
                channel(shadow.blue, highlight.blue) +
                floatArrayOf(0f, 0f, 0f, 1f, 0f),
        ),
    )
}

/** For a button that came without YouTube's colour: muted, never neon. */
private fun fallbackMoodColor(title: String): Color = when ((title.hashCode() and Int.MAX_VALUE) % 8) {
    0 -> Color(0xFFCC6A55)
    1 -> Color(0xFFC07A92)
    2 -> Color(0xFF9C8AC0)
    3 -> Color(0xFF8090C8)
    4 -> Color(0xFFD0A060)
    5 -> Color(0xFF6A88B0)
    6 -> Color(0xFF7AAED0)
    else -> Color(0xFF86B890)
}

/** Gap between mood cards, in both directions. */
private val MOOD_SPACING = 12.dp

private val MOOD_CARD_CORNER = 18.dp

private val MOOD_CARD_SHAPE = RoundedCornerShape(MOOD_CARD_CORNER)

private const val WIGGLE_FADE_MS = 140
private const val WIGGLE_DEGREES = 1.6f
private const val WIGGLE_RAD_PER_SEC = 26f

/** Starts the key of a mood or genre's own page. */
const val MOOD_PAGE_KEY = "mood:"

/** The key of [item]'s page of playlists: what its card on Explore opens. */
fun moodPageKey(item: MoodGenre): String = "$MOOD_PAGE_KEY${item.browseId}|${item.params}"

/** Width over height; a two-column phone row lands at about 100dp tall. */
private const val MOOD_CARD_ASPECT = 1.72f

/** How much of the card the solid stripe covers before the artwork starts. */
private const val MOOD_STRIPE_FRACTION = .28f

/**
 * The narrowest a mood card is let get before the row drops a column.
 *
 * Pitched so every phone still gets its two (the widest, 448dp, has room for
 * 1.8 of these), while a tablet or a window lays out as many as fit rather
 * than two cards each half a screen wide.
 */
private val MOOD_MIN_CARD_WIDTH = 220.dp

private const val MOOD_MAX_COLUMNS = 6

private fun moodColumns(available: Dp): Int {
    val row = available - PAGE_GUTTER * 2
    return ((row + MOOD_SPACING) / (MOOD_MIN_CARD_WIDTH + MOOD_SPACING)).toInt().coerceIn(2, MOOD_MAX_COLUMNS)
}

@Composable
private fun ExploreSkeletonRows(columns: Int) {
    Column(Modifier.padding(horizontal = PAGE_GUTTER)) {
        repeat(6) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MOOD_SPACING),
                modifier = Modifier.padding(bottom = MOOD_SPACING),
            ) {
                repeat(columns) {
                    ShimmerBox(Modifier.weight(1f).aspectRatio(MOOD_CARD_ASPECT), MOOD_CARD_SHAPE)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodGenrePlaylistsScreen(
    title: String,
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    onItemClick: (ShelfItem) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            )
        }
        when (state) {
            UiState.Loading -> feedSkeleton()
            is UiState.Error -> item {
                MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
            }
            // The index too: two shelves can have the same title, and a repeated key crashes the list.
            is UiState.Success -> itemsIndexed(state.data, key = { index, shelf -> "$index:${shelf.title}" }) { _, shelf ->
                Shelf(shelf = shelf, onItemClick = onItemClick)
            }
        }
    }
}
