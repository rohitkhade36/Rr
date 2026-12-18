package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MainTab
import com.example.ui.components.AddEpgDialog
import com.example.ui.components.AddPlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.EpgGuideScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.SignalTvTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val isInPipState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SignalTvTheme(darkTheme = settings.darkTheme) {
                SignalTvRoot(
                    viewModel = viewModel,
                    isInPipMode = isInPipState.value,
                    onRequestPip = { enterPipIfSupported() },
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState.value = isInPictureInPictureMode
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.isPlayerExpanded.value && viewModel.currentChannel.value != null) {
            enterPipIfSupported()
        }
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }
}

@Composable
private fun SignalTvRoot(
    viewModel: MainViewModel,
    isInPipMode: Boolean,
    onRequestPip: () -> Unit,
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val activePlaylist by viewModel.activePlaylist.collectAsStateWithLifecycle()
    val activePlaylistId by viewModel.activePlaylistId.collectAsStateWithLifecycle()
    val filteredChannels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val visibleChannelsBase by viewModel.visibleChannelsBase.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val availableCountries by viewModel.availableCountries.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteUrls by viewModel.favoriteUrls.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isGridMode by viewModel.isGridMode.collectAsStateWithLifecycle()
    val currentChannel by viewModel.currentChannel.collectAsStateWithLifecycle()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsStateWithLifecycle()
    val isFullscreen by viewModel.isFullscreen.collectAsStateWithLifecycle()
    val aspectMode by viewModel.aspectMode.collectAsStateWithLifecycle()
    val playerSnapshot by viewModel.playerSnapshot.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
    val epgSources by viewModel.epgSources.collectAsStateWithLifecycle()
    val epgRows by viewModel.epgRows.collectAsStateWithLifecycle()
    val epgWindowBounds by viewModel.epgWindowBounds.collectAsStateWithLifecycle()
    val selectedEpgDayOffset by viewModel.selectedEpgDayOffset.collectAsStateWithLifecycle()
    val totalProgramCount by viewModel.totalProgramCount.collectAsStateWithLifecycle()
    val nowNextByChannelId by viewModel.nowNextByChannelId.collectAsStateWithLifecycle()
    val currentPrograms by viewModel.currentChannelPrograms.collectAsStateWithLifecycle()
    val guideRefs by viewModel.guideRefs.collectAsStateWithLifecycle()
    val currentGuideRefs by viewModel.currentChannelGuideRefs.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var showAddEpgDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 800.dp

            val tabIcon: @Composable (MainTab, Boolean) -> Unit = { tab, selected ->
                val icon = when (tab) {
                    MainTab.LIVE -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
                    MainTab.GUIDE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                    MainTab.PLAYLISTS -> if (selected) Icons.Filled.PlaylistPlay else Icons.Outlined.PlaylistPlay
                    MainTab.LIBRARY -> if (selected) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks
                }
                Icon(icon, contentDescription = tab.label)
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useRail && !isPlayerExpanded) {
                        Column(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            currentChannel?.let { ch ->
                                MiniPlayerBar(
                                    channel = ch,
                                    phase = playerSnapshot.phase,
                                    currentProgramTitle = nowNextByChannelId[ch.id]?.current?.title,
                                    onExpand = { viewModel.expandPlayer() },
                                    onTogglePlayPause = { viewModel.playerManager.togglePlayPause() },
                                    onClose = { viewModel.closePlayer() },
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { tabIcon(tab, selected) },
                                        label = { Text(tab.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    if (useRail && !isPlayerExpanded) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { tabIcon(tab, selected) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val contentPad = if (useRail) {
                            PaddingValues(bottom = if (currentChannel != null) 72.dp else 0.dp)
                        } else {
                            innerPadding
                        }
                        when (selectedTab) {
                            MainTab.LIVE -> LiveTvScreen(
                                activePlaylist = activePlaylist,
                                playlists = playlists,
                                channels = filteredChannels,
                                totalUnfilteredCount = visibleChannelsBase.size,
                                categories = categories,
                                availableCountries = availableCountries,
                                selectedCategory = selectedCategory,
                                selectedCountry = selectedCountry,
                                favoritesOnly = favoritesOnly,
                                favoriteUrls = favoriteUrls,
                                searchQuery = searchQuery,
                                isGridMode = isGridMode,
                                currentChannelUrl = currentChannel?.streamUrl,
                                nowNextByChannelId = nowNextByChannelId,
                                nowMillis = nowMillis,
                                syncProgress = syncProgress,
                                onSelectPlaylist = { viewModel.selectPlaylist(it) },
                                onSelectCategory = viewModel::selectCategory,
                                onSelectCountry = viewModel::selectCountry,
                                onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                                onSearchChange = viewModel::setSearchQuery,
                                onToggleGridMode = viewModel::toggleGridMode,
                                onRefreshPlaylist = viewModel::refreshActivePlaylist,
                                onChannelClick = { viewModel.playChannel(it) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddPlaylistClick = { showAddPlaylistDialog = true },
                                contentPadding = contentPad,
                            )

                            MainTab.GUIDE -> EpgGuideScreen(
                                epgRows = epgRows,
                                epgSources = epgSources,
                                guideRefs = guideRefs,
                                totalProgramCount = totalProgramCount,
                                windowBounds = epgWindowBounds,
                                selectedDayOffset = selectedEpgDayOffset,
                                nowMillis = nowMillis,
                                syncProgress = syncProgress,
                                onSelectDayOffset = viewModel::setEpgDayOffset,
                                onSyncEpgSource = viewModel::syncEpgSource,
                                onAddCustomEpgClick = { showAddEpgDialog = true },
                                onWatchChannel = { viewModel.playChannel(it) },
                                contentPadding = contentPad,
                            )

                            MainTab.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                activePlaylistId = activePlaylistId,
                                epgSources = epgSources,
                                syncProgress = syncProgress,
                                onSelectPlaylist = { pl, force ->
                                    viewModel.selectPlaylist(pl, forceSync = force)
                                    viewModel.selectTab(MainTab.LIVE)
                                },
                                onDeleteCustomPlaylist = viewModel::deleteCustomPlaylist,
                                onAddPlaylistClick = { showAddPlaylistDialog = true },
                                onAddEpgClick = { showAddEpgDialog = true },
                                onSyncEpgSource = viewModel::syncEpgSource,
                                onDeleteCustomEpgSource = viewModel::deleteCustomEpgSource,
                                contentPadding = contentPad,
                            )

                            MainTab.LIBRARY -> LibraryScreen(
                                favorites = favorites,
                                history = watchHistory,
                                settings = settings,
                                onPlayFavorite = viewModel::playFavorite,
                                onPlayHistory = viewModel::playHistoryItem,
                                onClearHistory = viewModel::clearWatchHistory,
                                onClearEpgCache = viewModel::clearEpgCache,
                                onToggleDarkTheme = viewModel::setDarkTheme,
                                onToggleHideGeoBlocked = viewModel::setHideGeoBlocked,
                                onToggleHideNot247 = viewModel::setHideNot247,
                                onToggleHideNsfw = viewModel::setHideNsfw,
                                onToggleAutoPlayLast = viewModel::setAutoPlayLast,
                                onSelectAspectMode = viewModel::setDefaultAspectMode,
                                contentPadding = contentPad,
                            )
                        }

                        if (useRail && !isPlayerExpanded && currentChannel != null) {
                            currentChannel?.let { ch ->
                                MiniPlayerBar(
                                    channel = ch,
                                    phase = playerSnapshot.phase,
                                    currentProgramTitle = nowNextByChannelId[ch.id]?.current?.title,
                                    onExpand = { viewModel.expandPlayer() },
                                    onTogglePlayPause = { viewModel.playerManager.togglePlayPause() },
                                    onClose = { viewModel.closePlayer() },
                                    modifier = Modifier
                                        .align(androidx.compose.ui.Alignment.BottomCenter)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(bottom = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Seamless Player Screen overlay (keeps ExoPlayer alive across tabs & orientation changes!)
        AnimatedVisibility(
            visible = isPlayerExpanded && currentChannel != null,
            enter = slideInVertically { it / 2 },
            exit = slideOutVertically { it },
            modifier = Modifier.fillMaxSize(),
        ) {
            currentChannel?.let { ch ->
                PlayerScreen(
                    channel = ch,
                    playerManager = viewModel.playerManager,
                    snapshot = playerSnapshot,
                    channels = filteredChannels.ifEmpty { visibleChannelsBase },
                    favoriteUrls = favoriteUrls,
                    nowNextByChannelId = nowNextByChannelId,
                    currentPrograms = currentPrograms,
                    guideRefs = currentGuideRefs,
                    nowMillis = nowMillis,
                    aspectMode = aspectMode,
                    isFullscreen = isFullscreen,
                    isInPipMode = isInPipMode,
                    onToggleFullscreen = viewModel::setFullscreen,
                    onCycleAspectMode = viewModel::cycleAspectMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onSelectChannel = { viewModel.playChannel(it, expand = true) },
                    onZapRelative = viewModel::zapRelative,
                    onSelectTrack = viewModel::selectTrack,
                    onOpenGuideTab = { viewModel.selectTab(MainTab.GUIDE) },
                    onRequestPip = onRequestPip,
                    onMinimize = viewModel::minimizePlayer,
                )
            }
        }

        if (showAddPlaylistDialog) {
            AddPlaylistDialog(
                onDismiss = { showAddPlaylistDialog = false },
                onConfirm = { name, url, epgUrl ->
                    viewModel.addCustomPlaylist(name, url, epgUrl)
                },
            )
        }

        if (showAddEpgDialog) {
            AddEpgDialog(
                onDismiss = { showAddEpgDialog = false },
                onConfirm = { name, url ->
                    viewModel.addCustomEpgSource(name, url)
                },
            )
        }
    }
}
