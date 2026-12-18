package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.LocalMatchScan
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import kotlinx.coroutines.launch

/**
 * The matches the library scan was not sure about ([LocalMatchScan.unsure]),
 * for the listener to settle one by one. Each shows the file, then the song
 * on YouTube Music that may be it, with the one part that differs. Same song
 * links the two; Not this song takes it off the list for good; Choose
 * another opens the search to pick the song by hand ([onChooseOther]).
 */
@Composable
fun MatchReviewSheet(
    onChooseOther: (LocalMatchScan.Unsure) -> Unit,
    onDone: () -> Unit,
) {
    val items by LocalMatchScan.unsure.collectAsStateWithLifecycle()
    val accent = LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()
    // The files whose link is being saved: Same song asks for the song's ids first.
    var saving by remember { mutableStateOf(emptySet<String>()) }
    // The last one settled: there is nothing left to show.
    LaunchedEffect(items.isEmpty()) { if (items.isEmpty()) onDone() }

    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Text(
            text = stringResource(R.string.match_review),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER),
        )
        Text(
            text = stringResource(R.string.match_review_about),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 4.dp, bottom = 12.dp),
        )
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
            items(items, key = { it.key }) { item ->
                Column(Modifier.fillMaxWidth().animateItem()) {
                    Text(
                        text = stringResource(item.doubt.label()),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 12.dp),
                    )
                    MatchSide(Icons.Rounded.Smartphone, item.file)
                    MatchSide(Icons.Rounded.Cloud, item.candidate)
                    if (item.key in saving) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                            MatchChoice(stringResource(R.string.match_same_song), accent, strong = true) {
                                saving = saving + item.key
                                scope.launch {
                                    LocalMatchScan.accept(item)
                                    saving = saving - item.key
                                }
                            }
                            MatchChoice(stringResource(R.string.match_not_this), MaterialTheme.colorScheme.onSurface) {
                                LocalMatchScan.refuse(item)
                            }
                            MatchChoice(stringResource(R.string.match_choose_other), MaterialTheme.colorScheme.onSurface) {
                                onChooseOther(item)
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = PAGE_GUTTER),
                    )
                }
            }
        }
    }
}

/** One of the two songs of a match: the file on the device, or the song on YouTube Music. */
@Composable
private fun MatchSide(icon: ImageVector, song: Song) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = PAGE_GUTTER).size(18.dp),
        )
        Box(Modifier.weight(1f)) {
            SongRow(song = song, onClick = {}, showMore = false, rowBackground = Color.Transparent)
        }
    }
}

@Composable
private fun RowScope.MatchChoice(
    label: String,
    color: Color,
    strong: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        ),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 2,
        modifier = Modifier
            .weight(1f)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
    )
}

private fun TrackMatcher.Doubt.label(): Int = when (this) {
    TrackMatcher.Doubt.RUNTIME -> R.string.match_doubt_runtime
    TrackMatcher.Doubt.ARTIST -> R.string.match_doubt_artist
    TrackMatcher.Doubt.VERSION -> R.string.match_doubt_version
    TrackMatcher.Doubt.TITLE -> R.string.match_doubt_title
}
