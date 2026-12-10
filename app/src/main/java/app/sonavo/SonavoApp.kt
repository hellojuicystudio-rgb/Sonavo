package app.sonavo

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.platform.LocalDensity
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
import app.sonavo.designsystem.components.ambientTintFor
import app.sonavo.designsystem.theme.SonavoMotion
import app.sonavo.designsystem.theme.SonavoTheme
import app.sonavo.feature.downloads.DownloadsScreen
import app.sonavo.feature.home.HomeScreen
import app.sonavo.feature.library.LibraryScreen
import app.sonavo.feature.nowplaying.NowPlayingScreen
import app.sonavo.feature.playlists.PlaylistsScreen
import app.sonavo.feature.search.SearchScreen
import app.sonavo.feature.settings.SettingsScreen
import app.sonavo.model.PlaybackSnapshot
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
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
    dockBlurEnabled: Boolean = true,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val audiusTrending by viewModel.audiusTrending.collectAsStateWithLifecycle()
    val jamendoTracks by viewModel.jamendoTracks.collectAsStateWithLifecycle()
    val audiusLoading by viewModel.audiusLoading.collectAsStateWithLifecycle()
    val audiusError by viewModel.audiusError.collectAsStateWithLifecycle()
    val libraryTracks by viewModel.libraryTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val followedArtistIds by viewModel.followedArtistIds.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val trackCatalog by viewModel.trackCatalog.collectAsStateWithLifecycle()
    val artistCreatorDetails by viewModel.artistCreatorDetails.collectAsStateWithLifecycle()
    val playbackSnapshot by viewModel.playbackSnapshot.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val remoteSearchResults by viewModel.remoteSearchResults.collectAsStateWithLifecycle()
    val catalogSearchResults by viewModel.catalogSearchResults.collectAsStateWithLifecycle()
    val isSearchingRemote by viewModel.isSearchingRemote.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()

    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var isDockHidden by remember { mutableStateOf(false) }
    var isArtistPageOpen by remember { mutableStateOf(false) }
    var requestedPlaylistSelectionId by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.setUserAvatarUri(uri)
        }
    }

    val navController = rememberNavController()
    val hazeState = remember { HazeState() }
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
            label = "Buscar",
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

    // Hide Dock on Scroll (fiel ao protótipo pagesViewport scroll listener)
    var scrollAccumulator by remember { mutableFloatStateOf(0f) }
    val dockScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val dy = consumed.y
                if (dy < -1f) {
                    // Rolando para baixo (dedo subindo)
                    scrollAccumulator = (scrollAccumulator + (-dy)).coerceAtLeast(0f)
                    if (scrollAccumulator > 36f) {
                        isDockHidden = true
                        scrollAccumulator = 0f
                    }
                } else if (dy > 4f || (available.y > 12f && dy == 0f)) {
                    // Rolando para cima ou no topo
                    scrollAccumulator = 0f
                    isDockHidden = false
                }
                return Offset.Zero
            }
        }
    }

    fun navigateTopLevel(route: Any) {
        isDockHidden = false
        scrollAccumulator = 0f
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

        val density = LocalDensity.current
        val dockVisible = !useRail && isTopLevelRoute && !isDockHidden && !isArtistPageOpen
        val dockOffsetY by animateFloatAsState(
            targetValue = if (dockVisible) 0f else with(density) { 108.dp.toPx() },
            animationSpec = tween(durationMillis = 360),
            label = "dockOffsetY",
        )
        val dockAlpha by animateFloatAsState(
            targetValue = if (dockVisible) 1f else 0f,
            animationSpec = tween(durationMillis = 260),
            label = "dockAlpha",
        )
        val dockScale by animateFloatAsState(
            targetValue = if (dockVisible) 1f else 0.92f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
            label = "dockScale",
        )
        val miniPlayerBottomMargin by animateDpAsState(
            targetValue = if (dockVisible) 88.dp else 16.dp,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 280f),
            label = "miniPlayerBottom",
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Conteúdo principal + Rail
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
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .hazeSource(hazeState),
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

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .nestedScroll(dockScrollConnection),
                    ) {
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
                                    trendingTracks = (audiusTrending + jamendoTracks).distinctBy { it.id },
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
                                    onExploreArtist = { artistQuery ->
                                        viewModel.updateSearchQuery(artistQuery)
                                        viewModel.searchAudius(artistQuery)
                                        navigateTopLevel(SearchRoute)
                                    },
                                    onPlayTrack = viewModel::playTrack,
                                    onPlayAlbum = { album -> viewModel.playAlbum(album, false) },
                                    onToggleLike = viewModel::toggleLike,
                                    onOpenSettings = {
                                        isDockHidden = false
                                        navController.navigate(SettingsRoute)
                                    },
                                )
                            }

                            composable<SearchRoute> {
                                SearchScreen(
                                    query = searchQuery,
                                    localTracks = localTracks,
                                    remoteResults = remoteSearchResults,
                                    catalogResults = catalogSearchResults,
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
                                    userName = settings.userName,
                                    userAvatarUri = settings.userAvatarUri,
                                    playlists = playlists,
                                    likedTracksCount = likedTracks.size,
                                    trackCatalog = trackCatalog,
                                    albums = albums,
                                    artists = artists,
                                    tracks = libraryTracks,
                                    followedArtistIds = followedArtistIds,
                                    artistDetailsMap = artistCreatorDetails,
                                    hasAudioPermission = hasAudioPermission,
                                    currentTrack = playbackSnapshot.currentTrack,
                                    isPlaying = playbackSnapshot.isPlaying,
                                    likedIds = likedIds,
                                    onRequestAudioPermission = onRequestAudioPermission,
                                    onPlayTrack = viewModel::playTrack,
                                    onPlayAlbum = viewModel::playAlbum,
                                    onToggleLike = viewModel::toggleLike,
                                    onToggleFollowArtist = viewModel::toggleFollowArtist,
                                    onLoadArtistDetails = viewModel::loadArtistDetails,
                                    onArtistDetailVisibleChange = { open ->
                                        isArtistPageOpen = open
                                        if (!open) isDockHidden = false
                                    },
                                    onOpenLikedPlaylist = {
                                        requestedPlaylistSelectionId = "liked"
                                        navigateTopLevel(PlaylistsRoute)
                                    },
                                    onOpenPlaylist = { playlistId ->
                                        requestedPlaylistSelectionId = playlistId
                                        navigateTopLevel(PlaylistsRoute)
                                    },
                                    onCreatePlaylistAction = { showCreatePlaylistDialog = true },
                                )
                            }

                            composable<PlaylistsRoute> {
                                PlaylistsScreen(
                                    userName = settings.userName,
                                    playlists = playlists,
                                    likedTracks = likedTracks,
                                    trackCatalog = trackCatalog,
                                    requestedSelectionId = requestedPlaylistSelectionId,
                                    currentTrack = playbackSnapshot.currentTrack,
                                    isPlaying = playbackSnapshot.isPlaying,
                                    likedIds = likedIds,
                                    onBackToLibrary = { navigateTopLevel(LibraryRoute) },
                                    onClearRequestedSelection = { requestedPlaylistSelectionId = null },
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
                                    appVersionName = "0.1.0",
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

                // Bottom Liquid Blur Dock (oculta ao rolar para baixo)
                if (!showNowPlaying && !useRail && isTopLevelRoute) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .graphicsLayer {
                                translationY = dockOffsetY
                                alpha = dockAlpha
                                scaleX = dockScale
                                scaleY = dockScale
                            },
                    ) {
                        LiquidBottomDock(
                            destinations = topDestinations,
                            selectedIndex = selectedTopIndex,
                            currentTrack = playbackSnapshot.currentTrack,
                            hazeState = hazeState,
                            enabled = dockVisible,
                            blurEnabled = dockBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            onSelect = { dest -> navigateTopLevel(dest.route) },
                        )
                    }
                }

                // Backdrop do player expandido: mantém o blur do conteúdo atrás do player.
                AnimatedVisibility(
                    visible = showNowPlaying && playbackSnapshot.currentTrack != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.18f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { showNowPlaying = false },
                    )
                }

                // Um único container faz o Liquid Transform entre mini-player e player completo.
                if (playbackSnapshot.currentTrack != null) {
                    LiquidTransformPlayer(
                        snapshot = playbackSnapshot,
                        expanded = showNowPlaying,
                        hazeState = hazeState,
                        collapsedBottomMargin = miniPlayerBottomMargin,
                        onExpand = { showNowPlaying = true },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        expandedContent = {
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
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        if (showCreatePlaylistDialog) {
            var newPlaylistName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showCreatePlaylistDialog = false },
                title = { Text("Nova playlist") },
                text = {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        singleLine = true,
                        label = { Text("Nome da playlist") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    Button(
                        enabled = newPlaylistName.isNotBlank(),
                        onClick = {
                            viewModel.createPlaylist(newPlaylistName, "")
                            showCreatePlaylistDialog = false
                        },
                    ) {
                        Text("Criar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreatePlaylistDialog = false }) {
                        Text("Cancelar")
                    }
                },
            )
        }
    }
}

@Composable
// Anima geometria, forma e conteúdo do mesmo player entre os estados mini e expandido.
private fun LiquidTransformPlayer(
    snapshot: PlaybackSnapshot,
    expanded: Boolean,
    hazeState: HazeState,
    collapsedBottomMargin: androidx.compose.ui.unit.Dp,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    expandedContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val navigationBarInset = with(LocalDensity.current) {
            WindowInsets.navigationBars.getBottom(this).toDp()
        }
        val expandThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
        val playerHeight by animateDpAsState(
            targetValue = if (expanded) maxHeight else 68.dp,
            animationSpec = SonavoMotion.spatialSlow(),
            label = "liquidPlayerHeight",
        )
        val horizontalInset by animateDpAsState(
            targetValue = if (expanded) 0.dp else 16.dp,
            animationSpec = SonavoMotion.spatialSlow(),
            label = "liquidPlayerInset",
        )
        val bottomInset by animateDpAsState(
            targetValue = if (expanded) 0.dp else collapsedBottomMargin + navigationBarInset,
            animationSpec = SonavoMotion.spatialSlow(),
            label = "liquidPlayerBottom",
        )
        val cornerRadius by animateDpAsState(
            targetValue = if (expanded) 0.dp else 24.dp,
            animationSpec = SonavoMotion.spatialSlow(),
            label = "liquidPlayerCorner",
        )
        val elevation by animateDpAsState(
            targetValue = if (expanded) 0.dp else 12.dp,
            animationSpec = SonavoMotion.spatialSlow(),
            label = "liquidPlayerElevation",
        )
        val containerColor by animateColorAsState(
            targetValue = if (expanded) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.68f)
            },
            animationSpec = tween(durationMillis = 420),
            label = "liquidPlayerColor",
        )
        // A mola espacial pode ultrapassar o alvo durante o recolhimento.
        // CornerBasedShape não aceita raios negativos em pixels.
        val safeCornerRadius = cornerRadius.coerceAtLeast(0.dp)
        val safeElevation = elevation.coerceAtLeast(0.dp)
        val shape = RoundedCornerShape(safeCornerRadius)

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = horizontalInset.coerceAtLeast(0.dp))
                .height(playerHeight)
                .offset(y = -bottomInset)
                .shadow(safeElevation, shape, clip = false)
                .clip(shape)
                .background(containerColor)
                // Arrastar o mini-player para cima expande o player.
                .pointerInput(expanded, expandThresholdPx) {
                    if (!expanded) {
                        var upwardDrag = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (upwardDrag <= -expandThresholdPx) onExpand()
                                upwardDrag = 0f
                            },
                            onDragCancel = { upwardDrag = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                upwardDrag += dragAmount
                                change.consume()
                            },
                        )
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = !expanded,
                enter = fadeIn(animationSpec = tween(180)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(260)),
                exit = fadeOut(animationSpec = tween(120)) +
                    scaleOut(targetScale = 0.98f, animationSpec = tween(180)),
            ) {
                LiquidMiniPlayer(
                    snapshot = snapshot,
                    hazeState = hazeState,
                    onExpand = onExpand,
                    onTogglePlayPause = onTogglePlayPause,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(animationSpec = tween(240, delayMillis = 50)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(320, delayMillis = 30)),
                exit = fadeOut(animationSpec = tween(110)) +
                    scaleOut(targetScale = 0.99f, animationSpec = tween(160)),
                modifier = Modifier.fillMaxSize(),
            ) {
                expandedContent()
            }
        }
    }
}

