/*
 * The bar's structure and its inline/expanded behaviour are
 * EchoMusicApp/Echo-Music's AppFloatingNavBar + FloatingMiniPlayer (GPL-3.0),
 * over the FloatingTabBar vendored in [com.sudhanshu.musicpaglu.ui.components.floatingtabbar].
 * BitChord's own tabs, song model, transport and haptics are wired through it in
 * place of Echo's Screens routing and PlayerConnection.
 */
@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.AppStyle
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.MiniPlayerShape
import com.sudhanshu.musicpaglu.data.model.ROW_ART_PX
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.artworkAt
import com.sudhanshu.musicpaglu.ui.components.floatingtabbar.FloatingTabBar
import com.sudhanshu.musicpaglu.ui.components.floatingtabbar.FloatingTabBarDefaults
import com.sudhanshu.musicpaglu.ui.components.floatingtabbar.FloatingTabBarScrollConnection
import com.sudhanshu.musicpaglu.ui.components.floatingtabbar.LocalStandaloneTabModifier
import com.sudhanshu.musicpaglu.ui.haptics.Haptic
import com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics
import com.sudhanshu.musicpaglu.ui.player.PlayerDock
import com.sudhanshu.musicpaglu.ui.components.squareglass.GlassSpring
import com.sudhanshu.musicpaglu.ui.components.squareglass.glassGlowColor
import com.sudhanshu.musicpaglu.ui.components.squareglass.rememberGlassPressState
import com.sudhanshu.musicpaglu.ui.components.squareglass.SquareBottomBar
import com.sudhanshu.musicpaglu.ui.components.squareglass.FoldingTabs
import com.sudhanshu.musicpaglu.ui.components.squareglass.foldAlpha
import com.sudhanshu.musicpaglu.ui.components.squareglass.foldHeight
import com.sudhanshu.musicpaglu.ui.components.squareglass.GlassBlendGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize

/**
 * The liquid glass navigation bar: the iOS 26 shape where the now playing
 * controls and the tabs are one component rather than two stacked bars.
 *
 * Expanded, it is a full width now playing pill sitting over the tab pill and a
 * separate circular Search tab. Scrolling down collapses it inline — the tabs
 * fold down to just the selected one, the now playing controls narrow into the
 * gap between it and Search, and the whole thing becomes a single row the width
 * of the screen. Scrolling back up expands it. The fold is driven by
 * [scrollConnection], which the page's scroll has to be dispatched into for any
 * of this to move; see MainActivity's `nestedScroll`.
 *
 * Every surface here samples the app backdrop through [Modifier.liquidGlass], so
 * this is only ever used where that is supported and switched on — off either,
 * MainActivity draws [MiniPlayer] and [FloatingBottomBar] instead.
 *
 * [song] null means nothing is playing, and the accessory is simply absent: the
 * bar is then the tab pill and Search alone, and the collapse still works.
 */
