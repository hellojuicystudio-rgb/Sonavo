package app.sonavo

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.sonavo.designsystem.components.AnimatedEqualizerBars
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.LiquidGlassSurface
import app.sonavo.designsystem.theme.SonavoTheme
import app.sonavo.feature.coverflow.CoverFlowScreen
import app.sonavo.feature.downloads.DownloadsScreen
import app.sonavo.feature.home.HomeScreen
import app.sonavo.feature.library.LibraryScreen
import app.sonavo.feature.nowplaying.NowPlayingScreen
import app.sonavo.feature.playlists.PlaylistsScreen
import app.sonavo.feature.search.SearchScreen
import app.sonavo.feature.settings.SettingsScreen
import app.sonavo.model.PlaybackSnapshot
import app.sonavo.model.ThemePreference
import app.sonavo.model.Track
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object SearchRoute
@Serializable data object LibraryRoute
@Serializable data object PlaylistsRoute
@Serializable data object SettingsRoute
@Serializable data object DownloadsRoute

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun SonavoApp(
    viewModel: SonavoViewModel,
    widthSizeClass: WindowWidthSizeClass,
    onRequestAudioPermission: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val audiusTrending by viewModel.audiusTrending.collectAsStateWithLifecycle()
    val audiusLoading by viewModel.audiusLoading.collectAsStateWithLifecycle()
    val audiusError by viewModel.audiusError.collectAsStateWithLifecycle()
    val libraryTracks by viewModel.libraryTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val trackCatalog by viewModel.trackCatalog.collectAsStateWithLifecycle()
    val playbackSnapshot by viewModel.playbackSnapshot.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val remoteSearchResults by viewModel.remoteSearchResults.collectAsStateWithLifecycle()
    val isSearchingRemote by viewModel.isSearchingRemote.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()

    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var isCoverFlowMode by rememberSaveable { mutableStateOf(false) }

    val photoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.setUserAvatarUri(uri)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topDestinations = listOf(
        TopLevelDestination(
            route = HomeRoute,
            label = "Início",
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            testTag = "nav_home",
        ),
        TopLevelDestination(
            route = SearchRoute,
            label = "Busca",
            selectedIcon = Icons.Filled.Search,
            unselectedIcon = Icons.Outlined.Search,
            testTag = "nav_search",
        ),
        TopLevelDestination(
            route = LibraryRoute,
            label = "Biblioteca",
            selectedIcon = Icons.Filled.LibraryMusic,
            unselectedIcon = Icons.Outlined.LibraryMusic,
            testTag = "nav_library",
        ),
        TopLevelDestination(
            route = PlaylistsRoute,
            label = "Playlist",
            selectedIcon = Icons.AutoMirrored.Filled.QueueMusic,
            unselectedIcon = Icons.AutoMirrored.Outlined.QueueMusic,
            testTag = "nav_playlists",
        ),
    )

    val selectedTopIndex = topDestinations.indexOfFirst { dest ->
        currentDestination?.hasRoute(dest.route::class) == true
    }.coerceAtLeast(0)

    val isTopLevelRoute = currentDestination?.let { dest ->
        topDestinations.any { dest.hasRoute(it.route::class) }
    } ?: true

    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    SonavoTheme(
        themePreference = settings.themePreference,
        colorPalette = settings.colorPalette,
        useDynamicColor = settings.useDynamicColor,
    ) {
        BackHandler(enabled = showNowPlaying) {
            showNowPlaying = false
        }

        val backgroundBlur by animateDpAsState(
            targetValue = if (showNowPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 20.dp else 0.dp,
            animationSpec = spring(stiffness = 280f),
            label = "bgBlur",
        )
        val backgroundScale by animateFloatAsState(
            targetValue = if (showNowPlaying) 0.96f else 1f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
            label = "bgScale",
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Conteúdo principal + Rail / Dock flutuante
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = backgroundScale
                            scaleY = backgroundScale
                        }
                        .then(
                            if (backgroundBlur > 0.dp) {
                                Modifier.blur(backgroundBlur, BlurredEdgeTreatment.Rectangle)
                            } else {
                                Modifier
                            },
                        )
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    if (useRail && isTopLevelRoute) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.height(12.dp))
                            topDestinations.forEach { dest ->
                                val selected = currentDestination?.hasRoute(dest.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable<HomeRoute> {
                                HomeScreen(
                                    userName = settings.userName,
                                    userAvatarUri = settings.userAvatarUri,
                                    localTracks = localTracks,
                                    trendingTracks = audiusTrending,
                                    featuredAlbums = albums,
                                    isAudiusLoading = audiusLoading,
                                    audiusError = audiusError,
                                    hasAudioPermission = hasAudioPermission,
                                    currentTrack = playbackSnapshot.currentTrack,
                                    isPlaying = playbackSnapshot.isPlaying,
                                    likedIds = likedIds,
                                    onUpdateUserName = viewModel::setUserName,
                                    onPickUserAvatar = {
                                        photoPickerLauncher.launch(
                                            androidx.activity.result.PickVisualMediaRequest(
                                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                                            ),
                                        )
                                    },
                                    onRequestAudioPermission = onRequestAudioPermission,
                                    onRetryAudius = viewModel::refreshAudiusTrending,
                                    onPlayTrack = viewModel::playTrack,
                                    onPlayAlbum = { album -> viewModel.playAlbum(album, false) },
                                    onToggleLike = viewModel::toggleLike,
                                    onOpenSettings = {
                                        navController.navigate(SettingsRoute)
                                    },
                                )
                            }

                            composable<SearchRoute> {
                                SearchScreen(
                                    query = searchQuery,
                                    localTracks = localTracks,
                                    remoteResults = remoteSearchResults,
                                    isSearchingRemote = isSearchingRemote,
                                    searchError = searchError,
                                    currentTrack = playbackSnapshot.currentTrack,
                                    isPlaying = playbackSnapshot.isPlaying,
                                    likedIds = likedIds,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSubmitRemoteSearch = viewModel::searchAudius,
                                    onPlayTrack = viewModel::playTrack,
                                    onToggleLike = viewModel::toggleLike,
                                )
                            }

                            composable<LibraryRoute> {
                                LibraryScreen(
                                    albums = albums,
                                    artists = artists,
                                    tracks = libraryTracks,
                                    hasAudioPermission = hasAudioPermission,
                                    isCoverFlowMode = isCoverFlowMode,
                                    currentTrack = playbackSnapshot.currentTrack,
                                    isPlaying = playbackSnapshot.isPlaying,
                                    likedIds = likedIds,
                                    onToggleCoverFlowMode = { enabled -> isCoverFlowMode = enabled },
                                    onRequestAudioPermission = onRequestAudioPermission,
                                    onPlayTrack = viewModel::playTrack,
                                    onPlayAlbum = viewModel::playAlbum,
                                    onToggleLike = viewModel::toggleLike,
                                    coverFlowContent = {
                                        CoverFlowScreen(
                                            albums = albums,
                                            currentTrack = playbackSnapshot.currentTrack,
                                            isPlaying = playbackSnapshot.isPlaying,
                                            simpleMode = settings.coverFlowSimpleMode,
                                            likedIds = likedIds,
                                            onToggleSimpleMode = viewModel::setCoverFlowSimpleMode,
                                            onPlayAlbum = viewModel::playAlbum,
                                            onPlayTrack = viewModel::playTrack,
                                            onToggleLike = viewModel::toggleLike,
                                            onNavigateToSearch = { navigateTopLevel(SearchRoute) },
                                        )
                                    },
                                )
                            }

                            composable<PlaylistsRoute> {
                                PlaylistsScreen(
                                    playlists = playlists,
                                    likedTracks = likedTracks,
                                    trackCatalog = trackCatalog,
                                    currentTrack = playbackSnapshot.currentTrack,
                                    isPlaying = playbackSnapshot.isPlaying,
                                    likedIds = likedIds,
                                    onCreatePlaylist = viewModel::createPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                                    onMoveInPlaylist = viewModel::moveTrackInPlaylist,
                                    onPlayTrack = viewModel::playTrack,
                                    onToggleLike = viewModel::toggleLike,
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    settings = settings,
                                    appVersionName = BuildConfig.VERSION_NAME,
                                    updateStatus = updateStatus,
                                    onBack = { navController.popBackStack() },
                                    onThemeChange = viewModel::setThemePreference,
                                    onPaletteChange = viewModel::setColorPalette,
                                    onDynamicColorChange = viewModel::setUseDynamicColor,
                                    onCoverFlowSimpleModeChange = viewModel::setCoverFlowSimpleMode,
                                    onWifiOnlyUpdatesChange = viewModel::setWifiOnlyUpdates,
                                    onCheckUpdates = { viewModel.checkUpdates(BuildConfig.VERSION_NAME) },
                                    onDownloadUpdate = viewModel::downloadUpdate,
                                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                                )
                            }

                            composable<DownloadsRoute> {
                                DownloadsScreen(
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                    }
                }

                // Floating Mini Player + Liquid Blur Dock (Compact) ou Floating Mini Player (Tablet)
                if (!showNowPlaying) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (playbackSnapshot.currentTrack != null) {
                            LiquidMiniPlayer(
                                snapshot = playbackSnapshot,
                                onExpand = { showNowPlaying = true },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                modifier = Modifier.widthIn(max = 560.dp),
                            )
                        }

                        if (!useRail && isTopLevelRoute) {
                            LiquidBottomDock(
                                destinations = topDestinations,
                                selectedIndex = selectedTopIndex,
                                currentTrack = playbackSnapshot.currentTrack,
                                onSelect = { dest -> navigateTopLevel(dest.route) },
                            )
                        }
                    }
                }

                // Blur Backdrop + Liquid Morphing Full Player
                AnimatedVisibility(
                    visible = showNowPlaying && playbackSnapshot.currentTrack != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.22f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { showNowPlaying = false },
                    )
                }

                AnimatedVisibility(
                    visible = showNowPlaying && playbackSnapshot.currentTrack != null,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
                    ) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = spring(stiffness = 380f),
                    ) + scaleOut(targetScale = 0.92f) + fadeOut(),
                ) {
                    val activeTrack = playbackSnapshot.currentTrack
                    NowPlayingScreen(
                        snapshot = playbackSnapshot,
                        isLiked = activeTrack != null && activeTrack.id in likedIds,
                        playlists = playlists,
                        onClose = { showNowPlaying = false },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSeek = viewModel::seekTo,
                        onSkipPrevious = viewModel::skipPrevious,
                        onSkipNext = viewModel::skipNext,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeat,
                        onToggleLike = viewModel::toggleLike,
                        onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                        onMoveQueueItem = viewModel::moveQueueItem,
                        onRemoveQueueItem = viewModel::removeQueueItem,
                        onAddToPlaylist = viewModel::addTrackToPlaylist,
                        onCreateAndAddPlaylist = viewModel::createAndAddPlaylist,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidBottomDock(
    destinations: List<TopLevelDestination>,
    selectedIndex: Int,
    currentTrack: Track?,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(28.dp),
        elevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            GlassArtworkBackdrop(
                artworkUri = currentTrack?.artworkUri,
                accentIndex = currentTrack?.accentIndex ?: 0,
                modifier = Modifier.matchParentSize(),
            )
            val itemWidth = maxWidth / destinations.size
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 360f),
                label = "dockIndicatorOffset",
            )

            // Pill indicador deslizante do protótipo (.dock-indicator)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                destinations.forEachIndexed { index, dest ->
                    val active = index == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (active) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 380f),
                        label = "dockItemScale",
                    )
                    val contentColor = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(dest) }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (active) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidMiniPlayer(
    snapshot: PlaybackSnapshot,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = snapshot.currentTrack ?: return
    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        elevation = 12.dp,
        modifier = modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onExpand).testTag("mini_player"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlassArtworkBackdrop(track.artworkUri, track.accentIndex, Modifier.matchParentSize())
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArtImage(track.artworkUri, track.accentIndex, "Capa de ${track.title}",
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AnimatedEqualizerBars(isPlaying = snapshot.isPlaying, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp))
                Surface(onClick = onTogglePlayPause, shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(42.dp).testTag("mini_player_play_pause")) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pausar" else "Tocar")
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassArtworkBackdrop(
    artworkUri: String?,
    accentIndex: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        val blurLayer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.fillMaxSize().blur(34.dp, BlurredEdgeTreatment.Unbounded).alpha(0.62f)
        } else Modifier.fillMaxSize().alpha(0.18f)
        CoverArtImage(artworkUri, accentIndex, null,
            shape = RoundedCornerShape(24.dp), modifier = blurLayer)
        Box(modifier = Modifier.fillMaxSize().background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.30f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.66f),
                ),
            ),
        ))
    }
}
