package com.sudhanshu.musicpaglu.ui.components

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.model.MoodGenre
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.NavPage
import androidx.lifecycle.viewModelScope
import org.json.JSONArray
import org.json.JSONObject

/** A place a nav tab's More menu goes straight to, below the pages it offers to swap in. */
enum class NavShortcut {
    HOME_MIXES, HOME_ARTISTS, HOME_FOR_YOU,
    PLAYLISTS_SPOTIFY, PLAYLISTS_NEW, PLAYLISTS_LIBRARY, PLAYLISTS_PLAYLISTS, PLAYLISTS_ARTISTS, PLAYLISTS_ALBUMS, PLAYLISTS_SONGS,
    PODCASTS_LATER, PODCASTS_SUBSCRIPTIONS,
    SEARCH_YOUTUBE, SEARCH_SPOTIFY, SEARCH_LIBRARY, SEARCH_ADDONS, SEARCH_PODCASTS, EXPLORE_CATEGORY,
}

/** One shortcut: where it goes, and for an Explore category, which one. */
data class NavShortcutSpec(val kind: NavShortcut, val category: MoodGenre? = null)

/** What decides which shortcuts a tab offers. */
data class NavShortcutContext(
    val spotify: Boolean = false,
    val signedIn: Boolean = false,
    val mixesDial: Boolean = false,
    val artistDial: Boolean = false,
    /** The Explore categories to offer under Search: the last opened, then others. */
    val explore: List<MoodGenre> = emptyList(),
)

/**
 * The shortcuts a hold on [page]'s tab offers, top to bottom: Home's dials and
 * its For You; the Playlists tab's way into Spotify, a new playlist and the
 * Library; the Library tab's Playlists, Artists, Albums and Songs; the
 * Explore tab's three categories (the last opened, else random); the Podcasts tab's Episodes for later and Subscriptions;
 * Search's sources, Explore and three of its categories. None for the other
 * tabs. Pure, for the tests.
 */
fun navShortcuts(page: NavPage?, context: NavShortcutContext): List<NavShortcutSpec> = buildList {
    when (page) {
        NavPage.HOME -> {
            if (context.mixesDial) add(NavShortcutSpec(NavShortcut.HOME_MIXES))
            if (context.artistDial) add(NavShortcutSpec(NavShortcut.HOME_ARTISTS))
            add(NavShortcutSpec(NavShortcut.HOME_FOR_YOU))
        }
        NavPage.PLAYLISTS -> {
            if (context.spotify) add(NavShortcutSpec(NavShortcut.PLAYLISTS_SPOTIFY))
            if (context.signedIn) add(NavShortcutSpec(NavShortcut.PLAYLISTS_NEW))
            add(NavShortcutSpec(NavShortcut.PLAYLISTS_LIBRARY))
        }
        NavPage.LIBRARY -> {
            add(NavShortcutSpec(NavShortcut.PLAYLISTS_PLAYLISTS))
            add(NavShortcutSpec(NavShortcut.PLAYLISTS_ARTISTS))
            add(NavShortcutSpec(NavShortcut.PLAYLISTS_ALBUMS))
            add(NavShortcutSpec(NavShortcut.PLAYLISTS_SONGS))
        }
        NavPage.PODCASTS -> {
            if (context.signedIn) add(NavShortcutSpec(NavShortcut.PODCASTS_LATER))
            add(NavShortcutSpec(NavShortcut.PODCASTS_SUBSCRIPTIONS))
        }
        NavPage.SEARCH -> {
            add(NavShortcutSpec(NavShortcut.SEARCH_YOUTUBE))
            add(NavShortcutSpec(NavShortcut.SEARCH_SPOTIFY))
            add(NavShortcutSpec(NavShortcut.SEARCH_LIBRARY))
            add(NavShortcutSpec(NavShortcut.SEARCH_ADDONS))
            add(NavShortcutSpec(NavShortcut.SEARCH_PODCASTS))
        }
        NavPage.EXPLORE -> {
            context.explore.take(ExploreRecents.SHOWN).forEach { add(NavShortcutSpec(NavShortcut.EXPLORE_CATEGORY, it)) }
        }
        else -> Unit
    }
}

