package com.sudhanshu.musicpaglu

import androidx.compose.material.icons.rounded.Block
import com.sudhanshu.musicpaglu.ui.components.ToastGlyph
import com.sudhanshu.musicpaglu.data.AudioOnlyVideos
import com.sudhanshu.musicpaglu.data.CanvasAudioFixes
import com.sudhanshu.musicpaglu.data.VideoCanvases
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.scaleIn
import androidx.compose.animation.AnimatedVisibility
import com.sudhanshu.musicpaglu.ui.components.predictiveBackShrink
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.automirrored.rounded.Undo
import com.sudhanshu.musicpaglu.data.listentogether.ServerConnectionState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.sudhanshu.musicpaglu.ui.components.SlideDownBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import kotlinx.coroutines.NonCancellable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sudhanshu.musicpaglu.ui.components.LaunchGate
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.TransformOrigin
import com.sudhanshu.musicpaglu.ui.components.popupContentColor
import com.sudhanshu.musicpaglu.ui.components.popupSurface
import com.sudhanshu.musicpaglu.ui.components.PopupLayer
import com.sudhanshu.musicpaglu.ui.screens.SpeedDialIntro
import com.sudhanshu.musicpaglu.ui.screens.DialLaunch
import com.sudhanshu.musicpaglu.ui.screens.behindLaunchOnto
import com.sudhanshu.musicpaglu.ui.screens.DialLaunchPage
import com.sudhanshu.musicpaglu.ui.screens.MOOD_PAGE_KEY
import com.sudhanshu.musicpaglu.ui.screens.moodPageKey
import com.sudhanshu.musicpaglu.ui.screens.ARTIST_DIAL_SHELF_TITLE
import com.sudhanshu.musicpaglu.ui.screens.SpeedDialLucky
import com.sudhanshu.musicpaglu.ui.screens.RecentArtistsScreen
import com.sudhanshu.musicpaglu.ui.screens.ARTIST_DIAL_PAGE_KEY
import com.sudhanshu.musicpaglu.ui.screens.SPEED_DIAL_PAGE_KEYS
import com.sudhanshu.musicpaglu.ui.screens.HomeReset
import com.sudhanshu.musicpaglu.ui.screens.speedDialArtRequest
import com.sudhanshu.musicpaglu.ui.theme.Metropolis
import com.sudhanshu.musicpaglu.ui.components.HomeDialMenu
import com.sudhanshu.musicpaglu.ui.components.tourAnchor
import com.sudhanshu.musicpaglu.ui.components.rememberDealtDialPicks
import com.sudhanshu.musicpaglu.ui.components.rememberMixesDial
import com.sudhanshu.musicpaglu.data.mixes.MixesDial
import com.sudhanshu.musicpaglu.ui.components.dialTileGlassEdge
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sudhanshu.musicpaglu.auth.DiscordLoginScreen
import com.sudhanshu.musicpaglu.auth.SpotifyLoginScreen
import com.sudhanshu.musicpaglu.auth.WebSessionMode
import com.sudhanshu.musicpaglu.auth.YtMusicLoginScreen
import com.sudhanshu.musicpaglu.data.AppUpdateChecker
import com.sudhanshu.musicpaglu.data.LocalMediaRepository
import com.sudhanshu.musicpaglu.data.OfflinePlaylists
import com.sudhanshu.musicpaglu.data.listentogether.JamInviteLink
import com.sudhanshu.musicpaglu.data.listentogether.ListenTogether
import com.sudhanshu.musicpaglu.data.listentogether.partyQueueIndexOf
import com.sudhanshu.musicpaglu.data.NerdStats
import com.sudhanshu.musicpaglu.data.TrackLog
import com.sudhanshu.musicpaglu.data.innertube.InnertubeParser
import com.sudhanshu.musicpaglu.data.model.BrowseType
import com.sudhanshu.musicpaglu.data.model.SubscriptionState
import com.sudhanshu.musicpaglu.data.model.DetailPage
import com.sudhanshu.musicpaglu.data.model.HomeShelf
import com.sudhanshu.musicpaglu.data.model.MoodGenre
import com.sudhanshu.musicpaglu.data.model.LikeStatus
import com.sudhanshu.musicpaglu.data.model.PlaybackSourceType
import com.sudhanshu.musicpaglu.data.model.SearchFilter
import com.sudhanshu.musicpaglu.data.model.SearchResult
import com.sudhanshu.musicpaglu.data.model.ShelfItem
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.data.model.isEpisode
import com.sudhanshu.musicpaglu.data.model.isUnresolvedSpotify
import com.sudhanshu.musicpaglu.data.model.UiState
import com.sudhanshu.musicpaglu.data.model.UserPlaylist
import com.sudhanshu.musicpaglu.data.model.EntityType
import com.sudhanshu.musicpaglu.data.model.EpisodeInfo
import com.sudhanshu.musicpaglu.data.model.SearchHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import com.sudhanshu.musicpaglu.data.model.durationMillis
import com.sudhanshu.musicpaglu.data.scrobbling.LastFM
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.exploreCategoryKey
import com.sudhanshu.musicpaglu.data.settings.PlayedCollections
import com.sudhanshu.musicpaglu.data.settings.DevicePlays
import com.sudhanshu.musicpaglu.data.settings.LibrarySource
import com.sudhanshu.musicpaglu.data.settings.speedDialId
import com.sudhanshu.musicpaglu.data.settings.SpeedDialSource
import com.sudhanshu.musicpaglu.data.settings.LibrarySort
import com.sudhanshu.musicpaglu.data.settings.ThemeMode
import com.sudhanshu.musicpaglu.ui.components.AccountProfileSelector
import com.sudhanshu.musicpaglu.ui.components.DacVolumeHud
import com.sudhanshu.musicpaglu.ui.components.DacVolumeKeys
import com.sudhanshu.musicpaglu.ui.components.handleDacVolumeKey
import com.sudhanshu.musicpaglu.ui.components.VolumeHud
import com.sudhanshu.musicpaglu.ui.components.SpotifyImportAlert
import com.sudhanshu.musicpaglu.ui.screens.AccountAndScrobblingScreen
import com.sudhanshu.musicpaglu.ui.screens.DiscordDialog
import com.sudhanshu.musicpaglu.ui.screens.DiscordDialogHost
import com.sudhanshu.musicpaglu.ui.screens.DiscordScreen
import com.sudhanshu.musicpaglu.ui.screens.EqualizerScreen
import com.sudhanshu.musicpaglu.ui.screens.HistoryScreen
import com.sudhanshu.musicpaglu.ui.screens.libraryDeviceItems
import com.sudhanshu.musicpaglu.ui.screens.SPOTIFY_BROWSE_ID
import com.sudhanshu.musicpaglu.ui.screens.YT_MUSIC_LIBRARY_BROWSE_ID
import com.sudhanshu.musicpaglu.ui.components.AmbientAppColor
import com.sudhanshu.musicpaglu.ui.components.AmbientSpotifyColor
import com.sudhanshu.musicpaglu.ui.components.AmbientYouTubeColor
import com.sudhanshu.musicpaglu.ui.components.rememberAmbientBlobs
import com.sudhanshu.musicpaglu.ui.components.rememberAmbientAccent
import com.sudhanshu.musicpaglu.ui.components.LocalAmbientAccent
import com.sudhanshu.musicpaglu.ui.components.pageAccent
import com.sudhanshu.musicpaglu.ui.components.ambientCompanion
import com.sudhanshu.musicpaglu.ui.screens.libraryExtraLinks
import com.sudhanshu.musicpaglu.ui.screens.LibraryHomeScreen
import com.sudhanshu.musicpaglu.ui.screens.LibraryMenu
import com.sudhanshu.musicpaglu.ui.screens.LibraryChoiceMenu
import com.sudhanshu.musicpaglu.ui.screens.LibraryDuplicatesScreen
import com.sudhanshu.musicpaglu.data.LocalLinks
import com.sudhanshu.musicpaglu.data.hasYouTubeId
import com.sudhanshu.musicpaglu.data.linkedTo
import com.sudhanshu.musicpaglu.ui.components.LinkToYouTubeSheet
import com.sudhanshu.musicpaglu.ui.components.SongFixHost
import com.sudhanshu.musicpaglu.ui.components.rememberSongFixChoices
import com.sudhanshu.musicpaglu.ui.screens.LibrarySearchField
import com.sudhanshu.musicpaglu.ui.screens.LibraryFolderSortMenu
import com.sudhanshu.musicpaglu.ui.screens.LibraryFeed
import com.sudhanshu.musicpaglu.ui.screens.LibrarySuggestion
import com.sudhanshu.musicpaglu.ui.screens.LIBRARY_GROUP_PREFIX
import com.sudhanshu.musicpaglu.ui.screens.dealLibraryFeed
import com.sudhanshu.musicpaglu.ui.screens.libraryGroupId
import com.sudhanshu.musicpaglu.ui.screens.rememberHomeListState
import com.sudhanshu.musicpaglu.ui.screens.rememberLibraryFeedLabels
import com.sudhanshu.musicpaglu.ui.screens.KeptPage
import com.sudhanshu.musicpaglu.ui.screens.KeptPageLocals
import com.sudhanshu.musicpaglu.ui.screens.LibraryFolderTabPill
import com.sudhanshu.musicpaglu.ui.screens.LibraryFolderTabsCovered
import com.sudhanshu.musicpaglu.ui.screens.LibraryFolderScroll
import com.sudhanshu.musicpaglu.ui.screens.browseId
import com.sudhanshu.musicpaglu.ui.screens.hasYouTube
import com.sudhanshu.musicpaglu.ui.screens.LOCAL_LIBRARY_BROWSE_ID
import com.sudhanshu.musicpaglu.ui.screens.LOCAL_TAB_ALBUMS
import com.sudhanshu.musicpaglu.ui.screens.LOCAL_TAB_PLAYLISTS
import com.sudhanshu.musicpaglu.ui.screens.ALL_LIBRARY_BROWSE_ID
import com.sudhanshu.musicpaglu.ui.screens.CACHE_FOLDER_BROWSE_ID
import com.sudhanshu.musicpaglu.ui.screens.ListenTogetherScreen
import com.sudhanshu.musicpaglu.ui.screens.PartyServerEditor
import com.sudhanshu.musicpaglu.ui.screens.SignatureApiEditor
import com.sudhanshu.musicpaglu.ui.screens.SettingsScreen
import com.sudhanshu.musicpaglu.ui.screens.LiquidGlassOptions
import com.sudhanshu.musicpaglu.ui.screens.SourceEditorAlert
import com.sudhanshu.musicpaglu.ui.screens.SourcesScreen
import com.sudhanshu.musicpaglu.data.sources.TrackMatcher
import com.sudhanshu.musicpaglu.ui.screens.SpotifyCanvasAuthScreen
import com.sudhanshu.musicpaglu.ui.screens.SpotifyLibraryScreen
import com.sudhanshu.musicpaglu.data.spotify.SPOTIFY_PAGE_PREFIX
import com.sudhanshu.musicpaglu.playback.AudioCache
import com.sudhanshu.musicpaglu.playback.LinkRequest
import com.sudhanshu.musicpaglu.playback.MusicLink
import com.sudhanshu.musicpaglu.playback.OriginalVersion
import com.sudhanshu.musicpaglu.playback.PlayerDeepLink
import com.sudhanshu.musicpaglu.playback.QueueBuilder
import com.sudhanshu.musicpaglu.playback.QueueCoordinator
import com.sudhanshu.musicpaglu.playback.QueueCoordinator.asQueueEntry
import com.sudhanshu.musicpaglu.playback.AiMix
import com.sudhanshu.musicpaglu.playback.QueueShuffle
import com.sudhanshu.musicpaglu.playback.QueueSource
import com.sudhanshu.musicpaglu.data.model.QueueTier
import com.sudhanshu.musicpaglu.playback.autoplayEnabledFor
import com.sudhanshu.musicpaglu.playback.autoplaySectionStart
import com.sudhanshu.musicpaglu.playback.beginRadioQueue
import com.sudhanshu.musicpaglu.data.TopPicks
import com.sudhanshu.musicpaglu.data.model.TopPick
import com.sudhanshu.musicpaglu.data.model.TopPickKind
import com.sudhanshu.musicpaglu.playback.commitRadioQueue
import com.sudhanshu.musicpaglu.playback.fromAutoplay
import com.sudhanshu.musicpaglu.playback.hasYouTubeOriginal
import com.sudhanshu.musicpaglu.playback.INITIAL_RADIO_TRACKS
import com.sudhanshu.musicpaglu.playback.asRadioSeed
import com.sudhanshu.musicpaglu.playback.awaitSounding
import com.sudhanshu.musicpaglu.playback.loadAutoplayTracks
import com.sudhanshu.musicpaglu.playback.playSongs
import com.sudhanshu.musicpaglu.playback.playBoundedContext
import com.sudhanshu.musicpaglu.playback.cast.CastController
import com.sudhanshu.musicpaglu.playback.contextEntryKey
import com.sudhanshu.musicpaglu.playback.toMediaItem
import com.sudhanshu.musicpaglu.playback.toSong
import com.sudhanshu.musicpaglu.playback.toDirectYouTubeMediaItem
import com.sudhanshu.musicpaglu.playback.toggleAutoplay
import com.sudhanshu.musicpaglu.playback.AutoplayStyles
import com.sudhanshu.musicpaglu.playback.setAutoplayStyle
import com.sudhanshu.musicpaglu.playback.loadMoreAutoplay
import com.sudhanshu.musicpaglu.playback.shownStyleId
import com.sudhanshu.musicpaglu.data.settings.PlayerLayout
import com.sudhanshu.musicpaglu.ui.player.AutoplayStyleChip
import com.sudhanshu.musicpaglu.ui.player.PlayerAutoplayStyles
import com.sudhanshu.musicpaglu.ui.player.PlayerQuickActions
import com.sudhanshu.musicpaglu.playback.toggleShuffle
import com.sudhanshu.musicpaglu.playback.upgradeQuality
import com.sudhanshu.musicpaglu.playback.useSource
import com.sudhanshu.musicpaglu.playback.revertToOriginal
import com.sudhanshu.musicpaglu.playback.swapToVersion
import com.sudhanshu.musicpaglu.playback.smart.VersionAudioAligner
import com.sudhanshu.musicpaglu.download.DownloadSession
import com.sudhanshu.musicpaglu.download.DownloadStore
import com.sudhanshu.musicpaglu.download.MediaTagger
import com.sudhanshu.musicpaglu.download.DownloadTarget
import com.sudhanshu.musicpaglu.download.Downloads
import com.sudhanshu.musicpaglu.ui.components.BrowseActionsSheet
import com.sudhanshu.musicpaglu.ui.components.ListSelectionMenuHost
import com.sudhanshu.musicpaglu.ui.components.BrowseTarget
import com.sudhanshu.musicpaglu.ui.components.ConfirmationAlert
import com.sudhanshu.musicpaglu.ui.components.PlaylistPickerSheet
import com.sudhanshu.musicpaglu.ui.components.ReorderPlaylistSheet
import com.sudhanshu.musicpaglu.ui.components.LongPressOrigin
import com.sudhanshu.musicpaglu.ui.components.SongActionsPresentation
import com.sudhanshu.musicpaglu.ui.components.SongActionsSheet
import com.sudhanshu.musicpaglu.ui.components.SongMenuChoice
import com.sudhanshu.musicpaglu.ui.components.IosMenuPopover
import com.sudhanshu.musicpaglu.ui.components.MenuAnchor
import com.sudhanshu.musicpaglu.ui.components.HeldContextMenu
import com.sudhanshu.musicpaglu.ui.components.GlassMenuDrawer
import com.sudhanshu.musicpaglu.ui.components.HeldItem
import androidx.media3.session.MediaController
import com.sudhanshu.musicpaglu.playback.QualityUpgrade
import com.sudhanshu.musicpaglu.playback.rememberMediaController
import com.sudhanshu.musicpaglu.playback.rememberPlayerState
import com.sudhanshu.musicpaglu.playback.setQueueDragActive
import com.sudhanshu.musicpaglu.ui.MainViewModel
import com.sudhanshu.musicpaglu.ui.SearchSource
import com.sudhanshu.musicpaglu.data.podcasts.EpisodeShows
import com.sudhanshu.musicpaglu.data.podcasts.PodcastSearch
import com.sudhanshu.musicpaglu.ui.screens.PodcastSearchScreen
import com.sudhanshu.musicpaglu.ui.components.BottomFadeScrim
import com.sudhanshu.musicpaglu.ui.components.TopFadeScrim
import com.sudhanshu.musicpaglu.ui.components.glassAccentFill
import com.sudhanshu.musicpaglu.ui.components.lightweightLiquidGlass
import com.sudhanshu.musicpaglu.ui.components.styleSurfaceWithoutBackdrop
import com.sudhanshu.musicpaglu.ui.components.FloatingBarsTapGuard
import com.sudhanshu.musicpaglu.ui.components.BottomTab
import com.sudhanshu.musicpaglu.ui.components.FLOATING_BAR_MAX_WIDTH
import com.sudhanshu.musicpaglu.ui.components.FloatingBottomBar
import com.sudhanshu.musicpaglu.ui.components.LibraryShuffleButton
import com.sudhanshu.musicpaglu.ui.components.GlassNavBar
import com.sudhanshu.musicpaglu.ui.components.floatingtabbar.FloatingTabBarInlineBehavior
import com.sudhanshu.musicpaglu.ui.components.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.sudhanshu.musicpaglu.ui.components.FrostedTopBar
import com.sudhanshu.musicpaglu.ui.components.artworkPageSurface
import com.sudhanshu.musicpaglu.ui.components.HomeStickyLogo
import com.sudhanshu.musicpaglu.ui.components.LastfmLoginAlert
import com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop
import com.sudhanshu.musicpaglu.ui.components.LocalGlassFollowsOptions
import com.sudhanshu.musicpaglu.ui.components.LocalLiquidGlassEnabled
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.LayerBackdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.layerBackdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.sudhanshu.musicpaglu.ui.components.isGlassSupported
import com.sudhanshu.musicpaglu.data.sources.SourceConfig
import com.sudhanshu.musicpaglu.data.sources.SourceKind
import com.sudhanshu.musicpaglu.data.sources.SourceRegistry
import com.sudhanshu.musicpaglu.ui.components.rememberSongLibraryRow
import com.sudhanshu.musicpaglu.ui.components.ListenBrainzTokenAlert
import com.sudhanshu.musicpaglu.ui.components.MiniPlayer
import com.sudhanshu.musicpaglu.ui.components.TopBarAccountButton
import com.sudhanshu.musicpaglu.ui.screens.SegmentedControl
import com.sudhanshu.musicpaglu.ui.components.SearchField
import com.sudhanshu.musicpaglu.ui.components.frostedSurfaceColor
import com.sudhanshu.musicpaglu.sharedui.resources.Res as SharedRes
import com.sudhanshu.musicpaglu.sharedui.resources.search_hint
import com.sudhanshu.musicpaglu.sharedui.resources.search_library_hint
import com.sudhanshu.musicpaglu.ui.components.TopBarDownloadButton
import com.sudhanshu.musicpaglu.ui.components.optimizedHazeEffect
import com.sudhanshu.musicpaglu.ui.components.topBarContentPadding
import com.sudhanshu.musicpaglu.ui.components.AppLanguageDialog
import com.sudhanshu.musicpaglu.ui.components.TranslationLanguageDialog
import com.sudhanshu.musicpaglu.ui.components.LyricsSourcesDialog
import com.sudhanshu.musicpaglu.ui.components.ServerEditorHost
import com.sudhanshu.musicpaglu.ui.components.UpdateAvailableDialog
import com.sudhanshu.musicpaglu.ui.components.WebDavConflictAlert
import com.sudhanshu.musicpaglu.ui.components.FieldConfig
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import androidx.media3.common.Player
import com.sudhanshu.musicpaglu.data.YtMusicRepository
import com.sudhanshu.musicpaglu.ui.player.NowPlayingScreen
import com.sudhanshu.musicpaglu.ui.player.MusicVideoEngine
import com.sudhanshu.musicpaglu.ui.player.CanvasPictureSync
import com.sudhanshu.musicpaglu.ui.player.PlayerSheetMotion
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import com.sudhanshu.musicpaglu.ui.components.MiniPlayerPull
import com.sudhanshu.musicpaglu.ui.components.HIDDEN_USER_NAME
import com.sudhanshu.musicpaglu.ui.components.masked
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import com.sudhanshu.musicpaglu.ui.player.LocalPlayerDock
import com.sudhanshu.musicpaglu.ui.player.PlayerDock
import com.sudhanshu.musicpaglu.ui.player.PlayerPanel
import com.sudhanshu.musicpaglu.ui.tablet.DockedPlayerPane
import com.sudhanshu.musicpaglu.ui.components.slideAwayUnderPlayer
import com.sudhanshu.musicpaglu.ui.screens.DetailScreen
import com.sudhanshu.musicpaglu.ui.screens.ExploreScreen
import com.sudhanshu.musicpaglu.ui.screens.LocalMusicScreen
import com.sudhanshu.musicpaglu.ui.screens.HomeScreen
import com.sudhanshu.musicpaglu.ui.screens.LibraryGridPage
import com.sudhanshu.musicpaglu.ui.screens.toSpotifyPlaylist
import com.sudhanshu.musicpaglu.ui.screens.MoodGenrePlaylistsScreen
import com.sudhanshu.musicpaglu.ui.screens.SearchScreen
import com.sudhanshu.musicpaglu.data.settings.SongSort
import com.sudhanshu.musicpaglu.ui.replay.StatsScreen
import com.sudhanshu.musicpaglu.ui.replay.rememberReplayState
import com.sudhanshu.musicpaglu.ui.theme.BitChordTheme
import com.sudhanshu.musicpaglu.ui.theme.rememberArtworkPalette
import com.sudhanshu.musicpaglu.ui.theme.rememberNowPlayingTint
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import com.sudhanshu.musicpaglu.ui.theme.Tiny5Lcd
import com.sudhanshu.musicpaglu.ui.components.homeTitleWithDial
import com.sudhanshu.musicpaglu.data.canvas.AppleArtistArtRepository
import com.sudhanshu.musicpaglu.data.canvas.keyColors
import com.sudhanshu.musicpaglu.ui.theme.SystemBarIcons
import com.sudhanshu.musicpaglu.ui.utils.guardSheetFromContentTouches
import com.sudhanshu.musicpaglu.ui.utils.rememberIosOverscrollFactory
import com.sudhanshu.musicpaglu.ui.performance.describeForLog
import com.sudhanshu.musicpaglu.ui.performance.performanceModeId
import com.sudhanshu.musicpaglu.ui.performance.refreshRateRefused
import com.sudhanshu.musicpaglu.ui.performance.resolvePerformanceRefreshRate
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.sudhanshu.musicpaglu.data.withChosenAlbumArt
import com.sudhanshu.musicpaglu.data.withCustomCover
import com.sudhanshu.musicpaglu.data.withCustomCovers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale
import com.sudhanshu.musicpaglu.ui.components.groupedRow
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing

/** A full first screen of a native YouTube Music radio before AutoPlay tops it up. */
/** How much of an artist page's header scrolls away before the top fade begins. */
private const val TOP_FADE_START = 0.55f

/** How much of the header's height the fade takes to reach full strength. */
private const val TOP_FADE_RAMP = 0.3f

/** How long the blur along Explore's top takes to come and go. */

/** How long whoever asked for a station waits for its first song to sound before no longer waiting. */
private const val RADIO_START_WAIT_MS = 8_000L

/** How long the Library page waits on its songs and shelves before dealing without them. */
private const val LIBRARY_DEAL_WAIT_MS = 15_000L

/** The Settings sub-screen listing the All library's detected duplicates. */
private const val LIBRARY_DUPLICATES_SCREEN = "library_duplicates"

/** The page key of a Settings category's page, before the category's name. */
private const val SETTINGS_SECTION_KEY_PREFIX = "settings:"

// Settings' own pages that slide in off its main page as a category does.
private val SETTINGS_PAGE_KEYS = setOf("sources", "account_scrobbling", "listen_together")

/**
 * Where the iOS menus hang from, and which Settings category is open. Kept
 * here rather than as locals of [BitChordApp]: its content lambdas already
 * carry as many captured values as the JVM allows a method, and one more
 * local read inside them no longer loads.
 */
private object MenuNav {
    /** The ⋮ or ⋯ the track menu was opened from, for [IosMenuPopover] to hang off. */
    var songMenuAnchor by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)

    /** The ⋯ the album or playlist menu was opened from. */
    var browseMenuAnchor by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)

    /** The Settings category open as a page of its own, or null for Settings' main page. */
    var settingsSection by mutableStateOf<com.sudhanshu.musicpaglu.ui.screens.SettingsCategory?>(null)

    /**
     * Settings' main page's scroll. Kept out here, past the page's own life in
     * the transition, so backing out of a category returns to where the list
     * was; set back to the top once Settings itself closes.
     */
    val settingsMainScroll = androidx.compose.foundation.ScrollState(0)

    /**
     * The page key Settings is shown under: its main page, or one category's.
     * In two panes the category is beside the main page, not a page of its own.
     */
    fun settingsPageKey(twoPane: Boolean): String =
        settingsSection?.takeUnless { twoPane }?.let { SETTINGS_SECTION_KEY_PREFIX + it.name } ?: "settings"
}

/** From this width, a window wider than it is tall shows Settings in two panes. */
private val SETTINGS_TWO_PANE_MIN_WIDTH = 840.dp

/** How often a split window asks whether the pages have a back step of their own. */
private const val PAGES_BACK_POLL_MS = 120L

/** The widest Settings' main page is, beside a category. */
private val SETTINGS_MAIN_PANE_MAX = 440.dp

/** The widest a Settings page is: past this its rows have margins at the sides. */
private val SETTINGS_PAGE_MAX = 720.dp

/** The category shown beside Settings' main page before one is picked. */
private val SETTINGS_FIRST_PANE = com.sudhanshu.musicpaglu.ui.screens.SettingsCategory.entries.first()

/** A Library page sliding in or out, side by side with the one it replaces. */
private const val PAGE_SLIDE_MS = 340

/** Switching tabs: the old page fading out, then the new one fading and growing in. */
private const val TAB_FADE_OUT_MS = 55

/** How long Settings takes to fade out over the page it was opened from: half as fast as before (220). Opening is 9/11 of it. */
private const val SETTINGS_FADE_MS = 440
private const val TAB_FADE_IN_MS = 135
private const val TAB_FADE_IN_SCALE = 0.985f


class MainActivity : AppCompatActivity() {
    /** The app's own splash logo, for a start the system gives no logo to (see LaunchLogoView). */
    private var launchLogo: com.sudhanshu.musicpaglu.ui.components.LaunchLogoView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.sudhanshu.musicpaglu.data.sources.LosslessRenewLink.consume(this, intent)
        enableEdgeToEdge()
        // For the widgets: the app has a window now.
        com.sudhanshu.musicpaglu.widget.MediaWidgetSnapshot.markUi(this, true)
        com.sudhanshu.musicpaglu.widget.AppWindowService.start(this)
        com.sudhanshu.musicpaglu.widget.MediaWidget.refresh(this)
        // The widgets' text is in the app's typeface, and their logo and control
        // gradients in its accent (the cover's, or the listener's own colour when
        // it does not follow the artwork): a change of either redraws them.
        lifecycleScope.launch {
            var first = true
            kotlinx.coroutines.flow.combine(
                CustomizationSettings.appFont,
                CustomizationSettings.alloFont,
                CustomizationSettings.appColorPrimary,
                CustomizationSettings.ambientFollowsArtwork,
            ) { font, allo, accent, follows -> listOf(font, allo, accent, follows) }
                .collect {
                    if (first) first = false else com.sudhanshu.musicpaglu.widget.MediaWidget.refresh(applicationContext)
                }
        }
        // A fresh start plays the dial's entrance once the app is on screen; a
        // rotation or a restored activity doesn't play it again.
        if (savedInstanceState == null) {
            SpeedDialIntro.played = false
            CustomizationSettings.pinArtRefreshed = false
            SpeedDialIntro.canStart = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        } else {
            SpeedDialIntro.played = true
        }
        // The system splash sweeps off the app once it lets go, top left to
        // bottom right: see LaunchGate and LaunchWipeView. With "reduce
        // animation" on it fades, as it always did.
        // Started from a widget, the system's splash has no logo (see
        // LaunchLogoView), so the app draws it itself from the first frame.
        val ownSplash = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            savedInstanceState == null &&
            intent?.getBooleanExtra(com.sudhanshu.musicpaglu.widget.EXTRA_FROM_WIDGET, false) == true &&
            !AppSettings.reduceAnimation.value
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { view ->
                val decor = window.decorView as? android.view.ViewGroup
                if (ownSplash) {
                    // The app's own logo is under it: it starts as this goes.
                    launchLogo?.begin()
                    view.remove()
                } else if (decor == null || AppSettings.reduceAnimation.value) {
                    view.animate()
                        .alpha(0f)
                        .setDuration(LaunchGate.EXIT_FADE_MS)
                        .withEndAction { view.remove() }
                        .start()
                } else {
                    val splashDark = com.sudhanshu.musicpaglu.ui.components.SplashTheme.isDark(this, AppSettings.themeMode.value)
                    com.sudhanshu.musicpaglu.ui.components.LaunchWipeView(this, splashDark)
                        .runOver(decor, view.iconView) { view.remove() }
                }
            }
            // Hold the first frame, and so the system splash and its animation,
            // until Home is ready to be seen (see LaunchGate). A rotation or
            // a return to a live activity has nothing to wait for.
            if (savedInstanceState == null) {
                LaunchGate.open = false
                LaunchGate.createdAt = android.os.SystemClock.uptimeMillis()
                val content = findViewById<View>(android.R.id.content)
                if (ownSplash) {
                    val logoView = com.sudhanshu.musicpaglu.ui.components.LaunchLogoView(
                        this,
                        com.sudhanshu.musicpaglu.ui.components.SplashTheme.isDark(this, AppSettings.themeMode.value),
                    )
                    launchLogo = logoView
                    (window.decorView as android.view.ViewGroup).addView(
                        logoView,
                        android.view.ViewGroup.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        ),
                    )
                } else content.viewTreeObserver.addOnPreDrawListener(
                    object : android.view.ViewTreeObserver.OnPreDrawListener {
                        override fun onPreDraw(): Boolean {
                            val held = android.os.SystemClock.uptimeMillis() - LaunchGate.createdAt
                            if (!LaunchGate.open && held < LaunchGate.MAX_HOLD_MS) return false
                            content.viewTreeObserver.removeOnPreDrawListener(this)
                            return true
                        }
                    },
                )
                // The first frame is held for the splash: the time to start
                // what can only be started on this thread.
                runCatching { com.sudhanshu.musicpaglu.data.WebViewWarmUp.behindSplash(this) }
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    LaunchGate.open = true
                }, 1500L)
            } else {
                LaunchGate.open = true
            }
        }
        // Before the composition, so a cold launch from a widget's artwork has
        // the request already standing by the time BitChordApp first reads it.
        PlayerDeepLink.consume(intent)
        JamInviteLink.consume(intent)
        // Likewise for a link tapped or shared from another app — see [MusicLink].
        MusicLink.consume(intent)
        // And the logging notification's tap — see [LoggingNotification].
        com.sudhanshu.musicpaglu.data.LoggingNotification.consume(intent)
        setContent {
            val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
            // The next launch's splash follows the theme picked here.
            LaunchedEffect(theme) { com.sudhanshu.musicpaglu.ui.components.SplashTheme.remember(this@MainActivity, theme) }
            val highPerformance by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
            val cropThumbnails by CustomizationSettings.cropThumbnails.collectAsStateWithLifecycle()
            val dialTileStyle by CustomizationSettings.dialTileStyle.collectAsStateWithLifecycle()
            val iosOverscrollFactory = rememberIosOverscrollFactory()
            val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()
            val composeView = LocalView.current
            // Recording is a key so that switching logging on writes these
            // lines too: the mode was applied at launch, before any log.
            val logRecording by com.sudhanshu.musicpaglu.data.LogRecorder.recording.collectAsStateWithLifecycle()
            LaunchedEffect(highPerformance, performanceRefreshRate, composeView, logRecording) {
                applyPerformanceMode(highPerformance, performanceRefreshRate, composeView)
                if (logRecording) logPerformanceMode("applied", highPerformance, performanceRefreshRate, composeView)
                if (!highPerformance && !logRecording) return@LaunchedEffect
                // And once the display has had time to switch, or not to.
                delay(PERFORMANCE_LOG_SETTLE_MS)
                if (logRecording) logPerformanceMode("settled", highPerformance, performanceRefreshRate, composeView)
                if (!highPerformance) return@LaunchedEffect
                // The display changes mode for the window in front, so only a
                // window that has been in front for a while says what its own
                // request did. At launch the splash is in front of this one.
                var waits = 0
                while (!hasWindowFocus() && waits++ < PERFORMANCE_FOCUS_WAITS) delay(PERFORMANCE_FOCUS_WAIT_MS)
                delay(PERFORMANCE_LOG_SETTLE_MS)
                if (withdrawRefusedRefreshRate(performanceRefreshRate, composeView) && logRecording) {
                    logPerformanceMode("taken back", highPerformance, performanceRefreshRate, composeView)
                    delay(PERFORMANCE_LOG_SETTLE_MS)
                    logPerformanceMode("settled", highPerformance, performanceRefreshRate, composeView)
                }
            }
            // Frame times go into a log session while one is recording, so a
            // report of stutter comes with the page and the numbers.
            androidx.compose.runtime.DisposableEffect(logRecording) {
                if (logRecording) com.sudhanshu.musicpaglu.ui.performance.FrameLog.start(window)
                onDispose { com.sudhanshu.musicpaglu.ui.performance.FrameLog.stop(window) }
            }
            val darkTheme = when (theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.VIBRANT -> true
            }
            // The Vibrant theme: the page is the accent, a little darker,
            // and changes with it as one song gives way to the next.
            val vibrantOn = theme == ThemeMode.VIBRANT
            BitChordTheme(
                darkTheme = darkTheme,
                vibrant = com.sudhanshu.musicpaglu.ui.theme.rememberVibrantFill(vibrantOn, AmbientAppColor),
            ) {
                // The glass surfaces sample this layer, and a layer records only
                // what is drawn into it — which, for BitChord, is a page that
                // paints no background of its own. Everywhere a page is not
                // showing artwork the recording is transparent, so the glass had
                // nothing to blur there and you saw straight through it to the
                // sharp page underneath: album art came through the bar blurred
                // and text came through it untouched. The window's background is
                // the floor the pages have always been drawn against, so it is
                // laid down here too and the recording is opaque like the screen.
                val windowBackground by androidx.compose.runtime.rememberUpdatedState(MaterialTheme.colorScheme.background)
                val paintBackdrop: ContentDrawScope.() -> Unit = remember {
                    {
                        drawRect(windowBackground)
                        drawContent()
                    }
                }
                val appBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)
                val ambientOn by CustomizationSettings.ambientBackground.collectAsStateWithLifecycle()
                val frosted = if (!ambientOn) {
                    null
                } else if (darkTheme) {
                    Color.White.copy(alpha = 0.075f)
                } else {
                    Color.Black.copy(alpha = 0.05f)
                }
                // Text fields go frosted on the glass-shaped surfaces too, not
                // only over the coloured background: a solid grey field on
                // glass or frost looked like a hole in it.
                val frostedFields = frosted ?: if (isGlassSupported()) {
                    if (darkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
                } else {
                    null
                }
                CompositionLocalProvider(
                    com.sudhanshu.musicpaglu.ui.components.LocalFrostedSurface provides frosted,
                    com.sudhanshu.musicpaglu.ui.components.LocalFrostedFields provides frostedFields,
                    LocalOverscrollFactory provides iosOverscrollFactory,
                    // Compose's own haptics (slider ticks, long presses) obey
                    // the "Disable haptics" switch, as Haptics.play does.
                    androidx.compose.ui.platform.LocalHapticFeedback provides
                        com.sudhanshu.musicpaglu.ui.haptics.rememberGatedHapticFeedback(),
                    // Glass, Frost and Solid share one layout; the app style
                    // only decides what its surfaces are made of.
                    LocalLiquidGlassEnabled provides true,
                    com.sudhanshu.musicpaglu.ui.components.LocalAppThemeDark provides darkTheme,
                    LocalAppBackdrop provides appBackdrop,
                    com.sudhanshu.musicpaglu.ui.components.LocalCropThumbnails provides cropThumbnails,
                    com.sudhanshu.musicpaglu.ui.components.LocalDialTileStyle provides dialTileStyle,
                    com.sudhanshu.musicpaglu.ui.components.LocalDialTileGlassEdge provides ::dialTileGlassEdge,
                    // Cards in a page (For You's playlists) in the app's style,
                    // as Home's chips in the list are: nothing sampled from
                    // the page they are in.
                    com.sudhanshu.musicpaglu.ui.screens.LocalStyledCardSurface provides { shape, tint ->
                        (
                            styleSurfaceWithoutBackdrop(shape, carriesText = true)
                                ?: lightweightLiquidGlass(
                                    shape,
                                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                )
                            ).glassAccentFill(shape, tint)
                    },
                    com.sudhanshu.musicpaglu.ui.components.LocalDialTileOutset provides
                        com.sudhanshu.musicpaglu.ui.components.dialTileGlassOutset(dialTileStyle),
                ) {
                // The window's width, measured rather than asked for.
                //
                // `Configuration.screenWidthDp` is the wrong question here: in a
                // freeform or desktop window it can report the display rather
                // than the window it is actually in, and it lands a beat late
                // when that window is dragged. The layout downstream splits in
                // two on the strength of this number and sizes both halves from
                // it, so a stale one is a player pane sized for a window that no
                // longer exists and a page squeezed to a sliver to pay for it.
                // A measured constraint cannot be stale — it is the very width
                // the split is about to be laid out in.
                // In the Vibrant theme the page's floor is drawn here: the
                // window's own is black.
                BoxWithConstraints(
                    Modifier.fillMaxSize().then(if (vibrantOn) Modifier.background(windowBackground) else Modifier),
                ) {
                    BitChordApp(
                        darkTheme = darkTheme,
                        windowWidth = maxWidth,
                        windowHeight = maxHeight,
                        appBackdrop = appBackdrop,
                    )
                }
                }
            }
        }
        // A log left on over this launch: its frame times start with the
        // window's first frame, not once the first page has been composed.
        if (com.sudhanshu.musicpaglu.data.LogRecorder.recording.value) {
            com.sudhanshu.musicpaglu.ui.performance.FrameLog.start(window)
        }
    }

    /**
     * The volume keys move the DAC's own volume while direct USB output owns
     * it: Android's music stream no longer reaches that DAC, so the system
     * volume would change nothing anyone hears. Handled here rather than left
     * to the media session so the app's own HUD answers instead of Android's
     * remote-volume panel; in the background the session takes them. A sheet
     * in a window of its own asks the same through [DacVolumeKeys].
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        handleDacVolumeKey(event) || super.dispatchKeyEvent(event)

    /**
     * Requests a window refresh rate without forcing a display mode or
     * resolution. Android may still lower it for temperature, battery state or
     * hardware limits, which is why Settings describes this as a preference.
     */
    private fun applyPerformanceMode(enabled: Boolean, refreshRate: Int, composeView: View) {
        val supportedRefreshRate = composeView.display.resolvePerformanceRefreshRate(refreshRate)
        // Not a rate this display has already turned down: see
        // [withdrawRefusedRefreshRate].
        val ask = enabled && supportedRefreshRate != refusedRefreshRate
        window.attributes = window.attributes.apply {
            preferredRefreshRate = if (ask) supportedRefreshRate.toFloat() else 0f
            // The mode itself as well as the rate. A preferred rate is only a
            // vote, and several phones answer it with their everyday ceiling
            // (120 on a 165Hz panel); naming the mode is the stronger ask. The
            // mode named has the resolution already in use, so this still
            // never changes that.
            preferredDisplayModeId = if (ask) {
                composeView.display.performanceModeId(supportedRefreshRate)
            } else {
                0
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.setFrameRatePowerSavingsBalanced(!ask)
            composeView.requestedFrameRate = if (ask) {
                supportedRefreshRate.toFloat()
            } else {
                View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
            }
        }
    }

    /**
     * The rate this display was asked for and answered with less, in this run
     * of the app. Not asked for again: see [withdrawRefusedRefreshRate].
     */
    private var refusedRefreshRate = 0

    /**
     * Takes the request for a refresh rate back if the display has answered
     * it with a slower one, and says whether it did.
     *
     * The request is meant to raise the rate. A 165Hz OnePlus ran the app at
     * 120Hz for as long as it asked for 165, mode and rate both, and at 165Hz
     * when it asked for nothing: there the phone gives its top rate only to a
     * window with no request of its own, and the request was what held the
     * app down. With it taken back the window is as it is with high
     * performance mode off, which is the most such a phone gives.
     *
     * A phone that takes the request runs the mode asked for, and nothing
     * changes for it.
     */
    private fun withdrawRefusedRefreshRate(refreshRate: Int, composeView: View): Boolean {
        if (!hasWindowFocus()) return false
        val display = composeView.display ?: return false
        val asked = display.resolvePerformanceRefreshRate(refreshRate)
        if (asked == refusedRefreshRate) return false
        // The mode's rate and the rate the app is given: either one at the
        // rate asked for is the request taken.
        val running = maxOf(display.refreshRate, display.mode?.refreshRate ?: 0f)
        if (!refreshRateRefused(askedHz = asked, runningHz = running)) return false
        refusedRefreshRate = asked
        applyPerformanceMode(true, refreshRate, composeView)
        return true
    }

    /** What was asked of the display and what it is doing; see [describeForLog]. */
    private fun logPerformanceMode(stage: String, enabled: Boolean, refreshRate: Int, composeView: View) {
        val attributes = window.attributes
        val viewRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            composeView.requestedFrameRate.toString()
        } else {
            "n/a"
        }
        com.sudhanshu.musicpaglu.data.TrackLog.i(
            "Display",
            "performance mode $stage: on=$enabled, chosen=${refreshRate}Hz, " +
                "asked rate=${attributes.preferredRefreshRate}, asked mode=#${attributes.preferredDisplayModeId}, " +
                "view rate=$viewRate, API ${Build.VERSION.SDK_INT}, ${Build.MANUFACTURER} ${Build.MODEL}; " +
                composeView.display.describeForLog(),
        )
    }

    /** Every touch on the window goes by here: the frame log times the first frames of a swipe. */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        com.sudhanshu.musicpaglu.ui.performance.FrameLog.touch(ev)
        return super.dispatchTouchEvent(ev)
    }

    /**
     * The other half of the relay. This activity is `singleTask`, so once it is
     * running a second tap on the widget does not rebuild anything — it arrives
     * here, and [onCreate] never runs again.
     */
    override fun onStart() {
        super.onStart()
        // Started again at each return to the screen: the system lets an idle
        // background service go, and this one has to be there when the task is swiped away.
        com.sudhanshu.musicpaglu.widget.AppWindowService.start(this)
    }

    override fun onDestroy() {
        // The window is gone for good (not a rotation): a widget set to show the
        // app's icon while the app is closed can now do so.
        if (isFinishing) {
            com.sudhanshu.musicpaglu.widget.MediaWidgetSnapshot.markUi(this, false)
            com.sudhanshu.musicpaglu.widget.MediaWidget.refreshNow(this)
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Replaces what getIntent() returns, so the extra this consumes is the
        // one that just arrived and not the one the task was started with.
        setIntent(intent)
        PlayerDeepLink.consume(intent)
        JamInviteLink.consume(intent)
        MusicLink.consume(intent)
        com.sudhanshu.musicpaglu.data.LoggingNotification.consume(intent)
        com.sudhanshu.musicpaglu.data.sources.LosslessRenewLink.consume(this, intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
private fun BitChordApp(
    darkTheme: Boolean,
    /** The width of the window this is laid out in — see the call site. */
    windowWidth: Dp,
    /**
     * The window's height, measured the same way and for the same reason as
     * [windowWidth] — and needed alongside it for exactly one thing: telling
     * a portrait window apart from a landscape one. Width alone can't; a
     * big tablet's portrait width comfortably clears a phone's landscape
     * width, so the two-column player (see [landscapePlayerAvailable])
     * would fire in portrait too if it only ever asked about width.
     */
    windowHeight: Dp,
    appBackdrop: LayerBackdrop,
    viewModel: MainViewModel = viewModel(),
) {
    val context = LocalContext.current
    val hazeState = remember { HazeState() }
    // Recording the backdrop layer costs a draw pass, so it only runs when a
    // liquid-glass surface (the nav bar or artwork-page back button) can sample it.
    val glassActive = LocalLiquidGlassEnabled.current && isGlassSupported()
    // "Reduce dynamic blur" keeps the glass bar's *shape* — the folding
    // now-playing-and-tabs component is a layout, not an effect, and dropping
    // back to the two stacked bars would be answering a question about material
    // with a different screen. What it drops is the sampling: the surfaces fill
    // solid (see [Modifier.liquidGlass]) and the whole-page layer recording
    // below goes with them, which is the part that costs a draw pass.
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glassSamplesBackdrop = glassActive && !reduceDynamicBlur
    // What folds [GlassNavBar] between its expanded and inline shapes. Held here
    // rather than inside the bar because the page's scroll is what drives it,
    // and the page is a sibling of the bar rather than a child.
    val navTabConfig by CustomizationSettings.navTabs.collectAsStateWithLifecycle()
    val keepNavBarExpanded by CustomizationSettings.keepNavBarExpanded.collectAsStateWithLifecycle()
    // The folding bar, with Search apart from the other tabs, is the animated
    // navigation bar, in every app style. With that setting off the tabs sit
    // together on one bar under the mini player.
    // The Google quick theme has Material 3's flat bar, never the folding glass one.
    val googleNavBar = com.sudhanshu.musicpaglu.ui.screens.activeQuickTheme() == com.sudhanshu.musicpaglu.data.settings.QuickTheme.GOOGLE
    val navBarScroll = rememberFloatingTabBarScrollConnection(
        inlineBehavior = if (keepNavBarExpanded) {
            FloatingTabBarInlineBehavior.Never
        } else {
            FloatingTabBarInlineBehavior.OnScrollDown
        },
    )
    // Tucks the library's shuffle button away while a page scrolls down.
    val shuffleScroll = remember { com.sudhanshu.musicpaglu.ui.components.HideOnScrollConnection() }
    // The pages the bar shows, by page id, Search last.
    val barPages = remember(navTabConfig) { CustomizationSettings.visibleNavPages(navTabConfig).map { it.id } }
    val startTab = remember(barPages) {
        CustomizationSettings.startPage.value.id.takeIf { it in barPages } ?: barPages.first()
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(startTab) }
    /**
     * Whether the player's sheet is up. The player is always a full-screen
     * take-over raised over the page, on every window size — the library
     * stays full-screen behind a mini player rather than losing a lane to a
     * permanent pane.
     */
    var showNowPlaying by remember { mutableStateOf(false) }
    // A large window's split (see [tabletSplitOn]): the pages on the left and
    // the player always open on the right, with no mini player. Asked of the
    // measured width, so turning a tablet, unfolding, or a multi-window half
    // decides again; nothing is rebuilt for it but the panes' widths.
    val tabletLayout by CustomizationSettings.tabletLayout.collectAsStateWithLifecycle()
    // On a foldable opened flat the split sits on the hinge, each side its own screen.
    val separatingHinge = com.sudhanshu.musicpaglu.ui.tablet.rememberSeparatingHinge()
    val playerDocked = com.sudhanshu.musicpaglu.ui.tablet.tabletSplitOn(tabletLayout, windowWidth, separatingHinge)
    val splitPanes = com.sudhanshu.musicpaglu.ui.tablet.tabletSplitPanes(windowWidth, separatingHinge)
    val dockPaneWidth = splitPanes.player
    // What the pages give up: the pane, and the hinge's own width beside it.
    val dockLaneWidth = splitPanes.lane
    // The docked player grown to the whole window, from its full screen
    // button; kept across launches, as the player was last left. [playerFullShown]
    // follows it once the player has faded out, so it changes shape unseen
    // (see [DockedPlayerPane]).
    val playerFullScreen by CustomizationSettings.tabletPlayerFullScreen.collectAsStateWithLifecycle()
    var playerFullShown by remember { mutableStateOf(playerFullScreen) }
    val playerPaneFade = remember { Animatable(1f) }
    // How far the pane's edge has gone toward the window's (see [DockedPlayerPane]).
    val playerPaneGrow = remember { Animatable(if (playerFullScreen) 1f else 0f) }
    val reduceSplitMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    LaunchedEffect(playerFullScreen) {
        val to = if (playerFullScreen) 1f else 0f
        if (playerFullShown == playerFullScreen && playerPaneGrow.value == to) return@LaunchedEffect
        if (reduceSplitMotion) {
            playerFullShown = playerFullScreen
            playerPaneGrow.snapTo(to)
            return@LaunchedEffect
        }
        // Out of sight for the switch of shape, then uncovered as the edge
        // travels, and up again as it lands.
        playerPaneFade.animateTo(0f, tween(com.sudhanshu.musicpaglu.ui.tablet.PANE_SWITCH_OUT_MS))
        playerFullShown = playerFullScreen
        coroutineScope {
            launch {
                playerPaneGrow.animateTo(
                    to,
                    tween(com.sudhanshu.musicpaglu.ui.tablet.PANE_GROW_MS, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)),
                )
            }
            playerPaneFade.animateTo(
                1f,
                tween(com.sudhanshu.musicpaglu.ui.tablet.PANE_SWITCH_IN_MS, delayMillis = 60, easing = FastOutSlowInEasing),
            )
        }
    }
    // Docked, the player is open by being there: nothing raises it over the
    // pages, whatever asks to (a widget's tap, a link, a page closing back to it).
    LaunchedEffect(playerDocked, showNowPlaying) {
        if (playerDocked && showNowPlaying) showNowPlaying = false
    }
    // The width the player is laid out for: its pane, or the whole window.
    val playerWindowWidth = if (playerDocked && !playerFullShown) dockPaneWidth else windowWidth
    // Back in a split window: the pages' first. While the docked player has
    // its lyrics or queue up, whether the pages have anything of their own to
    // go back to (a page, Settings, a menu, another tab) is read off the
    // activity's dispatcher, which in a split window holds only theirs (the
    // player's layers take back through the window's overlay callback). Read
    // a few times a second, and only while it matters.
    var pagesHaveBack by remember { mutableStateOf(false) }
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    LaunchedEffect(playerDocked, playerFullShown, backDispatcher) {
        if (!playerDocked || playerFullShown || backDispatcher == null) {
            pagesHaveBack = false
            return@LaunchedEffect
        }
        // Read in the flow, not here: the root does not recompose for the lyrics.
        androidx.compose.runtime.snapshotFlow { com.sudhanshu.musicpaglu.ui.player.PlayerSubviews.open }
            .collectLatest { open ->
                if (!open) {
                    pagesHaveBack = false
                    return@collectLatest
                }
                while (true) {
                    pagesHaveBack = backDispatcher.hasEnabledCallbacks()
                    delay(PAGES_BACK_POLL_MS)
                }
            }
    }
    // The width the pages have: the window's, less the player's lane.
    val pagesWidth = if (playerDocked) windowWidth - dockLaneWidth else windowWidth
    // The DAC's own volume while direct USB output owns it; the full player
    // has its own bar for that, so the HUD stays out of its way.
    androidx.compose.runtime.SideEffect { VolumeHud.suppressed = showNowPlaying || playerDocked }
    // Phones keep the menus upright: only the player turns to landscape.
    // Tablets, and a foldable while it's open, follow auto-rotate everywhere.
    // Read from the live configuration, so folding or unfolding decides again.
    // The player's own fullscreen nudge (ScreenOrientation) hands back the
    // unlocked state it found while open, and this re-locks after it closes.
    val orientationContext = LocalContext.current
    val orientationActivity = remember(orientationContext) {
        generateSequence(orientationContext) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()
    }
    val largeScreen = LocalConfiguration.current.smallestScreenWidthDp >= 600
    LaunchedEffect(orientationActivity, largeScreen, showNowPlaying) {
        orientationActivity?.requestedOrientation =
            if (largeScreen || showNowPlaying) {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
    }
    // Where the two ends of opening and closing the player meet: the mini
    // player's cover reports itself here, the sheet its offset, and the player
    // flies its artwork between them — see [PlayerDock].
    val playerDock = remember { PlayerDock() }
    // Who moves the player sheet when the app does rather than M3: a tap's
    // open, the pull up from the mini player, and every close — see
    // [PlayerSheetMotion].
    val playerSheetScope = rememberCoroutineScope()
    val playerSheetMotion = remember {
        PlayerSheetMotion(
            scope = playerSheetScope,
            dock = playerDock,
            shown = { showNowPlaying },
            setShown = { showNowPlaying = it },
        )
    }
    playerSheetMotion.windowInfo = LocalWindowInfo.current
    // "Reduce animation" keeps the player as it always was: M3's own slide up
    // and down, its own scrim and window animations, no pull from the mini
    // player and no artwork flying between the two. Everything below that
    // takes part in the docking asks for [activeDock] / this, never for the
    // dock or the motion directly.
    val reducePlayerMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val activeDock = playerDock.takeIf { !reducePlayerMotion }
    playerSheetMotion.flingVelocity = with(LocalDensity.current) { PLAYER_PULL_FLING_VELOCITY.toPx() }
    // How the app takes the player down, whatever for: a back press, or a page
    // opened from inside it. Set straight to false, the sheet left in one frame
    // on its window's own exit animation — the old fast drop, with a copy of the
    // artwork slipping down out of the mini player's cover after it.
    val dismissPlayer: () -> Unit = {
        when {
            // Docked, it stays where it is; only its full screen gives way.
            playerDocked -> CustomizationSettings.setTabletPlayerFullScreen(false)
            reducePlayerMotion -> showNowPlaying = false
            else -> playerSheetMotion.close()
        }
    }
    /**
     * What the in-app browser is open for, or null while it is closed —
     * signing in, or picking a channel in YouTube Music's own Accounts list.
     */
    var webSession by remember { mutableStateOf<WebSessionMode?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    // The Stats page, opened from the account menu.
    var showStats by rememberSaveable { mutableStateOf(false) }
    // Dial Wrapped, the story of a period (it replaced Replay): drawn over the
    // whole window, from Stats or Settings. See [openDialWrapped].
    var showDialWrapped by rememberSaveable { mutableStateOf(false) }
    // How far a back swipe has shrunk Dial Wrapped, 0..1.
    val wrappedBackProgress = remember { Animatable(0f) }
    // Track which sub-screen was opened from Settings so AnimatedContent keeps
    // SettingsSheet mounted underneath and back navigation restores scroll.
    // null = no sub-screen overlay; non-null = that key is rendered as overlay.
    var settingsSubScreen by rememberSaveable { mutableStateOf<String?>(null) }
    // Closing Settings closes whichever category was open in it.
    LaunchedEffect(showSettings) { if (!showSettings) MenuNav.settingsSection = null }
    // A tablet or an open foldable on its side: Settings in two panes, its
    // main page on the left and the category picked there on the right.
    val settingsTwoPane = pagesWidth >= SETTINGS_TWO_PANE_MIN_WIDTH && pagesWidth > windowHeight
    // The category open as a page of its own: none in two panes.
    val settingsPageSection = MenuNav.settingsSection.takeUnless { settingsTwoPane }
    var showAccountScrobbling by rememberSaveable { mutableStateOf(false) }
    var showSources by rememberSaveable { mutableStateOf(false) }
    var showListenTogether by rememberSaveable { mutableStateOf(false) }
    // Listen Together opened from the player's own button, not from Settings:
    // back from it brings the player back up instead of landing on Settings.
    var listenTogetherFromPlayer by rememberSaveable { mutableStateOf(false) }
    val closeListenTogether: () -> Unit = {
        showListenTogether = false
        if (settingsSubScreen == "listen_together") settingsSubScreen = null
        if (listenTogetherFromPlayer) {
            listenTogetherFromPlayer = false
            showSettings = false
            showNowPlaying = true
        }
    }
    var showEqualizer by rememberSaveable { mutableStateOf(false) }
    var showSpotifyCanvasAuth by remember { mutableStateOf(false) }

    // Hosted here rather than inside SourcesScreen so its frosted card has
    // something to blur: that screen is drawn inside the `hazeSource` subtree,
    // and a haze effect sampling the layer it is itself part of renders with no
    // background at all. Hosting it here also puts the scrim over the tab bar
    // and the mini player, like every other alert in the app.
    var editingSource by remember { mutableStateOf<SourceConfig?>(null) }
    var confirmJioSaavn by remember { mutableStateOf(false) }
    var editingPartyServer by remember { mutableStateOf(false) }
    var editingSignatureApi by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    // The far end of the relay from a widget tapped while a song plays. Cleared
    // here rather than where it was set, so the request is spent by being served
    // — see [PlayerDeepLink.handled]. Whatever was open over the pages is closed
    // so the tap lands on the player itself; docked beside the pages (a tablet),
    // the player goes full screen. The sheet is gated on there being a track, so
    // on a cold launch this arms it and it opens as the controller connects.
    val openPlayerRequested by PlayerDeepLink.pending.collectAsStateWithLifecycle()
    LaunchedEffect(openPlayerRequested) {
        if (openPlayerRequested) {
            showDialWrapped = false
            showSettings = false
            settingsSubScreen = null
            showStats = false
            showEqualizer = false
            showSources = false
            showAccountScrobbling = false
            showListenTogether = false
            showHistory = false
            if (playerDocked) {
                if (PlayerDeepLink.wantsFullScreen) CustomizationSettings.setTabletPlayerFullScreen(true)
            } else {
                showNowPlaying = true
            }
            PlayerDeepLink.handled()
        }
    }
    /**
     * Which history the History page shows: YouTube's (the Library tab's
     * button), or the dials' — the last songs or artists played in the app,
     * from a dial's history tile.
     */
    var historyMode by remember { mutableStateOf(HistoryMode.YOUTUBE) }
    LaunchedEffect(showHistory) { if (!showHistory) historyMode = HistoryMode.YOUTUBE }
    // A Library shelf's "Show all" — the shelf it was opened from, so its own
    // cards can be laid out again as a full-screen grid. See [LibraryGridPage].
    var libraryShowAll by remember { mutableStateOf<HomeShelf?>(null) }
    var detailActiveShelf by remember { mutableStateOf<HomeShelf?>(null) }
    var librarySortMenuOpen by remember { mutableStateOf(false) }
    // The library folder whose sort menu is up, if one is.
    var folderSortMenuFor by remember { mutableStateOf<String?>(null) }
    // What the detected duplicates page is searched for, from the field in the bar.
    var duplicatesQuery by remember { mutableStateOf("") }
    // Settings' search, held here because its one field is drawn by the bar,
    // over the page, from under the title up to beside the back button.
    var settingsQuery by remember { mutableStateOf("") }
    val settingsSearchDock = remember { com.sudhanshu.musicpaglu.ui.screens.SettingsSearchDockState() }
    var showLyricsSources by remember { mutableStateOf(false) }
    var showAppLanguage by remember { mutableStateOf(false) }
    var showGlassOptions by remember { mutableStateOf(false) }
    var showFontCustomizer by rememberSaveable { mutableStateOf(false) }
    var showTranslationLanguage by remember { mutableStateOf(false) }
    var showAccountSelector by remember { mutableStateOf(false) }
    var showListenBrainzLogin by remember { mutableStateOf(false) }
    var showLastfmLogin by remember { mutableStateOf(false) }
    var showWebDavEditor by remember { mutableStateOf(false) }
    var showSmbEditor by remember { mutableStateOf(false) }
    /**
     * Whether the download manager is open.
     *
     * Not [rememberSaveable]: the list behind it does not survive the process
     * either (see [com.sudhanshu.musicpaglu.download.DownloadSession]), and a sheet
     * restored over an empty one would be a manager with nothing to manage.
     */
    var showDownloadManager by remember { mutableStateOf(false) }
    // Discord Rich Presence: its own page under Account & integrations, its own
    // full-screen sign-in, and one slot for whichever of its alerts is open.
    // The alerts live out here rather than on the page because their scrim has
    // to cover the tab bar and mini player, which are drawn after it.
    var showDiscord by remember { mutableStateOf(false) }
    var showSpotify by remember { mutableStateOf(false) }
    var showDiscordLogin by remember { mutableStateOf(false) }
    var showSpotifyLogin by remember { mutableStateOf(false) }
    var discordDialog by remember { mutableStateOf<DiscordDialog?>(null) }
    var songActions by remember { mutableStateOf<Song?>(null) }
    // A device file being linked to its YouTube Music track by hand — see LocalLinks.
    var linkingFile by remember { mutableStateOf<Song?>(null) }
    val localLinks by LocalLinks.links.collectAsStateWithLifecycle()
    var showLyricsOffset by remember { mutableStateOf(false) }
    /**
     * Whether the track menu that is up was opened from the player.
     *
     * Its copy of the menu carries rows nothing else offers — a sleep timer,
     * the track log, share — and until now "opened from the player" and "the
     * player is on screen" were the same sentence, because the player was a
     * sheet and nothing else could be up behind it. On a tablet the player is
     * never *the* thing on screen: it is always beside whatever is, so the
     * question has to be answered by whoever opened the menu.
     */
    var menuFromPlayer by remember { mutableStateOf(false) }
    /** Whether the track menu was opened from the History screen. */
    var menuFromHistory by remember { mutableStateOf(false) }
    /**
     * The row or card that was held to open the track menu, or null when it
     * was opened any other way. Non-null lifts that item into
     * [HeldContextMenu]; null hangs the menu off [MenuNav.songMenuAnchor] instead —
     * which is what the ⋮ on the very same row opens.
     */
    var songMenuOrigin by remember { mutableStateOf<HeldItem?>(null) }
    /** Holding a row anywhere but the player — the menu without the player's rows. */
    val openSongMenu: (Song) -> Unit = { song ->
        menuFromPlayer = false
        songMenuOrigin = LongPressOrigin.consume()
        MenuNav.songMenuAnchor = MenuAnchor.consume()
        songActions = song
    }
    // Whether the player's album/artist lookup (below, for the current track)
    // is still in flight — read by the long-press sheet so it can show a
    // loading row instead of the two just being absent while it waits.
    var linksLoading by remember { mutableStateOf(false) }
    // Which tracks the playlist picker is adding — one from a track's menu,
    // several from a multi-selection — or null when it's closed.
    // Separate from [songActions] so the menu can close behind it — the picker
    // is the next step, not a second sheet stacked on the first.
    var playlistTarget by remember { mutableStateOf<List<Song>?>(null) }
    /** The track menu opens on its playlist page (the player's Save button), not on its rows. */
    var songMenuOnPlaylist by remember { mutableStateOf(false) }
    // The picker opened from the Library tab, where there is no track and
    // creating the playlist is the whole errand.
    var creatingPlaylist by remember { mutableStateOf(false) }
    // The same two, over the device's own playlists — for a track that is a
    // file on it, and for "New playlist" on Local Music's Playlists tab.
    var offlinePlaylistTarget by remember { mutableStateOf<List<Song>?>(null) }
    var creatingOfflinePlaylist by remember { mutableStateOf(false) }
    var showSpotifyImportDialog by remember { mutableStateOf(false) }
    // Which album or playlist the collection menu is open on, or null when it
    // is shut. One slot for every surface that can open it — the shelves on
    // three tabs, the search rows, the artist page's carousels, the release
    // page's own overflow — because only one of them can be held at a time.
    var browseActions by remember { mutableStateOf<BrowseTarget?>(null) }
    /** The card held to open [browseActions] — see [songMenuOrigin]. */
    var browseMenuOrigin by remember { mutableStateOf<HeldItem?>(null) }
    /** The album whose cover is being chosen, or null when that sheet is shut. */
    var albumArtPick by remember { mutableStateOf<BrowseTarget?>(null) }
    /** One song whose art is being chosen, with the album it picks from. */
    var songArtPick by remember { mutableStateOf<Pair<Song, BrowseTarget>?>(null) }
    /**
     * The dial tile the open menu was held on, or null when the menu came from
     * anywhere else — what gives the menu its "Remove from dial" row.
     */
    var dialMenuItem by remember { mutableStateOf<ShelfItem?>(null) }
    /** Rename asked for from the popup, which hands it on to the sheet's form. */
    var browseRenameInSheet by remember { mutableStateOf(false) }
    /** The playlist being rearranged, or null when the reorder sheet is shut. */
    var reorderTarget by remember { mutableStateOf<UserPlaylist?>(null) }
    /** Its entries as YouTube has them now — fetched fresh when the sheet opens. */
    var reorderEntries by remember { mutableStateOf<UiState<List<Song>>>(UiState.Loading) }
    var reorderSaving by remember { mutableStateOf(false) }
    /** Holding an album or playlist: the popup when it was a hold, else the sheet. */
    val openBrowseMenu: (BrowseTarget) -> Unit = { target ->
        browseMenuOrigin = LongPressOrigin.consume()
        MenuNav.browseMenuAnchor = MenuAnchor.consume()
        browseRenameInSheet = false
        browseActions = target
    }
    val autoplay by AppSettings.autoplay.collectAsStateWithLifecycle()
    val partyState by ListenTogether.state.collectAsStateWithLifecycle()
    // The same answer the playback service acts on, rather than a second one
    // derived here — see [autoplayEnabledFor]. Drawing the local preference in
    // a party made the toggle lie in both directions: a listener whose own
    // switch was on sat under "AutoPlay on" in a party that had it off, got no
    // suggestions, and pressing the button appeared to do nothing, because it
    // turned the party's setting on while the label already said so.
    val autoplayEnabled = autoplayEnabledFor(partyState, autoplay)
    val partyServerStatus by ListenTogether.serverConnectionState.collectAsStateWithLifecycle()
    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()
    // Set each time the search tab is tapped, which SearchScreen uses as a
    // signal to focus the input field.
    var searchFocusRequested by remember { mutableStateOf(false) }
    val searchFieldFocus = remember { FocusRequester() }
    // Invalidates an in-flight radio lookup when a later play request wins.
    var playRequestGeneration by remember { mutableIntStateOf(0) }
    // Starting radio from the item already playing must not replace that media
    // item just to add UI metadata. This temporary label covers that seed; all
    // following radio items carry radioName in their MediaItem extras.
    var activeRadioSeed by remember { mutableStateOf<Pair<String, String>?>(null) }

    // The modal player owns light status glyphs and its own contrast scrim.
    // Every other surface follows the theme; Replay's page and stories remain
    // dark artwork either way.
    // Over an artist, album or playlist banner the status glyphs follow the
    // banner instead: white on a dark photograph even in the light theme.
    val barsFollowTheme = !showNowPlaying && !showDialWrapped
    // The page's own status glyphs, player or no player over it: the player
    // takes them for the trip down to the mini player — see [PageStatusBarIcons].
    val pageStatusDark = !showDialWrapped &&
        !(com.sudhanshu.musicpaglu.ui.components.TopChromeTone.overDark ?: darkTheme)
    androidx.compose.runtime.SideEffect {
        com.sudhanshu.musicpaglu.ui.theme.PageStatusBarIcons.dark = pageStatusDark
    }
    SystemBarIcons(
        dark = !darkTheme && barsFollowTheme,
        statusDark = !showNowPlaying && pageStatusDark,
    )

    val speedDialPins by CustomizationSettings.speedDialPins.collectAsStateWithLifecycle()
    val speedDialPinnedIds = remember(speedDialPins) { speedDialPins.mapNotNullTo(HashSet()) { it.speedDialId } }
    // Tiles taken off the dials by hand, kept off until pinned again.
    val hiddenFromDial by CustomizationSettings.hiddenFromDial.collectAsStateWithLifecycle()
    val dialHiddenLabels by CustomizationSettings.dialHiddenLabels.collectAsStateWithLifecycle()
    val dialLabels by CustomizationSettings.dialLabels.collectAsStateWithLifecycle()
    val dialPinIcon by CustomizationSettings.dialPinIcon.collectAsStateWithLifecycle()
    val speedDialRows by CustomizationSettings.speedDialRows.collectAsStateWithLifecycle()
    // Home's "…" menu, of the dial's settings, and whether it is up.
    var dialMenuOpen by remember { mutableStateOf(false) }
    // Which library the Library tab reads from — picked from the "…" menu in
    // its top bar and remembered — and whether that menu is up.
    val librarySource by CustomizationSettings.librarySource.collectAsStateWithLifecycle()
    var libraryMenuOpen by remember { mutableStateOf(false) }
    // The Library page's grid and rows, dealt once for the picked library and
    // kept as they are until a pull asks for a new hand — see the deal below.
    var libraryFeed by remember { mutableStateOf<LibraryFeed?>(null) }
    var libraryDeals by remember { mutableIntStateOf(0) }
    var libraryRedealing by remember { mutableStateOf(false) }
    // A library folder's Songs / Artists / Albums tab and its search, by page
    // id: held here because the Library menu opens a folder on any of its tabs
    // and the search field is drawn in the top bar, not on the page.
    val folderTabs = remember { mutableStateMapOf<String, Int>() }
    val folderQueries = remember { mutableStateMapOf<String, String>() }
    // The feed as Home draws it — see [rememberHomeFeed].
    val homeFeed = rememberHomeFeed(viewModel, speedDialPins, hiddenFromDial)
    val holdSavedDial = homeFeed.holdSavedDial
    val arrangedHomeState = homeFeed.state
    val artistDialPinnedIds = homeFeed.artistDialPinnedIds
    val speedDialsOn = homeFeed.speedDials
    val homeLoadingMore by viewModel.homeLoadingMore.collectAsStateWithLifecycle()
    val homeRecentlyPlayedLoading by viewModel.homeRecentlyPlayedLoading.collectAsStateWithLifecycle()
    val topPicks by viewModel.topPicks.collectAsStateWithLifecycle()
    val topPicksLoading by viewModel.topPicksLoading.collectAsStateWithLifecycle()
    val hiddenHomeSections by CustomizationSettings.hiddenHomeSections.collectAsStateWithLifecycle()
    // The category chips hidden while one is picked: back to the whole of Home,
    // or there would be no way back to it.
    LaunchedEffect(hiddenHomeSections, homeFeed.filtered) {
        if (com.sudhanshu.musicpaglu.data.settings.HomeSection.CATEGORIES in hiddenHomeSections && homeFeed.filtered) {
            HomeCategory.clear()
        }
    }
    // The Top Picks artwork loops forever; nobody sees it with the app in the
    // background or Now Playing pulled up over Home. Still with Reduce
    // animation on.
    val appForeground = com.sudhanshu.musicpaglu.ui.rememberIsForeground()
    val reduceAnimationHome by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val artworkMotion = appForeground && !showNowPlaying && !reduceAnimationHome
    // Top Picks turns over each hour; coming back to the app after a
    // turn-over is an open too.
    LaunchedEffect(appForeground) {
        if (appForeground) viewModel.refreshTopPicksIfStale()
    }

    // The top bar's icon is the quiet, always-there nudge; this is the
    // once-per-launch popup version of the same news. `updateDialogShown`
    // rides out configuration changes on rememberSaveable so a rotation
    // doesn't bring it back — only a fresh launch does.
    var updateDialogShown by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    val updateAvailable by viewModel.updateAvailable.collectAsStateWithLifecycle()

    /**
     * The single gate both surfaces read, so the icon can't announce the update
     * a beat before the popup does — they're one piece of news, and staggering
     * them made the top bar look like it had caught something the app hadn't.
     */
    val updateNotice = updateAvailable

    LaunchedEffect(updateNotice) {
        // Not by itself for a version the listener skipped (Settings' check still shows it).
        if (updateNotice != null && !updateDialogShown &&
            com.sudhanshu.musicpaglu.data.AppUpdateChecker.noticeWanted(updateNotice.version, CustomizationSettings.skippedUpdate.value)
        ) {
            updateDialogShown = true
            showUpdateDialog = true
        }
    }
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val exploreState by viewModel.explore.collectAsStateWithLifecycle()
    val selectedMoodGenre by viewModel.selectedMoodGenre.collectAsStateWithLifecycle()
    val moodGenreShelves by viewModel.moodGenreShelves.collectAsStateWithLifecycle()
    val libraryState by viewModel.library.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val searchSource by viewModel.searchSource.collectAsStateWithLifecycle()
    val libraryResults by viewModel.libraryResults.collectAsStateWithLifecycle()
    val addonResults by viewModel.addonResults.collectAsStateWithLifecycle()
    val spotifyResults by viewModel.spotifyResults.collectAsStateWithLifecycle()
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    val incomingJamInvite by JamInviteLink.pending.collectAsStateWithLifecycle()
    var activeJamInviteCode by rememberSaveable { mutableStateOf<String?>(null) }
    var activeJamInviteServer by rememberSaveable { mutableStateOf<String?>(null) }

    // An invite is navigation and an action: reveal the Jam settings page now,
    // then let that page join once an account is available. Keeping the code
    // here lets a sign-in round trip return to the invite it started from.
    LaunchedEffect(incomingJamInvite) {
        val invite = incomingJamInvite ?: return@LaunchedEffect
        activeJamInviteCode = invite.code
        activeJamInviteServer = invite.serverUrl
        dismissPlayer()
        showDialWrapped = false
        showAccountScrobbling = false
        showSources = false
        showEqualizer = false
        showHistory = false
        showDiscord = false
        showSpotify = false
        libraryShowAll = null
        viewModel.clearDetail()
        webSession = null
        showSettings = true
        showListenTogether = true
        listenTogetherFromPlayer = false
        JamInviteLink.handled()
    }
    // The logging notification's tap: Settings, on the page with the logging switch.
    val openLoggingRequested by com.sudhanshu.musicpaglu.data.LoggingNotification.openRequested.collectAsStateWithLifecycle()
    LaunchedEffect(openLoggingRequested) {
        if (!openLoggingRequested) return@LaunchedEffect
        dismissPlayer()
        viewModel.clearDetail()
        showSettings = true
        MenuNav.settingsSection = com.sudhanshu.musicpaglu.ui.screens.SettingsCategory.ADVANCED
        com.sudhanshu.musicpaglu.data.LoggingNotification.handled()
    }
    LaunchedEffect(signedIn, activeJamInviteCode) {
        if (signedIn && activeJamInviteCode != null) {
            showSettings = true
            showListenTogether = true
            listenTogetherFromPlayer = false
        }
    }
    // Hide user info swaps in placeholders here, where the UI reads them, so
    // every screen below draws the masked identity and the view model keeps
    // the real one.
    val hideUserInfo by AppSettings.hideUserInfo.collectAsStateWithLifecycle()
    val realAccount by viewModel.account.collectAsStateWithLifecycle()
    val account = if (hideUserInfo) realAccount?.masked() else realAccount
    val realChannelName by viewModel.selectedChannelName.collectAsStateWithLifecycle()
    val selectedChannelName = if (hideUserInfo) realChannelName?.let { HIDDEN_USER_NAME } else realChannelName
    val realGoogleAccounts by viewModel.googleAccounts.collectAsStateWithLifecycle()
    val googleAccounts = if (hideUserInfo) realGoogleAccounts.masked() else realGoogleAccounts
    // The same names on playlists, as their owner: see [OwnerMask].
    val ownNames = if (!hideUserInfo) {
        emptyList()
    } else {
        listOfNotNull(realAccount?.name, realChannelName) +
            realGoogleAccounts.flatMap { session ->
                listOf(session.name) + session.profiles.flatMap { listOf(it.name, it.handle) }
            }
    }
    androidx.compose.runtime.SideEffect {
        com.sudhanshu.musicpaglu.ui.components.OwnerMask.set(ownNames, com.sudhanshu.musicpaglu.ui.components.HIDDEN_USER_NAME)
    }
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()
    val historyState by viewModel.history.collectAsStateWithLifecycle()
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val lyricsSource by viewModel.lyricsSource.collectAsStateWithLifecycle()
    val lyricsChecked by viewModel.lyricsChecked.collectAsStateWithLifecycle()
    val lyricsProviderStates by viewModel.lyricsProviderStates.collectAsStateWithLifecycle()
    val lyricsWordSyncedProviders by viewModel.lyricsWordSyncedProviders.collectAsStateWithLifecycle()
    val lyricsInstrumental by viewModel.lyricsInstrumental.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val searchLoadingMore by viewModel.searchLoadingMore.collectAsStateWithLifecycle()
    val searchScrollReset by viewModel.searchScrollReset.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val releaseLibrary by viewModel.releaseLibrary.collectAsStateWithLifecycle()
    val deviceArtists by viewModel.deviceArtists.collectAsStateWithLifecycle()
    val detail = detailStack.lastOrNull()
    // A page opened from the player (Go to artist, Go to album, a long press on
    // the title or the artist) goes back to the player: the mini player expands.
    // [playerReturnDepth] is how many pages were open under the player, so only
    // the one it opened counts, not whatever the player was over.
    var playerReturnPending by remember { mutableStateOf(false) }
    var playerReturnDepth by remember { mutableIntStateOf(0) }
    var playerReturnSawPage by remember { mutableStateOf(false) }
    val leavePlayerForPage: () -> Unit = {
        if (showNowPlaying) {
            playerReturnPending = true
            playerReturnDepth = detailStack.size
            playerReturnSawPage = false
        }
        dismissPlayer()
    }
    // Closes the top page, and brings the player back where it is the page the player opened.
    val closeDetailPage: () -> Unit = {
        val reopen = playerReturnPending && detailStack.size == playerReturnDepth + 1
        viewModel.closeDetail()
        if (reopen) {
            playerReturnPending = false
            playerReturnSawPage = false
            if (reducePlayerMotion) showNowPlaying = true else playerSheetMotion.open()
        }
    }
    // Forgotten when that page goes some other way (a tab tapped, say), or never came.
    LaunchedEffect(detailStack.size, playerReturnPending) {
        if (!playerReturnPending) return@LaunchedEffect
        if (detailStack.size > playerReturnDepth) {
            playerReturnSawPage = true
        } else if (playerReturnSawPage) {
            playerReturnPending = false
            playerReturnSawPage = false
        }
    }
    LaunchedEffect(playerReturnPending) {
        if (playerReturnPending) {
            kotlinx.coroutines.delay(4_000)
            if (!playerReturnSawPage) playerReturnPending = false
        }
    }
    // An album or artist page opened from the player or a song's menu over
    // History, Settings and the like opens in front of them, and back from it
    // is back to them: see [OverlayReturn].
    val overlayReturn = remember { com.sudhanshu.musicpaglu.ui.OverlayReturn() }
    val stepOutOfOverlays: () -> Unit = {
        val history = showHistory
        val mode = historyMode
        val settings = showSettings
        val sub = settingsSubScreen
        val section = MenuNav.settingsSection
        val account = showAccountScrobbling
        val sources = showSources
        val together = showListenTogether
        val equalizer = showEqualizer
        val stats = showStats
        val discord = showDiscord
        if (history || settings || sub != null || account || sources || together || equalizer || stats || discord) {
            overlayReturn.hold(detailStack.size) {
                historyMode = mode
                showHistory = history
                showSettings = settings
                settingsSubScreen = sub
                MenuNav.settingsSection = section
                showAccountScrobbling = account
                showSources = sources
                showListenTogether = together
                showEqualizer = equalizer
                showStats = stats
                showDiscord = discord
            }
            showHistory = false
            showSettings = false
            settingsSubScreen = null
            MenuNav.settingsSection = null
            showAccountScrobbling = false
            showSources = false
            showListenTogether = false
            showEqualizer = false
            showStats = false
            showDiscord = false
        }
    }
    LaunchedEffect(detailStack.size) { overlayReturn.onDepth(detailStack.size) }
    LaunchedEffect(overlayReturn.holds) {
        if (overlayReturn.holding) {
            kotlinx.coroutines.delay(com.sudhanshu.musicpaglu.ui.OverlayReturn.NO_PAGE_MILLIS)
            overlayReturn.noPageCame()
        }
    }
    // Not keyed on the browse id and not remembered here: each page's choice
    // lives in AppSettings keyed by that page — Spotify-style, one playlist's
    // order never imposes itself on another, and every page keeps its own
    // across visits.
    val detailSongSorts by AppSettings.detailSongSorts.collectAsStateWithLifecycle()
    val songSort = detail?.browseId?.let { detailSongSorts[it] } ?: SongSort.DEFAULT
    var songSortMenuOpen by remember { mutableStateOf(false) }
    var artistMenuOpen by remember { mutableStateOf(false) }
    val likeStatuses by viewModel.likeStatuses.collectAsStateWithLifecycle()
    // A device file's heart is the device's Liked playlist, not a YouTube
    // rating: the file has no identity there to rate. One rule for every
    // surface that draws a heart — the player and the track menu alike.
    val offlineLiked by OfflinePlaylists.liked.collectAsStateWithLifecycle()
    val offlinePlaylists by OfflinePlaylists.playlists.collectAsStateWithLifecycle()
    // A file matched to its song on YouTube Music is rated there, as that
    // song: its heart is the account's, like any other song's.
    val twinOf: (Song) -> Song? = { song ->
        LocalLinks.linkKeyOf(song)?.let { localLinks[it] }?.let { LocalLinks.twinOf(song) }
    }
    // A download is a file with its song's own YouTube Music id: rated there,
    // as that song, like a file matched to its song. Its heart showed empty
    // for a song in Liked Music, read off the device's Liked playlist.
    val downloadIds by com.sudhanshu.musicpaglu.download.Downloads.saved.collectAsStateWithLifecycle()
    // So is a YouTube Music song that plays from a file on the device (a
    // lossless copy found for it): it keeps its own id, and is rated there.
    val isDownloadOf: (Song) -> Boolean = { song ->
        song.localUri != null && (song.videoId in downloadIds || song.hasYouTubeId())
    }
    val likeStatusOf: (Song) -> LikeStatus = { song ->
        val key = song.localUri ?: "online:${song.videoId}"
        val twin = twinOf(song).takeIf { signedIn }
        when {
            key in offlineLiked -> LikeStatus.LIKE
            twin != null -> likeStatuses[twin.videoId] ?: LikeStatus.INDIFFERENT
            signedIn && isDownloadOf(song) -> likeStatuses[song.videoId] ?: LikeStatus.INDIFFERENT
            else -> likeStatuses[song.videoId] ?: LikeStatus.INDIFFERENT
        }
    }
    val toggleLikeOf: (Song) -> Unit = { song ->
        // Always save/remove in local Library Liked Songs so likes work both signed-in and signed-out.
        OfflinePlaylists.toggleLike(song)
        val twin = twinOf(song).takeIf { signedIn }
        when {
            twin != null -> viewModel.toggleLike(twin.videoId, twin)
            signedIn && isDownloadOf(song) -> viewModel.toggleLike(song.videoId, song)
            signedIn && song.localUri == null -> viewModel.toggleLike(song.videoId, song)
        }
    }
    // Which tracks are being held on YouTube's own upload, so the player's menu
    // offers the way back out of a revert rather than the revert again.
    val pinnedToOriginal by OriginalVersion.pinned.collectAsStateWithLifecycle()
    val qualityUpgradesInFlight by NerdStats.racingLossless.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistsLoading by viewModel.playlistsLoading.collectAsStateWithLifecycle()

    // Settings has no tab of its own — it sits on top of whatever tab was
    // selected. A pushed album/artist page (from the player, search, etc.)
    // should surface above it rather than being hidden behind it.
    LaunchedEffect(detail) { if (detail != null) showSettings = false }
    LaunchedEffect(detail?.browseId) { detailActiveShelf = null }
    LaunchedEffect(showSettings) {
        if (!showSettings) {
            showAccountScrobbling = false
            showSpotify = false
        }
    }

    // The Downloads page is a snapshot of the folder, taken when it was opened.
    // Saving a track or deleting one while it is on screen changes what belongs
    // on it — and now that the page groups by artist and album, a stale list is
    // stale counts and a missing row in three places rather than one. So it is
    // taken again whenever the record of what's on disk changes.
    val savedDownloads by Downloads.saved.collectAsStateWithLifecycle()
    val activeDownloads by Downloads.active.collectAsStateWithLifecycle()
    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()
    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()
    val webdavUrl by AppSettings.webdavUrl.collectAsStateWithLifecycle()
    val smbHost by AppSettings.smbHost.collectAsStateWithLifecycle()
    val librarySort by AppSettings.librarySort.collectAsStateWithLifecycle()
    // The releases those files were asked for as — read here rather than in the
    // page so the Downloads folder recomposes when one is added, the same way it
    // does when a file is.
    val savedCollections by Downloads.collections.collectAsStateWithLifecycle()
    // The playlists and albums among them, for the Library page's On Device
    // shelf. Read off both records: the collection record is what says a
    // release was downloaded whole, and what is on disk is what says it still
    // has anything left to open.
    val downloadedReleases = remember(savedCollections, savedDownloads) {
        Downloads.savedReleases()
    }
    // Playlists imported without (or instead of) a YouTube Music account live
    // in the app's own store, and sit on the same shelf as the downloaded ones.
    val localPlaylists by com.sudhanshu.musicpaglu.data.spotify.LocalPlaylistStore.playlists.collectAsStateWithLifecycle()
    val customCovers by com.sudhanshu.musicpaglu.data.CustomCovers.covers.collectAsStateWithLifecycle()
    val albumArtChoices by com.sudhanshu.musicpaglu.data.AlbumArtChoices.choices.collectAsStateWithLifecycle()
    val albumSongArt by com.sudhanshu.musicpaglu.data.AlbumArtChoices.songArt.collectAsStateWithLifecycle()
    val localPlaylistItems = localPlaylists.map { playlist ->
        ShelfItem(
            title = playlist.title,
            subtitle = stringResource(R.string.local_playlist_subtitle, playlist.songs.size),
            thumbnailUrl = playlist.songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl,
            videoId = null,
            browseId = playlist.browseId,
        )
    }
    // What a browse id is recorded under in Downloads.collections, when it names
    // a release downloaded whole — see BrowseTarget.downloadId. A downloaded
    // playlist's own page and its card both carry the id under the
    // `local:playlist:` prefix; a release still reachable by its real id (an
    // album's own page, a search hit) is looked up directly under that instead.
    val downloadIdFor: (String?) -> String? = { id ->
        id?.let { Downloads.recordIdOf(it) ?: it }?.takeIf { it in savedCollections }
    }
    LaunchedEffect(savedDownloads, savedCollections, detail?.browseId) {
        val openPage = detail ?: return@LaunchedEffect
        val open = openPage.browseId
        // A downloaded playlist's page is a snapshot of the same folder and goes
        // stale for the same reasons — and it is the one page a delete can empty
        // out entirely, which is worth saying rather than leaving rows behind
        // that play nothing.
        if (openPage.songs !is UiState.Loading &&
            (open == "local:downloads" || open == CACHE_FOLDER_BROWSE_ID || open == LOCAL_LIBRARY_BROWSE_ID ||
                open == ALL_LIBRARY_BROWSE_ID || Downloads.recordIdOf(open) != null ||
                com.sudhanshu.musicpaglu.data.spotify.LocalPlaylistStore.getPlaylist(open) != null)
        ) {
            viewModel.reloadLocalDetail(open)
        }
    }
    // An offline playlist's page is the store's, and follows it: a track
    // removed from its menu, or a like from the player, leaves no stale row.
    LaunchedEffect(detail?.browseId, offlinePlaylists) {
        val openPage = detail ?: return@LaunchedEffect
        if (openPage.songs !is UiState.Loading && OfflinePlaylists.isOfflinePlaylist(openPage.browseId)) {
            viewModel.reloadLocalDetail(openPage.browseId)
        }
    }
    LaunchedEffect(localMusicFolderUri, filterNonMusicAudio) {
        val open = detail?.browseId
        if (open != null && (open == "local:all" || open == LOCAL_LIBRARY_BROWSE_ID || open == ALL_LIBRARY_BROWSE_ID)) {
            viewModel.reloadLocalDetail(open)
        }
    }
    LaunchedEffect(webdavUrl) {
        if (detail?.browseId == com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.BROWSE_ID) {
            viewModel.reloadLocalDetail(com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.BROWSE_ID)
        }
    }
    LaunchedEffect(smbHost) {
        if (detail?.browseId == com.sudhanshu.musicpaglu.data.smb.SmbConfig.BROWSE_ID) {
            viewModel.reloadLocalDetail(com.sudhanshu.musicpaglu.data.smb.SmbConfig.BROWSE_ID)
        }
    }
    val controller = rememberMediaController()
    val player = rememberPlayerState(controller)
    // A music video's picture follows this controller's clock — see [MusicVideoEngine].
    DisposableEffect(controller) {
        MusicVideoEngine.attach(controller)
        onDispose { MusicVideoEngine.attach(null) }
    }
    // A resume in a party is performed on the instant the server schedules, not
    // when it was pressed, and nothing about the player moves in between — so
    // the transport spends that round trip drawn as though the tap never landed.
    // Folded into the buffering flag every play button already answers to, since
    // to a listener the two are the same fact: it is coming, wait.
    val awaitingPartyStart by ListenTogether.awaitingStart.collectAsStateWithLifecycle()
    val playPauseBusy = player.isLoading || awaitingPartyStart
    // Listening in a party whose host has taken the controls. Read once here
    // and handed to every surface, so the player, the mini player and the glass
    // bar can never disagree about whether this device may drive the music.
    val controlsLocked = partyState.controlsLocked
    val aiMixActive by AiMix.active.collectAsStateWithLifecycle()
    // The app's one toast: see [com.sudhanshu.musicpaglu.ui.components.DialToasts].
    val showQueueNotice: (ToastGlyph, String) -> Unit = { glyph, message ->
        com.sudhanshu.musicpaglu.ui.components.DialToasts.show(message, glyph)
    }
    // Why a control did nothing, on the same strip above the mini player that
    // already answers "added to queue". Reached from every surface that had a
    // control taken away — see [ListenTogether.State.controlsLocked].
    val hostOnlyMessage = stringResource(R.string.listen_together_host_only_notice)
    val showHostOnlyNotice: () -> Unit = { showQueueNotice(ToastGlyph.LOCK, hostOnlyMessage) }

    /**
     * Whether the host has taken the music, and say so if they have.
     *
     * Every way the app starts or reorders playback funnels through one of the
     * lambdas below, and each asks this first. Checked here rather than left to
     * the player: the service refuses these actions anyway, but by then the tap
     * has already been half-applied — a queue swapped with nothing to play it,
     * or a resume of whatever the party was on — which is what a listener saw
     * as the music flickering on and off.
     */
    val refusedByHost: () -> Boolean = {
        val locked = ListenTogether.state.value.controlsLocked
        if (locked) showHostOnlyNotice()
        locked
    }

    /**
     * The one play/pause every surface presses.
     *
     * In a locked party this still works — it stops and starts *this* device
     * without touching the party, which is the whole of what a listener is
     * left with. The exception is a party that is itself paused: there is
     * nothing to join and nothing to hold out of, so the tap says why instead
     * of starting a second of audio that [PartySync] then has to stop.
     */
    // Dial Wrapped plays its own soundtrack: the player is paused while it is
    // up and picks up again after, if it was playing.
    val resumeAfterWrapped = remember { booleanArrayOf(false) }
    val openDialWrapped: () -> Unit = {
        resumeAfterWrapped[0] = controller?.isPlaying == true
        if (resumeAfterWrapped[0]) controller?.pause()
        showDialWrapped = true
    }
    val closeDialWrapped: () -> Unit = {
        showDialWrapped = false
        if (resumeAfterWrapped[0]) {
            resumeAfterWrapped[0] = false
            controller?.play()
        }
    }
    val togglePlayPause: () -> Unit = {
        controller?.let { c ->
            val party = ListenTogether.state.value
            if (party.controlsLocked && !party.playback.isPlaying && !c.isPlaying) {
                showHostOnlyNotice()
            } else if (c.isPlaying) {
                c.pause()
            } else {
                c.play()
            }
        }
    }
    val shuffleEnabled by QueueShuffle.enabled.collectAsStateWithLifecycle()
    // For the version switch's "there is no other version" notice.
    val versionContext = LocalContext.current
    // Tracks whose other cut a switch looked for and didn't find: their menu
    // row reads "not found" from then on instead of offering it again.
    val missingVersions = remember { mutableStateListOf<String>() }
    // Music videos with no song version, playing as audio only — see [AudioOnlyVideos].
    val audioOnlyVideos by AudioOnlyVideos.ids.collectAsStateWithLifecycle()
    // A conversion is deliberately scoped to the current listening session.
    // Keeping the complete original row here lets Revert restore the exact
    // video upload, including its title and playlist identity, rather than
    // trying to reconstruct it from the catalogue match.
    var convertedFromVideo by remember { mutableStateOf<Song?>(null) }
    var convertedAudioId by remember { mutableStateOf<String?>(null) }
    var switchingAudioVersion by remember { mutableStateOf(false) }
    // Revert is an explicit choice for this occurrence of the track. Without
    // remembering it, the automatic preference would see the restored video
    // as a fresh item and immediately convert it again.
    var keepVideoId by remember { mutableStateOf<String?>(null) }
    // Track conversion from audio to video (inverse of above)
    var convertedFromAudio by remember { mutableStateOf<Song?>(null) }
    var convertedVideoId by remember { mutableStateOf<String?>(null) }
    // Optimistically updated track for instant UI updates when switching versions
    var optimisticVersionSong by remember { mutableStateOf<Song?>(null) }

    // Lyrics follow whatever is playing; duration lands a beat after the track.
    // Keyed on the lyric settings too, so turning a source on or off or
    // reordering them applies to the track already playing rather than only
    // the next one.
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val lyricsSourceOrder by AppSettings.lyricsSourceOrder.collectAsStateWithLifecycle()
    val preferWordSyncedLyrics by AppSettings.prioritizeSyllableSync.collectAsStateWithLifecycle()
    val ignoreShortLyrics by AppSettings.ignoreShortLyrics.collectAsStateWithLifecycle()
    // The lookup for a track nobody has opened waits a little: see
    // [MainViewModel.setLyricsOnScreen].
    val lyricsOnScreen = showNowPlaying || playerDocked
    LaunchedEffect(lyricsOnScreen) { viewModel.setLyricsOnScreen(lyricsOnScreen) }
    LaunchedEffect(
        player.song?.videoId,
        player.durationMs,
        lyricsSources,
        lyricsSourceOrder,
        preferWordSyncedLyrics,
        ignoreShortLyrics,
    ) {
        player.song?.let {
            viewModel.loadLyrics(
                it.videoId,
                it.title,
                it.artist,
                // The player's own length, and the catalogue's where it has
                // none yet. Paused, ExoPlayer never finishes preparing the
                // track it was skipped to, so it reports no duration at all —
                // and a lookup that waits for one waits for ever, which left
                // the lyrics of a paused track loading until it was played.
                player.durationMs.takeIf { ms -> ms > 0L } ?: it.durationMillis(),
                it.albumName,
                it.localUri,
                episode = it.isEpisode,
            )
        }
    }

    val homeListState = rememberHomeListState()
    val exploreListState = rememberLazyListState()
    val moodGenreListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val spotifyListState = rememberLazyListState()
    val libraryShowAllGridState = rememberLazyGridState()
    val searchListState = rememberLazyListState()
    val playlistsGridState = rememberLazyGridState()
    val playlistsSpotifyGridState = rememberLazyGridState()
    val playlistsListState = rememberLazyListState()
    val currentListState = when (selectedTab) {
        TAB_HOME -> homeListState
        TAB_EXPLORE -> if (selectedMoodGenre == null) exploreListState else moodGenreListState
        TAB_LIBRARY -> libraryListState
        TAB_PLAYLISTS -> playlistsListState
        TAB_PODCASTS -> PodcastsTab.listState
        else -> searchListState
    }

    // Pull-to-refresh: the drag lives with the feed, but the indicator is the
    // line under the top bar, so the state has to be visible to both.
    val homePull = rememberPullToRefreshState()
    val explorePull = rememberPullToRefreshState()
    val libraryPull = rememberPullToRefreshState()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    // An album, playlist or artist page refreshes too. Each page keeps its
    // own drag; the one on top reports it here for the bar's puck.
    var detailPull by remember { mutableStateOf<androidx.compose.material3.pulltorefresh.PullToRefreshState?>(null) }
    val detailRefreshing by viewModel.detailRefreshing.collectAsStateWithLifecycle()
    val currentFeed = when {
        showSettings || showAccountScrobbling || detail != null -> null
        selectedTab == TAB_HOME -> MainViewModel.Feed.HOME
        selectedTab == TAB_EXPLORE -> MainViewModel.Feed.EXPLORE
        selectedTab == TAB_LIBRARY -> MainViewModel.Feed.LIBRARY
        selectedTab == TAB_PLAYLISTS -> MainViewModel.Feed.LIBRARY
        else -> null
    }
    // The lead shelf is listening history, so opening Home after playing
    // something is exactly when it needs re-fetching.

    LaunchedEffect(currentFeed) {
        if (currentFeed == MainViewModel.Feed.HOME) viewModel.onHomeShown()
        // Likewise for Library: a playlist created or a song liked since it
        // was last fetched is a change to exactly this page.
        if (currentFeed == MainViewModel.Feed.LIBRARY) viewModel.onLibraryShown()
        // Explore's categories come in behind Home at launch; the pages they
        // open are only read ahead once the tab has been looked at.
        if (currentFeed == MainViewModel.Feed.EXPLORE) viewModel.onExploreShown()
    }
    // Coming back to the app on Home is opening Home too: without this, the
    // dial kept what it had when the app went to the background, however
    // much was played from the notification or the lock screen meanwhile.
    val feedOnResume by rememberUpdatedState(currentFeed)
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        if (feedOnResume == MainViewModel.Feed.HOME) viewModel.onHomeShown()
        onPauseOrDispose { }
    }

    val currentPull = when (currentFeed) {
        MainViewModel.Feed.HOME -> homePull
        MainViewModel.Feed.EXPLORE -> explorePull
        MainViewModel.Feed.LIBRARY -> libraryPull
        null -> null
    }
    val scrolled by remember(currentListState) {
        derivedStateOf {
            currentListState.firstVisibleItemIndex > 0 ||
                currentListState.firstVisibleItemScrollOffset > 24
        }
    }

    // A pushed album/artist/playlist page has a large header of its own — the
    // sleeve, or an artist's photo running edge to edge — which owns the title
    // until it is scrolled away, exactly as a tab's big heading does. The state
    // is hoisted because the bar lives beside that page rather than inside it,
    // and is rebuilt per page: pushing a second one must not inherit the
    // first's scroll offset.
    val statsListState = remember(showStats) { LazyListState() }

    // AnimatedContent keeps the outgoing page composed during its fade. A
    // single state remembered from only the *current* detail id is therefore
    // handed to both the outgoing and incoming LazyColumns for that interval.
    // Compose lazy state is one-layout state: sharing it between those lists
    // can leave the incoming album attached to the disappearing artist/grid
    // layout and unable to consume scroll gestures. Keep one state per page
    // while it is on the navigation stack instead.
    val detailListStates = remember { mutableMapOf<String, LazyListState>() }
    val detailListState = detail?.browseId?.let { browseId ->
        detailListStates.getOrPut(browseId) { LazyListState() }
    } ?: remember { LazyListState() }
    // The same for a library's Songs / Artists / Albums page, whose tabs each
    // keep their place while an artist or album opened from them is up.
    val folderScrolls = remember { mutableMapOf<String, LibraryFolderScroll>() }
    LaunchedEffect(detailStack.map { it.browseId }) {
        val open = detailStack.mapTo(HashSet()) { it.browseId }
        detailListStates.keys.retainAll(open)
        folderScrolls.keys.retainAll(open)
    }
    val detailTitleDrop = with(LocalDensity.current) { DETAIL_TITLE_DROP.toPx() }
    val detailScrolled by remember(detailListState, detailTitleDrop) {
        derivedStateOf {
            detailListState.firstVisibleItemIndex > 0 ||
                detailListState.firstVisibleItemScrollOffset > detailTitleDrop
        }
    }

    // Held, not rebuilt. `listOf` hands back a new instance on every pass, and a
    // List is not a type the compiler can call stable, so under strong skipping
    // the bar this is handed to compares it by identity, never matches, and so
    // can never skip. This composable re-runs on every frame of a scroll — it
    // reads [scrolled] — which made the whole floating bar, both of its states
    // and every glass surface on them recompose once per frame for the length of
    // a fold. Keyed on the labels so a locale change still rebuilds it.
    val homeLabel = stringResource(R.string.home)
    val playLabel = stringResource(R.string.play)
    val exploreLabel = stringResource(R.string.explore)
    val libraryLabel = stringResource(R.string.library)
    val searchLabel = stringResource(R.string.search)
    val historyLabel = stringResource(R.string.history)
    val recentlyPlayedLabel = stringResource(R.string.recently_played_songs)
    // What the queue says it is playing from, for a song started off a Stats chart.
    val statsLabel = stringResource(R.string.stats)
    val queueLabel = stringResource(R.string.queue)
    val sharedLinkLabel = stringResource(R.string.shared_link)
    val openedFileLabel = stringResource(R.string.opened_file)
    val playlistsLabel = stringResource(R.string.playlists)
    val podcastsLabel = stringResource(R.string.podcasts)
    val pageTabs = remember(homeLabel, exploreLabel, libraryLabel, searchLabel, playlistsLabel, podcastsLabel) {
        mapOf(
            TAB_HOME to BottomTab(homeLabel, BitChordIcons.Home),
            TAB_EXPLORE to BottomTab(exploreLabel, BitChordIcons.TabExplore),
            TAB_LIBRARY to BottomTab(libraryLabel, BitChordIcons.TabLibrary),
            TAB_SEARCH to BottomTab(searchLabel, BitChordIcons.TabSearch),
            TAB_PLAYLISTS to BottomTab(playlistsLabel, Icons.AutoMirrored.Rounded.QueueMusic),
            TAB_PODCASTS to BottomTab(podcastsLabel, BitChordIcons.TabPodcasts),
        )
    }
    // Any tab held: the pages left off the bar, as Material 3's FAB menu (see
    // [NavMoreMenu]); the pick takes that tab's place, but for Home's and
    // Search's. Nothing to hold for with every page on the bar.
    val unpinnedPages = remember(navTabConfig) { com.sudhanshu.musicpaglu.ui.components.unpinnedNavPages(navTabConfig) }
    val moreDestinationsLabel = stringResource(R.string.more_destinations)
    androidx.compose.runtime.SideEffect {
        com.sudhanshu.musicpaglu.ui.components.NavMore.items =
            unpinnedPages.map { com.sudhanshu.musicpaglu.ui.components.NavMoreItem(it, pageTabs.getValue(it.id)) }
    }
    val tabs = remember(pageTabs, barPages, unpinnedPages.isEmpty(), moreDestinationsLabel) {
        barPages.map { id ->
            val tab = pageTabs.getValue(id)
            val page = com.sudhanshu.musicpaglu.data.settings.NavPage.fromId(id)
            // Held: the pages left off the bar, and the tab's own shortcuts.
            if (unpinnedPages.isNotEmpty() || com.sudhanshu.musicpaglu.ui.components.navPageHasShortcuts(page)) {
                tab.copy(
                    onLongClick = { com.sudhanshu.musicpaglu.ui.components.NavMore.openFrom(page) },
                    longClickLabel = moreDestinationsLabel,
                )
            } else {
                tab
            }
        }
    }
    // A page reached some other way than the bar (say Explore, opened from the
    // player while hidden from the bar) leaves the bar's highlight where it was.
    val lastBarIndex = remember { intArrayOf(0) }
    // The Playlists page off the bar lights the Library it opens under, and
    // Spotify's playlists light Playlists when it is on the bar (see [NavParent]).
    val litTab = com.sudhanshu.musicpaglu.ui.components.NavParent.litTab(selectedTab, showSpotify, barPages, TAB_PLAYLISTS, TAB_LIBRARY)
    val selectedBarIndex = barPages.indexOf(litTab ?: selectedTab).let { index ->
        if (index >= 0) index.also { lastBarIndex[0] = it } else lastBarIndex[0].coerceIn(0, barPages.lastIndex)
    }

    val scope = rememberCoroutineScope()

    // A playlist's own cover, swapped for one picked off the device — see
    // CustomCovers. Which playlist the picker was opened for is held across
    // the trip out to the system photo picker and back.
    var coverPickFor by rememberSaveable { mutableStateOf<String?>(null) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = coverPickFor
        coverPickFor = null
        if (uri != null && id != null) {
            scope.launch {
                val ok = com.sudhanshu.musicpaglu.data.CustomCovers.set(context, id, uri)
                showQueueNotice(
                    if (ok) ToastGlyph.DONE else ToastGlyph.ERROR,
                    context.getString(if (ok) R.string.custom_cover_set else R.string.custom_cover_failed),
                )
            }
        }
    }

    // "Custom cover" opens a dialog: generate one from the playlist's songs,
    // or pick an image off the device.
    var coverDialogFor by rememberSaveable { mutableStateOf<String?>(null) }
    coverDialogFor?.let { id ->
        com.sudhanshu.musicpaglu.ui.screens.CustomCoverDialog(
            browseId = id,
            onChooseFromDevice = {
                coverDialogFor = null
                coverPickFor = id
                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onSaved = { ok ->
                coverDialogFor = null
                showQueueNotice(
                    if (ok) ToastGlyph.DONE else ToastGlyph.ERROR,
                    context.getString(if (ok) R.string.custom_cover_set else R.string.custom_cover_failed),
                )
            },
            onDismiss = { coverDialogFor = null },
        )
    }

    // Copies tracks to the WebDAV server, leaving the local files alone.
    // A clash suspends the batch on WebDavUploads.conflict until the dialog
    // above answers it, so this needs nothing more than the summary.
    fun uploadToWebDav(songs: List<Song>) {
        scope.launch {
            val summary = com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.upload(context, songs)
            if (summary.total > 0) {
                showQueueNotice(
                    if (summary.failed > 0) ToastGlyph.ERROR else ToastGlyph.DONE,
                    context.getString(
                        R.string.webdav_upload_summary,
                        summary.uploaded,
                        summary.skipped,
                        summary.failed,
                    ),
                )
            }
            if (summary.uploaded > 0 &&
                detail?.browseId == com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.BROWSE_ID
            ) {
                viewModel.reloadLocalDetail(com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.BROWSE_ID)
            }
        }
    }

    /**
     * Resolve and apply the catalogue release without replacing the video row
     * up front. That makes the video's title/artwork visible immediately and
     * leaves it in place as the fallback if matching fails.
     *
     * Automatic requests temporarily hold playback because the music-only
     * preference is the version the listener asked to hear. Manual requests
     * preserve the old behaviour and let the video keep playing meanwhile.
     */
    suspend fun switchToMusicOnly(song: Song, pauseWhileResolving: Boolean) {
        val c = controller ?: return
        val index = c.currentMediaItemIndex
        if (index !in 0 until c.mediaItemCount ||
            c.currentMediaItem?.mediaId != song.videoId ||
            switchingAudioVersion
        ) return

        // The play the listener asked for, read before this switch pauses it.
        // A track started through the service (an album's bounded queue, say)
        // can reach this screen a beat before its play state does, so a fresh
        // track that isn't playing yet is given a moment to say whether it is
        // going to — read too early, the switch held it paused for good.
        val wantsPlay = pauseWhileResolving && (
            c.playWhenReady || (
                c.currentPosition < FRESH_TRACK_WINDOW_MS &&
                    withTimeoutOrNull(PLAY_INTENT_WAIT_MS) {
                        while (!c.playWhenReady) delay(25)
                        true
                    } == true
                )
            )
        // Looked again after the wait: the listener may have moved on, or a
        // menu switch may have started meanwhile.
        if (c.currentMediaItem?.mediaId != song.videoId || switchingAudioVersion) return
        switchingAudioVersion = true
        val resumeAfterResolution = pauseWhileResolving && wantsPlay
        // Picked just now and meant to play: the song starts from its own
        // beginning, so there is nothing to align and nothing to wait for.
        val fromStart = resumeAfterResolution && c.currentPosition < FRESH_TRACK_WINDOW_MS
        keepVideoId = null
        val holdUntilAligned = AppSettings.smartVersionAlignment.value && !fromStart
        if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = true
        if (pauseWhileResolving) c.pause()
        try {
            TrackLog.d("Player", "audio switch requested for '${song.title}'", song.videoId)
            val audio = runCatching { YtMusicRepository.resolveAudio(song) }.getOrNull()
            val stillCurrent = c.currentMediaItemIndex == index &&
                c.currentMediaItem?.mediaId == song.videoId

            // The original MediaItem was never removed, so failure only needs
            // to release the loading state and resume it immediately.
            if (audio == null || audio.videoId == song.videoId) {
                TrackLog.w("Player", "audio switch found no distinct official song", song.videoId)
                // No song version to swap in: the video's own audio carries
                // on, untouched, and only its picture goes. The player then
                // treats it as a song, its thumbnail cropped into the cover.
                // Never shown as a video on its own: only "Convert to video"
                // from the menu brings the picture back.
                if (song.isVideo && stillCurrent) {
                    TrackLog.d("Player", "audio switch playing the video as audio only", song.videoId)
                    AudioOnlyVideos.add(song.videoId)
                } else if (song.videoId !in missingVersions) {
                    // The switch is always offered, so say when there was nothing to switch to.
                    missingVersions += song.videoId
                    if (stillCurrent && !pauseWhileResolving) {
                        showQueueNotice(ToastGlyph.ERROR, versionContext.getString(R.string.no_audio_version))
                    }
                }
                if (stillCurrent && resumeAfterResolution) c.play()
                return
            }
            if (!stillCurrent) {
                TrackLog.d("Player", "audio switch discarded; listener changed track", song.videoId)
                return
            }

            convertedFromVideo = song
            convertedAudioId = audio.videoId
            // The video stays on hand as the song's Canvas, for when the song
            // has none of its own.
            VideoCanvases.link(audio.videoId, song.videoId)
            TrackLog.d("Player", "audio switch applying '${audio.title}' (${audio.videoId})", song.videoId)
            val target = audio.copy(
                isVideoOrigin = true,
                queueTier = song.queueTier,
                queueEntryId = song.queueEntryId,
                radioName = song.radioName,
                playbackSource = song.playbackSource,
                playbackSourceType = song.playbackSourceType,
                playbackSourceId = song.playbackSourceId,
            )
            if (!holdUntilAligned || VersionAudioAligner.getCachedOffsetMs(song.videoId, target.videoId) != null) {
                optimisticVersionSong = target
            }
            if (fromStart) {
                TrackLog.d("Player", "audio switch starting the song from the top", song.videoId)
                c.swapToVersion(target, fromStart = true)
                // The service can decline a swap (mid-Automix, mid-upgrade);
                // the video then plays on as it is rather than sitting paused.
                scope.launch {
                    delay(FROM_START_SWAP_GRACE_MS)
                    if (c.currentMediaItem?.mediaId == song.videoId && !c.playWhenReady) c.play()
                }
                return
            }
            // Let go of the bar *before* the command goes out: the service
            // raises it again the moment its own job starts, and releasing
            // first is what makes the handover correct whichever way that
            // command dispatches — inline or on the next turn of the loop.
            // The same line in the finally is the catch-all for every path
            // that never got this far, where nothing else would release it.
            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false
            c.swapToVersion(target)
        } finally {
            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false
            switchingAudioVersion = false
        }
    }

    /**
     * Resolve and apply the video version without replacing the audio row
     * up front. This is the inverse of switchToMusicOnly.
     */
    suspend fun switchToVideo(song: Song, pauseWhileResolving: Boolean) {
        val c = controller ?: return
        val index = c.currentMediaItemIndex
        if (index !in 0 until c.mediaItemCount ||
            c.currentMediaItem?.mediaId != song.videoId ||
            switchingAudioVersion
        ) return

        val resumeAfterResolution = pauseWhileResolving && c.playWhenReady
        switchingAudioVersion = true
        // Mirrors the music-only path: the bar lights up for the resolve and
        // the service keeps it lit through the measure-and-cut, and the row
        // stays on the audio version until that swap actually commits — see
        // [alignmentPending] at the toggle.
        val holdUntilAligned = AppSettings.smartVersionAlignment.value
        if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = true
        if (pauseWhileResolving) c.pause()
        try {
            TrackLog.d("Player", "video switch requested for '${song.title}'", song.videoId)
            val video = runCatching { YtMusicRepository.resolveVideo(song) }.getOrNull()
            val stillCurrent = c.currentMediaItemIndex == index &&
                c.currentMediaItem?.mediaId == song.videoId

            if ((video == null || video.videoId == song.videoId) && stillCurrent &&
                YtMusicRepository.versionPair(song.videoId)?.isVideo == true
            ) {
                // The "song" is a YouTube video itself, filed as a song where
                // it was queued from: its own picture is the video version.
                TrackLog.d("Player", "video switch: the track is a video itself", song.videoId)
                convertedFromAudio = song
                convertedVideoId = song.videoId
                keepVideoId = song.videoId
                AudioOnlyVideos.remove(song.videoId)
                if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false
                c.swapToVersion(song.copy(isVideo = true, isVideoOrigin = true))
                if (resumeAfterResolution) c.play()
                return
            }
            if (video == null || video.videoId == song.videoId) {
                TrackLog.w("Player", "video switch found no distinct video", song.videoId)
                if (song.videoId !in missingVersions) missingVersions += song.videoId
                if (stillCurrent) showQueueNotice(ToastGlyph.ERROR, versionContext.getString(R.string.no_video_version))
                if (stillCurrent && resumeAfterResolution) c.play()
                return
            }
            if (!stillCurrent) {
                TrackLog.d("Player", "video switch discarded; listener changed track", song.videoId)
                return
            }

            convertedFromAudio = song
            convertedVideoId = video.videoId
            AudioOnlyVideos.remove(video.videoId)
            TrackLog.d("Player", "video switch applying '${video.title}' (${video.videoId})", song.videoId)
            val target = video.copy(
                queueTier = song.queueTier,
                queueEntryId = song.queueEntryId,
                radioName = song.radioName,
                playbackSource = song.playbackSource,
                playbackSourceType = song.playbackSourceType,
                playbackSourceId = song.playbackSourceId,
            )
            // Not while an alignment is still owed: claiming the video here
            // would show a version the player is not playing yet, and would
            // make the switch look finished before it had begun.
            if (!holdUntilAligned ||
                VersionAudioAligner.getCachedOffsetMs(song.videoId, target.videoId) != null
            ) {
                optimisticVersionSong = target
            }
            // Released before the handover for the same reason as the
            // music-only path above: the service owns the flag from here, and
            // the finally only exists for the paths that never send.
            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false
            c.swapToVersion(target)
        } finally {
            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false
            switchingAudioVersion = false
        }
    }

    fun playFrom(
        allSongs: List<Song>,
        allIndex: Int,
        source: QueueSource,
        boundedContext: Boolean = false,
        continuationToken: String? = null,
    ) {
        // A Spotify page lists songs it has not found on YouTube Music yet (or
        // never will); those can't be queued, so play the rest in their order.
        if (allSongs.getOrNull(allIndex)?.isUnresolvedSpotify == true) return
        val songs = allSongs.filterNot { it.isUnresolvedSpotify }
        val index = songs.indexOf(allSongs.getOrNull(allIndex)).coerceAtLeast(0)
        // The page's own cover and line, for the dial to show it by once played.
        if (source.type == PlaybackSourceType.BROWSE) {
            viewModel.detailStack.value.lastOrNull { it.browseId == source.id }?.let { page ->
                PlayedCollections.describe(page.browseId, page.title, page.subtitle, page.thumbnailUrl)
            }
        }
        playRequestGeneration++
        activeRadioSeed = null
        scope.launch {
            if (refusedByHost()) return@launch
            val c = controller ?: return@launch
            val currentTimeline = player.queue.takeIf { it.size == c.mediaItemCount }
                ?: (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }
            val currentIndex = c.currentMediaItemIndex

            if (ListenTogether.state.value.inParty) {
                val selectedSong = songs.getOrNull(index) ?: return@launch
                val party = ListenTogether.state.value
                val partyQueue = party.queue.items
                val partyIndex = partyQueueIndexOf(party.queue, party.playback, party.playback.track?.videoId)
                val upcomingPartyTracks = if (partyIndex >= 0) {
                    partyQueue.drop(partyIndex + 1)
                } else {
                    emptyList()
                }
                val timeline = QueueCoordinator.buildPartyPlaybackQueue(
                    tappedSong = selectedSong,
                    source = source,
                    upcomingPartyTracks = upcomingPartyTracks,
                )
                c.playSongs(timeline, 0)
            } else {
                // A Cast session still owns the full queue on the phone so the
                // receiver can follow its existing queue semantics. The bounded
                // service path is local-player-only; the service repeats this
                // guard for commands that race a newly connected receiver.
                if (boundedContext && !CastController.state.value.casting) {
                    c.playBoundedContext(songs, index, source, continuationToken)
                } else {
                    val result = QueueCoordinator.buildContextQueue(
                        currentTimeline = currentTimeline,
                        currentIndex = currentIndex,
                        newContextSongs = songs,
                        selectedIndex = index,
                        contextSource = source,
                    )
                    c.playSongs(result.timeline, result.startIndex)
                }
            }
            // Start playback in the mini-player; the user opens the full view by tapping it.
        }
    }
    // Kept for entry points whose rows already carry their origin (notably a
    // collection action fetched before this callback). The explicit wrappers
    // below are preferred because a track's album is not necessarily where it
    // was played from.
    val play: (List<Song>, Int) -> Unit = { songs, index ->
        val first = songs.getOrNull(index)
        val source = QueueSource(
            title = first?.playbackSource ?: first?.albumName ?: queueLabel,
            type = first?.playbackSourceType ?: PlaybackSourceType.QUEUE,
            id = first?.playbackSourceId,
        )
        playFrom(songs, index, source)
    }
    // Songs play as their audio version by default, music videos included.
    // The video row starts audio only (its thumbnail as the cover, never its
    // picture), and its catalogue release is swapped in behind the loading
    // state; when there isn't one the video's own audio plays on, still
    // audio only. Picking "Convert to video" from the song menu is the
    // only way to watch: that choice is remembered for this occurrence
    // ([keepVideoId] on revert, [convertedVideoId] on an audio-to-video
    // switch) so it is not undone here. A Listen Together party plays one
    // cut for everyone, so it is left alone there.
    LaunchedEffect(player.song?.videoId, partyState.inParty) {
        val song = player.song ?: return@LaunchedEffect
        if (song.isVideo && song.videoId != keepVideoId && song.videoId != convertedVideoId) {
            // Hidden before anything is resolved, so the picture never flashes
            // up — in a party too, where the cut itself is left alone.
            AudioOnlyVideos.add(song.videoId)
        }
        if (song.isVideo && !partyState.inParty &&
            song.videoId != keepVideoId && song.videoId != convertedVideoId
        ) {
            if (CanvasAudioFixes.keepsVideoAudio(song.videoId)) {
                // Fixed from the ⋯ menu: the "official song" found for this
                // video is a different recording, so the video plays as it is.
                TrackLog.d("Player", "audio switch skipped: kept on the video's own audio", song.videoId)
                keepVideoId = song.videoId
            } else {
                switchToMusicOnly(song, pauseWhileResolving = true)
            }
        }
    }

    LaunchedEffect(player.song?.videoId) {
        if (optimisticVersionSong?.videoId == player.song?.videoId ||
            (optimisticVersionSong != null && player.song?.videoId != convertedAudioId && player.song?.videoId != convertedVideoId && player.song?.videoId != keepVideoId)
        ) {
            optimisticVersionSong = null
        }
        if (activeRadioSeed?.first != player.song?.videoId) activeRadioSeed = null
        if (keepVideoId != player.song?.videoId) keepVideoId = null
        if (player.song?.videoId != convertedAudioId) {
            convertedFromVideo = null
            convertedAudioId = null
            switchingAudioVersion = false
        }
        if (player.song?.videoId != convertedVideoId) {
            convertedFromAudio = null
            convertedVideoId = null
            switchingAudioVersion = false
        }
    }

    /**
     * A song picked on its own — off a home card or a search hit — starts a
     * station rather than queueing the list it was shown in. Searching
     * "Perfect" and tapping the top hit otherwise queues twenty covers and
     * remixes of the same song. Album, artist and playlist pages keep [play],
     * where the surrounding list *is* the thing the user asked for.
     */
    val playRadio: (Song, QueueSource) -> Unit = { song, source ->
        playRequestGeneration++
        activeRadioSeed = null
        scope.launch {
            if (refusedByHost()) return@launch
            val c = controller ?: return@launch
            val currentTimeline = player.queue.takeIf { it.size == c.mediaItemCount }
                ?: (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }
            val currentIndex = c.currentMediaItemIndex
            val oneOffQueue = QueueCoordinator.buildOneOffQueue(
                currentTimeline = currentTimeline,
                currentIndex = currentIndex,
                tappedSong = song,
                source = source,
            )
            c.playSongs(oneOffQueue, 0)
            // Start radio in the mini-player; the user opens the full view by tapping it.
        }
    }

    /**
     * Starts the explicit station offered by every song overflow menu.
     *
     * The related tracks come from YouTube Music's own RDAMVM watch queue.
     * Loading happens before the player is touched so a failed request cannot
     * destroy the queue already playing. Once ready, the whole old queue is
     * replaced in one Media3 operation.
     */
    /**
     * Starts a radio off [song]; [announce] says so in a toast once it is playing.
     * [station] is the station made ready ahead of time, if one was (see
     * `MainViewModel.prepareLucky`). [onStarted] is told once the song is
     * sounding, or once it is known that none will start.
     */
    // A radio started from the player's chip, still on its way: the chip shows it.
    var radioStarting by remember { mutableStateOf(false) }
    // The song whose downloaded file the player's Downloaded chip asks to delete.
    var confirmDeleteDownload by remember { mutableStateOf<Song?>(null) }
    val startRadioWith: (Song, Boolean, kotlinx.coroutines.Deferred<Result<List<Song>>>?, (() -> Unit)?) -> Unit = { song, announce, station, onStarted ->
        val originalController = controller
        if (originalController == null || refusedByHost()) {
            onStarted?.invoke()
        } else {
            val request = ++playRequestGeneration
            // Ignore AutoPlay's tail: it may legitimately grow while the
            // request is in flight and does not mean the listener chose a
            // different queue. A new album/song queue does.
            val originalManualQueue = (0 until originalController.mediaItemCount)
                .map { originalController.getMediaItemAt(it) }
                .filterNot { it.fromAutoplay }
                .map { it.mediaId }
            scope.launch {
                try {
                val seed = song.asRadioSeed()
                // The one made ready, unless it failed or came back empty then:
                // that says nothing about now, so it is asked for again.
                val ready = station?.let { runCatching { it.await() }.getOrNull()?.getOrNull() }
                    ?.takeIf { it.isNotEmpty() }
                val related = ready ?: loadAutoplayTracks(
                    existing = listOf(seed),
                    seedSong = seed,
                    limit = INITIAL_RADIO_TRACKS,
                ).getOrElse {
                    if (request == playRequestGeneration) {
                        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.couldnt_load_tracks, Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                    }
                    return@launch
                }
                if (related.isEmpty()) {
                    if (request == playRequestGeneration) {
                        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.couldnt_load_tracks, Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                    }
                    return@launch
                }
                val activeController = controller
                val activeManualQueue = (0 until activeController.mediaItemCount)
                    .map { activeController.getMediaItemAt(it) }
                    .filterNot { it.fromAutoplay }
                    .map { it.mediaId }
                if (request != playRequestGeneration || activeManualQueue != originalManualQueue) {
                    return@launch
                }
                // Cancel any armed crossfade/AutoPlay work and erase the old
                // cold-start snapshot before the visible queue is replaced.
                activeController.beginRadioQueue()
                val currentIndex = activeController.currentMediaItemIndex
                val currentItem = activeController.currentMediaItem
                if (currentIndex >= 0 && currentItem?.mediaId == song.videoId) {
                    // Keep the current MediaItem itself untouched. Replacing it,
                    // even with the same song, reparses the source at position
                    // zero and audibly stops/restarts the track.
                    // Station first, old tail after: removing first leaves the
                    // current track briefly last, and AutoPlay answers that by
                    // appending this same radio a second time.
                    activeController.addMediaItems(currentIndex + 1, related.map { it.toMediaItem() })
                    val oldTail = currentIndex + 1 + related.size
                    if (oldTail < activeController.mediaItemCount) {
                        activeController.removeMediaItems(oldTail, activeController.mediaItemCount)
                    }
                    if (currentIndex > 0) activeController.removeMediaItems(0, currentIndex)
                    activeRadioSeed = song.videoId to song.title
                } else {
                    activeRadioSeed = null
                    activeController.playSongs(listOf(seed) + related, 0)
                    // Whoever is waiting on the song waits for it to sound,
                    // not for the queue to be handed over.
                    if (onStarted != null) {
                        activeController.awaitSounding(currentItem?.mediaId, RADIO_START_WAIT_MS)
                        onStarted()
                    }
                }
                // Make this station — never the queue from before it — what a
                // fresh process restores, even if it is killed immediately.
                activeController.commitRadioQueue()
                } finally {
                    // However it ended. A second call does nothing: the die
                    // only waits for the first.
                    onStarted?.invoke()
                }
            }
        }
    }
    val startRadioFrom: (Song, Boolean) -> Unit = { song, announce -> startRadioWith(song, announce, null, null) }
    val startRadio: (Song) -> Unit = { song -> startRadioFrom(song, true) }
    val addToQueue: (Song) -> Unit = { song ->
        scope.launch {
            if (refusedByHost()) return@launch
            // The end of what the user queued, not the end of the queue: a song
            // asked for by name outranks whatever AutoPlay lined up behind it.
            controller?.let {
                if (ListenTogether.state.value.inParty) {
                    val upcoming = (it.mediaItemCount - (it.currentMediaItemIndex + 1)).coerceAtLeast(0)
                    if (upcoming >= 25) {
                        showQueueNotice(ToastGlyph.WARNING, context.getString(R.string.party_queue_full, 25))
                        return@launch
                    }
                }
                val current = it.currentMediaItem?.toSong()
                val timeline = player.queue.takeIf { q -> q.size == it.mediaItemCount }
                    ?: (0 until it.mediaItemCount).map { idx -> it.getMediaItemAt(idx).toSong() }
                val at = QueueCoordinator.findUserQueueInsertionIndex(
                    timeline = timeline,
                    currentIndex = it.currentMediaItemIndex,
                    isNext = false,
                )
                val queued = song.copy(
                    radioName = current?.radioName,
                    playbackSource = current?.playbackSource ?: queueLabel,
                    playbackSourceType = current?.playbackSourceType ?: PlaybackSourceType.QUEUE,
                    playbackSourceId = current?.playbackSourceId,
                ).asQueueEntry(QueueTier.USER_QUEUE)
                it.addMediaItem(at, queued.toMediaItem())
                showQueueNotice(ToastGlyph.DONE, context.getString(R.string.song_added_to_queue))
            }
        }
    }
    val playNext: (Song) -> Unit = { song ->
        scope.launch {
            if (refusedByHost()) return@launch
            controller?.let {
                if (ListenTogether.state.value.inParty) {
                    val upcoming = (it.mediaItemCount - (it.currentMediaItemIndex + 1)).coerceAtLeast(0)
                    if (upcoming >= 25) {
                        showQueueNotice(ToastGlyph.WARNING, context.getString(R.string.party_queue_full, 25))
                        return@launch
                    }
                }
                val current = it.currentMediaItem?.toSong()
                val timeline = player.queue.takeIf { q -> q.size == it.mediaItemCount }
                    ?: (0 until it.mediaItemCount).map { idx -> it.getMediaItemAt(idx).toSong() }
                val at = QueueCoordinator.findUserQueueInsertionIndex(
                    timeline = timeline,
                    currentIndex = it.currentMediaItemIndex,
                    isNext = true,
                )
                val queued = song.copy(
                    radioName = current?.radioName,
                    playbackSource = current?.playbackSource ?: queueLabel,
                    playbackSourceType = current?.playbackSourceType ?: PlaybackSourceType.QUEUE,
                    playbackSourceId = current?.playbackSourceId,
                ).asQueueEntry(QueueTier.USER_QUEUE)
                it.addMediaItem(at, queued.toMediaItem())
                showQueueNotice(ToastGlyph.DONE, context.getString(R.string.song_will_play_next))
            }
        }
    }
    val onSongSwipe: (Song, Boolean) -> Unit = { song, next ->
        if (next) playNext(song) else addToQueue(song)
    }

    /**
     * Opens an artist or release page given its browse id — or, failing that,
     * its name.
     *
     * Replay's charts are the reason this exists. An artist there is counted by
     * *name*, because a name is the only thing every track carries: a browse id
     * rides along only when the row that queued the track happened to have one,
     * which for a home-feed card or an AutoPlay suggestion it does not. So half
     * the rows on a chart would have nothing to open, and a row that does
     * nothing when tapped is worse than a row that isn't tappable — it reads as
     * the app having failed rather than as the app not offering.
     *
     * Searching for the name is what the user would do next anyway, and it is
     * what the app already does to find a video's catalogue release (see
     * [YtMusicRepository.resolveAudio]). A search that finds nothing says so,
     * which is at least an answer.
     */
    fun openByName(
        browseId: String?,
        name: String,
        subtitle: String?,
        type: BrowseType,
        artwork: String? = null,
    ) {
        if (browseId != null) {
            val credit = subtitle ?: context.getString(
                if (type == BrowseType.ARTIST) R.string.artist else R.string.album,
            )
            viewModel.openDetail(browseId, name, credit, artwork, type)
            return
        }
        scope.launch {
            val filter = if (type == BrowseType.ARTIST) {
                SearchFilter.ARTISTS
            } else {
                SearchFilter.ALBUMS
            }
            val query = listOfNotNull(name, subtitle).joinToString(" ")
            val hit = YtMusicRepository.search(query, filter).getOrNull()
                ?.filterIsInstance<SearchResult.Browse>()
                ?.firstOrNull()
                ?.item
            if (hit == null) {
                com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                    context,
                    context.getString(R.string.couldnt_find, name),
                    Toast.LENGTH_SHORT,
                    ToastGlyph.ERROR,
                ).show()
            } else {
                viewModel.openDetail(
                    hit.browseId,
                    hit.title,
                    hit.subtitle,
                    hit.thumbnailUrl ?: artwork,
                    hit.type,
                )
            }
        }
    }

    /**
     * A whole album, playlist or library list onto the queue in one go.
     *
     * [next] picks which of the two positions the single-track menu already
     * offers it lands in — straight after the current track, or behind
     * everything else the user queued but still ahead of AutoPlay (see
     * [addToQueue]). The list keeps its own running order either way: this
     * *adds* a release, it doesn't start one, so [QueueShuffle] has no say here.
     *
     * There is usually nothing on screen to show for it — the queue panel is
     * shut, the current track carries on — so the count is said out loud, the
     * same way a batch download is.
     */
    val queueSongs: (List<Song>, Boolean) -> Unit = { songs, next ->
        if (songs.isNotEmpty()) {
            scope.launch {
                if (refusedByHost()) return@launch
                val c = controller
                if (c == null || c.mediaItemCount == 0) {
                    // Nothing to queue behind. "Add to queue" on a silent
                    // player can only mean start here — and adding without
                    // preparing would leave the list sitting in a player that
                    // never gets round to it.
                    play(songs, 0)
                } else {
                    val toAdd = if (ListenTogether.state.value.inParty) {
                        val upcoming = (c.mediaItemCount - (c.currentMediaItemIndex + 1)).coerceAtLeast(0)
                        val slotsLeft = (25 - upcoming).coerceAtLeast(0)
                        if (slotsLeft <= 0) {
                            showQueueNotice(ToastGlyph.WARNING, context.getString(R.string.party_queue_full, 25))
                            return@launch
                        }
                        songs.take(slotsLeft)
                    } else {
                        songs
                    }
                    val timeline = player.queue.takeIf { q -> q.size == c.mediaItemCount }
                        ?: (0 until c.mediaItemCount).map { idx -> c.getMediaItemAt(idx).toSong() }
                    val at = QueueCoordinator.findUserQueueInsertionIndex(
                        timeline = timeline,
                        currentIndex = c.currentMediaItemIndex,
                        isNext = next,
                    )
                    val current = c.currentMediaItem?.toSong()
                    c.addMediaItems(
                        at,
                        toAdd.map {
                            it.copy(
                                radioName = current?.radioName,
                                playbackSource = current?.playbackSource ?: queueLabel,
                                playbackSourceType = current?.playbackSourceType
                                    ?: PlaybackSourceType.QUEUE,
                                playbackSourceId = current?.playbackSourceId,
                            ).asQueueEntry(QueueTier.USER_QUEUE).toMediaItem()
                        },
                    )
                    val message = context.resources.getQuantityString(
                        if (next) R.plurals.songs_will_play_next else R.plurals.songs_added_to_queue,
                        toAdd.size,
                        toAdd.size,
                    )
                    showQueueNotice(ToastGlyph.DONE, message)
                }
            }
        }
    }
    val addSongsToQueue: (List<Song>) -> Unit = { songs -> queueSongs(songs, false) }
    val playSongsNext: (List<Song>) -> Unit = { songs -> queueSongs(songs, true) }

    // ---- Links from outside the app ----

    /**
     * A YouTube Music link tapped elsewhere on the device, a link shared into
     * BitChord, or "play something" said to the assistant — see [MusicLink].
     *
     * Keyed on the controller as well as the request, because a link is as
     * often as not what cold-starts the app: the session it has to play into is
     * still connecting the first time this runs, and returning empty-handed
     * without spending the request is what lets the second run serve it.
     */
    val linkRequest by MusicLink.pending.collectAsStateWithLifecycle()
    LaunchedEffect(linkRequest, controller) {
        val request = linkRequest ?: return@LaunchedEffect
        // Nothing here can be served without somewhere to play it — even the
        // branches that only push a page are a beat away from a tap on one of
        // its rows, and half-serving a request would spend it.
        val session = controller ?: return@LaunchedEffect
        when (request) {
            is LinkRequest.Track -> {
                val song = YtMusicRepository.trackLinks(request.videoId).getOrNull()
                if (song == null) {
                    com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                        context,
                        context.getString(R.string.couldnt_open_link),
                        Toast.LENGTH_SHORT,
                        ToastGlyph.ERROR,
                    ).show()
                } else {
                    // A link is one song named on purpose, which is exactly the
                    // case [playRadio] exists for: play it and let AutoPlay
                    // carry on, rather than queueing something around it.
                    playRadio(
                        song,
                        QueueSource(sharedLinkLabel, PlaybackSourceType.SHARED_LINK, song.videoId),
                    )
                }
            }
            is LinkRequest.Page -> {
                dismissPlayer()
                // Titled by the page itself once it lands — a link carries a
                // browse id and nothing else. See MainViewModel.openDetail.
                viewModel.openDetail(request.browseId, title = "")
            }
            is LinkRequest.Search -> {
                val songs = if (!request.play) null else {
                    YtMusicRepository.search(request.query, SearchFilter.SONGS).getOrNull()
                        ?.filterIsInstance<SearchResult.Track>()
                }
                val top = songs?.firstOrNull()?.song
                if (top != null) {
                    playRadio(top, QueueSource(searchLabel, PlaybackSourceType.SEARCH))
                } else {
                    // Either the link was a search to look at, or "play X"
                    // found nothing to start — and the results are a better
                    // answer to a spoken request than silence is.
                    dismissPlayer()
                    selectedTab = TAB_SEARCH
                    viewModel.searchFor(request.query)
                }
            }
            // "Play music", nothing named. The playback service restores its
            // bounded queue before the controller connects, so this resumes
            // both a live session and one recovered after process death.
            LinkRequest.Resume -> if (session.mediaItemCount > 0) session.play()
            // A file from a file manager. The read grant that came with the
            // intent lasts as long as this task; a persistable one, when the
            // sender offered it, keeps the track playable after a restart.
            is LinkRequest.LocalFile -> {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        request.uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                val song = LocalMediaRepository.songFromUri(context, request.uri)
                playFrom(
                    listOf(song),
                    0,
                    QueueSource(openedFileLabel, PlaybackSourceType.SHARED_LINK, song.localUri),
                )
                showNowPlaying = true
            }
        }
        MusicLink.handled()
    }

    // ---- Album / playlist menu ----

    /**
     * Holding an album or playlist card, wherever one is drawn.
     *
     * Artists are left out. An artist page is a selection of their work rather
     * than a running order, and "add Radiohead to the queue" has no answer that
     * isn't a guess — so holding an artist card does nothing, as it did before.
     */
    val onBrowseLongPress: (ShelfItem) -> Unit = { item ->
        val id = item.browseId
        val type = id?.let { viewModel.browseTypeOf(it) }
        if (id != null && type != BrowseType.ARTIST) {
            openBrowseMenu(
                BrowseTarget(
                    browseId = id,
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    type = type ?: BrowseType.OTHER,
                    downloadId = downloadIdFor(id),
                ),
            )
        }
    }

    /**
     * The track a song card stands for, or null if the card is a collection.
     *
     * The card's own subtitle is billed as "Song • Chelsea Wolfe"; only the
     * credit belongs in the field the player, mini player and everything
     * downstream read.
     */
    val shelfSong: (ShelfItem) -> Song? = { item ->
        // A track played from the library comes back with its file, so it
        // plays from there rather than being looked for on YouTube.
        DevicePlays.song(item.videoId) ?: item.videoId?.let { videoId ->
            Song(
                videoId = videoId,
                title = item.title,
                artist = InnertubeParser.artistFromSubtitle(item.subtitle),
                thumbnailUrl = item.thumbnailUrl,
                isVideo = item.isVideo,
                // Only a podcast episode's card states one.
                durationText = item.durationText,
                // An episode plays as one, and so stays off the speed dial.
                episode = if (item.durationText != null || item.isPodcastEpisode) EpisodeInfo() else null,
            )
        }
    }

    /**
     * Holding a card on a feed whose shelves mix tracks with collections —
     * Quick picks and Recently played are songs, Listen again is either.
     *
     * [onBrowseLongPress] alone answered only half of them: a track card
     * carries a videoId and no browse id, so holding one fell through its
     * null check and nothing opened. Dispatched on the same test as the tap
     * below, so a card that plays a song offers the track menu and a card that
     * opens a page offers the album / playlist one.
     */
    /**
     * A Top Picks card: opens the release, or starts the station behind it.
     *
     * A station is YouTube Music's own queue for it — the Supermix, the
     * artist's Mix, a mood playlist's radio — fetched only now, on the tap,
     * and loaded before the player is touched so a failed request leaves the
     * current queue playing. It then replaces the queue the way a radio does,
     * and AutoPlay carries it on past its last track.
     */
    val openTopPick: (TopPick, String) -> Unit = { pick, label ->
        val browseId = pick.browseId
        if (pick.kind == TopPickKind.LATEST_RELEASE && browseId != null) {
            viewModel.openDetail(
                browseId = browseId,
                title = pick.title,
                subtitle = pick.artistName.orEmpty(),
                thumbnailUrl = pick.images.firstOrNull(),
            )
        } else if (controller != null && !refusedByHost()) {
            val request = ++playRequestGeneration
            scope.launch {
                val songs = TopPicks.queue(pick).getOrNull().orEmpty()
                if (request != playRequestGeneration) return@launch
                val activeController = controller ?: return@launch
                if (songs.isEmpty()) {
                    com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.couldnt_load_tracks, Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                    return@launch
                }
                val sourceId = pick.watch?.playlistId ?: pick.mood?.name
                val station = songs.map {
                    it.copy(
                        radioName = label,
                        playbackSource = label,
                        playbackSourceType = PlaybackSourceType.HOME,
                        playbackSourceId = sourceId,
                    )
                }
                activeRadioSeed = null
                activeController.beginRadioQueue()
                activeController.playSongs(station, 0)
                activeController.commitRadioQueue()
            }
        }
    }
    val onShelfLongPress: (ShelfItem) -> Unit = { item ->
        val song = shelfSong(item)
        if (song != null) openSongMenu(song) else onBrowseLongPress(item)
    }

    /**
     * Holding a tile on one of Home's dials: the same menus as anywhere else,
     * plus a row to take the tile off the dial — and an artist gets a menu of
     * their own (View artist, shuffle, radio, the star) rather than nothing.
     */
    val onDialLongPress: (ShelfItem, Boolean) -> Unit = { item, artistDial ->
        val song = shelfSong(item)
        val id = item.browseId
        if (song != null) {
            dialMenuItem = item
            openSongMenu(song)
        } else if (id != null) {
            val type = if (artistDial || id.startsWith("UC")) {
                BrowseType.ARTIST
            } else {
                viewModel.browseTypeOf(id) ?: BrowseType.OTHER
            }
            dialMenuItem = item
            openBrowseMenu(
                BrowseTarget(
                    browseId = id,
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    type = type,
                    downloadId = downloadIdFor(id),
                ),
            )
        }
    }

    // "I'm Feeling Lucky": the die on the speed dial. Each roll starts a radio
    // off a random seed from the session's pool — see MainViewModel.feelingLucky.
    val feelingLuckyOn by CustomizationSettings.feelingLucky.collectAsStateWithLifecycle()
    val luckyLabel = stringResource(R.string.feeling_lucky)
    // Quietly: the die landing is all the answer a roll needs. It lands when
    // the song is sounding (`landed`), so the two are one thing, not one after
    // the other.
    val latestStartLucky by rememberUpdatedState<(MainViewModel.LuckyRoll, () -> Unit) -> Unit>(
        { roll, landed -> startRadioWith(roll.seed, false, roll.station, landed) },
    )
    val speedDialLucky = remember(feelingLuckyOn, luckyLabel) {
        if (!feelingLuckyOn) {
            null
        } else {
            SpeedDialLucky(luckyLabel) { landed ->
                viewModel.feelingLucky { roll ->
                    if (roll != null) {
                        latestStartLucky(roll, landed)
                    } else {
                        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.feeling_lucky_empty, Toast.LENGTH_SHORT, ToastGlyph.DICE).show()
                        landed()
                    }
                }
            }
        }
    }

    /**
     * Hands [action] the target's whole track list.
     *
     * A card has no tracks behind it — its page was never opened — so the
     * listing is fetched first, all of it, and the menu that asked has already
     * closed by the time it lands. A release page's overflow passes the rows it
     * is already showing and this is immediate.
     *
     * Album rows arrive with no album name of their own, the same way they do on
     * the page (see `withAlbum` below), so the title is stamped on here too —
     * otherwise a track queued from an album card reaches the player and the
     * download folder with nothing to file it under.
     */
    val withBrowseSongs: (BrowseTarget, (List<Song>) -> Unit) -> Unit = { target, action ->
        val stamp: (List<Song>) -> Unit = { songs ->
            PlayedCollections.describe(target.browseId, target.title, target.subtitle, target.thumbnailUrl)
            action(
                songs.map { song ->
                    song.copy(
                        albumName = if (target.type == BrowseType.ALBUM) {
                            song.albumName ?: target.title
                        } else {
                            song.albumName
                        },
                        playbackSource = target.title,
                        playbackSourceType = PlaybackSourceType.BROWSE,
                        playbackSourceId = target.browseId,
                    )
                },
            )
        }
        when {
            target.songs.isNotEmpty() -> stamp(target.songs)
            target.browseId == null ->
                com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.no_tracks_here), Toast.LENGTH_SHORT, ToastGlyph.INFO).show()
            // An artist card: the songs their page plays, rather than the
            // page read as if it were a playlist.
            target.type == BrowseType.ARTIST -> viewModel.loadArtistSongs(target.browseId) { songs ->
                if (songs.isEmpty()) {
                    com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.couldnt_load_tracks), Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                } else {
                    stamp(songs)
                }
            }
            else -> viewModel.collectSongs(target.browseId, target.thumbnailUrl) { result ->
                result.fold(
                    onSuccess = stamp,
                    onFailure = {
                        val message = com.sudhanshu.musicpaglu.ui.components.shortToastText(it.message, context.getString(R.string.couldnt_load_tracks))
                        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, message, Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                    },
                )
            }
        }
    }

    // The Playlists page's Shuffle button: the picked playlist, played shuffled
    // as a hold on its card and Shuffle would.
    val shufflePlaylist: (ShelfItem) -> Unit = pick@{ item ->
        val id = item.browseId ?: return@pick
        showQueueNotice(ToastGlyph.SHUFFLE, context.getString(R.string.shuffling_playlist, item.title))
        viewModel.collectSongsToShuffle(id, item.thumbnailUrl) { result ->
            result.fold(
                onSuccess = { found ->
                    withBrowseSongs(
                        BrowseTarget(
                            browseId = id,
                            title = item.title,
                            subtitle = item.subtitle,
                            thumbnailUrl = item.thumbnailUrl,
                            type = BrowseType.PLAYLIST,
                            songs = found,
                        ),
                    ) { songs ->
                        QueueShuffle.enableForNextQueue()
                        play(songs, songs.indices.random())
                    }
                },
                onFailure = {
                    val message = com.sudhanshu.musicpaglu.ui.components.shortToastText(it.message, context.getString(R.string.couldnt_load_tracks))
                    com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, message, Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                },
            )
        }
    }

    // ---- Downloads ----
    // Two permissions, and never both on one device: writing to the shared
    // Music folder needs storage access below API 29 and none at all from
    // 29 on, where MediaStore grants an app its own rows; notifications are
    // only asked for from API 33. So the branches below are mutually exclusive
    // by SDK level, and nothing here can stack two dialogs on each other.
    var downloadPending by remember { mutableStateOf<List<Song>>(emptyList()) }
    /**
     * What the pending batch was asked for as, held alongside it for the same
     * reason: the storage-permission dialog is a round trip through another
     * process, and the release has to survive it or a whole album granted
     * permission arrives as forty loose tracks.
     */
    var downloadPendingFrom by remember { mutableStateOf<DownloadTarget?>(null) }
    val notifyPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Refusing costs the progress notification, not the download. */ }
    val storagePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val songs = downloadPending
        val from = downloadPendingFrom
        downloadPending = emptyList()
        downloadPendingFrom = null
        when {
            songs.isEmpty() -> Unit
            granted -> {
                songs.forEach { Downloads.enqueue(context, it, from?.title) }
                if (from != null) Downloads.markRequested(from.id, songs.map { it.videoId })
            }
            // The one case where refusing is fatal: below API 29 there is no
            // other way to reach the Music folder.
            else -> Toast
                .makeText(context, context.getString(R.string.storage_required_save), Toast.LENGTH_SHORT)
                .show()
        }
    }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.reloadLocalDetail("local:all")
            viewModel.reloadLocalDetail("local:downloads")
            viewModel.reloadLocalDetail(LOCAL_LIBRARY_BROWSE_ID)
            viewModel.reloadLocalDetail(ALL_LIBRARY_BROWSE_ID)
            viewModel.loadLibrarySongs()
        } else {
            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.storage_permission_toast), Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
        }
    }
    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    // The Search tab's Library source reads the Local Music folder, so it asks
    // for the same permission opening that folder does.
    val onSearchSourceChange: (SearchSource) -> Unit = { source ->
        if (source == SearchSource.LIBRARY && !LocalMediaRepository.hasStoragePermission(context)) {
            mediaPermissionLauncher.launch(mediaPermission)
        }
        viewModel.setSearchSource(source)
    }
    // Shared by the Library tab itself and by a shelf's "Show all" page, so a
    // card opens the same way from either.
    val onLibraryItemClick: (ShelfItem) -> Unit = { item ->
        item.browseId?.let { id ->
            if (id == SPOTIFY_BROWSE_ID) {
                showSpotify = true
                return@let
            }
            if ((id == "local:all" || id == "local:downloads" || id == LOCAL_LIBRARY_BROWSE_ID || id == ALL_LIBRARY_BROWSE_ID) &&
                !LocalMediaRepository.hasStoragePermission(context)
            ) {
                mediaPermissionLauncher.launch(mediaPermission)
            }
            // Left set rather than cleared: a card opened from a shelf's
            // "Show all" page stacks a detail page over it exactly as one
            // opened from the Library tab stacks over that, so back from the
            // release lands on the grid rather than skipping past it. Every
            // place that reads `libraryShowAll` alongside `detail` favours
            // `detail` while both are set — see the AnimatedContent below.
            viewModel.openDetail(
                browseId = id,
                title = item.title,
                subtitle = item.subtitle,
                thumbnailUrl = item.thumbnailUrl,
            )
        }
    }
    // Takes a list so a single tap on an album/playlist header can queue the
    // whole thing — the permission dance only needs to happen once for the
    // batch, not once per track.
    //
    // [from] is what the list *is*, when it is a release rather than a
    // selection: an album or a playlist. It is recorded whole, so the Downloads
    // page can offer the thing that was tapped back rather than the forty rows
    // it decomposed into — see [Downloads.rememberCollection]. Null for a single
    // track, which is not a release however many of them are asked for one at a
    // time.
    val startDownload: (List<Song>, DownloadTarget?) -> Unit = { requested, from ->
        val saved = Downloads.saved.value
        // Already on disk, and already queued or running: neither needs asking
        // again. What's left is what a tap on "Download" actually means.
        //
        // The release's cover is stamped onto any row that hasn't got one, as a
        // last check before the tap becomes a file.
        //
        // An album page bills its artwork once, in the header — its track rows
        // carry no thumbnail at all, see [InnertubeParser.parseResponsiveListItem]
        // — and a row that reaches [MediaTagger.artworkFor] with a null url is a
        // track saved with no cover in the file and none in [SavedSongMetadata]
        // either, so nothing downstream can draw one afterwards.
        // `MainViewModel.withArtwork` normally fills those in as a page loads and
        // covers the usual route here; this is the backstop for a list that
        // reached this function some other way, and it is worth having precisely
        // because the failure is silent and permanent — the file is written
        // without a cover, and re-downloading adopts the untagged copy rather
        // than replacing it.
        val songs = requested
            .filter { it.videoId !in saved }
            .map { song ->
                val cover = from?.thumbnailUrl
                if (song.thumbnailUrl.isNullOrBlank() && !cover.isNullOrBlank()) {
                    song.copy(thumbnailUrl = cover)
                } else {
                    song
                }
            }
        // Asked here as well as inside [Downloads.enqueue] — not instead of it.
        // Enqueue is the invariant and has to refuse whoever calls it, including
        // the storage-permission continuation below, which resumes long enough
        // after this check for the connection to have changed under it. This is
        // the one place that knows the tap was for forty tracks and can say so
        // once, rather than leaving forty identical failed rows to be read.
        // A copy out of the song cache spends no data, so Wi-Fi only does not
        // refuse a batch that has one — [Downloads.enqueue] still refuses the
        // tracks in it that would need the network.
        val blocked = songs.isNotEmpty() && !AppSettings.downloadsAllowedNow &&
            songs.none { Downloads.servableFromCache(it.videoId) }
        if (songs.isNotEmpty() && !blocked) {
            val needsStorage = AppSettings.exportDownloads.value && DownloadStore.needsLegacyPermission() &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) != PackageManager.PERMISSION_GRANTED

            // Asked for here rather than at launch because here is where it means
            // something: a download is the first thing this app does that the user
            // is expected to walk away from.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            if (needsStorage) {
                downloadPending = songs
                downloadPendingFrom = from
                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                songs.forEach { Downloads.enqueue(context, it, from?.title) }
                if (from != null) Downloads.markRequested(from.id, songs.map { it.videoId })
            }
        }
        // Recorded for everything that was asked for, not just what still has to
        // be fetched: a release whose tracks are already on the device is still
        // that release, and the point of the record is to group them. Skipped
        // only when the whole batch was refused, since then there will be
        // nothing on disk for it to group.
        if (from != null && !blocked) {
            Downloads.rememberCollection(from, requested)
            // A collection cover is not part of any audio file. Cache the
            // header image separately so its Downloads card still has artwork
            // with no connection, then atomically replace the remote URL in
            // the persisted collection record.
            if (!from.thumbnailUrl.isNullOrBlank()) {
                scope.launch(Dispatchers.IO) {
                    MediaTagger.cacheArtwork(context.applicationContext, from.thumbnailUrl)
                        ?.let { Downloads.rememberCollectionArtwork(from.id, it) }
                }
            }
        }
        when {
            // The row's own icon reports a queued download, so a single tap
            // normally needs no toast — but a refused one leaves the row exactly
            // as it was, and a button that visibly does nothing is worse than a
            // long message. So this one is said whatever the count.
            blocked -> com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                context,
                context.getString(R.string.wifi_only_download_refusal),
                Toast.LENGTH_LONG,
                ToastGlyph.WIFI_OFF,
            ).show()
            requested.size > 1 -> {
                val message = if (songs.isEmpty()) {
                    context.getString(R.string.already_downloaded)
                } else {
                    context.resources.getQuantityString(
                        R.plurals.downloading_song_count,
                        songs.size,
                        songs.size,
                    )
                }
                val glyph = if (songs.isEmpty()) ToastGlyph.INFO else ToastGlyph.DOWNLOAD
                com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, message, Toast.LENGTH_SHORT, glyph).show()
            }
        }
    }
    // The Cached songs folder's download buttons. The song cache already holds
    // these tracks, so they are saved from its copy — no data spent, no
    // connection needed — rather than fetched afresh at the Download quality
    // setting. See [Downloads.preferCachedCopy]. The folder's own second line
    // ("YouTube · 4.2 MB") is the cache's, not the file's, and stays behind.
    val downloadFromCache: (List<Song>) -> Unit = { songs ->
        val cleaned = songs.map { it.copy(downloadFormat = null, localDateAddedSeconds = null) }
        Downloads.preferCachedCopy(cleaned.map { it.videoId })
        startDownload(cleaned, null)
    }
    val removedFromCacheMessage = stringResource(R.string.removed_from_cache)
    // Takes tracks out of the song cache — the folder's selection, or one
    // song's menu. The open folder re-reads itself off [AudioCache.contentsChanged].
    val removeFromCache: (List<Song>) -> Unit = { songs ->
        scope.launch {
            val removed = songs.sumOf { AudioCache.remove(it.videoId) }
            if (removed > 0) showQueueNotice(ToastGlyph.REMOVED, removedFromCacheMessage)
        }
    }
    /**
     * One track on its own, which is never a release.
     *
     * A track reached through AutoPlay or a radio queue often has no duration
     * string at all — YouTube's watch-queue rows don't always send
     * `lengthText` — while the player itself knows exactly how long the same
     * track runs once it has loaded. Backfilled from there when it's the song
     * on screen, so downloading it isn't handed a duration of zero and
     * silently skipped for lyrics — see [LyricsTag.forTrack].
     */
    val downloadSong: (Song) -> Unit = { song ->
        val withDuration = if (song.durationMillis() <= 0L &&
            player.song?.videoId == song.videoId && player.durationMs > 0L
        ) {
            song.copy(durationText = formatDurationText(player.durationMs))
        } else {
            song
        }
        startDownload(listOf(withDuration), null)
    }

    // Content padding leaves room for the frosted bar above and the tab bar
    // (plus mini player) below, so nothing is ever trapped under the glass.
    //
    // The top is measured off the bar rather than guessed at: the bar is pinned
    // under the status bar inset, and that inset varies by device and by window,
    // so a fixed number only ever lines up on the one device it was picked on.
    // See [topBarContentPadding].
    val listPadding = PaddingValues(
        top = topBarContentPadding(),
        // Room for the mini player only where there is one: not beside a docked player.
        bottom = if (player.song != null && !playerDocked) 210.dp else 140.dp,
    )

    // What colour the page currently under the bars is. The fades either end
    // of the screen are flat colour wherever their blur has least to say, so
    // handing them the theme's background puts a black band on a page that is
    // washed in an artwork's colour instead. Off a detail page this resolves
    // to the theme's background anyway, which is exactly right there.
    //
    // An artist page is coloured from Apple's art when it has some, so this has
    // to read the same source the page does or the bars stay the YouTube photo's
    // colour while the page beneath them has moved on.
    val appleArtVersion by AppleArtistArtRepository.updates.collectAsStateWithLifecycle()
    val detailApple = remember(detail?.title, detail?.type, appleArtVersion) {
        detail?.takeIf { it.type == BrowseType.ARTIST }
            ?.let { AppleArtistArtRepository.cached(it.title) }
    }
    val detailPalette = rememberArtworkPalette(
        imageUrl = detailApple?.heroUrl ?: detail?.thumbnailUrl,
        keyColors = detailApple?.keyColors(),
    )

    // One set of numbers for the cards, the page, the stories and the shared
    // picture, so they cannot disagree. Read while any of them is on screen —
    // which includes the Library tab, since the cards live at the top of it.
    // See [rememberReplayState].
    val replayOpen = showStats || showDialWrapped
    val (replay, setReplayPeriod) = rememberReplayState(replayOpen)

    // ---- The track in the player ----
    // Whatever started this track knew its title and its artwork, but rarely
    // which album or artist page it belongs to. Fill that in while the player
    // is actually up — when the sheet is raised, so playing an album from the
    // mini player still costs nothing. A tablet's split has it up always,
    // docked beside the pages: there its track is looked up too, or its menu's
    // Artist and Album would say there is no page for a song that has one.
    val playerShowing = showNowPlaying || playerDocked
    var links by remember { mutableStateOf<Song?>(null) }
    LaunchedEffect(player.song?.videoId, playerShowing) {
        links = null
        linksLoading = false
        if (!playerShowing) return@LaunchedEffect
        val current = player.song ?: return@LaunchedEffect
        if (current.albumId != null && current.artistId != null) return@LaunchedEffect
        linksLoading = true
        if (LocalLinks.keyOf(current) != null) {
            // A file of the listener's own has no YouTube id to ask after:
            // it is looked up instead, and its link is applied below.
            LocalLinks.resolve(current)
        } else {
            links = YtMusicRepository.trackLinks(current.videoId).getOrNull()
        }
        linksLoading = false
    }
    val playerSong = player.song?.let { playing ->
        // A device file opens its linked track's artist and album.
        val current = LocalLinks.keyOf(playing)?.let { localLinks[it] }?.let { playing.linkedTo(it) } ?: playing
        val extra = links?.takeIf { it.videoId == current.videoId } ?: return@let current
        current.copy(
            artistId = current.artistId ?: extra.artistId,
            albumId = current.albumId ?: extra.albumId,
            albumName = current.albumName ?: extra.albumName,
        )
    }
    // A music video plays as its song version: shown as that song from the
    // first frame when the song is already known, else with the last cover
    // held until it is. The same rule as the switch below this, which skips
    // a party, a video kept from the menu and one fixed to keep its audio.
    val shownTrack = com.sudhanshu.musicpaglu.ui.player.rememberShownTrack(
        playing = playerSong,
        autoSwitch = playerSong != null && playerSong.isVideo && !partyState.inParty &&
            playerSong.videoId != keepVideoId && playerSong.videoId != convertedVideoId &&
            !CanvasAudioFixes.keepsVideoAudio(playerSong.videoId),
    )
    // The three-dot menu snapshots the track into songActions when it's opened,
    // so a menu opened before the lookup above resolves would otherwise be
    // stuck without album/artist rows even after the ids come in. Keep it in
    // sync while it's showing this track.
    LaunchedEffect(playerSong) {
        if (playerSong != null && songActions?.videoId == playerSong.videoId) {
            songActions = playerSong
        }
    }

    // The next track's Canvas, looked up in the last seconds of this one
    // while the full player is open, so it is waiting on its turn. Not while
    // the player is closed: then nobody sees the clip, and the lookup (and
    // the clip it starts to load) costs network and decoder time for nothing.
    if (playerShowing) {
        com.sudhanshu.musicpaglu.ui.player.NextCanvasLookahead(
            position = player.position,
            durationMs = player.durationMs,
            next = player.queue.getOrNull(player.queueIndex + 1),
        )
    }
    // The song versions of music videos beside this track, found ahead of a skip.
    com.sudhanshu.musicpaglu.ui.player.SongVersionLookahead(
        next = player.queue.getOrNull(player.queueIndex + 1),
        previous = player.queue.getOrNull(player.queueIndex - 1),
        enabled = !partyState.inParty,
    )

    // The player's whole parameter list, kept apart from the sheet that
    // mounts it so the sheet's own setup reads on its own.
    val nowPlaying: @Composable (Song) -> Unit = { song ->
        val effectiveSong = optimisticVersionSong?.takeIf {
            it.videoId == convertedAudioId || it.videoId == convertedVideoId || it.videoId == keepVideoId ||
            it.videoId == YtMusicRepository.cachedAudioVersion(song.videoId)?.videoId ||
            it.videoId == YtMusicRepository.cachedVideoVersion(song.videoId)?.videoId
        } ?: shownTrack?.song?.takeIf { song.videoId == playerSong?.videoId } ?: song
        val displayedSong = activeRadioSeed
            ?.takeIf { (videoId, _) -> effectiveSong.radioName == null && videoId == effectiveSong.videoId }
            ?.let { (videoId, name) ->
                effectiveSong.copy(
                    radioName = name,
                    playbackSource = name,
                    playbackSourceType = PlaybackSourceType.SHARED_LINK,
                    playbackSourceId = videoId,
                )
            }
            ?: effectiveSong
        val playedBy = partyState
            .takeIf {
                it.inParty && it.playback.track?.videoId == displayedSong.videoId
            }
            ?.playback
            ?.let { playback ->
                playback.startedByName?.takeIf(String::isNotBlank)
                    ?: partyState.members.firstOrNull {
                        it.memberId == playback.startedBy
                    }?.displayName?.takeIf(String::isNotBlank)
            }
        // The YT Music layout's two rows of chips: the song's options under
        // its title, and the AutoPlay styles in the queue. The Apple Music
        // layout has neither, so nothing is made for it.
        val playerLayout by AppSettings.playerLayout.collectAsStateWithLifecycle()
        val ytMusicLayout = playerLayout.ytBased
        val quickActions = if (ytMusicLayout) {
            // A file matched to its song on YouTube Music is saved, shared,
            // rated and has its radio started as that song. It is still not
            // downloaded: it is on the device already.
            val twin = twinOf(song)
            val isFile = song.localUri != null
            // A YouTube Music song played from a file on the device (a lossless
            // copy found for it) is still that song: rated, shared and with
            // its radio, as a download is. Only a file with no song there is not.
            val onDevice = isFile && twin == null && !song.hasYouTubeId()
            val known = twin ?: song
            val downloaded = song.videoId in savedDownloads
            val deviceFile = song.videoId.startsWith("content:") || song.videoId.startsWith("file:")
            val downloadState = activeDownloads[song.videoId]
            PlayerQuickActions(
                onSave = {
                    if (onDevice) {
                        offlinePlaylistTarget = listOf(song)
                    } else {
                        // The track menu, opened straight onto its Add to playlist page.
                        viewModel.loadPlaylists()
                        menuFromPlayer = true
                        songMenuOrigin = null
                        MenuNav.songMenuAnchor = MenuAnchor.consume()
                        songMenuOnPlaylist = true
                        songActions = known
                    }
                },
                // A link needs a YouTube id, which a file on the device does not have.
                // A download is its song still, and is shared as that song.
                onShare = if ((!onDevice || downloaded) && known.videoId.isNotBlank()) {
                    {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${known.videoId}")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, known.title))
                    }
                } else {
                    null
                },
                // A downloaded song plays from its file, and still has its
                // chip: "Downloaded", and a tap asks to delete the file.
                // Played from its downloaded file, a song is still a YouTube
                // Music song: once its file is deleted the chip says Download
                // again. Only a file of the device's own (its id is the file's
                // address) has nothing to download.
                onDownload = if (!deviceFile || downloaded) {
                    { if (downloaded) confirmDeleteDownload = song else downloadSong(song) }
                } else {
                    null
                },
                downloaded = downloaded,
                downloadLongPressLabel = if (!downloaded && !deviceFile) context.getString(R.string.choose_download_source) else null,
                downloadProgress = when (downloadState) {
                    is com.sudhanshu.musicpaglu.download.DownloadState.Running -> downloadState.fraction
                    com.sudhanshu.musicpaglu.download.DownloadState.Queued -> 0f
                    else -> null
                },
                onRevealDownload = if (!downloaded && !deviceFile) {
                    // Not downloaded: held, the choice of which source it comes from.
                    if (downloadState == null) ({ com.sudhanshu.musicpaglu.ui.components.DownloadSourcePicker.open(song) }) else null
                } else if (downloaded) {
                    {
                        val saved = savedDownloads[song.videoId]
                        if (com.sudhanshu.musicpaglu.download.DownloadFolder.isPrivate(context, saved)) {
                            // Kept inside the app: no folder a file manager can show.
                            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.downloads_kept_private), Toast.LENGTH_SHORT, ToastGlyph.INFO).show()
                        } else {
                            val opened = com.sudhanshu.musicpaglu.download.DownloadFolder.open(context, saved)
                            if (!opened) {
                                com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.no_file_manager), Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                            }
                        }
                    }
                } else {
                    null
                },
                // The file itself: it goes on playing from the device, and
                // the station is its song's (see youtubeSeedFor).
                onStartRadio = if (!onDevice && known.videoId.isNotBlank()) {
                    {
                        // The chip shows the radio loading until it plays, or fails.
                        radioStarting = true
                        startRadioWith(song, false, null) { radioStarting = false }
                    }
                } else {
                    null
                },
                radioLoading = radioStarting,
                // As the menu's Dislike: a song that is playing when it is
                // disliked is skipped.
                onToggleDislike = if ((!onDevice || downloaded) && signedIn) {
                    {
                        val previousStatus = viewModel.toggleDislike(known.videoId)
                        if (
                            previousStatus != null &&
                            shouldSkipAfterDislike(
                                previousStatus = previousStatus,
                                // The file is what plays: it is skipped by its own id.
                                targetVideoId = song.videoId,
                                currentVideoId = player.song?.videoId,
                            )
                        ) {
                            controller?.seekToNextMediaItem()
                        }
                    }
                } else {
                    null
                },
            )
        } else {
            null
        }
        // A party's AutoPlay is shared, so a party has no styles to select.
        // In either layout of the player: the Apple Music layout's queue has the chips too.
        val stylesWanted = autoplayEnabled && !partyState.inParty
        val styleOffer by AutoplayStyles.offer.collectAsStateWithLifecycle()
        val chosenStyle by AutoplayStyles.chosen.collectAsStateWithLifecycle()
        // The song whose styles the queue asked for: they are read only then.
        var stylesAskedFor by remember { mutableStateOf<String?>(null) }
        // Each time the queue shows the chips' place: a look that came back
        // with no chips is asked again the next time, not left at none.
        var stylesAsks by remember { mutableIntStateOf(0) }
        LaunchedEffect(stylesAskedFor, stylesAsks, song.videoId, stylesWanted) {
            if (!stylesWanted) return@LaunchedEffect
            // Read a moment after the song starts, not only once the queue
            // shows their place: asked then, the AutoPlay line stood there
            // for as long as the request took before the chips came in.
            if (stylesAskedFor != song.videoId) kotlinx.coroutines.delay(1_500)
            AutoplayStyles.show(song)
        }
        // The chip just picked, while its songs are on their way.
        var styleLoading by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(styleLoading) {
            // Never for good, should an answer not come.
            if (styleLoading != null) {
                kotlinx.coroutines.delay(15_000)
                styleLoading = null
            }
        }
        // The last chips shown, held while the next song's are on their way
        // (or if it comes back with none): the queue keeps its chips from one
        // song to the next, rather than going back to the AutoPlay line.
        // The styles are the same few for every song, and the one selected
        // carries over.
        var heldStyles by remember { mutableStateOf(styleOffer?.styles.orEmpty()) }
        val ownStyles = styleOffer?.takeIf { it.songId == song.videoId }?.styles.orEmpty()
        androidx.compose.runtime.SideEffect { if (ownStyles.isNotEmpty()) heldStyles = ownStyles }
        val autoplayStyles = if (stylesWanted) {
            // Not for a podcast episode, whose AutoPlay has no styles.
            val styles = if (song.isEpisode) ownStyles else ownStyles.ifEmpty { heldStyles }
            PlayerAutoplayStyles(
                songId = song.videoId,
                chips = styles.map { AutoplayStyleChip(it.id, it.label) },
                selectedId = shownStyleId(chosenStyle, styles),
                onSelect = { id ->
                    controller?.setAutoplayStyle(id)?.let { answer ->
                        styleLoading = id
                        answer.addListener(
                            { if (styleLoading == id) styleLoading = null },
                            ContextCompat.getMainExecutor(context),
                        )
                    }
                },
                loadingId = styleLoading,
                onShown = {
                    stylesAskedFor = song.videoId
                    stylesAsks++
                },
            )
        } else {
            null
        }
        // Held on the badge under the seek bar: the sources that have the song,
        // as "Choose audio source" in the player's menu opens them.
        run {
            val playing = song
            val canChoose = playing.localUri == null &&
                com.sudhanshu.musicpaglu.data.sources.SourceRegistry.parseTrackKey(playing.videoId) == null &&
                !playing.isVideo &&
                com.sudhanshu.musicpaglu.data.sources.SourceRegistry.activeForPlayback()
                    .any { it.kind != com.sudhanshu.musicpaglu.data.sources.SourceKind.YOUTUBE }
            androidx.compose.runtime.SideEffect {
                com.sudhanshu.musicpaglu.ui.player.QualityLongPress.handler = if (canChoose) {
                    {
                        com.sudhanshu.musicpaglu.ui.components.SongFixRequests.open(
                            com.sudhanshu.musicpaglu.ui.components.SongFixRequests.Kind.SOURCE,
                            playing,
                        )
                    }
                } else {
                    null
                }
            }
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose { com.sudhanshu.musicpaglu.ui.player.QualityLongPress.handler = null }
            }
        }
        NowPlayingScreen(
            song = displayedSong,
            playedBy = playedBy,
            accountName = account?.name,
            quickActions = quickActions,
            autoplayStyles = autoplayStyles,
            windowWidth = playerWindowWidth,
            windowHeight = windowHeight,
            isPlaying = player.isPlaying,
            isLoading = playPauseBusy,
            position = player.position,
            durationMs = player.durationMs,
            audioVersionSwitching = switchingAudioVersion,
            songVersionPending = shownTrack?.versionPending == true && effectiveSong.videoId == song.videoId,
            qualityUpgraded = player.isQualityUpgraded,
            onPlayPause = {
                togglePlayPause()
            },
            onNext = { controller?.seekToNextMediaItem() },
            onPrevious = { controller?.seekToPrevious() },
            onBlockedControl = showHostOnlyNotice,
            onSeekFraction = { fraction ->
                controller?.let { player ->
                    // Read at the moment of the seek, not from the
                    // polled snapshot the screen draws with: a track
                    // change updates the current item before it updates
                    // the duration, so a fraction dropped seconds after
                    // a transition would otherwise be scaled by the
                    // previous song's length.
                    val duration = player.duration
                    if (duration > 0) {
                        player.seekTo(
                            (fraction * duration).toLong()
                                .coerceIn(0L, (duration - SEEK_END_GUARD_MS).coerceAtLeast(0L)),
                        )
                    }
                }
            },
            onSeek = { target ->
                controller?.let { player ->
                    // Clamped here rather than at each caller because
                    // not every caller can clamp. The scrubber's target
                    // is a fraction of the duration and cannot overrun,
                    // but a tapped lyric line seeks to a timestamp from
                    // whichever transcription matched on title, artist
                    // and duration — and a match against a slightly
                    // longer master puts every line late, so a tap near
                    // the end asks for a position past the end of this
                    // stream. Media3 answers that by clamping to the
                    // final millisecond, which ends the track and starts
                    // the next one: tapping the last line of a song
                    // skipped it.
                    val duration = player.duration
                    player.seekTo(
                        if (duration > 0) {
                            target.coerceIn(0L, (duration - SEEK_END_GUARD_MS).coerceAtLeast(0L))
                        } else {
                            target.coerceAtLeast(0L)
                        },
                    )
                }
            },
            queue = player.queue,
            queueIndex = player.queueIndex,
            hasPrevious = player.hasPrevious,
            hasNext = player.hasNext,
            repeatMode = player.repeatMode,
            shuffleEnabled = shuffleEnabled,
            autoplayEnabled = autoplayEnabled,
            signedIn = signedIn,
            likeStatus = likeStatusOf(song),
            onToggleLike = { toggleLikeOf(song) },
            // The service owns both the queue and the Shuffle state. Keeping
            // the toggle on that side prevents the UI from changing the icon
            // before its asynchronous reorder command has actually landed.
            onToggleShuffle = { controller?.toggleShuffle() },
            onCycleRepeat = {
                controller?.let {
                    val next = when (it.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    // Persist the new repeat mode so it survives app restarts.
                    AppSettings.setRepeatMode(next)
                    // Nothing else to do here: PlaybackService watches the
                    // repeat mode itself and takes AutoPlay's tracks out of
                    // the queue for the duration of repeat-all — and, unlike
                    // this screen, is still around to put them back when the
                    // loop ends.
                    it.repeatMode = next
                }
            },
            onToggleAutoplay = {
                // PlaybackService owns the setting and queue extension so
                // this path and the notification use exactly one loader.
                // The queue's spinner shows until the songs it loads are in.
                controller?.toggleAutoplay()?.let { answer ->
                    val loading = com.sudhanshu.musicpaglu.ui.player.QueueLoadingMore.loading
                    loading.value = true
                    answer.addListener({ loading.value = false }, ContextCompat.getMainExecutor(context))
                }
            },
            onJumpTo = { index ->
                controller?.let { c ->
                    QueueCoordinator.jumpToQueueItem(c, index)
                }
            },
            onRemoveFromQueue = { controller?.removeMediaItem(it) },
            onMoveInQueue = { from, to -> controller?.moveMediaItem(from, to) },
            onQueueDragActiveChange = { active -> controller?.setQueueDragActive(active) },
            // More AutoPlay songs at the end of the list. Not in a party: its
            // queue is the server's, and its AutoPlay is shared.
            // More of the album or playlist first, then AutoPlay's songs:
            // the service decides which the foot of the queue gets.
            onLoadMoreQueue = if (!partyState.inParty) {
                {
                    controller?.loadMoreAutoplay()?.let { answer ->
                        val loading = com.sudhanshu.musicpaglu.ui.player.QueueLoadingMore.loading
                        loading.value = true
                        answer.addListener({ loading.value = false }, ContextCompat.getMainExecutor(context))
                    }
                }
            } else {
                null
            },
            // The enriched copy, not player.song — otherwise the menu
            // hides the album and artist rows even once their browse
            // ids have been resolved.
            onOpenMenu = {
                menuFromPlayer = true
                songMenuOnPlaylist = false
                songMenuOrigin = null
                MenuNav.songMenuAnchor = MenuAnchor.consume()
                songActions = song
            },
            onOpenAlbum = { id ->
                leavePlayerForPage()
                stepOutOfOverlays()
                viewModel.openDetail(
                    id,
                    song.albumName ?: song.title,
                    song.artist,
                    song.thumbnailUrl,
                    BrowseType.ALBUM,
                )
            },
            // A credit with a channel id opens that channel straight away.
            // YouTube does not give one to every credited artist - on a two-artist
            // track it linked only the first, and neither the byline nor the
            // album header had the second - so the rest go by name, through a
            // lookup that opens a page only when the answer is that name
            // exactly. Otherwise nothing opens, which beats opening a stranger.
            //
            // No artwork: this track's cover isn't the artist's
            // picture, and the page fills its own in once loaded.
            onOpenArtist = { id, name ->
                leavePlayerForPage()
                // An episode's credit is its show: it opens the show's page,
                // not an artist of that name.
                if (song.isEpisode) {
                    scope.launch {
                        val showId = EpisodeShows.idOf(song)
                        if (showId != null) {
                            stepOutOfOverlays()
                            viewModel.openDetail(browseId = showId, title = name, subtitle = "", thumbnailUrl = null)
                        } else {
                            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.couldnt_find, name), Toast.LENGTH_SHORT, ToastGlyph.ERROR)
                                .show()
                        }
                    }
                } else if (id != null) {
                    stepOutOfOverlays()
                    viewModel.openDetail(
                        id,
                        name,
                        context.getString(R.string.artist),
                        null,
                        BrowseType.ARTIST,
                    )
                } else {
                    scope.launch {
                        val found = YtMusicRepository.findArtistPageId(name).getOrNull()
                        if (found != null) {
                            stepOutOfOverlays()
                            viewModel.openDetail(
                                found,
                                name,
                                context.getString(R.string.artist),
                                null,
                                BrowseType.ARTIST,
                            )
                        } else {
                            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                                context,
                                context.getString(R.string.couldnt_find, name),
                                Toast.LENGTH_SHORT,
                                ToastGlyph.ERROR,
                            ).show()
                        }
                    }
                }
            },
            onOpenPlaybackSource = openSource@{
                val sourceType = displayedSong.playbackSourceType ?: PlaybackSourceType.QUEUE
                val sourceTitle = displayedSong.playbackSource
                    ?: displayedSong.albumName
                    ?: queueLabel
                val sourceId = displayedSong.playbackSourceId

                // A context link is navigation, not another page stacked over
                // Now Playing. Clear the current route before restoring it.
                leavePlayerForPage()
                overlayReturn.forget()
                viewModel.clearDetail()
                showSettings = false
                showAccountScrobbling = false
                showSources = false
                showListenTogether = false
                showEqualizer = false
                settingsSubScreen = null
                showHistory = false
                showDiscord = false
                showSpotify = false
                libraryShowAll = null

                when (sourceType) {
                    PlaybackSourceType.BROWSE -> {
                        val id = sourceId ?: return@openSource
                        viewModel.closeMoodGenre()
                        viewModel.openDetail(id, sourceTitle)
                    }
                    PlaybackSourceType.HOME -> {
                        viewModel.closeMoodGenre()
                        selectedTab = TAB_HOME
                    }
                    PlaybackSourceType.SEARCH -> {
                        viewModel.closeMoodGenre()
                        selectedTab = TAB_SEARCH
                    }
                    PlaybackSourceType.HISTORY -> showHistory = true
                    // Played from a Stats chart: back to Stats.
                    PlaybackSourceType.REPLAY -> showStats = true
                    PlaybackSourceType.EXPLORE -> selectedTab = TAB_EXPLORE
                    PlaybackSourceType.SHARED_LINK -> {
                        val id = sourceId ?: return@openSource
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://music.youtube.com/watch?v=$id"),
                            ),
                        )
                    }
                    // Handled inside NowPlayingScreen by opening its queue.
                    PlaybackSourceType.QUEUE -> Unit
                }
            },
            lyrics = lyrics,
            lyricsSource = lyricsSource,
            lyricsProviderStates = lyricsProviderStates,
            onSelectLyricsProvider = viewModel::selectLyricsProvider,
            onSelectAutomaticLyrics = viewModel::selectAutomaticLyrics,
            preferWordSyncedLyrics = preferWordSyncedLyrics,
            onPreferWordSyncedLyricsChange = AppSettings::setPrioritizeSyllableSync,
            ignoreShortLyrics = ignoreShortLyrics,
            onIgnoreShortLyricsChange = AppSettings::setIgnoreShortLyrics,
            wordSyncedLyricsProviders = lyricsWordSyncedProviders,
            lyricsInstrumental = lyricsInstrumental,
            onToggleLyricsInstrumental = viewModel::toggleLyricsInstrumental,
            lyricsUnavailable = lyricsChecked && lyrics.isNullOrEmpty(),
            lyricsOffsetOpen = showLyricsOffset,
            onDismissLyricsOffset = { showLyricsOffset = false },
            onListenTogether = {
                // The player is a sheet over the page, so it has to come down
                // for the page to be read at all.
                dismissPlayer()
                showSettings = true
                showListenTogether = true
                listenTogetherFromPlayer = true
            },
            onClearQueue = {
                // Keep what's playing and context/autoplay; drop user-queued tracks.
                controller?.let { c ->
                    QueueCoordinator.clearUserQueue(c)
                }
            },
        )
    }

    // The playing song's one accent colour, for everything that wears it: see
    // [LocalNowPlayingTint]. Provided around the whole app rather than handed
    // down, so the library's own pages can pick it up the same way.
    val nowPlayingTint = rememberNowPlayingTint(player.song?.thumbnailUrl)
    // The playing song's two colours, kept in one place for the whole app (see SongPalette).
    com.sudhanshu.musicpaglu.ui.player.PublishSongPalette(
        player.song?.thumbnailUrl,
        AppSettings.reduceAnimation.collectAsStateWithLifecycle().value,
        songId = player.song?.videoId,
    )
    // The colour blobs behind the pages: the app's red, Spotify's green in the
    // Spotify library, YouTube's red in the YouTube Music one, or the playing
    // song's accent when Settings asks for that. The main blob is that one
    // accent, so it matches the logo and progress bars; the second colour is
    // the artwork's most common one.
    val ambientOn by CustomizationSettings.ambientBackground.collectAsStateWithLifecycle()
    val ambientFollowsArtwork by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val ambientStatic by CustomizationSettings.ambientStatic.collectAsStateWithLifecycle()
    val ambientSongTint = nowPlayingTint.takeIf { ambientOn && ambientFollowsArtwork && player.song != null }
    val ambientArtColors = if (ambientSongTint != null) {
        com.sudhanshu.musicpaglu.ui.player.rememberArtworkColors(player.song?.thumbnailUrl).colors
    } else {
        null
    }
    // The colours picked by hand in Settings, for when the app does not
    // match the playing song (or nothing plays).
    val pickedPrimary by CustomizationSettings.appColorPrimary.collectAsStateWithLifecycle()
    val pickedSecondary by CustomizationSettings.appColorSecondary.collectAsStateWithLifecycle()
    val appPrimary = pickedPrimary?.let { Color(it) } ?: AmbientAppColor
    val vibrantTheme = AppSettings.themeMode.collectAsStateWithLifecycle().value == ThemeMode.VIBRANT
    // The Vibrant theme's accent: the playing song's, or the app's colour.
    val vibrantAccent = nowPlayingTint.takeIf { ambientFollowsArtwork && player.song != null } ?: appPrimary
    androidx.compose.runtime.SideEffect { com.sudhanshu.musicpaglu.ui.theme.VibrantColors.accent = vibrantAccent }
    val ambientPrimary = when {
        showSpotify -> AmbientSpotifyColor
        detail?.browseId == YT_MUSIC_LIBRARY_BROWSE_ID -> AmbientYouTubeColor
        vibrantTheme -> vibrantAccent
        ambientSongTint != null -> ambientSongTint
        else -> appPrimary
    }
    val ambientSecondary = when {
        // The Vibrant theme: the accent again, a little brighter. A second
        // colour picked by hand stands in when the app does not match the song.
        vibrantTheme && ambientPrimary == vibrantAccent ->
            pickedSecondary?.takeIf { vibrantAccent == appPrimary }?.let { Color(it) }
                ?: com.sudhanshu.musicpaglu.ui.theme.vibrantBrighter(vibrantAccent)
        ambientPrimary == ambientSongTint && !ambientArtColors.isNullOrEmpty() -> ambientArtColors[0]
        ambientPrimary == appPrimary && pickedSecondary != null -> Color(pickedSecondary!!)
        else -> ambientCompanion(ambientPrimary)
    }
    // A colour picked by hand is drawn as it was picked. The Vibrant theme's
    // two are brighter than the usual: the first by 15% and 15% again
    // (1.3225), the second by 20% and then 30% (1.56).
    val vibrantBlobs = vibrantTheme && ambientPrimary == vibrantAccent
    val blobPrimary = if (vibrantBlobs) com.sudhanshu.musicpaglu.ui.theme.vibrantBlob(ambientPrimary, 0.3225f) else ambientPrimary
    val blobSecondary = if (vibrantBlobs) com.sudhanshu.musicpaglu.ui.theme.vibrantBlob(ambientSecondary, 0.56f) else ambientSecondary
    val ambientExact = vibrantBlobs || (ambientPrimary == appPrimary && pickedPrimary != null)
    // Not matching the song: the Dial mark wears the app's own colour too.
    val logoTint = appPrimary.takeUnless { ambientFollowsArtwork }
    val reduceAnimationSetting by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val ambientBlobs = if (ambientOn) {
        // Held still under the open player, as Home's artwork is: each step
        // redraws the page and the blurred bars over it, for nobody.
        rememberAmbientBlobs(
            blobPrimary,
            blobSecondary,
            animate = !reduceAnimationSetting && !ambientStatic && !showNowPlaying && appForeground,
            exact = ambientExact,
        )
    } else {
        null
    }

    // How far the back swipe has taken a pushed page toward closing, 0 to 1.
    val detailBackProgress = remember { Animatable(0f) }
    // The bars' page colour follows the back swipe too (see PageChromeAccent).
    androidx.compose.runtime.SideEffect { com.sudhanshu.musicpaglu.ui.components.PageChromeAccent.backProgress = { detailBackProgress.value } }
    // Which of Home's pages holds the middle of the screen: the speed dial,
    // the artists' dial, or the sections below them. It names the title beside
    // the logo, and on either dial the miniplayer stays in full view (the bar
    // doesn't fold away until the list is scrolled on past them).
    val homePage by remember {
        derivedStateOf {
            val layout = homeListState.layoutInfo
            val middle = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            val artists = layout.visibleItemsInfo.firstOrNull { it.key == ARTIST_DIAL_PAGE_KEY }
            val dial = layout.visibleItemsInfo.firstOrNull { it.key in SPEED_DIAL_PAGE_KEYS }
            when {
                artists != null && artists.offset <= middle && artists.offset + artists.size > middle ->
                    HomePage.ARTISTS
                // Judged by the dial itself rather than by index: with the
                // artists' dial off, index 1 is Explore's first shelf, and the
                // title stayed "Dial" over it.
                dial != null -> if (dial.offset + dial.size > middle) HomePage.DIAL else HomePage.EXPLORE
                // Read here rather than collected: turning the dials off changes
                // the list, which runs this again.
                CustomizationSettings.speedDials.value &&
                    homeListState.firstVisibleItemIndex <= 1 && (artists == null || artists.offset > middle) ->
                    HomePage.DIAL
                else -> HomePage.EXPLORE
            }
        }
    }
    // The Podcasts page's dial holds the bar open the same way.
    val dialShowing = (
        (homePage != HomePage.EXPLORE && selectedTab == TAB_HOME) ||
            (selectedTab == TAB_PODCASTS && PodcastsTab.dialShowing)
        ) && detail == null && selectedMoodGenre == null && libraryShowAll == null && !showSettings
    LaunchedEffect(dialShowing, navBarScroll) { navBarScroll.holdExpanded = dialShowing }
    // For the frame log: the bar changes its form as a scroll starts, and
    // the log shows which of a swipe's first frames that fell in. Read as a
    // flow, so the change recomposes nothing here.
    LaunchedEffect(navBarScroll) {
        androidx.compose.runtime.snapshotFlow { navBarScroll.isInline }.collect { inline ->
            com.sudhanshu.musicpaglu.ui.performance.FrameLog.mark(if (inline) "bar small" else "bar full")
        }
    }
    // The system splash stays up until Home has something to show (or,
    // starting on another page, for a moment). See LaunchGate.
    var splashTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SPLASH_MAX_MS)
        splashTimedOut = true
    }
    // The dial's first page of artwork, fetched into memory while the splash is
    // up so the tiles are already filled in when it lifts.
    var dialArtReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!CustomizationSettings.speedDials.value) {
            dialArtReady = true
            return@LaunchedEffect
        }
        val firstPage = CustomizationSettings.buildSpeedDial(
            CustomizationSettings.speedDialPins.value,
            listOf(HomeShelf(CustomizationSettings.SPEED_DIAL_TITLE, CustomizationSettings.lastSpeedDial.value)),
        ).take(3 * CustomizationSettings.speedDialRows.value)
        val loader = coil3.SingletonImageLoader.get(context)
        kotlinx.coroutines.withTimeoutOrNull(DIAL_ART_WAIT_MS) {
            kotlinx.coroutines.coroutineScope {
                firstPage.forEach { item ->
                    launch { loader.execute(speedDialArtRequest(context, item.thumbnailUrl)) }
                }
            }
        }
        dialArtReady = true
    }
    val splashReady = startTab != TAB_HOME || splashTimedOut ||
        (arrangedHomeState !is UiState.Loading && dialArtReady)
    // Lets the system splash go once the app is ready, and not before its
    // animation has played through.
    LaunchedEffect(splashReady) {
        if (!splashReady) return@LaunchedEffect
        val shown = android.os.SystemClock.uptimeMillis() - LaunchGate.createdAt
        delay((LaunchGate.ANIMATION_MS - shown).coerceAtLeast(0L))
        LaunchGate.open = true
        SpeedDialIntro.canStart = true
    }
    // The page chrome's accent while the ambient background is on in a colour
    // of its own (the app's or a library's brand): the blobs' colour, so the
    // progress bar and buttons match the wash behind them. While the blobs
    // follow the song they already are its accent, so nothing overrides it.
    val ambientAccent = rememberAmbientAccent(ambientPrimary, on = ambientOn && ambientPrimary != ambientSongTint)
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
    // The split, as the pages half below reads it: one value, not four (see [PagesSplit]).
    val pagesSplit = com.sudhanshu.musicpaglu.ui.tablet.PagesSplit(
        docked = playerDocked,
        lane = dockLaneWidth,
        pagesWidth = pagesWidth,
        backdropShown = !showNowPlaying && !(playerDocked && playerFullShown),
    )
    // Provided twice, around each half of the app, not once around all of it.
    // A provider's content is a lambda, compiled to one method taking every
    // local of BitChordApp it reads as an argument; around the whole app that
    // came to 257 argument slots, past the JVM's 255, and MainActivityKt no
    // longer loaded in unit tests; the same builds crashed at launch. Each half reads far
    // fewer (MainActivityClassSizeTest keeps watch). If it comes back, split
    // again rather than unwrap: inlined into BitChordApp, the body passes the
    // JVM's 64KB per-method code limit. The bodies keep their old indent.
    CompositionLocalProvider(
        LocalNowPlayingTint provides nowPlayingTint,
        LocalAmbientAccent provides ambientAccent,
        com.sudhanshu.musicpaglu.ui.components.LocalLogoTint provides logoTint,
        // The faint accent in the dial tiles' Edge and Glass rims: the app's
        // colour, as the background's is (the song's, the one picked, or Vibrant's).
        com.sudhanshu.musicpaglu.ui.components.LocalDialTileAccent provides blobPrimary,
    ) {
        // A pushed album/artist/playlist page replaces the tab content but
        // leaves the tab bar and mini player in place.
        // Predictive: while the back swipe is held the page blurs and fades,
        // and letting go closes it; cancelling brings it back into focus.
        PredictiveBackHandler(
            enabled = detail != null && !showSettings && !showAccountScrobbling && !showSources && !showListenTogether &&
                !showEqualizer,
        ) { events ->
            // A page the player opened: the swipe pulls the player up from the mini
            // player instead of blurring the page, and letting go finishes it.
            val toPlayer = playerReturnPending && detailStack.size == playerReturnDepth + 1 && !reducePlayerMotion
            var committed = false
            try {
                events.collect { event ->
                    if (toPlayer) {
                        playerSheetMotion.revealProgress(event.progress)
                    } else {
                        detailBackProgress.snapTo(event.progress)
                    }
                }
                committed = true
                if (toPlayer) {
                    playerReturnPending = false
                    playerReturnSawPage = false
                    viewModel.closeDetail()
                    playerSheetMotion.revealCommit()
                } else {
                    closeDetailPage()
                    kotlinx.coroutines.withContext(NonCancellable) { detailBackProgress.animateTo(0f, tween(220)) }
                }
            } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                if (!committed) {
                    if (toPlayer) {
                        playerSheetMotion.revealCancel()
                    } else {
                        kotlinx.coroutines.withContext(NonCancellable) {
                            detailBackProgress.animateTo(0f, tween(180))
                        }
                    }
                }
                throw cancelled
            }
        }
        BackHandler(enabled = selectedMoodGenre != null && detail == null && !showSettings) {
            viewModel.closeMoodGenre()
        }
        BackHandler(enabled = showDiscord) {
            showDiscord = false
        }
        BackHandler(enabled = showSpotify && detail == null) {
            showSpotify = false
        }
        BackHandler(enabled = showAccountScrobbling && !showDiscord && !showSpotify) {
            showAccountScrobbling = false
            if (settingsSubScreen == "account_scrobbling") settingsSubScreen = null
        }
        BackHandler(enabled = showSources) {
            showSources = false
            if (settingsSubScreen == "sources") settingsSubScreen = null
        }
        BackHandler(enabled = showListenTogether, onBack = closeListenTogether)
        BackHandler(enabled = showEqualizer) {
            showEqualizer = false
            if (settingsSubScreen == "equalizer") settingsSubScreen = null
        }
        // One back step out of Settings, or out of any tab but Home, lands on
        // Home rather than exiting — only Home itself hands back to the system,
        // which is what actually closes/minimizes the app.
        //
        // Predictive, as a release page is: the swipe softens Settings with
        // the same blur and fade, and letting go short brings it back.
        SettingsPredictiveBack(
            enabled = showSettings && !showSpotify && !showAccountScrobbling && !showSources && !showListenTogether && !showEqualizer,
            progress = detailBackProgress,
        ) {
            // Back to the screen it was opened over, whichever tab that was.
            showSettings = false
        }
        // After Settings' own, so it is asked first: back leaves the page, not Settings.
        BackHandler(enabled = settingsSubScreen == LIBRARY_DUPLICATES_SCREEN) { settingsSubScreen = null }
        // A category's page steps back to Settings' main page, not out of Settings.
        // Blurred only under "reduce animation": otherwise the page slides back
        // off to the right under the finger, as it slid in — see `libraryBack`.
        SettingsPredictiveBack(
            enabled = reduceAnimationSetting && showSettings && settingsPageSection != null && settingsSubScreen == null &&
                !showSpotify && !showAccountScrobbling && !showSources && !showListenTogether &&
                !showEqualizer,
            progress = detailBackProgress,
        ) { MenuNav.settingsSection = null }
        // Settings opens at the top of its main page each time.
        LaunchedEffect(showSettings) {
            if (!showSettings) MenuNav.settingsMainScroll.scrollTo(0)
        }
        BackHandler(
            enabled = detail == null && !showSettings && !showAccountScrobbling && !showSpotify &&
                !showSources && !showListenTogether && !showEqualizer && selectedMoodGenre == null &&
                selectedTab != startTab,
        ) {
            selectedTab = startTab
        }
        // The Playlists page, off the bar, opened under the Library: back is the Library.
        BackHandler(
            enabled = detail == null && !showSettings && !showAccountScrobbling && !showSpotify &&
                !showSources && !showListenTogether && !showEqualizer && !showStats &&
                selectedMoodGenre == null && libraryShowAll == null &&
                com.sudhanshu.musicpaglu.ui.components.NavParent.playlistsUnderLibrary(selectedTab, barPages, TAB_PLAYLISTS),
        ) {
            selectedTab = TAB_LIBRARY
        }
        // The Playlists page filtered to one service: back is all of its playlists first.
        BackHandler(
            enabled = detail == null && !showSettings && !showAccountScrobbling && !showSpotify &&
                !showSources && !showListenTogether && !showEqualizer && !showStats &&
                selectedMoodGenre == null && libraryShowAll == null && selectedTab == TAB_PLAYLISTS &&
                com.sudhanshu.musicpaglu.ui.components.PlaylistsSource.isFiltered,
        ) {
            com.sudhanshu.musicpaglu.ui.components.PlaylistsSource.reset()
        }
        BackHandler(enabled = showUpdateDialog) { showUpdateDialog = false }
        BackHandler(enabled = showListenBrainzLogin) { showListenBrainzLogin = false }
        BackHandler(enabled = showLastfmLogin) { showLastfmLogin = false }
        BackHandler(enabled = discordDialog != null) { discordDialog = null }
        BackHandler(enabled = editingSource != null) { editingSource = null }
        BackHandler(enabled = editingPartyServer) { editingPartyServer = false }
        BackHandler(enabled = editingSignatureApi) { editingSignatureApi = false }
        BackHandler(enabled = showHistory) { showHistory = false }
        // Disabled while a detail page is open over the grid: that one's own
        // BackHandler below has to close first, or back would skip past it
        // straight to Library. See [onLibraryItemClick].
        BackHandler(enabled = libraryShowAll != null && detail == null) { libraryShowAll = null }
        BackHandler(enabled = detailActiveShelf != null) { detailActiveShelf = null }
        // Last, so it beats the handlers of whatever page Stats was opened
        // over; off while Replay or Settings is up over it, so those close
        // first and land back here.
        // Not under a page opened from it (an artist, an album), a story or
        // the share sheet: those close first and land back on Stats.
        BackHandler(
            enabled = showStats && detail == null && !showDialWrapped && !showSettings && settingsSubScreen == null,
        ) {
            showStats = false
        }
    }
    CompositionLocalProvider(
        LocalNowPlayingTint provides nowPlayingTint,
        LocalAmbientAccent provides ambientAccent,
        com.sudhanshu.musicpaglu.ui.components.LocalLogoTint provides logoTint,
        com.sudhanshu.musicpaglu.ui.components.LocalDialTileAccent provides blobPrimary,
    ) {
        // On a tablet the page and the player stand side by side rather than
        // one over the other: everything a phone stacks in a single column —
        // the feed, the frosted bars, the tab row — becomes the left half of
        // a row, and the player is the right. Off a tablet the row has the
        // one child it always had and changes nothing.
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                // The page on screen, by the key the pages below swap on.
                // The Library's own collections, for the picked library: the
                // account's playlists and saved shelves on YouTube Music's side,
                // the releases downloaded whole and the app's own playlists on
                // the device's.
                val libraryShelves = (libraryState.withCustomCovers(customCovers) as? UiState.Success)
                    ?.data?.shelves.orEmpty()
                val libraryDeviceCards = (libraryDeviceItems(downloadedReleases) + localPlaylistItems)
                    .withCustomCovers(customCovers)
                val libraryPlaylists = HomeShelf(
                    YtMusicRepository.PLAYLISTS_SHELF,
                    com.sudhanshu.musicpaglu.ui.screens.libraryPlaylistItems(
                        source = librarySource,
                        youTube = com.sudhanshu.musicpaglu.ui.screens.musicPlaylists(libraryShelves),
                        device = libraryDeviceCards,
                    ),
                )
                // The Library page's hand: dealt for the picked library once its
                // songs are in, and dealt again only when a pull asks for it, or
                // the library or the account changes. Coming back to the page
                // shows the same six it showed last time. Reading the songs for
                // it also has them in hand before the Songs, Artists and Albums
                // pages are first opened.
                val libraryFeedLabels = rememberLibraryFeedLabels()
                val currentLibraryDeviceCards by rememberUpdatedState(libraryDeviceCards)
                val currentCustomCovers by rememberUpdatedState(customCovers)
                LaunchedEffect(librarySource, signedIn, libraryDeals) {
                    val source = librarySource
                    if (libraryFeed?.source != source) libraryFeed = null
                    // The six cards kept from the last run stand until this deal is in.
                    if (libraryFeed == null) viewModel.loadLibraryTop(source)
                    // The deal reads the whole library: every page of the
                    // account's songs and the device's files. It waits until
                    // the Library is opened, so a session that never opens it
                    // never pages through the whole account; and it never
                    // shares the first seconds with Home.
                    if (libraryFeed == null) {
                        androidx.compose.runtime.snapshotFlow {
                            selectedTab == TAB_LIBRARY || selectedTab == TAB_PLAYLISTS
                        }.first { it }
                    }
                    val topOwner = viewModel.libraryTopOwner()
                    try {
                        coroutineScope {
                            val songs = async {
                                withTimeoutOrNull(LIBRARY_DEAL_WAIT_MS) {
                                    suspendCancellableCoroutine<List<Song>> { continuation ->
                                        viewModel.collectSongs(source.browseId) { result ->
                                            continuation.resumeWith(Result.success(result.getOrDefault(emptyList())))
                                        }
                                    }
                                }.orEmpty()
                            }
                            val ytShelves = async {
                                if (!source.hasYouTube || !signedIn) return@async emptyList<HomeShelf>()
                                val state = withTimeoutOrNull(LIBRARY_DEAL_WAIT_MS) {
                                    viewModel.library.first { it !is UiState.Loading }
                                }
                                (state?.withCustomCovers(currentCustomCovers) as? UiState.Success)
                                    ?.data?.shelves.orEmpty()
                            }
                            // YouTube Music's own rows, minus the two dials Home
                            // builds out of its feed.
                            val homeShelves = async {
                                if (!source.hasYouTube) return@async emptyList<HomeShelf>()
                                val state = withTimeoutOrNull(LIBRARY_DEAL_WAIT_MS) {
                                    viewModel.home.first { it !is UiState.Loading }
                                }
                                (state as? UiState.Success)?.data.orEmpty().filterNot { shelf ->
                                    shelf.title.equals(CustomizationSettings.SPEED_DIAL_TITLE, ignoreCase = true) ||
                                        shelf.title.equals(ARTIST_DIAL_SHELF_TITLE, ignoreCase = true)
                                }
                            }
                            if (source.hasYouTube) {
                                // The 6 header cards only need listening stats,
                                // ytShelves, device cards, and (for ALL) fast
                                // local device files — never the full paged
                                // YouTube Music song list. Deal the header and
                                // home rows as soon as those are ready, then
                                // attach "Recently added" once collectSongs
                                // finishes in the background.
                                val quickLocalSongs = if (source == LibrarySource.ALL) {
                                    withTimeoutOrNull(LIBRARY_DEAL_WAIT_MS) {
                                        suspendCancellableCoroutine<List<Song>> { continuation ->
                                            viewModel.collectSongs(com.sudhanshu.musicpaglu.ui.screens.LOCAL_LIBRARY_BROWSE_ID) { result ->
                                                continuation.resumeWith(Result.success(result.getOrDefault(emptyList())))
                                            }
                                        }
                                    }.orEmpty()
                                } else {
                                    emptyList()
                                }
                                val initial = dealLibraryFeed(
                                    source = source,
                                    songs = quickLocalSongs,
                                    ytShelves = ytShelves.await(),
                                    deviceItems = currentLibraryDeviceCards,
                                    homeShelves = homeShelves.await(),
                                    labels = libraryFeedLabels,
                                    random = kotlin.random.Random(System.nanoTime()),
                                )
                                libraryFeed = initial
                                libraryRedealing = false
                                viewModel.saveLibraryTop(topOwner, initial)
                                val allSongs = songs.await()
                                if (allSongs.isNotEmpty()) {
                                    libraryFeed = initial.withRecentlyAdded(allSongs, libraryFeedLabels.recentlyAdded)
                                }
                            } else {
                                libraryFeed = dealLibraryFeed(
                                    source = source,
                                    songs = songs.await(),
                                    ytShelves = ytShelves.await(),
                                    deviceItems = currentLibraryDeviceCards,
                                    homeShelves = homeShelves.await(),
                                    labels = libraryFeedLabels,
                                    random = kotlin.random.Random(System.nanoTime()),
                                ).also { viewModel.saveLibraryTop(topOwner, it) }
                            }
                        }
                    } finally {
                        libraryRedealing = false
                    }
                }
                // The page a given set of these would put on screen. Asked of
                // the state as it stands for [pageKey], and of the state one
                // back step would leave for the predictive back below, which
                // has to show that page before the step is taken.
                fun pageKeyFor(
                    top: DetailPage? = detail,
                    spotify: Boolean = showSpotify,
                    showAll: HomeShelf? = libraryShowAll,
                    history: Boolean = showHistory,
                    mood: MoodGenre? = selectedMoodGenre,
                    stats: Boolean = showStats,
                ): String = when {
                    // Over everything it was opened on, under the Replay and
                    // Settings it can open in turn, and under an artist or
                    // album opened from it (back from which lands on Stats).
                    stats && top == null && !showSettings && settingsSubScreen == null -> "stats"
                    spotify && top == null -> "spotify"
                    showDiscord -> "discord"
                    history -> "history"
                    // `&& top == null`: a card opened from the grid
                    // stacks a detail page over it exactly as one opened
                    // from the Library tab does — see
                    // [onLibraryItemClick] — so with both set this must
                    // give way to the `top != null` branch below it
                    // rather than keep showing the grid underneath.
                    showAll != null && top == null -> "library_show_all"
                    // When a sub-screen overlay is active, keep SettingsSheet
                    // mounted so its scroll position survives.  The overlay is
                    // rendered below the AnimatedContent block.
                    //
                    // Sources is the exception: a page of its own in the
                    // transition, so it slides in from Settings' main page as a
                    // category does, over the ambient colour rather than an
                    // opaque sheet, and swipes back the same way. Account &
                    // integrations and Listen together are pages the same way.
                    settingsSubScreen == "sources" && showSources -> "sources"
                    settingsSubScreen == "account_scrobbling" && showAccountScrobbling -> "account_scrobbling"
                    settingsSubScreen == "listen_together" && showListenTogether -> "listen_together"
                    settingsSubScreen != null -> MenuNav.settingsPageKey(settingsTwoPane)
                    showAccountScrobbling -> "account_scrobbling"
                    showSources -> "sources"
                    showListenTogether -> "listen_together"
                    showEqualizer -> "equalizer"
                    // Above Replay, not below it. The top bar's account
                    // button sets `showSettings` from every page including
                    // this one, so with Replay winning the tie the button
                    // was live, hit, and changed nothing on screen.
                    showSettings -> MenuNav.settingsPageKey(settingsTwoPane)
                    top != null -> top.browseId
                    // A mood or genre's playlists: a page of its own, for it
                    // to grow out of its card on Explore and shrink back in.
                    mood != null && selectedTab == TAB_EXPLORE -> moodPageKey(mood)
                    else -> "$TAB_KEY$selectedTab"
                }
                val pageKey = pageKeyFor()
                // Named for the frame times a log session keeps.
                androidx.compose.runtime.SideEffect {
                    com.sudhanshu.musicpaglu.ui.performance.FrameLog.page = if (showNowPlaying) "player" else pageKey
                }
                // The tab each page was last up on, for the transition to tell
                // a page left for another tab from one stepped back out of.
                val tabOfPage = remember { HashMap<String, Int>() }
                tabOfPage[pageKey] = selectedTab
                // Leaving for a tab's own page from a page on another tab: a
                // tab itself, or anything opened on it (an album in the
                // Library, a mood on Explore, Settings).
                val changesTab: (String, String) -> Boolean = { from, to ->
                    to.startsWith(TAB_KEY) && tabOfPage[from].let { it != null && "$TAB_KEY$it" != to }
                }
                // What a tile or card tapped now opens its page from.
                androidx.compose.runtime.SideEffect { DialLaunch.page = pageKey }
                // Settings itself, with nothing of its own pushed over it.
                val settingsRoot = pageKey == "settings" && settingsSubScreen == null &&
                    !showDiscord && !showSpotify
                // How deep into the Library tab's own pages this one is: the
                // tab itself, then what its menu opens (Playlists, Spotify, a
                // library's Songs / Artists / Albums, the song history), then
                // whatever those open in turn. Null off that tab, or for the
                // overlays that open over any page. Pages with a depth slide
                // in and out sideways, and swipe back with predictive back.
                // The Playlists page off the bar is one of the Library's pages,
                // a step in from it (see [NavParent]).
                val playlistsUnder = com.sudhanshu.musicpaglu.ui.components.NavParent.playlistsUnderLibrary(selectedTab, barPages, TAB_PLAYLISTS)
                val libraryDepth: Int? = when {
                    selectedTab != TAB_LIBRARY && !playlistsUnder || selectedMoodGenre != null -> null
                    pageKey == "$TAB_KEY$TAB_LIBRARY" -> 0
                    pageKey == "$TAB_KEY$TAB_PLAYLISTS" -> 1
                    pageKey == "library_show_all" || pageKey == "spotify" || pageKey == "history" ->
                        if (playlistsUnder) 2 else 1
                    detail != null && pageKey == detail.browseId ->
                        1 + detailStack.size + (if (libraryShowAll != null || showSpotify) 1 else 0) + if (playlistsUnder) 1 else 0
                    else -> null
                }
                // Remembered by page, for the transition to compare the page
                // leaving with the one arriving. Forgotten off the tab, so the
                // same album opened from Home later fades in as it always has.
                val libraryDepths = remember { HashMap<String, Int>() }
                if (libraryDepth != null) libraryDepths[pageKey] = libraryDepth else libraryDepths.remove(pageKey)
                // What one back step from a Library page shows, and the step.
                // A page opened from a dial tile or a card, with the page it
                // was opened from straight under it: the swipe runs its close,
                // shrinking it back toward its tile as the finger goes, in
                // place of the blur the other pages get.
                val launchBack: Pair<String, () -> Unit>? = DialLaunch.origin
                    ?.takeIf { !reduceAnimationSetting && it.key == pageKey && detailActiveShelf == null }
                    ?.let { launch ->
                        when {
                            detail != null && pageKey == detail.browseId ->
                                pageKeyFor(top = detailStack.getOrNull(detailStack.size - 2)) to
                                    { closeDetailPage(); Unit }
                            detail == null && pageKey.startsWith(MOOD_PAGE_KEY) ->
                                pageKeyFor(mood = null) to { viewModel.closeMoodGenre(); Unit }
                            else -> null
                        }?.takeIf { it.first == launch.parent }
                    }
                val dialBack = launchBack != null
                // A Settings category's page, with nothing laid over it: the swipe
                // slides it back off to the right with the main page coming in
                // from the left, the reverse of how it was opened.
                val settingsCategoryBack = !reduceAnimationSetting && showSettings &&
                    settingsSubScreen == null && pageKey.startsWith(SETTINGS_SECTION_KEY_PREFIX)
                // Sources, opened off Settings' main page, steps back to it the
                // same way — unless one of its editors is up, whose own back
                // closes first.
                val sourcesBack = !reduceAnimationSetting && showSettings &&
                    pageKey == "sources" && settingsPageSection == null &&
                    editingSource == null && !showWebDavEditor && !showSmbEditor && !confirmJioSaavn
                // Account & integrations and Listen together, the same, unless
                // one of their own sign-ins, pickers or editors is up.
                val accountBack = !reduceAnimationSetting && showSettings &&
                    pageKey == "account_scrobbling" && settingsSubScreen == "account_scrobbling" &&
                    settingsPageSection == null && !showListenBrainzLogin && !showLastfmLogin &&
                    !showAccountSelector
                val listenTogetherBack = !reduceAnimationSetting && showSettings &&
                    pageKey == "listen_together" && settingsSubScreen == "listen_together" &&
                    settingsPageSection == null && !listenTogetherFromPlayer && !editingPartyServer
                // Settings itself, opened over a tab with nothing else on it: the swipe
                // fades it out (and blurs it) over the tab it was opened from, which
                // is there under it, rather than only softening it over the colours.
                val settingsRootBack = !reduceAnimationSetting && settingsRoot && detail == null &&
                    !showStats && !showDiscord && !showHistory && !showSpotify && libraryShowAll == null &&
                    selectedMoodGenre == null && !showAccountScrobbling && !showSources &&
                    !showListenTogether && !showEqualizer
                // Stats, Replay, and a page opened from Stats: the swipe slides
                // the page off and the one under it in, as Library's do.
                val statsBack = !reduceAnimationSetting && showStats && detail == null && !showDialWrapped &&
                    !showSettings && settingsSubScreen == null && pageKey == "stats"
                val statsDetailBack = !reduceAnimationSetting && showStats && detail != null && !showSettings && settingsSubScreen == null && detailActiveShelf == null
                val libraryBack: Pair<String, () -> Unit>? = when {
                    statsDetailBack -> pageKeyFor(top = detailStack.getOrNull(detailStack.size - 2)) to
                        { closeDetailPage(); Unit }
                    statsBack -> pageKeyFor(stats = false) to { showStats = false }
                    settingsRootBack -> "$TAB_KEY$selectedTab" to { showSettings = false }
                    settingsCategoryBack -> "settings" to { MenuNav.settingsSection = null }
                    sourcesBack -> "settings" to {
                        showSources = false
                        settingsSubScreen = null
                    }
                    accountBack -> "settings" to {
                        showAccountScrobbling = false
                        settingsSubScreen = null
                    }
                    listenTogetherBack -> "settings" to {
                        showListenTogether = false
                        settingsSubScreen = null
                    }
                    launchBack != null -> launchBack
                    libraryDepth == null || libraryDepth == 0 || detailActiveShelf != null -> null
                    pageKey == "history" -> pageKeyFor(history = false) to { showHistory = false }
                    pageKey == "spotify" -> pageKeyFor(spotify = false) to { showSpotify = false }
                    pageKey == "library_show_all" -> pageKeyFor(showAll = null) to { libraryShowAll = null }
                    pageKey == "$TAB_KEY$TAB_PLAYLISTS" && playlistsUnder &&
                        !com.sudhanshu.musicpaglu.ui.components.PlaylistsSource.isFiltered ->
                        "$TAB_KEY$TAB_LIBRARY" to { selectedTab = TAB_LIBRARY }
                    detail != null -> pageKeyFor(top = detailStack.getOrNull(detailStack.size - 2)) to
                        { closeDetailPage(); Unit }
                    else -> null
                }
                // Seekable, so a back swipe can draw the page underneath sliding
                // in while the finger is still down, rather than only once the
                // page has been let go of.
                val pageTransitionState = remember { SeekableTransitionState(pageKey) }
                LaunchedEffect(pageKey) {
                    if (pageTransitionState.targetState != pageKey || pageTransitionState.currentState != pageKey) {
                        pageTransitionState.animateTo(pageKey)
                    }
                }
                // A tile's page is let go of once the page it was opened from
                // is back on screen after it closes, or once the page is gone
                // some other way (another tab, a tap that opened nothing), so
                // the tile shows again.
                LaunchedEffect(pageTransitionState.currentState, pageTransitionState.targetState) {
                    if (pageTransitionState.currentState == pageTransitionState.targetState) {
                        DialLaunch.settledOn(pageTransitionState.currentState)
                    }
                }
                val launches = DialLaunch.origins
                // The pages still open, on screen or under the one that is.
                val openPages = detailStack.joinToString("\n") { it.browseId } +
                    "\n" + selectedMoodGenre?.let(::moodPageKey).orEmpty()
                LaunchedEffect(launches, pageKey, openPages) {
                    val open = openPages.split("\n")
                    val gone = launches.filter { it.key != pageKey && it.key !in open }
                    if (gone.isEmpty()) return@LaunchedEffect
                    // Back on the page it came from: its close is under way, and lets it go when done.
                    if (gone.any { it.parent == pageKey }) delay(DialLaunch.CLOSE_MS * 2L)
                    gone.forEach(DialLaunch::drop)
                }
                val currentLibraryBack by rememberUpdatedState(libraryBack)
                // Library pages: the swipe slides this page off to the right and
                // the one under it in from the left, following the finger;
                // letting go finishes the slide, cancelling slides it back.
                // A dial tile's page shrinks toward its tile the same way.
                PredictiveBackHandler(
                    enabled = libraryBack != null && (
                        statsBack || statsDetailBack ||
                            settingsRootBack || settingsCategoryBack || sourcesBack || accountBack || listenTogetherBack ||
                            !showSettings && !showAccountScrobbling && !showSources &&
                            !showListenTogether && !showEqualizer && !showStats && !showDiscord
                        ),
                ) { events ->
                    val back = currentLibraryBack
                    val dialing = dialBack
                    val leaving = pageKey
                    val settingsGesture = settingsRootBack
                    // A page the player opened: the swipe pulls the player up instead of
                    // sliding the page, as a finger on the mini player would.
                    val toPlayer = playerReturnPending && detail != null &&
                        detailStack.size == playerReturnDepth + 1 && !reducePlayerMotion
                    // Once the swipe is let go the page change disables this handler, and
                    // a disabled handler is cancelled: what follows the commit must not
                    // be taken for an abandoned swipe.
                    var committed = false
                    try {
                        events.collect { event ->
                            if (toPlayer) {
                                playerSheetMotion.revealProgress(event.progress)
                            } else if (back != null) {
                                val progress = event.progress.coerceIn(0f, 1f)
                                pageTransitionState.seekTo(
                                    if (dialing) DialLaunch.backFraction(progress) else progress,
                                    back.first,
                                )
                                // Settings blurs as it fades: the same softening the other pages get.
                                if (settingsGesture) detailBackProgress.snapTo(progress)
                            }
                        }
                        committed = true
                        if (toPlayer) {
                            playerReturnPending = false
                            playerReturnSawPage = false
                            viewModel.closeDetail()
                            playerSheetMotion.revealCommit()
                        } else {
                            back?.second?.invoke()
                            if (settingsGesture) {
                                withContext(NonCancellable) { detailBackProgress.animateTo(0f, tween(220)) }
                            }
                        }
                    } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                        if (committed) throw cancelled
                        if (toPlayer) {
                            playerSheetMotion.revealCancel()
                            throw cancelled
                        }
                        if (settingsGesture) {
                            withContext(NonCancellable) { detailBackProgress.animateTo(0f, tween(180)) }
                        }
                        withContext(NonCancellable) {
                            val from = pageTransitionState.fraction
                            if (from > 0f) {
                                val durationNanos = (from * PAGE_SLIDE_MS * 1_000_000L).toLong()
                                val start = withFrameNanos { it }
                                while (true) {
                                    val elapsed = withFrameNanos { it } - start
                                    val t = (elapsed.toFloat() / durationNanos).coerceIn(0f, 1f)
                                    pageTransitionState.seekTo(from * (1f - FastOutSlowInEasing.transform(t)))
                                    if (t >= 1f) break
                                }
                            }
                            pageTransitionState.snapTo(leaving)
                        }
                        throw cancelled
                    }
                }
                val rootTab = if (detail == null && selectedMoodGenre == null &&
                    libraryShowAll == null && !showSpotify && !showDiscord && !showHistory &&
                    !showSettings && !showAccountScrobbling && !showSources && !showListenTogether &&
                    !showEqualizer && !showStats
                ) {
                    selectedTab
                } else {
                    -1
                }
                val floatingBarsHeight = remember { mutableIntStateOf(0) }

                // Split into non-inline blocks so D8/R8 never packs 3,300+ lines & 210 params
                // into a single method and triggers ART VerifyError (register conflict).
                NonInlineBoxBlock {
                // The pages and the Settings sub-screens laid over them, recorded
                // together for the glass and the blurred bars to see through.
                // Recorded on the pages alone, a sub-screen (Account & integrations,
                // Sources, Replay...) was never in the layer: the bars over it
                // showed the Settings page hidden underneath, frozen while the
                // sub-screen scrolled, or nothing at all.
                Box(
                    Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState)
                        // Not under "reduce dynamic blur": nothing samples the
                        // layer then, and recording a whole page into one for no
                        // reader is the cost that setting exists to remove.
                        .then(
                            if (glassActive) {
                                Modifier.layerBackdrop(appBackdrop)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                // The colour behind the pages, and what the dial's glass tiles see.
                com.sudhanshu.musicpaglu.ui.components.DialTileBackdropLayer(ambientBlobs)
                // Seasonal Decorations: in the winter holidays, snow behind every
                // page drawn on the app's own background (the tabs, Library's
                // pages, History, Search...), from this one place under them all.
                // Not behind a page in its own colours (an album, an artist, a
                // playlist: see [PageChromeAccent]), which covers it, nor with
                // "Reduce animation". In this pane only.
                val seasonalDecorations by CustomizationSettings.seasonalDecorations.collectAsStateWithLifecycle()
                com.sudhanshu.musicpaglu.ui.seasonal.SeasonalSnow(
                    on = seasonalDecorations && !reduceAnimationSetting && pagesSplit.backdropShown &&
                        com.sudhanshu.musicpaglu.ui.components.PageChromeAccent.current == null,
                )
                val pages = rememberTransition(pageTransitionState, label = "content")
                // Home is built once and kept. While another page is up it waits
                // off stage (below, after the pages), and coming back to it moves
                // it into its place again instead of building it: see [KeptPage].
                val keepHome by AppSettings.keepHome.collectAsStateWithLifecycle()
                val keptHome = remember { KeptPage(HOME_PAGE_KEY) }
                keptHome.keep = keepHome
                // `shown`: in its place among the pages, not off stage.
                val homeBody: @Composable (Boolean) -> Unit = { shown ->
                    KeptPageLocals(HOME_PAGE_KEY, cardLaunch = !reduceAnimationSetting) {
                        // In a split window the dial fills the height Home has
                        // (no mini player to keep room for), finishing its last
                        // column with the spare picks: see SpeedDialShelf.
                        CompositionLocalProvider(
                            com.sudhanshu.musicpaglu.ui.screens.LocalDialFill provides pagesSplit.docked,
                            com.sudhanshu.musicpaglu.ui.screens.LocalSpeedDialSpares provides homeFeed.speedDialSpares,
                        ) {
                        HomeScreen(
                            // Remembered: with a custom cover set, this is a new
                            // list each time it is asked for, and Home redrew with
                            // every state the app above it read.
                            state = remember(arrangedHomeState, customCovers, hiddenHomeSections) {
                                arrangedHomeState.withCustomCovers(customCovers).withoutHiddenSections(hiddenHomeSections)
                            },
                            // Filtered to a category, the dial holds no pins.
                            speedDialPinned = if (homeFeed.filtered) emptySet() else speedDialPinnedIds,
                            speedDialRows = speedDialRows,
                            onSpeedDialReorder = { reordered ->
                                CustomizationSettings.setSpeedDialPins(reordered)
                            },
                            artistDialPinned = artistDialPinnedIds,
                            onArtistDialReorder = { reordered ->
                                CustomizationSettings.setArtistDialPins(reordered)
                            },
                            speedDialLucky = if (homeFeed.filtered) null else speedDialLucky,
                            dialHistoryLabel = stringResource(R.string.dial_history),
                            speedDialNewReleases = homeFeed.newReleaseIds,
                            mixesDialOn = homeFeed.mixesDialOn,
                            mixesDial = homeFeed.mixes,
                            mixesDialNamed = homeFeed.mixesNamed,
                            mixesDialEmptyLabel = stringResource(R.string.mixes_dial_empty),
                            newReleaseLabel = stringResource(R.string.dial_new_release),
                            onSpeedDialHistory = if (homeFeed.filtered) {
                                null
                            } else {
                                {
                                    viewModel.loadDialHistory()
                                    historyMode = HistoryMode.DIAL_SONGS
                                    showHistory = true
                                }
                            },
                            onArtistDialHistory = {
                                viewModel.loadDialHistory()
                                historyMode = HistoryMode.DIAL_ARTISTS
                                showHistory = true
                            },
                            dialLabels = dialLabels,
                            dialLabelOverrides = dialHiddenLabels,
                            dialPinIcon = dialPinIcon,
                            skeletonSpeedDialFirst = speedDialsOn,
                            listState = homeListState,
                            currentSong = player.song,
                            // The playing bars and the moving artwork hold still off stage:
                            // each frame of them is work, seen or not.
                            isPlaying = player.isPlaying && shown,
                            title = stringResource(R.string.listen_now),
                            signedIn = signedIn,
                            onSignIn = { webSession = WebSessionMode.SIGN_IN },
                            onItemClick = { item, shelfTitle ->
                                val song = shelfSong(item)
                                // Hoisted because ShelfItem lives in :shared, and
                                // Kotlin will not smart-cast a public nullable
                                // property declared in another module.
                                val browseId = item.browseId
                                when {
                                    song != null -> playRadio(
                                        song,
                                        QueueSource(shelfTitle, PlaybackSourceType.HOME),
                                    )
                                    browseId != null -> viewModel.openDetail(
                                        browseId = browseId,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        thumbnailUrl = item.thumbnailUrl,
                                        // The artists' dial opens each one's page.
                                        type = if (shelfTitle == ARTIST_DIAL_SHELF_TITLE) {
                                            BrowseType.ARTIST
                                        } else {
                                            BrowseType.OTHER
                                        },
                                    )
                                }
                            },
                            onItemLongPress = onShelfLongPress,
                            onDialItemLongPress = onDialLongPress,
                            // A shelf played as its own queue, from one of its
                            // songs: "Your daily discover" and its Play all.
                            shelfPlayer = { shelf, index ->
                                val playable = shelf.items.filter { it.videoId != null }
                                val songs = playable.mapNotNull(shelfSong)
                                val start = playable.getOrNull(index)?.let { item ->
                                    songs.indexOfFirst { it.videoId == item.videoId }
                                }?.takeIf { it >= 0 } ?: 0
                                if (songs.isNotEmpty()) {
                                    playFrom(songs, start, QueueSource(shelf.title, PlaybackSourceType.HOME))
                                }
                            },
                            // For You's playlists as YouTube Music draws them:
                            // a card with the first songs, which play from here.
                            playlistPreviews = if (homeFeed.filtered) {
                                null
                            } else {
                                remember {
                                    com.sudhanshu.musicpaglu.ui.screens.PlaylistPreviewActions(
                                        onSongClick = { item, songs, index ->
                                            playFrom(
                                                songs,
                                                index,
                                                QueueSource(item.title, PlaybackSourceType.BROWSE, item.browseId),
                                            )
                                        },
                                        onSongMenu = { song -> openSongMenu(song) },
                                    )
                                }
                            },
                            onRetry = if (homeFeed.filtered) HomeCategory::reload else viewModel::loadHome,
                            refreshing = MainViewModel.Feed.HOME in refreshing,
                            onRefresh = {
                                viewModel.refresh(MainViewModel.Feed.HOME, pulled = true)
                                HomeCategory.reload()
                            },
                            pullState = homePull,
                            contentPadding = listPadding,
                            onLoadMore = when {
                                // No more of YouTube Music's shelves to ask for when they are hidden.
                                com.sudhanshu.musicpaglu.data.settings.HomeSection.FEED in hiddenHomeSections -> null
                                homeFeed.filtered -> HomeCategory::loadMore
                                else -> viewModel::loadMoreHome
                            },
                            onSectionsRevealed = viewModel::revealHomeSections,
                            loadingMore = if (homeFeed.filtered) HomeCategory.loadingMore else homeLoadingMore,
                            // The saved dial needs no placeholder while Recently played loads.
                            recentlyPlayedLoading = homeRecentlyPlayedLoading && !holdSavedDial && !homeFeed.filtered,
                            topPicks = topPicks,
                            topPicksLoading = topPicksLoading,
                            listenerName = account?.name,
                            // Top Picks and Find Your Mood are the whole of Home's, not a category's.
                            // Not drawn at all with no way to act on them: so
                            // hidden in Settings › Layout too.
                            onTopPickClick = if (homeFeed.filtered ||
                                com.sudhanshu.musicpaglu.data.settings.HomeSection.TOP_PICKS in hiddenHomeSections
                            ) {
                                null
                            } else {
                                openTopPick
                            },
                            onMoodClick = if (homeFeed.filtered ||
                                com.sudhanshu.musicpaglu.data.settings.HomeSection.MOODS in hiddenHomeSections
                            ) {
                                null
                            } else {
                                { mood, label -> openTopPick(TopPicks.moodStation(mood), label) }
                            },
                            // The category chips' place, beside the mark. The chips
                            // themselves are held over the page, above the blur
                            // at the top of the screen: see HomeCategoryFixedRow.
                            logoRowContent = HomeCategoryRow.takeUnless {
                                com.sudhanshu.musicpaglu.data.settings.HomeSection.CATEGORIES in hiddenHomeSections
                            }?.let { row -> { Box(Modifier.graphicsLayer { alpha = 0f }) { row() } } },
                            // ... and held under the top bar in the feed: the
                            // feed rests below them.
                            feedHeldRoomPx = if (com.sudhanshu.musicpaglu.data.settings.HomeSection.CATEGORIES in hiddenHomeSections) {
                                { 0 }
                            } else {
                                HomeCategoryHeldRoom
                            },
                            artworkMotion = artworkMotion && shown,
                            onTopPickLongPress = { pick ->
                                pick.browseId?.let { browseId ->
                                    onShelfLongPress(
                                        ShelfItem(
                                            title = pick.title,
                                            subtitle = pick.artistName.orEmpty(),
                                            thumbnailUrl = pick.images.firstOrNull(),
                                            videoId = null,
                                            browseId = browseId,
                                        ),
                                    )
                                }
                            },
                        )
                        }
                    }
                }
                // The page itself is made once; what it draws is this composition's.
                val latestHomeBody by rememberUpdatedState(homeBody)
                val keptHomeContent = remember { movableContentOf<Boolean> { shown -> latestHomeBody(shown) } }
                pages.AnimatedContent(
                    // Library pages pan: one pushed from the Library slides in
                    // from the right as the page it was opened from goes off to
                    // the left, and back reverses it. Side by side, never one
                    // over the other — no page paints a background of its own,
                    // so two overlapping would show through each other.
                    //
                    // Tabs fade through: the page leaving fades quickly, then
                    // the new one fades and settles in from a touch smaller.
                    // Not a crossfade, for the same reason: two pages at half
                    // strength over each other read as neither.
                    //
                    // Everything else — a page pushed outside the Library,
                    // Settings, the overlays — keeps its short crossfade.
                    transitionSpec = {
                        val from = libraryDepths[initialState]
                        val to = libraryDepths[targetState]
                        // Any page left by a tap on another tab, not only a
                        // tab's own: an album open in the Library and Home
                        // tapped crossed over each other, both half there.
                        val tabSwap = (initialState.startsWith(TAB_KEY) && targetState.startsWith(TAB_KEY)) ||
                            changesTab(initialState, targetState)
                        // Into a Settings category and back out of it: pushed
                        // sideways, as Library's pages are.
                        // Sources, opened off the main page, pushes the same way.
                        val settingsStep =
                            (initialState == "settings" && targetState.startsWith(SETTINGS_SECTION_KEY_PREFIX)) ||
                                (targetState == "settings" && initialState.startsWith(SETTINGS_SECTION_KEY_PREFIX)) ||
                                (initialState == "settings" && targetState in SETTINGS_PAGE_KEYS) ||
                                (targetState == "settings" && initialState in SETTINGS_PAGE_KEYS)
                        // Stats, and an artist or album opened from Stats:
                        // pushed sideways with a little depth, and back the other
                        // way, as the back swipe draws it. Settings keeps its fade.
                        val settingsKey: (String) -> Boolean = {
                            it == "settings" || it.startsWith(SETTINGS_SECTION_KEY_PREFIX) || it in SETTINGS_PAGE_KEYS
                        }
                        val childToStats = targetState == "stats" &&
                            !initialState.startsWith(TAB_KEY) && !settingsKey(initialState)
                        val statsToChild = initialState == "stats" && targetState == detail?.browseId
                        val statsOpening = targetState == "stats" && initialState.startsWith(TAB_KEY)
                        val statsClosing = initialState == "stats" && targetState.startsWith(TAB_KEY)
                        val statsMotion = !reduceAnimationSetting &&
                            (statsOpening || statsClosing || statsToChild || childToStats)
                        val dialZoom = !reduceAnimationSetting && DialLaunch.zooms(initialState, targetState)
                        // Home's mark, and the Podcasts page's, follow the tabs' fade through, and nothing else.
                        PageMark.tabSwap = false
                        when {
                            // A tile's page opening, as an app does from a
                            // phone's home screen: the page grows out of the tile
                            // (see [DialLaunchPage]) over the page the tile is
                            // on, which sinks back and fades. Closing, that page
                            // comes forward again under the one shrinking back
                            // into its tile.
                            dialZoom && DialLaunch.opens(initialState, targetState) ->
                                EnterTransition.None togetherWith (
                                    fadeOut(tween(DialLaunch.OPEN_MS * 7 / 10, easing = FastOutLinearInEasing)) +
                                        scaleOut(tween(DialLaunch.OPEN_MS, easing = FastOutSlowInEasing), targetScale = DIAL_HOME_SINK)
                                    )
                            dialZoom -> (
                                (
                                    fadeIn(tween(DialLaunch.CLOSE_UNDER_MS, easing = LinearOutSlowInEasing)) +
                                        scaleIn(tween(DialLaunch.CLOSE_UNDER_MS, easing = FastOutSlowInEasing), initialScale = DIAL_HOME_SINK)
                                    ) togetherWith ExitTransition.None
                                ).apply { targetContentZIndex = -1f }
                            // Settings closing over the tab it was opened from: it fades out and
                            // the tab is there under it, not faded in after.
                            initialState == "settings" && targetState.startsWith(TAB_KEY) && !reduceAnimationSetting ->
                                (fadeIn(tween(SETTINGS_FADE_MS)) togetherWith fadeOut(tween(SETTINGS_FADE_MS)))
                                    .apply { targetContentZIndex = -1f }
                            // Settings opening: half as fast as the other pages' fade (180).
                            targetState == "settings" && !settingsStep && !reduceAnimationSetting ->
                                fadeIn(tween(SETTINGS_FADE_MS * 9 / 11)) togetherWith fadeOut(tween(SETTINGS_FADE_MS * 9 / 11))
                            settingsStep && !reduceAnimationSetting -> {
                                val forward = targetState.startsWith(SETTINGS_SECTION_KEY_PREFIX) || targetState in SETTINGS_PAGE_KEYS
                                val slide = tween<IntOffset>(PAGE_SLIDE_MS, easing = FastOutSlowInEasing)
                                slideInHorizontally(slide) { if (forward) it else -it } togetherWith
                                    slideOutHorizontally(slide) { if (forward) -it else it }
                            }
                            statsMotion -> {
                                val forward = statsOpening || statsToChild
                                val slide = tween<IntOffset>(PAGE_SLIDE_MS, easing = FastOutSlowInEasing)
                                val fade = tween<Float>(PAGE_SLIDE_MS, easing = FastOutSlowInEasing)
                                if (forward) {
                                    (slideInHorizontally(slide) { it } + fadeIn(fade)) togetherWith
                                        (slideOutHorizontally(slide) { -(it / 3) } + scaleOut(fade, targetScale = 0.96f) + fadeOut(fade))
                                } else {
                                    (slideInHorizontally(slide) { -(it / 3) } + scaleIn(fade, initialScale = 0.96f) + fadeIn(fade)) togetherWith
                                        (slideOutHorizontally(slide) { it } + fadeOut(fade))
                                }
                            }
                            from != null && to != null && from != to -> {
                                val forward = to > from
                                val slide = tween<IntOffset>(PAGE_SLIDE_MS, easing = FastOutSlowInEasing)
                                slideInHorizontally(slide) { if (forward) it else -it } togetherWith
                                    slideOutHorizontally(slide) { if (forward) -it else it }
                            }
                            tabSwap -> {
                                PageMark.tabSwap = true
                                (
                                    fadeIn(tween(TAB_FADE_IN_MS, delayMillis = TAB_FADE_OUT_MS, easing = LinearOutSlowInEasing)) +
                                        scaleIn(
                                            tween(TAB_FADE_IN_MS, delayMillis = TAB_FADE_OUT_MS, easing = LinearOutSlowInEasing),
                                            initialScale = TAB_FADE_IN_SCALE,
                                        )
                                    ) togetherWith fadeOut(tween(TAB_FADE_OUT_MS, easing = FastOutLinearInEasing))
                            }
                            else -> fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                        }
                    },
                    modifier = Modifier
                        .then(
                            // The Google theme's bar shrinks on the same signal, and
                            // a tablet's (player docked) in every style. (With the bar
                            // kept expanded the connection never goes inline.)
                            if (glassActive || googleNavBar || pagesSplit.docked) {
                                Modifier
                                    // Every page's scroll passes through here, so
                                    // the glass bar collapses on all of them
                                    // without each one having to know about it.
                                    .nestedScroll(navBarScroll)
                            } else {
                                Modifier
                            },
                        )
                        .nestedScroll(shuffleScroll)
                        // Innermost, so it softens the pages and leaves the
                        // colour blobs behind them alone.
                        .graphicsLayer {
                            val p = detailBackProgress.value
                            // A fade only: no blur, which drew a whole page's worth each frame.
                            if (p > 0f) alpha = 1f - 0.65f * p
                        },
                ) { key ->
                    // Home's mark is drawn over the pages: it takes this page's transition from here.
                    if (key == HOME_PAGE_KEY) {
                        PageMarkFollow(HomeMark, transition, TAB_FADE_OUT_MS, TAB_FADE_IN_MS, TAB_FADE_IN_SCALE)
                    }
                    // As is the Podcasts page's.
                    if (key == PODCASTS_PAGE_KEY) {
                        PageMarkFollow(PodcastsMark, transition, TAB_FADE_OUT_MS, TAB_FADE_IN_MS, TAB_FADE_IN_SCALE)
                    }
                    // A page opened from a tile grows out of it, and shrinks back on closing.
                    DialLaunchPage(
                        key = key,
                        zooming = !reduceAnimationSetting && DialLaunch.between(
                            pageTransitionState.currentState,
                            pageTransitionState.targetState,
                        )?.key == key,
                        visibility = transition,
                        // Home's cards, Explore's and the Library's open their pages as the dial's tiles do.
                        cardLaunch = !reduceAnimationSetting && launchesCards(key),
                    ) {
                    // Every branch below reads `key` rather than the state that
                    // produced it. The two are the same thing only for the page
                    // being entered: the one on its way out is still composed,
                    // and asking it what is selected *now* has it redraw itself
                    // as its own replacement — which then fades out from under
                    // the identical copy fading in behind it.
                    //
                    // Looked for anywhere in the stack, not only at its top: a
                    // back swipe draws the page under the top one while the top
                    // one is still there.
                    val live = detailStack.lastOrNull { it.browseId == key }?.takeIf {
                        key != "settings" && !key.startsWith(SETTINGS_SECTION_KEY_PREFIX) && key != "account_scrobbling" &&
                            key != "discord" && key != "history" &&
                            key != "library_show_all"
                    }
                    // Held for the same reason, one step further on: a popped
                    // page is off the stack before it has finished animating
                    // out, so `live` goes null under it and it would spend its
                    // exit drawing whatever is underneath instead of itself.
                    // Per slot, since each is remembered against its own key.
                    val held = remember(key) { mutableStateOf(live) }
                    if (live != null) held.value = live
                    val page = held.value
                    // This state belongs to this AnimatedContent slot, not to
                    // whichever detail happens to be at the top of the stack
                    // while the slot is fading out.
                    val pageDetailListState = remember(key) {
                        detailListStates.getOrPut(key) { LazyListState() }
                    }
                    if (key == "history" && historyMode == HistoryMode.DIAL_ARTISTS) {
                        val dialArtists by viewModel.dialArtists.collectAsStateWithLifecycle()
                        RecentArtistsScreen(
                            state = dialArtists,
                            listState = historyListState,
                            onArtistClick = { item ->
                                item.browseId?.let { id ->
                                    viewModel.openDetail(
                                        browseId = id,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        thumbnailUrl = item.thumbnailUrl,
                                        type = BrowseType.ARTIST,
                                    )
                                }
                            },
                            // The artist menu a dial tile gets, minus the rows
                            // about the dial: this list isn't one.
                            onArtistLongPress = { item ->
                                onDialLongPress(item, true)
                                dialMenuItem = null
                            },
                            onRetry = viewModel::loadDialHistory,
                            contentPadding = listPadding,
                        )
                    } else if (key == "history" && historyMode == HistoryMode.DIAL_SONGS) {
                        val dialSongs by viewModel.dialSongs.collectAsStateWithLifecycle()
                        HistoryScreen(
                            state = dialSongs,
                            listState = historyListState,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            onSongClick = { songs, index ->
                                playFrom(
                                    songs,
                                    index,
                                    QueueSource(recentlyPlayedLabel, PlaybackSourceType.HOME),
                                )
                            },
                            onSongLongPress = openSongMenu,
                            onSongSwipe = onSongSwipe,
                            onRetry = viewModel::loadDialHistory,
                            contentPadding = listPadding,
                        )
                    } else if (key == "history") {
                        HistoryScreen(
                            state = historyState,
                            listState = historyListState,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            onSongClick = { songs, index ->
                                playFrom(songs, index, QueueSource(historyLabel, PlaybackSourceType.HISTORY))
                            },
                            onSongLongPress = { song ->
                                menuFromHistory = true
                                openSongMenu(song)
                            },
                            onSongSwipe = onSongSwipe,
                            onRetry = viewModel::loadHistory,
                            contentPadding = listPadding,
                        )
                    } else if (key == "library_show_all") {
                        // Held for its own exit, as `held` is for a detail page:
                        // back clears `libraryShowAll` before the page has slid
                        // off, and without this it would slide off blank.
                        val heldShowAll = remember(key) { mutableStateOf(libraryShowAll) }
                        libraryShowAll?.let { heldShowAll.value = it }
                        // The Playlists page is read live, so a playlist made or
                        // imported from its own New Playlist tile turns up on it.
                        heldShowAll.value?.let { opened ->
                            if (opened.title == YtMusicRepository.PLAYLISTS_SHELF) libraryPlaylists else opened
                        }?.let { shelf ->
                            LibraryGridPage(
                                shelf = shelf,
                                gridState = libraryShowAllGridState,
                                onItemClick = onLibraryItemClick,
                                onItemLongPress = onBrowseLongPress,
                                // Only the Playlists shelf can grow one — see
                                // [PlaylistShelf].
                                onNewPlaylist = if (shelf.title == YtMusicRepository.PLAYLISTS_SHELF) {
                                    { creatingPlaylist = true }
                                } else {
                                    null
                                },
                                contentPadding = listPadding,
                            )
                        }
                    } else if (key == "stats") {
                        StatsScreen(
                            state = replay,
                            onPeriodChange = setReplayPeriod,
                            onOpenWrapped = openDialWrapped,
                            onPlaySong = { song ->
                                playRadio(song, QueueSource(statsLabel, PlaybackSourceType.REPLAY))
                            },
                            // Stats stays open under the page, so back returns to it.
                            onOpenArtist = { id, name -> openByName(id, name, null, BrowseType.ARTIST) },
                            onOpenAlbum = { id, title, artist, art ->
                                openByName(id, title, artist, BrowseType.ALBUM, art)
                            },
                            contentPadding = listPadding,
                            listState = statsListState,
                        )
                    } else if (key == "spotify") {
                        SpotifyLibraryScreen(
                            onOpenPlaylist = { playlist ->
                                viewModel.openDetail(
                                    browseId = SPOTIFY_PAGE_PREFIX + playlist.id,
                                    title = playlist.name,
                                    subtitle = playlist.owner ?: context.getString(R.string.spotify),
                                    thumbnailUrl = playlist.imageUrl,
                                    type = BrowseType.PLAYLIST,
                                )
                            },
                            onMenu = onBrowseLongPress,
                            isInSpeedDial = { playlist -> (SPOTIFY_PAGE_PREFIX + playlist.id) in speedDialPinnedIds },
                            onOpenLogin = { showSpotifyLogin = true },
                            onOpenTokenSetup = { showSpotifyCanvasAuth = true },
                            contentPadding = listPadding,
                            listState = spotifyListState,
                        )
                    } else if (key == "discord") {
                        DiscordScreen(
                            song = player.song,
                            position = player.position,
                            durationMs = player.durationMs,
                            onOpenLogin = { showDiscordLogin = true },
                            onOpenDialog = { discordDialog = it },
                            contentPadding = listPadding,
                        )
                    } else if (key == "account_scrobbling") {
                        AccountAndScrobblingScreen(
                            signedIn = signedIn,
                            account = account,
                            channelName = selectedChannelName,
                            onSignIn = {
                                showAccountScrobbling = false
                                if (settingsSubScreen == "account_scrobbling") settingsSubScreen = null
                                showSettings = false
                                webSession = WebSessionMode.SIGN_IN
                            },
                            onSwitchChannel = {
                                viewModel.loadChannels()
                                showAccountSelector = true
                            },
                            onSignOut = { viewModel.signOut() },
                            onOpenListenBrainzLogin = { showListenBrainzLogin = true },
                            onOpenLastfmLogin = { showLastfmLogin = true },
                            onOpenDiscord = { showDiscord = true },
                            onOpenSpotify = { showSpotify = true },
                            contentPadding = listPadding,
                        )
                    } else if (key == "sources") {
                        SourcesScreen(
                            contentPadding = listPadding,
                            onEditSource = { editingSource = it },
                            onEditWebDav = { showWebDavEditor = true },
                            onEditSmb = { showSmbEditor = true },
                            onConfirmJioSaavn = { confirmJioSaavn = true },
                        )
                    } else if (key == "listen_together") {
                        ListenTogetherScreen(
                            signedIn = signedIn,
                            inviteCode = activeJamInviteCode,
                            inviteServer = activeJamInviteServer,
                            onInviteHandled = {
                                activeJamInviteCode = null
                                activeJamInviteServer = null
                            },
                            onSignIn = {
                                showListenTogether = false
                                if (settingsSubScreen == "listen_together") settingsSubScreen = null
                                showSettings = false
                                webSession = WebSessionMode.SIGN_IN
                            },
                            contentPadding = listPadding,
                            onEditServer = { editingPartyServer = true },
                        )
                    } else if (key == "equalizer") {
                        EqualizerScreen(contentPadding = listPadding)
                    } else if (key == "settings" || key.startsWith(SETTINGS_SECTION_KEY_PREFIX)) {
                        // Read off the key, not the state: see `live` above.
                        val keySection = com.sudhanshu.musicpaglu.ui.screens.SettingsCategory.entries.firstOrNull {
                            key == SETTINGS_SECTION_KEY_PREFIX + it.name
                        }
                        // A fresh, unfiltered page each time Settings opens.
                        if (keySection == null) DisposableEffect(Unit) {
                            onDispose {
                                settingsQuery = ""
                            }
                        }
                        // One Settings page, for the place it is given: the whole
                        // page on a phone, or one of two panes on a tablet.
                        val settingsPane: @Composable (
                            com.sudhanshu.musicpaglu.ui.screens.SettingsCategory?,
                            Modifier,
                        ) -> Unit = { paneSection, paneModifier ->
                        SettingsScreen(
                            windowWidth = pagesSplit.pagesWidth,
                            modifier = paneModifier,
                            selectedSection = if (settingsTwoPane && paneSection == null) {
                                MenuNav.settingsSection ?: SETTINGS_FIRST_PANE
                            } else {
                                null
                            },
                            signedIn = signedIn,
                            account = account,
                            onSignIn = {
                                showSettings = false
                                webSession = WebSessionMode.SIGN_IN
                            },
                            onSignOut = { viewModel.signOut() },
                            onAccountScrobbling = {
                                settingsSubScreen = "account_scrobbling"
                                showAccountScrobbling = true
                            },
                            onEqualizer = {
                                settingsSubScreen = "equalizer"
                                showEqualizer = true
                            },
                            onOpenWrapped = openDialWrapped,
                            onLyricsSources = { showLyricsSources = true },
                            onTranslationLanguage = { showTranslationLanguage = true },
                            onSources = {
                                settingsSubScreen = "sources"
                                showSources = true
                            },
                            onListenTogether = {
                                settingsSubScreen = "listen_together"
                                showListenTogether = true
                                listenTogetherFromPlayer = false
                            },
                            onSpotifyCanvasAuth = { showSpotifyCanvasAuth = true },
                            onEditSignatureApi = { editingSignatureApi = true },
                            onAppLanguage = { showAppLanguage = true },
                            onLiquidGlassOptions = { showGlassOptions = true },
                            onCustomizeFont = { showFontCustomizer = true },
                            contentPadding = listPadding,
                            onShowUpdate = { showUpdateDialog = true },
                            onLibraryDuplicates = { settingsSubScreen = LIBRARY_DUPLICATES_SCREEN },
                            searchQuery = settingsQuery,
                            onSearchQueryChange = { settingsQuery = it },
                            searchDock = settingsSearchDock.takeIf { paneSection == null },
                            section = paneSection,
                            onOpenSection = { MenuNav.settingsSection = it },
                            mainScrollState = MenuNav.settingsMainScroll,
                        )
                        }
                        if (settingsTwoPane && keySection == null) {
                            // A tablet on its side: the main page on the left,
                            // and the category picked there on the right.
                            Row(Modifier.fillMaxSize()) {
                                Box(Modifier.width(minOf(pagesSplit.pagesWidth * 0.4f, SETTINGS_MAIN_PANE_MAX))) {
                                    settingsPane(null, Modifier)
                                }
                                androidx.compose.animation.AnimatedContent(
                                    targetState = MenuNav.settingsSection ?: SETTINGS_FIRST_PANE,
                                    transitionSpec = {
                                        androidx.compose.animation.fadeIn(tween(220, delayMillis = 60)) togetherWith
                                            androidx.compose.animation.fadeOut(tween(120))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    label = "settingsPane",
                                ) { shownSection ->
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                        androidx.compose.runtime.key(shownSection) {
                                            settingsPane(shownSection, Modifier.widthIn(max = SETTINGS_PAGE_MAX))
                                        }
                                    }
                                }
                            }
                        } else {
                            // Not across the whole of a tablet's page: margins at the sides.
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                settingsPane(keySection, Modifier.widthIn(max = SETTINGS_PAGE_MAX))
                            }
                        }
                    } else if (page != null && page.browseId == com.sudhanshu.musicpaglu.ui.components.PODCAST_SUBSCRIPTIONS_ID) {
                        // Subscriptions: the podcasts and channels in the library, as its
                        // Artists and Albums pages are laid out.
                        com.sudhanshu.musicpaglu.ui.screens.PodcastSubscriptionsScreen(
                            hazeState = hazeState,
                            signedIn = signedIn,
                            contentPadding = listPadding,
                            onItemClick = onLibraryItemClick,
                            onItemLongPress = onBrowseLongPress,
                            onSignIn = { webSession = WebSessionMode.SIGN_IN },
                        )
                    } else if (page != null && page.browseId.isDeviceFolder()) {
                        // Local Music and Downloads — both the tabbed Songs / Artists /
                        // Albums view. Two folders of tracks already on the device, so
                        // there is nothing to tell them apart on screen beyond what is
                        // in them and what to say when that is nothing.
                        //
                        // A single downloaded playlist is not one of these: it has one
                        // running order and nothing to tab through, so it falls to the
                        // release page below.
                        val localState = page.songs
                        val localSongs = (localState as? com.sudhanshu.musicpaglu.data.model.UiState.Success)
                            ?.data.orEmpty()
                        // Only the Downloads folder has releases behind it: Local
                        // Music is files this app never asked for, so there is
                        // nothing on record about how they were grouped. Keyed on
                        // the record as well as the list, so downloading an album
                        // while its folder is open adds the folder rather than
                        // waiting for the page to be reopened.
                        val downloadCollections = remember(localSongs, savedCollections) {
                            if (page.browseId == "local:downloads") {
                                Downloads.collectionsAmong(localSongs)
                            } else {
                                emptyList()
                            }
                        }
                        LocalMusicScreen(
                            scroll = remember(page.browseId) {
                                folderScrolls.getOrPut(page.browseId) { LibraryFolderScroll() }
                            },
                            songs = localSongs,
                            selectedTab = folderTabs[page.browseId] ?: 0,
                            onSelectedTabChange = { folderTabs[page.browseId] = it },
                            searchQuery = folderQueries[page.browseId].orEmpty(),
                            collections = downloadCollections,
                            isDownloads = page.browseId == "local:downloads",
                            // The whole device: the one folder that is an offline
                            // player in its own right, with playlists of its own
                            // and the directories the files are kept in.
                            devicePlaylists = offlinePlaylists.takeIf { page.browseId == "local:all" },
                            onOpenDevicePlaylist = { playlist ->
                                viewModel.openDetail(
                                    browseId = playlist.browseId,
                                    title = playlist.title,
                                    type = BrowseType.PLAYLIST,
                                )
                            },
                            onDevicePlaylistLongPress = { playlist ->
                                openBrowseMenu(
                                    BrowseTarget(
                                        browseId = playlist.browseId,
                                        title = playlist.title,
                                        subtitle = "",
                                        thumbnailUrl = playlist.songs.firstNotNullOfOrNull { it.thumbnailUrl },
                                        type = BrowseType.PLAYLIST,
                                        songs = playlist.songs,
                                    ),
                                )
                            },
                            onCreateDevicePlaylist = { creatingOfflinePlaylist = true },
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            onDeleteDownloads = { selected ->
                                scope.launch {
                                    selected.forEach { song -> Downloads.delete(context, song.videoId) }
                                }
                            },
                            onUploadToWebDav =
                                if (com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.isConfigured(webdavUrl)) {
                                    { selected -> uploadToWebDav(selected) }
                                } else {
                                    null
                                },
                            // The song cache's own copies go to Downloads from
                            // disk, and its selection comes out of the cache.
                            onDownload = downloadFromCache.takeIf { page.browseId == CACHE_FOLDER_BROWSE_ID },
                            onRemoveFromCache = removeFromCache.takeIf { page.browseId == CACHE_FOLDER_BROWSE_ID },
                            onSongClick = { songs, index ->
                                playFrom(
                                    songs,
                                    index,
                                    QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId),
                                )
                            },
                            onSongLongPress = openSongMenu,
                            onSongSwipe = onSongSwipe,
                            onShuffle = { songs ->
                                QueueShuffle.enableForNextQueue()
                                playFrom(
                                    songs,
                                    songs.indices.random(),
                                    QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId),
                                )
                            },
                            emptyMessage = (localState as? com.sudhanshu.musicpaglu.data.model.UiState.Error)
                                ?.message
                                ?: if (localState is com.sudhanshu.musicpaglu.data.model.UiState.Loading &&
                                    (page.browseId == YT_MUSIC_LIBRARY_BROWSE_ID || page.browseId == ALL_LIBRARY_BROWSE_ID)
                                ) {
                                    stringResource(R.string.loading_your_library)
                                } else {
                                    null
                                },
                            // An album or artist opens as a page of its own, laid out
                            // as every other album and artist page is, with the rows
                            // it groups already in hand.
                            onOpenCollection = { title, subtitle, art, grouped, type ->
                                viewModel.openSongGroup(
                                    browseId = libraryGroupId(type, title, subtitle),
                                    title = title,
                                    subtitle = subtitle,
                                    thumbnailUrl = art,
                                    type = type,
                                    songs = grouped,
                                )
                            },
                            // An album or artist here is a grouping of rows rather than
                            // a page, so the menu is handed the rows themselves — there
                            // is no id anything could be fetched with.
                            onCollectionLongPress = { label, grouped ->
                                // An artist grouping is never one of these — only a
                                // release downloaded whole has a record to match,
                                // which is exactly the distinction `asked` draws in
                                // `albumEntries`.
                                val downloadId = downloadCollections.firstOrNull {
                                    it.title == label && it.songs == grouped
                                }?.id
                                openBrowseMenu(
                                    BrowseTarget(
                                        browseId = null,
                                        title = label,
                                        subtitle = grouped.firstOrNull()?.artist.orEmpty()
                                            .takeUnless { it == label }
                                            .orEmpty(),
                                        thumbnailUrl = grouped.firstOrNull()?.thumbnailUrl,
                                        songs = grouped,
                                        downloadId = downloadId,
                                    ),
                                )
                            },
                            contentPadding = listPadding,
                        )
                    } else if (page != null) {
                        // An album page's rows carry no album name of their own — the
                        // release is billed once, in the header the rows hang under — so
                        // the page title is stamped on as they leave for the download
                        // queue or the track menu. Without it every track saved from an
                        // album arrives in the Downloads folder with nothing to group it
                        // under, and its Albums tab stays empty however much is in it.
                        val withAlbum: (Song) -> Song = { song ->
                            if (page.type == BrowseType.ALBUM) {
                                song.copy(albumName = song.albumName ?: page.title)
                            } else {
                                song
                            }
                        }
                        // The visible list can be one render behind the page
                        // while fill-in is completing. For an album or playlist,
                        // hand the newest complete page snapshot to the service,
                        // which then plays it in bounded windows and owns
                        // continuation loading; Cast keeps the old full queue path.
                        fun playDetailSongs(songs: List<Song>, index: Int) {
                            // Do not cancel a page's fill-in merely because a
                            // listener tapped while the host owns playback.
                            if (ListenTogether.state.value.controlsLocked) {
                                refusedByHost()
                                return
                            }
                            val source = QueueSource(
                                page.title,
                                PlaybackSourceType.BROWSE,
                                page.browseId,
                            )
                            val selected = songs.getOrNull(index)
                            val pageSongKeys =
                                (page.songs as? UiState.Success)?.data.orEmpty().mapTo(HashSet()) { it.contextEntryKey() }
                            val useBounded =
                                (page.type == BrowseType.ALBUM || page.type == BrowseType.PLAYLIST) &&
                                    selected?.contextEntryKey()?.let(pageSongKeys::contains) == true &&
                                    !CastController.state.value.casting
                            val latestPage = if (useBounded) {
                                viewModel.takePlaybackContext(page.browseId)
                            } else {
                                null
                            }
                            val latestSongs = latestPage
                                ?.let { (it.songs as? UiState.Success)?.data.orEmpty() }
                                ?.takeIf { it.isNotEmpty() }
                            val queue = latestSongs ?: songs
                            if (queue.isEmpty()) return
                            val queueIndex = selected?.let { tapped ->
                                queue.indexOfFirst { it.contextEntryKey() == tapped.contextEntryKey() }
                            }?.takeIf { it >= 0 } ?: index
                            playFrom(
                                queue,
                                queueIndex.coerceIn(queue.indices),
                                source,
                                boundedContext = useBounded,
                                continuationToken = latestPage?.continuation ?: page.continuation,
                            )
                        }
                        // The page wears its artwork's colours, so its glass
                        // keeps the stock look, not the user's Liquid Glass options.
                        CompositionLocalProvider(
                            LocalGlassFollowsOptions provides false,
                            // The header's clip stops while Now Playing covers
                            // the page or the app is in the background.
                            com.sudhanshu.musicpaglu.ui.screens.LocalArtworkMotion provides artworkMotion,
                        ) {
                        val pagePull = rememberPullToRefreshState()
                        if (key == detail?.browseId) androidx.compose.runtime.SideEffect { detailPull = pagePull }
                        Box(Modifier.fillMaxSize()) {
                        com.sudhanshu.musicpaglu.ui.components.PullToRefresh(
                            refreshing = page.browseId in detailRefreshing,
                            onRefresh = { viewModel.refreshDetail(page.browseId) },
                            state = pagePull,
                        ) {
                        val playlistOwnership by viewModel.playlistOwned.collectAsStateWithLifecycle()
                        DetailScreen(
                            page = page.withCustomCover(customCovers).withChosenAlbumArt(albumArtChoices, albumSongArt),
                            ownedByUser = page.type == BrowseType.PLAYLIST &&
                                com.sudhanshu.musicpaglu.ui.screens.isOwnPlaylist(page.browseId, playlistOwnership[page.browseId]),
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            listState = pageDetailListState,
                            activeShelf = detailActiveShelf,
                            onActiveShelfChange = { detailActiveShelf = it },
                            // Album/playlist playback hands the page snapshot to
                            // the service, which then owns continuation loading.
                            onSongClick = ::playDetailSongs,
                            onSongLongPress = { openSongMenu(withAlbum(it)) },
                            onSongSwipe = onSongSwipe,
                            onShuffle = { songs ->
                                if (songs.isNotEmpty()) {
                                    // Shuffle goes on first so the queue is built shuffled
                                    // as it is set — the random pick here only decides
                                    // which track leads it.
                                    QueueShuffle.enableForNextQueue()
                                    playDetailSongs(songs, songs.indices.random())
                                }
                            },
                            onSectionItemClick = { item ->
                                val video = shelfSong(item)?.takeIf { item.browseId == null }
                                if (video != null) {
                                    // An artist's Videos shelf plays, from the page it is on.
                                    playRadio(video, QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId))
                                } else {
                                    item.browseId?.let { id ->
                                        viewModel.openDetail(
                                            browseId = id,
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            thumbnailUrl = item.thumbnailUrl,
                                            type = BrowseType.ALBUM,
                                        )
                                    }
                                }
                            },
                            onSectionItemLongPress = onBrowseLongPress,
                            // The page's own tracks, so the sheet has them already and
                            // Play, Shuffle and Open are the buttons beside the one that
                            // opened it rather than rows on it. Download is the other
                            // way round: the header no longer carries it, so the sheet
                            // is where a whole release is asked for — and the tracks
                            // arrive stamped with the album they came off, which is what
                            // the download record groups them under.
                            onMore = { songs ->
                                browseMenuOrigin = null
                                MenuNav.browseMenuAnchor = MenuAnchor.consume()
                                browseActions = BrowseTarget(
                                    // A library grouping has no id anything can
                                    // fetch, save or share with; its rows are here.
                                    browseId = page.browseId.takeUnless { it.startsWith(LIBRARY_GROUP_PREFIX) },
                                    title = page.title,
                                    subtitle = page.subtitle,
                                    thumbnailUrl = page.thumbnailUrl,
                                    type = page.type,
                                    songs = songs.map(withAlbum),
                                    fromCard = false,
                                    downloadId = downloadIdFor(page.browseId),
                                )
                            },
                            onArtistClick = { id, name ->
                                viewModel.openDetail(id, name, "Artist", null, BrowseType.ARTIST)
                            },
                            onAddSuggested = { song -> viewModel.addSuggestedSong(page.browseId, song) },
                            // Saving is an account action, so it isn't offered to a
                            // guest at all — same as the like and add-to-playlist rows
                            // in the track menu.
                            onToggleLibrary = if (signedIn) {
                                { viewModel.toggleLibrary(page.browseId) }
                            } else {
                                null
                            },
                            // Same rule for the artist page's subscribe circle:
                            // a channel subscription is the account's, so a
                            // guest is never shown the button.
                            onToggleSubscription = if (signedIn) {
                                { viewModel.toggleSubscription(page.browseId) }
                            } else {
                                null
                            },
                            onStartRadio = startRadio,
                            // Opened off the Library while it is showing what is
                            // on the device: the page starts narrowed to that too.
                            localOnlyByDefault = selectedTab == TAB_LIBRARY && librarySource == LibrarySource.LOCAL,
                            isLocalSong = { song ->
                                song.localUri != null || song.localPath != null || song.videoId in savedDownloads
                            },
                            isLocalRelease = { item ->
                                item.browseId?.let { it.startsWith(LIBRARY_GROUP_PREFIX) || downloadIdFor(it) != null } == true
                            },
                            deviceArtist = deviceArtists[page.browseId],
                            onLoadDeviceArtist = viewModel::loadDeviceArtist,
                            releaseLibrary = releaseLibrary,
                            onLoadReleaseLibrary = viewModel::loadReleaseLibrary,
                            onToggleReleaseLibrary = if (signedIn) {
                                viewModel::toggleReleaseLibrary
                            } else {
                                null
                            },
                            songSort = songSort,
                            contentPadding = listPadding,
                        )
                        }
                        // Edit Playlist, over the page it edits.
                        com.sudhanshu.musicpaglu.ui.components.PlaylistEditLayer(page.browseId, listPadding)
                        }
                        }
                    } else when (
                        if (key.startsWith(MOOD_PAGE_KEY)) TAB_EXPLORE else key.removePrefix(TAB_KEY).toIntOrNull() ?: selectedTab
                    ) {
                        TAB_HOME -> if (key == HOME_PAGE_KEY) {
                            keptHome.Place(transition, pages) { keptHomeContent(true) }
                        } else {
                            homeBody(true)
                        }
                        // A dial of podcast shows, then shelves of them: Home's
                        // page over another feed, read when this is first opened.
                        TAB_PODCASTS -> PodcastsTabPage(
                            viewModel = viewModel,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            contentPadding = listPadding,
                            onItemLongPress = onShelfLongPress,
                            onDialItemLongPress = onDialLongPress,
                            // An episode plays as a track on Home does, with
                            // what YouTube queues after it to follow.
                            onPlayEpisode = { item, shelfTitle ->
                                shelfSong(item)?.let { episode ->
                                    playRadio(episode, QueueSource(shelfTitle, PlaybackSourceType.HOME))
                                }
                            },
                            // In a split window the dial fills the page as Home's does.
                            dialFill = pagesSplit.docked,
                        )
                        // The mood this page is for, held while it closes: by
                        // then no mood is selected, and it would shrink away
                        // as Explore itself.
                        TAB_EXPLORE -> remember(key) { arrayOfNulls<MoodGenre>(1) }.also { held ->
                            selectedMoodGenre?.takeIf { moodPageKey(it) == key }?.let { held[0] = it }
                        }[0]?.let { category ->
                            MoodGenrePlaylistsScreen(
                                title = category.title,
                                state = moodGenreShelves,
                                listState = moodGenreListState,
                                onItemClick = { item ->
                                    item.videoId?.let { videoId ->
                                        playRadio(
                                            Song(
                                                videoId = videoId,
                                                title = item.title,
                                                artist = InnertubeParser.artistFromSubtitle(item.subtitle),
                                                thumbnailUrl = item.thumbnailUrl,
                                                isVideo = item.isVideo,
                                            ),
                                            QueueSource(
                                                category.title,
                                                PlaybackSourceType.EXPLORE,
                                                category.browseId,
                                            ),
                                        )
                                    } ?: item.browseId?.let { browseId ->
                                        viewModel.openDetail(
                                            browseId = browseId,
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            thumbnailUrl = item.thumbnailUrl,
                                        )
                                    }
                                },
                                onRetry = { viewModel.openMoodGenre(category) },
                                contentPadding = listPadding,
                            )
                        } ?: run {
                            // Categories held and pinned to the top, in the order dragged to.
                            val explorePinnedKeys by CustomizationSettings.exploreCategoryPins.collectAsStateWithLifecycle()
                            ExploreScreen(
                                state = exploreState,
                                listState = exploreListState,
                                onCategoryClick = viewModel::openMoodGenre,
                                onRetry = viewModel::loadExplore,
                                refreshing = MainViewModel.Feed.EXPLORE in refreshing,
                                onRefresh = { viewModel.refresh(MainViewModel.Feed.EXPLORE) },
                                pullState = explorePull,
                                contentPadding = listPadding,
                                // Its name docks into the bar as it scrolls, as a Settings page's does.
                                titleModifier = com.sudhanshu.musicpaglu.ui.screens.exploreTitleDocking(exploreListState),
                                pinnedCategoryKeys = explorePinnedKeys,
                                onToggleCategoryPin = { category ->
                                    CustomizationSettings.toggleExploreCategoryPin(
                                        category.exploreCategoryKey(),
                                    )
                                },
                                onReorderPinnedCategories = CustomizationSettings::reorderExploreCategoryPins,
                            )
                        }
                        TAB_SEARCH -> if (PodcastSearch.active.collectAsStateWithLifecycle().value) {
                            PodcastSearchScreen(
                                query = query,
                                currentSong = player.song,
                                isPlaying = player.isPlaying,
                                onOpenShow = { show ->
                                    show.browseId?.let { id ->
                                        viewModel.openDetail(
                                            browseId = id,
                                            title = show.title,
                                            subtitle = show.subtitle,
                                            thumbnailUrl = show.thumbnailUrl,
                                        )
                                    }
                                },
                                onPlayEpisode = { song ->
                                    playRadio(song, QueueSource(context.getString(R.string.podcasts), PlaybackSourceType.SEARCH))
                                },
                                onEpisodeLongPress = openSongMenu,
                                contentPadding = listPadding,
                                topPadding = topBarContentPadding(),
                            )
                        } else SearchScreen(
                            query = query,
                            onQueryChange = viewModel::onQueryChange,
                            filter = filter,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            onFilterChange = viewModel::onFilterChange,
                            results = results,
                            loadingMore = searchLoadingMore,
                            onLoadMore = viewModel::loadMoreSearchResults,
                            listState = searchListState,
                            scrollResetTrigger = searchScrollReset,
                            focusRequested = searchFocusRequested,
                            onFocusHandled = { searchFocusRequested = false },
                            // Search hits are alternatives to each other, not a running
                            // order — play the one tapped and build a station from it.
                            onSongClick = { songs, index ->
                                songs.getOrNull(index)?.let { song ->
                                    viewModel.recordEntity(SearchHistoryEntity(
                                        id = song.videoId,
                                        title = song.title,
                                        subtitle = song.artist.ifEmpty { "" },
                                        artworkUrl = song.thumbnailUrl,
                                        entityType = EntityType.TRACK,
                                    ))
                                    playRadio(song, QueueSource(searchLabel, PlaybackSourceType.SEARCH))
                                }
                            },
                            onSongLongPress = openSongMenu,
                            onSongSwipe = onSongSwipe,
                            onTopResultPlay = { song ->
                                viewModel.recordEntity(SearchHistoryEntity(
                                    id = song.videoId,
                                    title = song.title,
                                    subtitle = song.artist.ifEmpty { "" },
                                    artworkUrl = song.thumbnailUrl,
                                    entityType = EntityType.TRACK,
                                ))
                                playRadio(song, QueueSource(searchLabel, PlaybackSourceType.SEARCH))
                            },
                            onTopResultPlaylist = { song ->
                                viewModel.recordEntity(SearchHistoryEntity(
                                    id = song.videoId,
                                    title = song.title,
                                    subtitle = song.artist.ifEmpty { "" },
                                    artworkUrl = song.thumbnailUrl,
                                    entityType = EntityType.TRACK,
                                ))
                                viewModel.loadPlaylists()
                                playlistTarget = listOf(song)
                            },
                            onBrowseClick = { item ->
                                viewModel.recordEntity(SearchHistoryEntity(
                                    id = item.browseId ?: "",
                                    title = item.title,
                                    subtitle = item.subtitle.ifBlank { "" },
                                    artworkUrl = item.thumbnailUrl,
                                    entityType = when (item.type) {
                                        BrowseType.ALBUM -> EntityType.ALBUM
                                        BrowseType.ARTIST -> EntityType.ARTIST
                                        BrowseType.PLAYLIST -> EntityType.PLAYLIST
                                        else -> EntityType.TRACK
                                    },
                                ))
                                viewModel.openDetail(
                                    browseId = item.browseId,
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    thumbnailUrl = item.thumbnailUrl,
                                    type = item.type,
                                )
                            },
                            onBrowseLongPress = { item ->
                                // A search row does say what it is, so its own type is
                                // better than what the browse id can be read to mean.
                                if (item.type != BrowseType.ARTIST) {
                                    openBrowseMenu(
                                        BrowseTarget(
                                            browseId = item.browseId,
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            thumbnailUrl = item.thumbnailUrl,
                                            type = item.type,
                                            downloadId = downloadIdFor(item.browseId),
                                        ),
                                    )
                                }
                            },
                            history = searchHistory,
                            suggestions = searchSuggestions,
                            typeaheadResults = viewModel.typeaheadResults.collectAsStateWithLifecycle().value,
                            onSubmit = viewModel::submitSearch,
                            // Suggestions land in search history via searchFor → recordSearch.
                            // History items (onHistoryClick) navigate/play without re-logging.
                            onSuggestionClick = viewModel::searchFor,
                            onHistoryClick = { entity ->
                                // Tap a history entity: navigate to it or play it directly.
                                // Do NOT recordEntity here — tapping an existing history item
                                // must not update its timestamp and push it to the top.
                                when (entity.entityType) {
                                    EntityType.TRACK -> {
                                        // Play the track by its video id
                                        playRadio(
                                            com.sudhanshu.musicpaglu.data.model.Song(
                                                videoId = entity.id,
                                                title = entity.title,
                                                artist = entity.subtitle,
                                                thumbnailUrl = entity.artworkUrl,
                                            ),
                                            QueueSource(entity.title, PlaybackSourceType.SEARCH),
                                        )
                                    }
                                    EntityType.ALBUM, EntityType.ARTIST, EntityType.PLAYLIST -> {
                                        viewModel.openDetail(
                                            browseId = entity.id,
                                            title = entity.title,
                                            subtitle = entity.subtitle,
                                            thumbnailUrl = entity.artworkUrl,
                                        )
                                    }
                                }
                            },
                            onHistoryRemove = viewModel::removeSearch,
                            onHistoryClear = viewModel::clearSearchHistory,
                            onTypeaheadLongPress = openSongMenu,
                            contentPadding = listPadding,
                            topPadding = topBarContentPadding(),
                            // The field is in the top bar; see the bar's accessory.
                            showField = false,
                            // The settings page's own two-state selector, so the
                            // app has one look for "pick one of these".
                            sourceSwitcher = {
                                SegmentedControl(
                                    options = listOf(
                                        stringResource(R.string.search_source_youtube),
                                        stringResource(R.string.spotify),
                                        stringResource(R.string.library),
                                        stringResource(R.string.search_source_addons),
                                    ),
                                    selectedIndex = searchSource.ordinal,
                                    onSelect = { index -> onSearchSourceChange(SearchSource.entries[index]) },
                                    glass = true,
                                )
                            },
                            searchingLibrary = searchSource == SearchSource.LIBRARY,
                            libraryResults = libraryResults,
                            sourceBrowse = viewModel.sourceBrowseResults.collectAsStateWithLifecycle().value,
                            onSourceBrowseClick = viewModel::openSourceBrowse,
                            sourceTopPick = viewModel.sourceTopPick.collectAsStateWithLifecycle().value,
                            // As the song menu's "add to playlist" does: a file on
                            // the device goes to the app's own playlists.
                            onSourceTopPlaylist = { song ->
                                if (song.localUri != null) {
                                    offlinePlaylistTarget = listOf(song)
                                } else {
                                    viewModel.loadPlaylists()
                                    playlistTarget = listOf(song)
                                }
                            },
                            searchingAddons = searchSource == SearchSource.ADDONS,
                            addonResults = addonResults,
                            searchingSpotify = searchSource == SearchSource.SPOTIFY,
                            spotifyResults = spotifyResults,
                            addonHistory = viewModel.addonSearchHistory.collectAsStateWithLifecycle().value,
                            onAddonHistoryClick = { term ->
                                viewModel.onQueryChange(term)
                                viewModel.submitSearch()
                            },
                            onAddonHistoryRemove = viewModel::removeAddonSearch,
                            onAddonHistoryClear = viewModel::clearAddonSearchHistory,
                            // The same queue opening the Library's Songs page and
                            // tapping the row there would give; the addons'
                            // hits play as a list of their own.
                            onLibrarySongClick = { songs, index ->
                                // Spotify's hits play through their YouTube Music
                                // matches; a row still matching is matched first.
                                if (searchSource == SearchSource.SPOTIFY) {
                                    viewModel.playSpotifyResult(index) { resolved, at ->
                                        playFrom(
                                            resolved,
                                            at,
                                            QueueSource(
                                                context.getString(R.string.spotify),
                                                PlaybackSourceType.BROWSE,
                                                "spotify:search",
                                            ),
                                        )
                                    }
                                } else playFrom(
                                    songs,
                                    index,
                                    if (searchSource == SearchSource.ADDONS) {
                                        QueueSource(
                                            context.getString(R.string.search_source_addons),
                                            PlaybackSourceType.BROWSE,
                                            "addons:search",
                                        )
                                    } else {
                                        QueueSource(
                                            context.getString(R.string.library),
                                            PlaybackSourceType.BROWSE,
                                            librarySource.browseId,
                                        )
                                    },
                                )
                            },
                        )
                        TAB_PLAYLISTS -> {
                            val columns = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.playlistsGridColumns
                                .collectAsStateWithLifecycle().value
                            com.sudhanshu.musicpaglu.ui.components.PlaylistsPageSwitch(
                                spotify = {
                                    com.sudhanshu.musicpaglu.ui.screens.SpotifyPlaylistsGrid(
                                        gridState = playlistsSpotifyGridState,
                                        columns = columns,
                                        onItemClick = onLibraryItemClick,
                                        onItemLongPress = onBrowseLongPress,
                                        contentPadding = listPadding,
                                    )
                                },
                                server = { source ->
                                    com.sudhanshu.musicpaglu.ui.screens.ServerPlaylistsGrid(
                                        source = source,
                                        columns = columns,
                                        onItemClick = onLibraryItemClick,
                                        onItemLongPress = onBrowseLongPress,
                                        contentPadding = listPadding,
                                    )
                                },
                            ) { filter ->
                                val items = com.sudhanshu.musicpaglu.ui.screens.rememberOwnPlaylists(
                                    (libraryState as? UiState.Success)?.data?.shelves.orEmpty(),
                                    localPlaylistItems,
                                    filter,
                                )
                                val local = filter == com.sudhanshu.musicpaglu.ui.components.PlaylistsFilter.LOCAL
                                if (local && items.isEmpty()) {
                                    com.sudhanshu.musicpaglu.ui.screens.NoPlaylists(listPadding)
                                } else if (libraryState is UiState.Success || items.isNotEmpty()) {
                                    LibraryGridPage(
                                        shelf = HomeShelf(YtMusicRepository.PLAYLISTS_SHELF, items),
                                        // All keeps its place; a filtered list has its own.
                                        gridState = if (filter == com.sudhanshu.musicpaglu.ui.components.PlaylistsFilter.ALL) {
                                            playlistsGridState
                                        } else {
                                            rememberLazyGridState()
                                        },
                                        // Two or three across on a phone: the page's own grid button.
                                        columns = columns,
                                        onItemClick = onLibraryItemClick,
                                        onItemLongPress = onBrowseLongPress,
                                        // A new playlist is made on YouTube Music.
                                        onNewPlaylist = if (signedIn && !local) {
                                            { creatingPlaylist = true }
                                        } else {
                                            null
                                        },
                                        contentPadding = listPadding,
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        if (libraryState is UiState.Loading) {
                                            CircularProgressIndicator()
                                        } else {
                                            TextButton(
                                                onClick = if (signedIn) {
                                                    viewModel::loadLibrary
                                                } else {
                                                    { webSession = WebSessionMode.SIGN_IN }
                                                },
                                            ) {
                                                Text(stringResource(if (signedIn) R.string.retry else R.string.sign_in))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            val openLibraryTab: (Int) -> Unit = { tab ->
                                val id = librarySource.browseId
                                folderTabs[id] = tab
                                onLibraryItemClick(
                                    ShelfItem(
                                        title = context.getString(R.string.library),
                                        subtitle = "",
                                        thumbnailUrl = null,
                                        videoId = null,
                                        browseId = id,
                                    ),
                                )
                            }
                            // Its Songs / Artists / Albums page, listed while the
                            // Library is up, so the first tap slides in a full page.
                            LaunchedEffect(librarySource) { viewModel.warmLibrary(librarySource.browseId) }
                            val keptTop by viewModel.libraryTop.collectAsStateWithLifecycle()
                            LibraryHomeScreen(
                                source = librarySource,
                                signedIn = signedIn,
                                feed = (libraryFeed ?: keptTop)?.takeIf { it.source == librarySource },
                                accent = pageAccent(),
                                listState = libraryListState,
                                currentSong = player.song,
                                onSuggestionClick = { suggestion, rowTitle ->
                                    val item = suggestion.item
                                    val seed = suggestion.seed
                                    val songs = suggestion.songs
                                    val groupType = suggestion.groupType
                                    val browseId = item.browseId
                                    val song = shelfSong(item)
                                    when {
                                        // A station off a YouTube Music track.
                                        suggestion.radio && seed != null -> startRadioFrom(seed, false)
                                        // A mix of what is on the device, played
                                        // in the order it was dealt in.
                                        suggestion.radio && songs != null -> playFrom(
                                            songs,
                                            0,
                                            QueueSource(item.title, PlaybackSourceType.BROWSE),
                                        )
                                        groupType != null && songs != null && browseId != null ->
                                            viewModel.openSongGroup(
                                                browseId,
                                                item.title,
                                                item.subtitle,
                                                item.thumbnailUrl,
                                                groupType,
                                                songs,
                                            )
                                        // A song off one of YouTube Music's rows
                                        // plays the way it does on Home.
                                        song != null -> playRadio(
                                            song,
                                            QueueSource(rowTitle.ifBlank { libraryLabel }, PlaybackSourceType.HOME),
                                        )
                                        browseId != null -> viewModel.openDetail(
                                            browseId = browseId,
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            thumbnailUrl = item.thumbnailUrl,
                                            type = if (suggestion.round) BrowseType.ARTIST else BrowseType.OTHER,
                                        )
                                    }
                                },
                                onSuggestionLongPress = { suggestion ->
                                    val seed = suggestion.seed
                                    val songs = suggestion.songs
                                    when {
                                        seed != null -> openSongMenu(seed)
                                        songs != null -> openBrowseMenu(
                                            BrowseTarget(
                                                browseId = null,
                                                title = suggestion.item.title,
                                                subtitle = suggestion.item.subtitle,
                                                thumbnailUrl = suggestion.item.thumbnailUrl,
                                                type = suggestion.groupType ?: BrowseType.PLAYLIST,
                                                songs = songs,
                                            ),
                                        )
                                        // The same menu a card on any shelf has.
                                        else -> onShelfLongPress(suggestion.item)
                                    }
                                },
                                onSongClick = { songs, index, rowTitle ->
                                    playFrom(
                                        songs,
                                        index,
                                        QueueSource(rowTitle, PlaybackSourceType.BROWSE, librarySource.browseId),
                                    )
                                },
                                onSongLongPress = openSongMenu,
                                // The Playlists page itself: its tab when it is on the bar,
                                // else the same page opened under the Library (see [NavParent]).
                                onOpenPlaylists = {
                                    com.sudhanshu.musicpaglu.ui.components.PlaylistsSource.reset()
                                    selectedTab = TAB_PLAYLISTS
                                },
                                onOpenArtists = { openLibraryTab(1) },
                                onOpenAlbums = { openLibraryTab(2) },
                                onOpenSongs = { openLibraryTab(0) },
                                extraLinks = libraryExtraLinks(),
                                onLinkClick = onLibraryItemClick,
                                onSignIn = { webSession = WebSessionMode.SIGN_IN },
                                refreshing = libraryRedealing || MainViewModel.Feed.LIBRARY in refreshing,
                                onRefresh = {
                                    libraryRedealing = true
                                    viewModel.refresh(MainViewModel.Feed.LIBRARY)
                                    libraryDeals++
                                },
                                pullState = libraryPull,
                                contentPadding = listPadding,
                            )
                        }
                    }
                    }
                }
                // Home, kept while another page is up. After the pages, so that
                // this is composed in the same pass in which they let go of it.
                keptHome.OffStage(pages) { keptHomeContent(false) }

                // ---- Settings sub-screen overlays ----
                // When a sub-screen is opened from Settings, AnimatedContent keeps
                // "settings" as target so SettingsSheet stays mounted with its scroll.
                // Each overlay is wrapped in an opaque Surface so it fully obscures
                // the preserved SettingsSheet beneath — without it, both screens bleed
                // through each other and text becomes unreadable.
                //
                // Composed ahead of the top bar, inside the page's own Box: out at
                // the root they were drawn over the bar and swallowed its taps, so
                // these pages had no status-bar scrim, title or back button, and
                // Discord (pushed over Account) was covered by the page it opened
                // from — hence skipped while it is up.
                // These pages sit outside the AnimatedContent that feeds every
                // other page's scroll into the glass bar, so they hand their
                // scroll to it themselves; without this the bar stayed
                // expanded on Account & integrations and the rest.
                val subPageBarScroll = if (glassActive || googleNavBar || pagesSplit.docked) Modifier.nestedScroll(navBarScroll) else Modifier
                when (settingsSubScreen.takeUnless { showDiscord || showSpotify }) {
                    // "account_scrobbling", "sources" and "listen_together" are
                    // pages in the transition above, not overlays.
                    "equalizer" -> {
                        Surface(
                            modifier = Modifier.fillMaxSize().then(subPageBarScroll),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            EqualizerScreen(contentPadding = listPadding)
                        }
                    }
                    LIBRARY_DUPLICATES_SCREEN -> {
                        Surface(
                            modifier = Modifier.fillMaxSize().then(subPageBarScroll),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            // Read again each time the page opens, so a song added since shows.
                            LaunchedEffect(Unit) { viewModel.loadLibraryDuplicates() }
                            val duplicates by viewModel.libraryDuplicates.collectAsStateWithLifecycle()
                            val duplicatesTitle = stringResource(R.string.library_duplicates)
                            // A fresh page each time it opens, unfiltered.
                            DisposableEffect(Unit) { onDispose { duplicatesQuery = "" } }
                            LibraryDuplicatesScreen(
                                state = duplicates,
                                query = duplicatesQuery,
                                contentPadding = listPadding,
                                onPlayCopy = { song ->
                                    playFrom(listOf(song), 0, QueueSource(duplicatesTitle, PlaybackSourceType.BROWSE))
                                },
                            )
                        }
                    }
                }
                }
                }

                NonInlineBoxBlock {
                // Local Music has no artwork to wash the top inset in, so it renders with
                // the ordinary bounded status bar rather than the artwork gradient used by
                // album/artist/playlist pages. Downloads is the same page, and the tab row
                // it now carries sits directly under the bar, so it needs that same plain
                // treatment rather than a release-style colour wash over its tabs.
                //
                // A downloaded playlist's page is under `local:` too and is none of that: it
                // has a cover and a track list, so it takes the bar every other release page
                // takes. Hence the folder question rather than the prefix.
                //
                // Computed here beside its only uses (after AnimatedContent's large
                // capture) so R8's register allocator does not carry this boolean across
                // a 140+-arg invoke-direct/range and clobber its low register.
                val isLocalDetail = detail?.browseId.isDeviceFolder()

                // The top-bar footprint is transparent on every page so the
                // shared app-level gradient is continuous; its controls float
                // as separate circles in both the glass and blur materials.
                val isDetailVisible = detail != null &&
                    (detail.type == BrowseType.ALBUM ||
                        detail.type == BrowseType.PLAYLIST ||
                        detail.type == BrowseType.ARTIST) &&
                    !isLocalDetail && !showDiscord && !showHistory && !showSettings &&
                    !showAccountScrobbling && !showSources && !showListenTogether && !showEqualizer &&
                    !showStats
                val chromePageColor = if (isDetailVisible) {
                    detailPalette.background
                } else {
                    MaterialTheme.colorScheme.background
                }
                // This is the bottom floor itself turned upside down, not a
                // separately maintained approximation. Both edges therefore
                // share the same curve, height and page-aware colour — including
                // the white theme background in light mode.
                // On an artist page the photograph and logo run up under the status
                // bar, and a fade across them would only muddy them. It comes in as
                // the page scrolls past that header, when content starts passing
                // under the bar and needs the cover.
                val artistListState = detail
                    ?.takeIf { isDetailVisible && it.type == BrowseType.ARTIST }
                    ?.let { detailListStates.getOrPut(it.browseId) { LazyListState() } }
                // Album, playlist and artist pages take no fade at all: their
                // picture runs up under the bar and the rows go under the
                // picture, so nothing passes under the bar that needs covering.
                val detailHeaderUp = isDetailVisible && detailActiveShelf == null
                val topFadeAlpha by remember(artistListState, detailHeaderUp) {
                    derivedStateOf {
                        if (detailHeaderUp) return@derivedStateOf 0f
                        val list = artistListState ?: return@derivedStateOf 1f
                        if (list.firstVisibleItemIndex > 0) return@derivedStateOf 1f
                        val header = list.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == 0 }?.size?.toFloat()
                            ?: return@derivedStateOf 0f
                        ((list.firstVisibleItemScrollOffset - header * TOP_FADE_START) /
                            (header * TOP_FADE_RAMP)).coerceIn(0f, 1f)
                    }
                }
                // On the main tabs, what scrolls up under the top of the screen
                // is blurred, more and more toward the top, under the fade
                // below. Off in Settings › Performance, and with "Reduce
                // dynamic blur", which [TopFadeBlur] answers to itself.
                val topBarBlurOn by AppSettings.topBarBlur.collectAsStateWithLifecycle()
                val onMainTab = detail == null && selectedMoodGenre == null &&
                    libraryShowAll == null && !showSpotify && !showDiscord && !showHistory &&
                    !showSettings && !showAccountScrobbling && !showSources && !showListenTogether &&
                    !showEqualizer && !showStats
                // The Library's own lists (its Songs, Artists and Albums) take
                // the main tabs' blur too, in place of the page-coloured fade
                // they had at the top of the screen.
                val libraryListUp = detail != null && pageKey == detail.browseId && isLocalDetail
                // Album, artist and playlist pages too: their controls no longer
                // hold under the bar, and the list runs on up under its blur.
                // Coming in as the header goes up, so the artwork is not
                // blurred where it rests.
                val detailListUp = detail != null && pageKey == detail.browseId
                // Over those pages the blur comes in as their header scrolls up
                // under the bar, as the artist page's fade did: none over the
                // picture at rest.
                val blurListState = detail
                    ?.takeIf { isDetailVisible }
                    ?.let { detailListStates.getOrPut(it.browseId) { LazyListState() } }
                val detailBlurAlpha by remember(blurListState) {
                    derivedStateOf {
                        val list = blurListState ?: return@derivedStateOf 0f
                        if (list.firstVisibleItemIndex > 0) return@derivedStateOf 1f
                        val header = list.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == 0 }?.size?.toFloat()
                            ?: return@derivedStateOf 0f
                        ((list.firstVisibleItemScrollOffset - header * TOP_FADE_START) /
                            (header * TOP_FADE_RAMP)).coerceIn(0f, 1f)
                    }
                }
                // A Settings page: the blur comes in as its name docks in the bar.
                val settingsPageUp = showSettings && settingsPageSection != null && settingsSubScreen == null
                // Stats the same way, as "Your Stats" docks.
                val statsPageUp = pageKey == "stats"
                androidx.compose.animation.AnimatedVisibility(
                    visible = topBarBlurOn && (onMainTab || detailListUp || settingsPageUp || statsPageUp),
                    // Over a page as it opens, fading for as long as the page
                    // takes to come (and back in as it closes), not gone at once.
                    enter = androidx.compose.animation.fadeIn(tween(com.sudhanshu.musicpaglu.ui.components.PAGE_CHROME_MS, easing = FastOutSlowInEasing)),
                    exit = androidx.compose.animation.fadeOut(tween(com.sudhanshu.musicpaglu.ui.components.PAGE_CHROME_MS, easing = FastOutSlowInEasing)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Box(
                        Modifier.graphicsLayer {
                            alpha = when {
                                onMainTab || libraryListUp -> 1f
                                settingsPageUp && !detailListUp -> com.sudhanshu.musicpaglu.ui.screens.SettingsTitleDock.progress()
                                statsPageUp -> com.sudhanshu.musicpaglu.ui.screens.StatsTitleDock.progress()
                                else -> detailBlurAlpha
                            }
                        },
                    ) {
                        com.sudhanshu.musicpaglu.ui.components.TopFadeBlur(
                            hazeState = hazeState,
                            pageColor = chromePageColor,
                        )
                    }
                }
                // Library folders and artist pages take the long, gradual fade
                // from just below the bar's controls; everywhere else, the
                // Library's own page included, keeps Home's short one.
                if (onMainTab || (libraryListUp && topBarBlurOn)) {
                    // No fade to the page's colour on the main tabs and the
                    // Library's lists: what scrolls up there goes under the blur alone.
                } else if (detail != null && pageKey == detail.browseId &&
                    (isLocalDetail || detail.type == BrowseType.ARTIST)
                ) {
                    // Over an open page, with the blur or without it: the rows now
                    // run up under the bar and its docked name, which wants the
                    // page's colour behind it to read. In as the header goes up.
                    TopFadeScrim(
                        pageColor = chromePageColor,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .graphicsLayer { alpha = if (detailListUp) detailBlurAlpha else topFadeAlpha },
                    )
                } else {
                    BottomFadeScrim(
                        pageColor = chromePageColor,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .rotate(180f)
                            .graphicsLayer { alpha = if (detailListUp) detailBlurAlpha else topFadeAlpha },
                    )
                }
                // The open page's name, docked in the bar: over the blur and the
                // fade, under the bar's buttons. See [DockedTitles].
                if (detailListUp) {
                    com.sudhanshu.musicpaglu.ui.screens.DockedTitles.byPage[detail?.browseId]?.invoke()
                }
                // A Settings page's name, docked in the bar: see [SettingsTitleDock].
                if (settingsPageUp && !detailListUp) com.sudhanshu.musicpaglu.ui.screens.SettingsTitleDock.Overlay()
                // "Your Stats", the same way.
                if (statsPageUp) com.sudhanshu.musicpaglu.ui.screens.StatsTitleDock.Overlay()
                // The Explore page's name, the same way.
                if (selectedTab == TAB_EXPLORE && selectedMoodGenre == null && detail == null && !showSettings) {
                    com.sudhanshu.musicpaglu.ui.screens.ExploreTitleDock.Overlay()
                }

                // Home with nothing opened over it: the page whose mark is pinned in
                // the top left and whose refresh is the mark spinning.
                // [rootTab] is that tab, or none: the Podcasts page is one more
                // such page, with a mark and a "…" menu of its own.
                val homeRoot = rootTab == TAB_HOME
                val podcastsRoot = rootTab == TAB_PODCASTS
                // The Library with nothing opened over it, whose heading carries
                // the same mark and the same pull as Home's.
                val libraryRoot = pageKey == "$TAB_KEY$TAB_LIBRARY"
                // A library folder's Songs / Artists / Albums tabs sit up in the
                // bar between the back button and the account photo, as one
                // glass pill, so the list scrolls all the way up under them.
                // Tapping the picked tab opens its view and sort options.
                val folderSearchId = detail?.browseId?.takeIf {
                    isLocalDetail && detailActiveShelf == null && !showDiscord && !showHistory &&
                        settingsSubScreen == null && !showAccountScrobbling && !showSources &&
                        !showListenTogether && !showEqualizer && !showSettings && !showStats
                }
                // The folder showing again because the page opened over it
                // closed, rather than the folder being opened.
                val lastDetailDepth = remember { intArrayOf(0) }
                val folderReturns = folderSearchId != null && detailStack.size < lastDetailDepth[0]
                androidx.compose.runtime.SideEffect { lastDetailDepth[0] = detailStack.size }
                val folderSearch: (@Composable () -> Unit)? = folderSearchId?.let { folderId ->
                    @Composable {
                        LibraryFolderTabPill(
                            selectedTab = folderTabs[folderId] ?: 0,
                            onSelectTab = { folderTabs[folderId] = it },
                            onReopenTab = { folderSortMenuFor = folderId },
                            deviceTabs = folderId == "local:all",
                            hazeState = hazeState,
                            // Back from a page opened out of the folder, they
                            // are uncovered as that page shrinks away.
                            modifier = Modifier.behindLaunchOnto(folderId),
                        )
                    }
                }
                // The folder under a page opened out of one of its cards: its
                // tabs stay drawn where they were, behind that page. Only while
                // the page launches or closes: once it is up and still, or if
                // it came up with no launch, the tabs are not there at all.
                val coveredFolderId = launchBack?.first?.takeIf {
                    it.isDeviceFolder() && detail != null && pageKey == detail.browseId &&
                        DialLaunch.covers(pageKey, pageTransitionState.currentState, pageTransitionState.targetState)
                }
                // The detected duplicates page is searched from the bar too.
                val duplicatesSearch: (@Composable () -> Unit)? =
                    if (settingsSubScreen == LIBRARY_DUPLICATES_SCREEN && !showDiscord && !showSpotify) {
                        @Composable {
                            LibrarySearchField(
                                query = duplicatesQuery,
                                onQueryChange = { duplicatesQuery = it },
                            )
                        }
                    } else {
                        null
                    }
                // Settings' one search field. Composed here so it draws over the
                // page and wears the back button's glass, but placed wherever the
                // page's space for it is: it rises with the page and, as it does,
                // its left edge draws in until it fits beside the back button.
                //
                // Opening one of Settings' pages, it shrinks away as the page
                // slides in rather than blinking out, and grows back as the
                // main page returns. Opening or closing Settings itself, it
                // comes and goes with the page, as before.
                val settingsSearchShown = remember { Animatable(if (settingsRoot) 1f else 0f) }
                LaunchedEffect(settingsRoot, showSettings) {
                    val target = if (settingsRoot) 1f else 0f
                    val stepping = showSettings && (
                        pageTransitionState.currentState == "settings" ||
                            pageTransitionState.currentState in SETTINGS_PAGE_KEYS ||
                            pageTransitionState.currentState.startsWith(SETTINGS_SECTION_KEY_PREFIX)
                        )
                    if (reduceAnimationSetting || !stepping) {
                        settingsSearchShown.snapTo(target)
                    } else {
                        settingsSearchShown.animateTo(
                            target,
                            if (settingsRoot) {
                                tween(260, delayMillis = 80, easing = FastOutSlowInEasing)
                            } else {
                                tween(200, easing = FastOutLinearInEasing)
                            },
                        )
                    }
                }
                val settingsSearchLingers by remember {
                    derivedStateOf { settingsSearchShown.value > 0f }
                }
                val settingsSearch: (@Composable () -> Unit)? =
                    if (settingsRoot || (showSettings && settingsSearchLingers)) {
                        @Composable {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { settingsSearchDock.slotBounds = it.boundsInRoot() },
                            ) {
                                com.sudhanshu.musicpaglu.ui.screens.SettingsDockingSearchField(
                                    state = settingsSearchDock,
                                    query = settingsQuery,
                                    onQueryChange = { settingsQuery = it },
                                    surface = artworkPageSurface(shape = CircleShape, hazeState = hazeState),
                                    shown = { settingsSearchShown.value },
                                    // Fades with the page under a back swipe, by the field's own
                                    // alpha: a layer of its own over its glass drew nothing.
                                    fade = { 1f - 0.65f * detailBackProgress.value.coerceIn(0f, 1f) },
                                )
                            }
                        }
                    } else {
                        null
                    }
                // An album, playlist or artist page wears its artwork's
                // colours, so the bar's glass over it keeps the stock look
                // rather than the user's Liquid Glass tint and transparency.
                val onArtworkPage = detail != null && !showStats && !showSettings &&
                    !showAccountScrobbling && !showSources && !showListenTogether &&
                    !showEqualizer && !showDiscord && !showHistory
                if (coveredFolderId != null) {
                    LibraryFolderTabsCovered(
                        selectedTab = folderTabs[coveredFolderId] ?: 0,
                        deviceTabs = coveredFolderId == "local:all",
                        coveringPage = pageKey,
                        hazeState = hazeState,
                    )
                }
                CompositionLocalProvider(
                    LocalGlassFollowsOptions provides !onArtworkPage,
                    com.sudhanshu.musicpaglu.ui.components.LocalOnArtworkPage provides onArtworkPage,
                ) {
                FrostedTopBar(
                    title = when {
                        // Home's and the Podcasts page's titles are in their marks.
                        rootTab == TAB_HOME || rootTab == TAB_PODCASTS -> ""
                        showStats && !showSettings && settingsSubScreen == null -> stringResource(R.string.stats)
                        showSpotify && detail == null -> stringResource(R.string.spotify)
                        showDiscord -> "Discord"
                        showHistory -> when (historyMode) {
                            HistoryMode.YOUTUBE -> stringResource(R.string.history)
                            HistoryMode.DIAL_SONGS -> stringResource(R.string.recently_played_songs)
                            HistoryMode.DIAL_ARTISTS -> stringResource(R.string.recent_artists)
                        }
                        libraryShowAll != null && detail == null -> libraryShowAll?.title.orEmpty()
                        showAccountScrobbling -> stringResource(R.string.account_scrobbling)
                        showSources -> stringResource(R.string.sources)
                        showListenTogether -> stringResource(R.string.listen_together)
                        showEqualizer -> stringResource(R.string.equalizer)
                        settingsSubScreen == LIBRARY_DUPLICATES_SCREEN -> stringResource(R.string.library_duplicates)
                        showSettings -> stringResource(settingsPageSection?.title ?: R.string.settings)
                        detail != null && detailActiveShelf != null -> detailActiveShelf?.title.orEmpty()
                        detail != null -> detail.title
                        selectedMoodGenre != null -> selectedMoodGenre?.title.orEmpty()
                        else -> pageTabs.getValue(selectedTab).let {
                            if (it.label == "Play") stringResource(R.string.listen_now) else it.label
                        }
                    },
                    // Every page, in either material, uses separated floating
                    // circles over the shared gradient — no full-width pane.
                    transparentBackdrop = true,
                    artworkPageChrome = true,
                    backButtonHazeState = hazeState,
                    // Settings' search runs to the bar's edge: nothing sits after it.
                    actionsShown = !settingsRoot,
                    trailingTitle = if (detail != null && detailActiveShelf != null) detail.title else null,
                    // A library folder (Downloads, YouTube Music, a server…) and
                    // the Spotify library say which one they are up here.
                    inlineTitle = when {
                        showSpotify && detail == null -> stringResource(R.string.spotify)
                        isLocalDetail && detail != null && detailActiveShelf == null -> detail.title
                        else -> null
                    },
                    // Search has no large in-list header to hand the title back to —
                    // the field takes that space — so its bar title is always up.
                    scrolled = when {
                        showStats || showSettings || showAccountScrobbling || showSources || showListenTogether ||
                            showEqualizer ||
                            showDiscord || showHistory ||
                            (libraryShowAll != null && detail == null) ||
                            (detail != null && detailActiveShelf != null) ||
                            selectedMoodGenre != null -> true
                        detail != null -> detailScrolled
                        else -> scrolled || selectedTab == TAB_SEARCH
                    },
                    // Home, the Podcasts page and the Library show a pull in their
                    // own marks, so the bar's puck stays put on all three.
                    refreshing = rootTab != TAB_HOME && rootTab != TAB_PODCASTS && !libraryRoot && (
                        (currentFeed != null && currentFeed in refreshing) ||
                            (currentFeed == null && detail != null && detail.browseId in detailRefreshing)
                        ),
                    pullFraction = {
                        when {
                            rootTab == TAB_HOME || rootTab == TAB_PODCASTS || libraryRoot -> 0f
                            currentPull != null -> currentPull.distanceFraction
                            detail != null -> detailPull?.distanceFraction ?: 0f
                            else -> 0f
                        }
                    },
                    onBack = when {
                        showStats && detail == null && !showSettings && settingsSubScreen == null -> ({ showStats = false })
                        showSpotify && detail == null -> ({ showSpotify = false })
                        showDiscord -> ({ showDiscord = false })
                        showHistory -> ({ showHistory = false })
                        libraryShowAll != null && detail == null -> ({ libraryShowAll = null })
                        showAccountScrobbling -> ({
                            showAccountScrobbling = false
                            if (settingsSubScreen == "account_scrobbling") settingsSubScreen = null
                        })
                        showSources -> ({
                            showSources = false
                            if (settingsSubScreen == "sources") settingsSubScreen = null
                        })
                        showListenTogether -> closeListenTogether
                        showEqualizer -> ({ showEqualizer = false })
                        settingsSubScreen != null -> ({ settingsSubScreen = null })
                        showSettings && settingsPageSection != null -> ({ MenuNav.settingsSection = null })
                        showSettings -> ({ showSettings = false })
                        com.sudhanshu.musicpaglu.ui.components.PlaylistEdit.isOn(detail?.browseId) ->
                            ({ com.sudhanshu.musicpaglu.ui.components.PlaylistEdit.end() })
                        detailActiveShelf != null -> ({ detailActiveShelf = null })
                        detail != null -> ({ closeDetailPage(); Unit })
                        selectedMoodGenre != null -> ({ viewModel.closeMoodGenre(); Unit })
                        rootTab == TAB_PLAYLISTS &&
                            com.sudhanshu.musicpaglu.ui.components.NavParent.playlistsUnderLibrary(selectedTab, barPages, TAB_PLAYLISTS) ->
                            ({
                                val source = com.sudhanshu.musicpaglu.ui.components.PlaylistsSource
                                if (source.isFiltered) source.reset() else selectedTab = TAB_LIBRARY
                            })
                        else -> null
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                    // Only on the Search tab itself, not on anything pushed over it.
                    accessory = if (
                        selectedTab == TAB_SEARCH && detail == null && selectedMoodGenre == null &&
                        libraryShowAll == null && !showSettings && !showAccountScrobbling &&
                        !showSources && !showListenTogether && !showEqualizer && !showDiscord &&
                        !showHistory && !showStats
                    ) {
                        {
                            // The search field lives up here in the bar, beside the
                            // account photo, so it answers the nav bar's Search tap
                            // itself: focus and keyboard, the way the page used to.
                            val keyboard = LocalSoftwareKeyboardController.current
                            LaunchedEffect(searchFocusRequested) {
                                if (searchFocusRequested) {
                                    searchFieldFocus.requestFocus()
                                    keyboard?.show()
                                    searchFocusRequested = false
                                }
                            }
                            SearchField(
                                query = query,
                                onQueryChange = viewModel::onQueryChange,
                                onSubmit = viewModel::submitSearch,
                                focusRequester = searchFieldFocus,
                                // The bar's own glass, as Settings' search wears,
                                // rather than a flat tint over the page.
                                containerColor = Color.Transparent,
                                shape = CircleShape,
                                height = 44.dp,
                                modifier = artworkPageSurface(shape = CircleShape, hazeState = hazeState),
                                placeholder = if (PodcastSearch.active.collectAsStateWithLifecycle().value) {
                                    stringResource(R.string.search_podcasts_hint)
                                } else if (searchSource == SearchSource.ADDONS) {
                                    stringResource(R.string.search_addons_hint)
                                } else if (searchSource == SearchSource.SPOTIFY) {
                                    stringResource(R.string.search_spotify_hint)
                                } else {
                                    org.jetbrains.compose.resources.stringResource(
                                        if (searchSource == SearchSource.LIBRARY) {
                                            SharedRes.string.search_library_hint
                                        } else {
                                            SharedRes.string.search_hint
                                        },
                                    )
                                },
                            )
                        }
                    } else {
                        folderSearch ?: duplicatesSearch ?: settingsSearch
                    },
                    // A folder's tabs pop in with its back button.
                    accessoryPopsIn = folderSearchId != null,
                    // Back from an album or artist opened out of the folder,
                    // they are simply there again, like the back button.
                    accessoryReturns = folderReturns,
                    accessoryCovered = coveredFolderId != null,
                    pageSearchId = detail?.browseId?.takeIf { detailActiveShelf == null && !showStats },
                    actions = actions@{
                        // Editing a playlist: the pill is its Cancel or Save alone.
                        if (com.sudhanshu.musicpaglu.ui.components.PlaylistEdit.isOn(detail?.browseId) && !showSettings) {
                            com.sudhanshu.musicpaglu.ui.components.PlaylistEditActions(viewModel)
                            return@actions
                        }
                        // This is intentionally scoped to Listen together: the
                        // round-trip time is meaningful while coordinating a
                        // party, but would be noise in the rest of the app.
                        if (showListenTogether) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                when (val state = partyServerStatus) {
                                    is ServerConnectionState.CustomFallback -> {
                                        Icon(
                                            Icons.Rounded.CloudOff,
                                            contentDescription = stringResource(R.string.listen_together_top_bar_fallback, stringResource(R.string.listen_together_ping, state.latencyMs)),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.listen_together_ping, state.latencyMs),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                        )
                                    }
                                    is ServerConnectionState.CustomOnline -> {
                                        Text(
                                            text = stringResource(R.string.listen_together_ping, state.latencyMs),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                    is ServerConnectionState.DefaultOnline -> {
                                        Text(
                                            text = stringResource(R.string.listen_together_ping, state.latencyMs),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                    ServerConnectionState.Checking -> {
                                        Text(
                                            text = stringResource(R.string.listen_together_server_checking),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    ServerConnectionState.Offline -> {
                                        Text(
                                            text = stringResource(R.string.listen_together_server_offline_dash),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        // No update icon on Home: the notice says it once, and Settings can check again.
                        if (!showSettings && !showAccountScrobbling) {
                            // Left of the account photo, and only on Library itself:
                            // which library the page reads, and the song history —
                            // a record of what was played, which reads as that
                            // tab's business rather than every tab's. The menu is
                            // [LibraryMenu], composed with the other overlays below.
                            if (!showHistory && !showStats && !showDiscord && !showSpotify &&
                                libraryShowAll == null && detail == null && selectedTab == TAB_LIBRARY
                            ) {
                                IconButton(
                                    onClick = { libraryMenuOpen = true },
                                    modifier = Modifier.tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.LIBRARY_MENU),
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreHoriz,
                                        contentDescription = stringResource(R.string.library_menu),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            // Left of the account photo, and only on a Library
                            // "Show all" grid — the same control the Downloads
                            // folder offers (see `LocalSearchField`), adapted to
                            // the one thing a playlist or album card carries: a
                            // title.
                            // The menu is a [LibraryChoiceMenu], composed with
                            // the other overlays below.
                            if (libraryShowAll != null && detail == null && !showStats) {
                                IconButton(onClick = { librarySortMenuOpen = true }) {
                                    Icon(
                                        Icons.Rounded.Sort,
                                        contentDescription = stringResource(R.string.sort_library),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            // Left of the account photo, and only on an album or
                            // playlist page — an artist page has no single track
                            // list to reorder, and the device folders already
                            // carry this same control themselves (see
                            // `LocalSearchField`).
                            if (detail != null && !isLocalDetail && detail.type != BrowseType.ARTIST && !showStats &&
                                detail.browseId != com.sudhanshu.musicpaglu.ui.components.PODCAST_SUBSCRIPTIONS_ID
                            ) {
                                // The menu itself is [FrostedSortMenu], composed
                                // with the app's other frosted overlays further
                                // down — in the main hierarchy, where the haze
                                // can see the content it blurs.
                                IconButton(onClick = { songSortMenuOpen = true }) {
                                    Icon(
                                        Icons.Rounded.Sort,
                                        contentDescription = stringResource(R.string.sort_songs),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            // An artist page's favourite star, then its radio,
                            // left of the ⋯ that takes the account photo's
                            // place (below) — see [ArtistChrome].
                            if (detail != null && detail.type == BrowseType.ARTIST && detailActiveShelf == null && !showStats) {
                                com.sudhanshu.musicpaglu.ui.components.ArtistRadioButton(detail.browseId)
                            }
                            // Left of the account photo, on Home itself: the
                            // dial's settings. The menu is [HomeDialMenu],
                            // composed with the other frosted overlays below.
                            if (rootTab == TAB_HOME) {
                                IconButton(
                                    onClick = { dialMenuOpen = true },
                                    modifier = Modifier.tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.DIAL_MENU),
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreHoriz,
                                        contentDescription = stringResource(R.string.home_dial_menu),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            // The same place on the Playlists page: its filter and
                            // its grid's columns.
                            if (rootTab == TAB_PLAYLISTS) {
                                com.sudhanshu.musicpaglu.ui.components.PlaylistsTopActions()
                            }
                            // The Podcasts page's Subscriptions (its library), left of its ⋯.
                            if (rootTab == TAB_PODCASTS && signedIn) {
                                IconButton(onClick = {
                                    viewModel.openDetail(
                                        browseId = com.sudhanshu.musicpaglu.ui.components.PODCAST_SUBSCRIPTIONS_ID,
                                        title = context.getString(R.string.subscriptions),
                                        subtitle = "",
                                        thumbnailUrl = null,
                                    )
                                }) {
                                    Icon(
                                        Icons.Rounded.Subscriptions,
                                        contentDescription = stringResource(R.string.subscriptions),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            // The same place on the Podcasts page: its dial's settings.
                            if (rootTab == TAB_PODCASTS) {
                                IconButton(onClick = { PodcastsTab.menuOpen = true }) {
                                    Icon(
                                        Icons.Rounded.MoreHoriz,
                                        contentDescription = stringResource(R.string.podcasts_dial_menu),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            // Left of the account photo, and only there while
                            // there is a batch to report on — see
                            // [TopBarDownloadButton], which decides that for
                            // itself rather than being told.
                            TopBarDownloadButton(onClick = { showDownloadManager = true })
                            // An album or playlist page puts its own ⋯ where
                            // the photo goes: see [ReleaseChrome].
                            if (detailActiveShelf == null && !showStats &&
                                com.sudhanshu.musicpaglu.ui.components.ReleaseChrome.owns(detail?.browseId) &&
                                com.sudhanshu.musicpaglu.ui.components.ReleaseChrome.hasMore
                            ) {
                                com.sudhanshu.musicpaglu.ui.components.ReleaseMoreButton()
                            } else if (detail != null && detailActiveShelf == null && !showStats &&
                                detail.type == BrowseType.ARTIST && com.sudhanshu.musicpaglu.ui.components.ArtistChrome.menuOffered(detail.browseId)
                            ) {
                                // An artist page's ⋯: pin them or their radio to
                                // the speed dial, share their channel, or show
                                // only what is on this device. The menu is
                                // [FrostedArtistMenu], composed with the other
                                // frosted overlays further down so its glass sees
                                // the page.
                                com.sudhanshu.musicpaglu.ui.components.ArtistMoreButton(onClick = { artistMenuOpen = true })
                            } else TopBarAccountButton(
                                account = account,
                                onClick = {
                                    // The placeholder account reads as signed out, and
                                    // the switcher is the way back from it.
                                    if (signedIn || viewModel.placeholderOffered()) {
                                        viewModel.loadChannels()
                                        showAccountSelector = true
                                    } else showSettings = true
                                },
                                onLongClick = { showSettings = true },
                                onSwipeProfile = { forward -> viewModel.stepProfile(forward) },
                                modifier = Modifier.tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.ACCOUNT),
                            )
                        }
                    },
                )
                }

                // Home's mark held up in the top bar while the Artists page is up.
                val homeTitleLift = androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (homePage == HomePage.ARTISTS) 1f else 0f,
                    animationSpec = tween(320),
                    label = "homeTitleLift",
                )
                // The mark, above the bar and its fade so neither washes it out.
                // Between tabs it fades and settles in with Home's page, and
                // fades out with it, as the Library's heading does with its
                // own: see [HomeMark]. The layer is the size of the pages, so
                // the mark is scaled about the same middle as they are.
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = HomeMark.alpha
                            scaleX = HomeMark.scale
                            scaleY = HomeMark.scale
                        },
                ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = homeRoot || HomeMark.leaving,
                    // Back on Home from a page opened on it, no fade either
                    // way: the bar's own buttons swap instantly, and a mark
                    // that fades back in on every return to Home reads as the
                    // page reloading.
                    enter = EnterTransition.None,
                    exit = ExitTransition.None,
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    HomeStickyLogo(
                        // On the Artists page its title needs the room beside
                        // the mark, which the chips have at rest: the mark goes
                        // up into the top bar, as it does over the feed.
                        lift = { homeTitleLift.value },
                        listState = homeListState,
                        topPadding = topBarContentPadding(),
                        refreshing = MainViewModel.Feed.HOME in refreshing,
                        pullFraction = { homePull.distanceFraction },
                        // Filtered to a category, a tap on the mark goes back to the whole of Home.
                        onLogoClick = if (HomeCategory.active) HomeCategory::clear else null,
                        trailing = {
                            // Says which page is up: the dial's own title,
                            // then Artists, then Explore.
                            androidx.compose.animation.AnimatedContent(
                                targetState = homePage,
                                transitionSpec = {
                                    (fadeIn(tween(220, delayMillis = 60)) +
                                        androidx.compose.animation.slideInVertically(tween(280)) { it / 3 }) togetherWith
                                        (fadeOut(tween(160)) +
                                            androidx.compose.animation.slideOutVertically(tween(220)) { -it / 3 })
                                },
                                label = "homeTitle",
                                modifier = Modifier
                                    .padding(start = 14.dp)
                                    .weight(1f, fill = false),
                            ) { page ->
                                // The dial itself goes untitled: the mark beside it already says whose it is.
                                val titleText = when (page) {
                                    HomePage.DIAL -> ""
                                    HomePage.ARTISTS -> stringResource(R.string.dial_page_artists)
                                    // With the dials off there are no pages to tell apart,
                                    // so the mark stands alone.
                                    // Filtered to a category, the feed goes by the category's name.
                                    HomePage.EXPLORE -> HomeCategory.selected?.title
                                        ?: if (speedDialsOn) stringResource(R.string.dial_page_explore) else ""
                                }
                                Text(
                                    text = homeTitleWithDial(
                                        titleText,
                                        com.sudhanshu.musicpaglu.ui.components.LocalLogoTint.current
                                            ?: LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.onBackground,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontFamily = com.sudhanshu.musicpaglu.ui.theme.titleFontFamily(),
                                    fontWeight = FontWeight.W800,
                                    fontSize = 30.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                    )
                }
                }

                // Scrolled down into Home's feed, the category chips are held
                // under the top bar, over the pages as the mark is.
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = HomeMark.alpha
                            scaleX = HomeMark.scale
                            scaleY = HomeMark.scale
                        },
                ) {
                    // Where the list had them beside the mark, held there over
                    // the page and above the blur while the page scrolls.
                    HomeCategoryFixedRow(
                        lift = { homeTitleLift.value },
                        // Over the Artists page too, in the room under its
                        // title, as over the feed.
                        visible = homeRoot &&
                            com.sudhanshu.musicpaglu.data.settings.HomeSection.CATEGORIES !in hiddenHomeSections,
                        listState = homeListState,
                        top = topBarContentPadding(),
                    )
                }

                // The Library's heading and the Playlists page's, pinned over the
                // page and above the blur at the top of the screen.
                val playlistsRoot = pageKey == "$TAB_KEY$TAB_PLAYLISTS" && detail == null
                androidx.compose.animation.AnimatedVisibility(
                    visible = libraryRoot || playlistsRoot,
                    enter = fadeIn(tween(TAB_FADE_IN_MS)),
                    exit = fadeOut(tween(TAB_FADE_OUT_MS)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()),
                ) {
                    androidx.compose.animation.Crossfade(
                        targetState = playlistsRoot,
                        animationSpec = tween(TAB_FADE_IN_MS),
                        label = "tabHeading",
                    ) { playlists ->
                        com.sudhanshu.musicpaglu.ui.screens.LibraryHeading(
                            source = if (playlists) com.sudhanshu.musicpaglu.ui.components.playlistsHeadingMark() else librarySource,
                            accent = com.sudhanshu.musicpaglu.ui.components.LocalLogoTint.current
                                ?: com.sudhanshu.musicpaglu.ui.components.pageAccent(),
                            // The Playlists page is pulled only while it shows Spotify.
                            refreshing = if (playlists) {
                                com.sudhanshu.musicpaglu.ui.components.playlistsSpotifyRefreshing()
                            } else {
                                libraryRedealing || MainViewModel.Feed.LIBRARY in refreshing
                            },
                            pullFraction = {
                                if (playlists) {
                                    com.sudhanshu.musicpaglu.ui.components.PlaylistsSource.pullFraction()
                                } else {
                                    libraryPull.distanceFraction
                                }
                            },
                            title = if (playlists) {
                                com.sudhanshu.musicpaglu.ui.components.playlistsHeading(playlistsLabel)
                            } else {
                                stringResource(R.string.library)
                            },
                        )
                    }
                }

                // The Podcasts page's mark, in the same place and by the same rules.
                PodcastsMarkLayer(
                    visible = podcastsRoot,
                    viewModel = viewModel,
                    topPadding = topBarContentPadding(),
                )

                // Drawn before the bars so their own glass reads on top of it.
                // Not on the main tabs: no fade to the page's colour there.
                if (!onMainTab) BottomFadeScrim(
                    withMiniPlayer = player.song != null,
                    // Not the wash: by the foot of the screen the page has finished
                    // easing out of it and into this, so this is what is actually
                    // under the tab bar.
                    pageColor = chromePageColor,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                // floatingBarsHeight hoisted above for shared access across blocks.

                // Shuffle at the bottom right of the library pages: everything
                // saved to the library, liked and added alike, in one shuffled
                // queue. Outside the page's backdrop layer so its glass samples
                // the list beneath it, and lifted off the bars by their measured
                // height — read at layout, so it rides the glass bar as it folds.
                // On the Playlists page the button plays one of the playlists
                // the page shows, picked at random.
                val shuffleChoices = if (pageKey == "$TAB_KEY$TAB_PLAYLISTS") {
                    com.sudhanshu.musicpaglu.ui.screens.rememberPlaylistsOnPage(libraryShelves, localPlaylistItems)
                } else {
                    emptyList()
                }
                // A library's Songs, Artists or Albums page shuffles what it
                // holds: that library's songs, as the page has them.
                val folderPage = detail?.takeIf { pageKey == it.browseId && it.browseId.isDeviceFolder() }
                val folderSongs = (folderPage?.songs as? UiState.Success)?.data.orEmpty()
                val shuffleAll: (List<Song>, QueueSource) -> Unit = { songs, source ->
                    if (songs.isNotEmpty()) {
                        // As on a release page: shuffle goes on before the
                        // queue is built, so it is built shuffled.
                        QueueShuffle.enableForNextQueue()
                        playFrom(songs, songs.indices.random(), source)
                    }
                }
                val showLibraryShuffle = if (folderPage != null) {
                    folderSongs.isNotEmpty()
                } else {
                    shuffleChoices.isNotEmpty()
                }
                // Pops in as one of those pages comes up, and away as it goes;
                // tucks away while the page scrolls down and is back on the
                // way up. A folder's sort is in its tab options now (tap the
                // picked tab), not a button here.
                LaunchedEffect(pageKey) { shuffleScroll.reset() }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(0, -floatingBarsHeight.intValue) }
                        .padding(end = 16.dp, bottom = 16.dp),
                ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLibraryShuffle && !shuffleScroll.hidden,
                    enter = scaleIn(
                        androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                        ),
                        initialScale = 0.4f,
                    ) + fadeIn(tween(140)),
                    exit = androidx.compose.animation.scaleOut(tween(160), targetScale = 0.6f) + fadeOut(tween(160)),
                ) {
                    LibraryShuffleButton(
                        onClick = {
                            if (folderPage != null) {
                                shuffleAll(
                                    folderSongs,
                                    QueueSource(folderPage.title, PlaybackSourceType.BROWSE, folderPage.browseId),
                                )
                            } else {
                                com.sudhanshu.musicpaglu.ui.screens
                                    .randomPlaylist(shuffleChoices, player.song?.playbackSourceId)
                                    ?.let(shufflePlaylist)
                            }
                        },
                        hazeState = hazeState,
                    )
                }
                }
                }

                NonInlineBoxBlock {
                FloatingBarsTapGuard(
                    barsHeight = { floatingBarsHeight.intValue },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                // One tab handler, whichever bar is drawing it.
                val onTabSelected: (Int) -> Unit = tab@{ index ->
                    // On an album, playlist or artist page, Search searches
                    // that page. Pressed again there, it is the Search tab.
                    if (index == TAB_SEARCH && detailActiveShelf == null && !showStats &&
                        com.sudhanshu.musicpaglu.ui.components.PageSearch.openOn(detail?.browseId)
                    ) return@tab
                    // Home tapped while already on Home, with nothing open over
                    // it: back up to the speed dial, on its first page.
                    if (index == TAB_HOME && rootTab == TAB_HOME) {
                        HomeReset.request()
                        scope.launch { homeListState.animateScrollToItem(0) }
                    }
                    // The same for Podcasts: back up to its dial, on its first page.
                    if (index == TAB_PODCASTS && rootTab == TAB_PODCASTS) {
                        HomeReset.request()
                        scope.launch { PodcastsTab.listState.animateScrollToItem(0) }
                    }
                    // Search opened from the Library looks through the library
                    // first; opened from anywhere else it goes back to YouTube
                    // if the Library was what it was last left on.
                    if (index == TAB_SEARCH && selectedTab != TAB_SEARCH) {
                        // Opened from the Podcasts tab, it searches podcasts alone.
                        PodcastSearch.setActive(selectedTab == TAB_PODCASTS, viewModel.signedIn.value)
                        when {
                            selectedTab == TAB_LIBRARY -> onSearchSourceChange(SearchSource.LIBRARY)
                            searchSource == SearchSource.LIBRARY -> onSearchSourceChange(SearchSource.YOUTUBE)
                        }
                    }
                    viewModel.clearDetail()
                    viewModel.closeMoodGenre()
                    showSettings = false
                    showAccountScrobbling = false
                    showSources = false
                    showListenTogether = false
                    showEqualizer = false
                    showStats = false
                    settingsSubScreen = null
                    showHistory = false
                    // Spotify and Discord are pages too; left open, they sat
                    // over every tab and the bar seemed to stop switching.
                    showSpotify = false
                    showDiscord = false
                    libraryShowAll = null
                    overlayReturn.forget()
                    selectedTab = index

                    // Every search tab tap resets the field, focuses it, and opens
                    // the keyboard through SearchScreen's focus request.
                    if (index == TAB_SEARCH) {
                        viewModel.onQueryChange("")
                        searchFocusRequested = true
                    }
                }

                // Asked again here, not read from above: see [foldingNavBarNow].
                if (com.sudhanshu.musicpaglu.ui.components.foldingNavBarNow()) Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        // Down out of the way while the player grows out of its pill.
                        .slideAwayUnderPlayer(activeDock)
                        .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                        .fillMaxWidth()
                        .onSizeChanged { floatingBarsHeight.intValue = it.height },
                ) {
                    // Above the bars, floating: it takes no room from them (see [floatAboveBars]).
                    com.sudhanshu.musicpaglu.ui.components.DialToastHost(
                        modifier = with(com.sudhanshu.musicpaglu.ui.components.DialToastPlacement) { Modifier.floatAboveBars() }
                            .padding(bottom = if (com.sudhanshu.musicpaglu.ui.components.googleTheme()) 12.dp else 16.dp),
                        hazeState = hazeState,
                    )
                    // The animated bar replaces the two stacked bars with the single
                    // component they are stacked to imitate: the now playing
                    // controls dock into the tab bar rather than riding above it,
                    // and the pair folds together on scroll. See [GlassNavBar].
                    GlassNavBar(
                        tabs = tabs,
                        selectedIndex = selectedBarIndex,
                        onTabSelected = { index -> onTabSelected(barPages[index]) },
                        scrollConnection = navBarScroll,
                        // A tablet's bar, the player docked beside it, shrinks with every tab kept.
                        compactOnScroll = pagesSplit.docked,
                        // A music video's song version when it is known — see [shownTrack].
                        // None docked: the player is open beside the pages.
                        // With nothing loaded, the onboarding tour's demo song (shown only, never played).
                        song = (shownTrack?.song ?: player.song ?: com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.demoSongOrNull())
                            .takeUnless { pagesSplit.docked },
                        songVersionPending = shownTrack?.versionPending == true,
                        isPlaying = player.isPlaying,
                        isLoading = playPauseBusy,
                        onPlayPause = {
                            togglePlayPause()
                        },
                        onNext = { controller?.seekToNextMediaItem() },
                        onPrevious = { controller?.seekToPrevious() },
                        onExpand = if (reducePlayerMotion) {
                            { showNowPlaying = true }
                        } else {
                            playerSheetMotion::open
                        },
                        controlsLocked = controlsLocked,
                        onBlockedControl = showHostOnlyNotice,
                        dock = activeDock,
                        pull = playerSheetMotion.takeIf { !reducePlayerMotion },
                        position = player.position,
                        durationMs = player.durationMs,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.NAV_BAR)
                            .tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.MINI_PLAYER),
                    )
                } else Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .slideAwayUnderPlayer(activeDock)
                        // Capped and centred rather than run to the page's edges
                        // — see [FLOATING_BAR_MAX_WIDTH]. It sits on the Column
                        // rather than on each bar so the two are held to the same
                        // width and keep the shared left and right edge they have
                        // on a phone. Before fillMaxWidth, so the fill has
                        // already been bounded by the time it is applied.
                        .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                        .fillMaxWidth()
                        .onSizeChanged { floatingBarsHeight.intValue = it.height },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Above the bars, floating: it takes no room from them (see [floatAboveBars]).
                    com.sudhanshu.musicpaglu.ui.components.DialToastHost(
                        modifier = with(com.sudhanshu.musicpaglu.ui.components.DialToastPlacement) { Modifier.floatAboveBars() }
                            .padding(bottom = if (com.sudhanshu.musicpaglu.ui.components.googleTheme()) 12.dp else 16.dp),
                        hazeState = hazeState,
                    )
                    // No mini player docked: the player is open beside the pages.
                    // With nothing loaded, the onboarding tour's demo song (shown only, never played).
                    (player.song ?: com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.demoSongOrNull())
                        ?.takeUnless { pagesSplit.docked }?.let { song ->
                        MiniPlayer(
                            // A music video's song version when it is known — see [shownTrack].
                            song = shownTrack?.song ?: song,
                            songVersionPending = shownTrack?.versionPending == true,
                            isPlaying = player.isPlaying,
                            isLoading = playPauseBusy,
                            hazeState = hazeState,
                            onPlayPause = {
                                togglePlayPause()
                            },
                            onNext = { controller?.seekToNextMediaItem() },
                            onPrevious = { controller?.seekToPrevious() },
                            onExpand = if (reducePlayerMotion) {
                                { showNowPlaying = true }
                            } else {
                                playerSheetMotion::open
                            },
                            controlsLocked = controlsLocked,
                            onBlockedControl = showHostOnlyNotice,
                            dock = activeDock,
                            pull = playerSheetMotion.takeIf { !reducePlayerMotion },
                            position = player.position,
                            durationMs = player.durationMs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.MINI_PLAYER)
                                // The tour's swipe demonstration moves it a little, and back.
                                .graphicsLayer {
                                    translationX = com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.miniPlayerNudgeX
                                    translationY = com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.miniPlayerNudgeY
                                },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    FloatingBottomBar(
                        tabs = tabs,
                        selectedIndex = selectedBarIndex,
                        hazeState = hazeState,
                        onTabSelected = { index -> onTabSelected(barPages[index]) },
                        compact = { navBarScroll.isInline },
                        // Kept expanded, `compact` never turns true: no need to ask here.
                        compactTablet = pagesSplit.docked,
                        modifier = Modifier.tourAnchor(com.sudhanshu.musicpaglu.data.TourTarget.NAV_BAR),
                    )
                }
                // Search held: the pages left off the bar, out of the button.
                com.sudhanshu.musicpaglu.ui.components.NavMoreMenuHost(
                    hazeState = hazeState,
                    shortcutContext = com.sudhanshu.musicpaglu.ui.components.rememberNavShortcutContext(signedIn, exploreState),
                    onShortcut = { spec ->
                        // To the tab first (if it is not up), then the place in it.
                        val tab = when (spec.kind) {
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.HOME_MIXES,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.HOME_ARTISTS,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.HOME_FOR_YOU -> TAB_HOME
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.PLAYLISTS_NEW,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.PLAYLISTS_PLAYLISTS -> TAB_PLAYLISTS
                            // Spotify's playlists belong to Playlists while it is on the bar.
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.PLAYLISTS_SPOTIFY ->
                                com.sudhanshu.musicpaglu.ui.components.NavParent.playlistsShortcutTab(barPages, TAB_PLAYLISTS, TAB_LIBRARY)
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.PODCASTS_LATER,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.PODCASTS_SUBSCRIPTIONS -> TAB_PODCASTS
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.EXPLORE_CATEGORY -> TAB_EXPLORE
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.SEARCH_YOUTUBE,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.SEARCH_SPOTIFY,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.SEARCH_LIBRARY,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.SEARCH_ADDONS,
                            com.sudhanshu.musicpaglu.ui.components.NavShortcut.SEARCH_PODCASTS -> TAB_SEARCH
                            else -> TAB_LIBRARY
                        }
                        // Home's own jump starts from the top: no reset over it.
                        if (!(tab == TAB_HOME && rootTab == TAB_HOME)) onTabSelected(tab)
                        com.sudhanshu.musicpaglu.ui.components.runNavShortcut(
                            spec = spec,
                            onSpotify = { showSpotify = true },
                            onNewPlaylist = { creatingPlaylist = true },
                            onLibraryTab = { index ->
                                val id = librarySource.browseId
                                folderTabs[id] = index
                                onLibraryItemClick(
                                    ShelfItem(title = context.getString(R.string.library), subtitle = "", thumbnailUrl = null, videoId = null, browseId = id),
                                )
                            },
                            onSearchSource = { source, podcasts ->
                                PodcastSearch.setActive(podcasts, signedIn)
                                if (!podcasts) onSearchSourceChange(source)
                            },
                            context = context,
                            viewModel = viewModel,
                        )
                    },
                ) { page -> onTabSelected(page.id) }
                }
            }
            // The player's lane, in a split window: the player itself is drawn
            // over it further down (see [DockedPlayerPane]), with the sheets and
            // menus that open over it.
            if (pagesSplit.docked) Spacer(Modifier.width(pagesSplit.lane).fillMaxHeight())

        }
    }
    CompositionLocalProvider(
        LocalNowPlayingTint provides nowPlayingTint,
        LocalAmbientAccent provides ambientAccent,
        com.sudhanshu.musicpaglu.ui.components.LocalLogoTint provides logoTint,
        // The faint accent in the dial tiles' Edge and Glass rims: the app's
        // colour, as the background's is (the song's, the one picked, or Vibrant's).
        com.sudhanshu.musicpaglu.ui.components.LocalDialTileAccent provides blobPrimary,
    ) {

        // ---- Album / playlist detail ----
        // ---- Long-press track actions ----
        // One body for both presentations of the track menu: the sheet the ⋮
        // and the player open, and the popup a held row lifts into. Every
        // callback below is the same in either; only the frame differs.
        val songMenuBody: @Composable (Song, SongActionsPresentation) -> Unit = { heldSong, presentation ->
            // Set by whoever opened it — see [menuFromPlayer]. It cannot be
            // read off the player's own visibility any more, because on a
            // tablet the player is visible whatever the menu was opened from.
            val fromPlayer = menuFromPlayer
            // A row from search results, recents or a feed rarely knows which
            // album or artist page it belongs to, which left the menu with no
            // way to get there. Ask as the menu opens, the way the player
            // backfills its own track — the player's copy is already kept in
            // sync, so it is left alone here, and so are device files, which
            // LocalLinks looks up below.
            val needsLinks = !fromPlayer && heldSong.localUri == null &&
                LocalLinks.keyOf(heldSong) == null &&
                heldSong.videoId.isNotBlank() &&
                SourceRegistry.parseTrackKey(heldSong.videoId) == null &&
                (heldSong.albumId == null || heldSong.artistId == null)
            var menuLinks by remember(heldSong.videoId) { mutableStateOf<Song?>(null) }
            var menuLinksLoading by remember(heldSong.videoId) { mutableStateOf(needsLinks) }
            LaunchedEffect(heldSong.videoId, needsLinks) {
                if (!needsLinks) return@LaunchedEffect
                menuLinksLoading = true
                menuLinks = YtMusicRepository.trackLinks(heldSong.videoId).getOrNull()
                menuLinksLoading = false
            }
            val menuSong = menuLinks?.takeIf { needsLinks && it.videoId == heldSong.videoId }?.let { extra ->
                heldSong.copy(
                    artistId = heldSong.artistId ?: extra.artistId,
                    albumId = heldSong.albumId ?: extra.albumId,
                    albumName = heldSong.albumName ?: extra.albumName,
                )
            } ?: heldSong
            // A device file carries its linked track's artist and album, and
            // is looked up once when it has no link yet — see LocalLinks.
            val song = LocalLinks.keyOf(menuSong)?.let { localLinks[it] }?.let { menuSong.linkedTo(it) } ?: menuSong
            var resolvingFile by remember(menuSong.videoId) { mutableStateOf(false) }
            LaunchedEffect(menuSong.videoId) {
                if (LocalLinks.keyOf(menuSong) != null && LocalLinks.linkFor(menuSong) == null &&
                    (menuSong.albumId == null || menuSong.artistId == null)
                ) {
                    resolvingFile = true
                    LocalLinks.resolve(menuSong)
                    resolvingFile = false
                }
            }
            // A file matched to its song on YouTube Music is rated, saved,
            // shared and has its radio started as that song. Signed out it
            // stays a file: there is no account for those to act on.
            val menuTwin = twinOf(song).takeIf { signedIn }
            val known = menuTwin ?: song
            val share: () -> Unit = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${known.videoId}")
                }
                context.startActivity(Intent.createChooser(sendIntent, known.title))
                songActions = null
            }
            // Navigating has to take the player down with the sheet, or the
            // page it opens lands behind a still-covering player.
            // The track's cover stands in for an album's, but never for an
            // artist's picture — that page loads its own.
            val openPage: (String, String, String, BrowseType) -> Unit = { id, title, sub, type ->
                songActions = null
                leavePlayerForPage()
                val art = song.thumbnailUrl.takeUnless { type == BrowseType.ARTIST }
                stepOutOfOverlays()
                viewModel.openDetail(id, title, sub, art, type)
            }
            // Video vs audio, moved here from the player's own controls: it is
            // the same kind of choice as Revert to original / Upgrade
            // quality just above it — which recording is playing — so it now
            // sits in the same list rather than as a control of its own.
            //
            // Mirrors what the pill used to compute, keyed to this sheet's
            // own [song] rather than a `nowPlaying` lambda parameter: an
            // in-flight optimistic swap is still read off [optimisticVersionSong]
            // so a menu opened mid-switch describes the version actually
            // becoming current, not the one about to be left.
            val versionEffectiveSong = optimisticVersionSong?.takeIf {
                it.videoId == convertedAudioId || it.videoId == convertedVideoId || it.videoId == keepVideoId ||
                    it.videoId == YtMusicRepository.cachedAudioVersion(song.videoId)?.videoId ||
                    it.videoId == YtMusicRepository.cachedVideoVersion(song.videoId)?.videoId
            } ?: song
            fun versionAlignmentPending(targetId: String): Boolean =
                AppSettings.smartVersionAlignment.value &&
                    VersionAudioAligner.getCachedOffsetMs(song.videoId, targetId) == null
            val menuIsAudioVersion = if (song.videoId in audioOnlyVideos) {
                true
            } else if (optimisticVersionSong != null) {
                !optimisticVersionSong!!.isVideo
            } else {
                !song.isVideo && convertedVideoId != song.videoId
            }
            // Offered for the playing track wherever its menu is opened,
            // whether or not the other version has been found yet: the
            // switch looks it up, and says so when there isn't one.
            val onToggleVersion: (() -> Unit)? = if (
                controller?.currentMediaItem?.mediaId == song.videoId
            ) {
                toggle@{
                    songActions = null
                    // A party plays one cut for everyone in it — see
                    // [PlaybackService.smoothSwapCurrentTrackVersion].
                    if (partyState.inParty) {
                        showQueueNotice(ToastGlyph.PEOPLE, versionContext.getString(R.string.version_switch_in_party))
                        return@toggle
                    }
                    if (switchingAudioVersion) return@toggle
                    val c = controller
                    val original = convertedFromVideo
                    val originalAudio = convertedFromAudio
                    when {
                        c == null -> Unit
                        // Played as audio only (no song version exists):
                        // the picture comes back, and stays for this play.
                        song.videoId in audioOnlyVideos -> {
                            keepVideoId = song.videoId
                            AudioOnlyVideos.remove(song.videoId)
                        }
                        original != null && (
                            convertedAudioId == song.videoId ||
                                convertedAudioId == versionEffectiveSong.videoId ||
                                convertedAudioId == optimisticVersionSong?.videoId
                            ) -> {
                            keepVideoId = original.videoId
                            convertedFromVideo = null
                            convertedAudioId = null
                            // Hidden when it started; asked for by hand now.
                            AudioOnlyVideos.remove(original.videoId)
                            if (!versionAlignmentPending(original.videoId)) optimisticVersionSong = original
                            c.swapToVersion(original)
                        }
                        originalAudio != null && (
                            convertedVideoId == song.videoId ||
                                convertedVideoId == versionEffectiveSong.videoId ||
                                convertedVideoId == optimisticVersionSong?.videoId
                            ) -> {
                            convertedFromAudio = null
                            convertedVideoId = null
                            if (!versionAlignmentPending(originalAudio.videoId)) optimisticVersionSong = originalAudio
                            c.swapToVersion(originalAudio)
                        }
                        versionEffectiveSong.isVideo || song.isVideo -> {
                            val cached = YtMusicRepository.cachedAudioVersion(song.videoId)
                                ?: YtMusicRepository.cachedAudioVersion(versionEffectiveSong.videoId)
                            if (cached != null && cached.videoId != song.videoId &&
                                !versionAlignmentPending(cached.videoId)
                            ) {
                                optimisticVersionSong = cached.copy(
                                    isVideoOrigin = true,
                                    queueTier = song.queueTier,
                                    queueEntryId = song.queueEntryId,
                                    radioName = song.radioName,
                                    playbackSource = song.playbackSource,
                                    playbackSourceType = song.playbackSourceType,
                                    playbackSourceId = song.playbackSourceId,
                                )
                            }
                            scope.launch { switchToMusicOnly(song, pauseWhileResolving = false) }
                        }
                        else -> {
                            val cached = YtMusicRepository.cachedVideoVersion(song.videoId)
                                ?: YtMusicRepository.cachedVideoVersion(versionEffectiveSong.videoId)
                            if (cached != null && cached.videoId != song.videoId &&
                                !versionAlignmentPending(cached.videoId)
                            ) {
                                optimisticVersionSong = cached.copy(
                                    queueTier = song.queueTier,
                                    queueEntryId = song.queueEntryId,
                                    radioName = song.radioName,
                                    playbackSource = song.playbackSource,
                                    playbackSourceType = song.playbackSourceType,
                                    playbackSourceId = song.playbackSourceId,
                                )
                            }
                            scope.launch { switchToVideo(song, pauseWhileResolving = false) }
                        }
                    }
                }
            } else {
                null
            }
            // The library toggle needs tokens only YouTube can mint, and the
            // rating it comes back with is more authoritative than anything
            // the library feed knew — so the menu asks as it opens.
            LaunchedEffect(song.videoId) { viewModel.loadSongMenu(song.videoId) }
            // "Remove from this playlist" is only a sentence on a playlist
            // page the account can actually edit, and only for a row that
            // carries the per-entry id a removal is expressed in.
            val editable = viewModel.removablePlaylist(detail?.browseId)
                ?.takeIf { !fromPlayer && song.setVideoId != null }
            // Asked of the cache's index off the main thread as the menu opens,
            // so "Remove from cache" is only offered for a track it holds.
            // Re-asked when the cache changes, which is what drops the row
            // once the track has gone.
            val cacheVersion by AudioCache.contentsChanged.collectAsStateWithLifecycle()
            val inCache by produceState(false, song.videoId, cacheVersion) {
                value = song.localUri == null &&
                    withContext(Dispatchers.IO) { AudioCache.holds(song.videoId) }
            }
            // Fixes for a Canvas and an audio that don't belong together, kept
            // for the song — see [CanvasAudioFixes]. Only for the playing track,
            // and only the ones that fit what is on screen for it.
            val canvasShowing by CanvasAudioFixes.showing.collectAsStateWithLifecycle()
            val canvasFixState by CanvasAudioFixes.state.collectAsStateWithLifecycle()
            val canvasAudioFixChoices: List<SongMenuChoice>? =
                if (fromPlayer && controller?.currentMediaItem?.mediaId == song.videoId) {
                    val shownHere = canvasShowing?.takeIf { it.songVideoId == song.videoId }
                    // The music video this song stands in for, when it does.
                    val sourceVideo = VideoCanvases.sourceOf(song.videoId)
                    val saved = { showQueueNotice(ToastGlyph.DONE, context.getString(R.string.canvas_fix_saved)) }
                    buildList {
                        if (sourceVideo != null) {
                            add(
                                SongMenuChoice(
                                    icon = BitChordIcons.MusicNote,
                                    label = context.getString(R.string.canvas_fix_wrong_audio),
                                    description = context.getString(R.string.canvas_fix_wrong_audio_detail),
                                ) {
                                    songActions = null
                                    CanvasAudioFixes.keepVideoAudio(sourceVideo)
                                    val c = controller
                                    val original = convertedFromVideo?.takeIf { it.videoId == sourceVideo }
                                    if (c != null && original != null && !partyState.inParty) {
                                        keepVideoId = original.videoId
                                        convertedFromVideo = null
                                        convertedAudioId = null
                                        if (!versionAlignmentPending(original.videoId)) optimisticVersionSong = original
                                        c.swapToVersion(original)
                                    }
                                    saved()
                                },
                            )
                        }
                        if (shownHere?.kind == CanvasAudioFixes.Shown.CANVAS) {
                            add(
                                SongMenuChoice(
                                    icon = Icons.Rounded.HideImage,
                                    label = context.getString(R.string.canvas_fix_wrong_canvas),
                                ) {
                                    songActions = null
                                    com.sudhanshu.musicpaglu.data.canvas.CanvasRepository.forget(song)
                                    CanvasAudioFixes.hideCanvas(song.videoId)
                                    saved()
                                },
                            )
                        }
                        val picture = shownHere?.pictureVideoId
                        if (shownHere?.kind == CanvasAudioFixes.Shown.VIDEO_PICTURE && picture != null) {
                            add(
                                SongMenuChoice(
                                    icon = Icons.Rounded.VideocamOff,
                                    label = context.getString(R.string.canvas_fix_wrong_video),
                                    description = context.getString(R.string.canvas_fix_wrong_video_detail),
                                ) {
                                    songActions = null
                                    CanvasAudioFixes.hideVideoCanvas(song.videoId)
                                    saved()
                                },
                            )
                            add(
                                SongMenuChoice(
                                    icon = Icons.Rounded.Sync,
                                    label = context.getString(R.string.canvas_fix_resync),
                                    description = context.getString(R.string.canvas_fix_resync_detail),
                                ) {
                                    songActions = null
                                    showQueueNotice(ToastGlyph.SYNC, context.getString(R.string.canvas_fix_resyncing))
                                    scope.launch {
                                        val measured = CanvasPictureSync.measure(context, picture, song, force = true)
                                        if (measured != null) {
                                            CanvasAudioFixes.setSyncOffset(picture, song.videoId, measured)
                                            showQueueNotice(ToastGlyph.DONE, context.getString(R.string.canvas_fix_resynced))
                                        } else {
                                            showQueueNotice(ToastGlyph.ERROR, context.getString(R.string.canvas_fix_resync_failed))
                                        }
                                    }
                                },
                            )
                        }
                        if (canvasFixState.touches(song.videoId) ||
                            sourceVideo?.let(canvasFixState::touches) == true
                        ) {
                            add(
                                SongMenuChoice(
                                    icon = Icons.AutoMirrored.Rounded.Undo,
                                    label = context.getString(R.string.canvas_fix_reset),
                                ) {
                                    songActions = null
                                    CanvasAudioFixes.reset(*listOfNotNull(song.videoId, sourceVideo).toTypedArray())
                                    com.sudhanshu.musicpaglu.data.canvas.CanvasRepository.forget(song)
                                    VideoCanvases.forget(song.videoId)
                                    showQueueNotice(ToastGlyph.DONE, context.getString(R.string.canvas_fix_reset_done))
                                },
                            )
                        }
                    }
                } else {
                    null
                }
            // The searches — a music video for the Canvas, the right song, another
            // addon — and the album's animated cover, ahead of the undo row.
            val songFixChoices = canvasAudioFixChoices?.let { fixes ->
                val searches = rememberSongFixChoices(song) { songActions = null }
                val undo = fixes.lastOrNull()?.takeIf { it.label == context.getString(R.string.canvas_fix_reset) }
                (fixes - listOfNotNull(undo).toSet()) + searches + listOfNotNull(undo)
            }
            SongActionsSheet(
                song = song,
                presentation = presentation,
                signedIn = signedIn,
                likeStatus = likeStatusOf(song),
                matched = menuTwin != null,
                downloadedSong = song.localUri != null && song.videoId in savedDownloads,
                onPlayNext = { playNext(song); songActions = null },
                onAddToQueue = { addToQueue(song); songActions = null },
                // The file itself: it goes on playing from the device, and
                // the station is its song's (see youtubeSeedFor).
                onStartRadio = { startRadio(song); songActions = null },
                // From the player, the queue already playing becomes the set,
                // starting from where this track stands. From a list, the
                // track's radio does: one song makes a sample, not a set.
                aiMixActive = aiMixActive,
                // From the player, the row switches the mix on and off.
                onAiMix = when {
                    fromPlayer -> {
                        {
                            songActions = null
                            if (aiMixActive) {
                                AiMix.stop()
                                showQueueNotice(ToastGlyph.STOPPED, context.getString(R.string.ai_mix_stopped))
                            } else {
                                AiMix.startNow()
                                showQueueNotice(ToastGlyph.DONE, context.getString(R.string.ai_mix_started))
                            }
                        }
                    }
                    known.localUri == null && known.videoId.isNotBlank() -> {
                        {
                            songActions = null
                            AiMix.arm()
                            startRadioFrom(song, false)
                            showQueueNotice(ToastGlyph.DONE, context.getString(R.string.ai_mix_started))
                        }
                    }
                    else -> null
                },
                onToggleSpeedDial = if (speedDialsOn && song.videoId.isNotBlank() && song.localUri == null) {
                    {
                        val pinned = CustomizationSettings.toggleSpeedDial(
                            ShelfItem(
                                title = song.title,
                                subtitle = song.artist,
                                thumbnailUrl = song.thumbnailUrl,
                                videoId = song.videoId,
                                browseId = null,
                            ),
                        )
                        songActions = null
                        showQueueNotice(
                            if (pinned) ToastGlyph.DONE else ToastGlyph.REMOVED,
                            context.getString(
                                if (pinned) R.string.added_to_speed_dial else R.string.removed_from_speed_dial,
                            ),
                        )
                    }
                } else {
                    null
                },
                inSpeedDial = song.videoId in speedDialPinnedIds,
                onRemoveFromDial = dialMenuItem?.takeIf { it.videoId == song.videoId }?.let { item ->
                    {
                        songActions = null
                        CustomizationSettings.removeFromDial(item)
                        showQueueNotice(ToastGlyph.REMOVED, context.getString(R.string.removed_from_dial))
                    }
                },
                onToggleDialLabel = dialMenuItem?.takeIf { it.videoId == song.videoId }?.let { item ->
                    {
                        songActions = null
                        CustomizationSettings.toggleDialLabel(item)
                    }
                },
                dialLabelHidden = dialLabels == (song.videoId in dialHiddenLabels),
                // Stays open: the row it replaces itself with is the
                // progress, and closing the sheet would hide the only
                // answer to "did that work?".
                // From the Cached songs folder, the cache's own copy is the
                // download — the same as the row's download button there.
                onDownload = {
                    if (!fromPlayer && detail?.browseId == CACHE_FOLDER_BROWSE_ID) {
                        downloadFromCache(listOf(song))
                    } else {
                        downloadSong(song)
                    }
                },
                // The other direction: a device file going up to the
                // server. Closed first, unlike a download — progress and
                // the summary notice live outside the sheet.
                onUploadToWebDav =
                    if (com.sudhanshu.musicpaglu.data.webdav.WebDavConfig.isConfigured(webdavUrl) &&
                        com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.isUploadable(song)
                    ) {
                        {
                            songActions = null
                            uploadToWebDav(listOf(song))
                        }
                    } else {
                        null
                    },
                // A device file with an album: its art can be picked from
                // the covers the album's other files carry.
                onChangeAlbumArt = song.albumName
                    ?.takeIf { it.isNotBlank() && song.localUri?.startsWith("content://") == true }
                    ?.let { album ->
                        {
                            songActions = null
                            scope.launch {
                                val mates = runCatching {
                                    com.sudhanshu.musicpaglu.data.LocalMediaRepository.getLocalMusic(context)
                                }.getOrDefault(emptyList())
                                    .filter { it.albumName.equals(album, ignoreCase = true) }
                                    .ifEmpty { listOf(song) }
                                songArtPick = song to BrowseTarget(
                                    browseId = null,
                                    title = album,
                                    subtitle = song.artist,
                                    type = BrowseType.ALBUM,
                                    songs = mates,
                                )
                            }
                        }
                    },
                // The sheet stays up for a rating: it shows the new state
                // in place, and people often thumb a song and then queue it.
                onToggleLike = { toggleLikeOf(song) },
                onToggleDislike = {
                    val previousStatus = viewModel.toggleDislike(known.videoId)
                    if (
                        previousStatus != null &&
                        shouldSkipAfterDislike(
                            previousStatus = previousStatus,
                            // The file is what plays: it is skipped by its own id.
                            targetVideoId = song.videoId,
                            currentVideoId = player.song?.videoId,
                        )
                    ) {
                        controller?.seekToNextMediaItem()
                    }
                },
                onAddToPlaylist = {
                    songActions = null
                    // A download is its YouTube song still: its playlists are the account's.
                    if (known.localUri != null && !known.hasYouTubeId()) {
                        offlinePlaylistTarget = listOf(song)
                    } else {
                        viewModel.loadPlaylists()
                        playlistTarget = listOf(known)
                    }
                },
                // The ⋯ menu turns into the picker in place, for a song that is the
                // account's to add; a file on this device goes to the device's own
                // playlists, as before.
                onConfirmDeleteDownload = { target ->
                    songActions = null
                    confirmDeleteDownload = target
                },
                startOnPlaylist = songMenuOnPlaylist,
                // Stays open: the row shows the new state in place, as a rating does.
                libraryRow = rememberSongLibraryRow(viewModel, song, signedIn),
                onToggleLibrary = { viewModel.toggleSongLibrary(song.videoId, song) },
                onCloseMenu = { songActions = null },
                playlistPage = if (known.localUri == null || known.hasYouTubeId()) {
                    {
                        androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.loadPlaylists() }
                        val membership by viewModel.membership.collectAsStateWithLifecycle()
                        val mine = membership[known.videoId].orEmpty()
                        // Which of the playlists already hold the song, read in the
                        // background while the list is up: they show ticked as they are found.
                        androidx.compose.runtime.LaunchedEffect(playlists, known.videoId) {
                            viewModel.checkMembership(known, playlists)
                        }
                        PlaylistPickerSheet(
                            playlists = playlists,
                            loading = playlistsLoading,
                            songs = emptyList(),
                            members = mine.keys,
                            // Right under the button: the menu has its own room at the foot.
                            bottomPadding = 4.dp,
                            onRemove = { picked ->
                                songActions = null
                                picked.forEach { playlist ->
                                    mine[playlist.playlistId]?.let { entry ->
                                        viewModel.removeFromPlaylist(playlist.browseId, known.copy(setVideoId = entry))
                                    }
                                }
                                viewModel.forgetMembership(known.videoId)
                                // "Removed from playlist", with Undo, comes from the removal itself once it is done.
                            },
                            onAdd = { picked ->
                                songActions = null
                                viewModel.forgetMembership(known.videoId)
                                viewModel.addToPlaylists(picked, listOf(known)) { added, alreadyThere, failed ->
                                    viewModel.showPlaylistAddNotice(context, added, alreadyThere, failed)
                                }
                            },
                            onCreate = { title, privacy ->
                                songActions = null
                                viewModel.createPlaylist(title, privacy, listOf(known))
                            },
                        )
                    }
                } else {
                    null
                },
                onRemoveFromPlaylist = editable?.let { playlistBrowseId ->
                    {
                        songActions = null
                        viewModel.removeFromPlaylist(playlistBrowseId, song) { title ->
                            showQueueNotice(ToastGlyph.ERROR, context.getString(R.string.could_not_remove_from_playlist, title))
                        }
                    }
                } ?: detail?.browseId
                    ?.takeIf { !fromPlayer && OfflinePlaylists.isOfflinePlaylist(it) }
                    ?.let { id ->
                        {
                            songActions = null
                            OfflinePlaylists.remove(id, song)
                        }
                    },
                onRemoveFromCache = if (inCache) {
                    {
                        songActions = null
                        removeFromCache(listOf(song))
                    }
                } else {
                    null
                },
                onRemoveFromHistory = song.feedbackToken?.takeIf { menuFromHistory }?.let { token ->
                    {
                        songActions = null
                        viewModel.removeFromHistory(token, onFailure = {
                            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.remove_from_history_failed, Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
                        })
                    }
                },
                onOpenAlbum = { id ->
                    openPage(
                        id,
                        song.albumName ?: song.title,
                        song.artist,
                        BrowseType.ALBUM,
                    )
                },
                onOpenArtist = { id ->
                    openPage(id, song.artist, context.getString(R.string.artist), BrowseType.ARTIST)
                },
                // The player backfills its own track; any other row is
                // looked up as the menu opens — see `needsLinks` above.
                resolvingLinks = (if (fromPlayer) linksLoading else needsLinks && menuLinksLoading) || resolvingFile,
                onLinkToYouTube = if (LocalLinks.keyOf(song) != null) {
                    {
                        linkingFile = song
                        songActions = null
                    }
                } else {
                    null
                },
                linkedToYouTube = LocalLinks.keyOf(song)?.let { it in localLinks } == true,
                showSleepTimer = fromPlayer,
                // Offered for every playing track with a YouTube upload
                // behind it, not only for one an upgrade visibly swapped:
                // a source ranked above YouTube can be playing its own
                // idea of the song from the first second, and a wrong
                // match sounds like a wrong match whether or not anything
                // announced itself. See [Song.hasYouTubeOriginal].
                onRollbackToOriginal = if (fromPlayer &&
                    song.hasYouTubeOriginal() &&
                    // Nothing to revert *from*: the listener is hearing a
                    // file they saved, not a stream anything chose.
                    song.localUri == null &&
                    // Already there, and the menu says so with the row
                    // below instead.
                    song.videoId !in pinnedToOriginal &&
                    // And the same for a track that got back here without
                    // the listener asking: an upgrade that failed to prove
                    // itself is reverted automatically and pins nothing, so
                    // this row was being offered for a track already on
                    // YouTube's own stream, where it does nothing.
                    !playingYouTubesOwn(song.videoId, controller) &&
                    controller?.currentMediaItem?.mediaId == song.videoId
                ) {
                    {
                        controller?.revertToOriginal()
                        songActions = null
                    }
                } else {
                    null
                },
                // The way back, and for a pinned track the only one: it is
                // held off the automatic search on purpose, so nothing but
                // this will ever offer it a better copy again. Also shown
                // for a track whose upgrade failed and was reverted, which
                // is likewise sitting on YouTube's own stream with nothing
                // due to look at it again — [QualityUpgrade.refuseUpgrades]
                // takes a broken track off the automatic path for the rest
                // of the session, and `askByHand` is what clears that.
                onUpgradeQuality = if (fromPlayer &&
                    (
                        song.videoId in pinnedToOriginal ||
                            playingYouTubesOwn(song.videoId, controller)
                        ) &&
                    // A track playing off a file the listener saved is not
                    // playing a stream anything could upgrade — the pin on
                    // it is only waiting for the day it is streamed again.
                    song.localUri == null &&
                    controller?.currentMediaItem?.mediaId == song.videoId
                ) {
                    {
                        // The sources that have the song, to pick the one it
                        // plays from, in place of a search for a better one.
                        songActions = null
                        com.sudhanshu.musicpaglu.ui.components.SongFixRequests.open(
                            com.sudhanshu.musicpaglu.ui.components.SongFixRequests.Kind.SOURCE,
                            song,
                        )
                    }
                } else {
                    null
                },
                onPickSource = { configId ->
                    songActions = null
                    controller?.takeIf { it.currentMediaItem?.mediaId == song.videoId }?.useSource(configId)
                    showQueueNotice(ToastGlyph.DONE, context.getString(R.string.song_fix_source_picked))
                },
                upgradeQualityInProgress = fromPlayer && song.videoId in qualityUpgradesInFlight,
                onToggleAudioVersion = onToggleVersion,
                isAudioVersion = menuIsAudioVersion,
                canvasAudioFixes = songFixChoices,
                audioVersionMissing = song.videoId in missingVersions,
                // Hidden outright when there's no real YouTube id behind
                // this row to build a link from — SongActionsSheet already
                // drops it for a local file via `isOffline`, this catches
                // the rest.
                onShare = share.takeIf { known.videoId.isNotBlank() },
                // Copy log is hidden: Settings' "Enable logging" records a
                // whole session to share or save instead.
                onCopyLog = null,
                onLyricsOffset = if (fromPlayer) {
                    {
                        songActions = null
                        showLyricsOffset = true
                    }
                } else {
                    null
                },
            )
        }

        // With nothing loaded, the onboarding tour's demo song: drawn in the player, never played.
        val shownPlayerSong = playerSong ?: com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.demoSongOrNull()
        val playerRaised = (showNowPlaying || playerDocked) && shownPlayerSong != null
        // The player's recording of itself, for the glass of a sheet that
        // opens over it (Save to playlist): the pages' glass cannot see the
        // player, so those sheets were a solid colour.
        var playerSheetBackdrop by remember { mutableStateOf<LayerBackdrop?>(null) }
        var playerSheetHaze by remember { mutableStateOf<HazeState?>(null) }

        // ---- Now Playing ----
        if (playerRaised && shownPlayerSong != null) {
            // The player itself and its ⋯ menu, whichever of the two below
            // carries them.
            val playerBody: @Composable () -> Unit = {
                // The player's own backdrop, for its buttons' liquid glass
                // (the app's would show the pages behind its window).
                val playerBackdrop = rememberLayerBackdrop()
                // The whole player as it is drawn, controls, title and
                // sleeve included, for the ⋯ menu's glass below and for the
                // player's own drawers and popups. The buttons' own backdrop
                // holds only what is behind them, so without a Canvas a menu
                // bent a blurred wash of the background and read as solid.
                // Recorded by the player itself, around everything but its
                // drawers: they bend it, so they cannot be in it.
                val playerMenuBackdrop = rememberLayerBackdrop()
                DisposableEffect(playerMenuBackdrop) {
                    playerSheetBackdrop = playerMenuBackdrop
                    onDispose { if (playerSheetBackdrop === playerMenuBackdrop) playerSheetBackdrop = null }
                }
                val playerStyleNow = com.sudhanshu.musicpaglu.ui.components.playerStyle()
                val playerGlassOn = playerStyleNow == com.sudhanshu.musicpaglu.data.settings.AppStyle.GLASS
                val playerGlass = remember(playerBackdrop, playerMenuBackdrop) {
                    com.sudhanshu.musicpaglu.ui.player.AppPlayerGlass(playerBackdrop, playerMenuBackdrop)
                }
                val playerSleeveTone = remember { com.sudhanshu.musicpaglu.ui.player.PlayerSleeveTone() }
                val currentPlayerHaze = playerSleeveTone.haze
                DisposableEffect(currentPlayerHaze) {
                    playerSheetHaze = currentPlayerHaze
                    onDispose { if (playerSheetHaze === currentPlayerHaze) playerSheetHaze = null }
                }
                Box {
                    CompositionLocalProvider(
                        // Docked, it neither grows out of a pill nor goes back into one.
                        LocalPlayerDock provides activeDock.takeUnless { playerDocked },
                        // Docked, the pages beside it have the status bar.
                        com.sudhanshu.musicpaglu.ui.theme.LocalSystemBarsLeftAlone provides (playerDocked && !playerFullShown),
                        // Docked, back is the pages' first (see pagesHaveBack).
                        com.sudhanshu.musicpaglu.ui.player.LocalPlayerBackAllowed provides
                            !(playerDocked && !playerFullShown && pagesHaveBack),
                        com.sudhanshu.musicpaglu.ui.player.LocalPlayerBackOverlayOnly provides playerDocked,
                        // The player's glass: the player's own style, which
                        // is the app's unless one is chosen for the player.
                        com.sudhanshu.musicpaglu.ui.player.LocalPlayerGlass provides playerGlass.takeIf { playerGlassOn },
                        // In Frost the player is recorded too, for the sheets
                        // that open over it in their own window.
                        com.sudhanshu.musicpaglu.ui.player.LocalPlayerMenuSource provides
                            (playerGlass::menuSource).takeIf {
                                playerStyleNow == com.sudhanshu.musicpaglu.data.settings.AppStyle.FROST
                            },
                        // Every glass, frost or solid surface in the player
                        // wears the player's style, not the app's.
                        com.sudhanshu.musicpaglu.ui.components.LocalStyleOverride provides playerStyleNow,
                        com.sudhanshu.musicpaglu.ui.player.LocalPlayerSleeveTone provides playerSleeveTone,
                        com.sudhanshu.musicpaglu.ui.player.LocalPlayerLightTheme provides
                            (com.sudhanshu.musicpaglu.ui.components.LocalAppThemeDark.current == false),
                        // Left to right on every phone, Arabic and Hebrew too (issue #184).
                        *com.sudhanshu.musicpaglu.ui.player.playerLayoutDirections(),
                    ) {
                        nowPlaying(shownPlayerSong)
                    }
                }
                // The player's ⋯ menu, drawn with the player so
                // it is over the player, on the player's glass, or frosted
                // over the player as the mini player is. Outside the provider
                // above: the menu follows the Liquid Glass options as every
                // other menu does. Dark, as the player is, whatever the app's
                // theme; light only while the player's text is dark. See
                // [playerMenuDark].
                val playerMenuDark = com.sudhanshu.musicpaglu.ui.components.playerMenuDark(
                    playerTextDark = playerSleeveTone.bright,
                )
                BitChordTheme(darkTheme = playerMenuDark) {
                    // In the player's style, as the player is.
                    CompositionLocalProvider(
                        com.sudhanshu.musicpaglu.ui.components.LocalStyleOverride provides playerStyleNow,
                        com.sudhanshu.musicpaglu.ui.components.LocalMenuFill provides com.sudhanshu.musicpaglu.ui.player.materialYouMenuFill(),
                    ) {
                        IosMenuPopover(
                            item = songActions?.takeIf {
                                menuFromPlayer && songMenuOrigin == null && dialMenuItem == null
                            },
                            anchor = MenuNav.songMenuAnchor,
                            onDismiss = { songActions = null },
                            backdrop = playerMenuBackdrop.takeIf { playerGlassOn },
                            hazeState = playerSleeveTone.haze.takeIf {
                                playerStyleNow == com.sudhanshu.musicpaglu.data.settings.AppStyle.FROST
                            },
                        ) { song ->
                            songMenuBody(song, SongActionsPresentation.Menu)
                        }
                        val playerMenuBlurOn =
                            playerGlassOn || playerStyleNow == com.sudhanshu.musicpaglu.data.settings.AppStyle.FROST
                        // "Delete the downloaded file?", from the Downloaded
                        // chip: over the player, on the player's glass or frost.
                        confirmDeleteDownload?.let { target ->
                            androidx.activity.compose.BackHandler { confirmDeleteDownload = null }
                            CompositionLocalProvider(
                                com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop provides
                                    (playerMenuBackdrop.takeIf { playerMenuBlurOn }
                                        ?: com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop.current),
                            ) {
                                com.sudhanshu.musicpaglu.ui.components.ConfirmationAlert(
                                    hazeState = playerSleeveTone.haze ?: hazeState,
                                    title = stringResource(R.string.delete_download),
                                    description = stringResource(R.string.delete_local_files_question),
                                    confirmLabel = stringResource(R.string.delete),
                                    destructive = true,
                                    onConfirm = {
                                        confirmDeleteDownload = null
                                        scope.launch { Downloads.delete(context, target.videoId) }
                                    },
                                    onDismiss = { confirmDeleteDownload = null },
                                )
                            }
                        }
                        // Audio Effects, drawn over the player on the player's
                        // own glass or frost (not the main page behind it):
                        // see [AudioEffects]. In Frost on API 31+, popupSurface
                        // blurs LocalAppBackdrop via liquidGlass, so provide
                        // playerMenuBackdrop in both Glass and Frost.
                        CompositionLocalProvider(
                            com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop provides
                                (playerMenuBackdrop.takeIf { playerMenuBlurOn }
                                    ?: com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop.current),
                        ) {
                            com.sudhanshu.musicpaglu.ui.components.AudioEffectsHost(
                                hazeState = playerSleeveTone.haze ?: hazeState,
                            )
                        }
                    }
                }
            }
            // One player, moved rather than built again when the window goes
            // between split and not (a resize, a fold, the setting) with it up.
            val currentPlayerBody by rememberUpdatedState(playerBody)
            val movablePlayer = remember { androidx.compose.runtime.movableContentOf { currentPlayerBody() } }
            if (playerDocked) {
                // Docked on the right of a split window, open for as long as the
                // window is split: no sheet, no pull, no close.
                BackHandler(enabled = playerFullScreen) { CustomizationSettings.setTabletPlayerFullScreen(false) }
                DockedPlayerPane(
                    paneWidth = dockPaneWidth,
                    windowWidth = windowWidth,
                    fullScreen = playerFullShown,
                    onToggleFullScreen = { CustomizationSettings.setTabletPlayerFullScreen(!playerFullScreen) },
                    shown = { playerPaneFade.value },
                    grow = { playerPaneGrow.value },
                ) {
                    movablePlayer()
                }
            } else if (!reducePlayerMotion || com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.active) {
                // During the onboarding tour, always this one, so the tour's card is drawn over it.
                // One panel, in this window: the mini player's pill and the
                // full player are the same surface, which grows from the
                // pill's rect to the whole window and shrinks back into it —
                // see [PlayerPanel]. Not a sheet's window, so what that window
                // gave the player is carried out here: back, the drag down to
                // put it away, and the ⋯ menu above it.
                DisposableEffect(playerSheetMotion) {
                    playerDock.sheetOffset = playerSheetMotion::position
                    onDispose {
                        playerDock.sheetOffset = null
                        playerSheetMotion.onSheetGone()
                    }
                }
                // Composed ahead of the player, so the player's own handlers —
                // the lyrics and the queue putting themselves away first — are
                // newer and are asked before this one. Predictive: the back
                // swipe pulls the player down the way a drag does, and letting
                // go finishes the same slide home.
                PredictiveBackHandler { events ->
                    try {
                        events.collect { event -> playerSheetMotion.backProgress(event.progress) }
                        playerSheetMotion.close()
                    } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                        playerSheetMotion.backCancelled()
                        throw cancelled
                    }
                }
                PlayerPanel(
                    dock = playerDock,
                    motion = playerSheetMotion,
                    song = shownPlayerSong,
                    isPlaying = player.isPlaying,
                    isLoading = playPauseBusy,
                    glass = com.sudhanshu.musicpaglu.ui.components.foldingNavBarNow(),
                    hazeState = hazeState,
                    position = player.position,
                    durationMs = player.durationMs,
                    scrimAlpha = PLAYER_SCRIM_ALPHA,
                    onLaidOut = { size ->
                        playerDock.sheetTravel = size.height.toFloat()
                        playerSheetMotion.laidOut = true
                    },
                ) {
                    movablePlayer()
                }
            } else {
                // What rememberModalBottomSheetState builds, but able to start open,
                // and with every hide routed through [playerSheetMotion] — a drag
                // released low, a back press, a tap on the scrim. Refused here and
                // carried out there, on a curve slow enough to watch the artwork
                // fly home on, rather than on the sheet's own.
                val sheetDensity = LocalDensity.current
                val confirmSheetValue: (SheetValue) -> Boolean = { value ->
                    // Read when asked, not when the sheet was made: the setting
                    // can change while the player is up.
                    if (value == SheetValue.Hidden && !reducePlayerMotion) {
                        playerSheetMotion.close()
                        false
                    } else {
                        true
                    }
                }
                val nowPlayingSheetState = rememberSaveable(
                    saver = SheetState.Saver(
                        skipPartiallyExpanded = true,
                        confirmValueChange = confirmSheetValue,
                        density = sheetDensity,
                        skipHiddenState = false,
                    ),
                ) {
                    SheetState(
                        skipPartiallyExpanded = true,
                        density = sheetDensity,
                        // Already open when the app is the one raising it: its
                        // content is held down, and slid up, by the motion.
                        initialValue = if (playerSheetMotion.holding) SheetValue.Expanded else SheetValue.Hidden,
                        confirmValueChange = confirmSheetValue,
                    )
                }
                DisposableEffect(nowPlayingSheetState) {
                    playerSheetMotion.sheet = nowPlayingSheetState
                    playerDock.sheetOffset = playerSheetMotion::position
                    onDispose {
                        playerDock.sheetOffset = null
                        playerSheetMotion.onSheetGone()
                    }
                }
                ModalBottomSheet(
                    onDismissRequest = { showNowPlaying = false },
                    sheetState = nowPlayingSheetState,
                    // None of M3's: it follows the sheet's own animation, which is
                    // no longer what moves the player. The player draws its own,
                    // off where the player actually is — see the content below.
                    scrimColor = if (reducePlayerMotion) BottomSheetDefaults.ScrimColor else Color.Transparent,
                    // The player fills the screen and paints its own background to
                    // the very top, so the sheet's default 28.dp top corners would
                    // only cut two notches out of the artwork behind the status bar.
                    // Square, and not clipped along its top — see [PlayerSheetShape].
                    shape = PlayerSheetShape,
                    containerColor = Color.Transparent,
                    dragHandle = null,
                    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
                    // M3 caps a bottom sheet at [BottomSheetDefaults.SheetMaxWidth]
                    // (640.dp) and centres it once the window is wider than that —
                    // built for a sheet that's meant to look like a sheet next to
                    // visible content either side. This one is the whole player;
                    // capped at 640dp on a tablet it renders as a narrow card with
                    // the page it's supposed to be covering visible down both
                    // sides. Unspecified opts out of the cap entirely, so the
                    // sheet always spans the full window this app draws it for.
                    sheetMaxWidth = Dp.Unspecified,
                    // Back is the app's to carry out, like every other close — see
                    // the handler below. Left to M3, a back press is the one close
                    // that never asks `confirmValueChange`: the sheet hides itself
                    // straight away on its own curve, then the window leaves on its
                    // exit animation with the artwork still drawn in it.
                    properties = ModalBottomSheetProperties(shouldDismissOnBackPress = reducePlayerMotion),
                ) {
                    // With M3's own back off, the dialog's dispatcher ends here.
                    // Composed ahead of the player, so the player's own handlers —
                    // the lyrics and the queue putting themselves away first — are
                    // newer and are asked before this one.
                    // Predictive: the back swipe pulls the player down the way a
                    // drag does, and letting go finishes the same slide home.
                    PredictiveBackHandler(enabled = !reducePlayerMotion) { events ->
                        try {
                            events.collect { event -> playerSheetMotion.backProgress(event.progress) }
                            playerSheetMotion.close()
                        } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                            playerSheetMotion.backCancelled()
                            throw cancelled
                        }
                    }
                    // Keeps a sheet still "settling" after a lyrics or queue
                    // scroll from taking the next touch meant for that list.
                    // See [PlayerSheetMotion.attachWindow].
                    val sheetWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
                    // The player's window holds focus while it is up, so the volume
                    // keys reach it rather than the activity.
                    DacVolumeKeys()
                    DisposableEffect(sheetWindow, reducePlayerMotion) {
                        if (!reducePlayerMotion) playerSheetMotion.attachWindow(sheetWindow)
                        onDispose { }
                    }
                    Box(
                        Modifier
                            // Where the app is holding the player, if it is — see
                            // [PlayerSheetMotion.contentOffsetPx]. Placement only.
                            .offset { IntOffset(0, playerSheetMotion.contentOffsetPx()) }
                            // The dim behind the player, from the window's top to
                            // its bottom whatever the player's offset, and as deep
                            // as the player is open.
                            .drawBehind {
                                val open = playerDock.openFraction()
                                // Not at all under a portrait player that is fully up:
                                // its own background is opaque, and a full-screen
                                // blend behind it is paid on every frame the window
                                // draws for nothing anyone can see.
                                if (!reducePlayerMotion && open > 0f && !(open >= 1f && playerDock.attached)) {
                                    val top = playerSheetMotion.position().takeUnless { it.isNaN() } ?: 0f
                                    drawRect(
                                        color = Color.Black.copy(alpha = PLAYER_SCRIM_ALPHA * open),
                                        topLeft = Offset(0f, -top.toInt().toFloat()),
                                        size = Size(size.width, size.height),
                                    )
                                }
                            }
                            .guardSheetFromContentTouches(nowPlayingSheetState)
                            // The sheet fills the window, so its height is the
                            // whole of its travel: hidden sits that far down.
                            .onSizeChanged {
                                playerDock.sheetTravel = it.height.toFloat()
                                playerSheetMotion.laidOut = true
                            },
                    ) {
                        playerBody()
                    }
                }
            }
        } else if (playerDocked) {
            // Split, with nothing to play: the pane says so, quietly.
            DockedPlayerPane(
                paneWidth = dockPaneWidth,
                windowWidth = windowWidth,
                fullScreen = false,
                onToggleFullScreen = {},
                shown = { 1f },
                grow = { 0f },
                fullScreenButton = false,
            ) {
                com.sudhanshu.musicpaglu.ui.tablet.NothingPlayingPane()
            }
        }

        // ---- Dial Wrapped ----
        // Mounted out here, over the whole window, as the Replay stories it
        // replaced were: on a tablet the page is only the left half of the row.
        // It needs a summary to tell; with nothing listened to it closes again.
        LaunchedEffect(showDialWrapped, replay.loading, replay.summary) {
            if (showDialWrapped && !replay.loading && replay.summary?.isEmpty != false) closeDialWrapped()
        }
        BackHandler(enabled = showDialWrapped && reduceAnimationSetting) { closeDialWrapped() }
        // A back swipe shrinks it as the finger goes; composed after every page's
        // handlers, so it has the swipe while it is up.
        if (!reduceAnimationSetting) {
            PredictiveBackHandler(enabled = showDialWrapped) { events ->
                var committed = false
                try {
                    events.collect { event -> wrappedBackProgress.snapTo(event.progress.coerceIn(0f, 1f)) }
                    committed = true
                    closeDialWrapped()
                    withContext(NonCancellable) { wrappedBackProgress.snapTo(0f) }
                } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
                    if (!committed) withContext(NonCancellable) { wrappedBackProgress.animateTo(0f, tween(180)) }
                    throw cancelled
                }
            }
        }
        AnimatedVisibility(
            visible = showDialWrapped && replay.summary?.isEmpty == false,
            enter = fadeIn(tween(220)) + scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.92f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.92f),
        ) {
            // Kept through the exit, so it is still there while it shrinks away.
            val held = remember { arrayOfNulls<com.sudhanshu.musicpaglu.data.stats.ReplaySummary>(1) }
            val summary = replay.summary?.takeUnless { it.isEmpty }?.also { held[0] = it } ?: held[0] ?: return@AnimatedVisibility
            Box(
                Modifier
                    .fillMaxSize()
                    .predictiveBackShrink(progress = { wrappedBackProgress.value }, pivotY = { 0.5f }),
            ) {
                com.sudhanshu.musicpaglu.ui.wrapped.DialWrappedScreen(
                    summary = summary,
                    holder = account?.name.orEmpty(),
                    onClose = closeDialWrapped,
                    onPlaylistCreated = { title ->
                        showQueueNotice(ToastGlyph.DONE, context.getString(R.string.wrapped_playlist_created) + " · " + title)
                    },
                )
            }
        }

        // A ⋮ tapped on a row: the iOS menu, hung off that button on the
        // app's liquid glass (or its frost with glass off). The player's own
        // ⋯ opens the same menu inside the player's window — see the sheet.
        IosMenuPopover(
            item = songActions?.takeIf {
                songMenuOrigin == null && dialMenuItem == null && !(menuFromPlayer && playerRaised)
            },
            anchor = MenuNav.songMenuAnchor,
            onDismiss = { songActions = null },
            backdrop = appBackdrop.takeIf { glassSamplesBackdrop },
            hazeState = hazeState,
        ) { song ->
            songMenuBody(song, SongActionsPresentation.Menu)
        }
        // Held on a dial tile: the drawer the player's Audio output menu uses,
        // on the same glass, over everything as the popup below is.
        songActions?.takeIf { songMenuOrigin == null && dialMenuItem != null }?.let { song ->
            GlassMenuDrawer(
                backdrop = appBackdrop.takeIf { glassSamplesBackdrop },
                hazeState = hazeState,
                onDismiss = { songActions = null },
                grouped = true,
            ) {
                songMenuBody(song, SongActionsPresentation.Drawer)
            }
        }
        // Over the page and its frosted bars, under the menus and alerts.
        DacVolumeHud(hazeState)
        // Liquid Glass's options, on the glass they set, over the Settings
        // page, so each change shows on the drawer (and the bar) as it is made.
        if (showGlassOptions) {
            GlassMenuDrawer(
                backdrop = appBackdrop.takeIf { glassSamplesBackdrop },
                hazeState = hazeState,
                onDismiss = { showGlassOptions = false },
                seeThrough = true,
            ) {
                LiquidGlassOptions()
            }
        }
        // Drawn over everything, tab bar and mini player included, and kept
        // composed through its own exit — so it is not gated on songActions.
        HeldContextMenu(
            item = songActions,
            held = songMenuOrigin,
            hazeState = hazeState,
            onDismiss = { songActions = null },
            // Tapping the lifted track opens its album, as Apple Music's does.
            onPreviewClick = { song ->
                song.albumId?.let { id ->
                    songActions = null
                    viewModel.openDetail(id, song.albumName ?: song.title, song.artist, song.thumbnailUrl, BrowseType.ALBUM)
                }
            },
        ) { song ->
            songMenuBody(song, SongActionsPresentation.Menu)
        }
        // A closed menu forgets where it was held, so whatever opens it next
        // — the ⋮, the player — starts from the sheet.
        LaunchedEffect(songActions == null) {
            if (songActions == null) {
                songMenuOnPlaylist = false
                songMenuOrigin = null
                menuFromHistory = false
            }
        }
        // With the player open over the bars: the toast at the top, under the
        // status bar and the camera.
        // A toast that came up here stays here, the player opened or not.
        // With a song's menu up too (its scrim and panel cover the foot's
        // host): drawn here, after the menus, so it shows over them.
        val toastsAtTop = (showNowPlaying && !pagesSplit.docked) || songActions != null
        val toastOverPlayer = showNowPlaying && !pagesSplit.docked
        val toastPlayerStyle = com.sudhanshu.musicpaglu.ui.components.playerStyle()
        val toastPlayerBlur = toastOverPlayer &&
            (toastPlayerStyle == com.sudhanshu.musicpaglu.data.settings.AppStyle.GLASS ||
                toastPlayerStyle == com.sudhanshu.musicpaglu.data.settings.AppStyle.FROST)
        androidx.compose.runtime.SideEffect { com.sudhanshu.musicpaglu.ui.components.DialToasts.showAtTop = toastsAtTop }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            CompositionLocalProvider(
                com.sudhanshu.musicpaglu.ui.components.LocalStyleOverride provides
                    (toastPlayerStyle.takeIf { toastOverPlayer }
                        ?: com.sudhanshu.musicpaglu.ui.components.LocalStyleOverride.current),
                com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop provides
                    (playerSheetBackdrop.takeIf { toastPlayerBlur }
                        ?: com.sudhanshu.musicpaglu.ui.components.LocalAppBackdrop.current),
            ) {
                com.sudhanshu.musicpaglu.ui.components.DialToastHost(
                    modifier = Modifier
                        .windowInsetsPadding(
                            androidx.compose.foundation.layout.WindowInsets.safeDrawing
                                .only(androidx.compose.foundation.layout.WindowInsetsSides.Top),
                        )
                        .padding(top = 12.dp),
                    atTop = true,
                    hazeState = playerSheetHaze.takeIf { toastOverPlayer } ?: hazeState,
                )
            }
        }

        // ---- Add to playlist / new playlist ----
        // One sheet for both, because they are one decision: the list of
        // playlists with a way to make another. `creatingPlaylist` opens it
        // straight onto the form, which is what the Library tile means.
        if (playlistTarget != null || creatingPlaylist) {
            val target = playlistTarget
            val dismiss = {
                playlistTarget = null
                creatingPlaylist = false
            }
            SlideDownBottomSheet(
                onDismissRequest = dismiss,
                // Open all the way at once, so its Add button at the foot is
                // on screen without a second pull.
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it
                // is up: over the player, it bends the player's own picture.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                // Over the player, the player's style and not the app's:
                // glass, the frost of the mini player, or a solid fill.
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                PlaylistPickerSheet(
                    playlists = playlists,
                    loading = playlistsLoading,
                    songs = target.orEmpty(),
                    startCreating = target == null,
                    // Bringing a playlist over from Spotify is the other way to
                    // start one, so it is offered beside Create.
                    onImportSpotify = if (target == null) {
                        {
                            dismiss()
                            showSpotifyImportDialog = true
                        }
                    } else {
                        null
                    },
                    onAdd = { picked ->
                        target?.let { songs ->
                            viewModel.addToPlaylists(picked, songs) { added, alreadyThere, failed ->
                                // One line for the whole batch, saying the
                                // outcome that matters most: what went in, else
                                // that it was all there already, else that it
                                // didn't work.
                                viewModel.showPlaylistAddNotice(context, added, alreadyThere, failed)
                            }
                        }
                        dismiss()
                    },
                    onCreate = { title, privacy ->
                        viewModel.createPlaylist(title, privacy, target.orEmpty())
                        dismiss()
                    },
                )
            }
        }

        // "Delete the local files?", from a downloaded song's menu on a page (over the
        // player, the alert above takes it): it grows in from the middle and shrinks away.
        if (!showNowPlaying) {
            confirmDeleteDownload?.let { target ->
                androidx.activity.compose.BackHandler { confirmDeleteDownload = null }
                com.sudhanshu.musicpaglu.ui.components.ConfirmationAlert(
                    hazeState = hazeState,
                    title = stringResource(R.string.delete_download),
                    description = stringResource(R.string.delete_local_files_question),
                    confirmLabel = stringResource(R.string.delete),
                    destructive = true,
                    onConfirm = {
                        confirmDeleteDownload = null
                        scope.launch { Downloads.delete(context, target.videoId) }
                    },
                    onDismiss = { confirmDeleteDownload = null },
                )
            }
        }

        // ---- Add to a device playlist / new device playlist ----
        // The sheet above over the offline player's own playlists, for a track
        // that is a file on this device. Nothing here waits on a network, so
        // there is no loading state and the outcome is known on the tap.
        if (offlinePlaylistTarget != null || creatingOfflinePlaylist) {
            val target = offlinePlaylistTarget
            val dismiss = {
                offlinePlaylistTarget = null
                creatingOfflinePlaylist = false
            }
            val choices = remember(offlinePlaylists) {
                offlinePlaylists.map { playlist ->
                    UserPlaylist(
                        playlistId = playlist.id,
                        title = playlist.title,
                        subtitle = context.resources.getQuantityString(
                            R.plurals.song_count_plural,
                            playlist.songs.size,
                            playlist.songs.size,
                        ),
                        thumbnailUrl = playlist.songs.firstNotNullOfOrNull { it.thumbnailUrl }
                            .takeUnless { playlist.isLiked },
                    )
                }
            }
            SlideDownBottomSheet(
                onDismissRequest = dismiss,
                // Open all the way at once, so its Add button at the foot is
                // on screen without a second pull.
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it
                // is up: over the player, it bends the player's own picture.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                // Over the player, the player's style and not the app's:
                // glass, the frost of the mini player, or a solid fill.
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                PlaylistPickerSheet(
                    playlists = choices,
                    loading = false,
                    songs = target.orEmpty(),
                    startCreating = target == null,
                    offline = true,
                    onAdd = { picked ->
                        target?.let { songs ->
                            val result = OfflinePlaylists.add(picked.mapTo(HashSet()) { it.playlistId }, songs)
                            com.sudhanshu.musicpaglu.ui.components.DialToasts.show(
                                glyph = when {
                                    result.added > 0 -> ToastGlyph.DONE
                                    result.alreadyThere > 0 -> ToastGlyph.INFO
                                    else -> ToastGlyph.ERROR
                                },
                                text = when {
                                    result.added > 1 -> context.resources.getQuantityString(
                                        R.plurals.added_to_playlists_notice, result.added, result.added,
                                    )
                                    result.added == 1 -> context.getString(R.string.song_added_to_playlist)
                                    result.alreadyThere > 0 -> context.getString(R.string.song_already_in_playlist)
                                    else -> context.getString(R.string.failed)
                                },
                            )
                        }
                        dismiss()
                    },
                    onCreate = { title, _ ->
                        OfflinePlaylists.create(title, target.orEmpty())
                        if (!target.isNullOrEmpty()) {
                            com.sudhanshu.musicpaglu.ui.components.DialToasts.show(
                                context.getString(R.string.song_added_to_playlist),
                                glyph = ToastGlyph.DONE,
                            )
                        }
                        dismiss()
                    },
                )
            }
        }

        if (showSpotifyImportDialog) {
            BackHandler { showSpotifyImportDialog = false }
            SpotifyImportAlert(
                hazeState = hazeState,
                signedIn = signedIn,
                onImported = { title, privacy, songs ->
                    viewModel.createPlaylistWithVideoIds(
                        title,
                        privacy,
                        songs.map { it.videoId },
                        songs,
                    ) { browseId, pTitle, savedLocally ->
                        showQueueNotice(
                            if (savedLocally && signedIn) ToastGlyph.WARNING else ToastGlyph.DONE,
                            context.getString(
                                if (savedLocally && signedIn) R.string.spotify_import_local_fallback
                                else R.string.spotify_import_done,
                                pTitle,
                            ),
                        )
                        browseId?.let { id ->
                            viewModel.openDetail(id, pTitle, "${songs.size} songs", songs.firstOrNull()?.thumbnailUrl)
                        }
                    }
                },
                onDismiss = { showSpotifyImportDialog = false },
            )
        }

        // ---- Bulk actions on a multi-selection ----
        // What the ⋯ opens while rows are ticked on a release page or a
        // library folder — see [ListSelection].
        ListSelectionMenuHost(
            backdrop = appBackdrop.takeIf { glassSamplesBackdrop },
            hazeState = hazeState,
            onPlay = { songs -> play(songs, 0) },
            onPlayNext = playSongsNext,
            onAddToQueue = addSongsToQueue,
            // Files on this device go to the device's own playlists, as a
            // single file's menu sends them; anything else to the account's.
            onAddToPlaylist = { songs ->
                if (songs.all { it.localUri != null }) {
                    offlinePlaylistTarget = songs
                } else {
                    viewModel.loadPlaylists()
                    playlistTarget = songs.filter { it.localUri == null }
                }
            },
            onDownload = { songs -> startDownload(songs, null) },
        )

        com.sudhanshu.musicpaglu.ui.components.EndPlaylistEditElsewhere(detail?.browseId)

        // ---- Album / playlist actions ----
        // Opened by holding a card on any tab, or from the release page's own
        // overflow. What a track's long-press menu is to one song, this is to
        // the whole release — the queue rows above all.
        // One body for the sheet and the popup alike — see songMenuBody.
        val browseMenuBody: @Composable (BrowseTarget, SongActionsPresentation) -> Unit = { target, presentation ->
            // Every row here closes the menu first: the tracks may still have to
            // be fetched, and leaving the sheet up over a request nothing on it
            // reports on reads as a tap that didn't land.
            val act: ((List<Song>) -> Unit) -> () -> Unit = { action ->
                {
                    browseActions = null
                    withBrowseSongs(target, action)
                }
            }
            // Whose playlist this is, asked here rather than carried in by
            // whatever opened the sheet.
            //
            // Only the playlist's own page states it (see
            // InnertubeParser.parsePlaylistOwned), so a card has to send for the
            // answer and the sheet is already up by the time it lands — hence
            // read as state rather than settled once when the target was built.
            // Rename and Delete are absent until the answer says they apply, so
            // the sheet's worst moment is a beat without them on the user's own
            // playlist, rather than offering to delete a stranger's.
            LaunchedEffect(target.browseId) {
                viewModel.resolvePlaylistOwnership(target.browseId)
            }
            // Spelt out here rather than left to MainViewModel.editablePlaylist,
            // which is the same rule over the same two lists: that reads them as
            // plain values, which is right for a click handler and invisible to
            // Compose. Both are read from collected state so this sheet actually
            // recomposes when the answer arrives.
            val ownedPlaylists by viewModel.playlistOwned.collectAsStateWithLifecycle()
            val playlist = target.browseId
                ?.takeIf { signedIn && ownedPlaylists[it] == true }
                ?.let { id -> playlists.firstOrNull { it.browseId == id } }
            val remote = target.browseId?.startsWith("local:") == false
            // Spotify playlists saved on this device ("local:playlist:sp_local_…")
            // carry real YouTube video ids, so they download like a remote
            // playlist — but they have no YouTube Music page, so Share stays
            // on [remote] alone. The device-folder ids ("local:downloads",
            // "local:all", …) are neither.
            val downloadable = remote ||
                target.browseId?.startsWith("local:playlist:sp_local_") == true
            val pinnedPlaylists by AppSettings.pinnedPlaylists.collectAsStateWithLifecycle()
            // Device playlists have nowhere on the Library page to be pinned
            // to that would still mean anything off-device.
            val pinnableId = target.browseId?.takeIf {
                target.type == BrowseType.PLAYLIST && !it.startsWith(OfflinePlaylists.PREFIX)
            }
            // One of the offline player's own playlists, which are the user's
            // to rename and delete — all but Liked, which is the app's.
            val offlineEditable = OfflinePlaylists.get(target.browseId)?.takeUnless { it.isLiked }
            // The artist's star, asked for as the menu opens (signed in only:
            // following is the account's).
            val artistId = target.browseId?.takeIf { target.type == BrowseType.ARTIST && remote }
            var artistFollow by remember(artistId) {
                mutableStateOf(artistId?.let(viewModel::knownArtistSubscription))
            }
            // Until the answer is in, the row stands in place, untappable, so
            // the menu doesn't grow a row a second after it opens.
            var artistFollowAsked by remember(artistId) { mutableStateOf(artistFollow != null) }
            LaunchedEffect(artistId, signedIn) {
                if (artistId != null && signedIn) {
                    viewModel.loadArtistSubscription(artistId) {
                        artistFollow = it
                        artistFollowAsked = true
                    }
                }
            }
            val customCover = com.sudhanshu.musicpaglu.data.CustomCovers.coverFor(pinnableId, customCovers)
            // An album, or a device album held on the Albums tab (which
            // arrives with no type, as its rows all name the one album).
            val albumTarget = target.type == BrowseType.ALBUM ||
                (target.type == BrowseType.OTHER && target.browseId == null && target.songs.isNotEmpty() &&
                    target.songs.all { it.albumName.equals(target.title, ignoreCase = true) })
            val chosenAlbumArt = if (albumTarget) {
                com.sudhanshu.musicpaglu.data.AlbumArtChoices.chosen(target.browseId, target.title, albumArtChoices)
            } else {
                null
            }
            // A Spotify card has no tracks in hand and no page on YouTube
            // Music: nothing that needs either is offered on it.
            val spotify = target.browseId?.startsWith(SPOTIFY_PAGE_PREFIX) == true
            val spotifyCard = spotify && target.fromCard
            // A synced playlist, or one of the account's on Spotify, asks in a window.
            val deleteWindow = com.sudhanshu.musicpaglu.ui.components.deleteWindowFor(
                browseId = target.browseId?.takeIf { target.type == BrowseType.PLAYLIST },
                title = target.title,
                ownYouTube = playlist != null,
                onDone = { browseActions = null },
            )
            BrowseActionsSheet(
                // The live answer, not the one the target was built with.
                target = target.copy(
                    playlist = playlist ?: offlineEditable?.let {
                        UserPlaylist(playlistId = it.id, title = it.title, subtitle = "", thumbnailUrl = null)
                    },
                    thumbnailUrl = customCover ?: chosenAlbumArt ?: target.thumbnailUrl,
                ),
                presentation = presentation,
                onRenameInSheet = {
                    browseRenameInSheet = true
                    browseMenuOrigin = null
                },
                startRenaming = browseRenameInSheet,
                sync = com.sudhanshu.musicpaglu.ui.components.syncMenuRow(
                    browseId = target.browseId?.takeIf { target.type == BrowseType.PLAYLIST },
                    title = target.title,
                    youTubeSignedIn = signedIn,
                    onDone = { browseActions = null },
                ),
                onEditPlaylist = target.browseId
                    ?.takeIf { !target.fromCard && target.type == BrowseType.PLAYLIST && viewModel.playlistEditable(it) }
                    ?.let { id ->
                        {
                            browseActions = null
                            com.sudhanshu.musicpaglu.ui.components.startPlaylistEdit(context, viewModel, id, target.title)
                        }
                    },
                // Its own page's menu: picking several songs starts here now.
                onMultiSelect = com.sudhanshu.musicpaglu.ui.components.ListSelection.startHandler
                    ?.takeIf { !target.fromCard }
                    ?.let { start -> { browseActions = null; start() } },
                onPlayNext = act(playSongsNext).takeUnless { spotifyCard },
                onAddToQueue = act(addSongsToQueue).takeUnless { spotifyCard },
                onPlay = act { songs -> play(songs, 0) }.takeIf { target.fromCard && !spotify },
                onShuffle = act { songs ->
                    // As on a release page: shuffle goes on before the queue
                    // is built, so it is built shuffled rather than played
                    // out of order.
                    QueueShuffle.enableForNextQueue()
                    play(songs, songs.indices.random())
                }.takeIf { target.fromCard && !spotify },
                onOpen = target.browseId
                    ?.takeIf { target.fromCard }
                    ?.let { id ->
                        {
                            browseActions = null
                            viewModel.openDetail(
                                browseId = id,
                                title = target.title,
                                subtitle = target.subtitle,
                                thumbnailUrl = target.thumbnailUrl,
                                type = target.type,
                            )
                        }
                    },
                // The one place a whole release is asked for, from a card and
                // from the release's own page alike — its header spends that
                // spot on the search now. Nothing on this device needs
                // fetching to be on it, so a local page is the exception.
                // What the target carries that the tracks don't is the
                // release's own name and cover, which is exactly what the
                // record wants.
                onDownloadAll = act { songs ->
                    startDownload(
                        songs,
                        target.browseId
                            ?.takeIf { target.type != BrowseType.ARTIST }
                            ?.let { id ->
                                DownloadTarget(
                                    id = id,
                                    title = target.title,
                                    subtitle = target.subtitle,
                                    thumbnailUrl = target.thumbnailUrl,
                                    playlist = target.type == BrowseType.PLAYLIST,
                                )
                            },
                    )
                }.takeIf { downloadable && !spotifyCard },
                // The same link a share off YouTube Music's own overflow
                // gives — built from the browse id rather than fetched,
                // since nothing about it depends on the tracks or the
                // account. Left off an artist card (Share there is a
                // channel link, not a release, and nobody asked for it)
                // and off anything with no real browse id behind it.
                onShare = target.browseId
                    ?.takeIf { remote && !it.startsWith(SPOTIFY_PAGE_PREFIX) }
                    ?.takeIf { target.type == BrowseType.ALBUM || target.type == BrowseType.PLAYLIST }
                    ?.let { id ->
                        {
                            val url = if (target.type == BrowseType.PLAYLIST) {
                                "https://music.youtube.com/playlist?list=${id.removePrefix("VL")}"
                            } else {
                                "https://music.youtube.com/browse/$id"
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, target.title))
                            browseActions = null
                        }
                    },
                // Read as the menu is drawn, which it is afresh each time it opens.
                // That covers a show pinned to the Podcasts page's dial too.
                inSpeedDial = CustomizationSettings.isPinnedToSpeedDial(target.browseId),
                onToggleSpeedDial = target.browseId?.takeIf { remote && speedDialsOn }?.let { id ->
                    {
                        val pinned = CustomizationSettings.toggleSpeedDial(
                            ShelfItem(
                                title = target.title,
                                subtitle = target.subtitle,
                                thumbnailUrl = target.thumbnailUrl,
                                videoId = null,
                                browseId = id,
                            ),
                        )
                        browseActions = null
                        showQueueNotice(
                            if (pinned) ToastGlyph.DONE else ToastGlyph.REMOVED,
                            context.getString(
                                if (pinned) R.string.added_to_speed_dial else R.string.removed_from_speed_dial,
                            ),
                        )
                    }
                },
                isPinned = pinnableId != null && pinnableId in pinnedPlaylists,
                pinLabel = if (spotify) {
                    stringResource(
                        if (pinnableId in pinnedPlaylists) R.string.unpin_from_playlists_page else R.string.pin_to_playlists_page,
                    )
                } else {
                    null
                },
                onTogglePin = pinnableId?.let { id ->
                    {
                        // A Spotify playlist saves its looks with the pin.
                        val spotify = ShelfItem(target.title, target.subtitle, target.thumbnailUrl, null, id)
                            .toSpotifyPlaylist()
                        val nowPinned = if (spotify != null) {
                            AppSettings.togglePinnedSpotifyPlaylist(spotify)
                        } else {
                            AppSettings.togglePinnedPlaylist(id)
                        }
                        if (!nowPinned && id !in pinnedPlaylists) {
                            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                                context,
                                context.getString(
                                    R.string.pinned_playlist_limit,
                                    AppSettings.MAX_PINNED_PLAYLISTS,
                                ),
                                Toast.LENGTH_SHORT,
                                ToastGlyph.WARNING,
                            ).show()
                        }
                        browseActions = null
                    }
                },
                onRename = playlist?.let { p ->
                    { name: String ->
                        browseActions = null
                        viewModel.renamePlaylist(p, name)
                    }
                } ?: offlineEditable?.let { p ->
                    { name: String ->
                        browseActions = null
                        OfflinePlaylists.rename(p.browseId, name)
                        viewModel.retitleDetail(p.browseId, name.trim())
                    }
                },
                onReorder = playlist?.let { p ->
                    {
                        browseActions = null
                        reorderTarget = p
                        reorderEntries = UiState.Loading
                        reorderSaving = false
                        viewModel.loadPlaylistEntries(p) { result ->
                            if (reorderTarget != p) return@loadPlaylistEntries
                            reorderEntries = result.fold(
                                onSuccess = { UiState.Success(it) },
                                onFailure = { UiState.Error(context.getString(R.string.failed)) },
                            )
                        }
                    }
                },
                // Local to this device: YouTube Music's own cover upload isn't
                // something the app's API can do, so any playlist can take one.
                // One row at a time: Remove takes its place once a cover is set.
                onSetCustomCover = pinnableId?.takeIf { customCover == null && !spotify }?.let { id ->
                    {
                        browseActions = null
                        coverDialogFor = id
                    }
                },
                onRemoveCustomCover = pinnableId?.takeIf { customCover != null }?.let { id ->
                    {
                        browseActions = null
                        com.sudhanshu.musicpaglu.data.CustomCovers.remove(id)
                    }
                },
                onChooseAlbumArt = target
                    .takeIf { albumTarget && com.sudhanshu.musicpaglu.data.AlbumArtChoices.worthOffering(it.songs) }
                    ?.let { album ->
                        {
                            browseActions = null
                            albumArtPick = album
                        }
                    },
                deleteAsks = deleteWindow != null,
                onDelete = deleteWindow ?: playlist?.let { p ->
                    {
                        browseActions = null
                        viewModel.deletePlaylist(p)
                    }
                } ?: offlineEditable?.let { p ->
                    {
                        browseActions = null
                        // Its page has nothing left to show; take it away too.
                        if (detail?.browseId == p.browseId) viewModel.closeDetail()
                        OfflinePlaylists.delete(p.browseId)
                    }
                },
                onDeleteDownload = target.downloadId?.let { id ->
                    {
                        browseActions = null
                        scope.launch { Downloads.deleteCollection(context, id) }
                    }
                },
                onStartRadio = act { songs ->
                    songs.firstOrNull()?.let(startRadio)
                }.takeIf { target.fromCard && remote && !spotify },
                aiMixActive = aiMixActive,
                onAiMix = act { songs ->
                    if (songs.isNotEmpty()) {
                        AiMix.arm()
                        play(songs, 0)
                        showQueueNotice(ToastGlyph.DONE, context.getString(R.string.ai_mix_started))
                    }
                }.takeUnless { spotifyCard },
                favorite = artistFollow?.subscribed,
                favoritePending = artistId != null && signedIn && !artistFollowAsked,
                onToggleFavorite = artistId?.let { id ->
                    artistFollow?.let { follow ->
                        {
                            // Shown at once, put back if YouTube says no.
                            val next = !follow.subscribed
                            artistFollow = follow.copy(subscribed = next)
                            viewModel.setArtistSubscribed(id, follow, next) { ok ->
                                if (!ok) artistFollow = follow
                            }
                        }
                    }
                },
                onRemoveFromDial = dialMenuItem?.takeIf { it.browseId != null && it.browseId == target.browseId }?.let { item ->
                    {
                        browseActions = null
                        CustomizationSettings.removeFromDial(item)
                        showQueueNotice(ToastGlyph.REMOVED, context.getString(R.string.removed_from_dial))
                    }
                },
                onToggleDialLabel = dialMenuItem?.takeIf { it.browseId != null && it.browseId == target.browseId }?.let { item ->
                    {
                        browseActions = null
                        CustomizationSettings.toggleDialLabel(item)
                    }
                },
                dialLabelHidden = dialLabels == (target.browseId in dialHiddenLabels),
            )
        }
        songArtPick?.let { (song, album) ->
            SlideDownBottomSheet(
                onDismissRequest = { songArtPick = null },
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it is up.
                // Over the player, the player's style on its recording, as
                // Save to playlist has it: a solid fill of the page was black.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                com.sudhanshu.musicpaglu.ui.components.AlbumArtPickerSheet(
                    target = album,
                    song = song,
                    onPick = { url ->
                        songArtPick = null
                        scope.launch {
                            if (url == null) {
                                com.sudhanshu.musicpaglu.data.AlbumArtChoices.clearSong(song)
                            } else {
                                com.sudhanshu.musicpaglu.data.AlbumArtChoices.pickForSong(context, song, url)
                            }
                            // The library's rows were read with the old art.
                            viewModel.loadLibrarySongs()
                        }
                    },
                )
            }
        }
        albumArtPick?.let { target ->
            SlideDownBottomSheet(
                onDismissRequest = { albumArtPick = null },
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it is up.
                // Over the player, the player's style on its recording, as
                // Save to playlist has it: a solid fill of the page was black.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                com.sudhanshu.musicpaglu.ui.components.AlbumArtPickerSheet(
                    target = target,
                    onPick = { url ->
                        albumArtPick = null
                        scope.launch {
                            if (url == null) {
                                com.sudhanshu.musicpaglu.data.AlbumArtChoices.clear(target.browseId, target.title)
                            } else {
                                com.sudhanshu.musicpaglu.data.AlbumArtChoices.pick(
                                    context, target.browseId, target.title, url, target.songs,
                                )
                            }
                            // The library's rows were read with the old art.
                            viewModel.loadLibrarySongs()
                        }
                    },
                )
            }
        }
        // A ⋯ tapped on a release page or a card: the iOS menu, hung off it.
        IosMenuPopover(
            item = browseActions?.takeIf { browseMenuOrigin == null && dialMenuItem == null && !browseRenameInSheet },
            anchor = MenuNav.browseMenuAnchor,
            onDismiss = { browseActions = null },
            backdrop = appBackdrop.takeIf { glassSamplesBackdrop },
            hazeState = hazeState,
        ) { target ->
            browseMenuBody(target, SongActionsPresentation.Menu)
        }
        // Rename from a menu: a text field and its keyboard have no place on a
        // panel floating over the page, so it goes on to a sheet holding the form.
        browseActions?.takeIf { browseMenuOrigin == null && dialMenuItem == null && browseRenameInSheet }?.let { target ->
            SlideDownBottomSheet(
                onDismissRequest = { browseActions = null },
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it is up.
                // Over the player, the player's style on its recording, as
                // Save to playlist has it: a solid fill of the page was black.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                browseMenuBody(target, SongActionsPresentation.Sheet)
            }
        }
        browseActions?.takeIf { browseMenuOrigin == null && dialMenuItem != null }?.let { target ->
            GlassMenuDrawer(
                backdrop = appBackdrop.takeIf { glassSamplesBackdrop },
                hazeState = hazeState,
                onDismiss = { browseActions = null },
                grouped = true,
            ) {
                browseMenuBody(target, SongActionsPresentation.Drawer)
            }
        }
        HeldContextMenu(
            item = browseActions,
            held = browseMenuOrigin,
            hazeState = hazeState,
            onDismiss = { browseActions = null },
            // Tapping the lifted card opens it, as a tap on it in the list
            // would have. Not for a Local Music grouping, which has no page.
            onPreviewClick = { target ->
                target.browseId?.let { id ->
                    browseActions = null
                    viewModel.openDetail(
                        browseId = id,
                        title = target.title,
                        subtitle = target.subtitle,
                        thumbnailUrl = target.thumbnailUrl,
                        type = target.type,
                    )
                }
            },
        ) { target ->
            browseMenuBody(target, SongActionsPresentation.Menu)
        }
        // Add RSS Feed and a feed's menu, from the podcast Subscriptions page.
        com.sudhanshu.musicpaglu.ui.components.RssAlertsHost(hazeState)
        LaunchedEffect(browseActions == null) {
            if (browseActions == null) {
                browseMenuOrigin = null
                browseRenameInSheet = false
            }
        }
        // Either menu shut: whatever opens next didn't come off a dial unless it says so.
        LaunchedEffect(browseActions == null && songActions == null) {
            if (browseActions == null && songActions == null) dialMenuItem = null
        }

        // ---- Reorder playlist ----
        // Full height, and the list never hands its leftover scroll to the
        // sheet: every vertical drag inside it is meant for a row or the list,
        // and one that pulled the sheet down instead would throw the new order
        // away. (Material3 1.3 has no sheetGesturesEnabled; the row drags
        // consume their own events, so the list's overscroll is the only path.)
        reorderTarget?.let { target ->
            val close = { reorderTarget = null }
            val keepSheetStill = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = available
                    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available
                }
            }
            SlideDownBottomSheet(
                onDismissRequest = close,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it is up.
                // Over the player, the player's style on its recording, as
                // Save to playlist has it: a solid fill of the page was black.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                ReorderPlaylistSheet(
                    modifier = Modifier.nestedScroll(keepSheetStill),
                    playlist = target,
                    entries = reorderEntries,
                    saving = reorderSaving,
                    onClose = close,
                    onSave = { reordered ->
                        val original = (reorderEntries as? UiState.Success)?.data.orEmpty()
                        reorderSaving = true
                        viewModel.reorderPlaylist(target, original, reordered) { saved ->
                            reorderSaving = false
                            showQueueNotice(
                                if (saved) ToastGlyph.DONE else ToastGlyph.ERROR,
                                context.getString(if (saved) R.string.playlist_reordered else R.string.reorder_failed),
                            )
                            if (saved && reorderTarget == target) reorderTarget = null
                        }
                    },
                )
            }
        }

        // ---- Google sign-in (full screen WebView) ----
        webSession?.let { mode ->
            BackHandler { webSession = null }
            // Raised by "Use this channel", read by the browser as "take the
            // session from the page as it now stands". A counter rather than a
            // flag so a second tap, after a failed first one, is still a new
            // request rather than a value that was already true.
            var captureRequest by remember(mode) { mutableIntStateOf(0) }
            var captureFailed by remember(mode) { mutableStateOf(false) }
            var pageReady by remember(mode) { mutableStateOf(false) }
            var confirmingProfile by remember(mode) { mutableStateOf(false) }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { webSession = null }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (mode) {
                                    WebSessionMode.SIGN_IN -> stringResource(R.string.sign_in_youtube_music)
                                    WebSessionMode.SWITCH_CHANNEL -> stringResource(R.string.choose_profile)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (pageReady) {
                                Text(
                                    text = if (captureFailed) {
                                         stringResource(R.string.profile_unavailable)
                                     } else {
                                         stringResource(R.string.switch_profile_hint)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }
                        if (pageReady) {
                            TextButton(onClick = {
                                captureFailed = false
                                confirmingProfile = true
                                captureRequest++
                            }, enabled = !confirmingProfile) {
                                Text(
                                    if (confirmingProfile) stringResource(R.string.checking)
                                    else stringResource(R.string.use_this_profile),
                                )
                            }
                        }
                    }
                    YtMusicLoginScreen(
                        mode = mode,
                        initialCookie = if (mode == WebSessionMode.SWITCH_CHANNEL) {
                            realGoogleAccounts.firstOrNull { it.accountId == activeAccountId }?.cookie
                        } else null,
                        captureRequest = captureRequest,
                        onPageReady = { pageReady = it },
                        onCaptureUnavailable = {
                            confirmingProfile = false
                            captureFailed = true
                        },
                        onCaptured = { session ->
                            viewModel.onWebSession(session, mode) { accepted ->
                                confirmingProfile = false
                                if (accepted) {
                                    webSession = null
                                    // Not during the onboarding tour, which goes on over Home.
                                    if (mode == WebSessionMode.SIGN_IN && !com.sudhanshu.musicpaglu.ui.screens.OnboardingCue.active) {
                                        selectedTab = 2
                                    }
                                } else {
                                    captureFailed = true
                                }
                            }
                        },
                    )
                }
            }
        }

        // ---- Coming from the old app: its data doesn't move on its own ----
        com.sudhanshu.musicpaglu.ui.components.OldAppNoticeHost(hazeState) {
            showSettings = true
            MenuNav.settingsSection = com.sudhanshu.musicpaglu.ui.screens.SettingsCategory.YOUR_DATA
        }

        // ---- Update available (once per launch) ----
        if (showUpdateDialog) {
            updateNotice?.let { update ->
                UpdateAvailableDialog(
                    version = update.version,
                    notes = update.notes,
                    headerImage = update.headerImage,
                    onSkip = {
                        com.sudhanshu.musicpaglu.data.AppUpdateChecker.skip(update.version)
                        showUpdateDialog = false
                    },
                    hazeState = hazeState,
                    // A download in progress keeps running behind the closed
                    // sheet — only the sheet itself goes away. The top bar's
                    // update icon reopens it onto whatever state it reached.
                    onDismiss = { showUpdateDialog = false },
                    onDownload = {
                        if (update.apkUrl != null) {
                            scope.launch { AppUpdateChecker.downloadApk(context) }
                        } else {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                            showUpdateDialog = false
                        }
                    },
                    onCancelDownload = {
                        AppUpdateChecker.cancelDownload()
                    },
                    onInstall = {
                        val ready = AppUpdateChecker.download.value as? AppUpdateChecker.DownloadState.Ready
                        ready?.let { AppUpdateChecker.installApk(context, it.file) }
                    },
                    onOpenReleasePage = {
                        AppUpdateChecker.resetDownload()
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                        showUpdateDialog = false
                    },
                )
            }
        }

        linkingFile?.let { file ->
            SlideDownBottomSheet(
                onDismissRequest = { linkingFile = null },
                containerColor = MaterialTheme.colorScheme.background,
                // Glass samples the pages, which the player covers while it is up.
                // Over the player, the player's style on its recording, as
                // Save to playlist has it: a solid fill of the page was black.
                glass = !showNowPlaying || playerSheetBackdrop != null,
                backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
                style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
            ) {
                LinkToYouTubeSheet(file = file, onDone = { linkingFile = null })
            }
        }
        SongFixHost(
            controller = controller,
            currentSong = player.song,
            onNotice = showQueueNotice,
            // Over the player, the player's style on its recording.
            backdrop = playerSheetBackdrop.takeIf { showNowPlaying },
            style = com.sudhanshu.musicpaglu.ui.components.playerStyle().takeIf { showNowPlaying },
        )

        // Allo's weight, roundness and optical size, over sample pages of the app.
        androidx.compose.animation.AnimatedVisibility(
            visible = showFontCustomizer,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
        ) {
            com.sudhanshu.musicpaglu.ui.screens.FontCustomizerScreen(onClose = { showFontCustomizer = false })
        }

        if (showLyricsSources) {
            BackHandler { showLyricsSources = false }
            LyricsSourcesDialog(
                hazeState = hazeState,
                onDismiss = { showLyricsSources = false },
            )
        }

        run {
            BackHandler(enabled = librarySortMenuOpen) { librarySortMenuOpen = false }
            val sorts = LibrarySort.entries
            LibraryChoiceMenu(
                visible = librarySortMenuOpen,
                title = stringResource(R.string.sort_library),
                options = sorts.map { it.localizedLabel() },
                selected = sorts.indexOf(librarySort),
                hazeState = hazeState,
                onSelect = { index ->
                    AppSettings.setLibrarySort(sorts[index])
                    librarySortMenuOpen = false
                },
                onDismiss = { librarySortMenuOpen = false },
            )
        }

        run {
            // Held while it closes, so the menu fades out still saying what it
            // sorted rather than switching to the other folder's setting.
            val sortingFolder = remember { mutableStateOf<String?>(null) }
            folderSortMenuFor?.let { sortingFolder.value = it }
            BackHandler(enabled = folderSortMenuFor != null) { folderSortMenuFor = null }
            LibraryFolderSortMenu(
                visible = folderSortMenuFor != null,
                isDownloads = sortingFolder.value == "local:downloads",
                viewTab = sortingFolder.value?.let { folderTabs[it] ?: 0 }?.takeIf { it <= LOCAL_TAB_ALBUMS },
                sizeTab = sortingFolder.value?.let { folderTabs[it] ?: 0 }?.takeIf { it <= LOCAL_TAB_PLAYLISTS },
                hazeState = hazeState,
                onDismiss = { folderSortMenuFor = null },
            )
        }

        run {
            BackHandler(enabled = dialMenuOpen) { dialMenuOpen = false }
            HomeDialMenu(
                visible = dialMenuOpen,
                hazeState = hazeState,
                onDismiss = { dialMenuOpen = false },
            )
            PodcastsDialMenuHost(hazeState)
            // A show page's episode filter; see [EpisodeFilterMenu].
            com.sudhanshu.musicpaglu.ui.components.EpisodeFilterMenuHost(hazeState)
        }

        com.sudhanshu.musicpaglu.ui.screens.PlaylistsFilterMenu(signedIn = signedIn, hazeState = hazeState)

        run {
            BackHandler(enabled = libraryMenuOpen) { libraryMenuOpen = false }
            LibraryMenu(
                visible = libraryMenuOpen,
                selected = librarySource,
                signedIn = signedIn,
                hazeState = hazeState,
                accent = pageAccent(),
                onSelect = { picked ->
                    CustomizationSettings.setLibrarySource(picked)
                    libraryMenuOpen = false
                },
                onOpenHistory = {
                    libraryMenuOpen = false
                    historyMode = HistoryMode.YOUTUBE
                    viewModel.loadHistory()
                    showHistory = true
                },
                onDismiss = { libraryMenuOpen = false },
            )
        }

        // ---- First launch: the onboarding tour ----
        // After the dial's and the Library's menus, the nav bar's More menu, the
        // player and Audio Effects, so its card is over all of them as it opens
        // them; it steps aside while the sign-in page is up.
        com.sudhanshu.musicpaglu.ui.components.OnboardingHost(
            hazeState = hazeState,
            signedIn = signedIn,
            signInOpen = webSession != null,
            onSignIn = { webSession = WebSessionMode.SIGN_IN },
            onSelectHome = { selectedTab = TAB_HOME },
            onSetDialMenuOpen = { dialMenuOpen = it },
            onSetPlayerOpen = { open ->
                val demo = com.sudhanshu.musicpaglu.ui.components.OnboardingDemo
                if (playerDocked) {
                    // Full screen as the tour found it, once it is done with it.
                    if (open) {
                        if (demo.fullScreenBefore == null) demo.fullScreenBefore = CustomizationSettings.tabletPlayerFullScreen.value
                        CustomizationSettings.setTabletPlayerFullScreen(true)
                    } else {
                        demo.fullScreenBefore?.let { CustomizationSettings.setTabletPlayerFullScreen(it) }
                        demo.fullScreenBefore = null
                    }
                } else if (open) {
                    if (reducePlayerMotion) showNowPlaying = true else playerSheetMotion.open()
                } else {
                    showNowPlaying = false
                }
            },
            onOpenAudioEffects = { anchor -> com.sudhanshu.musicpaglu.ui.components.AudioEffects.open(anchor) },
            onCloseAudioEffects = { com.sudhanshu.musicpaglu.ui.components.AudioEffects.close(saved = false) },
            onToggleDemoMoodChip = { enable ->
                val demo = com.sudhanshu.musicpaglu.ui.components.OnboardingDemo
                if (!enable) {
                    // Only the chip the tour picked: one the listener picked stays.
                    if (demo.pickedChip) HomeCategory.clear()
                    demo.pickedChip = false
                    false
                } else {
                    val chip = HomeCategory.chips(YtMusicRepository.homeChips.value).firstOrNull()
                    if (chip != null && HomeCategory.selected == null) {
                        HomeCategory.toggle(chip)
                        demo.pickedChip = true
                    }
                    chip != null
                }
            },
            onOpenNavMoreDemo = {
                val replaceablePage = barPages
                    .mapNotNull { com.sudhanshu.musicpaglu.data.settings.NavPage.fromId(it) }
                    .firstOrNull { com.sudhanshu.musicpaglu.ui.components.replaceableNavPage(it) }
                    ?: com.sudhanshu.musicpaglu.data.settings.NavPage.HOME
                val label = pageTabs[replaceablePage.id]?.label
                val rect = label?.let { com.sudhanshu.musicpaglu.ui.components.NavSearchAnchor.positions[it] }
                com.sudhanshu.musicpaglu.ui.components.NavSearchAnchor.bounds = rect
                com.sudhanshu.musicpaglu.ui.components.NavMore.openFrom(replaceablePage)
                rect
            },
            onCloseNavMore = { com.sudhanshu.musicpaglu.ui.components.NavMore.open = false },
        )

        run {
            BackHandler(enabled = songSortMenuOpen) { songSortMenuOpen = false }
            FrostedSortMenu(
                visible = songSortMenuOpen,
                hazeState = hazeState,
                selected = songSort,
                onSelect = { option ->
                    detail?.browseId?.let { AppSettings.setDetailSongSort(it, option) }
                    songSortMenuOpen = false
                },
                // Flipping the date direction deliberately leaves the menu up:
                // closing it here would cut the arrow's rotation animation off
                // before it played, and the open menu lets the direction flip
                // read against the list reordering behind the frost.
                onFlipDateDirection = {
                    detail?.browseId?.let { browseId ->
                        val next = when (songSort) {
                            SongSort.DATE_ADDED_DESC -> SongSort.DATE_ADDED_ASC
                            SongSort.DATE_ADDED_ASC -> SongSort.DATE_ADDED_DESC
                            else -> SongSort.DATE_ADDED_DESC
                        }
                        AppSettings.setDetailSongSort(browseId, next)
                    }
                },
                onDismiss = { songSortMenuOpen = false },
            )
        }

        run {
            BackHandler(enabled = artistMenuOpen) { artistMenuOpen = false }
            val aiMarkedChannels by AppSettings.aiMarkedChannels.collectAsStateWithLifecycle()
            val artistPage = detail?.takeIf { it.type == BrowseType.ARTIST && com.sudhanshu.musicpaglu.ui.components.ArtistChrome.menuOffered(it.browseId) }
            val artist = artistPage?.takeIf { it.browseId.startsWith("UC") }
            // The radio pin plays a radio off the artist's top song, the same one
            // the page's own radio circle starts from.
            val topSong = (artist?.songs as? com.sudhanshu.musicpaglu.data.model.UiState.Success)?.data?.firstOrNull()
            val artistItem = artist?.let {
                ShelfItem(
                    title = it.title,
                    subtitle = "",
                    thumbnailUrl = it.thumbnailUrl,
                    videoId = null,
                    browseId = it.browseId,
                )
            }
            val radioItem = if (artist != null && topSong != null) {
                ShelfItem(
                    title = context.getString(R.string.artist_radio_title, artist.title),
                    subtitle = "Song • ${topSong.artist}",
                    thumbnailUrl = artist.thumbnailUrl ?: topSong.thumbnailUrl,
                    videoId = topSong.videoId,
                    browseId = null,
                )
            } else {
                null
            }
            val announcePin: (Boolean) -> Unit = { pinned ->
                showQueueNotice(
                    if (pinned) ToastGlyph.DONE else ToastGlyph.REMOVED,
                    context.getString(if (pinned) R.string.added_to_speed_dial else R.string.removed_from_speed_dial),
                )
            }
            val localOnly = com.sudhanshu.musicpaglu.ui.components.ArtistChrome
                .takeIf { artistPage != null && it.owns(artistPage.browseId) }?.localOnly
            val blockedArtists by AppSettings.blockedArtists.collectAsStateWithLifecycle()
            FrostedArtistMenu(
                visible = artistMenuOpen && artistPage != null,
                localOnly = localOnly,
                onToggleLocal = localOnly?.let {
                    {
                        artistMenuOpen = false
                        com.sudhanshu.musicpaglu.ui.components.ArtistChrome.toggleLocalOnly()
                    }
                },
                hazeState = hazeState,
                artistPinned = artist != null &&
                    (artist.browseId in artistDialPinnedIds || artist.browseId in speedDialPinnedIds),
                radioPinned = radioItem?.videoId?.let { it in speedDialPinnedIds || it in artistDialPinnedIds } == true,
                onPinArtist = artistItem?.takeIf { speedDialsOn }?.let { item ->
                    {
                        artistMenuOpen = false
                        announcePin(CustomizationSettings.toggleSpeedDial(item))
                    }
                },
                onPinRadio = radioItem?.takeIf { speedDialsOn }?.let { item ->
                    {
                        artistMenuOpen = false
                        announcePin(CustomizationSettings.toggleSpeedDial(item))
                    }
                },
                onShare = artist?.let { page ->
                    {
                        artistMenuOpen = false
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/channel/${page.browseId}")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, page.title))
                    }
                },
                artistBlocked = artist?.browseId?.let { it in blockedArtists } == true,
                onToggleBlock = artist?.let { page ->
                    {
                        artistMenuOpen = false
                        val block = page.browseId !in blockedArtists
                        AppSettings.setArtistBlocked(page.browseId, page.title, block)
                        showQueueNotice(
                            if (block) ToastGlyph.BLOCKED else ToastGlyph.DONE,
                            context.getString(if (block) R.string.artist_blocked else R.string.artist_unblocked, page.title),
                        )
                    }
                },
                markedAi = artist?.let { page -> page.browseId in aiMarkedChannels },
                onToggleAiMark = artist?.let { page ->
                    {
                        artistMenuOpen = false
                        AppSettings.setAiMarked(page.browseId, page.browseId !in aiMarkedChannels)
                    }
                },
                onDismiss = { artistMenuOpen = false },
            )
        }

        // ---- Download manager ----
        // The batch view of what the top-bar indicator is counting, opened out
        // of its pill. Dismissing it is what marks the batch seen, and marking
        // it on the way *out* rather than on the way in is deliberate: it is
        // the outcome the user is signing off on, and while the card is up
        // there may not be one yet.
        com.sudhanshu.musicpaglu.ui.components.DownloadManagerMenu(
            visible = showDownloadManager,
            hazeState = hazeState,
            onDismiss = {
                showDownloadManager = false
                DownloadSession.markSeen()
            },
        )

        // Always composed so it can animate both ways; draws nothing while shut.
        run {
            BackHandler(enabled = showAccountSelector) { showAccountSelector = false }
            AccountProfileSelector(
                visible = showAccountSelector,
                accounts = googleAccounts,
                activeAccountId = activeAccountId,
                activeProfileId = activeProfileId,
                hazeState = hazeState,
                onSelect = { selected, profile -> viewModel.selectProfile(selected.accountId, profile.profileId) },
                onAddAccount = {
                    showAccountSelector = false
                    webSession = WebSessionMode.SIGN_IN
                },
                onRemoveAccount = { selected ->
                    viewModel.removeAccount(selected.accountId)
                    showAccountSelector = false
                },
                onOpenStats = {
                    showAccountSelector = false
                    showSettings = false
                    settingsSubScreen = null
                    showAccountScrobbling = false
                    showSources = false
                    showListenTogether = false
                    showEqualizer = false
                    showStats = true
                },
                onOpenSettings = {
                    showAccountSelector = false
                    showSettings = true
                },
                onDismiss = { showAccountSelector = false },
            )
        }

        // ---- Options windows opened with GlassAlert, from Settings and Home ----
        com.sudhanshu.musicpaglu.ui.components.GlassAlertHost(hazeState)
        com.sudhanshu.musicpaglu.ui.components.DownloadSourceHost(hazeState)
        com.sudhanshu.musicpaglu.ui.components.PlaylistSyncHost(hazeState)

        if (showAppLanguage) {
            BackHandler { showAppLanguage = false }
            AppLanguageDialog(
                hazeState = hazeState,
                onDismiss = { showAppLanguage = false },
            )
        }

        if (showTranslationLanguage) {
            BackHandler { showTranslationLanguage = false }
            TranslationLanguageDialog(
                hazeState = hazeState,
                onDismiss = { showTranslationLanguage = false },
            )
        }

        if (showListenBrainzLogin) {
            var tokenInput by remember { mutableStateOf(listenBrainzToken) }
            ListenBrainzTokenAlert(
                hazeState = hazeState,
                tokenInput = tokenInput,
                onTokenInputChange = { tokenInput = it },
                onSave = {
                    val token = tokenInput.trim()
                    AppSettings.setListenBrainzToken(token)
                    // Saving a token is the user turning ListenBrainz on; without
                    // this the switch stayed off and nothing was submitted.
                    AppSettings.setListenBrainzEnabled(token.isNotBlank())
                    showListenBrainzLogin = false
                },
                onDismiss = { showListenBrainzLogin = false },
            )
        }

        if (showLastfmLogin) {
            var usernameInput by remember { mutableStateOf("") }
            var passwordInput by remember { mutableStateOf("") }
            var lastfmError by remember { mutableStateOf<String?>(null) }
            var lastfmLoading by remember { mutableStateOf(false) }
            var lastfmUsePassword by remember { mutableStateOf(false) }
            // The token last.fm handed out for browser approval, while it waits on "Allow".
            var lastfmBrowserToken by remember { mutableStateOf<String?>(null) }
            // A build made without the LASTFM_API_KEY / LASTFM_SECRET secrets
            // has no API account to sign with, so the user brings their own.
            val buildHasLastfmApi = BuildConfig.LASTFM_API_KEY.isNotBlank() && BuildConfig.LASTFM_SECRET.isNotBlank()
            var apiKeyInput by remember { mutableStateOf(if (buildHasLastfmApi) "" else AppSettings.lastfmApiKey.value) }
            var apiSecretInput by remember { mutableStateOf(if (buildHasLastfmApi) "" else AppSettings.lastfmSecret.value) }
            fun lastfmApiKey() = if (buildHasLastfmApi) AppSettings.lastfmApiKey.value else apiKeyInput.trim()
            fun lastfmApiSecret() = if (buildHasLastfmApi) AppSettings.lastfmSecret.value else apiSecretInput.trim()
            fun finishLastfmSignIn(auth: LastFM.Authentication) {
                if (!buildHasLastfmApi) {
                    AppSettings.setLastfmApiKey(lastfmApiKey())
                    AppSettings.setLastfmSecret(lastfmApiSecret())
                }
                AppSettings.setLastfmSessionKey(auth.session.key)
                AppSettings.setLastfmUsername(auth.session.name)
                AppSettings.setLastfmEnabled(true)
                // Signing in is asking to scrobble; leaving this off made a
                // fresh sign-in look connected while nothing was sent.
                AppSettings.setLastfmScrobbleEnabled(true)
                lastfmBrowserToken = null
                showLastfmLogin = false
            }
            // Trades the approved token for a session. [quiet] is the automatic
            // try on returning to the app, which says nothing if the user simply
            // hasn't tapped Allow yet.
            fun confirmLastfmBrowser(quiet: Boolean) {
                val token = lastfmBrowserToken ?: return
                if (lastfmLoading) return
                lastfmLoading = true
                if (!quiet) lastfmError = null
                scope.launch {
                    LastFM.getSession(token)
                        .onSuccess { finishLastfmSignIn(it) }
                        .onFailure { e ->
                            val code = (e as? LastFM.LastFmException)?.code
                            when (code) {
                                // Not approved yet.
                                14 -> if (!quiet) lastfmError = context.getString(R.string.lastfm_browser_not_approved)
                                // Expired or unknown token: start over.
                                4, 15 -> {
                                    lastfmBrowserToken = null
                                    lastfmError = context.getString(R.string.lastfm_browser_expired)
                                }
                                else -> if (!quiet) lastfmError = e.message ?: context.getString(R.string.login_failed)
                            }
                        }
                    lastfmLoading = false
                }
            }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                if (lastfmBrowserToken != null) confirmLastfmBrowser(quiet = true)
            }
            LastfmLoginAlert(
                showApiCredentials = !buildHasLastfmApi,
                apiKeyInput = apiKeyInput,
                onApiKeyInputChange = { apiKeyInput = it },
                apiSecretInput = apiSecretInput,
                onApiSecretInputChange = { apiSecretInput = it },
                usePassword = lastfmUsePassword,
                onToggleMode = {
                    lastfmUsePassword = !lastfmUsePassword
                    lastfmBrowserToken = null
                    lastfmError = null
                },
                browserPending = lastfmBrowserToken != null,
                onBrowserSignIn = {
                    lastfmLoading = true
                    lastfmError = null
                    scope.launch {
                        try {
                            LastFM.initialize(apiKey = lastfmApiKey(), secret = lastfmApiSecret())
                            LastFM.getToken()
                                .onSuccess { response ->
                                    lastfmBrowserToken = response.token
                                    val opened = runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(LastFM.getAuthUrl(response.token))),
                                        )
                                    }
                                    if (opened.isFailure) {
                                        lastfmBrowserToken = null
                                        lastfmError = context.getString(R.string.lastfm_browser_unavailable)
                                    }
                                }
                                .onFailure { e ->
                                    lastfmError = e.message ?: context.getString(R.string.login_failed)
                                }
                        } catch (e: Exception) {
                            lastfmError = e.message ?: context.getString(R.string.login_failed)
                        } finally {
                            lastfmLoading = false
                        }
                    }
                },
                onBrowserConfirm = { confirmLastfmBrowser(quiet = false) },
                hazeState = hazeState,
                usernameInput = usernameInput,
                onUsernameInputChange = { usernameInput = it },
                passwordInput = passwordInput,
                onPasswordInputChange = { passwordInput = it },
                error = lastfmError,
                loading = lastfmLoading,
                onSignIn = {
                    lastfmLoading = true
                    lastfmError = null
                    scope.launch {
                        try {
                            LastFM.initialize(apiKey = lastfmApiKey(), secret = lastfmApiSecret())
                            LastFM.getMobileSession(usernameInput.trim(), passwordInput)
                                .onSuccess { finishLastfmSignIn(it) }
                                .onFailure { e ->
                                    lastfmError = e.message ?: context.getString(R.string.login_failed)
                                }
                        } catch (e: Exception) {
                            lastfmError = e.message ?: context.getString(R.string.login_failed)
                        } finally {
                            lastfmLoading = false
                        }
                    }
                },
                onDismiss = { if (!lastfmLoading) showLastfmLogin = false },
            )
        }

        if (showWebDavEditor) {
            BackHandler { showWebDavEditor = false }
            ServerEditorHost(
                hazeState = hazeState,
                title = stringResource(R.string.webdav),
                description = stringResource(R.string.webdav_description),
                fields = listOf(
                    FieldConfig(
                        initial = AppSettings.webdavUrl.value,
                        placeholder = stringResource(R.string.webdav_server_url_hint),
                        keyboardType = KeyboardType.Uri,
                    ),
                    FieldConfig(
                        initial = AppSettings.webdavUsername.value,
                        placeholder = stringResource(R.string.username),
                    ),
                    FieldConfig(
                        initial = AppSettings.webdavPassword.value,
                        placeholder = stringResource(R.string.password),
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                    ),
                ),
                canSubmit = { it[0].isNotBlank() },
                testFailedRes = R.string.webdav_test_failed,
                onTest = { (url, username, password) ->
                    com.sudhanshu.musicpaglu.data.webdav.WebDavRepository.testConnection(
                        url.trim(),
                        username.trim(),
                        password,
                    )
                },
                onSave = { (url, username, password) ->
                    AppSettings.setWebDavUrl(url.trim())
                    AppSettings.setWebDavUsername(username.trim())
                    AppSettings.setWebDavPassword(password)
                    showWebDavEditor = false
                },
                onDismiss = { showWebDavEditor = false },
            )
        }

        if (showSmbEditor) {
            BackHandler { showSmbEditor = false }
            ServerEditorHost(
                hazeState = hazeState,
                title = stringResource(R.string.smb),
                description = stringResource(R.string.smb_description),
                fields = listOf(
                    FieldConfig(
                        initial = AppSettings.smbHost.value,
                        placeholder = stringResource(R.string.smb_server_hint),
                        keyboardType = KeyboardType.Uri,
                    ),
                    FieldConfig(
                        initial = AppSettings.smbShare.value,
                        placeholder = stringResource(R.string.smb_share_hint),
                    ),
                    FieldConfig(
                        initial = AppSettings.smbBasePath.value,
                        placeholder = stringResource(R.string.smb_folder_hint),
                    ),
                    FieldConfig(
                        initial = AppSettings.smbUsername.value,
                        placeholder = stringResource(R.string.username),
                    ),
                    FieldConfig(
                        initial = AppSettings.smbPassword.value,
                        placeholder = stringResource(R.string.password),
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                    ),
                ),
                canSubmit = { it[0].isNotBlank() && it[1].isNotBlank() },
                testFailedRes = R.string.smb_test_failed,
                onTest = { (host, share, folder, username, password) ->
                    com.sudhanshu.musicpaglu.data.smb.SmbRepository.testConnection(
                        host.trim(),
                        share.trim(),
                        folder.trim(),
                        username.trim(),
                        password,
                    )
                },
                onSave = { (host, share, folder, username, password) ->
                    AppSettings.setSmbHost(host.trim())
                    AppSettings.setSmbShare(share.trim())
                    AppSettings.setSmbBasePath(folder.trim())
                    AppSettings.setSmbUsername(username.trim())
                    AppSettings.setSmbPassword(password)
                    showSmbEditor = false
                },
                onDismiss = { showSmbEditor = false },
            )
        }

        // A clash mid-upload, answered here so the scrim covers the tab bar
        // and mini player like every other alert. Backing out is a skip —
        // leaving the batch suspended on a dismissed dialog would hang the
        // upload with no way to reach the question again.
        val uploadConflict by com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.conflict.collectAsStateWithLifecycle()
        uploadConflict?.let { req ->
            var applyToAll by remember(req) { mutableStateOf(false) }
            val answer: (com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Choice) -> Unit = { choice ->
                req.answer.complete(
                    com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Resolution(choice, applyToAll),
                )
            }
            BackHandler { answer(com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Choice.SKIP) }
            WebDavConflictAlert(
                hazeState = hazeState,
                fileName = req.fileName,
                showApplyToAll = req.remaining > 0,
                applyToAll = applyToAll,
                onApplyToAllChange = { applyToAll = it },
                onOverwrite = { answer(com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Choice.OVERWRITE) },
                onKeepBoth = { answer(com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Choice.KEEP_BOTH) },
                onSkip = { answer(com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Choice.SKIP) },
                onDismiss = { answer(com.sudhanshu.musicpaglu.data.webdav.WebDavUploads.Choice.SKIP) },
            )
        }

        // ---- Discord sign-in (full screen WebView) ----
        if (showDiscordLogin) {
            BackHandler { showDiscordLogin = false }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showDiscordLogin = false }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Text(
                            "Sign in to Discord",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    DiscordLoginScreen(
                        onTokenCaptured = { token ->
                            AppSettings.setDiscordToken(token)
                            showDiscordLogin = false
                        },
                    )
                }
            }
        }

        // ---- Spotify sign-in (full screen WebView) ----
        // Out here with Discord's rather than on the Spotify page itself: see
        // SpotifyLoginScreen for what the blurred content tree does to a WebView.
        if (showSpotifyLogin) {
            BackHandler { showSpotifyLogin = false }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showSpotifyLogin = false }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Text(
                            stringResource(R.string.spotify_sign_in),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    SpotifyLoginScreen(
                        modifier = Modifier.navigationBarsPadding(),
                        onConnected = { token ->
                            AppSettings.setSpotifySpdcToken(token)
                            showSpotifyLogin = false
                        },
                    )
                }
            }
        }

        // ---- Monochrome social sign-in (full screen WebView) ----
        com.sudhanshu.musicpaglu.auth.MonochromeSocialHost()

        if (showSpotifyCanvasAuth) {
            BackHandler { showSpotifyCanvasAuth = false }
            SpotifyCanvasAuthScreen(
                onNavigateUp = { showSpotifyCanvasAuth = false }
            )
        }

        discordDialog?.let { which ->
            DiscordDialogHost(
                which = which,
                hazeState = hazeState,
                onDismiss = { discordDialog = null },
            )
        }

        // At the root with the source editor, and for the same two reasons: it
        // is a haze card that has to sample the backdrop it is *not* inside,
        // and a full-window scrim that has to be full-window.
        if (editingPartyServer) {
            PartyServerEditor(
                hazeState = hazeState,
                onDismiss = { editingPartyServer = false },
            )
        }

        if (editingSignatureApi) {
            SignatureApiEditor(
                hazeState = hazeState,
                onDismiss = { editingSignatureApi = false },
            )
        }

        editingSource?.let { config ->
            SourceEditorAlert(
                hazeState = hazeState,
                config = config,
                onDismiss = { editingSource = null },
                onSaved = { editingSource = null },
                onDelete = {
                    SourceRegistry.remove(config.id)
                    editingSource = null
                },
                scope = scope,
            )
        }

        if (confirmJioSaavn) {
            ConfirmationAlert(
                hazeState = hazeState,
                title = stringResource(R.string.enable_jiosaavn),
                description = stringResource(R.string.jiosaavn_mismatch_warning),
                confirmLabel = stringResource(R.string.enable_anyway),
                onConfirm = {
                    SourceRegistry.configs.value
                        .firstOrNull { it.kind == SourceKind.JIOSAAVN }
                        ?.let { SourceRegistry.setEnabled(it.id, true) }
                    confirmJioSaavn = false
                },
                onDismiss = { confirmJioSaavn = false },
            )
        }

    }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.NonInlineBoxBlock(
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    content()
}

private fun tween(durationMillis: Int) =
    androidx.compose.animation.core.tween<Float>(durationMillis)

@Composable
private fun LibrarySort.localizedLabel(): String = when (this) {
    LibrarySort.DEFAULT -> stringResource(R.string.sort_default)
    LibrarySort.TITLE_ASC -> stringResource(R.string.sort_title_ascending)
    LibrarySort.TITLE_DESC -> stringResource(R.string.sort_title_descending)
}

/**
 * The track-list sort menu, styled after the account switcher: a full-screen
 * scrim to catch the dismissal tap, and the options on a frosted panel that
 * blurs the page behind it. Composed here in the main hierarchy rather than
 * as a popup window — which is exactly what lets the haze see the content it
 * is blurring.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun FrostedSortMenu(
    visible: Boolean,
    hazeState: HazeState,
    selected: SongSort,
    onSelect: (SongSort) -> Unit,
    onFlipDateDirection: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shape = MaterialTheme.shapes.extraLarge
    // The bar's pill of buttons turns into it; see [PopupLayer].
    PopupLayer(
        visible = visible,
        onDismiss = onDismiss,
        shape = shape,
        contentColor = popupContentColor(),
        surface = { Modifier.popupSurface(shape, hazeState) },
    ) {
        run {
            Column(Modifier.padding(vertical = 8.dp)) {
                // Date added is one row, Spotify-style: the arrow on it shows
                // the direction — up for newest first, down for oldest — and
                // tapping flips it, the rotation animating the flip. Up is
                // also where a fresh activation lands, newest first being the
                // point of the feature.
                val dateActive = selected == SongSort.DATE_ADDED_ASC ||
                    selected == SongSort.DATE_ADDED_DESC
                val arrowRotation by animateFloatAsState(
                    targetValue = if (selected == SongSort.DATE_ADDED_ASC) 180f else 0f,
                    animationSpec = tween(durationMillis = 200),
                    label = "dateAddedArrow",
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .groupedRow()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { onFlipDateDirection() }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.sort_date_added_toggle),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (dateActive) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.rotate(arrowRotation),
                        )
                    }
                }
                SongSort.entries
                    .filter { it != SongSort.DATE_ADDED_ASC && it != SongSort.DATE_ADDED_DESC }
                    .forEach { option ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .groupedRow()
                                .heightIn(min = 44.dp)
                                .clickable(role = Role.Button) { onSelect(option) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                option.localizedLabel(),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            if (option == selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
            }
        }
    }
}

/**
 * The artist page's "..." menu, on the same frosted panel as [FrostedSortMenu]
 * and growing out of the same corner. A null action leaves its row off.
 */
@Composable
private fun FrostedArtistMenu(
    visible: Boolean,
    hazeState: HazeState,
    artistPinned: Boolean,
    radioPinned: Boolean,
    onPinArtist: (() -> Unit)?,
    onPinRadio: (() -> Unit)?,
    onShare: (() -> Unit)?,
    onDismiss: () -> Unit,
    /** Whether the page shows only what is on this device; null leaves the row off. */
    localOnly: Boolean? = null,
    onToggleLocal: (() -> Unit)? = null,
    /** Whether the artist is kept out of suggestions and AutoPlay; [onToggleBlock] null leaves the row off. */
    artistBlocked: Boolean = false,
    onToggleBlock: (() -> Unit)? = null,
    /** Whether the listener marked this artist as AI by hand; null leaves the row off. */
    markedAi: Boolean? = null,
    onToggleAiMark: (() -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.extraLarge
    PopupLayer(
        visible = visible,
        onDismiss = onDismiss,
        shape = shape,
        contentColor = popupContentColor(),
        surface = { Modifier.popupSurface(shape, hazeState) },
    ) {
        run {
            Column(Modifier.padding(vertical = 8.dp)) {
                onPinArtist?.let {
                    ArtistMenuRow(
                        Icons.Rounded.PushPin,
                        stringResource(if (artistPinned) R.string.unpin_artist_from_speed_dial else R.string.pin_artist_to_speed_dial),
                        it,
                    )
                }
                onPinRadio?.let {
                    ArtistMenuRow(
                        Icons.Rounded.Radio,
                        stringResource(if (radioPinned) R.string.unpin_artist_radio_from_speed_dial else R.string.pin_artist_radio_to_speed_dial),
                        it,
                    )
                }
                onShare?.let { ArtistMenuRow(Icons.Rounded.IosShare, stringResource(R.string.share), it) }
                if (localOnly != null && onToggleLocal != null) {
                    ArtistMenuRow(
                        Icons.Rounded.PhoneAndroid,
                        stringResource(if (localOnly) R.string.artist_show_all_files else R.string.artist_local_files_only),
                        onToggleLocal,
                    )
                }
                onToggleBlock?.let {
                    ArtistMenuRow(
                        Icons.Rounded.Block,
                        stringResource(if (artistBlocked) R.string.unblock_artist else R.string.block_artist),
                        it,
                    )
                }
                if (markedAi != null && onToggleAiMark != null) {
                    ArtistMenuRow(
                        Icons.Rounded.SmartToy,
                        stringResource(if (markedAi) R.string.unmark_artist_as_ai else R.string.mark_artist_as_ai),
                        onToggleAiMark,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistMenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .groupedRow()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SongSort.localizedLabel(): String = when (this) {
    SongSort.DEFAULT -> stringResource(R.string.sort_default)
    SongSort.TITLE_ASC -> stringResource(R.string.sort_title_ascending)
    SongSort.TITLE_DESC -> stringResource(R.string.sort_title_descending)
    SongSort.DATE_ADDED_ASC -> stringResource(R.string.sort_date_added_oldest)
    SongSort.DATE_ADDED_DESC -> stringResource(R.string.sort_date_added)
}

/**
 * Whether this page id is one of the two device folders — `local:downloads` and
 * `local:all`, the tabbed Songs / Artists / Albums view.
 *
 * Asked rather than `startsWith("local:")` because that prefix now covers two
 * unlike pages: a folder, and one downloaded playlist, which is a plain track
 * listing under its own cover and wants the same chrome every other release page
 * gets. See [Downloads.PLAYLIST_PREFIX] for why they share a namespace at all.
 */
private fun String?.isDeviceFolder(): Boolean =
    this != null && startsWith("local:") && !startsWith(Downloads.PLAYLIST_PREFIX) &&
        !startsWith(LIBRARY_GROUP_PREFIX) && !startsWith(OfflinePlaylists.PREFIX) &&
        !startsWith(com.sudhanshu.musicpaglu.data.plex.PlexConfig.PLAYLIST_PREFIX) &&
        !startsWith(com.sudhanshu.musicpaglu.data.jellyfin.JellyfinConfig.PLAYLIST_PREFIX)

/**
 * Whether the cards on the page called [key] open their pages out of their
 * artwork, as the dial's tiles do: Home's, Explore's and a mood's, and the
 * Library's (the tab, what its menu opens, and a library's Songs / Artists /
 * Albums page, which is a device folder's).
 */
private fun launchesCards(key: String): Boolean =
    key == HOME_PAGE_KEY || key == PODCASTS_PAGE_KEY || key == "$TAB_KEY$TAB_EXPLORE" || key.startsWith(MOOD_PAGE_KEY) ||
        key == "$TAB_KEY$TAB_LIBRARY" || key == "$TAB_KEY$TAB_PLAYLISTS" ||
        key == "library_show_all" || key == "spotify" ||
        key.isDeviceFolder()

/**
 * Whether [videoId] is the track playing, and is known to be playing YouTube's
 * own copy — which decides whether the player menu leads with "Revert to
 * original" or with "Upgrade quality".
 *
 * See [QualityUpgrade.isKnownToBePlayingYouTubesOwn] for why "known" is doing
 * real work here: an unresolved track playing off the disk cache answers false,
 * and keeps the revert on offer.
 */
private fun playingYouTubesOwn(videoId: String, controller: MediaController?): Boolean {
    val item = controller?.currentMediaItem?.takeIf { it.mediaId == videoId } ?: return false
    return QualityUpgrade.isKnownToBePlayingYouTubesOwn(
        videoId,
        item.localConfiguration?.uri?.let(QualityUpgrade::cacheTag),
    )
}

/** `M:SS`/`H:MM:SS`, the same shape [String?.durationMillis] parses back. */
private fun formatDurationText(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(Locale.ROOT, minutes, seconds)
}

/**
 * How far short of the end a seek is allowed to land.
 *
 * Seeking to the final millisecond is indistinguishable from the track running
 * out, so it starts the next song — which is not what anyone dragging to the end
 * of the bar, or tapping the last line of a lyric, is asking for. A second back
 * from the end plays the outro instead.
 */
private const val SEEK_END_GUARD_MS = 1_000L

/** A video this close to its start was only just picked — see switchToMusicOnly. */
private const val FRESH_TRACK_WINDOW_MS = 3_000L

/** How long a from-the-top swap gets to land before the video is played as it is. */
private const val FROM_START_SWAP_GRACE_MS = 2_000L

/** How long a just-picked track gets for its play state to reach the controller. */
private const val PLAY_INTENT_WAIT_MS = 600L

/**
 * How far a detail page scrolls before its title moves up into the bar.
 *
 * Roughly the height of the sleeve and the credit stacked above the Play pair,
 * so the two titles hand over as the header one leaves rather than sitting on
 * screen together. The bar cross-fades over 220ms, which absorbs the difference
 * between that estimate and a particular page's real header.
 */
private val DETAIL_TITLE_DROP = 320.dp

/**
 * How fast, a second, a mini-player pull has to be moving when the finger
 * lifts to decide open or closed on its own, wherever it got to — see
 * [MiniPlayerPull]. A flick is a whole gesture; only a slow pull is judged by
 * the distance it covered.
 */
private val PLAYER_PULL_FLING_VELOCITY = 400.dp

/** M3's own scrim strength, which the player's dim stands in for. */
private const val PLAYER_SCRIM_ALPHA = 0.32f

/**
 * The player sheet's shape: square, as [RectangleShape] was, but reaching a
 * whole sheet's height above the sheet's top edge.
 *
 * The sheet's Surface clips its content to this shape, and on the way down to
 * the mini player the artwork travels ahead of the sheet carrying it — up
 * above the sheet's top edge, where a plain rectangle cut it off mid-air,
 * leaving only its lower part to arrive in the bar. Nothing else is drawn
 * outside the sheet (its background is transparent and it casts no shadow),
 * so at rest this is the rectangle it replaces.
 */
private object PlayerSheetShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, -size.height, size.width, size.height))
}

private const val TAB_HOME = 0

/** Home's pages, top to bottom, for the title beside the logo. */
private enum class HomePage { DIAL, ARTISTS, EXPLORE }

/** The longest the launch screen waits for Home before giving way anyway. */
private const val SPLASH_MAX_MS = 5_000L

/** How long the splash waits for the dial's artwork before lifting anyway. */
private const val DIAL_ART_WAIT_MS = 800L

private const val TAB_EXPLORE = 1
private const val TAB_LIBRARY = 2
private const val TAB_SEARCH = 3
private const val TAB_PLAYLISTS = 4
private const val TAB_PODCASTS = 5

/**
 * What a tab's key is prefixed with in the content switcher above.
 *
 * The index is read back off it there rather than off `selectedTab`, so the
 * prefix has to be the one thing both the writing and the reading agree on.
 */
private const val TAB_KEY = "tab:"
/** How long after asking for a display mode the log reads back what the display did. */
private const val PERFORMANCE_LOG_SETTLE_MS = 1_500L

/** How long, at most, the refresh rate check waits for the window to be the one in front. */
private const val PERFORMANCE_FOCUS_WAITS = 20
private const val PERFORMANCE_FOCUS_WAIT_MS = 500L

/** How often a pinned mix's cover is asked for at launch before giving up, and the first wait between. */
private const val PIN_ART_TRIES = 3
private const val PIN_ART_RETRY_MS = 4_000L

private const val HOME_PAGE_KEY = "$TAB_KEY$TAB_HOME"
private const val PODCASTS_PAGE_KEY = "$TAB_KEY$TAB_PODCASTS"

/** How far Home sinks back while a dial tile's page opens over it. */
private const val DIAL_HOME_SINK = 0.94f

/** What the History page lists — see `historyMode`. */
private enum class HistoryMode { YOUTUBE, DIAL_SONGS, DIAL_ARTISTS }

/** Home's feed as drawn, and what the rest of the app needs from building it. */
private class HomeFeed(
    val state: UiState<List<HomeShelf>>,
    /** Whether last launch's dial is still standing in for this one's. */
    val holdSavedDial: Boolean,
    val artistDialPinnedIds: Set<String>,
    /** Whether Home has its dials at all — see [CustomizationSettings.speedDials]. */
    val speedDials: Boolean,
    /** The speed dial's tiles tagged as new releases. */
    val newReleaseIds: Set<String>,
    /** Whether the speed dial has the Mixes Dial to its left. */
    val mixesDialOn: Boolean,
    /** The Mixes Dial's tiles: null until the first deal is in. */
    val mixes: List<ShelfItem>?,
    /** The Mixes Dial's tiles that show their name: the community's playlists. */
    val mixesNamed: Set<String>,
    /**
     * Whether a category chip filters Home ([HomeCategory]): [state] is then
     * that chip's feed, its dial without pins, die or history tile.
     */
    val filtered: Boolean = false,
    /**
     * The picks past the speed dial's 36, in order: what a tablet's dial,
     * sized to fill the screen, finishes its last column with.
     */
    val speedDialSpares: List<ShelfItem> = emptyList(),
)

/**
 * Builds Home's feed: the speed dial built in, then the sections in the order
 * Settings gives them, with the artists' dial after the speed dial when it is
 * on. Its own function so the app's main composable stays within the JVM's
 * method size limit.
 */
@Composable
private fun rememberHomeFeed(
    viewModel: MainViewModel,
    speedDialPins: List<ShelfItem>,
    hiddenFromDial: Set<String>,
): HomeFeed {
    val homeState by viewModel.home.collectAsStateWithLifecycle()
    // The dial Home showed last time, held until this launch's feed and
    // Recently played are both in, so the tiles change once at most rather
    // than shuffling with every response that lands.
    val lastSpeedDial by CustomizationSettings.lastSpeedDial.collectAsStateWithLifecycle()
    val homeFresh by viewModel.homeFresh.collectAsStateWithLifecycle()
    // With the dials off Home is only the sections, so there's no dial to hold.
    val speedDialsOn by CustomizationSettings.speedDials.collectAsStateWithLifecycle()
    // YT Music is dealt once a round (app load, pull to refresh) and kept, so
    // a song starting doesn't move the tiles.
    val chosenDialSource by CustomizationSettings.speedDialSource.collectAsStateWithLifecycle()
    // Spotify's picks need a Spotify account; without one the choice is YT Music.
    val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val dialSource = chosenDialSource.effective(spotifyToken.isNotBlank())
    val dialRound by viewModel.dialRound.collectAsStateWithLifecycle()
    val lastDialNewReleases by CustomizationSettings.lastDialNewReleases.collectAsStateWithLifecycle()
    val dealReady = homeFresh && homeState is UiState.Success
    val dealtPicks = rememberDealtDialPicks(dialRound, dialSource, dealReady) {
        (homeState as? UiState.Success)?.data.orEmpty()
    }
    val dealt = dialSource == SpeedDialSource.HISTORY || dealtPicks != null
    // The Mixes Dial, to the left of the speed dial: its last deal is kept
    // across starts, and dealt again when it is old or Home is pulled.
    val mixesDialSetting by CustomizationSettings.mixesDial.collectAsStateWithLifecycle()
    val mixesDialOn = speedDialsOn && mixesDialSetting
    val mixesPulledAtMs by viewModel.mixesPulledAtMs.collectAsStateWithLifecycle()
    val mixes = rememberMixesDial(mixesDialOn, dialRound, dealReady, mixesPulledAtMs, spotifyToken.isNotBlank(), hiddenFromDial) {
        (homeState as? UiState.Success)?.data.orEmpty()
    }
    val mixesNamed by MixesDial.named.collectAsStateWithLifecycle()
    val holdSavedDial = speedDialsOn && (!homeFresh || !dealt) && lastSpeedDial.isNotEmpty()
    // A track from the library has started: YouTube's history won't move for
    // it, so the dial is built again here instead.
    val devicePlays by DevicePlays.version.collectAsStateWithLifecycle()
    // Once per launch, when this launch's feed is in: pinned tiles take the
    // art the feed has for them now, and a pinned mix the feed doesn't carry
    // is asked for directly, so a mix YouTube has rebuilt shows its new cover
    // rather than the one it was pinned with.
    LaunchedEffect(homeFresh) {
        if (!homeFresh || CustomizationSettings.pinArtRefreshed) return@LaunchedEffect
        val feed = (homeState as? UiState.Success)?.data?.flatMap { it.items }.orEmpty()
        CustomizationSettings.refreshPinArt(feed)
        // Only for a mix the feed left out: its page draws a different cover
        // with every request, so the feed's, when it has one, stands.
        val inFeed = feed.mapNotNullTo(HashSet()) { it.speedDialId }
        var missing = CustomizationSettings.pinnedDynamicMixes().filterNot { it in inFeed }
        // Asked again when a lookup fails, and only marked done once none
        // has: a launch is when every request competes, and a mix whose one
        // lookup missed kept a cover that may no longer exist until the next
        // fresh start. Marked at the end, so an effect cancelled part-way
        // starts over rather than counting as done.
        var tries = 0
        while (missing.isNotEmpty() && tries < PIN_ART_TRIES) {
            if (tries > 0) delay(PIN_ART_RETRY_MS * tries)
            tries += 1
            val art = HashMap<String, String>()
            missing.forEach { id ->
                val page = if (id.startsWith("VL")) id else "VL$id"
                YtMusicRepository.browseSongs(page).getOrNull()?.header?.thumbnailUrl?.let { art[id] = it }
            }
            CustomizationSettings.refreshPinArt(art)
            missing = missing.filterNot { it in art }
        }
        CustomizationSettings.pinArtRefreshed = true
    }
    // The feed as Home draws it: the speed dial, then YouTube Music's shelves
    // in the order it gives them.
    val baseHomeState = remember(
        homeState, speedDialPins, holdSavedDial, lastSpeedDial, hiddenFromDial, devicePlays, speedDialsOn, dealtPicks,
    ) {
        val savedDial = if (holdSavedDial) {
            CustomizationSettings.buildSpeedDial(
                speedDialPins,
                listOf(HomeShelf(CustomizationSettings.SPEED_DIAL_TITLE, lastSpeedDial)),
            )
        } else {
            null
        }
        when (val state = homeState) {
            // Nothing from the network yet, but the dial can already be shown.
            is UiState.Loading -> if (savedDial != null) {
                UiState.Success(listOf(HomeShelf(CustomizationSettings.SPEED_DIAL_TITLE, savedDial)))
            } else {
                state
            }
            is UiState.Success -> {
                val dial = if (speedDialsOn) {
                    savedDial ?: dealtPicks?.let { CustomizationSettings.assembleDial(speedDialPins, it.items) }
                        ?: CustomizationSettings.buildSpeedDial(speedDialPins, state.data)
                } else {
                    emptyList()
                }
                val feed = state.data.filterNot {
                    it.title.equals(CustomizationSettings.SPEED_DIAL_TITLE, ignoreCase = true)
                }
                val shelves = if (dial.isEmpty()) {
                    feed
                } else {
                    listOf(HomeShelf(CustomizationSettings.SPEED_DIAL_TITLE, dial)) + feed
                }
                UiState.Success(shelves)
            }
            else -> state
        }
    }
    // The artists' dial: a page of its own under the speed dial, of the
    // artists pinned there, then the ones played most (from the app's own
    // listening stats), then the library's and the feed's. Only while it is
    // on in Settings › Layout.
    val artistDialOn by CustomizationSettings.artistDial.collectAsStateWithLifecycle()
    val artistDialPins by CustomizationSettings.artistDialPins.collectAsStateWithLifecycle()
    val artistDialPinnedIds = remember(artistDialPins) { artistDialPins.mapNotNullTo(HashSet()) { it.speedDialId } }
    var topArtists by remember { mutableStateOf<List<ShelfItem>>(emptyList()) }
    LaunchedEffect(artistDialOn, homeFresh) {
        if (!artistDialOn) return@LaunchedEffect
        topArtists = runCatching {
            com.sudhanshu.musicpaglu.data.stats.ListeningStats.summary(com.sudhanshu.musicpaglu.data.stats.ReplayPeriod.ALL_TIME)
                .artists
                .mapNotNull { entry ->
                    val id = entry.browseId ?: return@mapNotNull null
                    ShelfItem(
                        title = entry.title,
                        subtitle = "",
                        thumbnailUrl = entry.artworkUrl,
                        videoId = null,
                        browseId = id,
                    )
                }
        }.getOrDefault(emptyList())
    }
    // The account's library artists and the feed's fill the tiles the pins
    // and the most played leave, so the dial shows before anything is played.
    val libraryState by viewModel.library.collectAsStateWithLifecycle()
    val arrangedHomeState = remember(
        baseHomeState, artistDialOn, artistDialPins, topArtists, hiddenFromDial, libraryState,
    ) {
        val base = baseHomeState
        val artists = if (artistDialOn) {
            com.sudhanshu.musicpaglu.data.settings.ArtistDialFill.tiles(
                pins = artistDialPins,
                mostPlayed = topArtists,
                library = (libraryState as? UiState.Success)?.data?.shelves.orEmpty(),
                feed = (base as? UiState.Success)?.data.orEmpty(),
                hidden = hiddenFromDial,
                size = CustomizationSettings.SPEED_DIAL_SIZE,
            )
        } else {
            emptyList()
        }
        if (!artistDialOn || artists.isEmpty() || base !is UiState.Success ||
            base.data.firstOrNull()?.title != CustomizationSettings.SPEED_DIAL_TITLE
        ) {
            base
        } else {
            // Straight after the speed dial, as Home's second page.
            UiState.Success(
                listOf(base.data.first(), HomeShelf(ARTIST_DIAL_SHELF_TITLE, artists)) + base.data.drop(1),
            )
        }
    }
    // The artists' dial's stars, fetched ahead of a hold on one of its tiles,
    // so the menu opens with "Favorite artist" already in it.
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    LaunchedEffect(arrangedHomeState, signedIn) {
        if (!signedIn) return@LaunchedEffect
        val artists = (arrangedHomeState as? UiState.Success)?.data
            ?.firstOrNull { it.title == ARTIST_DIAL_SHELF_TITLE }?.items
            ?.mapNotNull { it.browseId }
            ?: return@LaunchedEffect
        viewModel.prefetchArtistCards(artists)
    }
    // The new-release tags: this round's, or the saved dial's while it stands in.
    val newReleaseIds = if (holdSavedDial) lastDialNewReleases else dealtPicks?.newReleaseIds.orEmpty()
    // Saved once the fresh dial is what's showing, for the next launch.
    LaunchedEffect(arrangedHomeState, homeFresh, holdSavedDial) {
        if (!homeFresh || holdSavedDial) return@LaunchedEffect
        val dial = (arrangedHomeState as? UiState.Success)?.data
            ?.firstOrNull { it.title == CustomizationSettings.SPEED_DIAL_TITLE }?.items
            ?: return@LaunchedEffect
        CustomizationSettings.setLastSpeedDial(dial, newReleaseIds)
    }
    // A category chip selected: Home is that chip's feed, with none of the
    // dials' own tiles (pins, the Mixes Dial, the artists' dial, new-release tags).
    val account by viewModel.account.collectAsStateWithLifecycle()
    val category = rememberCategoryHome(account, speedDialsOn, hiddenFromDial)
    if (category != null) {
        return HomeFeed(
            category, false, emptySet(), speedDialsOn, emptySet(), false, null, emptySet(), filtered = true,
        )
    }
    // The picks after the dial's own, the way the dial took its: this round's
    // deal, or the feed's history picks. None while last launch's dial stands in.
    val speedDialSpares = remember(homeState, speedDialPins, hiddenFromDial, dealtPicks, speedDialsOn, holdSavedDial) {
        val state = homeState as? UiState.Success
        if (!speedDialsOn || holdSavedDial || state == null) {
            emptyList()
        } else {
            com.sudhanshu.musicpaglu.data.settings.DialSettings.dialSpares(
                speedDialPins,
                dealtPicks?.items ?: CustomizationSettings.historyPicks(state.data),
            )
        }
    }
    return HomeFeed(
        arrangedHomeState, holdSavedDial, artistDialPinnedIds, speedDialsOn, newReleaseIds, mixesDialOn, mixes, mixesNamed,
        speedDialSpares = speedDialSpares,
    )
}

/**
 * Back out of Settings (or one of its category pages) with the swipe shown on
 * [progress] — the same value a release page's back swipe drives, so Settings
 * blurs and fades under the finger exactly as those pages do. Let go short and
 * it eases back into focus; carried through, [onBack] closes it and the blur
 * eases off as the page underneath comes in.
 */
@Composable
private fun SettingsPredictiveBack(
    enabled: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    onBack: () -> Unit,
) {
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { event -> progress.snapTo(event.progress) }
            currentOnBack()
            // Not cancelled by what the back itself changes: the handler is disabled by it.
            kotlinx.coroutines.withContext(NonCancellable) { progress.animateTo(0f, tween(220)) }
        } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
            kotlinx.coroutines.withContext(NonCancellable) {
                progress.animateTo(0f, tween(180))
            }
            throw cancelled
        }
    }
}

/**
 * Home without the parts hidden in Settings › Layout: Recents, and YouTube
 * Music's own shelves. The dials stay; they have switches of their own.
 */
private fun UiState<List<HomeShelf>>.withoutHiddenSections(
    hidden: Set<com.sudhanshu.musicpaglu.data.settings.HomeSection>,
): UiState<List<HomeShelf>> {
    if (this !is UiState.Success || hidden.isEmpty()) return this
    val dials = setOf(CustomizationSettings.SPEED_DIAL_TITLE, ARTIST_DIAL_SHELF_TITLE)
    val recents = com.sudhanshu.musicpaglu.data.settings.HomeSection.RECENTS in hidden
    val feed = com.sudhanshu.musicpaglu.data.settings.HomeSection.FEED in hidden
    return UiState.Success(
        data.filter { shelf ->
            val isRecents = shelf.title.equals(HOME_RECENTS_TITLE, ignoreCase = true)
            when {
                shelf.title in dials -> true
                isRecents -> !recents
                else -> !feed
            }
        },
    )
}

/** The title Home's Recents shelf is built under. */
private const val HOME_RECENTS_TITLE = "Recents"
