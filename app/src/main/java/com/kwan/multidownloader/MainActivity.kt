package com.kwan.multidownloader

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.data.settings.Settings
import com.kwan.multidownloader.data.settings.SettingsRepository
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.playback.toPlayable
import com.kwan.multidownloader.share.ShareShortcuts
import com.kwan.multidownloader.ui.components.AppTopBar
import com.kwan.multidownloader.ui.components.BottomEdgeBlur
import com.kwan.multidownloader.ui.components.CompactNavigationBar
import com.kwan.multidownloader.ui.components.CompactNavigationBarItem
import com.kwan.multidownloader.ui.components.FirstRunNotice
import com.kwan.multidownloader.ui.components.FloatingBarBottomMargin
import com.kwan.multidownloader.ui.components.FloatingBarMaxWidth
import com.kwan.multidownloader.ui.components.FloatingBarSideMargin
import com.kwan.multidownloader.ui.components.FloatingNavigationBar
import com.kwan.multidownloader.ui.components.FloatingNavigationBarItem
import com.kwan.multidownloader.ui.components.LocalBottomBarStyle
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalPlayingMedia
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.PlayingMedia
import com.kwan.multidownloader.ui.components.ProvideGlass
import com.kwan.multidownloader.ui.components.dropUnlessResumed
import com.kwan.multidownloader.ui.downloads.DownloadDialogs
import com.kwan.multidownloader.ui.downloads.DownloadsScreen
import com.kwan.multidownloader.ui.downloads.DownloadsTab
import com.kwan.multidownloader.ui.downloads.DownloadsViewModel
import com.kwan.multidownloader.ui.downloads.mediaActions
import com.kwan.multidownloader.ui.downloads.rowActions
import com.kwan.multidownloader.ui.home.DownloadedTracksScreen
import com.kwan.multidownloader.ui.home.FolderScreen
import com.kwan.multidownloader.ui.home.HomeScreen
import com.kwan.multidownloader.ui.home.HomeTab
import com.kwan.multidownloader.ui.home.PlaylistScreen
import com.kwan.multidownloader.ui.language.AppLanguage
import com.kwan.multidownloader.ui.player.FullScreenPlayer
import com.kwan.multidownloader.ui.player.MiniPlayer
import com.kwan.multidownloader.ui.player.PlayerViewModel
import com.kwan.multidownloader.ui.settings.AppIcon
import com.kwan.multidownloader.ui.settings.GlassScreen
import com.kwan.multidownloader.ui.settings.LicencesScreen
import com.kwan.multidownloader.ui.settings.SettingsPage
import com.kwan.multidownloader.ui.settings.SettingsPageScreen
import com.kwan.multidownloader.ui.settings.SettingsScreen
import com.kwan.multidownloader.ui.setup.SetupScreen
import com.kwan.multidownloader.ui.theme.AppTheme
import com.kwan.multidownloader.ui.theme.softTint
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.android.ext.android.inject
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** The Home tab's own back stack: Home, and the phone folders opened from it. */
@Serializable
object HomeGraph

@Serializable
object HomeRoute

/** A phone folder of audio, opened from Home; [name] is the top bar's title. */
@Serializable
data class FolderRoute(val bucketId: Long, val name: String)

/** Every finished download as a track list, opened from Home's See all. */
@Serializable
object DownloadedTracksRoute

/** A playlist, opened from Home. It draws its own top bar, since its name can change there. */
@Serializable
data class PlaylistRoute(val id: Long)

/** Paste a link and download it. */
@Serializable
object DownloadRoute

/** Downloads: active, completed and failed. */
@Serializable
object LibraryRoute

/** The Settings tab's own back stack: the list, its pages, and Glass and Licences under them. */
@Serializable
object SettingsGraph

/** The Settings list. */
@Serializable
object SettingsRoute

/** A page of settings, opened from the list; the top bar shows its title. */
@Serializable
data class SettingsPageRoute(val page: SettingsPage)

/** Opened from Settings → About. */
@Serializable
object LicencesRoute

/** Opened from Settings → Appearance. */
@Serializable
object GlassRoute

/**
 * A bottom-bar tab. [route] is its screen or its graph; [start] is the screen tapping the tab
 * again goes back to, for a tab with screens under it.
 */