/** Whether a hold on [page]'s tab has shortcuts of its own (so it opens the menu with no pages left to swap in). */
fun navPageHasShortcuts(page: NavPage?): Boolean =
    page == NavPage.HOME || page == NavPage.PLAYLISTS || page == NavPage.LIBRARY || page == NavPage.PODCASTS ||
        page == NavPage.SEARCH || page == NavPage.EXPLORE

/**
 * The Explore categories opened last, newest first, on this device only
 * (not synced: it is this device's history). Search's shortcuts offer them.
 */
object ExploreRecents {
    const val SHOWN = 3
    private const val KEEP = 6
    private const val PREFS = "dial_explore_recents"
    private const val KEY = "recent"

    private var context: Context? = null
    private val _recent = kotlinx.coroutines.flow.MutableStateFlow<List<MoodGenre>>(emptyList())
    val recent: kotlinx.coroutines.flow.StateFlow<List<MoodGenre>> = _recent

    fun init(app: Context) {
        context = app.applicationContext
        _recent.value = runCatching { decode(prefs()?.getString(KEY, null)) }.getOrDefault(emptyList())
    }

    /** [genre] opened: to the front, once, the oldest let go past [KEEP]. */
    fun record(genre: MoodGenre) {
        val next = recorded(_recent.value, genre, KEEP)
        _recent.value = next
        prefs()?.edit()?.putString(KEY, encode(next))?.apply()
    }

    private fun prefs() = context?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** [list] with [genre] at its front, no other copy of it, at most [keep] long. Pure. */
    fun recorded(list: List<MoodGenre>, genre: MoodGenre, keep: Int): List<MoodGenre> =
        (listOf(genre) + list.filterNot { it.browseId == genre.browseId && it.params == genre.params }).take(keep)

    /**
     * The [SHOWN] to offer: the [recent] ones first, then others from
     * [available] picked by [random], none twice. Pure, for the tests.
     */
    fun offered(recent: List<MoodGenre>, available: List<MoodGenre>, random: kotlin.random.Random): List<MoodGenre> {
        fun same(a: MoodGenre, b: MoodGenre) = a.browseId == b.browseId && a.params == b.params
        val out = ArrayList<MoodGenre>(SHOWN)
        recent.forEach { if (out.size < SHOWN && out.none { o -> same(o, it) }) out += it }
        available.shuffled(random).forEach { if (out.size < SHOWN && out.none { o -> same(o, it) }) out += it }
        return out
    }

    private fun encode(list: List<MoodGenre>): String = JSONArray().apply {
        list.forEach { put(JSONObject().put("t", it.title).put("b", it.browseId).put("p", it.params ?: "")) }
    }.toString()

    private fun decode(raw: String?): List<MoodGenre> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            MoodGenre(o.getString("t"), o.getString("b"), o.optString("p").ifBlank { null })
        }
    }
}

/** What the shortcuts depend on, read live. */
@Composable
fun rememberNavShortcutContext(signedIn: Boolean, explore: UiState<List<com.sudhanshu.musicpaglu.data.model.MoodGenreSection>>): NavShortcutContext {
    val spotify = spotifySignedIn()
    val speedDials by CustomizationSettings.speedDials.collectAsStateWithLifecycle()
    val artistDial by CustomizationSettings.artistDial.collectAsStateWithLifecycle()
    val mixesDial by CustomizationSettings.mixesDial.collectAsStateWithLifecycle()
    val recent by ExploreRecents.recent.collectAsStateWithLifecycle()
    val available = (explore as? UiState.Success)?.data?.flatMap { it.items }.orEmpty()
    // Dealt once a launch, so the three stay put while the menu is opened and closed.
    val seed = remember { kotlin.random.Random.nextInt() }
    val categories = remember(recent, available) { ExploreRecents.offered(recent, available, kotlin.random.Random(seed)) }
    return NavShortcutContext(
        spotify = spotify,
        signedIn = signedIn,
        mixesDial = speedDials && mixesDial,
        artistDial = speedDials && artistDial,
        explore = categories,
    )
}