@Composable
fun GlassNavBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    scrollConnection: FloatingTabBarScrollConnection,
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    /** @see com.sudhanshu.musicpaglu.data.listentogether.ListenTogether.State.controlsLocked */
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    /** Where the player's artwork lands when it closes into this bar. */
    dock: PlayerDock? = null,
    /** Dragging the bar's player up into the full player. */
    pull: MiniPlayerPull? = null,
    /** The playhead, glowing along the player's bottom edge; read only when drawing. */
    position: com.sudhanshu.musicpaglu.playback.PlaybackPosition? = null,
    durationMs: Long = 0L,
    /** @see MiniPlayer */
    songVersionPending: Boolean = false,
    modifier: Modifier = Modifier,
    /** Tablets and foldables with the player docked: shorter on a scroll down, every tab kept. */
    compactOnScroll: Boolean = false,
) {
    // In the Solid style: a dark tone of the accent on the tabs, and the page's
    // colours on an album, artist or playlist, as the other bars have them. The
    // Google theme's mini player keeps its own colour.
    PageChromeTheme(restTone = solidBarRest(), followPage = !googleTheme()) {
    // Held for the same reason [tabs] is. The glass factory below closes over
    // this shape, and a fresh RoundedCornerShape each pass means a fresh factory
    // lambda, which the tab bar sees as a changed argument and recomposes on.
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val shapeChoice by CustomizationSettings.miniPlayerShape.collectAsStateWithLifecycle()
    val accessoryShape = remember(shapeChoice) {
        when (shapeChoice) {
            MiniPlayerShape.CIRCULAR -> RoundedCornerShape(percent = 50)
            // Concentric with the expanded row's artwork (8dp corner, 8dp padding).
            MiniPlayerShape.SQUARED -> RoundedCornerShape(SQUARED_ACCESSORY_CORNER)
        }
    }
    val contentColor = glassContentColor()
    // The selected tab wears the playing song's colour. Read through a state
    // inside the held tab content rather than keyed on, so the crossfade from
    // one song's colour to the next doesn't rebuild the tabs every frame.
    val selectedColor by rememberUpdatedState(pageAccent(contentColor))
    val unselectedColor = contentColor.copy(alpha = 0.65f)
    val haptics = rememberHaptics()

    // The tab content lambdas below are captured once per contentKey and held
    // until it changes, so a click handler that reached back to this call's
    // `onTabSelected` would go stale the moment anything it closes over moved.
    // Held through a state that is always current instead, which also keeps the
    // handler out of the key.
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)

    // Search is the odd one out in the iOS 26 layout: a circle of its own beside
    // the pill rather than a quarter of it. It is the last tab in BitChord's
    // order, which is where the shape wants it anyway.
    val standaloneIndex = tabs.lastIndex

    // A factory, not a value — see the note in FloatingTabBar's header. Each of
    // the three surfaces gets its own glass modifier and so its own shape cache.
    // The bar and the mini player wear the same glass as every other floating
    // control. They used to be washed a faint white in dark theme, which left
    // them a bright grey beside the top bar's buttons.
    val glassSurface: @Composable () -> Modifier = { Modifier.liquidGlass(shape = pillShape) }
    val accessoryGlass: @Composable () -> Modifier = {
        Modifier.liquidGlass(
            shape = accessoryShape,
            elastic = true,
            blendVisible = { dock?.panelShown != true },
        )
    }
    // The Search circle is a third layer beside those two: plain with Extra
    // glass layers off. Held, for the reason [pillShape] is.
    val searchGlass: @Composable () -> Modifier = remember(pillShape) {
        @Composable { Modifier.liquidGlass(shape = pillShape, extra = false) }
    }

    // Square's continuous folding Liquid Glass bottom bar + draggable lens puck
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val useGlassBar = appStyle() == AppStyle.GLASS && isGlassSupported() && !reduceDynamicBlur

    val targetFold = if (!compactOnScroll && scrollConnection.isInline) 1f else 0f
    val foldAnim = remember { Animatable(targetFold) }
    LaunchedEffect(targetFold, reduceAnimation) {
        if (reduceAnimation) {
            foldAnim.snapTo(targetFold)
        } else {
            foldAnim.animateTo(
                targetFold,
                spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val capsuleTabs = remember(tabs, standaloneIndex) {
        if (tabs.size > 1) tabs.subList(0, standaloneIndex) else tabs
    }
    val maxCapsuleIdx = (capsuleTabs.size - 1).coerceAtLeast(0)
    // Remember which capsule tab was active before opening standalone Search so the capsule stays steady.
    var lastCapsuleIndex by remember { mutableIntStateOf(selectedIndex.coerceIn(0, maxCapsuleIdx)) }
    if (selectedIndex in 0..maxCapsuleIdx) {
        lastCapsuleIndex = selectedIndex
    }
    val activeCapsuleIndex = lastCapsuleIndex.coerceIn(0, maxCapsuleIdx)

    val standaloneTabItem = tabs.getOrNull(standaloneIndex)
    val backdrop = LocalAppBackdrop.current
    val basePuckColor = glassIndicatorColor()
    val puckColor = androidx.compose.ui.graphics.lerp(
        basePuckColor,
        selectedColor.copy(alpha = basePuckColor.alpha.coerceAtLeast(0.24f)),
        0.45f,
    )

    // Full liquid-droplet melting blend group with live Appearance sync, diagonal corner shine & safe backdrop floor.
    GlassBlendGroup(
        backdrop = backdrop,
        dark = !isLightTheme(),
        blend = 24.dp,
        enabled = useGlassBar,
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = BAR_GUTTER)
            .padding(bottom = 2.dp)
            .fillMaxWidth(),
    ) {
    SquareBottomBar(
        fold = foldAnim.asState(),
        selectedIndex = activeCapsuleIndex,
        accessoryVisible = song != null,
        modifier = Modifier.fillMaxWidth(),
        capsule = { readFold ->
            FoldingTabs(
                fold = readFold,
                selectedIndex = activeCapsuleIndex,
                puckColor = puckColor,
                backdrop = backdrop,
                tabCount = capsuleTabs.size.coerceAtLeast(1),
                showPuck = selectedIndex != standaloneIndex,
                useGlassPuck = useGlassBar,
                reduceAnimation = reduceAnimation,
                onTabSelected = { idx ->
                    if (idx != selectedIndex) haptics.play(Haptic.Select)
                    currentOnTabSelected(idx)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .then(glassSurface()),
            ) {
                capsuleTabs.forEachIndexed { index, tab ->
                    val isSelected = index == selectedIndex
                    val isKeptWhenFolded = index == activeCapsuleIndex
                    val tint = if (isSelected) selectedColor else unselectedColor
                    val tabPress = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isKeptWhenFolded) Modifier else Modifier.foldAlpha(readFold, until = 0.42f))
                            .clip(pillShape)
                            .clickable(
                                interactionSource = tabPress,
                                indication = null,
                                onClick = {
                                    if (scrollConnection.isInline) {
                                        scrollConnection.expand()
                                    } else {
                                        if (!isSelected) haptics.play(Haptic.Select)
                                        currentOnTabSelected(index)
                                    }
                                },
                            ),
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = tab.label,
                            color = tint,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.foldHeight(readFold, until = 0.38f).foldAlpha(readFold, until = 0.38f),
                        )
                    }
                }
            }
        },
        standalone = {
            if (standaloneTabItem != null) {
                val isSelected = standaloneIndex == selectedIndex
                val tint = if (isSelected) selectedColor else unselectedColor
                val searchPress = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(searchGlass())
                        .clip(pillShape)
                        .clickable(
                            interactionSource = searchPress,
                            indication = null,
                            onClick = {
                                if (!isSelected) haptics.play(Haptic.Select)
                                currentOnTabSelected(standaloneIndex)
                            },
                        ),
                ) {
                    Icon(
                        imageVector = standaloneTabItem.icon,
                        contentDescription = standaloneTabItem.label,
                        tint = tint,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }
        },
        accessory = {
            song?.let { current ->
                GlassNowPlaying(
                    song = current,
                    isInline = scrollConnection.isInline,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    contentColor = contentColor,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onExpand = onExpand,
                    controlsLocked = controlsLocked,
                    onBlockedControl = onBlockedControl,
                    dock = dock,
                    pull = pull,
                    position = position,
                    durationMs = durationMs,
                    holdCover = songVersionPending,
                    shape = accessoryShape,
                    circular = shapeChoice == MiniPlayerShape.CIRCULAR,
                    modifier = Modifier.fillMaxSize().then(accessoryGlass()),
                )
            }
        },
    )
    }
    }
}

