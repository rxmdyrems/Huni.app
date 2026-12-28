/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music

import android.Manifest
import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.music.constants.AppBarHeight
import com.metrolist.music.constants.AppFontFamilyKey
import com.metrolist.music.constants.AppFontWeightKey
import com.metrolist.music.constants.AppLanguageKey
import com.metrolist.music.constants.CheckForUpdatesKey
import com.metrolist.music.constants.ChannelSwitchCompletedKey
import com.metrolist.music.constants.OnboardingDoneKey
import com.metrolist.music.constants.DarkModeKey
import com.metrolist.music.constants.DefaultOpenTabKey
import com.metrolist.music.constants.DismissedKmpUpdateKey
import com.metrolist.music.constants.DismissedStandaloneUpdateKey
import com.metrolist.music.constants.DensityScale
import com.metrolist.music.constants.DensityScaleKey
import com.metrolist.music.constants.DisableScreenshotKey
import com.metrolist.music.constants.DynamicThemeKey
import com.metrolist.music.constants.EnableHighRefreshRateKey
import com.metrolist.music.constants.EnableLandscapeScalingKey
import com.metrolist.music.constants.ExperimentalLyricsKey
import com.metrolist.music.constants.LastSeenVersionKey
import com.metrolist.music.constants.ListenTogetherInTopBarKey
import com.metrolist.music.constants.ListenTogetherUsernameKey
import com.metrolist.music.constants.LyricsProviderOrderKey
import com.metrolist.music.constants.SpotifyAccessTokenKey
import com.metrolist.music.constants.MiniPlayerBottomSpacing
import com.metrolist.music.constants.MiniPlayerHeight
import com.metrolist.music.constants.NavigationBarAnimationSpec
import com.metrolist.music.constants.NavBarStyleKey
import com.metrolist.music.constants.ReaderBackgroundKey
import com.metrolist.music.reader.ui.ReaderBackground
import com.metrolist.music.constants.NavigationBarHeight
import com.metrolist.music.constants.NavigationBarStyle
import com.metrolist.music.constants.NavigationTabsKey
import com.metrolist.music.constants.NavigationTabsMigratedKey
import androidx.datastore.preferences.core.edit
import com.metrolist.music.constants.GlassNavigationKey
import com.metrolist.music.constants.NavCollapseOnScrollKey
import com.metrolist.music.constants.NavKeepExpandedKey
import com.metrolist.music.constants.NavFluidInteractionKey
import com.metrolist.music.constants.PauseListenHistoryKey
import com.metrolist.music.constants.PauseSearchHistoryKey
import com.metrolist.music.constants.PreferredLyricsProvider
import com.metrolist.music.constants.PreferredLyricsProviderKey
import com.metrolist.music.constants.MatchAppIconToColorKey
import com.metrolist.music.constants.PureBlackKey
import com.metrolist.music.constants.SYSTEM_DEFAULT
import com.metrolist.music.constants.SelectedThemeColorKey
import com.metrolist.music.constants.ThemePaletteKey
import com.metrolist.music.constants.SimpMusicMigrationDoneKey
import com.metrolist.music.constants.SlimNavBarHeight
import com.metrolist.music.constants.SlimNavBarKey
import com.metrolist.music.constants.StopMusicOnTaskClearKey
import com.metrolist.music.constants.NotificationPromptSeenKey
import com.metrolist.music.constants.UpdateNotificationsEnabledKey
import com.metrolist.music.constants.UserNameKey
import com.metrolist.music.constants.VideoThumbnailMigrationDoneKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.SearchHistory
import com.metrolist.music.extensions.toEnum
import com.metrolist.music.lyrics.LyricsProviderRegistry
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.DownloadUtil
import com.metrolist.music.playback.MusicService
import com.metrolist.music.playback.MusicService.MusicBinder
import com.metrolist.music.playback.PlayerConnection
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.AccountSettingsDialog
import com.metrolist.music.ui.component.backdropSource
import com.metrolist.music.ui.component.rememberBackdropState
import com.metrolist.music.ui.screens.settings.AccountSettings
import com.metrolist.music.ui.component.AppNavigationBar
import com.metrolist.music.ui.component.AppNavigationRail
import com.metrolist.music.ui.component.BottomSheetMenu
import com.metrolist.music.ui.component.BottomSheetPage
import com.metrolist.music.ui.component.BottomSheetPageState
import com.metrolist.music.ui.component.LocalBottomSheetPageState
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.AchievementCelebrationHost
import com.metrolist.music.ui.screens.RoadmapIntroHost
import com.metrolist.music.ui.component.MenuState
import com.metrolist.music.ui.component.UpdateInstallDialog
import com.metrolist.music.ui.component.rememberBottomSheetState
import com.metrolist.music.ui.component.shimmer.ShimmerTheme
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.ui.player.BottomSheetPlayer
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.screens.CrashReportDialog
import com.metrolist.music.ui.screens.OnboardingScreen
import com.metrolist.music.ui.screens.navigationBuilder
import com.metrolist.music.ui.screens.settings.ChangelogScreen
import com.metrolist.music.ui.screens.settings.DarkMode
import com.metrolist.music.ui.screens.settings.NavigationTab
import com.metrolist.music.ui.screens.settings.NavigationConfig
import com.metrolist.music.ui.screens.placeholderForEmptyName
import com.metrolist.music.ui.theme.DefaultPalette
import com.metrolist.music.ui.theme.HuniFont
import com.metrolist.music.ui.theme.HuniFontWeight
import com.metrolist.music.ui.theme.HuniPalettes
import com.metrolist.music.ui.theme.MetrolistTheme
import com.metrolist.music.ui.theme.resolveHuniPalette
import com.metrolist.music.ui.theme.resolveHuniPaletteId
import com.metrolist.music.ui.theme.resolveHuniPaletteIdForColor
import com.metrolist.music.ui.utils.appBarScrollBehavior
import com.metrolist.music.ui.utils.resetHeightOffset
import com.metrolist.music.utils.ReleaseInfo
import com.metrolist.music.utils.SearchRoutes
import com.metrolist.music.utils.SyncUtils
import com.metrolist.music.utils.GreetingPeriod
import com.metrolist.music.utils.IconUtils
import com.metrolist.music.utils.currentGreetingPeriod
import com.metrolist.music.utils.ArtistNameAliases
import com.metrolist.music.utils.CrashReporter
import com.metrolist.music.utils.ReleaseNotes
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.UpdateCheckScheduler
import com.metrolist.music.utils.UpdateInstallState
import com.metrolist.music.utils.UpdateInstaller
import com.metrolist.music.utils.UpdateNotifications
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.safeDataStoreEdit
import com.metrolist.music.utils.get
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.reportException
import com.metrolist.spotify.Spotify

import com.metrolist.music.utils.setAppLocale
import com.metrolist.music.viewmodels.HomeViewModel
import com.metrolist.music.viewmodels.RewardsViewModel
import com.metrolist.music.widget.PlaylistWidgetReceiver
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

private fun chooseHomeGreeting(): String = when (currentGreetingPeriod()) {
    GreetingPeriod.MORNING -> listOf("Good morning", "Morning tunes await", "A fresh start sounds good")
    GreetingPeriod.AFTERNOON -> listOf("Good afternoon", "A little music for the afternoon", "Take a music break")
    GreetingPeriod.EVENING -> listOf("Good evening", "Time to unwind", "Settle in with a song")
    GreetingPeriod.NIGHT -> listOf("Night owl", "A little music after hours", "Late nights sound better with Huni")
}.random()

