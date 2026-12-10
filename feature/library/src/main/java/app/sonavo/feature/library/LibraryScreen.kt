package app.sonavo.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.common.formatDuration
import app.sonavo.designsystem.components.AnimatedEqualizerBars
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.ExpressiveFilterChip
import app.sonavo.designsystem.components.SectionLabel
import app.sonavo.designsystem.components.TrackRow
import app.sonavo.designsystem.components.UserAvatarImage
import app.sonavo.model.Album
import app.sonavo.model.Artist
import app.sonavo.model.ArtistCreatorDetails
import app.sonavo.model.ExternalArtistLink
import app.sonavo.model.ExternalLinkCategory
import app.sonavo.model.Playlist
import app.sonavo.model.Track

private enum class LibraryDetailState {
    MAIN,
    ARTIST,
    ALBUM,
}

@Composable
fun LibraryScreen(
    userName: String,
    userAvatarUri: String?,
    playlists: List<Playlist>,
    likedTracksCount: Int,
    trackCatalog: Map<String, Track>,
    albums: List<Album>,
    artists: List<Artist>,
    tracks: List<Track>,
    followedArtistIds: Set<String>,
    artistDetailsMap: Map<String, ArtistCreatorDetails>,
    hasAudioPermission: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onRequestAudioPermission: () -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onPlayAlbum: (Album, Boolean) -> Unit,
    onToggleLike: (Track) -> Unit,
    onToggleFollowArtist: (String) -> Unit,
    onLoadArtistDetails: (Artist) -> Unit,
    onArtistDetailVisibleChange: (Boolean) -> Unit,
    onOpenLikedPlaylist: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onCreatePlaylistAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Playlists, 1=Artistas, 2=Álbuns, 3=Músicas
    var selectedArtist by remember { mutableStateOf<Artist?>(null) }
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }

    val detailState = when {
        selectedAlbum != null -> LibraryDetailState.ALBUM
        selectedArtist != null -> LibraryDetailState.ARTIST
        else -> LibraryDetailState.MAIN
    }

    // Oculta a dock inferior ao entrar na página do artista e restaura ao sair
    LaunchedEffect(detailState) {
        onArtistDetailVisibleChange(detailState == LibraryDetailState.ARTIST)
    }
    DisposableEffect(Unit) {
        onDispose { onArtistDetailVisibleChange(false) }
    }

    BackHandler(enabled = detailState != LibraryDetailState.MAIN) {
        when {
            selectedAlbum != null -> selectedAlbum = null
            selectedArtist != null -> selectedArtist = null
        }
    }

    AnimatedContent(
        targetState = detailState,
        label = "libraryDetailTransition",
        modifier = modifier.fillMaxSize(),
    ) { state ->
        when (state) {
            LibraryDetailState.ALBUM -> {
                val album = selectedAlbum ?: return@AnimatedContent
                AlbumDetailPage(
                    album = album,
                    currentTrack = currentTrack,
                    isPlaying = isPlaying,
                    likedIds = likedIds,
                    onBack = { selectedAlbum = null },
                    onPlayTrack = onPlayTrack,
                    onPlayAlbum = onPlayAlbum,
                    onToggleLike = onToggleLike,
                )
            }

            LibraryDetailState.ARTIST -> {
                val artist = selectedArtist ?: return@AnimatedContent
                val creatorDetails = artistDetailsMap[artist.name]

                LaunchedEffect(artist.id) {
                    onLoadArtistDetails(artist)
                }

                val localArtistTracks = remember(artist, tracks) {
                    tracks.filter { it.artist == artist.name }
                }
                val mergedArtistTracks = remember(localArtistTracks, creatorDetails?.discographyTracks) {
                    (localArtistTracks + creatorDetails?.discographyTracks.orEmpty()).distinctBy { it.id }
                }
                val mergedArtistAlbums = remember(artist, albums, mergedArtistTracks) {
                    val base = albums.filter { it.artist == artist.name }
                    val byId = base.associateBy { it.id }.toMutableMap()
                    mergedArtistTracks
                        .groupBy { it.albumId }
                        .forEach { (albId, grp) ->
                            if (albId !in byId && grp.isNotEmpty()) {
                                val first = grp.first()
                                byId[albId] = Album(
                                    id = albId,
                                    title = first.albumTitle,
                                    artist = first.artist,
                                    artworkUri = grp.firstNotNullOfOrNull { it.artworkUri },
                                    source = first.source,
                                    tracks = grp,
                                    accentIndex = first.accentIndex,
                                )
                            }
                        }
                    byId.values.toList()
                }

                ArtistDetailPage(
                    artist = artist,
                    creatorDetails = creatorDetails,
                    artistAlbums = mergedArtistAlbums,
                    artistTracks = mergedArtistTracks,
                    isFollowing = artist.id in followedArtistIds,
                    currentTrack = currentTrack,
                    isPlaying = isPlaying,
                    likedIds = likedIds,
                    onBack = { selectedArtist = null },
                    onToggleFollow = { onToggleFollowArtist(artist.id) },
                    onSelectAlbum = { album -> selectedAlbum = album },
                    onPlayTrack = onPlayTrack,
                    onToggleLike = onToggleLike,
                )
            }

            LibraryDetailState.MAIN -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Cabeçalho Spotify Library
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.size(36.dp),
                            ) {
                                UserAvatarImage(
                                    avatarUri = userAvatarUri,
                                    contentDescription = "Foto de perfil de $userName",
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Text(
                                text = "Sua Biblioteca",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = onCreatePlaylistAction,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_add_playlist"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Criar nova playlist",
                            )
                        }
                    }

                    // M3 Expressive Filter Chips (Playlists / Artistas / Álbuns / Músicas)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Playlists", "Artistas", "Álbuns", "Músicas").forEachIndexed { index, title ->
                            ExpressiveFilterChip(
                                text = title,
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                            )
                        }
                    }

                    if (!hasAudioPermission) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Permita o acesso às músicas locais para listar toda a sua coleção.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = onRequestAudioPermission,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("Liberar")
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 185.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                item {
                                    LibraryFlatRow(
                                        title = "Músicas Curtidas",
                                        subtitle = "Playlist • $likedTracksCount música(s)",
                                        onClick = onOpenLikedPlaylist,
                                        leading = {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .shadow(4.dp, RoundedCornerShape(16.dp))
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        Brush.linearGradient(
                                                            colors = listOf(
                                                                MaterialTheme.colorScheme.primary,
                                                                MaterialTheme.colorScheme.tertiary,
                                                            ),
                                                        ),
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Favorite,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                        },
                                    )
                                }

                                items(playlists, key = { "lib_pl_${it.id}" }) { pl ->
                                    val firstTrack = pl.trackIds.firstOrNull()?.let { trackCatalog[it] }
                                    LibraryFlatRow(
                                        title = pl.name,
                                        subtitle = "Playlist • $userName · ${pl.trackIds.size} faixa(s)",
                                        onClick = { onOpenPlaylist(pl.id) },
                                        leading = {
                                            CoverArtImage(
                                                artworkUri = firstTrack?.artworkUri,
                                                accentIndex = pl.name.hashCode(),
                                                contentDescription = pl.name,
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier.size(52.dp),
                                            )
                                        },
                                    )
                                }

                                items(artists.take(5), key = { "lib_art_${it.id}" }) { artist ->
                                    LibraryFlatRow(
                                        title = artist.name,
                                        subtitle = if (artist.id in followedArtistIds) "Artista • Seguindo" else "Artista",
                                        onClick = { selectedArtist = artist },
                                        leading = {
                                            CoverArtImage(
                                                artworkUri = artist.artworkUri,
                                                accentIndex = artist.accentIndex,
                                                contentDescription = artist.name,
                                                shape = CircleShape,
                                                modifier = Modifier.size(52.dp),
                                            )
                                        },
                                    )
                                }

                                items(albums.take(6), key = { "lib_alb_${it.id}" }) { album ->
                                    LibraryFlatRow(
                                        title = album.title,
                                        subtitle = "Álbum • ${album.artist}",
                                        onClick = { selectedAlbum = album },
                                        leading = {
                                            CoverArtImage(
                                                artworkUri = album.artworkUri,
                                                accentIndex = album.accentIndex,
                                                contentDescription = album.title,
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier.size(52.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        1 -> {
                            if (artists.isEmpty()) {
                                EmptyLibraryPlaceholder(
                                    icon = Icons.Rounded.Person,
                                    message = "Nenhum artista encontrado ainda.",
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 10.dp,
                                        bottom = 185.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(artists, key = { it.id }) { artist ->
                                        LibraryFlatRow(
                                            title = artist.name,
                                            subtitle = buildString {
                                                append("${artist.albumCount} álbum(ns) · ${artist.trackCount} faixa(s)")
                                                if (artist.id in followedArtistIds) append(" · Seguindo")
                                            },
                                            onClick = { selectedArtist = artist },
                                            leading = {
                                                CoverArtImage(
                                                    artworkUri = artist.artworkUri,
                                                    accentIndex = artist.accentIndex,
                                                    contentDescription = artist.name,
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(52.dp),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (albums.isEmpty()) {
                                EmptyLibraryPlaceholder(
                                    icon = Icons.Rounded.Album,
                                    message = "Nenhum álbum encontrado ainda.",
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(154.dp),
                                    contentPadding = PaddingValues(
                                        start = 20.dp,
                                        end = 20.dp,
                                        top = 12.dp,
                                        bottom = 185.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(albums, key = { it.id }) { album ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .clickable { selectedAlbum = album },
                                        ) {
                                            CoverArtImage(
                                                artworkUri = album.artworkUri,
                                                accentIndex = album.accentIndex,
                                                contentDescription = "Capa de ${album.title}",
                                                shape = RoundedCornerShape(22.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f),
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = album.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${album.artist} · ${album.tracks.size} faixa(s)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (tracks.isEmpty()) {
                                EmptyLibraryPlaceholder(
                                    icon = Icons.Rounded.Album,
                                    message = "Nenhuma música disponível no momento.",
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(top = 8.dp, bottom = 185.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(tracks, key = { _, t -> "lib_trk_${t.id}" }) { index, track ->
                                        TrackRow(
                                            track = track,
                                            isCurrentTrack = currentTrack?.id == track.id,
                                            isPlaying = isPlaying && currentTrack?.id == track.id,
                                            isLiked = track.id in likedIds,
                                            onClick = { onPlayTrack(tracks, index) },
                                            onToggleLike = { onToggleLike(track) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistDetailPage(
    artist: Artist,
    creatorDetails: ArtistCreatorDetails?,
    artistAlbums: List<Album>,
    artistTracks: List<Track>,
    isFollowing: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onSelectAlbum: (Album) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var artistTab by remember { mutableIntStateOf(0) } // 0=Músicas, 1=Discografia, 2=Shows, 3=Criador
    var showAllPopular by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var rowMenuTarget by remember { mutableStateOf<Int?>(null) }

    val isPlayingArtist = isPlaying && currentTrack != null && artistTracks.any { it.id == currentTrack.id }
    val fabCorner by animateDpAsState(
        targetValue = if (isPlayingArtist) 28.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f),
        label = "artistFabCorner",
    )
    val followCorner by animateDpAsState(
        targetValue = if (isFollowing) 50.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f),
        label = "artistFollowCorner",
    )
    val followBg by animateColorAsState(
        targetValue = if (isFollowing) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "artistFollowBg",
    )
    val followFg by animateColorAsState(
        targetValue = if (isFollowing) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        label = "artistFollowFg",
    )

    val sourcesLabel = remember(artistTracks) {
        artistTracks.map { it.source.label }.distinct().joinToString(" · ").ifBlank { "Acervo Sonavo" }
    }
    val totalMinutes = remember(artistTracks) {
        (artistTracks.sumOf { it.durationMs } / 60_000L).coerceAtLeast(if (artistTracks.isEmpty()) 0L else 1L)
    }
    val heroBannerArt = creatorDetails?.coverPhotoUrl ?: artist.coverPhotoUrl ?: artist.artworkUri
    val followerCount = maxOf(creatorDetails?.followerCount ?: 0, artist.followerCount)
    val isVerified = (creatorDetails?.isVerified ?: false) || artist.isVerified
    val spotlightAlbum = artistAlbums.firstOrNull()
    val spotlightTrack = artistTracks.firstOrNull()
    val visibleTracks = if (showAllPopular || artistTracks.size <= 5) artistTracks else artistTracks.take(5)

    val allLinks = creatorDetails?.externalLinks.orEmpty()
    val socialAndOfficialLinks = remember(allLinks) {
        allLinks.filter { it.category != ExternalLinkCategory.SHOWS }
    }
    val showLinks = remember(allLinks) {
        allLinks.filter { it.category == ExternalLinkCategory.SHOWS }
    }

    fun openSafeUrl(url: String) {
        runCatching { uriHandler.openUri(url) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("artist_detail_page"),
        // Dock oculta nesta tela -> padding inferior ajustado apenas para o Mini Player flutuante
        contentPadding = PaddingValues(bottom = 112.dp),
    ) {
        // 1. Cabeçalho imersivo com foto full-bleed + controles flutuantes Material You
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(286.dp),
            ) {
                CoverArtImage(
                    artworkUri = heroBannerArt,
                    accentIndex = artist.accentIndex,
                    contentDescription = "Foto de ${artist.name}",
                    shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.30f),
                                    0.32f to Color.Transparent,
                                    0.68f to Color.Black.copy(alpha = 0.56f),
                                    1.0f to Color.Black.copy(alpha = 0.88f),
                                ),
                            ),
                        ),
                )

                // Top bar flutuante (Voltar + Mais opções)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("artist_back_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Voltar para Biblioteca",
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { showHeaderMenu = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .size(44.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("artist_more_menu"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Mais opções de ${artist.name}",
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Reproduzir tudo") },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                onClick = {
                                    showHeaderMenu = false
                                    if (artistTracks.isNotEmpty()) onPlayTrack(artistTracks, 0)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Ordem aleatória") },
                                leadingIcon = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
                                onClick = {
                                    showHeaderMenu = false
                                    if (artistTracks.isNotEmpty()) onPlayTrack(artistTracks.shuffled(), 0)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (isFollowing) "Deixar de seguir" else "Seguir artista") },
                                leadingIcon = { Icon(Icons.Rounded.Check, contentDescription = null) },
                                onClick = {
                                    showHeaderMenu = false
                                    onToggleFollow()
                                },
                            )
                        }
                    }
                }

                // Nome do Artista + Selo de fonte verificada na base do banner
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = artist.name,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        lineHeight = 38.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (isVerified) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isVerified) {
                                "Criador verificado · $sourcesLabel"
                            } else {
                                "Catálogo do artista · $sourcesLabel"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 2. Metadados + Barra de Ações Material You + Destaque + 4 Abas Expressivas
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(
                    text = buildString {
                        if (followerCount > 0) {
                            append("${formatCount(followerCount)} seguidores · ")
                        }
                        append("${artistTracks.size} faixa(s) · ${artistAlbums.size} álbum(ns)")
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            onClick = {
                                if (artistTracks.isNotEmpty()) onPlayTrack(artistTracks, 0)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(width = 36.dp, height = 46.dp),
                        ) {
                            CoverArtImage(
                                artworkUri = spotlightTrack?.artworkUri ?: artist.artworkUri,
                                accentIndex = artist.accentIndex,
                                contentDescription = "Tocar prévia de ${artist.name}",
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Surface(
                            onClick = onToggleFollow,
                            shape = RoundedCornerShape(followCorner),
                            color = followBg,
                            contentColor = followFg,
                            border = if (isFollowing) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("artist_follow_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isFollowing) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = if (isFollowing) "Seguindo" else "Seguir",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (artistTracks.isNotEmpty()) {
                                    onPlayTrack(artistTracks.shuffled(), 0)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("artist_shuffle_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Reproduzir em ordem aleatória",
                            )
                        }

                        Surface(
                            onClick = {
                                if (artistTracks.isNotEmpty()) {
                                    onPlayTrack(artistTracks, 0)
                                }
                            },
                            shape = RoundedCornerShape(fabCorner),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("artist_play_fab"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlayingArtist) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Tocar músicas de ${artist.name}",
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }

                // Cartão de destaque clicável
                if (spotlightAlbum != null || spotlightTrack != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        onClick = {
                            when {
                                spotlightAlbum != null -> onSelectAlbum(spotlightAlbum)
                                spotlightTrack != null -> onPlayTrack(artistTracks, 0)
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CoverArtImage(
                                artworkUri = spotlightAlbum?.artworkUri ?: spotlightTrack?.artworkUri,
                                accentIndex = spotlightAlbum?.accentIndex ?: artist.accentIndex,
                                contentDescription = null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (spotlightAlbum != null) {
                                        "Destaque: ${spotlightAlbum.title}"
                                    } else {
                                        "Ouvir agora: ${spotlightTrack?.title.orEmpty()}"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (spotlightAlbum != null) {
                                        "Discografia · ${spotlightAlbum.tracks.size} faixa(s)"
                                    } else {
                                        "Faixa principal · ${spotlightTrack?.source?.label.orEmpty()}"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 4 Abas Expressivas: Músicas / Discografia / Shows / Criador
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Músicas", "Discografia", "Shows", "Criador").forEachIndexed { index, label ->
                        ExpressiveFilterChip(
                            text = label,
                            selected = artistTab == index,
                            onClick = { artistTab = index },
                        )
                    }
                }
            }
        }

        when (artistTab) {
            0 -> {
                // Tab 0: Músicas ("Mais ouvidas" + prévia de Discografia + Detalhes do Criador)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Mais ouvidas",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (artistTracks.size > 5) {
                            TextButton(
                                onClick = { showAllPopular = !showAllPopular },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(
                                    text = if (showAllPopular) "Ver menos" else "Mostrar tudo",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (visibleTracks.isEmpty()) {
                    item {
                        Text(
                            text = "Nenhuma faixa encontrada para este artista.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    itemsIndexed(visibleTracks, key = { idx, t -> "art_trk_${idx}_${t.id}" }) { index, track ->
                        val isCurrent = currentTrack?.id == track.id
                        val isLiked = track.id in likedIds
                        val trackAlbum = artistAlbums.find { it.id == track.albumId }

                        Box {
                            ArtistRankedTrackRow(
                                rank = index + 1,
                                track = track,
                                isCurrentTrack = isCurrent,
                                isPlaying = isPlaying && isCurrent,
                                isLiked = isLiked,
                                onClick = { onPlayTrack(artistTracks, index) },
                                onToggleLike = { onToggleLike(track) },
                                onMoreClick = { rowMenuTarget = index },
                            )

                            if (rowMenuTarget == index) {
                                DropdownMenu(
                                    expanded = true,
                                    onDismissRequest = { rowMenuTarget = null },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Tocar agora") },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                        onClick = {
                                            rowMenuTarget = null
                                            onPlayTrack(artistTracks, index)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isLiked) "Remover das curtidas" else "Curtir faixa") },
                                        leadingIcon = {
                                            Icon(
                                                if (isLiked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            rowMenuTarget = null
                                            onToggleLike(track)
                                        },
                                    )
                                    if (trackAlbum != null) {
                                        DropdownMenuItem(
                                            text = { Text("Abrir álbum \"${trackAlbum.title}\"") },
                                            leadingIcon = { Icon(Icons.Rounded.Album, contentDescription = null) },
                                            onClick = {
                                                rowMenuTarget = null
                                                onSelectAlbum(trackAlbum)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Seção Discografia inline
                if (artistAlbums.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SectionLabel(text = "Discografia")
                            TextButton(
                                onClick = { artistTab = 1 },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Ver tudo", fontWeight = FontWeight.Bold)
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(artistAlbums, key = { "art_disc_${it.id}" }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(132.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable { onSelectAlbum(album) },
                                ) {
                                    CoverArtImage(
                                        artworkUri = album.artworkUri,
                                        accentIndex = album.accentIndex,
                                        contentDescription = album.title,
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier.size(132.dp),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = album.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${album.tracks.size} faixa(s) · ${album.source.label}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Card resumo "Detalhes do criador" + links rápidos
                item {
                    Spacer(Modifier.height(16.dp))
                    CreatorSummaryCard(
                        artist = artist,
                        creatorDetails = creatorDetails,
                        sourcesLabel = sourcesLabel,
                        totalMinutes = totalMinutes,
                        socialAndOfficialLinks = socialAndOfficialLinks,
                        showLinks = showLinks,
                        onOpenUrl = ::openSafeUrl,
                        onSeeAllCreator = { artistTab = 3 },
                        onSeeAllShows = { artistTab = 2 },
                    )
                }
            }

            1 -> {
                // Tab 1: Discografia completa
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SectionLabel(text = "Discografia completa (${artistAlbums.size} lançamento(s))")
                        if (creatorDetails?.isLoading == true) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }

                if (artistAlbums.isEmpty()) {
                    item {
                        Text(
                            text = "Nenhum álbum cadastrado para ${artist.name}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                } else {
                    items(artistAlbums, key = { "art_tab_alb_${it.id}" }) { album ->
                        Surface(
                            onClick = { onSelectAlbum(album) },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                CoverArtImage(
                                    artworkUri = album.artworkUri,
                                    accentIndex = album.accentIndex,
                                    contentDescription = album.title,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.size(68.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = album.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${if (album.tracks.size > 1) "Álbum" else "Single"} · ${album.tracks.size} faixa(s) · ${album.source.label}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        if (album.tracks.isNotEmpty()) onPlayTrack(album.tracks, 0)
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Tocar ${album.title}",
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Tab 2: Shows & Fontes oficiais de agenda
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SectionLabel(text = "Fontes oficiais de shows e turnês")
                            if (creatorDetails?.isLoading == true) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                        Text(
                            text = "Consulte datas confirmadas, ingressos e históricos de apresentações de ${artist.name} diretamente nas plataformas oficiais de eventos:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (showLinks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    items(showLinks, key = { "show_${it.url}" }) { link ->
                        ExternalSourceCard(
                            link = link,
                            icon = Icons.Rounded.ConfirmationNumber,
                            subtitle = "Abrir agenda oficial de shows no navegador",
                            onClick = { openSafeUrl(link.url) },
                        )
                    }
                }
            }

            else -> {
                // Tab 3: Detalhes do Criador + Redes Sociais & Fontes Oficiais
                item {
                    val sampleLicense = artistTracks.firstOrNull()?.license
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Detalhes do criador",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (creatorDetails?.isLoading == true) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                }

                                if (!creatorDetails?.handle.isNullOrBlank()) {
                                    Text(
                                        text = "@${creatorDetails?.handle}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }

                                if (!creatorDetails?.bio.isNullOrBlank()) {
                                    Text(
                                        text = creatorDetails?.bio.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    Text(
                                        text = "Acervo com ${artistTracks.size} faixa(s) em ${artistAlbums.size} lançamento(s), somando cerca de $totalMinutes minuto(s) de reprodução.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (!creatorDetails?.location.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = creatorDetails?.location.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if (followerCount > 0) {
                                    Text(
                                        text = "Seguidores no Audius: ${formatCount(followerCount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                Text(
                                    text = "Fontes de áudio: $sourcesLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )

                                if (sampleLicense != null) {
                                    Text(
                                        text = "Licença e créditos: ${sampleLicense.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        SectionLabel(text = "Fontes oficiais e redes sociais")

                        if (socialAndOfficialLinks.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (creatorDetails?.isLoading == true) {
                                        "Buscando perfis oficiais e redes sociais verificadas..."
                                    } else {
                                        "Nenhum link oficial ou rede social informado pelo catálogo para ${artist.name}."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }

                if (socialAndOfficialLinks.isNotEmpty()) {
                    items(socialAndOfficialLinks, key = { "soc_${it.url}" }) { link ->
                        ExternalSourceCard(
                            link = link,
                            icon = if (link.category == ExternalLinkCategory.SOCIAL) {
                                Icons.Rounded.Public
                            } else {
                                Icons.Rounded.Language
                            },
                            subtitle = link.url.removePrefix("https://").removePrefix("http://"),
                            onClick = { openSafeUrl(link.url) },
                        )
                    }
                }

                if (showLinks.isNotEmpty()) {
                    item {
                        SectionLabel(
                            text = "Links de shows e turnês",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                    items(showLinks, key = { "cri_show_${it.url}" }) { link ->
                        ExternalSourceCard(
                            link = link,
                            icon = Icons.Rounded.ConfirmationNumber,
                            subtitle = "Consultar datas e eventos oficiais",
                            onClick = { openSafeUrl(link.url) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatorSummaryCard(
    artist: Artist,
    creatorDetails: ArtistCreatorDetails?,
    sourcesLabel: String,
    totalMinutes: Long,
    socialAndOfficialLinks: List<ExternalArtistLink>,
    showLinks: List<ExternalArtistLink>,
    onOpenUrl: (String) -> Unit,
    onSeeAllCreator: () -> Unit,
    onSeeAllShows: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel(text = "Detalhes do criador")
                TextButton(
                    onClick = onSeeAllCreator,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Ver perfil", fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = creatorDetails?.bio?.takeIf { it.isNotBlank() }
                    ?: "${artist.name} possui ${artist.trackCount} faixa(s) e ${artist.albumCount} álbum(ns) ($totalMinutes min) disponíveis via $sourcesLabel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            if (socialAndOfficialLinks.isNotEmpty() || showLinks.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    socialAndOfficialLinks.take(4).forEach { link ->
                        Surface(
                            onClick = { onOpenUrl(link.url) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = link.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (showLinks.isNotEmpty()) {
                        Surface(
                            onClick = onSeeAllShows,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ConfirmationNumber,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Ver shows",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalSourceCard(
    link: ExternalArtistLink,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = link.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Abrir ${link.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ArtistRankedTrackRow(
    rank: Int,
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isCurrentTrack) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            Color.Transparent
        },
        label = "rankedRowBg",
    )
    val rowCorner by animateDpAsState(
        targetValue = if (isCurrentTrack) 22.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "rankedRowCorner",
    )

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(rowCorner),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(26.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isCurrentTrack && isPlaying) {
                    AnimatedEqualizerBars(
                        isPlaying = true,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = "$rank",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrentTrack) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            CoverArtImage(
                artworkUri = track.artworkUri,
                accentIndex = track.accentIndex,
                contentDescription = "Capa de ${track.title}",
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(50.dp),
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentTrack) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = track.source.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    Text(
                        text = formatDuration(track.durationMs),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                    contentDescription = if (isLiked) "Remover das curtidas" else "Salvar nas curtidas",
                    tint = if (isLiked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opções de ${track.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AlbumDetailPage(
    album: Album,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onPlayAlbum: (Album, Boolean) -> Unit,
    onToggleLike: (Track) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                )
            }
            Text(
                text = album.title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 185.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CoverArtImage(
                        artworkUri = album.artworkUri,
                        accentIndex = album.accentIndex,
                        contentDescription = "Capa de ${album.title}",
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.size(120.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = album.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPlayAlbum(album, false) },
                                shape = CircleShape,
                                modifier = Modifier.height(44.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Tocar")
                            }
                            FilledTonalIconButton(
                                onClick = { onPlayAlbum(album, true) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatório")
                            }
                        }
                    }
                }
            }

            itemsIndexed(album.tracks, key = { _, t -> "alb_${t.id}" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = currentTrack?.id == track.id,
                    isPlaying = isPlaying && currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(album.tracks, index) },
                    onToggleLike = { onToggleLike(track) },
                )
            }
        }
    }
}

@Composable
private fun LibraryFlatRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyLibraryPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1f mi", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1f mil", count / 1_000.0)
    else -> count.toString()
}
