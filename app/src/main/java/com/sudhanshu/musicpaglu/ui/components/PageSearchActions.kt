package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.background

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons

/**
 * The top bar's actions, which open out into the search field of the page
 * [pageId] while that page is searching (see [PageSearch]).
 *
 * Searching, this is [fieldWidthPx] wide, which is the room from the back
 * button to the bar's trailing edge: the pill around it eases to its new width
 * with its trailing end where it was, so it is seen to open out toward the
 * back button. The buttons fade out as it goes and the field fades in, and the
 * other way round as it closes.
 *
 * The buttons stay laid out under the field, against the trailing end, so the
 * pill shrinks back around them exactly where they were.
 */
@Composable
internal fun PageSearchActions(
    pageId: String?,
    fieldWidthPx: () -> Int,
    content: @Composable () -> Unit,
) {
    val searching = PageSearch.searchingOn(pageId)
    val open by animateFloatAsState(
        targetValue = if (searching) 1f else 0f,
        animationSpec = tween(PAGE_SEARCH_OPEN_MS, easing = FastOutSlowInEasing),
        label = "pageSearchOpen",
    )
    val fieldUp = searching || open > 0f
    Layout(
        content = {
            val split = googleSurfaceHigh()
            if (split != null) {
                // The Google theme: the buttons as Material 3's split button.
                SplitButtonRow(
                    fill = split,
                    modifier = Modifier.graphicsLayer { alpha = (1f - open / BUTTONS_GONE_BY).coerceIn(0f, 1f) },
                ) { content() }
            } else {
                Row(
                    Modifier.graphicsLayer { alpha = (1f - open / BUTTONS_GONE_BY).coerceIn(0f, 1f) },
                    verticalAlignment = Alignment.CenterVertically,
                ) { content() }
            }
            if (fieldUp) {
                PageSearchField(
                    Modifier.graphicsLayer { alpha = ((open - FIELD_SHOWN_FROM) / (1f - FIELD_SHOWN_FROM)).coerceIn(0f, 1f) },
                )
            }
        },
    ) { measurables, constraints ->
        val buttons = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val fieldWidth = fieldWidthPx().coerceAtLeast(buttons.width)
        val height = maxOf(buttons.height, FIELD_HEIGHT.roundToPx())
        val field = measurables.getOrNull(1)?.measure(Constraints.fixed(fieldWidth, height))
        // Closing, the pill's own width goes straight back to the buttons',
        // and eases there; the field, still fading, is cut by the pill.
        val width = if (searching && field != null) field.width else buttons.width
        layout(width, height) {
            buttons.place(width - buttons.width, (height - buttons.height) / 2)
            field?.place(width - field.width, 0)
        }
    }
}

/** The field the pill opens into: what is typed narrows the page's list as it is typed. */
@Composable
private fun PageSearchField(modifier: Modifier = Modifier) {
    // The field's own copy of what is typed: the page's copy comes back a
    // frame late, and a text field fed its own text late drops keystrokes.
    var text by remember { mutableStateOf(PageSearch.query) }
    val focus = remember { FocusRequester() }
    val owesKeyboard = PageSearch.autoFocus
    LaunchedEffect(owesKeyboard) {
        if (owesKeyboard) {
            focus.requestFocus()
            PageSearch.hooks?.onFocused?.invoke()
        }
    }
    val tint = MaterialTheme.colorScheme.onSurface
    // The Google theme's field is its own fill, as the split button's segments are.
    val googleFill = googleSurfaceHigh()
    Row(
        modifier = modifier
            .then(
                if (googleFill != null) {
                    Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(googleFill)
                } else {
                    Modifier
                },
            )
            // A touch anywhere on the field is the field's: not a button under it.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focus.requestFocus() }
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = BitChordIcons.Search,
            contentDescription = null,
            tint = tint.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_this_list),
                    style = MaterialTheme.typography.bodyLarge,
                    color = tint.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    PageSearch.hooks?.onQueryChange?.invoke(it)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = tint),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .onFocusChanged { PageSearch.hooks?.onFocusChanged?.invoke(it.isFocused) },
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                // Clearing and closing are the same gesture: an empty filter
                // showing an unfiltered list has nothing left to do.
                .clickable {
                    if (text.isEmpty()) {
                        PageSearch.hooks?.close?.invoke()
                    } else {
                        text = ""
                        PageSearch.hooks?.onQueryChange?.invoke("")
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(if (text.isEmpty()) R.string.close_search else R.string.clear_search),
                tint = tint.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** How long the pill takes to open out into the field, and to fold back. */
private const val PAGE_SEARCH_OPEN_MS = 280

/** How far open the pill is when its buttons are gone. */
private const val BUTTONS_GONE_BY = 0.45f

/** How far open the pill is when the field starts to show. */
private const val FIELD_SHOWN_FROM = 0.4f

/** The pill's height: its buttons' touch size. */
private val FIELD_HEIGHT = 48.dp