/**
 * The now playing controls docked into [GlassNavBar] as its accessory.
 *
 * Two densities of the same row rather than two components, so the shared
 * element carrying it between the bar's states has one thing to interpolate:
 * [isInline] narrows the artwork, drops the artist line and drops the skip
 * button, which is what makes it fit the collapsed row's height.
 *
 * The content is [MiniPlayer]'s — same artwork, same transport, same haptics —
 * and not Echo's, which reaches into a player connection this app doesn't have.
 * The press response is Echo's, and belongs to the glass rather than the row:
 * a surface you can push on is the whole point of the material.
 */
@Composable
private fun GlassNowPlaying(
    song: Song,
    isInline: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    contentColor: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    dock: PlayerDock?,
    pull: MiniPlayerPull?,
    position: com.sudhanshu.musicpaglu.playback.PlaybackPosition?,
    durationMs: Long,
    holdCover: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    circular: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val showNext by CustomizationSettings.miniPlayerNextButton.collectAsStateWithLifecycle()
    val swipe = rememberMiniPlayerSwipe()
    val artUrl = rememberRemoteArtworkUrl(song)
    // The app's accent, so the playhead matches the icons and nav pill around it.
    val progressColor = pageAccent()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()

    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 1.055f else 1f,
        animationSpec = GlassSpring.bouncy(durationMs = 420),
        label = "accessoryPressScale",
    )
    val pressScale by pressScaleState
    // The panel that takes over from this pill wears its swell too, so a pull
    // doesn't open with the pill snapping back to its resting size.
    if (dock != null) {
        DisposableEffect(dock, pressScaleState) {
            val press = { pressScaleState.value }
            dock.pillPress = press
            onDispose { if (dock.pillPress === press) dock.pillPress = { 1f } }
        }
    }

    val artSize = if (isInline) 32.dp else 40.dp
    val glyphSlot = if (isInline) 32.dp else 40.dp
    val glyphSize = if (isInline) 24.dp else 32.dp

    Box(
        // Inline, the accessory is stretched to the row's height by the tab bar
        // (`fillMaxHeight` on a row measured at IntrinsicSize.Max), and this row
        // is shorter than that — the tab pill beside it, with a 25dp glyph in
        // 10dp of padding, is the tallest thing in the row and sets the height.
        // A Box defaults to TopStart, so the artwork and the transport sat a
        // couple of dp above the pill's centre line. Expanded the Box wraps its
        // content, so centring is a no-op there.
        contentAlignment = Alignment.Center,
        // The gestures and the tap belong to the whole glass surface, not the
        // row centred in it. Inline, that row is shorter than the pill it sits
        // in, and a pull started in the strip above or below it went nowhere —
        // on a bar only 45dp tall to begin with.
        modifier = Modifier
            .playerDockPill(dock, corner = if (circular) null else SQUARED_ACCESSORY_CORNER)
            // Outside the press scale, which it lifts along with everything else.
            .miniPlayerGestures(
                pull = pull,
                onNext = {
                    haptics.play(Haptic.SkipNext)
                    onNext()
                },
                onPrevious = {
                    haptics.play(Haptic.SkipPrevious)
                    onPrevious()
                },
                locked = controlsLocked,
                onBlocked = onBlockedControl,
                swipe = swipe,
            )
            // Drawn larger rather than laid out larger: the press swells
            // what is seen and nothing else, so the cover measured as the
            // player starts to open, under the very finger doing the pressing,
            // is the one the bar comes back with — not one a few percent
            // bigger and off to the side, which the player's cover then landed
            // on and jumped from. None at all while the player's panel stands
            // in for the pill.
            .drawWithContent {
                val factor = if (dock?.panelShown == true) 1f else pressScale
                scale(factor) { this@drawWithContent.drawContent() }
            }
            .then(modifier)
            .clickable(
                interactionSource = pressSource,
                indication = null,
                onClick = onExpand,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isInline) 8.dp else 12.dp,
                    vertical = if (isInline) 4.dp else 8.dp,
                ),
        ) {
          // The song — cover and titles — slides under a swipe; the transport
          // beside it stays where it is.
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clipToBounds()
                .miniPlayerSwipeContent(swipe),
          ) {
            // A round bar gets a round cover; half the side, so the player
            // also flies into a circle.
            val artCorner = if (circular) artSize / 2 else if (isInline) 6.dp else 8.dp
            // Fades from one track's cover into the next, as [MiniPlayer]'s does.
            MiniPlayerCover(
                model = artUrl?.artworkAt(ROW_ART_PX),
                hold = holdCover,
                contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale(),
                modifier = Modifier
                    .size(artSize)
                    // Whichever of the two densities is on screen is the one
                    // the player flies to: only one is composed at rest.
                    .playerDockArt(dock, artCorner)
                    .clip(RoundedCornerShape(artCorner))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Spacer(Modifier.width(if (isInline) 8.dp else 10.dp))
            if (isInline) {
                Text(
                    text = song.title,
                    // The same size the expanded row sets it in. Collapsing the
                    // bar drops the artist line and the skip button, not the
                    // title's weight in the row — a title that shrank as well
                    // would read as a different component rather than the same
                    // one folded up, and the shared element carrying it between
                    // the two states has one less thing to interpolate.
                    //
                    // It costs nothing in height: the row is stretched to the
                    // tab pill's 45dp either way, and titleMedium's line box
                    // still clears the 32dp artwork beside it.
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    // The inline row shares its width with the tab pill and the
                    // Search circle, so most titles will not fit at this size.
                    // Cut with an ellipsis rather than wrapped or scaled.
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).playerDockText(dock, song.title, withArtist = false),
                )
            } else {
                Column(Modifier.weight(1f).playerDockText(dock, song.title)) {
                    ExplicitSongTitle(
                        song = song,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                    )
                    // Faded in as the row comes up (from the folded bar, or
                    // from the player on its way down), and from one artist to
                    // the next, rather than put there at once. Its room is
                    // held all along, so the title does not move.
                    val artistIn = remember { androidx.compose.animation.core.Animatable(0f) }
                    LaunchedEffect(Unit) {
                        artistIn.animateTo(1f, androidx.compose.animation.core.tween(260, delayMillis = 60))
                    }
                    androidx.compose.animation.Crossfade(
                        targetState = song.artist,
                        animationSpec = androidx.compose.animation.core.tween(220),
                        modifier = Modifier.graphicsLayer { alpha = artistIn.value },
                        label = "glassMiniArtist",
                    ) { artist ->
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
          }
            if (isLoading) {
                Box(Modifier.size(glyphSlot), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(if (isInline) 18.dp else 22.dp),
                    )
                }
            } else {
                val playPausePress = remember { MutableInteractionSource() }
                MiniPlayerTransportButton(
                    onClick = {
                        haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                        onPlayPause()
                    },
                    interactionSource = playPausePress,
                    modifier = Modifier.size(glyphSlot),
                ) {
                    PlayPauseGlyph(
                        isPlaying = isPlaying,
                        contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                        tint = contentColor,
                        modifier = Modifier.size(glyphSize),
                    )
                }
            }
            // Dropped inline: the collapsed row is sharing its width with the
            // tab pill and the Search circle, and the title is what has to
            // survive that, not a second transport button.
            if (!isInline && showNext) {
                Spacer(Modifier.width(8.dp))
                val nextPress = remember { MutableInteractionSource() }
                MiniPlayerTransportButton(
                    onClick = {
                        haptics.play(Haptic.SkipNext)
                        onNext()
                    },
                    enabled = !controlsLocked,
                    interactionSource = nextPress,
                    modifier = Modifier.size(glyphSlot),
                ) {
                    MiniPlayerNextGlyph(
                        tint = contentColor.copy(alpha = if (controlsLocked) 0.3f else 1f),
                    )
                }
            }
        }
        // The playhead as light in the glass, in the cover's colour; it may
        // spill a little past the bottom edge. A layer of its own over the
        // row, so its ticks do not draw the glass again; nothing while the
        // player's panel stands in for the pill.
        MiniPlayerProgressLayer(
            position = position,
            durationMs = durationMs,
            color = progressColor,
            glow = true,
            shape = shape,
            corner = { size -> if (circular) size.height / 2f else with(density) { 16.dp.toPx() } },
            roundEnd = googleTheme(),
            hidden = { dock?.panelShown == true },
        )
    }
}

/** The docked player's corner in its squared shape: concentric with its 8dp artwork in 8dp of padding. */
internal val SQUARED_ACCESSORY_CORNER = 16.dp