/** A shortcut's name, as its pill shows it. */
@Composable
fun NavShortcutSpec.label(): String = when (kind) {
    NavShortcut.HOME_MIXES -> stringResource(R.string.nav_shortcut_mixes)
    NavShortcut.HOME_ARTISTS -> stringResource(R.string.dial_page_artists)
    NavShortcut.HOME_FOR_YOU -> stringResource(R.string.dial_page_explore)
    NavShortcut.PLAYLISTS_SPOTIFY -> stringResource(R.string.spotify)
    NavShortcut.PLAYLISTS_NEW -> stringResource(R.string.new_playlist)
    NavShortcut.PLAYLISTS_LIBRARY -> stringResource(R.string.library)
    NavShortcut.PLAYLISTS_PLAYLISTS -> stringResource(R.string.playlists)
    NavShortcut.PLAYLISTS_ARTISTS -> stringResource(R.string.artists)
    NavShortcut.PLAYLISTS_ALBUMS -> stringResource(R.string.albums)
    NavShortcut.PLAYLISTS_SONGS -> stringResource(R.string.songs)
    NavShortcut.PODCASTS_LATER -> stringResource(R.string.episodes_for_later)
    NavShortcut.PODCASTS_SUBSCRIPTIONS -> stringResource(R.string.subscriptions)
    NavShortcut.SEARCH_YOUTUBE -> stringResource(R.string.search_source_youtube)
    NavShortcut.SEARCH_SPOTIFY -> stringResource(R.string.spotify)
    NavShortcut.SEARCH_LIBRARY -> stringResource(R.string.library)
    NavShortcut.SEARCH_ADDONS -> stringResource(R.string.search_source_addons)
    NavShortcut.SEARCH_PODCASTS -> stringResource(R.string.podcasts)
    NavShortcut.EXPLORE_CATEGORY -> category?.title.orEmpty()
}

/** A shortcut's glyph. */
fun NavShortcutSpec.icon(): ImageVector = when (kind) {
    NavShortcut.HOME_MIXES -> Icons.Rounded.Shuffle
    NavShortcut.HOME_ARTISTS -> Icons.Rounded.Person
    NavShortcut.HOME_FOR_YOU -> Icons.Rounded.Star
    NavShortcut.PLAYLISTS_SPOTIFY -> Icons.Rounded.LibraryMusic
    NavShortcut.PLAYLISTS_NEW -> Icons.Rounded.Add
    NavShortcut.PLAYLISTS_LIBRARY -> Icons.Rounded.LibraryMusic
    NavShortcut.PLAYLISTS_PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
    NavShortcut.PLAYLISTS_ARTISTS -> Icons.Rounded.Mic
    NavShortcut.PLAYLISTS_ALBUMS -> Icons.Rounded.Album
    NavShortcut.PLAYLISTS_SONGS -> Icons.Rounded.MusicNote
    NavShortcut.PODCASTS_LATER -> Icons.Rounded.WatchLater
    NavShortcut.PODCASTS_SUBSCRIPTIONS -> Icons.Rounded.Subscriptions
    NavShortcut.SEARCH_YOUTUBE -> Icons.Rounded.Search
    NavShortcut.SEARCH_SPOTIFY -> Icons.Rounded.Search
    NavShortcut.SEARCH_LIBRARY -> Icons.Rounded.LibraryMusic
    NavShortcut.SEARCH_ADDONS -> Icons.Rounded.Extension
    NavShortcut.SEARCH_PODCASTS -> Icons.Rounded.Podcasts
    NavShortcut.EXPLORE_CATEGORY -> Icons.Rounded.Explore
}

/** The podcast Subscriptions page's own id, for its page in the stack. */
const val PODCAST_SUBSCRIPTIONS_ID = "dial:podcast_subscriptions"

/**
 * The part of a shortcut after its tab is up: Home's jump to a dial or to
 * For You, Spotify's page, the new playlist window, a Library page with its
 * tab picked, a Search source (or the podcast search on YouTube), Episodes for
 * later, Subscriptions, an Explore category.
 */