private data class TopLevelRoute(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val titleRes: Int = labelRes,
    val start: Any = route,
)

private val topLevelRoutes = listOf(
    TopLevelRoute(HomeGraph, R.string.nav_home, Icons.Filled.Home, titleRes = R.string.app_name, start = HomeRoute),
    TopLevelRoute(DownloadRoute, R.string.nav_download, Icons.Filled.Download),
    TopLevelRoute(LibraryRoute, R.string.nav_library, Icons.Filled.VideoLibrary),
    TopLevelRoute(SettingsGraph, R.string.nav_settings, Icons.Filled.Settings, start = SettingsRoute),
)

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    /** Bumped whenever a notification asks to open the Downloads tab. */
    private var openDownloadsRequests by mutableIntStateOf(0)

    /** Bumped whenever the player's notification asks to open the full-screen player. */
    private var openPlayerRequests by mutableIntStateOf(0)

    /** The Library tab the last download notification asked for. */
    private var openDownloadsTab by mutableStateOf(DownloadsTab.ACTIVE)

    private val settingsRepository: SettingsRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps the launch theme for Theme.MultiDownloader.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Hold the splash until settings load, so the theme and first-run notice don't pop in a frame late.
        var settingsLoaded = false
        splash.setKeepOnScreenCondition { !settingsLoaded }
        lifecycleScope.launch {
            settingsRepository.settings.first()
            settingsLoaded = true
        }
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            AppTheme {
                AppRoot(openDownloadsRequests = openDownloadsRequests, openDownloadsTab = openDownloadsTab, openPlayerRequests = openPlayerRequests)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // A new app icon is put on the home screen once the app is out of sight (see AppIcon.choose).
        if (!isChangingConfigurations && AppIcon.applyChosen(this)) ShareShortcuts.publish(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** A tap on one of the app's notifications: the player's opens the player, a download's its Library tab. */
    private fun handleIntent(intent: Intent?) {
        val action = intent?.action ?: return
        when {
            action == ACTION_OPEN_PLAYER -> openPlayerRequests++
            action.startsWith(ACTION_OPEN_DOWNLOADS) -> {
                openDownloadsTab = intent.getStringExtra(EXTRA_DOWNLOADS_TAB)
                    ?.let { name -> DownloadsTab.entries.firstOrNull { it.name == name } }
                    ?: DownloadsTab.ACTIVE
                openDownloadsRequests++
            }
        }
    }

    companion object {
        /** The player notification's tap. */
        const val ACTION_OPEN_PLAYER = "com.kwan.multidownloader.OPEN_PLAYER"
        /** A download notification's tap, followed by ".<tab name>" so each tab's intent is its own. */
        const val ACTION_OPEN_DOWNLOADS = "com.kwan.multidownloader.OPEN_DOWNLOADS"
        /** Which Library tab to open: a [DownloadsTab] name. */
        const val EXTRA_DOWNLOADS_TAB = "downloads_tab"
    }
}

@Composable
private fun AppRoot(
    openDownloadsRequests: Int,
    openDownloadsTab: DownloadsTab,
    openPlayerRequests: Int,
    settingsRepository: SettingsRepository = koinInject(),
) {
    val navController = rememberNavController()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
    // A new install, or the first start after updating to a version with setup: setup instead of the
    // app until it's finished. Its own glass, with nothing floating to bend.
    val loaded = settings
    if (loaded != null && !loaded.setupDone) {
        ProvideGlass(loaded.glass, backdrop = null) { SetupScreen(loaded) }
        return
    }
    val barStyle = (settings ?: Settings()).shownBottomBar
    val floating = barStyle == BottomBarStyle.FLOATING
    // Height of what floats over the content's bottom edge (Floating bar, mini player, their margins
    // and the system navigation bar), less the keyboard that covers them when it's open.
    val density = LocalDensity.current
    var floatingOverlayPx by remember { mutableIntStateOf(0) }
    val imePx = WindowInsets.ime.getBottom(density)
    val bottomContentPadding = with(density) { (floatingOverlayPx - imePx).coerceAtLeast(0).toDp() }
    val backStackEntry = navController.currentBackStackEntryAsState().value
    val destination = backStackEntry?.destination
    val onLicences = destination?.hasRoute(LicencesRoute::class) == true
    val onGlass = destination?.hasRoute(GlassRoute::class) == true
    val onLibrary = destination?.hasRoute(LibraryRoute::class) == true
    val onPlaylist = destination?.hasRoute(PlaylistRoute::class) == true
    // The shared top bar's scroll state, one per screen and kept while it's on the back stack, so going
    // back to a scrolled list keeps the bar tinted.
    val topBarStates = remember { mutableMapOf<String, TopAppBarState>() }
    val topBarState = topBarStates.getOrPut(backStackEntry?.id.orEmpty()) { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
    val topBarScroll = TopAppBarDefaults.pinnedScrollBehavior(topBarState)
    val current = topLevelRoutes.firstOrNull { item -> destination?.hierarchy?.any { it.hasRoute(item.route::class) } == true }
        ?: topLevelRoutes.first()
    val folder = backStackEntry?.takeIf { destination?.hasRoute(FolderRoute::class) == true }?.toRoute<FolderRoute>()
    // Screens opened from a tab get a back arrow: Licences (from Settings) and a folder (from Home).
    val onDownloadedTracks = destination?.hasRoute(DownloadedTracksRoute::class) == true
    val settingsPage = backStackEntry?.takeIf { destination?.hasRoute(SettingsPageRoute::class) == true }
        ?.toRoute<SettingsPageRoute>()?.page
    val nested = onLicences || onGlass || folder != null || onDownloadedTracks || settingsPage != null
    val title = folder?.name ?: stringResource(
        when {
            settingsPage != null -> settingsPage.titleRes
            onLicences -> R.string.licences_title
            onGlass -> R.string.settings_glass
            onDownloadedTracks -> R.string.home_all_downloads
            else -> current.titleRes
        },
    )
    val context = LocalContext.current
    var askedForNotifications by rememberSaveable { mutableStateOf(false) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    // Activity-wide, so the player's ⋮ menu can clip, rename and delete from any tab.
    val downloadsViewModel: DownloadsViewModel = koinViewModel()
    val playerViewModel: PlayerViewModel = koinViewModel()
    val nowPlaying by playerViewModel.nowPlaying.collectAsStateWithLifecycle()
    val playerExpanded by playerViewModel.expanded.collectAsStateWithLifecycle()
    val player by playerViewModel.player.collectAsStateWithLifecycle()
    val isFavorite by playerViewModel.isFavorite.collectAsStateWithLifecycle()
    val sleepTimer by playerViewModel.sleepTimer.collectAsStateWithLifecycle()
    val userPlaylists by playerViewModel.userPlaylists.collectAsStateWithLifecycle()
    val playlistsWithCurrent by playerViewModel.playlistsWithCurrent.collectAsStateWithLifecycle()

    LaunchedEffect(openPlayerRequests) {
        if (openPlayerRequests > 0) playerViewModel.expand()
    }
    LaunchedEffect(openDownloadsRequests) {
        if (openDownloadsRequests > 0) {
            // Library on the notification's tab, with the full-screen player out of the way.
            playerViewModel.collapse()
            downloadsViewModel.selectTab(openDownloadsTab)
            navController.navigateTopLevel(LibraryRoute)
        }
    }

    // Tapping the song that's already in the player opens the full-screen player instead of
    // starting it, or its list, over.
    val play: (List<PlayableMedia>, Int) -> Unit = { items, startIndex ->
        if (items.getOrNull(startIndex)?.id == nowPlaying?.media?.id) playerViewModel.expand()
        else playerViewModel.play(items, startIndex)
    }
    val resources = LocalResources.current
    val playNext: (List<PlayableMedia>) -> Unit = { items ->
        playerViewModel.playNext(items)
        Toast.makeText(context, R.string.queue_play_next_done, Toast.LENGTH_SHORT).show()
    }
    val addToQueue: (List<PlayableMedia>) -> Unit = { items ->
        val added = playerViewModel.addToQueue(items)
        val message = if (added > 0) resources.getQuantityString(R.plurals.queue_added, added, added)
        else resources.getString(R.string.queue_already)
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // What the floating glass (bottom bar, mini player) bends: the screen content, recorded by the NavHost.
    val appBackdrop = rememberHazeState()
    CompositionLocalProvider(
        LocalPlayingMedia provides nowPlaying?.let { PlayingMedia(it.media.id, moving = !it.showPlay) },
        LocalBottomBarStyle provides barStyle,
        LocalBottomContentPadding provides if (floating) bottomContentPadding + 8.dp else 0.dp,
    ) {
    ProvideGlass(settings?.glass ?: Settings().glass, appBackdrop) {
    // Inside the glass provider, so the Clip sheet and the dialogs are glass too.
    DownloadDialogs(downloadsViewModel)

    // First launch: personal-use / copyright notice before anything else (settings loaded, not yet accepted).
    if (settings?.noticeAccepted == false) {
        val scope = rememberCoroutineScope()
        FirstRunNotice(onAccept = { scope.launch { settingsRepository.update { it.copy(noticeAccepted = true) } } })
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        // Floating: the content runs to the bottom edge, behind the bar, and each scrolling screen
        // leaves LocalBottomContentPadding after its last item instead.
        // No top inset either: the shared bar covers the status bar itself, and Library and Playlist,
        // which draw their own bars, run theirs behind it so their scrolled tint reaches the top edge.
        contentWindowInsets = if (floating) {
            ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal)
        } else {
            ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        },
        // Downloads draws its own top bar, with search.
        topBar = {
            // The bar is outside the NavHost, so guard back with the screen's own entry, not the activity.
            val popBack: () -> Unit = { navController.popBackStack() }
            val onBack = if (nested && backStackEntry != null) popBack.dropUnlessResumed(backStackEntry) else null
            if (!onLibrary && !onPlaylist) AppTopBar(title = title, onBack = onBack, scrollBehavior = topBarScroll)
        },
        bottomBar = bottomBar@{
            if (floating) return@bottomBar
            val playing = nowPlaying
            val showMiniPlayer = playing != null && !playerExpanded
            // Nothing at all when there's nothing to show (Licences, no player): an empty Column still
            // counts as a 0dp bar, and the Scaffold would then leave no room for the system navigation bar.
            if (showMiniPlayer || !onLicences) Column {
                if (playing != null && showMiniPlayer) {
                    MiniPlayer(
                        nowPlaying = playing,
                        position = playerViewModel::position,
                        onExpand = playerViewModel::expand,
                        onPlayPause = playerViewModel::togglePlayPause,
                        onClose = playerViewModel::close,
                        // Clear of side nav buttons and cutouts in landscape, like the tab bar below it.
                        // Licences has no tab bar to sit on, so it clears the bottom bar too.
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.systemBars.union(WindowInsets.displayCutout).only(
                                if (onLicences) WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                else WindowInsetsSides.Horizontal,
                            ),
                        ),
                    )
                }
                if (!onLicences) BottomBar(navController)
            }
        },
    ) { innerPadding ->
        // Glass: the content runs under the shared top bar, which bends it; each screen starts its
        // scrolling content the bar's height lower (LocalTopContentPadding) so nothing starts hidden.
        val underTopBar = settings?.glass?.enabled == true
        val layoutDirection = LocalLayoutDirection.current
        val navPadding = if (underTopBar) {
            PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                bottom = innerPadding.calculateBottomPadding(),
            )
        } else {
            innerPadding
        }
        CompositionLocalProvider(
            LocalTopContentPadding provides if (underTopBar) innerPadding.calculateTopPadding() else 0.dp,
        ) {
        NavHost(
            navController = navController,
            startDestination = HomeGraph,
            // Consume what the bars already cover, so the keyboard only adds the part above them:
            // a scrolling screen then shrinks to fit and can bring its focused field into view.
            modifier = Modifier
                .padding(navPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                // Every screen's scrolling reaches the shared top bar from here, so none needs wiring.
                .nestedScroll(topBarScroll.nestedScrollConnection)
                // Recorded with the page colour under it, so glass over it bends the screen as seen.
                .hazeSource(appBackdrop)
                .background(MaterialTheme.colorScheme.surface),
        ) {
            navigation<HomeGraph>(startDestination = HomeRoute) {
                composable<HomeRoute> {
                    HomeTab(
                        onPlay = play,
                        onPlayNext = playNext,
                        onAddToQueue = addToQueue,
                        onOpenFolder = { navController.navigate(FolderRoute(it.bucketId, it.name)) },
                        onSeeAllDownloads = { navController.navigate(DownloadedTracksRoute) },
                        onOpenPlaylist = { navController.navigate(PlaylistRoute(it)) },
                        downloadsViewModel = downloadsViewModel,
                    )
                }
                composable<FolderRoute> { entry ->
                    FolderScreen(
                        bucketId = entry.toRoute<FolderRoute>().bucketId,
                        onPlay = play,
                        onPlayAll = { playerViewModel.play(it) },
                        onAddToQueue = addToQueue,
                        onPlayNext = playNext,
                        onClip = downloadsViewModel::startClip,
                        onEmpty = { navController.popBackStack() },
                    )
                }
                composable<DownloadedTracksRoute> {
                    DownloadedTracksScreen(
                        downloadsViewModel = downloadsViewModel,
                        onPlay = play,
                        onPlayAll = { playerViewModel.play(it) },
                        onAddToQueue = addToQueue,
                        onPlayNext = playNext,
                    )
                }
                composable<PlaylistRoute> { entry ->
                    val popBack: () -> Unit = { navController.popBackStack() }
                    PlaylistScreen(
                        playlistId = entry.toRoute<PlaylistRoute>().id,
                        onBack = popBack.dropUnlessResumed(entry),
                        onGone = popBack.dropUnlessResumed(entry),
                        onPlay = play,
                        onPlayAll = { playerViewModel.play(it) },
                        onAddToQueue = addToQueue,
                        onPlayNext = playNext,
                    )
                }
            }
            composable<DownloadRoute> {
                HomeScreen(onEnqueued = {
                    Toast.makeText(context, R.string.added_to_queue, Toast.LENGTH_SHORT).show()
                    // Ask for POST_NOTIFICATIONS (33+) the first time a download is queued.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedForNotifications &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        askedForNotifications = true
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    navController.navigateTopLevel(LibraryRoute)
                })
            }
            composable<LibraryRoute> {
                DownloadsScreen(
                    viewModel = downloadsViewModel,
                    onPlay = { item -> item.toPlayable()?.let { play(listOf(it), 0) } },
                    onAddToQueue = { items -> addToQueue(items.mapNotNull { it.toPlayable() }) },
                    onPlayNext = { items -> playNext(items.mapNotNull { it.toPlayable() }) },
                )
            }
            navigation<SettingsGraph>(startDestination = SettingsRoute) {
                composable<SettingsRoute> {
                    SettingsScreen(onOpenPage = { navController.navigate(SettingsPageRoute(it)) })
                }
                composable<SettingsPageRoute> { entry ->
                    SettingsPageScreen(
                        page = entry.toRoute<SettingsPageRoute>().page,
                        onOpenGlass = { navController.navigate(GlassRoute) },
                        onOpenLicences = { navController.navigate(LicencesRoute) },
                    )
                }
                composable<GlassRoute> {
                    GlassScreen()
                }
                composable<LicencesRoute> {
                    LicencesScreen()
                }
            }
        }
        }
    }

    if (floating) {
        val playing = nowPlaying
        // Glass on or off: a blur along the screen's bottom edge, under the bar (its margin and the
        // system navigation bar), fading out by the bar's bottom edge; nothing behind the bar itself.
        val bottomInset = with(density) {
            WindowInsets.systemBars.union(WindowInsets.displayCutout).getBottom(density).toDp()
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomInset + FloatingBarBottomMargin),
        ) {
            BottomEdgeBlur(appBackdrop)
        }
        // Mini player and tab bar float together over the content, 16dp in from the sides (the mini
        // player pads itself 8dp, the bar gets the other 8dp here) and 12dp above the system bars.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { floatingOverlayPx = it.height }
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .padding(start = 8.dp, end = 8.dp, bottom = FloatingBarBottomMargin)
                .widthIn(max = FloatingBarMaxWidth)
                .fillMaxWidth(),
        ) {
            if (playing != null && !playerExpanded) {
                MiniPlayer(
                    nowPlaying = playing,
                    position = playerViewModel::position,
                    onExpand = playerViewModel::expand,
                    onPlayPause = playerViewModel::togglePlayPause,
                    onClose = playerViewModel::close,
                )
            }
            if (!onLicences) {
                BottomBar(navController, modifier = Modifier.padding(horizontal = FloatingBarSideMargin - 8.dp))
            }
        }
    }

    AnimatedVisibility(
        visible = playerExpanded && nowPlaying != null,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
    ) {
        val playing = nowPlaying ?: return@AnimatedVisibility
        FullScreenPlayer(
            // Recorded above the screen, so a glass sheet opened from the player bends the player.
            modifier = Modifier.hazeSource(appBackdrop, zIndex = 1f),
            nowPlaying = playing,
            player = player,
            position = playerViewModel::position,
            actions = playing.download?.let { rowActions(it, downloadsViewModel, context, inPlayer = true) }
                ?: mediaActions(playing.media, context, onClip = downloadsViewModel::startClip, inPlayer = true),
            onCollapse = playerViewModel::collapse,
            onPlayPause = playerViewModel::togglePlayPause,
            onSeek = playerViewModel::seekTo,
            onVideoEnabled = playerViewModel::setVideoEnabled,
            onNext = playerViewModel::next,
            onPrevious = playerViewModel::previous,
            onPlayQueueItem = playerViewModel::playQueueItem,
            onRemoveFromQueue = playerViewModel::removeFromQueue,
            onMoveInQueue = playerViewModel::moveInQueue,
            isFavorite = isFavorite,
            onToggleFavorite = { playerViewModel.toggleFavorite(playing.media, isFavorite) },
            playlists = userPlaylists,
            playlistsWithCurrent = playlistsWithCurrent,
            onTogglePlaylist = { playerViewModel.togglePlaylist(it.id, playing.media, it.id in playlistsWithCurrent) },
            onCreatePlaylist = { playerViewModel.createPlaylistWith(it, playing.media) },
            sleepTimer = sleepTimer,
            onPlayMode = playerViewModel::setPlayMode,
            onSleepIn = playerViewModel::sleepIn,
            onSleepAtEndOfTrack = playerViewModel::sleepAtEndOfTrack,
            onCancelSleepTimer = playerViewModel::cancelSleepTimer,
        )
    }
    }
    }
    }
}

