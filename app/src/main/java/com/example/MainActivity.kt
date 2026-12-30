package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.AddSourceDialog
import com.example.ui.components.AliShanLogoBadge
import com.example.ui.components.PlaylistGeneratorDialog
import com.example.ui.components.isTelevisionDevice
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.AliShanIptvTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = (application as AliShanIptvApp).container
        MainViewModel.Factory(
            repository = container.iptvRepository,
            preferencesRepository = container.preferencesRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AliShanIptvTheme {
                AliShanIptvRoot(viewModel = viewModel)
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setInPipMode(isInPictureInPictureMode)
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NavDestinations = listOf(
    NavDestination(
        tab = AppTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavDestination(
        tab = AppTab.CHANNELS,
        labelRes = R.string.nav_channels,
        selectedIcon = Icons.Rounded.LiveTv,
        unselectedIcon = Icons.Outlined.LiveTv,
        testTag = "nav_channels"
    ),
    NavDestination(
        tab = AppTab.FAVORITES,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites"
    ),
    NavDestination(
        tab = AppTab.PLAYLISTS,
        labelRes = R.string.nav_playlists,
        selectedIcon = Icons.Rounded.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_playlists"
    )
)

@Composable
private fun AliShanIptvRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val filteredChannels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val addSourceState by viewModel.addSourceState.collectAsStateWithLifecycle()
    val generatorState by viewModel.generatorState.collectAsStateWithLifecycle()
    val refreshingPlaylistId by viewModel.refreshingPlaylistId.collectAsStateWithLifecycle()
    val playerSession by viewModel.playerSession.collectAsStateWithLifecycle()
    var pendingM3uExportContent by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val openM3uDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "Imported M3U"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(nameIndex)
                        ?.substringBeforeLast('.')
                        ?.ifBlank { "Imported M3U" }
                        ?: "Imported M3U"
                }
            }
            viewModel.importLocalPlaylist(displayName, uri)
        }
    }

    val createM3uDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val content = pendingM3uExportContent
        pendingM3uExportContent = null
        if (uri != null && content != null) {
            viewModel.writeExportedM3u(uri, content)
        }
    }

    fun launchShareM3u(title: String, content: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$title.m3u")
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share M3U Playlist"))
    }

    fun copyM3uToClipboard(content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("M3U Playlist", content))
        viewModel.notifyMessage("M3U playlist copied to clipboard")
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.background
        )
    )

    val isTvDevice = remember(context) { context.isTelevisionDevice() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = isTvDevice || maxWidth >= 600.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && playerSession.currentChannel == null) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavDestinations.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && playerSession.currentChannel == null) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                AliShanLogoBadge(
                                    size = 40.dp,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            NavDestinations.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                            focusedScale = 1.05f
                                        )
                                        .testTag("${dest.testTag}_rail")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                channels = allChannels,
                                recentChannels = recentChannels,
                                favoriteCount = favoriteChannels.size,
                                playlistCount = playlists.size,
                                categories = categories,
                                playingChannelId = playerSession.currentChannel?.id,
                                onPlayChannel = { channel, queue ->
                                    viewModel.playChannel(channel, queue)
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSelectCategory = viewModel::openCategoryInChannels,
                                onOpenSearch = { viewModel.selectTab(AppTab.CHANNELS) },
                                onOpenAddSource = viewModel::openAddSourceDialog,
                                onViewAllChannels = { viewModel.selectTab(AppTab.CHANNELS) }
                            )

                            AppTab.CHANNELS -> ChannelsScreen(
                                channels = filteredChannels,
                                categories = categories,
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                sortOrder = sortOrder,
                                useGridView = preferences.useGridView,
                                playingChannelId = playerSession.currentChannel?.id,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategorySelect = viewModel::selectCategory,
                                onSortChange = viewModel::setSortOrder,
                                onToggleGridView = viewModel::toggleGridView,
                                onPlayChannel = { channel, queue ->
                                    viewModel.playChannel(channel, queue)
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenAddSource = viewModel::openAddSourceDialog
                            )

                            AppTab.FAVORITES -> FavoritesScreen(
                                favorites = favoriteChannels,
                                recent = recentChannels,
                                playingChannelId = playerSession.currentChannel?.id,
                                onPlayChannel = { channel, queue ->
                                    viewModel.playChannel(channel, queue)
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onClearHistory = viewModel::clearWatchHistory,
                                onBrowseChannels = { viewModel.selectTab(AppTab.CHANNELS) }
                            )

                            AppTab.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                preferences = preferences,
                                refreshingPlaylistId = refreshingPlaylistId,
                                onOpenAddSource = viewModel::openAddSourceDialog,
                                onOpenGenerator = viewModel::openGeneratorDialog,
                                onExportPlaylist = { playlist ->
                                    viewModel.prepareExportForPlaylist(playlist) { fileName, content ->
                                        pendingM3uExportContent = content
                                        createM3uDocumentLauncher.launch(fileName)
                                    }
                                },
                                onSharePlaylist = { playlist ->
                                    viewModel.prepareExportForPlaylist(playlist) { _, content ->
                                        launchShareM3u(playlist.name, content)
                                    }
                                },
                                onRefreshPlaylist = viewModel::refreshPlaylist,
                                onTogglePlaylistActive = viewModel::setPlaylistActive,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onToggleWatermark = viewModel::setShowWatermark,
                                onChangeDefaultResizeMode = viewModel::setDefaultResizeMode
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen IPTV Player Overlay
        playerSession.currentChannel?.let { activeChannel ->
            PlayerScreen(
                channel = activeChannel,
                queue = playerSession.queue,
                okHttpClient = viewModel.okHttpClient,
                showWatermark = preferences.showWatermark,
                defaultResizeMode = preferences.defaultResizeMode,
                isInPipMode = playerSession.isInPipMode,
                onClose = viewModel::closePlayer,
                onNextChannel = viewModel::playNextChannel,
                onPreviousChannel = viewModel::playPreviousChannel,
                onSelectChannel = { next ->
                    viewModel.playChannel(next, playerSession.queue)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onCopySuccess = { message ->
                    scope.launch { snackbarHostState.showSnackbar(message) }
                }
            )
        }

        // Add IPTV Source Dialog
        if (addSourceState.isOpen) {
            AddSourceDialog(
                isLoading = addSourceState.isLoading,
                errorMessage = addSourceState.errorMessage,
                onDismiss = viewModel::closeAddSourceDialog,
                onAddRemotePlaylist = viewModel::addRemotePlaylist,
                onPickLocalFile = {
                    openM3uDocumentLauncher.launch(
                        arrayOf(
                            "audio/x-mpegurl",
                            "application/vnd.apple.mpegurl",
                            "application/x-mpegurl",
                            "text/plain",
                            "*/*"
                        )
                    )
                },
                onAddSingleStream = viewModel::addSingleChannel,
                onLoadPreset = viewModel::loadPreset
            )
        }

        // Built-in M3U Playlist Generator Studio
        if (generatorState.isOpen) {
            PlaylistGeneratorDialog(
                favoriteChannels = favoriteChannels,
                isSaving = generatorState.isSaving,
                errorMessage = generatorState.errorMessage,
                onDismiss = viewModel::closeGeneratorDialog,
                onSavePlaylist = viewModel::saveGeneratedPlaylist,
                onExportM3u = { fileName, content ->
                    pendingM3uExportContent = content
                    createM3uDocumentLauncher.launch(fileName)
                },
                onCopyM3u = ::copyM3uToClipboard,
                onShareM3u = ::launchShareM3u
            )
        }
    }
}