fun runNavShortcut(
    spec: NavShortcutSpec,
    context: Context,
    viewModel: com.sudhanshu.musicpaglu.ui.MainViewModel,
    onSpotify: () -> Unit,
    onNewPlaylist: () -> Unit,
    onLibraryTab: (Int) -> Unit,
    onSearchSource: (com.sudhanshu.musicpaglu.ui.SearchSource, Boolean) -> Unit,
) {
    when (spec.kind) {
        NavShortcut.HOME_MIXES -> com.sudhanshu.musicpaglu.ui.screens.HomeJump.request(com.sudhanshu.musicpaglu.ui.screens.HomeJumpTarget.MIXES)
        NavShortcut.HOME_ARTISTS -> com.sudhanshu.musicpaglu.ui.screens.HomeJump.request(com.sudhanshu.musicpaglu.ui.screens.HomeJumpTarget.ARTISTS)
        NavShortcut.HOME_FOR_YOU -> com.sudhanshu.musicpaglu.ui.screens.HomeJump.request(com.sudhanshu.musicpaglu.ui.screens.HomeJumpTarget.FOR_YOU)
        NavShortcut.PLAYLISTS_SPOTIFY -> onSpotify()
        NavShortcut.PLAYLISTS_NEW -> onNewPlaylist()
        NavShortcut.PLAYLISTS_LIBRARY -> Unit
        // All of the Playlists page's playlists, not a filter left on from before.
        NavShortcut.PLAYLISTS_PLAYLISTS -> PlaylistsSource.reset()
        NavShortcut.PLAYLISTS_SONGS -> onLibraryTab(LIBRARY_TAB_SONGS)
        NavShortcut.PLAYLISTS_ARTISTS -> onLibraryTab(LIBRARY_TAB_ARTISTS)
        NavShortcut.PLAYLISTS_ALBUMS -> onLibraryTab(LIBRARY_TAB_ALBUMS)
        NavShortcut.PODCASTS_LATER -> viewModel.openDetail(
            browseId = com.sudhanshu.musicpaglu.EPISODES_FOR_LATER_ID,
            title = context.getString(R.string.episodes_for_later),
            subtitle = "",
            thumbnailUrl = null,
        )
        NavShortcut.PODCASTS_SUBSCRIPTIONS -> viewModel.openDetail(
            browseId = PODCAST_SUBSCRIPTIONS_ID,
            title = context.getString(R.string.subscriptions),
            subtitle = "",
            thumbnailUrl = null,
        )
        NavShortcut.SEARCH_YOUTUBE -> onSearchSource(com.sudhanshu.musicpaglu.ui.SearchSource.YOUTUBE, false)
        NavShortcut.SEARCH_SPOTIFY -> onSearchSource(com.sudhanshu.musicpaglu.ui.SearchSource.SPOTIFY, false)
        NavShortcut.SEARCH_LIBRARY -> onSearchSource(com.sudhanshu.musicpaglu.ui.SearchSource.LIBRARY, false)
        NavShortcut.SEARCH_ADDONS -> onSearchSource(com.sudhanshu.musicpaglu.ui.SearchSource.ADDONS, false)
        NavShortcut.SEARCH_PODCASTS -> {
            onSearchSource(com.sudhanshu.musicpaglu.ui.SearchSource.YOUTUBE, true)
            com.sudhanshu.musicpaglu.data.podcasts.PodcastSearch.setSource(
                viewModel.viewModelScope,
                com.sudhanshu.musicpaglu.data.podcasts.PodcastSearchSource.YOUTUBE,
            )
        }
        NavShortcut.EXPLORE_CATEGORY -> spec.category?.let(viewModel::openMoodGenre)
    }
}

/** The Library's Songs, Artists and Albums tabs, as its folder pages number them. */
private const val LIBRARY_TAB_SONGS = 0
private const val LIBRARY_TAB_ARTISTS = 1
private const val LIBRARY_TAB_ALBUMS = 2
