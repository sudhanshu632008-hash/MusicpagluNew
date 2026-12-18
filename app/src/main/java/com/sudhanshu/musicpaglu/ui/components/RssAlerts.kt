package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.podcasts.RssException
import com.sudhanshu.musicpaglu.data.podcasts.RssFeeds
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

/**
 * Add RSS Feed: the address of a podcast's feed, read before it is kept, so
 * only one that works is added. What went wrong (not a feed, no episodes, no
 * connection, added already) is said in the alert, which stays up.
 */
@Composable
fun AddRssFeedAlert(hazeState: HazeState, onAdded: () -> Unit, onDismiss: () -> Unit) {
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val notFeed = stringResource(R.string.rss_could_not_read)
    val noEpisodes = stringResource(R.string.rss_no_episodes)
    val network = stringResource(R.string.rss_network_error)
    val already = stringResource(R.string.rss_already_added)
    val add = {
        if (!busy && url.isNotBlank()) {
            busy = true
            error = null
            scope.launch {
                RssFeeds.add(url).onSuccess { onAdded() }.onFailure { e ->
                    error = when {
                        e is RssFeeds.AlreadyAdded -> already
                        e is RssException && e.reason == RssException.Reason.NO_EPISODES -> noEpisodes
                        e is RssException && e.reason == RssException.Reason.NETWORK -> network
                        else -> notFeed
                    }
                }
                busy = false
            }
        }
    }
    AlertScaffold(hazeState = hazeState, onDismiss = { if (!busy) onDismiss() }) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.rss_add_feed),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = error ?: stringResource(R.string.rss_add_feed_line),
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            com.sudhanshu.musicpaglu.ui.components.PillTextField(
                value = url,
                onValueChange = {
                    url = it
                    error = null
                },
                placeholder = "https://example.com/feed.xml",
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
        }
        AlertRule()
        AlertAction(
            label = if (busy) stringResource(R.string.checking) else stringResource(R.string.rss_add),
            emphasised = true,
            onClick = add,
            enabled = !busy && url.isNotBlank(),
        )
        AlertRule()
        AlertAction(
            label = stringResource(R.string.rss_paste),
            emphasised = false,
            onClick = { clipboard.getText()?.text?.trim()?.let { url = it; error = null } },
            enabled = !busy,
        )
        AlertRule()
        AlertAction(label = stringResource(R.string.cancel), emphasised = false, onClick = onDismiss, enabled = !busy)
    }
}

/** A feed card held: read it again, copy its address, or take it off (asked first). */
@Composable
fun RssFeedMenuAlert(hazeState: HazeState, title: String, feedUrl: String, onDismiss: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    if (confirming) {
        ConfirmationAlert(
            hazeState = hazeState,
            title = stringResource(R.string.rss_remove_title),
            description = title,
            confirmLabel = stringResource(R.string.remove),
            destructive = true,
            onConfirm = {
                RssFeeds.remove(feedUrl)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        return
    }
    AlertScaffold(hazeState = hazeState, onDismiss = onDismiss) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp),
        )
        AlertRule()
        AlertAction(stringResource(R.string.rss_refresh), emphasised = false, onClick = {
            scope.launch { runCatching { RssFeeds.fetch(feedUrl, force = true) } }
            onDismiss()
        })
        AlertRule()
        AlertAction(stringResource(R.string.rss_copy_link), emphasised = false, onClick = {
            clipboard.setText(androidx.compose.ui.text.AnnotatedString(feedUrl))
            onDismiss()
        })
        AlertRule()
        AlertAction(stringResource(R.string.rss_remove), emphasised = false, destructive = true, onClick = { confirming = true })
        AlertRule()
        AlertAction(label = stringResource(R.string.cancel), emphasised = false, onClick = onDismiss)
    }
}

/**
 * Which RSS alert is up: drawn by [RssAlertsHost] over the whole app, outside
 * the pages the glass samples (an alert drawn inside the page it blurs would
 * have the page record itself).
 */
object RssAlerts {
    var adding by mutableStateOf(false)
    var held by mutableStateOf<Pair<String, String>?>(null)
}

/** Draws the RSS alert that is up, if one is. Placed once, over the whole app. */
@Composable
fun RssAlertsHost(hazeState: HazeState) {
    if (RssAlerts.adding) {
        AddRssFeedAlert(hazeState = hazeState, onAdded = { RssAlerts.adding = false }, onDismiss = { RssAlerts.adding = false })
    }
    RssAlerts.held?.let { (title, url) ->
        RssFeedMenuAlert(hazeState = hazeState, title = title, feedUrl = url, onDismiss = { RssAlerts.held = null })
    }
}