@Composable
private fun LiquidBottomDock(
    destinations: List<TopLevelDestination>,
    selectedIndex: Int,
    currentTrack: app.sonavo.model.Track?,
    hazeState: dev.chrisbanes.haze.HazeState,
    enabled: Boolean,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    blurEnabled: Boolean = true,
) {
    val dockShape = RoundedCornerShape(30.dp)
    val haptics = LocalHapticFeedback.current
    val hazeBackgroundColor = MaterialTheme.colorScheme.surface

    // Ordem importa: sombra (fora) -> recorte -> blur do fundo -> vidro tingido -> borda.
    // O recorte vem antes do hazeEffect, igual ao mini player, para o blur não vazar da forma.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .shadow(elevation = 10.dp, shape = dockShape, clip = false)
            .clip(dockShape)
            .then(
                if (blurEnabled) {
                    Modifier.hazeEffect(state = hazeState) {
                        backgroundColor = hazeBackgroundColor
                        blurRadius = 24.dp
                        tints = listOf(HazeTint(Color.White.copy(alpha = 0.10f)))
                        noiseFactor = 0f
                    }
                } else {
                    Modifier
                },
            )
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow.copy(
                    alpha = if (blurEnabled) 0.38f else 0.92f,
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), dockShape),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            GlassTintBackdrop(
                accentIndex = currentTrack?.accentIndex ?: 0,
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                destinations.forEachIndexed { index, dest ->
                    val active = index == selectedIndex
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()

                    // Expressive: o item ativo se expande, ganha rótulo e a forma muda (mais arredondada).
                    val itemWeight by animateFloatAsState(
                        targetValue = if (active) 2.1f else 1f,
                        animationSpec = SonavoMotion.spatial(),
                        label = "dockItemWeight",
                    )
                    val cornerRadius by animateDpAsState(
                        targetValue = if (active) 27.dp else 20.dp,
                        animationSpec = SonavoMotion.spatial(),
                        label = "dockItemCorner",
                    )
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = SonavoMotion.spatialFast(),
                        label = "dockItemPress",
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = SonavoMotion.effects(),
                        label = "dockPillColor",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (active) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = SonavoMotion.effects(),
                        label = "dockContentColor",
                    )

                    Row(
                        modifier = Modifier
                            .weight(itemWeight)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(RoundedCornerShape(cornerRadius))
                            .background(pillColor)
                            .clickable(
                                enabled = enabled,
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                            ) {
                                if (!active) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(dest)
                            }
                            .testTag(dest.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (active) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(24.dp),
                        )
                        AnimatedVisibility(
                            visible = active,
                            enter = fadeIn(animationSpec = tween(180, delayMillis = 60)) +
                                androidx.compose.animation.expandHorizontally(animationSpec = SonavoMotion.spatial()),
                            exit = fadeOut(animationSpec = tween(90)) +
                                androidx.compose.animation.shrinkHorizontally(animationSpec = SonavoMotion.spatial()),
                        ) {
                            Text(
                                text = dest.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidMiniPlayer(
    snapshot: PlaybackSnapshot,
    hazeState: dev.chrisbanes.haze.HazeState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = snapshot.currentTrack ?: return
    val hazeBackgroundColor = MaterialTheme.colorScheme.surface

    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        elevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(24.dp))
            .hazeEffect(state = hazeState) {
                    backgroundColor = hazeBackgroundColor
                    blurRadius = 14.dp
                    tints = listOf(HazeTint(Color.White.copy(alpha = 0.10f)))
                    noiseFactor = 0f
                }
            .clickable(onClick = onExpand)
            .testTag("mini_player"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlassTintBackdrop(
                accentIndex = track.accentIndex,
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArtImage(
                    artworkUri = track.artworkUri,
                    accentIndex = track.accentIndex,
                    contentDescription = "Capa de ${track.title}",
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedEqualizerBars(
                    isPlaying = snapshot.isPlaying,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                val playCorner by animateDpAsState(
                    targetValue = if (snapshot.isPlaying) 21.dp else 15.dp,
                    animationSpec = SonavoMotion.spatial(),
                    label = "miniPlayCorner",
                )
                Surface(
                    onClick = onTogglePlayPause,
                    shape = RoundedCornerShape(playCorner),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("mini_player_play_pause"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pausar" else "Tocar",
                        )
                    }
                }
            }
            val progress = if (snapshot.durationMs > 0L) {
                (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 4.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun GlassTintBackdrop(
    accentIndex: Int,
    modifier: Modifier = Modifier,
) {
    val tint = ambientTintFor(accentIndex)
    Box(
        modifier = modifier.background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    tint.copy(alpha = 0.20f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.10f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.22f),
                ),
            ),
        ),
    )
}