private data class AvailableUpdate(
    val release: ReleaseInfo,
    val downloadUrl: String,
    val isKmp: Boolean,
) {
    val dismissalKey = if (isKmp) DismissedKmpUpdateKey else DismissedStandaloneUpdateKey
}

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    companion object {
        private const val ACTION_SEARCH = "com.metrolist.music.action.SEARCH"
        private const val ACTION_LIBRARY = "com.metrolist.music.action.LIBRARY"
        const val ACTION_RECOGNITION = "com.metrolist.music.action.RECOGNITION"
        const val ACTION_OPEN_WIDGET_TARGET = "com.metrolist.music.action.OPEN_WIDGET_TARGET"
        const val EXTRA_AUTO_START_RECOGNITION = "auto_start_recognition"
        const val EXTRA_WIDGET_TARGET_TYPE = "widget_target_type"
        const val EXTRA_WIDGET_TARGET_ID = "widget_target_id"
    }

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var listenTogetherManager: com.metrolist.music.listentogether.ListenTogetherManager

    private lateinit var navController: NavHostController
    private var pendingIntent: Intent? = null
    private var latestVersionName by mutableStateOf(BuildConfig.BASE_VERSION_NAME)
    private var latestVersionCode by mutableStateOf(BuildConfig.VERSION_CODE)

    // Keep PlayerConnection as regular property - NOT mutableStateOf to prevent UI recomposition
    // when it becomes null during onStop. Only update the snapshot for Compose when needed.
    private var playerConnection: PlayerConnection? = null

    // This is the snapshot we pass to Compose - changes here trigger recomposition
    private var playerConnectionSnapshot by mutableStateOf<PlayerConnection?>(null)
    private var initialThemeMode: DarkMode = DarkMode.OFF
    private var lastAppliedDarkTheme: Boolean? = null
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        Timber.d("Notification permission result: granted=%s", granted)
    }
    private var initialPaletteId: String = DefaultPalette.id

    private var isServiceBound = false

    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                if (service is MusicBinder) {
                    playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                    playerConnectionSnapshot = playerConnection
                    listenTogetherManager.setPlayerConnection(playerConnection)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                // Disconnect Listen Together manager
                listenTogetherManager.setPlayerConnection(null)
                playerConnection?.dispose()
                // DO NOT null out playerConnection here - keep it for when service reconnects
                // DO NOT update playerConnectionSnapshot - this is the key to preventing recomposition
            }
        }

    private fun safeUnbindService(source: String) {
        if (!isServiceBound) return
        try {
            unbindService(serviceConnection)
        } catch (e: IllegalArgumentException) {
            Timber.tag("MainActivity").w(e, "Service was not bound when attempting to unbind in $source")
        } finally {
            isServiceBound = false
            listenTogetherManager.setPlayerConnection(null)
            playerConnection?.dispose()
            // DO NOT null out playerConnection here - keep it for reconnection
            // DO NOT update playerConnectionSnapshot - this prevents UI recomposition
        }
    }

    override fun onStart() {
        super.onStart()
        // Start the playback service explicitly once so it can outlive binding.
        // Re-issuing startForegroundService() while an existing service instance is already
        // running can trigger "did not then call startForeground" on some Android 9 devices
        // when the framework expects a fresh foreground promotion for that start request.
        if (!MusicService.isRunning) {
            val serviceIntent = Intent(this, MusicService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.startForegroundService(this, serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            } catch (e: ForegroundServiceStartNotAllowedException) {
                Timber.w(e, "Cannot start foreground service from background")
            } catch (e: IllegalStateException) {
                Timber.w(e, "Failed to start foreground service")
            }
        }

        // Bind to service - if already bound, this is a no-op but ensures we stay connected
        if (!isServiceBound) {
            bindService(
                Intent(this, MusicService::class.java),
                serviceConnection,
                BIND_AUTO_CREATE,
            )
            isServiceBound = true
        }
    }

    override fun onStop() {
        // Keep the service binding, PlayerConnection and Listen Together wiring alive while
        // the Activity is backgrounded. The MusicService is a foreground service and keeps
        // running, so the host must keep reporting playback state to the LT server; detaching
        // the player listener here used to break LT for any host that wasn't staring at the
        // app the whole session. Full teardown happens in onDestroy() via safeUnbindService().
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            listenTogetherManager.disconnect()
        }
        super.onDestroy()
        // Use effective playing state so Cast (local player paused, remote playing) is included.
        val stopServiceOnClear =
            dataStore.get(StopMusicOnTaskClearKey, false) &&
                playerConnection?.isEffectivelyPlaying?.value == true &&
                isFinishing

        // Full cleanup - only on actual destroy
        playerConnection?.dispose()
        playerConnection = null
        playerConnectionSnapshot = null

        // Unbind before stopService: a started+bound service does not stop until all clients unbind.
        safeUnbindService("onDestroy()")

        if (stopServiceOnClear) {
            stopService(Intent(this, MusicService::class.java))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (::navController.isInitialized) {
            handleWidgetTargetIntent(intent, navController)
            handleDeepLinkIntent(intent, navController)
        } else {
            pendingIntent = intent
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Initialize Listen Together manager
        listenTogetherManager.initialize()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val locale =
                dataStore[AppLanguageKey]
                    ?.takeUnless { it == SYSTEM_DEFAULT }
                    ?.let { Locale.forLanguageTag(it) }
                    ?: Locale.getDefault()
            setAppLocale(this, locale)
        }

        lifecycleScope.launch {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        // Defer migration and version tracking to avoid blocking first frame
        lifecycleScope.launch(Dispatchers.IO) {
            val preferences = dataStore.data.first()
            val currentVersion = BuildConfig.BASE_VERSION_NAME

            // SimpMusic Removal Migration
            if (preferences[SimpMusicMigrationDoneKey] != true) {
                safeDataStoreEdit { settings ->
                    val currentOrder = settings[LyricsProviderOrderKey] ?: ""
                    if (currentOrder.contains("SimpMusic")) {
                        val orderList =
                            currentOrder
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() && it != "SimpMusic" }
                                .toMutableList()
                        if (orderList.isEmpty()) {
                            settings[LyricsProviderOrderKey] = ""
                        } else {
                            settings[LyricsProviderOrderKey] = orderList.joinToString(",")
                        }
                    }
                    if (settings[PreferredLyricsProviderKey] == "SIMPMUSIC") {
                        settings[PreferredLyricsProviderKey] = PreferredLyricsProvider.LRCLIB.name
                    }
                    settings[SimpMusicMigrationDoneKey] = true
                    settings[LastSeenVersionKey] = currentVersion
                }
            }

            if (preferences[VideoThumbnailMigrationDoneKey] != true) {
                database.repairMissingVideoThumbnails()
                safeDataStoreEdit { settings ->
                    settings[VideoThumbnailMigrationDoneKey] = true
                }
            }
        }

        lifecycleScope.launch(Dispatchers.IO) {
            safeDataStoreEdit { settings ->
                settings[LastSeenVersionKey] = BuildConfig.BASE_VERSION_NAME
            }
        }

        val pendingCrashReport = CrashReporter.readPending(this)
        setContent {
            MetrolistApp(
                pendingCrashReport = pendingCrashReport,
                latestVersionName = latestVersionName,
                onLatestVersionNameChange = { latestVersionName = it },
                latestVersionCode = latestVersionCode,
                onLatestVersionCodeChange = { latestVersionCode = it },
                playerConnection = playerConnectionSnapshot,
                database = database,
                downloadUtil = downloadUtil,
                syncUtils = syncUtils,
                initialDarkMode = initialThemeMode,
                initialPaletteId = initialPaletteId,
            )
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun MetrolistApp(
        pendingCrashReport: String?,
        latestVersionName: String,
        onLatestVersionNameChange: (String) -> Unit,
        latestVersionCode: Int,
        onLatestVersionCodeChange: (Int) -> Unit,
        playerConnection: PlayerConnection?,
        database: MusicDatabase,
        downloadUtil: DownloadUtil,
        syncUtils: SyncUtils,
        initialDarkMode: DarkMode,
        initialPaletteId: String,
    ) {
        val checkForUpdates by rememberPreference(CheckForUpdatesKey, defaultValue = true)
        val updateNotificationsEnabled by rememberPreference(UpdateNotificationsEnabledKey, defaultValue = true)
        var onboardingDone by remember { mutableStateOf<Boolean?>(null) }
        var replayingOnboarding by remember { mutableStateOf(false) }
        var resolvedInitialDarkMode by remember { mutableStateOf(initialDarkMode) }
        var resolvedInitialPaletteId by remember { mutableStateOf(initialPaletteId) }
        var resolvedInitialFont by remember { mutableStateOf(HuniFont.FREDOKA) }
        var resolvedInitialFontWeight by remember { mutableStateOf(HuniFontWeight.DEFAULT) }
        var showNotificationRationale by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            val startupPreferences = runCatching {
                withTimeoutOrNull(6_000L) { dataStore.data.first() }
            }.getOrNull()
            if (startupPreferences == null) {
                Timber.w("Startup preference read timed out or failed; continuing with safe defaults")
            }
            val storedOnboardingDone = startupPreferences?.get(OnboardingDoneKey) ?: false
            resolvedInitialDarkMode = startupPreferences?.get(DarkModeKey)?.toEnum(DarkMode.OFF) ?: DarkMode.OFF
            val storedPalette = startupPreferences?.get(ThemePaletteKey)
            val legacyColor = startupPreferences?.get(SelectedThemeColorKey)
            resolvedInitialPaletteId = when {
                storedPalette != null -> resolveHuniPaletteId(storedPalette)
                legacyColor != null -> resolveHuniPaletteIdForColor(legacyColor)
                else -> DefaultPalette.id
            }
            if ((storedPalette != null && storedPalette != resolvedInitialPaletteId) || (storedPalette == null && legacyColor != null)) {
                runCatching { safeDataStoreEdit { it[ThemePaletteKey] = resolvedInitialPaletteId } }
            }
            resolvedInitialFont = startupPreferences?.get(AppFontFamilyKey)?.toEnum(HuniFont.FREDOKA) ?: HuniFont.FREDOKA
            resolvedInitialFontWeight = startupPreferences?.get(AppFontWeightKey)?.toEnum(HuniFontWeight.DEFAULT) ?: HuniFontWeight.DEFAULT
            onboardingDone = storedOnboardingDone
        }
        val startupPalette = resolveHuniPalette(resolvedInitialPaletteId)
        val startupDarkTheme = when (resolvedInitialDarkMode) {
            DarkMode.AUTO -> isSystemInDarkTheme()
            DarkMode.ON -> true
            DarkMode.OFF -> false
        }
        if (showNotificationRationale) {
            MetrolistTheme(
                darkTheme = startupDarkTheme,
                pureBlack = false,
                themeColor = if (startupDarkTheme) startupPalette.accentDark else startupPalette.accentLight,
                palette = startupPalette,
                fontFamily = resolvedInitialFont,
                fontWeight = resolvedInitialFontWeight,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        com.metrolist.music.ui.component.HuniBuddy(
                            expression = com.metrolist.music.ui.component.HuniExpression.CURIOUS,
                            size = 144.dp,
                        )
                        Text(
                            "Hear about updates?",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        Text(
                            "Get a note when a new Huni is ready.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        com.metrolist.music.ui.component.HuniPrimaryButton(
                            text = "Allow notifications",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showNotificationRationale = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                        )
                        com.metrolist.music.ui.component.HuniSecondaryButton(
                            text = "Not now",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showNotificationRationale = false },
                        )
                    }
                }
            }
            return
        }
        if (onboardingDone == null) {
            MetrolistTheme(
                darkTheme = startupDarkTheme,
                pureBlack = false,
                themeColor = if (startupDarkTheme) startupPalette.accentDark else startupPalette.accentLight,
                palette = startupPalette,
                fontFamily = resolvedInitialFont,
                fontWeight = resolvedInitialFontWeight,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            }
            return
        }
        if (onboardingDone == false) {
            MetrolistTheme(
                darkTheme = startupDarkTheme,
                pureBlack = false,
                themeColor = if (startupDarkTheme) startupPalette.accentDark else startupPalette.accentLight,
                palette = startupPalette,
                fontFamily = resolvedInitialFont,
                fontWeight = resolvedInitialFontWeight,
            ) {
                OnboardingScreen(onFinished = { onboardingDone = true })
            }
            return
        }
        if (replayingOnboarding) {
            MetrolistTheme(
                darkTheme = startupDarkTheme,
                pureBlack = false,
                themeColor = if (startupDarkTheme) startupPalette.accentDark else startupPalette.accentLight,
                palette = startupPalette,
                fontFamily = resolvedInitialFont,
                fontWeight = resolvedInitialFontWeight,
            ) {
                // Replay only: leaving or finishing changes nothing already saved.
                OnboardingScreen(onFinished = { replayingOnboarding = false }, replay = true)
            }
            return
        }
        var availableUpdate by remember { mutableStateOf<AvailableUpdate?>(null) }
        val installState by UpdateInstaller.state.collectAsStateWithLifecycle()
        val unknownSourcesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (UpdateInstaller.canInstallPackages(this@MainActivity)) {
                UpdateInstaller.installDownloaded(this@MainActivity)
            }
        }
        var showCrashReport by remember { mutableStateOf(pendingCrashReport != null) }
        // Defer the update prompt while music is playing so it never interrupts playback.
        val isPlaybackActive = playerConnectionSnapshot?.isPlaying?.collectAsStateWithLifecycle()?.value == true

        LaunchedEffect(availableUpdate, isPlaybackActive, updateNotificationsEnabled) {
            if (availableUpdate == null || !updateNotificationsEnabled || isPlaybackActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect
            val preferences = dataStore.data.first()
            if (preferences[NotificationPromptSeenKey] == true) return@LaunchedEffect
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                safeDataStoreEdit { it[NotificationPromptSeenKey] = true }
                showNotificationRationale = true
            }
        }

        LaunchedEffect(checkForUpdates) {
            UpdateCheckScheduler.sync(
                this@MainActivity,
                enabled = BuildConfig.UPDATER_AVAILABLE && checkForUpdates,
            )
            if (BuildConfig.UPDATER_AVAILABLE && checkForUpdates) {
                val preferences = dataStore.data.first()
                val notificationsEnabled = preferences[UpdateNotificationsEnabledKey] ?: true
                val (releaseInfo, hasUpdate) = Updater.checkForUpdate().getOrNull() ?: (null to false)
                releaseInfo?.let {
                    onLatestVersionNameChange(it.versionName)
                    onLatestVersionCodeChange(it.versionCode ?: BuildConfig.VERSION_CODE)
                }

                val update = releaseInfo
                    ?.takeIf { hasUpdate }
                    ?.let { release ->
                        Updater.getDownloadUrlForCurrentVariant(release)?.let { downloadUrl ->
                            AvailableUpdate(release, downloadUrl, isKmp = false)
                        }
                    }
                availableUpdate = update?.takeUnless {
                    it.release.tagName == preferences[it.dismissalKey]
                }

                if (update != null && notificationsEnabled) {
                    UpdateNotifications.post(
                        this@MainActivity,
                        update.release.versionName,
                        ReleaseNotes.summarize(update.release.description, update.release.versionName).summary,
                    )
                }
            } else {
                onLatestVersionNameChange(BuildConfig.BASE_VERSION_NAME)
                onLatestVersionCodeChange(BuildConfig.VERSION_CODE)
                availableUpdate = null
            }
        }

        val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = false)
        val enableHighRefreshRate by rememberPreference(EnableHighRefreshRateKey, defaultValue = true)

        LaunchedEffect(enableHighRefreshRate) {
            val window = this@MainActivity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val layoutParams = window.attributes
                if (enableHighRefreshRate) {
                    layoutParams.preferredDisplayModeId = 0
                } else {
                    val modes = window.windowManager.defaultDisplay.supportedModes
                    val mode60 =
                        modes.firstOrNull { kotlin.math.abs(it.refreshRate - 60f) < 1f }
                            ?: modes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }

                    if (mode60 != null) {
                        layoutParams.preferredDisplayModeId = mode60.modeId
                    }
                }
                window.attributes = layoutParams
            } else {
                val params = window.attributes
                if (enableHighRefreshRate) {
                    params.preferredRefreshRate = 0f
                } else {
                    params.preferredRefreshRate = 60f
                }
                window.attributes = params
            }
        }

        val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = resolvedInitialDarkMode)
        val isSystemInDarkTheme = isSystemInDarkTheme()
        val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
            when (darkTheme) {
                DarkMode.AUTO -> isSystemInDarkTheme
                DarkMode.ON -> true
                DarkMode.OFF -> false
            }
        }

        // Apply the bar style on every composition change, not only after the first frame.
        SideEffect {
            lastAppliedDarkTheme = useDarkTheme
            setSystemBarAppearance(useDarkTheme)
        }

        val enableLandscapeScaling by rememberPreference(EnableLandscapeScalingKey, defaultValue = false)
        val userDensityScale by rememberPreference(DensityScaleKey, defaultValue = DensityScale.SLIGHTLY_COMPACT.value)
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val pureBlack =
            remember(pureBlackEnabled, useDarkTheme) {
                pureBlackEnabled && useDarkTheme
            }

        val selectedPaletteId by rememberPreference(ThemePaletteKey, defaultValue = resolvedInitialPaletteId)
        val selectedPalette = remember(selectedPaletteId) { resolveHuniPalette(selectedPaletteId) }
        val selectedThemeColor = if (useDarkTheme) selectedPalette.accentDark else selectedPalette.accentLight
        val matchAppIconToColor by rememberPreference(MatchAppIconToColorKey, defaultValue = false)
        LaunchedEffect(matchAppIconToColor, selectedPalette.id) {
            if (matchAppIconToColor) IconUtils.setIcon(this@MainActivity, selectedPalette.id)
        }
        val appFont by rememberEnumPreference(AppFontFamilyKey, defaultValue = resolvedInitialFont)
        val appFontWeight by rememberEnumPreference(AppFontWeightKey, defaultValue = resolvedInitialFontWeight)
        val showChangelog = rememberSaveable { mutableStateOf(false) }
        val (freePickPopupSeen, setFreePickPopupSeen) = rememberPreference(
            com.metrolist.music.constants.CosmeticFreePickPopupSeenKey,
            defaultValue = false,
        )
        MetrolistTheme(
            darkTheme = useDarkTheme,
            pureBlack = pureBlack,
            themeColor = selectedThemeColor,
            palette = selectedPalette,
            fontFamily = appFont,
            fontWeight = appFontWeight,
        ) {
            val currentDensity = LocalDensity.current
            val windowInfo = LocalWindowInfo.current
            val containerSize = windowInfo.containerDpSize
            val smallestDimensionDp = minOf(containerSize.width, containerSize.height)

            val landscapeDensityScale =
                remember(smallestDimensionDp, enableLandscapeScaling) {
                    if (enableLandscapeScaling) {
                        when {
                            smallestDimensionDp >= 840.dp -> 1.15f
                            smallestDimensionDp >= 720.dp -> 1.1f
                            smallestDimensionDp >= 600.dp -> 1.05f
                            else -> 1.0f
                        }
                    } else {
                        1.0f
                    }
                }
            val scaledDensity: Density = remember(currentDensity, landscapeDensityScale, userDensityScale) {
                Density(
                    density = currentDensity.density * landscapeDensityScale * userDensityScale,
                    fontScale = currentDensity.fontScale,
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface),
            ) {
                val density = LocalDensity.current
                val configuration = LocalWindowInfo.current
                val cutoutInsets = WindowInsets.displayCutout
                val windowsInsets = WindowInsets.systemBars
                val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }

                val navController = rememberNavController()

                LaunchedEffect(Unit) {
                    val lastSeenVersion = dataStore.data.first()[LastSeenVersionKey] ?: ""
                    val currentVersion = BuildConfig.BASE_VERSION_NAME
                    if (lastSeenVersion.isNotEmpty() && lastSeenVersion != currentVersion) {
                        showChangelog.value = true
                    }
                }

                val homeViewModel: HomeViewModel = hiltViewModel()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

                val (listenTogetherInTopBar) = rememberPreference(ListenTogetherInTopBarKey, defaultValue = true)
                val navigationTabs by rememberPreference(NavigationTabsKey, NavigationConfig.defaultValue)
                val migrationContext = this@MainActivity
                LaunchedEffect(Unit) {
                    val prefs = migrationContext.dataStore.data.first()
                    if (prefs[NavigationTabsMigratedKey] != true) {
                        val migrated = NavigationConfig.migratedValue(prefs[NavigationTabsKey])
                        migrationContext.dataStore.edit { editable ->
                            if (migrated != null) editable[NavigationTabsKey] = migrated
                            editable[NavigationTabsMigratedKey] = true
                        }
                    }
                }
                val visibleNavigationTabs = remember(navigationTabs) { NavigationConfig.parse(navigationTabs) }
                val navigationItems = remember(visibleNavigationTabs, listenTogetherInTopBar) {
                    NavigationConfig.screens(visibleNavigationTabs)
                }
                val routeIndexMap = remember(navigationItems) {
                    navigationItems.mapIndexed { i, s -> s.route to i }.toMap()
                }
                val (slimNav) = rememberPreference(SlimNavBarKey, defaultValue = false)
                val (navStyleId) = rememberPreference(NavBarStyleKey, NavigationBarStyle.DEFAULT_ID)
                val navStyle = remember(navStyleId) { NavigationBarStyle.fromId(navStyleId) }
                val (glassNavigation) = rememberPreference(GlassNavigationKey, defaultValue = true)
                val (navCollapseOnScroll) = rememberPreference(NavCollapseOnScrollKey, defaultValue = true)
                val (navKeepExpanded) = rememberPreference(NavKeepExpandedKey, defaultValue = false)
                val (navFluidInteraction) = rememberPreference(NavFluidInteractionKey, defaultValue = true)
                val (defaultOpenTabInt) = rememberPreference(DefaultOpenTabKey, defaultValue = NavigationTab.HOME.name)
                val defaultOpenTab = remember(defaultOpenTabInt) {
                    try {
                        NavigationTab.valueOf(defaultOpenTabInt)
                    } catch (_: IllegalArgumentException) {
                        NavigationTab.HOME
                    }
                }
                val tabOpenedFromShortcut =
                    remember {
                        when (intent?.action) {
                            ACTION_SEARCH -> NavigationTab.SEARCH
                            ACTION_LIBRARY -> NavigationTab.LIBRARY
                            else -> null
                        }
                    }

                val topLevelScreens =
                    remember {
                        listOf(
                            Screens.Home.route,
                            Screens.Library.route,
                            Screens.Reader.route,
                            Screens.ListenTogether.route,
                            "settings",
                        )
                    }

                val (query, onQueryChange) =
                    rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue())
                    }

                val onSearch: (String) -> Unit =
                    remember {
                        { searchQuery ->
                            if (searchQuery.isNotEmpty()) {
                                navController.navigate(SearchRoutes.resultRoute(searchQuery))

                                if (dataStore[PauseSearchHistoryKey] != true) {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        runCatching {
                                            database.insert(SearchHistory(query = searchQuery))
                                        }.onFailure { throwable ->
                                            Timber
                                                .tag("MainActivity")
                                                .w(throwable, "Failed to save search history for query: %s", searchQuery)
                                        }
                                    }
                                }
                            }
                        }
                    }

                val currentRoute = navBackStackEntry?.destination?.route

                // Reader pages can be black, dark gray or white. Match the system bar icons
                // to the page, not only to the app theme, so icons stay visible on every page.
                val (readerBackgroundName) = rememberPreference(ReaderBackgroundKey, ReaderBackground.BLACK.name)
                val readerBookOpen = currentRoute == "reader/{bookId}"
                val systemBarsDark = if (readerBookOpen) {
                    readerBackgroundName != ReaderBackground.WHITE.name
                } else {
                    useDarkTheme
                }
                SideEffect {
                    lastAppliedDarkTheme = systemBarsDark
                    setSystemBarAppearance(systemBarsDark)
                }

                LaunchedEffect(navigationItems, currentRoute) {
                    if (NavigationConfig.shouldRedirectHiddenTopLevelRoute(currentRoute, visibleNavigationTabs)) {
                        navController.navigate(navigationItems.first().route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }

                val inSearchScreen = currentRoute?.startsWith("search/") == true
                val navigationItemRoutes =
                    remember(navigationItems) {
                        navigationItems.map { it.route }.toSet()
                    }

                val shouldShowNavigationBar =
                    remember(currentRoute, navigationItemRoutes) {
                        currentRoute == null ||
                            navigationItemRoutes.contains(currentRoute) ||
                            currentRoute!!.startsWith("search/")
                    }

                val isLandscape = configuration.containerDpSize.width > configuration.containerDpSize.height
                val isTablet = configuration.containerDpSize.width >= 600.dp

                val showRail = (isLandscape || isTablet) && !inSearchScreen

                val navPadding =
                    if (shouldShowNavigationBar && !showRail) {
                        if (slimNav) SlimNavBarHeight else NavigationBarHeight
                    } else {
                        0.dp
                    }

                val navigationBarHeight by animateDpAsState(
                    targetValue = if (shouldShowNavigationBar && !showRail) NavigationBarHeight else 0.dp,
                    animationSpec = NavigationBarAnimationSpec,
                    label = "navBarHeight",
                )

                // Extra room for the floating bars, which sit above the old nav height.
                val floatingBarClearance = if (navStyle != NavigationBarStyle.CLASSIC) 8.dp else 0.dp

                val playerBottomSheetState =
                    rememberBottomSheetState(
                        dismissedBound = 0.dp,
                        collapsedBound =
                            bottomInset +
                                (if (!showRail && shouldShowNavigationBar) navPadding + floatingBarClearance else 0.dp) +
                                MiniPlayerBottomSpacing +
                                MiniPlayerHeight,
                        expandedBound = maxHeight,
                    )

                val playerReadyState =
                    playerConnection?.service?.isPlayerReady?.collectAsStateWithLifecycle()
                        ?: remember { mutableStateOf(false) }
                val playerReady by playerReadyState
                val activePlayerConnection = if (playerReady) playerConnection else null

                val playerAwareWindowInsets =
                    remember(
                        bottomInset,
                        shouldShowNavigationBar,
                        playerBottomSheetState.isDismissed,
                        showRail,
                        floatingBarClearance,
                    ) {
                        var bottom = bottomInset
                        if (shouldShowNavigationBar && !showRail) {
                            bottom += NavigationBarHeight + floatingBarClearance
                        }
                        if (!playerBottomSheetState.isDismissed) bottom += MiniPlayerBottomSpacing + MiniPlayerHeight
                        bottom += 16.dp
                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                    }
                appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    },
                )

                val topAppBarScrollBehavior =
                    appBarScrollBehavior(
                        canScroll = {
                            !inSearchScreen &&
                                (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        },
                    )

                // Navigation tracking
                LaunchedEffect(navBackStackEntry) {
                    if (inSearchScreen) {
                        val searchQuery =
                            SearchRoutes.decodeQuery(
                                navBackStackEntry?.arguments?.getString("query").orEmpty(),
                            )
                        onQueryChange(
                            TextFieldValue(
                                searchQuery,
                                TextRange(searchQuery.length),
                            ),
                        )
                    } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        onQueryChange(TextFieldValue())
                    }

                    // Reset scroll behavior for main navigation items
                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        if (navigationItems.fastAny { it.route == previousTab }) {
                            topAppBarScrollBehavior.state.resetHeightOffset()
                        }
                    }

                    topAppBarScrollBehavior.state.resetHeightOffset()

                    // Collapse player when navigating to equalizer
                    if (navBackStackEntry?.destination?.route == "equalizer" &&
                        playerBottomSheetState.isExpanded
                    ) {
                        playerBottomSheetState.collapseSoft()
                    }

                    // Track previous tab for animations
                    navController.currentBackStackEntry?.destination?.route?.let {
                        setPreviousTab(it)
                    }
                }

                LaunchedEffect(activePlayerConnection) {
                    val player = runCatching { activePlayerConnection?.player }.getOrNull()
                    if (player?.currentMediaItem == null) {
                        if (!playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.dismiss()
                        }
                        return@LaunchedEffect
                    }

                    if (playerBottomSheetState.isDismissed) {
                        playerBottomSheetState.collapseSoft()
                    }
                }

                DisposableEffect(activePlayerConnection, playerBottomSheetState) {
                    val player = runCatching { activePlayerConnection?.player }.getOrNull()
                        ?: return@DisposableEffect onDispose { }
                    val listener =
                        object : Player.Listener {
                            override fun onMediaItemTransition(
                                mediaItem: MediaItem?,
                                reason: Int,
                            ) {
                                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
                                    mediaItem != null &&
                                    playerBottomSheetState.isDismissed
                                ) {
                                    playerBottomSheetState.collapseSoft()
                                }
                            }
                        }
                    player.addListener(listener)
                    onDispose {
                        player.removeListener(listener)
                    }
                }

                var shouldShowTopBar by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(navBackStackEntry, listenTogetherInTopBar) {
                    val currentRoute = navBackStackEntry?.destination?.route
                    val isListenTogetherScreen =
                        currentRoute == Screens.ListenTogether.route ||
                            currentRoute == "listen_together_from_topbar"
                    shouldShowTopBar = currentRoute in topLevelScreens &&
                        currentRoute != "settings" &&
                        !(isListenTogetherScreen && listenTogetherInTopBar)
                }

                val coroutineScope = rememberCoroutineScope()
                var sharedSong: SongItem? by remember {
                    mutableStateOf(null)
                }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    if (dataStore[ChannelSwitchCompletedKey] == true) {
                        safeDataStoreEdit { it.remove(ChannelSwitchCompletedKey) }
                        snackbarHostState.showSnackbar("YouTube channel switched")
                    }
                }

                LaunchedEffect(Unit) {
                    if (pendingIntent != null) {
                        handleWidgetTargetIntent(pendingIntent!!, navController)
                        handleRecognitionIntent(pendingIntent!!, navController)
                        handleDeepLinkIntent(pendingIntent!!, navController)
                        pendingIntent = null
                    } else {
                        handleWidgetTargetIntent(intent, navController)
                        handleRecognitionIntent(intent, navController)
                        handleDeepLinkIntent(intent, navController)
                    }
                }

                DisposableEffect(Unit) {
                    val listener =
                        Consumer<Intent> { intent ->
                            handleWidgetTargetIntent(intent, navController)
                            handleRecognitionIntent(intent, navController)
                            handleDeepLinkIntent(intent, navController)
                        }

                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }

                val currentTitleRes =
                    remember(navBackStackEntry) {
                        when (navBackStackEntry?.destination?.route) {
                            Screens.Home.route -> R.string.home
                            Screens.Search.route -> R.string.search
                            Screens.Library.route -> R.string.filter_library
                            Screens.Reader.route -> R.string.reader
                            Screens.ListenTogether.route -> R.string.together
                            "rewards" -> R.string.trophies_rewards
                            "rewards/roadmap" -> R.string.achievement_roadmap
                            else -> null
                        }
                    }

                var showAccountDialog by remember { mutableStateOf(false) }
                var accountMenuWasOpen by remember { mutableStateOf(false) }
                var accountMenuClosing by remember { mutableStateOf(false) }
                LaunchedEffect(showAccountDialog) {
                    if (showAccountDialog) {
                        accountMenuWasOpen = true
                        accountMenuClosing = false
                    } else if (accountMenuWasOpen) {
                        accountMenuClosing = true
                        kotlinx.coroutines.delay(320)
                        accountMenuClosing = false
                        accountMenuWasOpen = false
                    }
                }
                var openSettingsAfterAccountClose by remember { mutableStateOf(false) }
                val navigationBackdrop = rememberBackdropState()
                val homeGreeting = rememberSaveable { chooseHomeGreeting() }
                val profileName by rememberPreference(UserNameKey, defaultValue = "")
                val profileAvatar by rememberPreference(com.metrolist.music.constants.UserAvatarKey, defaultValue = "avatar_amber")

                val pauseListenHistory by rememberPreference(PauseListenHistoryKey, defaultValue = false)
                val eventCount by database.eventCount().collectAsStateWithLifecycle(initialValue = 0)
                val rewardsViewModel: RewardsViewModel = hiltViewModel()
                val rewardsState by rewardsViewModel.snapshot.collectAsStateWithLifecycle()
                val cosmeticsState by rewardsViewModel.cosmetics.collectAsStateWithLifecycle()
                val showHistoryButton =
                    remember(pauseListenHistory, eventCount) {
                        !(pauseListenHistory && eventCount == 0)
                    }

                val artistNameAliases by ArtistNameAliases.aliases.collectAsStateWithLifecycle()

                val menuState = remember { MenuState() }
                val bottomSheetPageState = remember { BottomSheetPageState() }

                CompositionLocalProvider(
                    LocalDatabase provides database,
                    LocalNavController provides navController,
                    LocalMenuState provides menuState,
                    LocalBottomSheetPageState provides bottomSheetPageState,
                    LocalContentColor provides if (pureBlack) Color.White else contentColorFor(MaterialTheme.colorScheme.surface),
                    LocalPlayerConnection provides playerConnection,
                    LocalOptionalPlayerConnection provides playerConnection,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalDownloadUtil provides downloadUtil,
                    LocalShimmerTheme provides ShimmerTheme,
                    LocalSyncUtils provides syncUtils,
                    LocalListenTogetherManager provides listenTogetherManager,
                    LocalChangelogState provides showChangelog,
                    LocalArtistNameAliases provides artistNameAliases,
                ) {
                    if (showCrashReport && pendingCrashReport != null) {
                        CrashReportDialog(pendingCrashReport) { showCrashReport = false }
                    }
                    if (showChangelog.value) {
                        ChangelogScreen(onDismiss = { showChangelog.value = false })
                    }

                    Box(Modifier.fillMaxSize()) {
                        com.metrolist.music.ui.component.HuniBackground(backgroundId = cosmeticsState.equippedBackground, modifier = Modifier.matchParentSize())
                        if (cosmeticsState.equippedBackground != null) {
                            Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.74f)))
                        }
                        Scaffold(
                            containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            AnimatedVisibility(
                                visible = shouldShowTopBar,
                                enter = fadeIn(animationSpec = tween(durationMillis = 300)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 200)),
                            ) {
                                Row {
                                    TopAppBar(
                                        title = {
                                            if (navBackStackEntry?.destination?.route == Screens.Home.route) {
                                                com.metrolist.music.ui.component.HuniWordmark(
                                                    greeting = homeGreeting,
                                                    name = profileName.ifBlank { placeholderForEmptyName() },
                                                )
                                            } else {
                                                com.metrolist.music.ui.component.HuniScreenTitle(
                                                    currentTitleRes?.let { stringResource(it) } ?: "",
                                                )
                                            }
                                        },
                                        actions = {
                                            if (navBackStackEntry?.destination?.route == Screens.Home.route) {
                                                val hasNewAchievement = rewardsState.pendingTrophies.isNotEmpty()
                                                IconButton(onClick = { navController.navigate("rewards/roadmap") }) {
                                                    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.ic_trophy),
                                                            contentDescription = stringResource(
                                                                if (hasNewAchievement) R.string.roadmap_open_new_achievement else R.string.roadmap_open,
                                                            ),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        if (hasNewAchievement) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .size(9.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(0xFFE5484D)),
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            if (showHistoryButton) {
                                                IconButton(onClick = { navController.navigate("history") }) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.history),
                                                        contentDescription = stringResource(R.string.history),
                                                    )
                                                }
                                            }

                                            if (listenTogetherInTopBar) {
                                                IconButton(onClick = { navController.navigate("listen_together_from_topbar") }) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.group_outlined),
                                                        contentDescription = stringResource(R.string.together),
                                                    )
                                                }
                                            }

                                            if (navBackStackEntry?.destination?.route == Screens.Home.route) {
                                                IconButton(onClick = { navController.navigate("settings/about") }) {
                                                    com.metrolist.music.ui.component.HuniAvatar(
                                                        avatarId = profileAvatar,
                                                        hatId = cosmeticsState.equippedHat,
                                                        glassesId = cosmeticsState.equippedGlasses,
                                                        frameId = cosmeticsState.equippedFrame,
                                                        modifier = Modifier.size(36.dp),
                                                        contentDescription = stringResource(R.string.local_profile),
                                                    )
                                                }
                                            }
                                        },
                                        scrollBehavior = topAppBarScrollBehavior,
                                        colors =
                                            TopAppBarDefaults.topAppBarColors(
                                                containerColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.background,
                                                scrolledContainerColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.background,
                                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                                                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        modifier =
                                            Modifier.windowInsetsPadding(
                                                if (showRail) {
                                                    WindowInsets(left = NavigationBarHeight)
                                                        .add(cutoutInsets.only(WindowInsetsSides.Start))
                                                } else {
                                                    cutoutInsets.only(WindowInsetsSides.Start + WindowInsetsSides.End)
                                                },
                                            ),
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            val currentBackStackEntry = navController.currentBackStackEntry // reads reactively outside remember

                            val onNavItemClick: (Screens, Boolean) -> Unit =
                                remember(
                                    navController,
                                    coroutineScope,
                                    topAppBarScrollBehavior,
                                    playerBottomSheetState,
                                    currentBackStackEntry,
                                ) {
                                    { screen: Screens, isSelected: Boolean ->
                                        if (playerBottomSheetState.isExpanded) {
                                            playerBottomSheetState.collapseSoft()
                                        }
                                        if (isSelected) {
                                            val targetEntry =
                                                try {
                                                    val route = navController.currentBackStackEntry?.destination?.route
                                                    if (route == SearchRoutes.ROUTE || route == "search_input") {
                                                        // For search screens, use search_input entry
                                                        navController.getBackStackEntry("search_input")
                                                    } else {
                                                        // For other screens, use current entry
                                                        navController.currentBackStackEntry
                                                    }
                                                } catch (e: Exception) {
                                                    null
                                                }

                                            // Use appropriate key based on screen type
                                            if (screen == Screens.Search) {
                                                val current = targetEntry?.savedStateHandle?.get<Int>("scrollToTopCount") ?: 0
                                                targetEntry?.savedStateHandle?.set("scrollToTopCount", current + 1)
                                            } else {
                                                targetEntry?.savedStateHandle?.set("scrollToTop", true)
                                            }

                                            coroutineScope.launch {
                                                topAppBarScrollBehavior.state.resetHeightOffset()
                                            }
                                        } else {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }

                            val onSearchLongClick: () -> Unit =
                                remember(navController) {
                                    {
                                        navController.navigate("recognition") {
                                            launchSingleTop = true
                                        }
                                    }
                                }

                            // Pre-calculate values for graphicsLayer to avoid reading state during composition
                            val navBarTotalHeight = bottomInset + NavigationBarHeight

                            if (!showRail && shouldShowNavigationBar && currentRoute != "wrapped") {
                                Box {
                                    if (activePlayerConnection != null && !showAccountDialog && !accountMenuClosing) {
                                        BottomSheetPlayer(
                                            state = playerBottomSheetState,
                                            navController = navController,
                                            pureBlack = pureBlack,
                                        )
                                    }

                                    AppNavigationBar(
                                        navigationItems = navigationItems,
                                        currentRoute = currentRoute,
                                        onItemClick = onNavItemClick,
                                        pureBlack = pureBlack,
                                        slimNav = slimNav,
                                        onSearchLongClick = onSearchLongClick,
                                        onHomeLongHold = { showAccountDialog = true },
                                        onMenuClick = { showAccountDialog = !showAccountDialog },
                                        onMenuDismiss = { showAccountDialog = false },
                                        menuExpanded = showAccountDialog,
                                        backdrop = navigationBackdrop,
                                        menuPanel = {
                                            AccountSettings(
                                                navController = navController,
                                                onClose = {
                                                    showAccountDialog = false
                                                    homeViewModel.refresh()
                                                    if (openSettingsAfterAccountClose) {
                                                        openSettingsAfterAccountClose = false
                                                        navController.navigate("settings") { launchSingleTop = true }
                                                    }
                                                },
                                                latestVersionName = latestVersionName,
                                                latestVersionCode = latestVersionCode,
                                                onSettingsClick = {
                                                    showAccountDialog = false
                                                    homeViewModel.refresh()
                                                    openSettingsAfterAccountClose = false
                                                    navController.navigate("settings") { launchSingleTop = true }
                                                },
                                                compact = false,
                                            )
                                        },
                                        bottomInset = bottomInset,
                                        glassStyle = glassNavigation,
                                        collapseOnScroll = navCollapseOnScroll,
                                        keepExpanded = navKeepExpanded,
                                        fluidInteraction = navFluidInteraction,
                                        collapseProgress = topAppBarScrollBehavior.state.collapsedFraction,
                                        style = navStyle,
                                        modifier =
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .height(bottomInset + navPadding + floatingBarClearance)
                                                // Use graphicsLayer instead of offset to avoid recomposition
                                                // graphicsLayer runs during draw phase, not composition phase
                                                .graphicsLayer {
                                                    val navBarHeightPx = navigationBarHeight.toPx()
                                                    val totalHeightPx = navBarTotalHeight.toPx()

                                                    translationY =
                                                        if (navBarHeightPx == 0f) {
                                                            totalHeightPx
                                                        } else {
                                                            // Read progress only during draw phase
                                                            val progress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                                            val slideOffset = totalHeightPx * progress
                                                            val hideOffset =
                                                                totalHeightPx * (1 - navBarHeightPx / NavigationBarHeight.toPx())
                                                            slideOffset + hideOffset
                                                        }
                                                },
                                    )

                                }
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            val onRailItemClick: (Screens, Boolean) -> Unit =
                                remember(navController, coroutineScope, topAppBarScrollBehavior, playerBottomSheetState) {
                                    { screen: Screens, isSelected: Boolean ->
                                        if (playerBottomSheetState.isExpanded) {
                                            playerBottomSheetState.collapseSoft()
                                        }

                                        if (isSelected) {
                                            navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                            coroutineScope.launch {
                                                topAppBarScrollBehavior.state.resetHeightOffset()
                                            }
                                        } else {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }

                            val onRailSearchLongClick: () -> Unit =
                                remember(navController) {
                                    {
                                        navController.navigate("recognition") {
                                            launchSingleTop = true
                                        }
                                    }
                                }

                            if (showRail && currentRoute != "wrapped") {
                                AppNavigationRail(
                                    navigationItems = navigationItems,
                                    currentRoute = currentRoute,
                                    onItemClick = onRailItemClick,
                                    pureBlack = pureBlack,
                                    onSearchLongClick = onRailSearchLongClick,
                                    onHomeLongHold = { showAccountDialog = true },
                                )
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .then(
                                        if (navStyle != NavigationBarStyle.CLASSIC) {
                                            Modifier.backdropSource(navigationBackdrop)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                // NavHost with animations (Material 3 Expressive style)
                                NavHost(
                                    navController = navController,
                                    startDestination = NavigationConfig.screens(visibleNavigationTabs)
                                        .firstOrNull { it.route == NavigationConfig.route(tabOpenedFromShortcut ?: defaultOpenTab) }
                                        ?.route ?: navigationItems.first().route,
                                    enterTransition = {
                                        val currentRouteIndex = routeIndexMap[targetState.destination.route] ?: -1
                                        val previousRouteIndex = routeIndexMap[initialState.destination.route] ?: -1

                                        if (targetState.destination.route?.startsWith("settings") == true) {
                                            slideInHorizontally(
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                                                ),
                                            ) { it / 20 } + fadeIn(tween(180))
                                        } else if (currentRouteIndex == -1 || currentRouteIndex > previousRouteIndex) {
                                            slideInHorizontally { it / 8 } + fadeIn(tween(200))
                                        } else {
                                            slideInHorizontally { -it / 8 } + fadeIn(tween(200))
                                        }
                                    },
                                    exitTransition = {
                                        val currentRouteIndex = routeIndexMap[initialState.destination.route] ?: -1
                                        val targetRouteIndex = routeIndexMap[targetState.destination.route] ?: -1

                                        if (initialState.destination.route?.startsWith("settings") == true) {
                                            slideOutHorizontally(
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                                                ),
                                            ) { -it / 20 } + fadeOut(tween(160))
                                        } else if (targetRouteIndex == -1 || targetRouteIndex > currentRouteIndex) {
                                            slideOutHorizontally { -it / 8 } + fadeOut(tween(200))
                                        } else {
                                            slideOutHorizontally { it / 8 } + fadeOut(tween(200))
                                        }
                                    },
                                    popEnterTransition = {
                                        val currentRouteIndex = routeIndexMap[targetState.destination.route] ?: -1
                                        val previousRouteIndex = routeIndexMap[initialState.destination.route] ?: -1

                                        if (targetState.destination.route?.startsWith("settings") == true) {
                                            slideInHorizontally(
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                                                ),
                                            ) { it / 20 } + fadeIn(tween(180))
                                        } else if (previousRouteIndex != -1 && previousRouteIndex < currentRouteIndex) {
                                            slideInHorizontally { it / 8 } + fadeIn(tween(200))
                                        } else {
                                            slideInHorizontally { -it / 8 } + fadeIn(tween(200))
                                        }
                                    },
                                    popExitTransition = {
                                        val currentRouteIndex = routeIndexMap[initialState.destination.route] ?: -1
                                        val targetRouteIndex = routeIndexMap[targetState.destination.route] ?: -1

                                        if (initialState.destination.route?.startsWith("settings") == true) {
                                            slideOutHorizontally(
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                                                ),
                                            ) { -it / 20 } + fadeOut(tween(160))
                                        } else if (currentRouteIndex != -1 && currentRouteIndex < targetRouteIndex) {
                                            slideOutHorizontally { -it / 8 } + fadeOut(tween(200))
                                        } else {
                                            slideOutHorizontally { it / 8 } + fadeOut(tween(200))
                                        }
                                    },
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                ) {
                                    navigationBuilder(
                                        navController = navController,
                                        scrollBehavior = topAppBarScrollBehavior,
                                        latestVersionName = latestVersionName,
                                        latestVersionCode = latestVersionCode,
                                        activity = this@MainActivity,
                                        snackbarHostState = snackbarHostState,
                                        onReplayOnboarding = { replayingOnboarding = true },
                                    )
                                }
                            }
                        }
                    }
                    }

                    if ((showRail || !shouldShowNavigationBar) &&
                        currentRoute != "wrapped" &&
                        activePlayerConnection != null
                    ) {
                        BottomSheetPlayer(
                            state = playerBottomSheetState,
                            navController = navController,
                            modifier = Modifier.fillMaxSize(),
                            pureBlack = pureBlack,
                        )
                    }

                    BottomSheetMenu(
                        state = menuState,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    BottomSheetPage(
                        state = bottomSheetPageState,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    sharedSong?.let { song ->
                        playerConnection?.let {
                            Dialog(
                                onDismissRequest = { sharedSong = null },
                                properties = DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                Surface(
                                    modifier = Modifier.padding(24.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = AlertDialogDefaults.containerColor,
                                    tonalElevation = AlertDialogDefaults.TonalElevation,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        YouTubeSongMenu(
                                            song = song,
                                            onDismiss = { sharedSong = null },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!showChangelog.value && !isPlaybackActive) {
                        availableUpdate?.let { update ->
                            val dismissUpdate: () -> Unit = {
                                availableUpdate = null
                                lifecycleScope.launch {
                                    safeDataStoreEdit {
                                        it[update.dismissalKey] = update.release.tagName
                                    }
                                }
                            }
                            val updateSummary = ReleaseNotes.summarize(
                                description = update.release.description,
                                versionName = update.release.versionName,
                                isKmp = update.isKmp,
                            )
                            com.metrolist.music.ui.component.HuniUpdateDialog(
                                summary = updateSummary,
                                currentVersionName = BuildConfig.BASE_VERSION_NAME,
                                isKmp = update.isKmp,
                                onDismiss = dismissUpdate,
                                onViewChangelog = {
                                    availableUpdate = null
                                    showChangelog.value = true
                                },
                                onUpdate = {
                                    dismissUpdate()
                                    UpdateInstaller.startDownload(this@MainActivity, update.release)
                                },
                            )
                        }
                    }

                    if (installState !is UpdateInstallState.Idle) {
                        UpdateInstallDialog(
                            state = installState,
                            onCancel = UpdateInstaller::cancelDownload,
                            onRetry = { UpdateInstaller.retry(this@MainActivity) },
                            onInstall = { UpdateInstaller.installDownloaded(this@MainActivity) },
                            onOpenSettings = {
                                runCatching {
                                    unknownSourcesLauncher.launch(
                                        Intent(
                                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:${packageName}"),
                                        ),
                                    )
                                }
                            },
                            onDismiss = UpdateInstaller::dismiss,
                        )
                    }

                    // Free-pick reminder: shown once, never above onboarding or another dialog.
                    val freePickCategories = com.metrolist.music.utils.CosmeticCatalog
                        .unusedFreePickCategories(cosmeticsState.freePicksUsed)
                    val otherOverlayVisible = showCrashReport || showChangelog.value ||
                        availableUpdate != null || installState !is UpdateInstallState.Idle ||
                        showAccountDialog || sharedSong != null ||
                        rewardsState.pendingTrophies.isNotEmpty() || !rewardsState.roadmapIntroSeen
                    if (!freePickPopupSeen && cosmeticsState.isLoaded &&
                        freePickCategories.isNotEmpty() && !otherOverlayVisible
                    ) {
                        androidx.compose.runtime.LaunchedEffect(freePickCategories) {
                            setFreePickPopupSeen(true)
                            navController.navigate("settings/free_picks")
                        }
                    }

                    AchievementCelebrationHost()
                    RoadmapIntroHost(navController)

                }
            }
            }
        }
    }

    /**
     * Handles the ACTION_RECOGNITION intent sent from the Music Recognizer Widget.
     * Always navigates to the recognition screen to show the result.
     */
    private fun handleRecognitionIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (intent.action != ACTION_RECOGNITION) return
        val autoStart = intent.getBooleanExtra(EXTRA_AUTO_START_RECOGNITION, false)
        intent.action = null
        intent.removeExtra(EXTRA_AUTO_START_RECOGNITION)
        navController.navigate(if (autoStart) "recognition?autoStart=true" else "recognition") {
            launchSingleTop = true
        }
    }

    private sealed class WidgetTargetRoute(val route: String) {
        data class LocalPlaylist(val id: String) : WidgetTargetRoute("local_playlist/$id")
        data class OnlinePlaylist(val id: String) : WidgetTargetRoute("online_playlist/$id")
        data object LikedSongs : WidgetTargetRoute("auto_playlist/liked")
        data object DownloadedSongs : WidgetTargetRoute("auto_playlist/downloaded")
        data class TopSongs(val limit: String) : WidgetTargetRoute("top_playlist/$limit")
    }

    private fun handleWidgetTargetIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (intent.action != ACTION_OPEN_WIDGET_TARGET) return

        val targetType = intent.getStringExtra(EXTRA_WIDGET_TARGET_TYPE)
        val targetId = intent.getStringExtra(EXTRA_WIDGET_TARGET_ID)
        intent.action = null
        intent.removeExtra(EXTRA_WIDGET_TARGET_TYPE)
        intent.removeExtra(EXTRA_WIDGET_TARGET_ID)

        val normalizedTargetId = targetId?.takeIf { it.isNotBlank() }

        val targetRoute = when (targetType) {
            PlaylistWidgetReceiver.TARGET_TYPE_LOCAL ->
                normalizedTargetId?.let { WidgetTargetRoute.LocalPlaylist(it) }

            PlaylistWidgetReceiver.TARGET_TYPE_ONLINE ->
                normalizedTargetId?.let { WidgetTargetRoute.OnlinePlaylist(it) }

            PlaylistWidgetReceiver.TARGET_TYPE_LIKED ->
                WidgetTargetRoute.LikedSongs

            PlaylistWidgetReceiver.TARGET_TYPE_DOWNLOADED ->
                WidgetTargetRoute.DownloadedSongs

            PlaylistWidgetReceiver.TARGET_TYPE_TOP ->
                WidgetTargetRoute.TopSongs(normalizedTargetId ?: "50")

            else -> null
        } ?: return

        navController.navigate(targetRoute.route)
    }

    private fun handleDeepLinkIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri() ?: return
        intent.data = null
        intent.removeExtra(Intent.EXTRA_TEXT)
        val coroutineScope = lifecycle.coroutineScope

        val listenCode =
            uri.getQueryParameter("code")
                ?: uri.getQueryParameter("room")
                ?: uri.pathSegments.getOrNull(1)
        val isListenLink = uri.pathSegments.firstOrNull() == "listen" || uri.host?.equals("listen", ignoreCase = true) == true
        if (!listenCode.isNullOrBlank() && isListenLink) {
            val username = dataStore.get(ListenTogetherUsernameKey, "").ifBlank { "Guest" }
            listenTogetherManager.joinRoom(listenCode, username)
            return
        }

        when (val path = uri.pathSegments.firstOrNull()) {
            "playlist" -> {
                val playlistId = uri.getQueryParameter("list")
                if (playlistId.isNullOrBlank() || playlistId.equals("null", ignoreCase = true)) {
                    Toast.makeText(this, R.string.playlist_unavailable, Toast.LENGTH_SHORT).show()
                    return
                }

                if (playlistId.startsWith("OLAK5uy_")) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .albumSongs(playlistId)
                            .onSuccess { songs ->
                                songs.firstOrNull()?.album?.id?.let { browseId ->
                                    withContext(Dispatchers.Main) {
                                        navController.navigate("album/$browseId")
                                    }
                                }
                            }.onFailure { reportException(it) }
                    }
                } else {
                    navController.navigate("online_playlist/$playlistId")
                }
            }

            "browse" -> {
                uri.lastPathSegment?.let { browseId ->
                    navController.navigate("album/$browseId")
                }
            }

            "channel", "c" -> {
                uri.lastPathSegment?.let { artistId ->
                    navController.navigate("artist/$artistId")
                }
            }

            "search" -> {
                uri.getQueryParameter("q")?.let {
                    navController.navigate(SearchRoutes.resultRoute(it))
                }
            }

            else -> {
                val videoId =
                    when {
                        path == "watch" -> uri.getQueryParameter("v")
                        uri.host == "youtu.be" -> uri.pathSegments.firstOrNull()
                        else -> null
                    }

                val playlistId = uri.getQueryParameter("list")

                if (videoId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .queue(listOf(videoId), playlistId)
                            .onSuccess { queue ->
                                withContext(Dispatchers.Main) {
                                    playerConnection?.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = queue.firstOrNull()?.id, playlistId = playlistId),
                                            queue.firstOrNull()?.toMediaMetadata(),
                                        ),
                                    )
                                }
                            }.onFailure {
                                reportException(it)
                            }
                    }
                } else if (playlistId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .queue(null, playlistId)
                            .onSuccess { queue ->
                                val firstItem = queue.firstOrNull()
                                withContext(Dispatchers.Main) {
                                    playerConnection?.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = firstItem?.id, playlistId = playlistId),
                                            firstItem?.toMediaMetadata(),
                                        ),
                                    )
                                }
                            }.onFailure {
                                reportException(it)
                            }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-assert the theme's status bar icons after returning from other screens.
        lastAppliedDarkTheme?.let { setSystemBarAppearance(it) }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            window.statusBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            window.navigationBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalNavController = staticCompositionLocalOf<NavController> { error("No NavController provided") }
val LocalPlayerConnection = staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalOptionalPlayerConnection = staticCompositionLocalOf<PlayerConnection?> { null }
val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalListenTogetherManager = staticCompositionLocalOf<com.metrolist.music.listentogether.ListenTogetherManager?> { null }
val LocalChangelogState = staticCompositionLocalOf<MutableState<Boolean>> { error("No LocalChangelogState provided") }
val LocalArtistNameAliases = staticCompositionLocalOf<Map<String, String>> { emptyMap() }
val LocalIsPlayerExpanded = compositionLocalOf { false }
