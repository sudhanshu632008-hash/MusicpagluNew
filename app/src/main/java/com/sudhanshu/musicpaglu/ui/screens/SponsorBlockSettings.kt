package com.sudhanshu.musicpaglu.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.sponsorblock.SponsorBlock
import com.sudhanshu.musicpaglu.ui.components.IosSwitch

/** The name a SponsorBlock category goes by in Dial, for its key. */
fun sponsorBlockCategoryLabel(key: String): Int = when (key) {
    SponsorBlock.Category.MUSIC_OFFTOPIC.key -> R.string.sponsorblock_music_offtopic
    SponsorBlock.Category.SPONSOR.key -> R.string.sponsorblock_sponsor
    SponsorBlock.Category.SELFPROMO.key -> R.string.sponsorblock_selfpromo
    SponsorBlock.Category.INTERACTION.key -> R.string.sponsorblock_interaction
    SponsorBlock.Category.INTRO.key -> R.string.sponsorblock_intro
    SponsorBlock.Category.OUTRO.key -> R.string.sponsorblock_outro
    SponsorBlock.Category.PREVIEW.key -> R.string.sponsorblock_preview
    SponsorBlock.Category.FILLER.key -> R.string.sponsorblock_filler
    else -> R.string.sponsorblock_part
}

/**
 * Settings › SponsorBlock, a page of its own: the switch, and while it is on,
 * a switch per category, the skip message and podcasts; at the foot, where
 * the data comes from and its licence, in the settings' small faded print.
 * A function of its own, so the settings screen's big body only places it.
 */
@Composable
internal fun SponsorBlockSettingsGroup(
    search: SettingsSearch,
    /** Shown in the search's results rather than on its own page: the group is titled. */
    searching: Boolean = false,
) {
    val enabled by AppSettings.sponsorBlockEnabled.collectAsStateWithLifecycle()
    val categories by AppSettings.sponsorBlockCategories.collectAsStateWithLifecycle()
    val toast by AppSettings.sponsorBlockToast.collectAsStateWithLifecycle()
    val podcasts by AppSettings.sponsorBlockPodcasts.collectAsStateWithLifecycle()
    val title = stringResource(R.string.sponsorblock)
    val shown = SearchableSettingsGroup(search, header = title, showHeader = searching) {
        row(title, "sponsor", "skip", "intro", "outro", "youtube", "music video") {
            SettingsRow(
                icon = Icons.Rounded.FastForward,
                title = title,
                subtitle = stringResource(R.string.sponsorblock_subtitle),
                trailing = { IosSwitch(checked = enabled, onCheckedChange = AppSettings::setSponsorBlockEnabled) },
                onClick = { AppSettings.setSponsorBlockEnabled(!enabled) },
            )
        }
        SponsorBlock.Category.entries.forEach { category ->
            val label = stringResource(sponsorBlockCategoryLabel(category.key))
            row(label, title, "skip", divided = false, shown = enabled) {
                SettingsSubRow(
                    title = label,
                    checked = category.key in categories,
                    onCheckedChange = { AppSettings.setSponsorBlockCategory(category.key, it) },
                )
            }
        }
        val toastTitle = stringResource(R.string.sponsorblock_toast)
        row(toastTitle, title, "message", "undo", divided = false, shown = enabled) {
            SettingsSubRow(title = toastTitle, checked = toast, onCheckedChange = AppSettings::setSponsorBlockToast)
        }
        val podcastsTitle = stringResource(R.string.sponsorblock_podcasts)
        row(podcastsTitle, title, "podcast", "episode", divided = false, shown = enabled) {
            SettingsSubRow(title = podcastsTitle, checked = podcasts, onCheckedChange = AppSettings::setSponsorBlockPodcasts)
        }
    }
    if (shown) SponsorBlockAttribution()
}

/**
 * The page's foot: SponsorBlock's name and links, the data's licence and what
 * is sent, as the settings' own notice is printed (small, faded, centred).
 */
@Composable
private fun SponsorBlockAttribution() {
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val usesData = stringResource(R.string.sponsorblock_attribution)
    val licence = stringResource(R.string.sponsorblock_license)
    val about = stringResource(R.string.sponsorblock_about)
    Text(
        text = buildAnnotatedString {
            append(usesData)
            append(" ")
            withLink(LinkAnnotation.Url(SponsorBlock.SITE, linkStyle)) { append("sponsor.ajay.app") }
            append("  ·  ")
            withLink(LinkAnnotation.Url(SponsorBlock.REPO, linkStyle)) { append("GitHub") }
            append("\n")
            append(licence)
            append(" ")
            withLink(LinkAnnotation.Url(SponsorBlock.LICENSE_URL, linkStyle)) { append("CC BY-NC-SA 4.0") }
            append("\n")
            append(about)
        },
        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, start = ROW_INSET + 8.dp, end = ROW_INSET + 8.dp, bottom = 12.dp),
    )
}
