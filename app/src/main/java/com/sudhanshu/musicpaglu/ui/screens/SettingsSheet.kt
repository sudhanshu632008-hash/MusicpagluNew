package com.sudhanshu.musicpaglu.ui.screens

import com.sudhanshu.musicpaglu.ui.components.SettingsElasticCapsule

import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Build
import androidx.annotation.StringRes
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.audiofx.AudioEffect
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import com.sudhanshu.musicpaglu.ui.components.ToastGlyph
import com.sudhanshu.musicpaglu.data.settings.AppStyle
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Crop
import com.sudhanshu.musicpaglu.sharedui.resources.ic_player_next
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import com.sudhanshu.musicpaglu.data.lyrics.translationLanguageName
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.sudhanshu.musicpaglu.ui.components.SlideDownBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.sudhanshu.musicpaglu.ui.components.IosSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.sudhanshu.musicpaglu.AppIcon
import com.sudhanshu.musicpaglu.AppIconColor
import com.sudhanshu.musicpaglu.ui.components.GlassTint
import com.sudhanshu.musicpaglu.ui.components.isGlassSupported
import com.sudhanshu.musicpaglu.ui.components.languageDisplayNameRes
import com.sudhanshu.musicpaglu.ui.components.MessageState
import com.sudhanshu.musicpaglu.ui.components.thumbnailBorder
import com.sudhanshu.musicpaglu.ui.icons.BitChordIcons
import com.sudhanshu.musicpaglu.ui.performance.resolvePerformanceRefreshRate
import com.sudhanshu.musicpaglu.ui.performance.supportedPerformanceRefreshRates
import com.sudhanshu.musicpaglu.data.model.Account
import com.sudhanshu.musicpaglu.data.AccountPlan
import com.sudhanshu.musicpaglu.ui.components.PlanBadge
import com.sudhanshu.musicpaglu.data.LocalMatchScan
import com.sudhanshu.musicpaglu.data.LocalMediaRepository
import com.sudhanshu.musicpaglu.data.NerdStats
import com.sudhanshu.musicpaglu.data.scrobbling.LastFM
import com.sudhanshu.musicpaglu.data.listentogether.ListenTogether
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.PlayerLayout
import com.sudhanshu.musicpaglu.data.settings.PlayerTheme
import com.sudhanshu.musicpaglu.data.settings.AppFont
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.data.settings.SpeedDialSource
import com.sudhanshu.musicpaglu.ui.components.frostedSurfaceColor
import com.sudhanshu.musicpaglu.data.settings.MiniPlayerShape
import com.sudhanshu.musicpaglu.data.settings.OutputPcmMode
import com.sudhanshu.musicpaglu.data.settings.BitPerfectMode
import com.sudhanshu.musicpaglu.playback.AudioOutputStatus
import com.sudhanshu.musicpaglu.playback.audio.bitperfect.BitPerfectOutput
import com.sudhanshu.musicpaglu.data.settings.AutomixPerformanceMode
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.ui.components.lightweightLiquidGlass
import com.sudhanshu.musicpaglu.ui.components.SquareLogo
import com.sudhanshu.musicpaglu.ui.theme.AccentRed
import com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint
import com.sudhanshu.musicpaglu.ui.theme.Tiny5Lcd
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.sudhanshu.musicpaglu.data.sources.DeviceCodecs
import com.sudhanshu.musicpaglu.data.settings.AudioQuality
import com.sudhanshu.musicpaglu.data.settings.DownloadQuality
import com.sudhanshu.musicpaglu.data.settings.ThemeMode
import com.sudhanshu.musicpaglu.data.settings.VideoQuality
import com.sudhanshu.musicpaglu.ui.player.MusicVideoEngine
import com.sudhanshu.musicpaglu.data.stats.Backup
import com.sudhanshu.musicpaglu.playback.AudioCache
import com.sudhanshu.musicpaglu.ui.player.fullBleedArtworkAvailable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.Locale
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Grouped settings, in the shape phones have taught people to expect: inset
 * cards of rows, a leading glyph per row, the current value on the right, and a
 * plain-language footer under any group whose effect isn't obvious from its
 * title. Anything with more than two choices opens a sheet rather than pushing
 * a row of chips into the layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** The window's width, for the gates that depend on it. */
    windowWidth: Dp,
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAccountScrobbling: () -> Unit,
    onEqualizer: () -> Unit,
    /** Dial Wrapped, the story of your listening (it replaced Replay). */
    onOpenWrapped: () -> Unit,
    onLyricsSources: () -> Unit,
    onTranslationLanguage: () -> Unit,
    onSources: () -> Unit,
    onListenTogether: () -> Unit,
    onSpotifyCanvasAuth: () -> Unit,
    onEditSignatureApi: () -> Unit,
    onAppLanguage: () -> Unit,
    contentPadding: PaddingValues,
    /** Opens Liquid Glass's options, in a glass drawer over the page so they show as they change. */
    onLiquidGlassOptions: () -> Unit = {},
    /** Opens the page where Allo's weight, roundness and optical size are set. */
    onCustomizeFont: () -> Unit = {},
    modifier: Modifier = Modifier,
    /** Opens the update dialog, once a check has found one. */
    onShowUpdate: () -> Unit = {},
    /** Opens the page listing the All library's detected duplicates. */
    onLibraryDuplicates: () -> Unit = {},
    /**
     * What the rows are filtered by. Held by the caller, because the field
     * that types it lives in the top bar — see [searchDock].
     */
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    /**
     * Settings' one search field is drawn by the top bar, over this page. The
     * main page keeps an empty space for it under the title and tells [searchDock]
     * where that is and how far it has scrolled, so the field rises with the
     * page and docks beside the back button. Null: no space, no field.
     */
    searchDock: SettingsSearchDockState? = null,
    /**
     * The category this page is, or null for the main page — which lists the
     * categories rather than their rows, until something is typed into its
     * search field.
     */
    section: SettingsCategory? = null,
    /** Opens one category as a page of its own. */
    onOpenSection: (SettingsCategory) -> Unit = {},
    /**
     * The main page's scroll, held by the caller so stepping into a category
     * and back lands where the list was left rather than at its top. Unused
     * on a category page.
     */
    mainScrollState: ScrollState? = null,
    /**
     * In two panes (a tablet on its side): the category open in the other
     * pane, marked on this main page's list. Null on a phone.
     */
    selectedSection: SettingsCategory? = null,
) {
    val context = LocalContext.current

    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val smartFade by AppSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    val automixSameAlbum by AppSettings.automixSameAlbum.collectAsStateWithLifecycle()
    val automixPerformance by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
    val skipSilence by AppSettings.skipSilence.collectAsStateWithLifecycle()
    val pauseAtZeroVolume by AppSettings.pauseAtZeroVolume.collectAsStateWithLifecycle()
    val dolbyAtmos by AppSettings.dolbyAtmos.collectAsStateWithLifecycle()
    val directSourceStream by AppSettings.directSourceStream.collectAsStateWithLifecycle()
    // A property of the hardware, so it is read once rather than remembered
    // against a key that can never change — see [DeviceCodecs.playsDolbyAtmos],
    // which caches the codec-list walk for the life of the process.
    val dolbyAtmosSupported = DeviceCodecs.playsDolbyAtmos
    val spatialAudio by AppSettings.spatialAudio.collectAsStateWithLifecycle()
    val nerdStats by AppSettings.showNerdStats.collectAsStateWithLifecycle()
    val hideUserInfo by AppSettings.hideUserInfo.collectAsStateWithLifecycle()
    val developerOptions by com.sudhanshu.musicpaglu.data.settings.DeveloperOptions.enabled.collectAsStateWithLifecycle()
    val listenTogetherButton by AppSettings.showListenTogetherButton.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val liquidGlassSupported = isGlassSupported()
    val lyricsBlur by AppSettings.lyricsBlur.collectAsStateWithLifecycle()
    val lyricWordPop by AppSettings.lyricWordPop.collectAsStateWithLifecycle()
    val signatureApiEnabled by AppSettings.signatureApiEnabled.collectAsStateWithLifecycle()
    val signatureApiUrl by AppSettings.signatureApiUrl.collectAsStateWithLifecycle()
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val videoQualityWifi by AppSettings.videoQualityWifi.collectAsStateWithLifecycle()
    val videoQualityMobile by AppSettings.videoQualityMobile.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedArtwork.collectAsStateWithLifecycle()
    val playerTheme by AppSettings.playerTheme.collectAsStateWithLifecycle()
    val playerLayout by AppSettings.playerLayout.collectAsStateWithLifecycle()
    val translationLanguage by AppSettings.translationLanguage.collectAsStateWithLifecycle()
    val contentCountry by AppSettings.contentCountry.collectAsStateWithLifecycle()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val sessionId by AppSettings.audioSessionId.collectAsStateWithLifecycle()
    val outputPcmMode by AppSettings.outputPcmMode.collectAsStateWithLifecycle()
    val preferUsbDac by AppSettings.preferUsbDac.collectAsStateWithLifecycle()
    val bitPerfectMode by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
    val bitPerfectStatus by BitPerfectOutput.status.collectAsStateWithLifecycle()
    val bitPerfectReady by BitPerfectOutput.ready.collectAsStateWithLifecycle()
    val dacVolume by BitPerfectOutput.hardwareVolume.collectAsStateWithLifecycle()
    val usbAllowFixedVolume by AppSettings.usbAllowFixedVolume.collectAsStateWithLifecycle()
    val convertForLimitedDac by AppSettings.convertForLimitedDac.collectAsStateWithLifecycle()
    val loudnessNormalization by AppSettings.loudnessNormalization.collectAsStateWithLifecycle()
    val loudnessOffOnSpeaker by AppSettings.loudnessOffOnSpeaker.collectAsStateWithLifecycle()
    val outputStatus by AudioOutputStatus.current.collectAsStateWithLifecycle()
    val playingFormat by NerdStats.current.collectAsStateWithLifecycle()
    val playingDolbyAtmos = playingFormat?.isDolbyAtmos == true
    val cacheLimitBytes by AppSettings.audioCacheLimitBytes.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val downloadQuality by AppSettings.downloadQuality.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by AppSettings.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val exportDownloads by AppSettings.exportDownloads.collectAsStateWithLifecycle()
    val downloadFolderPath by AppSettings.downloadFolderPath.collectAsStateWithLifecycle()
    val downloadFolderStructure by AppSettings.downloadFolderStructure.collectAsStateWithLifecycle()
    val syncDownloadedPlaylists by AppSettings.syncDownloadedPlaylists.collectAsStateWithLifecycle()
    val stopOnTaskRemoved by AppSettings.stopOnTaskRemoved.collectAsStateWithLifecycle()
    val hideVolumeBar by AppSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val miniPlayerShape by CustomizationSettings.miniPlayerShape.collectAsStateWithLifecycle()
    val speedDialRows by CustomizationSettings.speedDialRows.collectAsStateWithLifecycle()
    val speedDialSource by CustomizationSettings.speedDialSource.collectAsStateWithLifecycle()
    val startPage by CustomizationSettings.startPage.collectAsStateWithLifecycle()
    val navTabs by CustomizationSettings.navTabs.collectAsStateWithLifecycle()
    val keepNavBarExpanded by CustomizationSettings.keepNavBarExpanded.collectAsStateWithLifecycle()
    val miniPlayerNextButton by CustomizationSettings.miniPlayerNextButton.collectAsStateWithLifecycle()
    val progressBarStyle by CustomizationSettings.progressBarStyle.collectAsStateWithLifecycle()
    // A Quick Theme is picked: the settings it decides are greyed until Custom.
    val quickTheme = activeQuickTheme()
    val quickLocked = quickTheme != null
    val cropThumbnails by CustomizationSettings.cropThumbnails.collectAsStateWithLifecycle()
    val generatePlaylistImages by CustomizationSettings.generatePlaylistImages.collectAsStateWithLifecycle()
    val speedDials by CustomizationSettings.speedDials.collectAsStateWithLifecycle()
    val artistDial by CustomizationSettings.artistDial.collectAsStateWithLifecycle()

    val feelingLucky by CustomizationSettings.feelingLucky.collectAsStateWithLifecycle()
    val mixesDial by CustomizationSettings.mixesDial.collectAsStateWithLifecycle()
    val ambientBackground by CustomizationSettings.ambientBackground.collectAsStateWithLifecycle()
    val ambientFollowsArtwork by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val hideSongStatus by AppSettings.hideSongStatus.collectAsStateWithLifecycle()
    val hidePlayerStatusBar by AppSettings.hidePlayerStatusBar.collectAsStateWithLifecycle()
    val showQueueHistory by AppSettings.showQueueHistory.collectAsStateWithLifecycle()
    val dontRepeatSuggestions by AppSettings.dontRepeatSuggestions.collectAsStateWithLifecycle()
    val smartVersionAlignment by AppSettings.smartVersionAlignment.collectAsStateWithLifecycle()
    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()
    val hideCombinedDuplicates by AppSettings.hideCombinedDuplicates.collectAsStateWithLifecycle()
    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()
    val matchScan by LocalMatchScan.state.collectAsStateWithLifecycle()
    val matchUnsure by LocalMatchScan.unsure.collectAsStateWithLifecycle()
    var reviewingMatches by remember { mutableStateOf(false) }
    // The match whose song is being picked by hand, over the list.
    var choosingMatch by remember { mutableStateOf<LocalMatchScan.Unsure?>(null) }
    val highPerformanceMode by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()
    val currentDisplay = LocalView.current.display
    val supportedRefreshRates = remember(currentDisplay) {
        currentDisplay.supportedPerformanceRefreshRates()
    }
    val selectedPerformanceRefreshRate = remember(currentDisplay, performanceRefreshRate) {
        currentDisplay.resolvePerformanceRefreshRate(performanceRefreshRate)
    }

    LaunchedEffect(selectedPerformanceRefreshRate, performanceRefreshRate) {
        if (selectedPerformanceRefreshRate != performanceRefreshRate) {
            AppSettings.setPerformanceRefreshRate(selectedPerformanceRefreshRate)
        }
    }

    // Scrobbling states
    val lastfmEnabled by AppSettings.lastfmEnabled.collectAsStateWithLifecycle()
    val lastfmUsername by AppSettings.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmSessionKey by AppSettings.lastfmSessionKey.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by AppSettings.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val lastfmNowPlayingEnabled by AppSettings.lastfmNowPlaying.collectAsStateWithLifecycle()
    val scrobbleMinDuration by AppSettings.scrobbleMinDuration.collectAsStateWithLifecycle()
    val scrobbleDelayPercent by AppSettings.scrobbleDelayPercent.collectAsStateWithLifecycle()
    val scrobbleDelaySeconds by AppSettings.scrobbleDelaySeconds.collectAsStateWithLifecycle()
    val listenBrainzEnabled by AppSettings.listenBrainzEnabled.collectAsStateWithLifecycle()
    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()

    val replayGenres by AppSettings.replayGenres.collectAsStateWithLifecycle()

    // Read here so the row can say "In a party · ABC123" rather than making
    // somebody open the screen to find out whether they are still in one.
    val party by ListenTogether.state.collectAsStateWithLifecycle()

    var picking by remember { mutableStateOf<QualityTarget?>(null) }
    var pickingDownloadQuality by remember { mutableStateOf(false) }
    var pickingDownloadFolderStructure by remember { mutableStateOf(false) }
    var editingDownloadLocation by remember { mutableStateOf(false) }
    var pickingAutomixPerformance by remember { mutableStateOf(false) }
    var pickingBitPerfect by remember { mutableStateOf(false) }
    var confirmBitPerfect by remember { mutableStateOf<BitPerfectMode?>(null) }
    var confirmFixedVolume by remember { mutableStateOf(false) }
    // What the last export or import did, shown on the row that did it rather
    // than as a toast: a backup is the one action here whose outcome nobody can
    // check by looking at the app afterwards. Held per direction, or an import's
    // result reports itself under the word "Export".
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    var confirmClearSongCache by remember { mutableStateOf(false) }
    val backupScope = rememberCoroutineScope()

    // Asked for by the match scan when the app may not read the music files yet.
    val matchAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Refused, this records that there is no access, and the row says so.
        LocalMatchScan.start(context)
    }
    val localMusicFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { folder ->
        if (folder == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        AppSettings.setLocalMusicFolderUri(folder.toString())
    }

    /**
     * Both halves go through the system document picker rather than a path of
     * this app's own choosing. That is what puts the file somewhere the user can
     * actually find it — Drive, Files, a folder they already back up — and it
     * means neither direction needs a storage permission, since the grant
     * arrives with the document they picked.
     */
    var includeAddonsInExport by remember { mutableStateOf(false) }
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            exportStatus = Backup.exportTo(context, target, includeCustomSources = includeAddonsInExport).fold(
                onSuccess = { months ->
                    context.getString(R.string.export_succeeded, context.countOfMonths(months))
                },
                onFailure = {
                    context.getString(R.string.export_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { source ->
        if (source == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            importStatus = Backup.importFrom(context, source).fold(
                onSuccess = {
                    context.getString(R.string.import_succeeded, context.countOfMonths(it.months), it.from)
                },
                onFailure = {
                    context.getString(R.string.import_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    var showListenBrainzTokenDialog by remember { mutableStateOf(false) }
    var showLastfmLoginDialog by remember { mutableStateOf(false) }
    val scrobbleScope = rememberCoroutineScope()

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }

    // Made fresh on every pass rather than remembered: it tallies the rows
    // that answered to the query, and that tally has to start from zero each
    // time the query changes.
    //
    // A category page shows all of its rows, so it searches for nothing. The
    // main page searches every category at once: typed into, it lays out the
    // rows that answer from all of them, as the single page Settings once was.
    val search = SettingsSearch(if (section == null) searchQuery else "")
    val searching = section == null && searchQuery.isNotBlank()
    fun shows(category: SettingsCategory) = section == category || searching

    // What is left after a keystroke is a different list, and the offset the
    // last one was scrolled to means nothing in it.
    val ownScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val scrollState = mainScrollState?.takeIf { section == null } ?: ownScrollState
    // Tell the bar's field how far this page has scrolled, read as it lays
    // out, and forget this page's space for it once the page is gone.
    if (section == null && searchDock != null) {
        DisposableEffect(searchDock, scrollState) {
            searchDock.scroll = { scrollState.value.toFloat() }
            onDispose {
                searchDock.restBounds = null
                searchDock.scroll = { 0f }
            }
        }
    }
    var isFirstSearchComposition by remember { mutableStateOf(true) }
    LaunchedEffect(searchQuery) {
        if (isFirstSearchComposition && searchQuery.isEmpty()) {
            // Skip the initial composition during Activity recreation:
            // rememberSaveable already restored the scroll position.
            isFirstSearchComposition = false
        } else {
            isFirstSearchComposition = false
            // Typed into while docked: keep it docked, with the results starting
            // just under it, rather than dropping it back under the title.
            val dockScroll = searchDock?.dockScroll
            val docked = dockScroll != null && scrollState.value >= dockScroll
            scrollState.scrollTo(
                if (docked && dockScroll != null) {
                    dockScroll.roundToInt().coerceAtMost(scrollState.maxValue)
                } else {
                    0
                },
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(contentPadding),
    ) {
        val pageTitle = stringResource(section?.title ?: R.string.settings)
        // A page's name docks in the top bar as it scrolls up: see [SettingsTitleDock].
        // Not the main page's, whose search field docks there instead.
        if (section != null) {
            androidx.compose.runtime.SideEffect {
                SettingsTitleDock.title = pageTitle
                SettingsTitleDock.scroll = { scrollState.value.toFloat() }
            }
            androidx.compose.runtime.DisposableEffect(pageTitle) {
                onDispose { if (SettingsTitleDock.title == pageTitle) SettingsTitleDock.title = null }
            }
        }
        Text(
            text = pageTitle,
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp)
                .then(
                    if (section != null) {
                        Modifier
                            .onGloballyPositioned { title ->
                                val at = title.positionInRoot()
                                SettingsTitleDock.restLeft = at.x
                                // Where it rests with the page at its top.
                                SettingsTitleDock.restTop = at.y + scrollState.value
                            }
                            // The app's copy takes over as soon as the name moves off its place.
                            .graphicsLayer { alpha = if (SettingsTitleDock.progress() > 0f) 0f else 1f }
                    } else {
                        Modifier
                    },
                ),
        )
        if (section == null) {
            // The search field's space. The field is drawn over it by the top
            // bar, so it is one field from here to its place beside the back
            // button. The groups' inset, so its right edge is the bar's and
            // only its left edge has anywhere to go as it docks.
            Spacer(
                modifier = Modifier
                    .padding(start = GROUP_INSET, end = GROUP_INSET, bottom = 4.dp)
                    .fillMaxWidth()
                    .height(44.dp)
                    .onGloballyPositioned { coordinates ->
                        // Measured unclipped, so it still holds once scrolled off screen.
                        val position = coordinates.positionInRoot()
                        val top = position.y + scrollState.value
                        searchDock?.restBounds = Rect(
                            left = position.x,
                            top = top,
                            right = position.x + coordinates.size.width,
                            bottom = top + coordinates.size.height,
                        )
                    },
            )

            SearchableSettingsGroup(search) {
                val accountTitle = stringResource(R.string.account_integrations)
                // What the row opens is the scrobbling screen, so the services it
                // signs into are worth typing at this field even though none of
                // them is named on the row itself.
                row(accountTitle, "scrobbling", "last.fm", "listenbrainz") {
                    SettingsRow(
                        icon = Icons.Rounded.Person,
                        title = accountTitle,
                        subtitle = account?.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                        onClick = onAccountScrobbling,
                    )
                }
                // Cloud Sync and Backup (once "Your Data", in the list below):
                // its page is still a category, opened from here.
                val cloudSyncTitle = stringResource(R.string.cloud_sync_title)
                row(cloudSyncTitle, "sync", "backup", "google drive", "webdav", "your data", "export", "import", "restore") {
                    CloudSyncEntryRow(
                        title = cloudSyncTitle,
                        selected = selectedSection == SettingsCategory.YOUR_DATA,
                        onOpen = { onOpenSection(SettingsCategory.YOUR_DATA) },
                    )
                }
                // Listen Together is in the list of categories now; a search
                // still finds it here, where the list is not shown.
                if (searching) {
                    val listenTogetherTitle = stringResource(R.string.listen_together)
                    row(listenTogetherTitle, "jam", "party", "sync", "friends") {
                        ListenTogetherRow(listenTogetherTitle, party, onListenTogether)
                    }
                }
            }

            // The row that used to sit at the top of this group was called
            // "Lossless / HQ Audio" and toggled `SourceRegistry.setModuleEnabled` —
            // it switched the *module source* on and off, not lossless. Sources
            // above lists that as the module's own row now. Lossless itself is no
            // longer a setting at all — see
            // [SourceResolver.requestForNow][com.sudhanshu.musicpaglu.data.sources.SourceResolver.requestForNow].
            SearchableSettingsGroup(search, header = stringResource(R.string.audio_quality)) {
                val sourceTitle = stringResource(R.string.source)
                val sourceSubtitle = stringResource(R.string.sources_subtitle)
                row(sourceTitle, sourceSubtitle, "addon", "lossless") {
                    SettingsRow(
                        icon = Icons.Rounded.Extension,
                        title = sourceTitle,
                        subtitle = sourceSubtitle,
                        onClick = onSources,
                    )
                }
                val onWifiTitle = stringResource(R.string.on_wifi)
                row(onWifiTitle, "wi-fi", "streaming quality") {
                    SettingsRow(
                        icon = Icons.Rounded.Wifi,
                        title = onWifiTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == false },
                        value = wifiQuality.localizedLabel(),
                        onClick = { picking = QualityTarget.WIFI },
                    )
                }
                val onMobileDataTitle = stringResource(R.string.on_mobile_data)
                row(onMobileDataTitle, "cellular", "streaming quality") {
                    SettingsRow(
                        icon = Icons.Rounded.SignalCellularAlt,
                        title = onMobileDataTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == true },
                        value = cellularQuality.localizedLabel(),
                        onClick = { picking = QualityTarget.CELLULAR },
                    )
                }
                // Sits with the quality ceilings rather than with Playback: it
                // decides which version of a track gets fetched, the same question
                // the two rows above answer, and not how one is played back.
                //
                // Greyed rather than hidden where the device can't decode E-AC-3.
                // A missing row reads as a feature the app doesn't have; a disabled
                // one with a reason under it is the difference between "BitChord
                // has no Atmos" and "this phone has no Dolby decoder", and only the
                // second is true. The stored preference is left untouched either
                // way — see [AppSettings.dolbyAtmos].
                val dolbyAtmosTitle = stringResource(R.string.dolby_atmos)
                row(dolbyAtmosTitle, "surround", "e-ac-3") {
                    BypassedByBitPerfect(bitPerfectReady) {
                        SettingsRow(
                            iconPainter = painterResource(R.drawable.ic_dolby_atmos),
                            title = dolbyAtmosTitle,
                            subtitle = stringResource(
                                if (dolbyAtmosSupported) {
                                    R.string.dolby_atmos_subtitle
                                } else {
                                    R.string.dolby_atmos_unavailable
                                },
                            ),
                            enabled = dolbyAtmosSupported,
                            trailing = {
                                IosSwitch(
                                    checked = dolbyAtmos && dolbyAtmosSupported,
                                    onCheckedChange = AppSettings::setDolbyAtmos,
                                    enabled = dolbyAtmosSupported,
                                )
                            },
                            onClick = { AppSettings.setDolbyAtmos(!dolbyAtmos) },
                        )
                    }
                }
            }

            // The rest of Settings, a category to a page: the main page lists
            // them, until a search lays out what answers from every one of them.
            if (!searching) {
                SettingsCategoryList(
                    onOpen = onOpenSection,
                    selected = selectedSection,
                    // Where Your Data was, between Storage and Widget.
                    listenTogether = {
                        ListenTogetherRow(stringResource(R.string.listen_together), party, onListenTogether)
                    },
                )
            }
        }

        // Its own group rather than rows bolted onto the two above, because a
        // download is not a third kind of connection. The ceilings answer "what
        // does this minute cost"; these answer "what am I keeping, and when may
        // it be fetched" — and those two questions only make sense read
        // together, which is what puts them side by side here.
        if (shows(SettingsCategory.DOWNLOADS)) SearchableSettingsGroup(search, header = stringResource(R.string.downloads)) {
            val downloadQualityTitle = stringResource(R.string.download_quality)
            row(downloadQualityTitle, "offline", "lossless") {
                SettingsRow(
                    icon = Icons.Rounded.Download,
                    title = downloadQualityTitle,
                    subtitle = stringResource(R.string.download_quality_subtitle, downloadQuality.perTrack),
                    value = downloadQuality.localizedLabel(),
                    onClick = { pickingDownloadQuality = true },
                )
            }
            // Reads as part of Download quality above it, not as a setting
            // of its own — same treatment as Play animated cover over
            // cellular gets under Animated cover art.
            val downloadWifiOnlyTitle = stringResource(R.string.download_wifi_only)
            row(downloadWifiOnlyTitle, "wi-fi", "cellular", divided = false) {
                SettingsSubRow(
                    title = downloadWifiOnlyTitle,
                    checked = wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                    badge = stringResource(R.string.blocking).takeIf { wifiOnlyDownloads && metered == true },
                )
            }
            val exportDownloadsTitle = stringResource(R.string.export_compatible_downloads)
            val resolvedDownloadPath = if (downloadFolderPath.isEmpty()) "Music" else "Music/$downloadFolderPath"
            row(exportDownloadsTitle, "music folder", divided = false) {
                SettingsSubRow(
                    title = exportDownloadsTitle,
                    checked = exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                    subtitle = resolvedDownloadPath.takeIf { exportDownloads },
                )
            }
            val downloadLocationTitle = stringResource(R.string.download_location_title)
            row(downloadLocationTitle, "path", "folder", "musicpaglu", shown = exportDownloads) {
                SettingsRow(
                    icon = Icons.Rounded.Folder,
                    title = downloadLocationTitle,
                    subtitle = resolvedDownloadPath,
                    onClick = { editingDownloadLocation = true },
                )
            }
            val downloadFolderStructureTitle = stringResource(R.string.download_folder_structure_title)
            row(downloadFolderStructureTitle, "single folder", "artist", "album", "structure") {
                SettingsRow(
                    icon = Icons.Rounded.ViewDay,
                    title = downloadFolderStructureTitle,
                    subtitle = downloadFolderStructure.label,
                    onClick = { pickingDownloadFolderStructure = true },
                )
            }
            val syncPlaylistsTitle = stringResource(R.string.sync_downloaded_playlists)
            row(syncPlaylistsTitle, "playlist", "new songs", "background", "automatic") {
                SettingsSubRow(
                    title = syncPlaylistsTitle,
                    checked = syncDownloadedPlaylists,
                    onCheckedChange = AppSettings::setSyncDownloadedPlaylists,
                    subtitle = stringResource(R.string.sync_downloaded_playlists_subtitle),
                )
            }
        }

        if (shows(SettingsCategory.PLAYBACK)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.playback),
            footer = stringResource(R.string.bit_perfect_bypassed_footer).takeIf { bitPerfectReady },
        ) {
            val outputPrecisionTitle = stringResource(R.string.output_precision)
            row(outputPrecisionTitle, "pcm", "bit depth", "sample rate", "dac") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = outputPrecisionTitle,
                    subtitle = buildString {
                        append(outputStatus.sink)
                        append(" · ")
                        append(outputStatus.deviceName)
                        (outputStatus.actualSampleRateHz ?: outputStatus.sampleRatesHz.firstOrNull())
                            ?.let { append(" · ${it / 1000.0} kHz") }
                        append(" · ")
                        append(AudioOutputStatus.encodingLabel(outputStatus))
                    },
                )
                SegmentedControl(
                    options = OutputPcmMode.entries.map(OutputPcmMode::label),
                    selectedIndex = OutputPcmMode.entries.indexOf(outputPcmMode),
                    onSelect = { AppSettings.setOutputPcmMode(OutputPcmMode.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val preferUsbDacTitle = stringResource(R.string.prefer_usb_dac)
            row(preferUsbDacTitle, "headphone", "output") {
                SettingsSubRow(
                    title = preferUsbDacTitle,
                    checked = preferUsbDac,
                    onCheckedChange = AppSettings::setPreferUsbDac,
                    badge = stringResource(R.string.connected).takeIf { outputStatus.isUsb },
                )
            }
            val bitPerfectTitle = stringResource(R.string.bit_perfect_output)
            row(bitPerfectTitle, "usb", "dac", "exclusive", "hi-res", "bitperfect") {
                // The mode and the device it names can both be long, so they
                // go under the title rather than beside it, where they left
                // the title and status no room.
                SettingsRow(
                    icon = Icons.Rounded.Usb,
                    title = bitPerfectTitle,
                    subtitleContent = {
                        Column {
                            Text(
                                text = bitPerfectSubtitle(bitPerfectMode, bitPerfectStatus),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = bitPerfectMode.localizedLabel(),
                                modifier = Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = { pickingBitPerfect = true },
                )
            }
            // The DAC's own attenuator: the only volume direct USB has, since
            // nothing upstream may scale a sample.
            dacVolume?.let { volume ->
                val dacVolumeTitle = stringResource(R.string.dac_volume)
                row(dacVolumeTitle, "volume", "usb", "dac") {
                    SliderRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = dacVolumeTitle,
                        subtitle = stringResource(R.string.dac_volume_subtitle),
                        value = "%.1f dB".format(volume.currentDb),
                        sliderValue = volume.currentDb.toFloat(),
                        onSliderValue = { BitPerfectOutput.setHardwareVolume(it.toDouble()) },
                        valueRange = volume.minDb.toFloat()..volume.maxDb.toFloat(),
                        steps = 0,
                    )
                }
            }
            if (bitPerfectMode == BitPerfectMode.USB_DIRECT) {
                val fixedVolumeTitle = stringResource(R.string.usb_allow_fixed_volume)
                row(fixedVolumeTitle, "volume", "usb", "dac") {
                    SettingsSubRow(
                        title = fixedVolumeTitle,
                        subtitle = stringResource(R.string.usb_allow_fixed_volume_subtitle),
                        checked = usbAllowFixedVolume,
                        onCheckedChange = { on ->
                            if (on) confirmFixedVolume = true else AppSettings.setUsbAllowFixedVolume(false)
                        },
                    )
                }
            }
            if (bitPerfectMode != BitPerfectMode.OFF && bitPerfectMode.isSupported) {
                val convertTitle = stringResource(R.string.convert_for_limited_dac)
                row(convertTitle, "convert", "resample", "usb", "dac", "bitperfect", divided = false) {
                    SettingsSubRow(
                        title = convertTitle,
                        subtitle = stringResource(R.string.convert_for_limited_dac_subtitle),
                        checked = convertForLimitedDac,
                        onCheckedChange = AppSettings::setConvertForLimitedDac,
                    )
                }
            }
            val loudnessTitle = stringResource(R.string.loudness_normalization)
            row(loudnessTitle, "loudness", "volume", "normalize", "replaygain", "lufs") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = loudnessTitle,
                        subtitle = stringResource(R.string.loudness_normalization_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = loudnessNormalization,
                                onCheckedChange = AppSettings::setLoudnessNormalization,
                            )
                        },
                        onClick = { AppSettings.setLoudnessNormalization(!loudnessNormalization) },
                    )
                }
            }
            val loudnessSpeakerTitle = stringResource(R.string.loudness_off_on_speaker)
            row(loudnessSpeakerTitle, "loudness", "speaker", "normalize") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsSubRow(
                        title = loudnessSpeakerTitle,
                        checked = loudnessOffOnSpeaker,
                        onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                    )
                }
            }
            // Automix decides its own length from each pair of tracks —
            // tempo, key, structure — so it replaces the manual slider rather
            // than needing it set to anything first.
            if (!smartFade) {
                val crossfadeTitle = stringResource(R.string.crossfade)
                row(crossfadeTitle, "fade", "gapless") {
                    BypassedByBitPerfect(bitPerfectReady) {
                        SliderRow(
                            icon = Icons.Rounded.Waves,
                            title = crossfadeTitle,
                            subtitle = stringResource(R.string.crossfade_subtitle),
                            value = if (crossfade == 0) stringResource(R.string.off) else "${crossfade}s",
                            sliderValue = crossfade.toFloat(),
                            onSliderValue = { AppSettings.setCrossfadeSeconds(it.roundToInt()) },
                            valueRange = 0f..12f,
                            steps = 11,
                        )
                    }
                }
            }
            val automixTitle = stringResource(R.string.automix)
            row(automixTitle, "crossfade", "smart fade", "mix") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = automixTitle,
                        subtitle = if (smartFade) {
                            stringResource(R.string.automix_enabled_subtitle)
                        } else {
                            stringResource(R.string.automix_disabled_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = smartFade,
                                onCheckedChange = AppSettings::setSmartFadeEnabled,
                            )
                        },
                        onClick = { AppSettings.setSmartFadeEnabled(!smartFade) },
                    )
                }
            }
            // Always listed, greyed out while Automix is off.
            val sameAlbumTitle = stringResource(R.string.automix_same_album)
            row(sameAlbumTitle, "album", "automix", "mix") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsSubRow(
                        title = sameAlbumTitle,
                        subtitle = stringResource(R.string.automix_same_album_subtitle),
                        checked = automixSameAlbum,
                        onCheckedChange = AppSettings::setAutomixSameAlbum,
                        enabled = smartFade,
                    )
                }
            }
            val automixPerformanceTitle = stringResource(R.string.automix_performance)
            row(automixPerformanceTitle, "cpu", "battery") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = Icons.Rounded.Tune,
                        title = automixPerformanceTitle,
                        subtitle = stringResource(R.string.automix_performance_subtitle),
                        value = automixPerformance.localizedLabel(),
                        onClick = { pickingAutomixPerformance = true },
                    )
                }
            }
            val skipSilenceTitle = stringResource(R.string.skip_silence)
            row(skipSilenceTitle, "silence") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeOff,
                        title = skipSilenceTitle,
                        // Silence skipping is Media3's own processor, and
                        // `DefaultAudioSink.configure` appends that processor list
                        // only on its 16-bit branch — the float branch gets the
                        // format converter and nothing else. So on a float track
                        // this switch really does nothing, and the row says so
                        // rather than letting someone toggle it and wonder. The
                        // equaliser is unaffected: it runs upstream of that sink.
                        subtitle = if (outputStatus.actualEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                            stringResource(R.string.skip_silence_float_subtitle)
                        } else {
                            stringResource(R.string.skip_silence_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = skipSilence,
                                onCheckedChange = AppSettings::setSkipSilence,
                            )
                        },
                        onClick = { AppSettings.setSkipSilence(!skipSilence) },
                    )
                }
            }
            val pauseAtZeroVolumeTitle = stringResource(R.string.pause_at_zero_volume)
            row(pauseAtZeroVolumeTitle, "volume", "mute") {
                SettingsRow(
                    icon = Icons.Rounded.VolumeOff,
                    title = pauseAtZeroVolumeTitle,
                    subtitle = stringResource(R.string.pause_at_zero_volume_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = pauseAtZeroVolume,
                            onCheckedChange = AppSettings::setPauseAtZeroVolume,
                        )
                    },
                    onClick = { AppSettings.setPauseAtZeroVolume(!pauseAtZeroVolume) },
                )
            }
            val spatialAudioTitle = stringResource(R.string.spatial_audio)
            row(spatialAudioTitle, "surround", "3d") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = Icons.Rounded.SurroundSound,
                        title = spatialAudioTitle,
                        // Widening a JOC stream would fight the object-based mix
                        // Dolby has already spatialized, so the service holds this
                        // off for the duration of an Atmos track — see
                        // `PlaybackService.applySpatialAudioEnabled`. Said on the
                        // row because the switch stays where the listener left it,
                        // and a switch reading "on" over an effect that is not
                        // running is the same silent lie the equaliser screen used
                        // to tell.
                        subtitle = if (playingDolbyAtmos) {
                            stringResource(R.string.spatial_audio_atmos_subtitle)
                        } else {
                            stringResource(R.string.spatial_audio_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = spatialAudio,
                                onCheckedChange = AppSettings::setSpatialAudio,
                            )
                        },
                        onClick = { AppSettings.setSpatialAudio(!spatialAudio) },
                    )
                }
            }
            // The system panel is not listed here as well. A device with a
            // Dolby or Dirac panel has something BitChord cannot reproduce and
            // keeps its row — but one level in, at the foot of the equaliser
            // screen, rather than as a second equaliser entry alongside ours.
            val equalizerTitle = stringResource(R.string.equalizer)
            row(equalizerTitle, "eq", "bass", "treble") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = Icons.Rounded.Tune,
                        title = equalizerTitle,
                        subtitle = stringResource(R.string.equalizer_subtitle),
                        onClick = onEqualizer,
                    )
                }
            }
        }

        // SponsorBlock: a page of its own, under Playback in the list.
        if (shows(SettingsCategory.SPONSORBLOCK)) SponsorBlockSettingsGroup(search, searching = section != SettingsCategory.SPONSORBLOCK)

        // The full-screen player, its lyrics and the mini-player, on one page.
        // These rows were on Appearance, Layout, Miscellaneous and Advanced.
        // Only the page changed: each row keeps its stored setting.
        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = stringResource(R.string.player_settings)) {
            // The player layout choice goes first in this group.
            val playerLayoutTitle = stringResource(R.string.player_layout)
            row(
                playerLayoutTitle, "player", "layout", "theme", "apple music", "yt music", "youtube music",
                "queue", "chips",
                // Apple sets its layout when picked but leaves it free.
                locked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freePlayerLayout(quickTheme),
            ) {
                SettingsRow(
                    icon = Icons.Rounded.ViewDay,
                    title = playerLayoutTitle,
                    subtitle = stringResource(R.string.player_layout_subtitle),
                )
                SegmentedControl(
                    options = PlayerLayout.entries.map {
                        stringResource(
                            when (it) {
                                PlayerLayout.APPLE_MUSIC -> R.string.player_layout_apple_music
                                PlayerLayout.YT_MUSIC -> R.string.player_layout_yt_music
                                PlayerLayout.MATERIAL_YOU -> R.string.player_layout_material_you
                            },
                        )
                    },
                    selectedIndex = PlayerLayout.entries.indexOf(playerLayout),
                    onSelect = { AppSettings.setPlayerLayout(PlayerLayout.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            // Material You's own colours slide out under it while it is picked;
            // no preset decides them, so they stay free with one.
            row(playerLayoutTitle, "material you", "colors", "colours", "dark", "light", divided = false) {
                MaterialYouSchemeChoice(shown = playerLayout == PlayerLayout.MATERIAL_YOU, inset = ROW_INSET)
            }
            // The YT Music layout never flips: only the Apple Music one asks.
            if (playerLayout == PlayerLayout.APPLE_MUSIC) {
                val uiFlipTitle = stringResource(R.string.ui_flip)
                row(uiFlipTitle, "flip", "dark", "light", "text", "ink", "apple music", divided = false) {
                    val uiFlip by AppSettings.uiFlip.collectAsStateWithLifecycle()
                    SettingsSubRow(
                        title = uiFlipTitle,
                        subtitle = stringResource(R.string.ui_flip_subtitle),
                        checked = uiFlip,
                        onCheckedChange = AppSettings::setUiFlip,
                    )
                }
            }
            // What the player's buttons and panels are made of, apart from
            // the app: its own pick, or the app's style.
            val playerStyleTitle = stringResource(R.string.player_style)
            row(
                playerStyleTitle, "player", "style", "glass", "frost", "solid", "blur", "liquid", "theme",
                locked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freePlayerStyle(quickTheme),
            ) {
                val chosenPlayerStyle by AppSettings.playerStyle.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = playerStyleTitle,
                    subtitle = stringResource(R.string.player_style_subtitle),
                )
                val playerStyles = com.sudhanshu.musicpaglu.data.settings.PlayerStyle.choices(liquidGlassSupported)
                // Material You is always Solid: the picker shows that, and the
                // other choices wait, dimmed, for another layout.
                val styleLocked = playerLayout == PlayerLayout.MATERIAL_YOU
                val shownPlayerStyle = com.sudhanshu.musicpaglu.data.settings.shownPlayerStyle(playerLayout, chosenPlayerStyle)
                SegmentedControl(
                    options = playerStyles.map {
                        stringResource(
                            when (it) {
                                com.sudhanshu.musicpaglu.data.settings.PlayerStyle.FOLLOW_APP -> R.string.player_style_follow
                                com.sudhanshu.musicpaglu.data.settings.PlayerStyle.GLASS -> R.string.app_style_glass
                                com.sudhanshu.musicpaglu.data.settings.PlayerStyle.FROST -> R.string.app_style_frost
                                com.sudhanshu.musicpaglu.data.settings.PlayerStyle.SOLID -> R.string.app_style_solid
                            },
                        )
                    },
                    selectedIndex = playerStyles.indexOf(shownPlayerStyle).coerceAtLeast(0),
                    onSelect = { if (!styleLocked) AppSettings.setPlayerStyle(playerStyles[it]) },
                    disabledOptions = if (styleLocked) {
                        playerStyles.indices.filterTo(HashSet()) { playerStyles[it] != com.sudhanshu.musicpaglu.data.settings.PlayerStyle.SOLID }
                    } else {
                        emptySet()
                    },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = if (styleLocked) 4.dp else 14.dp),
                )
                if (styleLocked) {
                    Text(
                        text = stringResource(R.string.player_style_locked_material_you),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            val playerBlurStyleTitle = stringResource(R.string.player_blur_style)
            // The Google theme holds it at Color, the one background its player has.
            row(
                playerBlurStyleTitle, "background", "player", "mesh", "gradient", "legacy", "simple", "blur", "theme",
                locked = quickTheme?.let { com.sudhanshu.musicpaglu.data.settings.QuickThemes.values(it).playerTheme } != null,
            ) {
                SettingsRow(
                    icon = Icons.Rounded.Gradient,
                    title = playerBlurStyleTitle,
                )
                SegmentedControl(
                    options = PlayerTheme.entries.map {
                        stringResource(
                            when (it) {
                                PlayerTheme.DEFAULT -> R.string.player_theme_default
                                PlayerTheme.LEGACY -> R.string.player_theme_legacy
                                PlayerTheme.SIMPLE -> R.string.player_theme_simple
                                PlayerTheme.COLOR -> R.string.player_theme_color
                            },
                        )
                    },
                    selectedIndex = PlayerTheme.entries.indexOf(playerTheme),
                    onSelect = { AppSettings.setPlayerTheme(PlayerTheme.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            // Left out where the player won't honour it: a window too wide for
            // the player to fill and too narrow to stand a page beside it keeps
            // the sleeve either way. A docked pane is a phone's width, so it does
            // honour it — see [fullBleedArtworkAvailable].
            if (fullBleedArtworkAvailable(windowWidth)) {
                val fullScreenCoverArtTitle = stringResource(R.string.full_screen_cover_art)
                row(fullScreenCoverArtTitle, "artwork", "player") {
                    SettingsRow(
                        icon = Icons.Rounded.Fullscreen,
                        title = fullScreenCoverArtTitle,
                        trailing = {
                            IosSwitch(
                                checked = fullBleedArtwork,
                                onCheckedChange = AppSettings::setFullBleedArtwork,
                            )
                        },
                        onClick = { AppSettings.setFullBleedArtwork(!fullBleedArtwork) },
                    )
                }
            }
            val progressBarTitle = stringResource(R.string.progress_bar_style)
            row(
                progressBarTitle, "player", "progress", "seek", "bar", "wave", "glow", "plain",
                "one ui", "samsung", "oneplus", "oxygenos",
                locked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freeProgressBar(quickTheme),
            ) {
                SettingsRow(icon = Icons.Rounded.LinearScale, title = progressBarTitle)
                ProgressBarStylePicker(
                    selected = progressBarStyle,
                    onSelect = CustomizationSettings::setProgressBarStyle,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            // The three kinds of clip have a switch each, so there is no
            // switch for all of them. Defaults to off: a clip loops for as long
            // as its track plays, so on cellular this is not a one-time video
            // cost but that cost repeated on every loop — see
            // AppSettings.canvasOverCellular.
            run {
                val coverCellularTitle = stringResource(R.string.animated_cover_cellular)
                row(coverCellularTitle, "canvas", "cellular", "animated", "cover", "video") {
                    SettingsSubRow(
                        title = coverCellularTitle,
                        checked = canvasOverCellular,
                        onCheckedChange = AppSettings::setCanvasOverCellular,
                    )
                }
                row(
                    stringResource(R.string.animated_art_cover),
                    stringResource(R.string.animated_art_canvas),
                    stringResource(R.string.animated_art_music_video),
                    "priority", "order", "canvas", "video",
                    divided = false,
                ) {
                    AnimatedArtPriorityRows()
                }
                val spotifyCanvasTitle = stringResource(R.string.integrate_spotify_canvas)
                row(spotifyCanvasTitle, "spotify", "canvas", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSpotifyCanvasAuth)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = spotifyCanvasTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            // For a headset whose delay the phone reports short: the video
            // and the lyrics then come before the sound. All the way left is
            // Auto, Dial's own measure.
            val bluetoothDelayTitle = stringResource(R.string.bluetooth_delay)
            row(bluetoothDelayTitle, "bluetooth", "delay", "latency", "sync", "video", "lyrics", "headphones") {
                val bluetoothDelay by AppSettings.bluetoothDelayMs.collectAsStateWithLifecycle()
                SliderRow(
                    icon = Icons.Rounded.Bluetooth,
                    title = bluetoothDelayTitle,
                    subtitle = stringResource(R.string.bluetooth_delay_subtitle),
                    value = if (bluetoothDelay == 0) stringResource(R.string.bluetooth_delay_auto) else "$bluetoothDelay ms",
                    sliderValue = bluetoothDelay.toFloat(),
                    onSliderValue = { AppSettings.setBluetoothDelayMs((it / BLUETOOTH_DELAY_STEP_MS).roundToInt() * BLUETOOTH_DELAY_STEP_MS) },
                    valueRange = 0f..BLUETOOTH_DELAY_MAX_MS.toFloat(),
                    steps = BLUETOOTH_DELAY_MAX_MS / BLUETOOTH_DELAY_STEP_MS - 1,
                )
            }
        }

        // Each part of the player that can be shown or hidden, on one line:
        // on is shown. These were "Hide …" switches among the Player rows.
        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = stringResource(R.string.toggle_visibility)) {
            val lyricsLine by AppSettings.lyricsLine.collectAsStateWithLifecycle()
            val canvasControls by AppSettings.canvasControls.collectAsStateWithLifecycle()
            val canvasCover by AppSettings.canvasCoverThumbnail.collectAsStateWithLifecycle()
            // Also on the Spotify screen; it is for every clip behind the
            // player (a Canvas, an animated cover, a music video), so here too.
            val autoHide by AppSettings.spotifyCanvasAutoHide.collectAsStateWithLifecycle()
            val visRow: @Composable (Int, androidx.compose.ui.graphics.vector.ImageVector, Boolean, (Boolean) -> Unit, Array<String>) -> Unit =
                { titleRes, icon, shown, onShown, keys ->
                    val title = stringResource(titleRes)
                    row(title, *keys) {
                        SettingsRow(
                            icon = icon,
                            title = title,
                            trailing = { IosSwitch(checked = shown, onCheckedChange = onShown) },
                            onClick = { onShown(!shown) },
                        )
                    }
                }
            visRow(R.string.vis_volume_bar, Icons.Rounded.VolumeUp, !hideVolumeBar, { AppSettings.setHideVolumeBar(!it) }, arrayOf("volume", "player", "hide"))
            visRow(R.string.vis_lyrics_line, Icons.Rounded.Lyrics, lyricsLine, AppSettings::setLyricsLine, arrayOf("lyrics", "line", "strip", "player", "hide"))
            visRow(R.string.vis_song_status, Icons.Rounded.Visibility, !hideSongStatus, { AppSettings.setHideSongStatus(!it) }, arrayOf("player", "playing from", "played by", "hide"))
            visRow(R.string.vis_status_bar, Icons.Rounded.Fullscreen, !hidePlayerStatusBar, { AppSettings.setHidePlayerStatusBar(!it) }, arrayOf("player", "status bar", "full screen", "immersive", "hide"))
            visRow(R.string.vis_canvas_thumbnail, Icons.Rounded.Album, canvasCover, AppSettings::setCanvasCoverThumbnail, arrayOf("player", "canvas", "cover", "album art", "thumbnail", "artwork"))
            visRow(R.string.vis_canvas_controls, Icons.Rounded.PlayCircle, canvasControls, AppSettings::setCanvasControls, arrayOf("player", "canvas", "controls", "transport", "play", "idle", "hide"))
            visRow(R.string.spotify_canvas_auto_hide, Icons.Rounded.Timer, autoHide, AppSettings::setSpotifyCanvasAutoHide, arrayOf("player", "canvas", "music video", "controls", "auto", "hide", "minimize", "idle"))
            visRow(R.string.vis_queue_history, Icons.Rounded.History, showQueueHistory, AppSettings::setShowQueueHistory, arrayOf("player", "queue", "history", "previously played"))
            visRow(R.string.vis_listen_together, Icons.Rounded.Groups, listenTogetherButton, AppSettings::setShowListenTogetherButton, arrayOf("party", "jam", "listen together", "player"))
            visRow(R.string.vis_nerd_stats, Icons.Rounded.BarChart, nerdStats, AppSettings::setShowNerdStats, arrayOf("debug", "bitrate", "codec", "stats for nerds"))
        }

        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = stringResource(R.string.lyrics_settings)) {
            // Shown whether or not the strip is on: lyrics are still looked
            // up for the lyrics button, from these same third-party services.
            val lyricsBlurTitle = stringResource(R.string.blur_unfocused_lyrics)
            row(lyricsBlurTitle, "lyrics", "blur") {
                SettingsRow(
                    icon = Icons.Rounded.BlurOn,
                    title = lyricsBlurTitle,
                    trailing = {
                        IosSwitch(
                            checked = lyricsBlur,
                            onCheckedChange = AppSettings::setLyricsBlur,
                        )
                    },
                    onClick = { AppSettings.setLyricsBlur(!lyricsBlur) },
                )
            }
            val lyricsStyleTitle = stringResource(R.string.lyrics_style)
            row(lyricsStyleTitle, "lyrics", "word", "pop", "gradient", "karaoke", "highlight", "style") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = lyricsStyleTitle,
                    subtitle = stringResource(R.string.lyrics_style_subtitle),
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.lyrics_style_word_pop),
                        stringResource(R.string.lyrics_style_gradient),
                    ),
                    selectedIndex = if (lyricWordPop) 0 else 1,
                    onSelect = { AppSettings.setLyricWordPop(it == 0) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val lyricsSourcesTitle = stringResource(R.string.lyrics_sources)
            row(lyricsSourcesTitle, "lyrics", "lrclib") {
                SettingsRow(
                    icon = Icons.Rounded.Language,
                    title = lyricsSourcesTitle,
                    trailing = { Chevron() },
                    onClick = onLyricsSources,
                )
            }
            val translationLanguageTitle = stringResource(R.string.translation_language)
            row(translationLanguageTitle, "lyrics", "translate") {
                SettingsRow(
                    icon = Icons.Rounded.Translate,
                    title = translationLanguageTitle,
                    subtitle = if (translationLanguage.isBlank()) {
                        stringResource(R.string.translation_language_subtitle)
                    } else {
                        translationLanguageName(
                            translationLanguage,
                            AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault(),
                        )
                    },
                    trailing = { Chevron() },
                    onClick = onTranslationLanguage,
                )
            }
        }

        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = stringResource(R.string.mini_player_settings)) {
            val miniShapeTitle = stringResource(R.string.mini_player_shape)
            // Google sets its circle but leaves the shape free.
            val miniShapeLocked = quickTheme != null && com.sudhanshu.musicpaglu.data.settings.QuickThemes.heldMiniShape(quickTheme)
            row(miniShapeTitle, "mini player", "rounded", "square", "pill", locked = miniShapeLocked) {
                SettingsRow(icon = Icons.Rounded.CropSquare, title = miniShapeTitle)
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.mini_player_shape_circular),
                        stringResource(R.string.mini_player_shape_squared),
                    ),
                    selectedIndex = MiniPlayerShape.entries.indexOf(miniPlayerShape),
                    onSelect = { CustomizationSettings.setMiniPlayerShape(MiniPlayerShape.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            // Only with the Google quick theme: the bar in the second accent or as usual.
            val miniColorTitle = stringResource(R.string.mini_player_color)
            val googleTheme = activeQuickTheme() == com.sudhanshu.musicpaglu.data.settings.QuickTheme.GOOGLE
            row(miniColorTitle, "mini player", "colour", "color", "accent", "google", shown = googleTheme) {
                val miniColor by CustomizationSettings.miniPlayerColor.collectAsStateWithLifecycle()
                SettingsRow(icon = Icons.Rounded.Palette, title = miniColorTitle)
                SegmentedControl(
                    options = listOf(stringResource(R.string.player_theme_default), stringResource(R.string.glass_tint_accent)),
                    selectedIndex = com.sudhanshu.musicpaglu.data.settings.MiniPlayerColor.entries.indexOf(miniColor),
                    onSelect = { CustomizationSettings.setMiniPlayerColor(com.sudhanshu.musicpaglu.data.settings.MiniPlayerColor.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val miniNextTitle = stringResource(R.string.mini_player_next_button)
            row(miniNextTitle, "mini player", "skip", "next", "button") {
                SettingsRow(
                    // The glyph the mini player itself shows.
                    iconPainter = org.jetbrains.compose.resources.painterResource(
                        com.sudhanshu.musicpaglu.sharedui.resources.Res.drawable.ic_player_next,
                    ),
                    title = miniNextTitle,
                    trailing = {
                        IosSwitch(
                            checked = miniPlayerNextButton,
                            onCheckedChange = CustomizationSettings::setMiniPlayerNextButton,
                        )
                    },
                    onClick = { CustomizationSettings.setMiniPlayerNextButton(!miniPlayerNextButton) },
                )
            }
        }

        // Quick Themes on a card of its own, the rest of Appearance on the next.
        val quickThemesCard = shows(SettingsCategory.APPEARANCE) &&
            SearchableSettingsGroup(search, header = stringResource(R.string.appearance)) {
                val quickThemesTitle = stringResource(R.string.quick_themes)
                row(quickThemesTitle, "preset", "default", "apple", "google", "look") {
                    QuickThemesRow(quickThemesTitle)
                }
            }
        if (shows(SettingsCategory.APPEARANCE)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.appearance),
            topSpacing = QUICK_THEMES_GAP,
            showHeader = !quickThemesCard,
        ) {
            val themeTitle = stringResource(R.string.theme)
            // Default and Apple set System when picked but leave the theme free.
            val themeLocked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freeThemeMode(quickTheme)
            row(themeTitle, "dark mode", "light mode", locked = themeLocked) {
                SettingsRow(icon = Icons.Rounded.Brightness4, title = themeTitle)
                SegmentedControl(
                    options = ThemeMode.entries.map { it.localizedLabel() },
                    selectedIndex = ThemeMode.entries.indexOf(theme),
                    onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            SettingsElasticCapsule(title = "Music Paglu")
            val appIconTitle = stringResource(R.string.app_icon)
            row(appIconTitle, "icon", "launcher", "logo") {
                // Read from the package manager rather than a setting, so it is
                // whatever the launcher is really showing.
                var selectedIcon by remember { mutableStateOf(AppIcon.current(context)) }
                SettingsRow(icon = Icons.Rounded.Apps, title = appIconTitle)
                // Dark icons on the top row, each colour's bright version under
                // it. Both rows scroll together so the pairs stay lined up.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(true, false).forEach { dark ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppIconColor.entries.forEach { color ->
                                val option = AppIcon.of(color, dark)
                                val selected = option == selectedIcon
                                Column(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (option != selectedIcon) {
                                                selectedIcon = option
                                                AppIcon.apply(context, option)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    val tile = Modifier
                                        .size(60.dp)
                                        .then(
                                            if (selected) {
                                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(4.dp)
                                    // An ImageView draws the adaptive icon through the
                                    // device's own mask, the shape the launcher will use.
                                    AndroidView(
                                        factory = { ctx -> android.widget.ImageView(ctx) },
                                        update = { it.setImageResource(option.iconRes) },
                                        modifier = tile,
                                    )
                                    // Colour names once, under the bright row.
                                    if (!dark) {
                                        Text(
                                            text = stringResource(color.labelRes),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (AppIcon.of(color, true) == selectedIcon || selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (AppIcon.of(color, true) == selectedIcon || selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val customAppName by com.sudhanshu.musicpaglu.data.settings.CustomBranding.appName.collectAsStateWithLifecycle()
            val customIconRev by com.sudhanshu.musicpaglu.data.settings.CustomBranding.iconRevision.collectAsStateWithLifecycle()
            var editingAppName by remember(customAppName) { mutableStateOf(customAppName) }
            val galleryIconPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent(),
            ) { uri ->
                if (uri != null) {
                    val saved = com.sudhanshu.musicpaglu.data.settings.CustomBranding.saveCustomIcon(context, uri)
                    if (saved) {
                        Toast.makeText(context, "Custom gallery icon saved", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            row("Custom App Icon & Name", "gallery", "icon", "name", "rename", "shortcut", "branding") {
                val customBmp = remember(customIconRev) {
                    com.sudhanshu.musicpaglu.data.settings.CustomBranding.loadCustomBitmap(context)
                }
                SettingsRow(
                    icon = Icons.Rounded.Image,
                    title = "Choose App Icon from Gallery",
                    subtitle = if (customBmp != null) "Custom gallery icon active · Tap to change" else "Pick any photo from gallery (inbuilt icons above also work)",
                    onClick = { galleryIconPicker.launch("image/*") },
                )
                if (customBmp != null) {
                    SettingsRow(
                        icon = Icons.Rounded.Restore,
                        title = "Reset Gallery Icon",
                        subtitle = "Remove custom gallery image",
                        onClick = {
                            com.sudhanshu.musicpaglu.data.settings.CustomBranding.clearCustomIcon(context)
                            Toast.makeText(context, "Custom gallery icon removed", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = editingAppName,
                        onValueChange = {
                            editingAppName = it
                            com.sudhanshu.musicpaglu.data.settings.CustomBranding.setAppName(context, it)
                        },
                        singleLine = true,
                        label = { Text("Custom App Name") },
                        placeholder = { Text("Music Paglu") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = {
                            val ok = com.sudhanshu.musicpaglu.data.settings.CustomBranding.pinCustomShortcut(context)
                            if (!ok) {
                                Toast.makeText(context, "Home screen shortcut is not supported by this launcher", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Add Custom Icon & Name to Home Screen")
                    }
                }
            }
            // Classic is SF Pro; Allo is a variable face, whose own page opens
            // from a row that slides out below the choice once it is picked.
            val fontTitle = stringResource(R.string.app_font)
            row(fontTitle, "typeface", "allo", "classic", "weight", "roundness", "optical size", "text", locked = quickLocked) {
                val appFont by CustomizationSettings.appFont.collectAsStateWithLifecycle()
                SettingsRow(icon = Icons.Rounded.TextFields, title = fontTitle)
                SegmentedControl(
                    options = listOf(stringResource(R.string.app_font_classic), stringResource(R.string.app_font_allo)),
                    selectedIndex = AppFont.entries.indexOf(appFont),
                    onSelect = { CustomizationSettings.setAppFont(AppFont.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = appFont == AppFont.ALLO,
                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
                ) {
                    SettingsRow(
                        icon = Icons.Rounded.Tune,
                        title = stringResource(R.string.customize_font),
                        trailing = { Chevron() },
                        onClick = onCustomizeFont,
                    )
                }
            }
            // One choice for what the app's bars, menus and cards are made of,
            // in place of the Liquid Glass and "reduce dynamic blur" switches.
            val appStyleTitle = stringResource(R.string.app_style)
            val appStyle = AppStyle.of(liquidGlass && liquidGlassSupported, reduceDynamicBlur)
            row(
                appStyleTitle, "glass", "frost", "solid", "blur", "liquid", "performance",
                locked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freeAppStyle(quickTheme),
            ) {
                SettingsRow(icon = Icons.Rounded.AutoAwesome, title = appStyleTitle)
                val styles = AppStyle.choices(liquidGlassSupported)
                SegmentedControl(
                    options = styles.map {
                        stringResource(
                            when (it) {
                                AppStyle.GLASS -> R.string.app_style_glass
                                AppStyle.FROST -> R.string.app_style_frost
                                AppStyle.SOLID -> R.string.app_style_solid
                            },
                        )
                    },
                    selectedIndex = styles.indexOf(appStyle),
                    onSelect = { AppSettings.setAppStyle(styles[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val adjustGlassTitle = stringResource(R.string.adjust_glass_effect)
            // Slides out with Glass picked, and away for Frost or Solid.
            row(adjustGlassTitle, "glass", "liquid", "tint", "transparency", "blur", shown = appStyle == AppStyle.GLASS) {
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = adjustGlassTitle,
                    enabled = appStyle == AppStyle.GLASS,
                    trailing = { Chevron() },
                    onClick = onLiquidGlassOptions,
                )
            }
            val animatedNavTitle = stringResource(R.string.animated_nav_bar)
            row(animatedNavTitle, "navigation", "bar", "minimize", "shrink", "collapse", "scroll", "mini player") {
                SettingsRow(
                    icon = Icons.Rounded.UnfoldMore,
                    title = animatedNavTitle,
                    trailing = {
                        IosSwitch(
                            checked = !keepNavBarExpanded,
                            onCheckedChange = { CustomizationSettings.setKeepNavBarExpanded(!it) },
                        )
                    },
                    onClick = { CustomizationSettings.setKeepNavBarExpanded(!keepNavBarExpanded) },
                )
            }
            val ambientTitle = stringResource(R.string.ambient_background)
            // Apple sets it off but leaves it free.
            val ambientLocked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freeAmbient(quickTheme)
            row(ambientTitle, "background", "colour", "color", "blobs", "gradient", locked = ambientLocked) {
                SettingsRow(
                    icon = Icons.Rounded.BubbleChart,
                    title = ambientTitle,
                    trailing = {
                        IosSwitch(
                            checked = ambientBackground,
                            onCheckedChange = CustomizationSettings::setAmbientBackground,
                        )
                    },
                    onClick = { CustomizationSettings.setAmbientBackground(!ambientBackground) },
                )
            }
            // Dynamic Color Accent: the app's accent from the playing song, or
            // the colours picked below. Always here: it is the app's accent,
            // not only the coloured background's. Apple leaves it free.
            run {
                val ambientArtTitle = stringResource(R.string.ambient_follows_artwork)
                val dynamicLocked = quickTheme != null && !com.sudhanshu.musicpaglu.data.settings.QuickThemes.freeDynamicAccent(quickTheme)
                row(ambientArtTitle, "background", "album art", "artwork", "colour", "color", "dynamic", "accent", locked = dynamicLocked) {
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = ambientArtTitle,
                        subtitle = stringResource(R.string.ambient_follows_artwork_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = ambientFollowsArtwork,
                                onCheckedChange = CustomizationSettings::setAmbientFollowsArtwork,
                            )
                        },
                        onClick = { CustomizationSettings.setAmbientFollowsArtwork(!ambientFollowsArtwork) },
                    )
                }
                // Dynamic Theme off: the app's two colours, picked by hand. They
                // slide out as it is turned off and away as it is turned on.
                run {
                    val pickedPrimary by CustomizationSettings.appColorPrimary.collectAsStateWithLifecycle()
                    val pickedSecondary by CustomizationSettings.appColorSecondary.collectAsStateWithLifecycle()
                    val primaryTitle = stringResource(R.string.app_color_primary)
                    row(primaryTitle, "background", "colour", "color", "primary", "accent", "theme", shown = !ambientFollowsArtwork) {
                        SettingsRow(icon = Icons.Rounded.Palette, title = primaryTitle)
                        AppColorPicker(
                            picked = pickedPrimary,
                            onPick = { CustomizationSettings.setAppColor(primary = true, argb = it) },
                        )
                    }
                    val secondaryTitle = stringResource(R.string.app_color_secondary)
                    row(secondaryTitle, "background", "colour", "color", "secondary", "accent", "theme", shown = !ambientFollowsArtwork) {
                        SettingsRow(icon = Icons.Rounded.Palette, title = secondaryTitle)
                        AppColorPicker(
                            picked = pickedSecondary,
                            onPick = { CustomizationSettings.setAppColor(primary = false, argb = it) },
                        )
                    }
                }
            }
            // Shown on artists' pages and Home, not in the player.
            val artistSignaturesTitle = stringResource(R.string.artist_signatures)
            row(artistSignaturesTitle, "signature", "artist", "logo") {
                SettingsRow(
                    icon = Icons.Rounded.Draw,
                    title = artistSignaturesTitle,
                    trailing = {
                        IosSwitch(
                            checked = signatureApiEnabled,
                            onCheckedChange = AppSettings::setSignatureApiEnabled,
                        )
                    },
                    onClick = { AppSettings.setSignatureApiEnabled(!signatureApiEnabled) },
                )
            }
            if (signatureApiEnabled) {
                val signatureUrlTitle = stringResource(R.string.artist_signatures_url)
                row(signatureUrlTitle, "signature", "api", "url", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditSignatureApi)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = signatureApiUrl.ifBlank {
                                stringResource(R.string.artist_signatures_unconfigured)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            // Last in Appearance: the holiday touches, each in its own season.
            val seasonalTitle = stringResource(R.string.seasonal_decorations)
            row(seasonalTitle, "seasonal", "holiday", "christmas", "snow", "decorations", "festive") {
                val seasonal by CustomizationSettings.seasonalDecorations.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = Icons.Rounded.AcUnit,
                    title = seasonalTitle,
                    subtitle = stringResource(R.string.seasonal_decorations_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = seasonal,
                            onCheckedChange = CustomizationSettings::setSeasonalDecorations,
                        )
                    },
                    onClick = { CustomizationSettings.setSeasonalDecorations(!seasonal) },
                )
            }
        }

        if (shows(SettingsCategory.LAYOUT)) SearchableSettingsGroup(search, header = stringResource(R.string.layout_settings)) {
            // A tablet or an open foldable only: the pages and the player side
            // by side, or as a phone has them.
            val tabletLayoutTitle = stringResource(R.string.tablet_layout)
            val largeScreen = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600
            row(tabletLayoutTitle, "tablet", "split", "classic", "foldable", "player", "side", shown = largeScreen) {
                val tabletLayout by CustomizationSettings.tabletLayout.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = Icons.Rounded.CropSquare,
                    title = tabletLayoutTitle,
                    subtitle = stringResource(R.string.tablet_layout_subtitle),
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.tablet_layout_split),
                        stringResource(R.string.tablet_layout_classic),
                    ),
                    selectedIndex = com.sudhanshu.musicpaglu.data.settings.TabletLayout.entries.indexOf(tabletLayout),
                    onSelect = { CustomizationSettings.setTabletLayout(com.sudhanshu.musicpaglu.data.settings.TabletLayout.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val speedDialSourceTitle = stringResource(R.string.speed_dial_source)
            val spotifyDialSeedsTitle = stringResource(R.string.spotify_dial_seeds)
            row(
                speedDialSourceTitle, "speed dial", "history", "youtube", "yt music", "official", "recommends", "spotify",
                spotifyDialSeedsTitle, "top",
            ) {
                SettingsRow(icon = Icons.Rounded.CropSquare, title = speedDialSourceTitle)
                val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
                val sources = SpeedDialSource.choices(spotifyToken.isNotBlank())
                SegmentedControl(
                    options = com.sudhanshu.musicpaglu.ui.components.speedDialSourceLabels(sources),
                    selectedIndex = sources.indexOf(speedDialSource.effective(spotifyToken.isNotBlank())),
                    onSelect = { CustomizationSettings.setSpeedDialSource(sources[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
                // The Spotify dial's seeds: the plays here, or the account's top lists.
                if (speedDialSource.effective(spotifyToken.isNotBlank()) == SpeedDialSource.SPOTIFY) {
                    val spotifySeeds by CustomizationSettings.spotifyDialSeeds.collectAsStateWithLifecycle()
                    Text(
                        text = spotifyDialSeedsTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 6.dp),
                    )
                    SegmentedControl(
                        options = com.sudhanshu.musicpaglu.ui.components.spotifyDialSeedLabels(),
                        selectedIndex = spotifySeeds.ordinal,
                        onSelect = {
                            CustomizationSettings.setSpotifyDialSeeds(
                                com.sudhanshu.musicpaglu.data.settings.SpotifyDialSeeds.entries[it],
                            )
                        },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            val speedDialGridTitle = stringResource(R.string.speed_dial_grid)
            row(speedDialGridTitle, "speed dial", "grid", "rows", "tiles") {
                SettingsRow(icon = Icons.Rounded.CropSquare, title = speedDialGridTitle)
                SegmentedControl(
                    options = listOf("3 × 3", "3 × 4"),
                    selectedIndex = speedDialRows - 3,
                    onSelect = { CustomizationSettings.setSpeedDialRows(it + 3) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val playCountsTitle = stringResource(R.string.play_count_source)
            row(playCountsTitle, "play count", "plays", "views", "top songs", "most played", "youtube", "yt music", "spotify") {
                SettingsRow(
                    icon = Icons.Rounded.BarChart,
                    title = playCountsTitle,
                    subtitle = stringResource(R.string.play_count_source_subtitle),
                )
                val playCountSource by com.sudhanshu.musicpaglu.data.settings.DialSettings.playCountSource
                    .collectAsStateWithLifecycle()
                val spotifyToken by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
                val sources = com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.choices(spotifyToken.isNotBlank())
                SegmentedControl(
                    options = sources.map { source ->
                        stringResource(
                            when (source) {
                                com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.OFF -> R.string.off
                                com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.YOUTUBE -> R.string.speed_dial_source_youtube
                                com.sudhanshu.musicpaglu.data.playcount.PlayCountSource.SPOTIFY -> R.string.spotify
                            },
                        )
                    },
                    selectedIndex = sources.indexOf(playCountSource.effective(spotifyToken.isNotBlank())),
                    onSelect = { com.sudhanshu.musicpaglu.data.settings.DialSettings.setPlayCountSource(sources[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val startScreenTitle = stringResource(R.string.start_screen)
            row(startScreenTitle, "default", "open", "launch", "tab") {
                var open by remember { mutableStateOf(false) }
                Box {
                    SettingsRow(
                        icon = Icons.Rounded.Home,
                        title = startScreenTitle,
                        subtitle = stringResource(R.string.start_screen_subtitle),
                        value = startPage.label(),
                        onClick = { open = true },
                    )
                    DropdownMenu(
                        expanded = open,
                        onDismissRequest = { open = false },
                    ) {
                        CustomizationSettings.visibleNavPages(navTabs).forEach { page ->
                            DropdownMenuItem(
                                text = { Text(page.label()) },
                                trailingIcon = if (page == startPage) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null) }
                                } else {
                                    null
                                },
                                onClick = {
                                    CustomizationSettings.setStartPage(page)
                                    open = false
                                },
                            )
                        }
                    }
                }
            }
            val navTabsTitle = stringResource(R.string.nav_bar_tabs)
            row(navTabsTitle, "navigation", "bar", "tabs", "explore", "playlists", "reorder") {
                var editing by remember { mutableStateOf(false) }
                SettingsRow(
                    icon = Icons.Rounded.Dashboard,
                    title = navTabsTitle,
                    subtitle = stringResource(R.string.nav_bar_tabs_subtitle),
                    trailing = { Chevron() },
                    onClick = { editing = true },
                )
                if (editing) {
                    ReorderDialog(
                        title = navTabsTitle,
                        note = stringResource(R.string.nav_bar_tabs_note),
                        items = navTabs,
                        label = { it.label() },
                        onChange = CustomizationSettings::setNavTabs,
                        onDismiss = { editing = false },
                        // At least one tab beside Search stays on.
                        canDisable = { list, _ -> list.count { it.enabled } > 1 },
                    )
                }
            }
            val homeSectionsTitle = stringResource(R.string.home_sections)
            val homeSectionTitles = listOf(
                com.sudhanshu.musicpaglu.data.settings.HomeSection.CATEGORIES to stringResource(R.string.home_section_categories),
                com.sudhanshu.musicpaglu.data.settings.HomeSection.RECENTS to stringResource(R.string.home_section_recents),
                com.sudhanshu.musicpaglu.data.settings.HomeSection.TOP_PICKS to stringResource(R.string.home_section_top_picks),
                com.sudhanshu.musicpaglu.data.settings.HomeSection.MOODS to stringResource(R.string.home_section_moods),
                com.sudhanshu.musicpaglu.data.settings.HomeSection.FEED to stringResource(R.string.home_section_feed),
            )
            row(
                homeSectionsTitle, "home", "sections", "show", "hide", "top picks", "mood", "recents", "chips",
                "categories", "recommendations", *homeSectionTitles.map { it.second }.toTypedArray(),
            ) {
                val hiddenSections by CustomizationSettings.hiddenHomeSections.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = Icons.Rounded.Home,
                    title = homeSectionsTitle,
                    subtitle = stringResource(R.string.home_sections_subtitle),
                )
                homeSectionTitles.forEach { (section, label) ->
                    val shown = section !in hiddenSections
                    SettingsRow(
                        title = label,
                        trailing = {
                            IosSwitch(
                                checked = shown,
                                onCheckedChange = { CustomizationSettings.setHomeSectionShown(section, it) },
                            )
                        },
                        onClick = { CustomizationSettings.setHomeSectionShown(section, !shown) },
                    )
                }
            }
            val cropThumbnailsTitle = stringResource(R.string.crop_thumbnails)
            row(cropThumbnailsTitle, "artwork", "thumbnail", "letterbox", "bars", "fill", "crop") {
                SettingsRow(
                    icon = Icons.Rounded.Crop,
                    title = cropThumbnailsTitle,
                    subtitle = stringResource(R.string.crop_thumbnails_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = cropThumbnails,
                            onCheckedChange = CustomizationSettings::setCropThumbnails,
                        )
                    },
                    onClick = { CustomizationSettings.setCropThumbnails(!cropThumbnails) },
                )
            }
            val hideLikedIconTitle = stringResource(R.string.hide_liked_icon)
            row(hideLikedIconTitle, "like", "liked", "thumb", "thumbs up", "icon", "mark", "library", "hide", "songs") {
                val hideLikedIcon by CustomizationSettings.hideLikedIcon.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = BitChordIcons.HeartFilled,
                    title = hideLikedIconTitle,
                    subtitle = stringResource(R.string.hide_liked_icon_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideLikedIcon,
                            onCheckedChange = CustomizationSettings::setHideLikedIcon,
                        )
                    },
                    onClick = { CustomizationSettings.setHideLikedIcon(!hideLikedIcon) },
                )
            }
            val playlistImageTitle = stringResource(R.string.generate_playlist_image)
            row(playlistImageTitle, "playlist", "image", "cover", "artwork", "collage", "grid", "generate") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = playlistImageTitle,
                    subtitle = stringResource(R.string.generate_playlist_image_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = generatePlaylistImages,
                            onCheckedChange = CustomizationSettings::setGeneratePlaylistImages,
                        )
                    },
                    onClick = { CustomizationSettings.setGeneratePlaylistImages(!generatePlaylistImages) },
                )
            }
            val speedDialsTitle = stringResource(R.string.speed_dials_setting)
            row(speedDialsTitle, "speed dial", "dial", "home", "pages", "snap", "pins", "disable") {
                SettingsRow(
                    icon = Icons.Rounded.Apps,
                    title = speedDialsTitle,
                    trailing = {
                        IosSwitch(
                            checked = speedDials,
                            onCheckedChange = CustomizationSettings::setSpeedDials,
                        )
                    },
                    onClick = { CustomizationSettings.setSpeedDials(!speedDials) },
                )
            }
            // The dials' own settings, only while Home has dials.
            val artistDialTitle = stringResource(R.string.artist_dial)
            if (speedDials) row(artistDialTitle, "artists", "speed dial", "dial", "favorite", "most played") {
                SettingsRow(
                    icon = Icons.Rounded.Person,
                    title = artistDialTitle,
                    trailing = {
                        IosSwitch(
                            checked = artistDial,
                            onCheckedChange = CustomizationSettings::setArtistDial,
                        )
                    },
                    onClick = { CustomizationSettings.setArtistDial(!artistDial) },
                )
            }
            val mixesDialTitle = stringResource(R.string.mixes_dial)
            if (speedDials) row(mixesDialTitle, "mixes", "mix", "speed dial", "dial", "random", "spotify", "swipe") {
                SettingsRow(
                    icon = Icons.Rounded.Shuffle,
                    title = mixesDialTitle,
                    subtitle = stringResource(R.string.mixes_dial_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = mixesDial,
                            onCheckedChange = CustomizationSettings::setMixesDial,
                        )
                    },
                    onClick = { CustomizationSettings.setMixesDial(!mixesDial) },
                )
            }
            val feelingLuckyTitle = stringResource(R.string.feeling_lucky_setting)
            if (speedDials) row(feelingLuckyTitle, "lucky", "random", "dice", "radio", "speed dial", "shuffle") {
                SettingsRow(
                    icon = Icons.Rounded.Casino,
                    title = feelingLuckyTitle,
                    subtitle = stringResource(R.string.feeling_lucky_setting_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = feelingLucky,
                            onCheckedChange = CustomizationSettings::setFeelingLucky,
                        )
                    },
                    onClick = { CustomizationSettings.setFeelingLucky(!feelingLucky) },
                )
                if (feelingLucky) {
                    LuckyDieStyleChoice(Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp))
                }
            }
        }

        if (shows(SettingsCategory.PERFORMANCE)) SearchableSettingsGroup(search, header = stringResource(R.string.performance)) {
            val performanceModeTitle = stringResource(R.string.performance_mode)
            row(performanceModeTitle, "stutter", "lag", "slow", "smooth", "effects", "blur", "glass", "animation", "battery") {
                PerformanceModeRow(performanceModeTitle)
            }
            // Here, next to the mode that sets it: it stops motion in the whole
            // app now, not only the player's background.
            val reduceAnimationTitle = stringResource(R.string.reduce_animation)
            row(reduceAnimationTitle, "motion", "animation", "still", "battery", "smooth") {
                ReduceAnimationRow(reduceAnimationTitle)
            }
            val keepHomeTitle = stringResource(R.string.keep_home)
            row(keepHomeTitle, "home", "memory", "ram", "stutter", "load", "smooth") {
                KeepHomeRow(keepHomeTitle)
            }
            val topBarBlurTitle = stringResource(R.string.top_bar_blur)
            row(topBarBlurTitle, "blur", "progressive", "header", "top bar", "scroll", "stutter", "smooth") {
                TopBarBlurRow(topBarBlurTitle)
            }
            val glassQualityTitle = stringResource(R.string.glass_quality)
            row(glassQualityTitle, "glass", "resolution", "quality", "blur", "stutter", "smooth") {
                GlassQualityRow(glassQualityTitle)
            }
            val glassLayersTitle = stringResource(R.string.glass_extra_layers)
            row(glassLayersTitle, "glass", "layers", "buttons", "blur", "stutter", "smooth") {
                GlassExtraLayersRow(glassLayersTitle)
            }
            val highPerformanceModeTitle = stringResource(R.string.high_performance_mode)
            row(highPerformanceModeTitle, "frame rate", "refresh rate", "hz", "battery", "smooth") {
                HighPerformanceRow(highPerformanceModeTitle, selectedPerformanceRefreshRate)
            }
            if (highPerformanceMode) {
                val refreshRateTitle = stringResource(R.string.refresh_rate)
                row(refreshRateTitle, "hz", "frame rate") {
                    SettingsRow(
                        icon = BitChordIcons.FrameRate,
                        title = refreshRateTitle,
                    )
                    SegmentedControl(
                        options = supportedRefreshRates.map { "$it Hz" },
                        selectedIndex = supportedRefreshRates.indexOf(selectedPerformanceRefreshRate),
                        onSelect = { index ->
                            AppSettings.setPerformanceRefreshRate(supportedRefreshRates[index])
                        },
                        modifier = Modifier.padding(
                            start = TEXT_INSET,
                            end = ROW_INSET,
                            bottom = 14.dp,
                        ),
                    )
                }
            }
            val videoQualityTitle = stringResource(R.string.video_quality)
            val videoQualityNames = mapOf(
                VideoQuality.OFF to stringResource(R.string.off),
                VideoQuality.P480 to stringResource(R.string.video_quality_480),
                VideoQuality.P1080 to stringResource(R.string.video_quality_1080),
                VideoQuality.MAX to stringResource(R.string.video_quality_max),
            )
            row(
                videoQualityTitle, "music video", "canvas", "resolution", "480p", "1080p", "4k", "hd",
                "data", "wifi", "mobile", "off", "cellular",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.Videocam,
                    title = videoQualityTitle,
                )
                VideoQualityChoice(
                    label = stringResource(R.string.video_quality_wifi),
                    choices = VideoQuality.WIFI_CHOICES,
                    names = videoQualityNames,
                    selected = videoQualityWifi,
                    onSelect = {
                        AppSettings.setVideoQualityWifi(it)
                        MusicVideoEngine.onQualitySettingChanged(context)
                    },
                )
                VideoQualityChoice(
                    label = stringResource(R.string.video_quality_mobile),
                    choices = VideoQuality.MOBILE_CHOICES,
                    names = videoQualityNames,
                    selected = videoQualityMobile,
                    onSelect = {
                        AppSettings.setVideoQualityMobile(it)
                        MusicVideoEngine.onQualitySettingChanged(context)
                    },
                )
                if (videoQualityMobile == VideoQuality.OFF) {
                    Text(
                        text = stringResource(R.string.video_quality_mobile_off_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            val staticBackgroundTitle = stringResource(R.string.static_background)
            row(staticBackgroundTitle, "background", "colour", "color", "ambient", "blobs", "animation", "still", "move") {
                StaticBackgroundRow(staticBackgroundTitle)
            }
            val disableHapticsTitle = stringResource(R.string.disable_haptics)
            row(disableHapticsTitle, "haptic", "vibration", "vibrate", "touch feedback", "buzz") {
                DisableHapticsRow(title = disableHapticsTitle)
            }
        }

        if (shows(SettingsCategory.LOCAL_MUSIC)) SearchableSettingsGroup(search, header = stringResource(R.string.local_music)) {
            val localMusicFolderTitle = stringResource(R.string.local_music_folder)
            row(localMusicFolderTitle, "folder", "offline", "files") {
                SettingsRow(
                    icon = Icons.Rounded.Folder,
                    title = localMusicFolderTitle,
                    subtitle = LocalMediaRepository.selectedFolderLabel(localMusicFolderUri)
                        ?: stringResource(R.string.all_audio_folders),
                    onClick = { localMusicFolderPicker.launch(null) },
                )
            }
            if (localMusicFolderUri.isNotBlank()) {
                val useAllAudioFoldersTitle = stringResource(R.string.use_all_audio_folders)
                row(useAllAudioFoldersTitle, "folder") {
                    SettingsRow(
                        icon = Icons.Rounded.LibraryMusic,
                        title = useAllAudioFoldersTitle,
                        subtitle = stringResource(R.string.use_all_audio_folders_subtitle),
                        onClick = { AppSettings.setLocalMusicFolderUri("") },
                    )
                }
            }
            // The scan that finds each file's song on YouTube Music. A tap
            // starts it, and stops it while it runs; it goes on when the
            // listener leaves Settings.
            val matchFilesTitle = stringResource(R.string.match_files)
            row(matchFilesTitle, "match", "scan", "link", "youtube", "likes", "comments") {
                SettingsRow(
                    icon = Icons.Rounded.LibraryMusic,
                    title = matchFilesTitle,
                    subtitle = when {
                        matchScan.running && matchScan.total > 0 ->
                            stringResource(R.string.match_files_progress, matchScan.checked, matchScan.total)
                        matchScan.running -> stringResource(R.string.match_files_subtitle)
                        matchScan.noAccess -> stringResource(R.string.match_files_access)
                        matchScan.failed -> stringResource(R.string.match_files_failed)
                        matchScan.finished && matchScan.total == 0 && matchUnsure.isEmpty() ->
                            stringResource(R.string.match_files_none)
                        matchScan.finished ->
                            stringResource(R.string.match_files_result, matchScan.matched, matchUnsure.size)
                        else -> stringResource(R.string.match_files_subtitle)
                    },
                    trailing = if (matchScan.running) {
                        {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        when {
                            matchScan.running -> LocalMatchScan.stop()
                            // The files are read first: ask for that, and the scan starts when it is given.
                            !LocalMediaRepository.hasStoragePermission(context) -> matchAccess.launch(
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    android.Manifest.permission.READ_MEDIA_AUDIO
                                } else {
                                    android.Manifest.permission.READ_EXTERNAL_STORAGE
                                },
                            )
                            else -> LocalMatchScan.start(context)
                        }
                    },
                )
            }
            if (matchUnsure.isNotEmpty()) {
                val matchReviewTitle = stringResource(R.string.match_review)
                row(matchReviewTitle, "match", "scan", "link", "youtube", "unsure") {
                    SettingsRow(
                        icon = Icons.Rounded.FilterAlt,
                        title = matchReviewTitle,
                        value = matchUnsure.size.toString(),
                        trailing = { Chevron() },
                        onClick = { reviewingMatches = true },
                    )
                }
            }
            val hideDuplicatesTitle = stringResource(R.string.hide_combined_duplicates)
            row(hideDuplicatesTitle, "duplicate", "combined", "library", "all") {
                SettingsRow(
                    icon = Icons.Rounded.FilterAlt,
                    title = hideDuplicatesTitle,
                    // The switch turns hiding on and off; the rest of the row
                    // opens the duplicates it found, to sort out one by one.
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IosSwitch(
                                checked = hideCombinedDuplicates,
                                onCheckedChange = AppSettings::setHideCombinedDuplicates,
                            )
                            Spacer(Modifier.width(6.dp))
                            Chevron()
                        }
                    },
                    onClick = onLibraryDuplicates,
                )
            }
            val filterNonMusicAudioTitle = stringResource(R.string.filter_non_music_audio)
            row(filterNonMusicAudioTitle, "podcast", "recording") {
                SettingsRow(
                    icon = Icons.Rounded.FilterAlt,
                    title = filterNonMusicAudioTitle,
                    subtitle = stringResource(R.string.filter_non_music_audio_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = filterNonMusicAudio,
                            onCheckedChange = AppSettings::setFilterNonMusicAudio,
                        )
                    },
                    onClick = { AppSettings.setFilterNonMusicAudio(!filterNonMusicAudio) },
                )
            }
        }

        val cacheUnlimited = cacheLimitBytes == AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
        // The slider's last stop, one step past the largest fixed size, is
        // "Unlimited" — see [AppSettings.setAudioCacheLimitBytes].
        val cacheLimitMb = if (cacheUnlimited) CACHE_UNLIMITED_STOP_MB else (cacheLimitBytes / (1024 * 1024)).toInt()
        val unlimitedLabel = stringResource(R.string.song_cache_unlimited)
        val cacheLimitLabel = if (cacheUnlimited) unlimitedLabel else formatCacheSize(cacheLimitMb)
        if (shows(SettingsCategory.STORAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.storage)) {
            val showCacheFolderTitle = stringResource(R.string.show_cache_folder)
            row(showCacheFolderTitle, "cache", "cached songs", "library", "folder") {
                SettingsRow(
                    icon = Icons.Rounded.Cached,
                    title = showCacheFolderTitle,
                    subtitle = stringResource(R.string.show_cache_folder_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showCacheFolder,
                            onCheckedChange = AppSettings::setShowCacheFolder,
                        )
                    },
                    onClick = { AppSettings.setShowCacheFolder(!showCacheFolder) },
                )
            }
            val songCacheLimitTitle = stringResource(R.string.song_cache_limit)
            row(songCacheLimitTitle, "cache", "space", "unlimited") {
                SliderRow(
                    icon = Icons.Rounded.Storage,
                    title = songCacheLimitTitle,
                    subtitle = when {
                        cacheUnlimited -> stringResource(R.string.song_cache_unlimited_subtitle)
                        cacheLimitMb > CACHE_WARNING_MB ->
                            stringResource(R.string.song_cache_large_subtitle, cacheLimitLabel)
                        else -> stringResource(R.string.song_cache_limit_subtitle)
                    },
                    value = cacheLimitLabel,
                    // Stops: the default 512 MB, then 5 GB to 50 GB in fives,
                    // then Unlimited.
                    sliderValue = if (cacheUnlimited) {
                        CACHE_STOP_UNLIMITED.toFloat()
                    } else {
                        cacheStopOf(cacheLimitMb).toFloat()
                    },
                    onSliderValue = { value ->
                        val stop = value.roundToInt()
                        AppSettings.setAudioCacheLimitBytes(
                            when {
                                stop >= CACHE_STOP_UNLIMITED -> AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
                                stop <= 0 -> AppSettings.DEFAULT_CACHE_LIMIT_BYTES
                                else -> stop * CACHE_STEP_GB * 1024L * 1024 * 1024
                            },
                        )
                    },
                    valueRange = 0f..CACHE_STOP_UNLIMITED.toFloat(),
                    steps = CACHE_STOP_UNLIMITED - 1,
                )
            }
            val downloadCanvasesTitle = stringResource(R.string.download_canvases)
            row(downloadCanvasesTitle, "canvas", "video", "offline", "downloads") {
                DownloadCanvasesRow(downloadCanvasesTitle)
            }
            val hideFolderArtTitle = stringResource(R.string.hide_folder_art)
            row(hideFolderArtTitle, "google photos", "gallery", "nomedia", "covers", "canvas", "hide") {
                HideFolderArtRow(hideFolderArtTitle)
            }
            val clearSongCacheTitle = stringResource(R.string.clear_song_cache)
            row(clearSongCacheTitle, "cache", "free space") {
                SettingsRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = clearSongCacheTitle,
                    subtitle = stringResource(R.string.clear_song_cache_subtitle),
                    onClick = { confirmClearSongCache = true },
                )
            }
            val clearImageCacheTitle = stringResource(R.string.clear_image_cache)
            row(clearImageCacheTitle, "cache", "artwork", "free space") {
                SettingsRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = clearImageCacheTitle,
                    subtitle = stringResource(R.string.clear_image_cache_subtitle),
                    onClick = {
                        val loader = SingletonImageLoader.get(context)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.image_cache_cleared), Toast.LENGTH_SHORT, ToastGlyph.REMOVED).show()
                    },
                )
            }
            // Last in the section: what everything above adds up to.
            val storageUsageTitle = stringResource(R.string.storage_usage)
            row(storageUsageTitle, "space", "audio", "artwork", "canvas", "video", "size") {
                StorageUsageBar(limitBytes = cacheLimitBytes)
            }
        }

        // The page's own groups first (provider, sync, devices, transfer, backups); see CloudSyncSettings.kt.
        if (shows(SettingsCategory.YOUR_DATA)) CloudSyncGroups(search)
        if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = stringResource(R.string.cloud_sync_data_header)) {
            val wrappedTitle = stringResource(R.string.dial_wrapped)
            row(wrappedTitle, "stats", "history", "wrapped", "replay") {
                SettingsRow(
                    icon = Icons.Rounded.BarChart,
                    title = wrappedTitle,
                    subtitle = stringResource(R.string.wrapped_intro_subtitle),
                    onClick = onOpenWrapped,
                )
            }
            val workOutGenresTitle = stringResource(R.string.work_out_genres)
            row(workOutGenresTitle, "genre", "replay") {
                SettingsRow(
                    icon = Icons.Rounded.LocalOffer,
                    title = workOutGenresTitle,
                    subtitle = if (replayGenres) {
                        stringResource(R.string.replay_genres_enabled_subtitle)
                    } else {
                        stringResource(R.string.replay_genres_disabled_subtitle)
                    },
                    trailing = {
                        IosSwitch(
                            checked = replayGenres,
                            onCheckedChange = AppSettings::setReplayGenres,
                        )
                    },
                    onClick = { AppSettings.setReplayGenres(!replayGenres) },
                )
            }
            val writeSongFixTitle = stringResource(R.string.song_fix_write_to_file)
            row(writeSongFixTitle, "metadata", "tags", "song fix", "cover", "album art", "local", "file") {
                val writeSongFix by AppSettings.writeSongFixToFile.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = Icons.Rounded.SaveAs,
                    title = writeSongFixTitle,
                    subtitleContent = {
                        Text(
                            text = stringResource(R.string.song_fix_write_to_file_detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Said in red and on its own line, because it is the
                        // one thing here that can't be taken back.
                        Text(
                            text = stringResource(R.string.song_fix_write_to_file_warning),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AccentRed,
                        )
                    },
                    trailing = {
                        IosSwitch(
                            checked = writeSongFix,
                            onCheckedChange = AppSettings::setWriteSongFixToFile,
                        )
                    },
                    onClick = { AppSettings.setWriteSongFixToFile(!writeSongFix) },
                )
            }
            row("Include custom addons", "addon", "backup", "export", "url") {
                SettingsRow(
                    icon = Icons.Rounded.Extension,
                    title = "Include custom addons",
                    subtitle = "Export your custom addon server URLs and quality picks in the backup file",
                    trailing = {
                        IosSwitch(
                            checked = includeAddonsInExport,
                            onCheckedChange = { includeAddonsInExport = it },
                        )
                    },
                    onClick = { includeAddonsInExport = !includeAddonsInExport },
                )
            }
            val exportDataTitle = stringResource(R.string.export_data)
            row(exportDataTitle, "backup") {
                SettingsRow(
                    icon = Icons.Rounded.FileUpload,
                    title = exportDataTitle,
                    subtitle = exportStatus ?: stringResource(R.string.export_data_subtitle),
                    onClick = { exportPicker.launch(Backup.suggestedName()) },
                )
            }
            val importDataTitle = stringResource(R.string.import_data)
            row(importDataTitle, "backup", "restore") {
                SettingsRow(
                    icon = Icons.Rounded.FileDownload,
                    title = importDataTitle,
                    subtitle = importStatus ?: stringResource(R.string.import_data_subtitle),
                    onClick = { confirmImport = true },
                )
            }
            // Automatic backup moved up, to Backups: it writes to the sync provider now.
        }

        // No footer: it only restated the stop-on-close row's own subtitle,
        // which sits four rows above it and says the same thing in fewer words.
        if (shows(SettingsCategory.WIDGET)) SearchableSettingsGroup(search, header = stringResource(R.string.widget_settings)) {
            val showControls by com.sudhanshu.musicpaglu.widget.WidgetSettings.showControls.collectAsStateWithLifecycle()
            val showSongName by com.sudhanshu.musicpaglu.widget.WidgetSettings.showSongName.collectAsStateWithLifecycle()
            val showArtist by com.sudhanshu.musicpaglu.widget.WidgetSettings.showArtist.collectAsStateWithLifecycle()
            val textPosition by com.sudhanshu.musicpaglu.widget.WidgetSettings.textPosition.collectAsStateWithLifecycle()
            val iconWhenClosed by com.sudhanshu.musicpaglu.widget.WidgetSettings.iconWhenClosed.collectAsStateWithLifecycle()
            val iconWhenPaused by com.sudhanshu.musicpaglu.widget.WidgetSettings.iconWhenPaused.collectAsStateWithLifecycle()
            val showLogoOverArt by com.sudhanshu.musicpaglu.widget.WidgetSettings.showLogoOverArt.collectAsStateWithLifecycle()
            val logoCorner by com.sudhanshu.musicpaglu.widget.WidgetSettings.logoCorner.collectAsStateWithLifecycle()
            val controlsAccentGradient by com.sudhanshu.musicpaglu.widget.WidgetSettings.controlsAccentGradient.collectAsStateWithLifecycle()
            val widgetSwitch: @Composable (Int, androidx.compose.ui.graphics.vector.ImageVector, Boolean, (Boolean) -> Unit, Array<String>, Int?) -> Unit =
                { titleRes, icon, on, onChange, keys, subtitleRes ->
                    val title = stringResource(titleRes)
                    row(title, "widget", *keys) {
                        SettingsRow(
                            icon = icon,
                            title = title,
                            subtitle = subtitleRes?.let { stringResource(it) },
                            trailing = { IosSwitch(checked = on, onCheckedChange = onChange) },
                            onClick = { onChange(!on) },
                        )
                    }
                }
            // Controls, and under them (while they are on) the accent behind them.
            val controlsTitle = stringResource(R.string.widget_show_controls)
            row(controlsTitle, "widget", "controls", "buttons", "transport", "hide", "gradient", "accent", "color") {
                SettingsRow(
                    icon = Icons.Rounded.PlayCircle,
                    title = controlsTitle,
                    trailing = {
                        IosSwitch(
                            checked = showControls,
                            onCheckedChange = com.sudhanshu.musicpaglu.widget.WidgetSettings::setShowControls,
                        )
                    },
                    onClick = { com.sudhanshu.musicpaglu.widget.WidgetSettings.setShowControls(!showControls) },
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = showControls,
                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
                ) {
                    SettingsRow(
                        icon = Icons.Rounded.Gradient,
                        title = stringResource(R.string.widget_controls_accent_gradient),
                        subtitle = stringResource(R.string.widget_controls_accent_gradient_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = controlsAccentGradient,
                                onCheckedChange = com.sudhanshu.musicpaglu.widget.WidgetSettings::setControlsAccentGradient,
                            )
                        },
                        onClick = {
                            com.sudhanshu.musicpaglu.widget.WidgetSettings.setControlsAccentGradient(!controlsAccentGradient)
                        },
                    )
                }
            }
            widgetSwitch(
                R.string.widget_show_song_name, Icons.Rounded.MusicNote, showSongName,
                com.sudhanshu.musicpaglu.widget.WidgetSettings::setShowSongName, arrayOf("song", "title", "name", "hide"), null,
            )
            widgetSwitch(
                R.string.widget_show_artist, Icons.Rounded.Mic, showArtist,
                com.sudhanshu.musicpaglu.widget.WidgetSettings::setShowArtist, arrayOf("artist", "hide"), null,
            )
            val positionTitle = stringResource(R.string.widget_text_position)
            row(positionTitle, "widget", "song", "artist", "top", "bottom", "text") {
                SettingsRow(icon = Icons.Rounded.VerticalAlignBottom, title = positionTitle)
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.widget_position_bottom),
                        stringResource(R.string.widget_position_top),
                    ),
                    selectedIndex = com.sudhanshu.musicpaglu.widget.WidgetSettings.TextPosition.entries.indexOf(textPosition),
                    onSelect = {
                        com.sudhanshu.musicpaglu.widget.WidgetSettings.setTextPosition(
                            com.sudhanshu.musicpaglu.widget.WidgetSettings.TextPosition.entries[it],
                        )
                    },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val alignTitle = stringResource(R.string.widget_text_alignment)
            val textAlign by com.sudhanshu.musicpaglu.widget.WidgetSettings.textAlign.collectAsStateWithLifecycle()
            row(alignTitle, "widget", "song", "artist", "text", "left", "center", "centre", "right", "align") {
                SettingsRow(icon = Icons.AutoMirrored.Rounded.FormatAlignLeft, title = alignTitle)
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.widget_align_left),
                        stringResource(R.string.widget_align_center),
                        stringResource(R.string.widget_align_right),
                    ),
                    selectedIndex = com.sudhanshu.musicpaglu.widget.WidgetSettings.TextAlign.entries.indexOf(textAlign),
                    onSelect = {
                        com.sudhanshu.musicpaglu.widget.WidgetSettings.setTextAlign(
                            com.sudhanshu.musicpaglu.widget.WidgetSettings.TextAlign.entries[it],
                        )
                    },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            // Dial's 3x4 mark over the cover, and (while on) which corner.
            val logoOverlayTitle = stringResource(R.string.widget_show_logo_over_art)
            row(logoOverlayTitle, "widget", "logo", "mark", "grid", "corner", "gradient", "accent", "art", "album") {
                SettingsRow(
                    icon = Icons.Rounded.Apps,
                    title = logoOverlayTitle,
                    subtitle = stringResource(R.string.widget_show_logo_over_art_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showLogoOverArt,
                            onCheckedChange = com.sudhanshu.musicpaglu.widget.WidgetSettings::setShowLogoOverArt,
                        )
                    },
                    onClick = { com.sudhanshu.musicpaglu.widget.WidgetSettings.setShowLogoOverArt(!showLogoOverArt) },
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLogoOverArt,
                    enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
                ) {
                    Column(
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.widget_logo_corner),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        WidgetLogoCornerPicker(
                            selected = logoCorner,
                            onSelect = com.sudhanshu.musicpaglu.widget.WidgetSettings::setLogoCorner,
                        )
                    }
                }
            }
            widgetSwitch(
                R.string.widget_icon_when_closed, Icons.Rounded.Apps, iconWhenClosed,
                com.sudhanshu.musicpaglu.widget.WidgetSettings::setIconWhenClosed,
                arrayOf("icon", "closed", "2x2", "cover", "app"), R.string.widget_icon_when_closed_subtitle,
            )
            widgetSwitch(
                R.string.widget_icon_when_paused, Icons.Rounded.Apps, iconWhenPaused,
                com.sudhanshu.musicpaglu.widget.WidgetSettings::setIconWhenPaused,
                arrayOf("icon", "paused", "pause", "cover", "app"), R.string.widget_icon_when_paused_subtitle,
            )
        }

        if (shows(SettingsCategory.MISCELLANEOUS)) SearchableSettingsGroup(search, header = stringResource(R.string.miscellaneous)) {
            val hideAiMusicTitle = stringResource(R.string.hide_ai_music)
            row(hideAiMusicTitle, "ai", "artificial", "generated", "suno", "udio", "slop", "filter", "block", "hide") {
                HideAiMusicRow(title = hideAiMusicTitle)
            }
            val dontRepeatSongsTitle = stringResource(R.string.dont_repeat_songs)
            row(dontRepeatSongsTitle, "radio", "suggestions") {
                SettingsRow(
                    icon = Icons.Rounded.History,
                    title = dontRepeatSongsTitle,
                    subtitle = stringResource(R.string.dont_repeat_songs_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = dontRepeatSuggestions,
                            onCheckedChange = AppSettings::setDontRepeatSuggestions,
                        )
                    },
                    onClick = { AppSettings.setDontRepeatSuggestions(!dontRepeatSuggestions) },
                )
            }
            val stopMusicOnCloseTitle = stringResource(R.string.stop_music_on_close)
            row(stopMusicOnCloseTitle, "notification", "background") {
                SettingsRow(
                    icon = Icons.Rounded.MusicOff,
                    title = stopMusicOnCloseTitle,
                    subtitle = stringResource(R.string.stop_music_on_close_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = stopOnTaskRemoved,
                            onCheckedChange = AppSettings::setStopOnTaskRemoved,
                        )
                    },
                    onClick = { AppSettings.setStopOnTaskRemoved(!stopOnTaskRemoved) },
                )
            }
            val syncLikesTitle = stringResource(R.string.sync_likes_to_library)
            row(syncLikesTitle, "likes", "liked", "library", "spotify", "plex", "jellyfin", "sync", "add") {
                SyncLikesToLibraryRow(syncLikesTitle)
            }
        }

        if (shows(SettingsCategory.LANGUAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.language_and_location)) {
            val appLanguageTitle = stringResource(R.string.app_language)
            row(appLanguageTitle, "locale", "translate") {
                val selectedLanguage = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag()
                    ?: Locale.getDefault().toLanguageTag()
                SettingsRow(
                    icon = Icons.Rounded.Language,
                    title = appLanguageTitle,
                    subtitle = stringResource(languageDisplayNameRes(selectedLanguage)),
                    onClick = onAppLanguage,
                )
            }
            val contentCountryTitle = stringResource(R.string.content_country)
            row(contentCountryTitle, "country", "region", "location", "recommendations", "charts") {
                var picking by remember { mutableStateOf(false) }
                SettingsRow(
                    icon = Icons.Rounded.Public,
                    title = contentCountryTitle,
                    subtitle = stringResource(R.string.content_country_subtitle),
                    value = contentCountry.trim().takeIf { it.length == 2 }
                        ?.let { com.sudhanshu.musicpaglu.data.ContentCountry.displayName(it, countryDisplayLocale()) }
                        ?: stringResource(R.string.content_country_automatic),
                    onClick = { picking = true },
                )
                if (picking) {
                    ContentCountryDialog(
                        title = contentCountryTitle,
                        selected = contentCountry,
                        onDismiss = { picking = false },
                    )
                }
            }
        }

        if (shows(SettingsCategory.ADVANCED)) SearchableSettingsGroup(search, header = stringResource(R.string.advanced_options)) {
            val smartAlignmentTitle = stringResource(R.string.smart_version_alignment)
            row(smartAlignmentTitle, "alignment", "sync", "waveform", "video", "audio", "skit", "intro") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = smartAlignmentTitle,
                    subtitle = stringResource(R.string.smart_version_alignment_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = smartVersionAlignment,
                            onCheckedChange = AppSettings::setSmartVersionAlignment,
                        )
                    },
                    onClick = { AppSettings.setSmartVersionAlignment(!smartVersionAlignment) },
                )
            }
            val enableLoggingTitle = stringResource(R.string.enable_logging)
            row(enableLoggingTitle, "log", "debug", "bug", "report", "share") {
                EnableLoggingRow(enableLoggingTitle)
            }
            val hideUserInfoTitle = stringResource(R.string.hide_user_info)
            row(hideUserInfoTitle, "screenshot", "privacy", "profile", "name", "email", "avatar", "photo") {
                SettingsRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = hideUserInfoTitle,
                    subtitle = stringResource(R.string.hide_user_info_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideUserInfo,
                            onCheckedChange = AppSettings::setHideUserInfo,
                        )
                    },
                    onClick = { AppSettings.setHideUserInfo(!hideUserInfo) },
                )
            }
            // Only once the Dial logo at the foot of this page has been
            // tapped ten times; see [SettingsColophon].
            if (developerOptions) {
                val developerOptionsTitle = stringResource(R.string.developer_options)
                row(developerOptionsTitle, "developer", "debug", "test") {
                    DeveloperOptionsRow(developerOptionsTitle)
                }
                val placeholderAccountTitle = stringResource(R.string.developer_placeholder_account)
                row(placeholderAccountTitle, "developer", "account", "guest", "signed out", "sign in") {
                    DeveloperPlaceholderAccountRow(placeholderAccountTitle)
                }
                val developerOnboardingTitle = stringResource(R.string.developer_onboarding)
                row(developerOnboardingTitle, "developer", "tour", "tutorial", "welcome", "first launch") {
                    DeveloperOnboardingRow(developerOnboardingTitle)
                }
                val chipTunerTitle = stringResource(R.string.developer_chip_tuner)
                row(chipTunerTitle, "developer", "chips", "opacity", "frost", "glass", "tune") {
                    val tuning by com.sudhanshu.musicpaglu.ui.player.YtChipTuning.shown.collectAsStateWithLifecycle()
                    SettingsRow(
                        icon = Icons.Rounded.Opacity,
                        title = chipTunerTitle,
                        subtitle = stringResource(R.string.developer_chip_tuner_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = tuning,
                                onCheckedChange = { com.sudhanshu.musicpaglu.ui.player.YtChipTuning.shown.value = it },
                            )
                        },
                        onClick = { com.sudhanshu.musicpaglu.ui.player.YtChipTuning.shown.value = !tuning },
                    )
                }
                val stockSettingsTitle = stringResource(R.string.developer_stock_settings)
                row(stockSettingsTitle, "developer", "default", "reset", "stock") {
                    DeveloperStockSettingsRow(stockSettingsTitle)
                }
            }
        }

        // Read after every group above has had its turn at the query, which is
        // what makes this an accurate "nothing here" rather than a guess.
        if (searching && !search.anyMatch) {
            MessageState(stringResource(R.string.settings_search_empty, searchQuery))
        }

        // The page's colophon, not a setting: it belongs to the whole list,
        // so it goes when the list is narrowed to a few rows.
        if (section == null && searchQuery.isBlank()) {
            SettingsColophon(version = version, onShowUpdate = onShowUpdate)
        }
    }

    picking?.let { target ->
        SlideDownBottomSheet(
            onDismissRequest = { picking = null },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            QualitySheet(
                target = target,
                selected = when (target) {
                    QualityTarget.WIFI -> wifiQuality
                    QualityTarget.CELLULAR -> cellularQuality
                },
                // Writes the one ceiling that was being edited and nothing
                // else. There used to be a `SourceRegistry.applyQualityPreset`
                // call here that flipped the module and JioSaavn switches to
                // match — which meant budgeting *mobile data* switched those
                // sources off while sitting on Wi-Fi, and coming back to Wi-Fi
                // never switched them on again. Which sources a rung consults
                // is now read per stream off the connection in force; see
                // [AudioQuality.permits].
                onSelect = { quality ->
                    when (target) {
                        QualityTarget.WIFI -> AppSettings.setAudioQualityWifi(quality)
                        QualityTarget.CELLULAR -> AppSettings.setAudioQualityCellular(quality)
                    }
                    picking = null
                },
            )
        }
    }

    if (reviewingMatches) {
        SlideDownBottomSheet(
            onDismissRequest = { reviewingMatches = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            com.sudhanshu.musicpaglu.ui.components.MatchReviewSheet(
                onChooseOther = { choosingMatch = it },
                onDone = { reviewingMatches = false },
            )
        }
    }
    choosingMatch?.let { match ->
        SlideDownBottomSheet(
            onDismissRequest = { choosingMatch = null },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            com.sudhanshu.musicpaglu.ui.components.LinkToYouTubeSheet(file = match.file) {
                // A song picked by hand: the scan's doubt about it is over.
                LocalMatchScan.settled(match.key)
                choosingMatch = null
            }
        }
    }

    if (pickingDownloadQuality) {
        SlideDownBottomSheet(
            onDismissRequest = { pickingDownloadQuality = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            DownloadQualitySheet(
                selected = downloadQuality,
                onSelect = { quality ->
                    AppSettings.setDownloadQuality(quality)
                    pickingDownloadQuality = false
                },
            )
        }
    }

    if (pickingDownloadFolderStructure) {
        SlideDownBottomSheet(
            onDismissRequest = { pickingDownloadFolderStructure = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            val haptics = LocalHapticFeedback.current
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.download_folder_structure_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.download_folder_structure_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                AppSettings.DownloadFolderStructure.entries.forEach { mode ->
                    val chosen = mode == downloadFolderStructure
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                AppSettings.setDownloadFolderStructure(mode)
                                pickingDownloadFolderStructure = false
                            }
                            .padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = mode.example.replace("<Folder>", downloadFolderPath.ifEmpty { "" }).replace("//", "/"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (chosen) {
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.selected),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingDownloadLocation) {
        var draftPath by remember(downloadFolderPath) { mutableStateOf(downloadFolderPath) }
        val previewPath = AppSettings.sanitizeDownloadFolderPath(draftPath).let {
            if (it.isEmpty()) "Music" else "Music/$it"
        }
        AlertDialog(
            onDismissRequest = { editingDownloadLocation = false },
            title = { Text(stringResource(R.string.download_location_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.download_location_dialog_hint, previewPath),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draftPath,
                        onValueChange = { draftPath = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.download_location_subfolder_label)) },
                        placeholder = { Text("MusicPaglu") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setDownloadFolderPath(draftPath)
                    editingDownloadLocation = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDownloadLocation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (pickingAutomixPerformance) {
        SlideDownBottomSheet(
            onDismissRequest = { pickingAutomixPerformance = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            AutomixPerformanceSheet(
                selected = automixPerformance,
                onSelect = { mode ->
                    AppSettings.setAutomixPerformanceMode(mode)
                    pickingAutomixPerformance = false
                },
            )
        }
    }

    if (pickingBitPerfect) {
        SlideDownBottomSheet(
            onDismissRequest = { pickingBitPerfect = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            BitPerfectModeSheet(
                selected = bitPerfectMode,
                onSelect = { mode ->
                    pickingBitPerfect = false
                    // Leaving the mode needs no warning; entering it hands
                    // volume to the DAC, at full scale.
                    if (mode == BitPerfectMode.OFF) AppSettings.setBitPerfectMode(mode) else confirmBitPerfect = mode
                },
            )
        }
    }

    confirmBitPerfect?.let { mode ->
        AlertDialog(
            onDismissRequest = { confirmBitPerfect = null },
            title = { Text(stringResource(R.string.bit_perfect_confirm_title)) },
            text = { Text(stringResource(R.string.bit_perfect_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmBitPerfect = null
                    AppSettings.setBitPerfectMode(mode)
                }) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBitPerfect = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (confirmFixedVolume) {
        AlertDialog(
            onDismissRequest = { confirmFixedVolume = false },
            title = { Text(stringResource(R.string.usb_allow_fixed_volume_confirm_title)) },
            text = { Text(stringResource(R.string.usb_allow_fixed_volume_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmFixedVolume = false
                    AppSettings.setUsbAllowFixedVolume(true)
                }) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFixedVolume = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Everything in the Cached songs folder goes with it, so say so first.
    if (confirmClearSongCache) {
        AlertDialog(
            onDismissRequest = { confirmClearSongCache = false },
            title = { Text(stringResource(R.string.clear_song_cache_title)) },
            text = { Text(stringResource(R.string.clear_song_cache_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearSongCache = false
                    AudioCache.clear {
                        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.song_cache_cleared), Toast.LENGTH_SHORT, ToastGlyph.REMOVED).show()
                    }
                }) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSongCache = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Asked before the picker opens rather than after a file is chosen: the
    // thing being confirmed is that this device's own history is about to be
    // thrown away, and that is true whichever file gets picked.
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.import_backup_title)) },
            text = {
                Text(stringResource(R.string.cloud_sync_import_warning))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                }) {
                    Text(stringResource(R.string.choose_file))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showListenBrainzTokenDialog) {
        var tokenInput by remember { mutableStateOf(listenBrainzToken) }
        AlertDialog(
            onDismissRequest = { showListenBrainzTokenDialog = false },
            title = { Text(stringResource(R.string.listenbrainz_token)) },
            text = {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.api_token)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setListenBrainzToken(tokenInput.trim())
                    showListenBrainzTokenDialog = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showListenBrainzTokenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showLastfmLoginDialog) {
        var usernameInput by remember { mutableStateOf("") }
        var passwordInput by remember { mutableStateOf("") }
        var lastfmError by remember { mutableStateOf<String?>(null) }
        var lastfmLoading by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!lastfmLoading) showLastfmLoginDialog = false },
            title = { Text(stringResource(R.string.lastfm_login)) },
            text = {
                Column {
                    if (lastfmError != null) {
                        Text(
                            text = lastfmError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text(stringResource(R.string.username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text(stringResource(R.string.password)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        lastfmLoading = true
                        lastfmError = null
                        scrobbleScope.launch {
                            try {
                                // Use the credentials supplied for this build.
                                LastFM.initialize(
                                    apiKey = AppSettings.lastfmApiKey.value,
                                    secret = AppSettings.lastfmSecret.value,
                                )
                                LastFM.getMobileSession(usernameInput.trim(), passwordInput)
                                    .onSuccess { auth ->
                                        AppSettings.setLastfmSessionKey(auth.session.key)
                                        AppSettings.setLastfmUsername(auth.session.name)
                                        AppSettings.setLastfmEnabled(true)
                                        showLastfmLoginDialog = false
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
                    enabled = !lastfmLoading && usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                ) {
                    Text(stringResource(if (lastfmLoading) R.string.signing_in else R.string.sign_in))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLastfmLoginDialog = false }, enabled = !lastfmLoading) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

}

/** "3 months of listening" — the unit a backup is actually measured in. */
/**
 * The automatic backup controls in Your data: how often, which folder, and a
 * "back up now". The folder is picked through the system tree picker, and the
 * grant is kept so the background worker can write there later.
 */
@Composable
private fun AutoBackupRows(title: String) {
    val context = LocalContext.current
    val frequency by com.sudhanshu.musicpaglu.data.stats.AutoBackup.frequency.collectAsStateWithLifecycle()
    val folder by com.sudhanshu.musicpaglu.data.stats.AutoBackup.folder.collectAsStateWithLifecycle()
    val lastAt by com.sudhanshu.musicpaglu.data.stats.AutoBackup.lastBackupAt.collectAsStateWithLifecycle()
    val lastError by com.sudhanshu.musicpaglu.data.stats.AutoBackup.lastError.collectAsStateWithLifecycle()
    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { picked ->
        if (picked != null) com.sudhanshu.musicpaglu.data.stats.AutoBackup.setFolder(context, picked)
    }
    val frequencies = com.sudhanshu.musicpaglu.data.stats.AutoBackup.Frequency.entries
    SettingsRow(
        icon = Icons.Rounded.Backup,
        title = title,
        subtitle = when {
            lastError != null -> stringResource(R.string.auto_backup_failed, lastError.orEmpty())
            lastAt > 0L -> stringResource(
                R.string.auto_backup_last,
                android.text.format.DateUtils.getRelativeTimeSpanString(lastAt).toString(),
            )
            else -> stringResource(R.string.auto_backup_subtitle)
        },
    )
    SegmentedControl(
        options = listOf(
            stringResource(R.string.auto_backup_off),
            stringResource(R.string.auto_backup_daily),
            stringResource(R.string.auto_backup_weekly),
            stringResource(R.string.auto_backup_monthly),
        ),
        selectedIndex = frequencies.indexOf(frequency),
        onSelect = { index ->
            com.sudhanshu.musicpaglu.data.stats.AutoBackup.setFrequency(context, frequencies[index])
            // A schedule with nowhere to write: ask for the folder straight away.
            if (frequencies[index] != com.sudhanshu.musicpaglu.data.stats.AutoBackup.Frequency.OFF && folder.isEmpty()) {
                folderPicker.launch(null)
            }
        },
        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
    )
    SettingsRow(
        icon = Icons.Rounded.Folder,
        title = stringResource(R.string.auto_backup_folder),
        subtitle = folder.takeIf { it.isNotEmpty() }?.let(::backupFolderLabel)
            ?: stringResource(R.string.auto_backup_folder_none),
        onClick = { folderPicker.launch(folder.takeIf { it.isNotEmpty() }?.let(android.net.Uri::parse)) },
    )
    if (folder.isNotEmpty()) {
        SettingsRow(
            icon = Icons.Rounded.FileUpload,
            title = stringResource(R.string.auto_backup_now),
            subtitle = stringResource(R.string.auto_backup_now_subtitle, com.sudhanshu.musicpaglu.data.stats.AutoBackup.KEEP),
            onClick = {
                com.sudhanshu.musicpaglu.data.stats.AutoBackup.backUpNow(context)
                com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, R.string.auto_backup_started, android.widget.Toast.LENGTH_SHORT, ToastGlyph.SYNC).show()
            },
        )
    }
}

/** "Documents/Backups" out of a tree URI like ".../tree/primary%3ADocuments%2FBackups". */
private fun backupFolderLabel(uri: String): String = runCatching {
    android.provider.DocumentsContract.getTreeDocumentId(android.net.Uri.parse(uri))
        .substringAfter(':')
        .ifEmpty { uri }
}.getOrDefault(uri)

private fun Context.countOfMonths(months: Int): String = if (months == 0) {
    getString(R.string.no_listening_history)
} else {
    resources.getQuantityString(R.plurals.listening_month_count, months, months)
}

/** Which ceiling the open picker is editing. */
private enum class QualityTarget(val icon: ImageVector) {
    WIFI(Icons.Rounded.Wifi),
    CELLULAR(Icons.Rounded.SignalCellularAlt),
}

@Composable
private fun QualityTarget.localizedTitle(): String = stringResource(
    if (this == QualityTarget.WIFI) R.string.wifi else R.string.mobile_data,
)

@Composable
private fun AudioQuality.localizedLabel(): String = stringResource(
    when (this) {
        AudioQuality.LOW -> R.string.low
        AudioQuality.MEDIUM -> R.string.medium
        AudioQuality.HIGH -> R.string.high
        AudioQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun DownloadQuality.localizedLabel(): String = stringResource(
    when (this) {
        DownloadQuality.STANDARD -> R.string.standard
        DownloadQuality.HIGH -> R.string.high
        DownloadQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun ThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
        ThemeMode.VIBRANT -> R.string.theme_vibrant
    },
)

@Composable
private fun AutomixPerformanceMode.localizedLabel(): String = stringResource(
    when (this) {
        AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient
        AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced
        AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance
    },
)

/**
 * Hands the device's own effect panel this app's audio session.
 *
 * Shared with [EqualizerScreen], which offers the same escape hatch a second
 * time next to the equaliser it might be an alternative to.
 */
internal fun openEqualizer(context: Context, sessionId: Int) {
    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(context, context.getString(R.string.no_equalizer), Toast.LENGTH_SHORT, ToastGlyph.ERROR).show()
    }
}

/** Above this, the cache limit slider's subtitle warns rather than reassures. */
private const val CACHE_WARNING_MB = 20 * 1024

/**
 * Where the cache limit slider's "Unlimited" stop sits: one 512MB step past
 * [AppSettings.MAX_CACHE_LIMIT_BYTES], so the fixed sizes keep their positions.
 */
private const val CACHE_UNLIMITED_STOP_MB = 50 * 1024 + 5 * 1024

/** The cache slider's step past its first stop, and the stop that means Unlimited (after 50 GB). */
private const val CACHE_STEP_GB = 5
private const val CACHE_STOP_UNLIMITED = 11

/** The slider stop nearest a limit of [mb]: 0 for the default, then one per 5 GB. */
private fun cacheStopOf(mb: Int): Int =
    if (mb <= AppSettings.DEFAULT_CACHE_LIMIT_BYTES / (1024 * 1024)) {
        0
    } else {
        (mb / (CACHE_STEP_GB * 1024f)).roundToInt().coerceIn(1, CACHE_STOP_UNLIMITED - 1)
    }

/** "512 MB", "2 GB", "2.5 GB" — whichever reads more naturally at that size. */
private fun formatCacheSize(mb: Int): String {
    if (mb < 1024) return "$mb MB"
    val gb = mb / 1024f
    return if (gb == gb.toInt().toFloat()) "${gb.toInt()} GB" else "%.1f GB".format(Locale.ROOT, gb)
}

/** Who you're signed in as, straight from YouTube Music's account menu. */
@Composable
internal fun AccountCard(
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onClick: (() -> Unit)? = null,
    /** Sits inside a [SettingsGroup] that already supplies the card, so draws none of its own. */
    grouped: Boolean = false,
    /** The account's plan, shown as a [PlanBadge] after the name; nothing when null. */
    plan: AccountPlan? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (grouped) {
                    Modifier
                } else {
                    Modifier
                        .padding(horizontal = GROUP_INSET)
                        .clip(GroupShape)
                        .background(frostedSurfaceColor(MaterialTheme.colorScheme.surfaceVariant))
                },
            )
            .then(
                when {
                    signedIn && onClick != null -> Modifier.clickable(onClick = onClick)
                    !signedIn -> Modifier.clickable(onClick = onSignIn)
                    else -> Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account?.thumbnailUrl != null) {
            AsyncImage(
                model = account.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(CircleShape).thumbnailBorder(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = account?.name
                        ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (signedIn) PlanBadge(plan, Modifier.padding(start = 10.dp))
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = account?.email?.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        if (signedIn) R.string.youtube_music_account else R.string.tap_to_sign_in_google,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!signedIn) {
            Spacer(Modifier.width(8.dp))
            Chevron()
        }
    }
}

/** The quality options for one connection, with what each costs in data. */
@Composable
private fun QualitySheet(
    target: QualityTarget,
    selected: AudioQuality,
    onSelect: (AudioQuality) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = target.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.audio_quality),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(
                        R.string.audio_quality_connection,
                        target.localizedTitle().lowercase(Locale.getDefault()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        // Best first — the option most people want shouldn't be last.
        AudioQuality.entries.reversed().forEach { quality ->
            val chosen = quality == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(quality)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = quality.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.quality_hourly, quality.detail, quality.hourly),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** CPU budget picker for the background models that prepare Automix. */
@Composable
private fun AutomixPerformanceSheet(
    selected: AutomixPerformanceMode,
    onSelect: (AutomixPerformanceMode) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.automix_performance),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.automix_performance_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        AutomixPerformanceMode.entries.forEach { mode ->
            val chosen = mode == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(mode)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = mode.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(
                            when (mode) {
                                AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient_subtitle
                                AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced_subtitle
                                AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance_subtitle
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * A setting the bit-perfect output bypasses, faded and closed to touch while
 * that output is ready. With the mode on but its DAC unplugged the setting
 * works, and looks it.
 *
 * Only the touches that would change something are taken, so the page still
 * scrolls when a swipe starts on one of these rows: the press and the
 * release (no ripple, no click, no switch flip) and a sideways drag (no
 * slider). A vertical drag is left alone, and the list's scrolling still
 * starts from a press that was taken, so it scrolls as from any other row.
 */
@Composable
private fun BypassedByBitPerfect(bypassed: Boolean, content: @Composable () -> Unit) {
    val alpha by animateFloatAsState(if (bypassed) 0.38f else 1f, label = "bypassed")
    Box(
        Modifier
            .alpha(alpha)
            .then(
                if (bypassed) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                            var sideways: Boolean? = null
                            var travel = Offset.Zero
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { change ->
                                    when {
                                        change.changedToUpIgnoreConsumed() -> change.consume()
                                        change.positionChanged() -> {
                                            travel += change.positionChange()
                                            if (sideways == null && travel.getDistance() > viewConfiguration.touchSlop / 2) {
                                                sideways = abs(travel.x) > abs(travel.y)
                                            }
                                            if (sideways == true) change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}

@Composable
private fun BitPerfectMode.localizedLabel(): String = stringResource(
    when (this) {
        BitPerfectMode.OFF -> R.string.off
        BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android
        BitPerfectMode.DAP_EXCLUSIVE -> R.string.bit_perfect_mode_dap_exclusive
        BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct
    },
)

/** Whether this phone can use [this] at all, independent of what is plugged in. */
private val BitPerfectMode.isSupported: Boolean
    get() = when (this) {
        BitPerfectMode.OFF -> true
        BitPerfectMode.USB_ANDROID -> Build.VERSION.SDK_INT >= 34
        BitPerfectMode.DAP_EXCLUSIVE -> Build.VERSION.SDK_INT >= 27
        BitPerfectMode.USB_DIRECT -> true
    }

@Composable
private fun BitPerfectMode.description(): String = stringResource(
    when {
        this == BitPerfectMode.USB_ANDROID && !isSupported -> R.string.bit_perfect_requires_android_14
        this == BitPerfectMode.DAP_EXCLUSIVE && !isSupported -> R.string.bit_perfect_requires_android_8_1
        this == BitPerfectMode.OFF -> R.string.bit_perfect_mode_off_subtitle
        this == BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android_subtitle
        this == BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct_subtitle
        else -> R.string.bit_perfect_mode_dap_exclusive_subtitle
    },
)

/**
 * What the exclusive output is doing now, rather than what was asked of it:
 * a mode can be on while the playing track still goes through the mixer.
 */
@Composable
private fun bitPerfectSubtitle(mode: BitPerfectMode, status: BitPerfectOutput.Status): String = when {
    mode == BitPerfectMode.OFF || !mode.isSupported -> mode.description()
    status.active && status.dacLimited -> stringResource(
        R.string.bit_perfect_status_dac_limited,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.active && !status.exact -> stringResource(
        R.string.bit_perfect_status_inexact,
        status.deviceName.orEmpty(),
    )
    status.active -> stringResource(
        R.string.bit_perfect_status_active,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.fallbackReason != null -> stringResource(R.string.bit_perfect_status_unavailable, status.fallbackReason)
    else -> stringResource(R.string.bit_perfect_status_waiting)
}

@Composable
private fun BitPerfectModeSheet(
    selected: BitPerfectMode,
    onSelect: (BitPerfectMode) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Usb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.bit_perfect_output),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.bit_perfect_sheet_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        BitPerfectMode.entries.forEach { mode ->
            val chosen = mode == selected
            val supported = mode.isSupported
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = supported) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(mode)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = mode.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (supported) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        text = mode.description(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * Liquid Glass's look: how see-through it is, the colour in it, how dark that
 * is and how much it blurs. Shown in a glass drawer of its own, so every change
 * shows on the drawer as it is made.
 */
@Composable
internal fun LiquidGlassOptions() {
    val haptics = LocalHapticFeedback.current
    val clearStyle by CustomizationSettings.clearGlassStyle.collectAsStateWithLifecycle()
    // Each theme keeps a set of options of its own. The drawer opens on the
    // theme in use, whose changes show on the drawer as they are made; the
    // other theme's can be set from here too, to be seen once it is switched to.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    var editDark by rememberSaveable { mutableStateOf(darkTheme) }
    // Classic and New keep a set of options each as well; the sliders show
    // the picked style's, and the reset puts back that style's, for the
    // theme being edited.
    val options = CustomizationSettings.glassOptions(clear = clearStyle, dark = editDark)
    val tint by options.tint.collectAsStateWithLifecycle()
    val transparency by options.transparency.collectAsStateWithLifecycle()
    val darkness by options.darkness.collectAsStateWithLifecycle()
    val blur by options.blur.collectAsStateWithLifecycle()
    val saturation by options.saturation.collectAsStateWithLifecycle()
    val setTint: (GlassTint) -> Unit = {
        if (clearStyle) CustomizationSettings.setClearGlassTint(it, editDark) else CustomizationSettings.setGlassTint(it, editDark)
    }
    val setTransparency: (Float) -> Unit = {
        if (clearStyle) {
            CustomizationSettings.setClearGlassTransparency(it, editDark)
        } else {
            CustomizationSettings.setGlassTransparency(it, editDark)
        }
    }
    val setDarkness: (Float) -> Unit = {
        if (clearStyle) {
            CustomizationSettings.setClearGlassTintDarkness(it, editDark)
        } else {
            CustomizationSettings.setGlassTintDarkness(it, editDark)
        }
    }
    val setBlur: (Float) -> Unit = {
        if (clearStyle) CustomizationSettings.setClearGlassBlur(it, editDark) else CustomizationSettings.setGlassBlur(it, editDark)
    }
    val setSaturation: (Float) -> Unit = {
        if (clearStyle) {
            CustomizationSettings.setClearGlassSaturation(it, editDark)
        } else {
            CustomizationSettings.setGlassSaturation(it, editDark)
        }
    }
    val isDefault = if (clearStyle) {
        tint == (
            if (editDark) {
                CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT
            } else {
                CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT_LIGHT
            }
            ) &&
            darkness == (
                if (editDark) {
                    CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT_DARKNESS
                } else {
                    CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT
                }
                ) &&
            transparency == CustomizationSettings.DEFAULT_CLEAR_GLASS_TRANSPARENCY &&
            saturation == CustomizationSettings.DEFAULT_CLEAR_GLASS_SATURATION &&
            blur == CustomizationSettings.DEFAULT_CLEAR_GLASS_BLUR
    } else {
        tint == GlassTint.themeNeutral(editDark) &&
            darkness == (
                if (editDark) {
                    CustomizationSettings.DEFAULT_GLASS_TINT_DARKNESS
                } else {
                    CustomizationSettings.DEFAULT_GLASS_TINT_DARKNESS_LIGHT
                }
                ) &&
            transparency == CustomizationSettings.DEFAULT_GLASS_TRANSPARENCY &&
            saturation == CustomizationSettings.DEFAULT_GLASS_SATURATION &&
            blur == CustomizationSettings.DEFAULT_GLASS_BLUR
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.liquid_glass),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        // Classic is the frosted glass; New is the clear style in ClearLiquidGlass.kt.
        Row(
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Text(
                text = stringResource(R.string.glass_style),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
        SegmentedControl(
            options = listOf(
                stringResource(R.string.glass_style_classic),
                stringResource(R.string.glass_style_new),
            ),
            selectedIndex = if (clearStyle) 1 else 0,
            onSelect = { CustomizationSettings.setClearGlassStyle(it == 1) },
            glass = true,
            modifier = Modifier.padding(
                start = ROW_INSET + ICON_SIZE + ICON_GAP,
                end = ROW_INSET,
                bottom = 12.dp,
            ),
        )
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        // Which theme's options the rows below are: each theme has its own.
        Row(
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Contrast,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.glass_options_theme),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                // Only while the other theme's are being set: nothing on screen moves then.
                if (editDark != darkTheme) {
                    Text(
                        text = stringResource(
                            if (editDark) R.string.glass_options_theme_dark_note else R.string.glass_options_theme_light_note,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        SegmentedControl(
            options = listOf(
                stringResource(R.string.glass_options_theme_dark),
                stringResource(R.string.glass_options_theme_light),
            ),
            selectedIndex = if (editDark) 0 else 1,
            onSelect = { editDark = it == 0 },
            glass = true,
            modifier = Modifier.padding(
                start = ROW_INSET + ICON_SIZE + ICON_GAP,
                end = ROW_INSET,
                bottom = 12.dp,
            ),
        )
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        SliderRow(
            icon = Icons.Rounded.Opacity,
            title = stringResource(R.string.glass_transparency),
            value = "${(transparency * 100).roundToInt()}%",
            sliderValue = transparency,
            onSliderValue = { setTransparency((it * 20).roundToInt() / 20f) },
            valueRange = 0f..1f,
            steps = 19,
        )
        SliderRow(
            icon = Icons.Rounded.BlurOn,
            title = stringResource(R.string.glass_blur),
            value = if (blur == 0f) stringResource(R.string.off) else "${blur.roundToInt()} dp",
            sliderValue = blur,
            onSliderValue = { setBlur(it.roundToInt().toFloat()) },
            valueRange = 0f..CustomizationSettings.MAX_GLASS_BLUR,
            steps = CustomizationSettings.MAX_GLASS_BLUR.toInt() - 1,
        )
        // 100% leaves what is behind the glass its own colour; Classic
        // ships at 150%, lifting it as Apple's does, New at 110%.
        SliderRow(
            icon = Icons.Rounded.InvertColors,
            title = stringResource(R.string.glass_saturation),
            value = "${(saturation * 100).roundToInt()}%",
            sliderValue = saturation,
            onSliderValue = { setSaturation((it * 10).roundToInt() / 10f) },
            valueRange = 0f..CustomizationSettings.MAX_GLASS_SATURATION,
            steps = (CustomizationSettings.MAX_GLASS_SATURATION * 10).toInt() - 1,
        )
        Row(
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Text(
                text = stringResource(R.string.glass_tint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = ROW_INSET + ICON_SIZE + ICON_GAP, end = ROW_INSET, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassTint.entries.forEach { option ->
                val chosen = option == tint
                val label = stringResource(option.labelRes())
                // The playing song's swatch is first, a rainbow with a note in
                // it: its colour changes from one song to the next.
                val song = option == GlassTint.SONG
                val swatch = option.color() ?: MaterialTheme.colorScheme.surfaceVariant
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .then(
                            if (song) {
                                Modifier.background(SONG_TINT_SWATCH, CircleShape)
                            } else {
                                Modifier.background(swatch, CircleShape)
                            },
                        )
                        .border(
                            width = if (chosen) 2.dp else 0.5.dp,
                            color = if (chosen) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .clickable(onClickLabel = label) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            setTint(option)
                        }
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    if (song) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    } else if (chosen) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (swatch.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        SliderRow(
            icon = Icons.Rounded.Contrast,
            title = stringResource(R.string.glass_tint_darkness),
            value = "${(darkness * 100).roundToInt()}%",
            sliderValue = darkness,
            onSliderValue = { setDarkness((it * 20).roundToInt() / 20f) },
            valueRange = 0f..1f,
            steps = 19,
        )
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        DestructiveRow(
            label = stringResource(R.string.reset_to_default),
            enabled = !isDefault,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (clearStyle) {
                    CustomizationSettings.resetClearGlassOptions(editDark)
                } else {
                    CustomizationSettings.resetGlassOptions(editDark)
                }
            },
        )
    }
}

/** The colours offered for the app's own two: the app's red first, then round the wheel. */
private val APP_COLOR_CHOICES = listOf(
    0xFFF9263E, 0xFFFF6B35, 0xFFFF9F0A, 0xFFFFD60A, 0xFF34C759, 0xFF00C7BE,
    0xFF32ADE6, 0xFF0A84FF, 0xFF5E5CE6, 0xFFBF5AF2, 0xFFFF375F, 0xFF8E8E93,
).map { it.toInt() }

/**
 * One of the app's colours, picked by hand: "Default" (the app's own), a row
 * of ready colours, and a slider through every hue for one that is not there.
 */
@Composable
private fun AppColorPicker(picked: Int?, onPick: (Int?) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = ROW_INSET, end = ROW_INSET, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The app's own colour.
        val defaultRing by androidx.compose.animation.animateColorAsState(
            if (picked == null) MaterialTheme.colorScheme.onBackground else Color.Transparent,
            label = "appColorDefaultRing",
        )
        Box(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .border(2.dp, defaultRing, RoundedCornerShape(17.dp))
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f))
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPick(null)
                }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.app_color_default),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        APP_COLOR_CHOICES.forEach { choice ->
            val ring by androidx.compose.animation.animateColorAsState(
                if (picked == choice) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                label = "appColorRing",
            )
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(2.dp, ring, CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(choice))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPick(choice)
                    },
            )
        }
    }
    // Any hue: the slider's own track shows them, and the thumb is where the pick is.
    val hsv = remember(picked) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(picked ?: APP_COLOR_CHOICES.first(), it) }
    }
    var hue by remember(picked) { mutableFloatStateOf(hsv[0]) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp)
            .height(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        (0..12).map { Color.hsv(it * 30f % 360f, 0.85f, 0.95f) },
                    ),
                ),
        )
        androidx.compose.material3.Slider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = {
                onPick(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.85f, 0.95f)))
            },
            valueRange = 0f..359f,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Color.hsv(hue, 0.85f, 0.95f),
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
            ),
        )
    }
}

/** The "Match the playing song" swatch: a rainbow from the middle out. */
private val SONG_TINT_SWATCH = Brush.radialGradient(
    0f to Color(0xFFFF3B30),
    0.2f to Color(0xFFFF9500),
    0.38f to Color(0xFFFFCC00),
    0.56f to Color(0xFF34C759),
    0.74f to Color(0xFF007AFF),
    0.88f to Color(0xFF5856D6),
    1f to Color(0xFFAF52DE),
)

private fun GlassTint.labelRes(): Int = when (this) {
    GlassTint.WHITE -> R.string.glass_tint_white
    GlassTint.SONG -> R.string.glass_tint_song
    GlassTint.BLUE -> R.string.glass_tint_blue
    GlassTint.PURPLE -> R.string.glass_tint_purple
    GlassTint.PINK -> R.string.glass_tint_pink
    GlassTint.ORANGE -> R.string.glass_tint_orange
    GlassTint.GREEN -> R.string.glass_tint_green
    GlassTint.BLACK -> R.string.glass_tint_black
}

/**
 * What to keep when a track is saved, with what each rung costs on disk.
 *
 * Priced per track rather than per hour, the way [QualitySheet] is. That sheet
 * is answering "what will listening cost me this hour", because a stream is
 * spent again on every replay; this one is answering "what will keeping this
 * cost me", and the answer is charged once. Same widget, different question, so
 * the numbers beside the options are in different units on purpose.
 */
@Composable
private fun DownloadQualitySheet(
    selected: DownloadQuality,
    onSelect: (DownloadQuality) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.download_quality),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.download_quality_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        // Best first, matching [QualitySheet] — and here the best rung is also
        // the default, so the checkmark starts where the eye does.
        DownloadQuality.entries.reversed().forEach { quality ->
            val chosen = quality == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(quality)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = quality.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.quality_per_track, quality.detail, quality.perTrack),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

// ---- Building blocks --------------------------------------------------------

// ---- Pages ------------------------------------------------------------------

/**
 * The groups of Settings that are pages of their own, in the order the main
 * page lists them. Account, Listen Together and Audio quality aren't here:
 * they stay on the main page, where they always were.
 */
enum class SettingsCategory(@param:StringRes val title: Int) {
    DOWNLOADS(R.string.downloads),
    PLAYBACK(R.string.playback),
    SPONSORBLOCK(R.string.sponsorblock),
    PLAYER(R.string.player_settings),
    APPEARANCE(R.string.appearance),
    LAYOUT(R.string.layout_settings),
    PERFORMANCE(R.string.performance),
    LOCAL_MUSIC(R.string.local_music),
    STORAGE(R.string.storage),
    /** Cloud Sync and Backup, once "Your Data": opened from the first group, not listed. */
    YOUR_DATA(R.string.cloud_sync_title),
    WIDGET(R.string.widget_settings),
    MISCELLANEOUS(R.string.miscellaneous),
    LANGUAGE(R.string.language_and_location),
    ADVANCED(R.string.advanced_options),
    ;

    val icon: ImageVector
        get() = when (this) {
            DOWNLOADS -> Icons.Rounded.Download
            PLAYBACK -> Icons.Rounded.PlayCircleOutline
            SPONSORBLOCK -> Icons.Rounded.FastForward
            PLAYER -> Icons.Rounded.Album
            APPEARANCE -> Icons.Rounded.Palette
            WIDGET -> Icons.Rounded.Widgets
            LAYOUT -> Icons.Rounded.Dashboard
            PERFORMANCE -> Icons.Rounded.Speed
            LOCAL_MUSIC -> Icons.Rounded.LibraryMusic
            STORAGE -> Icons.Rounded.Storage
            YOUR_DATA -> Icons.Rounded.CloudSync
            MISCELLANEOUS -> Icons.Rounded.MoreHoriz
            LANGUAGE -> Icons.Rounded.Language
            ADVANCED -> Icons.Rounded.Build
        }
}

/** Listen Together's row: the party's code and members when in one. */
@Composable
private fun ListenTogetherRow(title: String, party: ListenTogether.State, onClick: () -> Unit) {
    SettingsRow(
        icon = Icons.Rounded.Groups,
        title = title,
        // Only while in a party: its code. No description otherwise.
        subtitle = party.code?.let {
            stringResource(R.string.listen_together_in_party, it)
        },
        badge = party.members.size.takeIf { party.inParty && it > 1 }?.toString(),
        onClick = onClick,
    )
}

/** The main page's list of categories: a glyph and a name each, and a chevron into it. */
@Composable
private fun SettingsCategoryList(
    onOpen: (SettingsCategory) -> Unit,
    selected: SettingsCategory? = null,
    listenTogether: @Composable () -> Unit = {},
) {
    SettingsGroup {
        SettingsCategory.entries.forEachIndexed { index, category ->
            if (index > 0) RowDivider()
            if (category == SettingsCategory.YOUR_DATA) {
                listenTogether()
                return@forEachIndexed
            }
            // The category open beside the list, in two panes, is marked.
            val mark by androidx.compose.animation.animateColorAsState(
                targetValue = if (category == selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    Color.Transparent
                },
                label = "settingsCategoryMark",
            )
            Box(Modifier.background(mark)) {
                SettingsRow(
                    icon = category.icon,
                    title = stringResource(category.title),
                    onClick = { onOpen(category) },
                )
            }
        }
    }
}

internal val GroupShape = RoundedCornerShape(14.dp)
internal val GROUP_INSET = 16.dp
internal val ROW_INSET = 16.dp
internal val ICON_SIZE = 22.dp
internal val ICON_GAP = 14.dp

/** Where a row's text starts — dividers are inset to match, as on iOS. */
internal val TEXT_INSET = ROW_INSET + ICON_SIZE + ICON_GAP


/**
 * What is typed into the field under the Settings title, and whether anything
 * on the screen has answered to it.
 *
 * A blank query matches everything, so the screen with the field untouched is
 * the screen as it was before there was a field. Rows ask [matches] as they
 * are composed; the empty state at the foot of the list reads [anyMatch] after
 * every group has had its turn, which is why this is made fresh on each pass
 * rather than remembered.
 */
internal class SettingsSearch(query: String) {
    // Trimmed, because a trailing space is a typo rather than a search for
    // something ending in one — and on a phone keyboard it is one keystroke
    // away from every word typed.
    private val needle = query.trim()

    var anyMatch = false
        private set

    fun matches(vararg keywords: String?): Boolean {
        val hit = needle.isEmpty() ||
            keywords.any { it?.contains(needle, ignoreCase = true) == true }
        if (hit) anyMatch = true
        return hit
    }
}

/** Collects the rows of one group that survived the search. */
internal class SettingsGroupScope(
    private val search: SettingsSearch,
    private val header: String?,
) {
    /** [shown]: null for a row that is simply there; else it slides out and away with it (see [SettingsSlide]). */
    class Entry(val divided: Boolean, val shown: Boolean?, val locked: Boolean, val content: @Composable () -> Unit)

    val entries = mutableListOf<Entry>()

    /**
     * One searchable setting. [keywords] is everything somebody might type
     * looking for it: its title at least, plus whatever its subtitle or the
     * controls under it say that the title doesn't — "Spotify", say, for the
     * canvas link that lives under Animated cover art.
     *
     * [divided] is false for the rows drawn as part of the row above them
     * rather than as settings in their own right, so they keep hugging their
     * parent when both survive the filter.
     */
    fun row(
        vararg keywords: String?,
        divided: Boolean = true,
        /** Given, the row (with its divider) slides out while true and away while false. */
        shown: Boolean? = null,
        /** A setting the picked Quick Theme decides: greyed and not to be changed (see [QuickThemeLock]). */
        locked: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        // The header counts for every row beneath it: searching "playback"
        // should turn up the playback group entire, not nothing at all.
        if (search.matches(header, *keywords)) entries += Entry(divided, shown, locked, content)
    }
}

/**
 * A [SettingsGroup] whose rows are filtered by the search field, and which
 * takes itself off the screen when none of them are left. Dividers fall
 * between the rows that survived rather than around the gaps left by the ones
 * that didn't, so a filtered card is indistinguishable from a hand-written one.
 *
 * Inline so [content] is not a restartable lambda of its own. It only collects
 * rows into [SettingsGroupScope.entries], and drawing them happens here: as its
 * own recompose scope, a setting it reads — Automix hiding the crossfade
 * slider, say — re-ran it alone, filling a list nothing redrew, and the row
 * only came or went whenever something else recomposed the screen.
 */
@Composable
internal inline fun SearchableSettingsGroup(
    search: SettingsSearch,
    header: String? = null,
    footer: String? = null,
    topSpacing: Dp = 26.dp,
    /** False for a card that goes on under the one above it: its [header] is searched but not drawn. */
    showHeader: Boolean = true,
    content: @Composable SettingsGroupScope.() -> Unit,
): Boolean {
    val scope = SettingsGroupScope(search, header)
    scope.content()
    if (scope.entries.isEmpty()) return false
    SettingsGroup(header = header.takeIf { showHeader }, footer = footer, topSpacing = topSpacing) {
        scope.entries.forEachIndexed { index, entry ->
            val drawn: @Composable () -> Unit = {
                when {
                    index > 0 && entry.divided -> RowDivider()
                    // An undivided row is drawn tight to the top because something
                    // it belongs to is usually above it. Filtered down to itself it
                    // has nothing to sit under, so it is given that room back.
                    index == 0 && !entry.divided -> Spacer(Modifier.height(10.dp))
                }
                QuickThemeLock(entry.locked) { entry.content() }
            }
            val shown = entry.shown
            if (shown == null) drawn() else SettingsSlide(visible = shown) { Column { drawn() } }
        }
    }
    return true
}

/** The room between the Quick Themes card and the rest of Appearance. */
private val QUICK_THEMES_GAP = 16.dp

/**
 * One inset card of rows, with an uppercase header above and an optional
 * plain-language [footer] below. Rows are separated by [RowDivider].
 */
@Composable
internal fun SettingsGroup(
    header: String? = null,
    footer: String? = null,
    /** Room above the card, where there is no [header] to provide it. */
    topSpacing: Dp = 26.dp,
    /** A small chip after the [header], such as [BetaChip] for a feature in beta. */
    headerBadge: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (header != null) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET,
                top = 26.dp,
                bottom = 8.dp,
            ),
        ) {
            Text(
                text = header.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (headerBadge != null) {
                Spacer(Modifier.width(8.dp))
                headerBadge()
            }
        }
    } else {
        Spacer(Modifier.height(topSpacing))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(GroupShape)
            .background(frostedSurfaceColor(MaterialTheme.colorScheme.surfaceVariant)),
    ) {
        content()
    }
    if (footer != null) {
        Text(
            text = footer,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET + 4.dp,
                top = 8.dp,
            ),
        )
    }
}

/**
 * Between two rows of a group: nothing, as in the lists of songs. The rows
 * were split by a hairline; every settings screen calls this, so they all
 * lose it together.
 */
@Composable
internal fun RowDivider() = Unit

/**
 * The standard row: glyph, title, optional subtitle, and on the right either
 * [trailing] (a switch, say) or the current [value] followed by a chevron.
 *
 * [iconPainter] is for the handful of rows whose glyph is a drawable rather
 * than a Material icon — the Dolby double-D, which is a mark and not something
 * to approximate with the nearest speaker outline. Exactly one of it and [icon]
 * is expected; the painter wins where both are given.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    value: String? = null,
    badge: String? = null,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    /** False for a painter in its own colours (a brand's logo): drawn as it is, not in the row's ink. */
    iconPainterTinted: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Red title and glyph, for a row that logs out or disconnects — see [destructiveRed]. */
    danger: Boolean = false,
    /** Drawn after the title on its line, such as the account plan's [PlanBadge]. */
    titleBadge: (@Composable () -> Unit)? = null,
) {
    val ink = if (danger) destructiveRed() else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 52.dp)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = if (iconPainterTinted) ink else Color.Unspecified,
                modifier = Modifier.size(ICON_SIZE),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(ICON_SIZE),
            )
        }
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
                if (titleBadge != null) {
                    Spacer(Modifier.width(8.dp))
                    titleBadge()
                }
            }
            if (subtitleContent != null) {
                subtitleContent()
            } else if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else if (value != null || onClick != null) {
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
            }
            Chevron()
        }
    }
}

/**
 * A toggle that reads as part of the option above it rather than a setting
 * of its own: no icon, no divider, and pulled up close against its parent
 * instead of getting the same breathing room a full [SettingsRow] gets.
 */
@Composable
internal fun SettingsSubRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .alpha(if (enabled) 1f else 0.45f)
            .padding(start = ROW_INSET, end = ROW_INSET, top = 0.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        IosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/** Marks the connection whose ceiling is actually in force right now. */
@Composable
internal fun Badge(text: String) {
    Text(
        text = text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun Chevron() {
    Icon(
        Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
    )
}

/** A continuous setting: label and current value on one line, track beneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SliderRow(
    icon: ImageVector,
    title: String,
    value: String,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    subtitle: String? = null,
) {
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
    )
    Column(Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = onSliderValue,
            valueRange = valueRange,
            steps = steps,
            colors = colors,
            // Bare track: the step ticks and the end-stop dot are noise when the
            // value is already spelled out on the line above.
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    colors = colors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                )
            },
            modifier = Modifier.padding(start = ICON_SIZE + ICON_GAP),
        )
    }
}

/** Sign out: centered, accent-coloured, no glyph — the shape of a real one. */
@Composable
internal fun DestructiveRow(
    label: String,
    enabled: Boolean = true,
    /** Log out or disconnect: red text, as the system's own sign-out rows have. */
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (danger) destructiveRed() else MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * The red of a "Log out" or "Disconnect" option in the settings. Not the
 * theme's error colour, which in the dark theme is a pale pink: the system red,
 * a little lighter on a dark page so it reads as clearly as on a light one.
 */
@Composable
internal fun destructiveRed(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFF453A) else Color(0xFFFF3B30)

/**
 * Which corner of a widget's cover Dial's 3x4 mark sits in: two by two, as the
 * corners are, the one picked in the accent with the mark beside its name.
 */
@Composable
private fun WidgetLogoCornerPicker(
    selected: com.sudhanshu.musicpaglu.widget.WidgetSettings.LogoCorner,
    onSelect: (com.sudhanshu.musicpaglu.widget.WidgetSettings.LogoCorner) -> Unit,
) {
    val accent = LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.primary
    val haptics = com.sudhanshu.musicpaglu.ui.haptics.rememberHaptics()
    val corners = listOf(
        listOf(
            com.sudhanshu.musicpaglu.widget.WidgetSettings.LogoCorner.TOP_LEFT to R.string.widget_corner_top_left,
            com.sudhanshu.musicpaglu.widget.WidgetSettings.LogoCorner.TOP_RIGHT to R.string.widget_corner_top_right,
        ),
        listOf(
            com.sudhanshu.musicpaglu.widget.WidgetSettings.LogoCorner.BOTTOM_LEFT to R.string.widget_corner_bottom_left,
            com.sudhanshu.musicpaglu.widget.WidgetSettings.LogoCorner.BOTTOM_RIGHT to R.string.widget_corner_bottom_right,
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (pair in corners) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for ((corner, labelRes) in pair) {
                    val active = corner == selected
                    val shape = RoundedCornerShape(12.dp)
                    val bg = if (active) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    val border = if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    val contentColor = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(bg)
                            .border(1.dp, border, shape)
                            .clickable {
                                if (!active) haptics.play(com.sudhanshu.musicpaglu.ui.haptics.Haptic.Select)
                                onSelect(corner)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        if (active) {
                            SquareLogo(color = contentColor, modifier = Modifier.padding(end = 7.dp).height(14.dp))
                        }
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onSurface else contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** One line of the video quality setting: the connection name above its choices. */
@Composable
private fun VideoQualityChoice(
    label: String,
    choices: List<VideoQuality>,
    names: Map<VideoQuality, String>,
    selected: VideoQuality,
    onSelect: (VideoQuality) -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 6.dp),
    )
    SegmentedControl(
        options = choices.map { names.getValue(it) },
        selectedIndex = choices.indexOf(selected).coerceAtLeast(0),
        onSelect = { index -> onSelect(choices[index]) },
        modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
    )
}

/** This app's own repository, linked from the foot of the page. */
private const val REPO_URL = "https://github.com/sudhanshu632008-hash/MusicpagluNew"

/** The GPL-3.0 licence in the repository, word for word. */
private const val LICENSE_URL = "$REPO_URL/blob/main/LICENSE"

/** The attribution and GPL-3.0 section 7 notices in the repository. */
private const val NOTICE_URL = "$REPO_URL/blob/main/NOTICE.md"

/** The app's community on Reddit, linked beside the repository. */
private const val COMMUNITY_URL = "https://www.reddit.com/r/DialMusic/"

/** The least time the logo spins for, so a quick check still reads as one: a lap. */
private const val MIN_CHECK_SPIN_MS = 1_100L

/**
 * The foot of the main settings page: the 3x4 mark beside Home's pixel
 * "DIAL", large, the version and a link to the repository under them, a
 * frosted glass button that checks for an update, and the app's legal notice
 * (GPL-3.0's "Appropriate Legal Notices") under that. The mark runs Home's
 * refresh spinner for as long as the check takes.
 */
@Composable
private fun SettingsColophon(version: String, onShowUpdate: () -> Unit) {
    val update by com.sudhanshu.musicpaglu.data.AppUpdateChecker.available.collectAsStateWithLifecycle()
    var checking by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<com.sudhanshu.musicpaglu.data.AppUpdateChecker.CheckResult?>(null) }
    val scope = rememberCoroutineScope()
    val dialColor = LocalNowPlayingTint.current ?: MaterialTheme.colorScheme.onBackground
    // Ten taps in a row on the wordmark or the mark switch developer options
    // on. Silent until the tenth, as such things are.
    val context = androidx.compose.ui.platform.LocalContext.current
    val logoTaps = remember {
        com.sudhanshu.musicpaglu.data.settings.TapRun(com.sudhanshu.musicpaglu.data.settings.DeveloperOptions.TAPS_TO_ENABLE)
    }
    val logoTap = Modifier.clickable(
        indication = null,
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
    ) {
        if (logoTaps.tap(android.os.SystemClock.uptimeMillis())) {
            val already = com.sudhanshu.musicpaglu.data.settings.DeveloperOptions.enabled.value
            if (!already) com.sudhanshu.musicpaglu.data.settings.DeveloperOptions.setEnabled(context, true)
            com.sudhanshu.musicpaglu.ui.components.DialToast.makeText(
                context,
                context.getString(
                    if (already) R.string.developer_options_already else R.string.developer_options_enabled,
                ),
                Toast.LENGTH_LONG,
                if (already) ToastGlyph.INFO else ToastGlyph.DONE,
            ).show()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp),
    ) {
        // The mark to the left of the wordmark; ten taps on either still
        // switch developer options on.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = logoTap,
        ) {
            SquareLogo(
                color = dialColor,
                refreshing = checking,
                modifier = Modifier.height(34.dp),
            )
            val customBrandTitle by com.sudhanshu.musicpaglu.data.settings.CustomBranding.appName.collectAsStateWithLifecycle()
            Text(
                text = customBrandTitle.trim().ifBlank { "MUSIC PAGLU" }.uppercase(),
                color = dialColor,
                fontFamily = Tiny5Lcd,
                fontWeight = FontWeight.W400,
                fontSize = 34.sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = buildAnnotatedString {
                append("v$version  ·  ")
                withLink(
                    LinkAnnotation.Url(
                        REPO_URL,
                        TextLinkStyles(
                            style = SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                textDecoration = TextDecoration.Underline,
                            ),
                        ),
                    ),
                ) {
                    append("GitHub")
                }

            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    withLink(
                        LinkAnnotation.Url(
                            REPO_URL,
                            TextLinkStyles(
                                style = SpanStyle(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.6.sp,
                                ),
                            ),
                        ),
                    ) {
                        append("✦ Redesigned by Sudhanshu ✦")
                    }
                },
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }

        val buttonShape = RoundedCornerShape(50)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 18.dp)
                .lightweightLiquidGlass(
                    shape = buttonShape,
                    fallbackColor = frostedSurfaceColor(MaterialTheme.colorScheme.surfaceVariant),
                )
                .clickable(enabled = !checking) {
                    if (update != null) {
                        onShowUpdate()
                    } else {
                        checking = true
                        scope.launch {
                            val started = System.currentTimeMillis()
                            val result = com.sudhanshu.musicpaglu.data.AppUpdateChecker.check()
                            val left = MIN_CHECK_SPIN_MS - (System.currentTimeMillis() - started)
                            if (left > 0) delay(left)
                            checking = false
                            lastResult = result
                            if (result == com.sudhanshu.musicpaglu.data.AppUpdateChecker.CheckResult.UPDATE) onShowUpdate()
                        }
                    }
                }
                // Grows and shrinks to each new label (Checking…, You're on the
                // latest version…) instead of snapping to it in one frame. Sits
                // inside the glass and the tap target so both follow the
                // animated size; centred, so the pill widens evenly both ways.
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    alignment = Alignment.Center,
                )
                .padding(horizontal = 22.dp, vertical = 11.dp),
        ) {
            Text(
                text = when {
                    checking -> stringResource(R.string.checking_for_updates)
                    update != null -> stringResource(R.string.update_ready, update?.version.orEmpty())
                    lastResult == com.sudhanshu.musicpaglu.data.AppUpdateChecker.CheckResult.UP_TO_DATE ->
                        stringResource(R.string.up_to_date, com.sudhanshu.musicpaglu.BuildConfig.VERSION_NAME)
                    lastResult == com.sudhanshu.musicpaglu.data.AppUpdateChecker.CheckResult.NO_RELEASES ->
                        stringResource(R.string.no_releases_yet)
                    lastResult == com.sudhanshu.musicpaglu.data.AppUpdateChecker.CheckResult.FAILED ->
                        stringResource(R.string.update_check_failed)
                    else -> stringResource(R.string.check_for_updates)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // GPL-3.0's Appropriate Legal Notices: who it is by, the licence and
        // no warranty, with links to the licence and to NOTICE.md.
        val linkStyle = TextLinkStyles(
            style = SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
            ),
        )
        val copyrightPrefix = stringResource(R.string.legal_notice_copyright_prefix)
        val legalBody = stringResource(R.string.legal_notice_body)
        val attributionPrefix = stringResource(R.string.legal_notice_attribution_prefix)
        val viewLicenseLabel = stringResource(R.string.legal_notice_view_license)
        val creditsLabel = stringResource(R.string.legal_notice_credits)
        Text(
            text = buildAnnotatedString {
                append(copyrightPrefix)
                withLink(LinkAnnotation.Url(REPO_URL, linkStyle)) { append("Sudhanshu") }
                append("\n")
                append(legalBody)
                append("\n")
                append(attributionPrefix)
                // The two links on a line of their own under the paragraph.
                append("\n")
                withLink(LinkAnnotation.Url(LICENSE_URL, linkStyle)) { append(viewLicenseLabel) }
                append("  ·  ")
                withLink(LinkAnnotation.Url(NOTICE_URL, linkStyle)) { append(creditsLabel) }
            },
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, start = 8.dp, end = 8.dp),
        )
    }
}

/** The Bluetooth delay slider: 0 (Auto) to 800 ms, by 20 ms. */
private const val BLUETOOTH_DELAY_MAX_MS = 800
private const val BLUETOOTH_DELAY_STEP_MS = 20