@Composable
private fun BottomBar(navController: NavHostController, modifier: Modifier = Modifier) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    // A tab's graph holds the screens under it, so the tab stays selected on them.
    fun isSelected(item: TopLevelRoute) = destination?.hierarchy?.any { it.hasRoute(item.route::class) } == true
    // Another tab: its last screen. This tab again: back to its first screen (Home, the Settings list).
    fun onTab(item: TopLevelRoute) {
        if (isSelected(item)) navController.popBackStack(item.start, inclusive = false)
        else navController.navigateTopLevel(item.route)
    }

    when (LocalBottomBarStyle.current) {
        BottomBarStyle.FLOATING -> FloatingNavigationBar(
            selectedIndex = topLevelRoutes.indexOfFirst(::isSelected),
            itemCount = topLevelRoutes.size,
            modifier = modifier,
        ) {
            topLevelRoutes.forEach { item ->
                FloatingNavigationBarItem(
                    selected = isSelected(item),
                    onClick = { onTab(item) },
                    icon = item.icon,
                    label = stringResource(item.labelRes),
                )
            }
        }
        BottomBarStyle.COMPACT -> CompactNavigationBar(modifier = modifier) {
            topLevelRoutes.forEach { item ->
                CompactNavigationBarItem(
                    selected = isSelected(item),
                    onClick = { onTab(item) },
                    icon = item.icon,
                    label = stringResource(item.labelRes),
                )
            }
        }
        BottomBarStyle.FULL -> NavigationBar(modifier = modifier) {
            topLevelRoutes.forEach { item ->
                NavigationBarItem(
                    selected = isSelected(item),
                    onClick = { onTab(item) },
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(stringResource(item.labelRes)) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.softTint),
                )
            }
        }
    }
}

private fun NavHostController.navigateTopLevel(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
