package com.sudhanshu.musicpaglu.ui.components

import com.sudhanshu.musicpaglu.ui.screens.destructiveRed
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.auth.GoogleAccountSession
import com.sudhanshu.musicpaglu.auth.YouTubeProfile
import com.sudhanshu.musicpaglu.data.AccountPlan
import com.sudhanshu.musicpaglu.data.AccountPlanState
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Shared compact selector for every visible YouTube account avatar. Opens out of
 * the account photo at the top right; see [PopupLayer].
 */
@Composable
fun AccountProfileSelector(
    visible: Boolean,
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    hazeState: HazeState,
    onSelect: (GoogleAccountSession, YouTubeProfile) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (GoogleAccountSession) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var managing by remember(visible) { mutableStateOf(false) }
    val plans by AccountPlanState.youtubePlans.collectAsStateWithLifecycle()
    val shape = MaterialTheme.shapes.extraLarge
    // Out of the bar's pill the photo sits in, as wide as its rows need, as
    // the ⋯ menus are: across a tablet's page it was mostly empty.
    PopupLayer(
        visible = visible,
        onDismiss = onDismiss,
        shape = shape,
        contentColor = popupContentColor(),
        surface = { modifier.popupSurface(shape, hazeState) },
    ) {
        // A plain scrolling column: the card asks its content how wide it
        // needs to be, which a lazy list can't answer.
        Column(
            Modifier
                .widthIn(min = MENU_MIN_WIDTH, max = MENU_MAX_WIDTH)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        ) {
            // The title, and Settings as a cog at the window's top right.
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.switch_account), style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).padding(end = 12.dp))
                androidx.compose.material3.IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, stringResource(R.string.settings),
                        tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            // The Google theme: each account's profiles a group of Material 3's
            // containers, then Add account and Manage accounts, then Stats,
            // as the other menus' options are. Elsewhere, plain rows as before.
            val segmented = LocalSegmentGroups.current != null
            accounts.forEachIndexed { index, account ->
                if (segmented && index > 0) GroupBreak()
                Text(account.email.ifBlank { account.name.ifBlank { stringResource(R.string.accounts) } },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(20.dp, 12.dp, 20.dp, 4.dp))
                account.profiles.forEach { profile ->
                    ProfileRow(profile, account.accountId == activeAccountId && profile.profileId == activeProfileId,
                        managing, { onSelect(account, profile); onDismiss() }, { onRemoveAccount(account) },
                        plan = plans["${account.accountId}:${profile.profileId}"])
                }
            }
            if (segmented) GroupBreak()
            SelectorAction(Icons.Rounded.Add, stringResource(R.string.add_account), onAddAccount)
            SelectorAction(Icons.Rounded.ManageAccounts, stringResource(R.string.manage_accounts)) { managing = !managing }
            if (segmented) GroupBreak()
            SelectorAction(Icons.Rounded.BarChart, stringResource(R.string.stats), onOpenStats)
        }
    }
}

/** The air between two groups of containers: see [IosMenuSeparator]. */
@Composable private fun GroupBreak() {
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxWidth()
            .height(SEGMENT_GROUP_GAP - SEGMENT_ROW_GAP)
            .menuSegmentBreak(),
    )
}

/** The menu's width: what its rows need, within these. */
private val MENU_MIN_WIDTH = 260.dp
private val MENU_MAX_WIDTH = 360.dp

@Composable private fun ProfileRow(profile: YouTubeProfile, selected: Boolean, managing: Boolean,
    onClick: () -> Unit, onRemove: () -> Unit, plan: AccountPlan? = null) {
    val description = stringResource(if (selected) R.string.selected_account else R.string.switch_account)
    Row(Modifier.fillMaxWidth().groupedRow().heightIn(min = 56.dp).clickable(role = Role.RadioButton, onClick = if (managing) onRemove else onClick)
        .semantics { contentDescription = description }
        .padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        // The profile in use wears a white ring, a clear gap out from the photo.
        androidx.compose.foundation.layout.Box(
            Modifier
                .size(44.dp)
                .then(if (selected) Modifier.border(2.dp, Color.White, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (profile.avatar != null) AsyncImage(profile.avatar, null, Modifier.size(36.dp).clip(CircleShape), contentScale = com.sudhanshu.musicpaglu.ui.components.thumbnailContentScale())
            else Icon(Icons.Rounded.Person, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) {
            Text(profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(profile.handle.ifBlank { stringResource(if (profile.isBrandAccount) R.string.brand_account else R.string.personal) },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // At the row's right end; signing out takes its place while managing.
        if (managing) Text(stringResource(R.string.sign_out), color = destructiveRed(), modifier = Modifier.padding(start = 16.dp))
        else if (plan != null && plan != AccountPlan.UNKNOWN) PlanBadge(plan, Modifier.padding(start = 16.dp))
    }
}

@Composable private fun SelectorAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().groupedRow().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null); Spacer(Modifier.width(16.dp)); Text(label)
    }
}
