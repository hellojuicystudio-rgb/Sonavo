package app.sonavo.feature.home

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.ExpressiveFilterChip
import app.sonavo.designsystem.components.SectionHeader
import app.sonavo.designsystem.components.SectionLabel
import app.sonavo.designsystem.components.TrackRow
import app.sonavo.designsystem.components.UserAvatarImage
import app.sonavo.designsystem.components.ambientTintFor
import app.sonavo.model.Album
import app.sonavo.model.Track

private data class HeroSlide(
    val title: String,
    val subtitle: String,
    val artworkUri: String?,
    val accentIndex: Int,
    val album: Album? = null,
    val track: Track? = null,
)

private data class QuickShortcut(
    val id: String,
    val title: String,
    val artworkUri: String?,
    val accentIndex: Int,
    val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
    userName: String,
    userAvatarUri: String?,
    localTracks: List<Track>,
    trendingTracks: List<Track>,
    featuredAlbums: List<Album>,
    isAudiusLoading: Boolean,
    audiusError: String?,
    hasAudioPermission: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onUpdateUserName: (String) -> Unit,
    onPickUserAvatar: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRetryAudius: () -> Unit,
    onExploreArtist: (String) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=Tudo, 1=Músicas, 2=Álbuns

    val allCombinedTracks = remember(localTracks, trendingTracks) {
        (localTracks + trendingTracks).distinctBy { it.id }
    }

    val slides = remember(selectedFilter, featuredAlbums, allCombinedTracks, trendingTracks) {
        when (selectedFilter) {
            1 -> allCombinedTracks.take(8).map { track ->
                HeroSlide(
                    title = track.title,
                    subtitle = track.artist,
                    artworkUri = track.artworkUri,
                    accentIndex = track.accentIndex,
                    track = track,
                )
            }
            else -> if (featuredAlbums.isNotEmpty()) {
                featuredAlbums.take(8).map { album ->
                    HeroSlide(
                        title = album.title,
                        subtitle = album.artist,
                        artworkUri = album.artworkUri,
                        accentIndex = album.accentIndex,
                        album = album,
                    )
                }
            } else {
                trendingTracks.take(8).map { track ->
                    HeroSlide(
                        title = track.title,
                        subtitle = track.artist,
                        artworkUri = track.artworkUri,
                        accentIndex = track.accentIndex,
                        track = track,
                    )
                }
            }
        }
    }

    val quickShortcuts = remember(selectedFilter, allCombinedTracks, featuredAlbums) {
        if (selectedFilter == 2 && featuredAlbums.isNotEmpty()) {
            featuredAlbums.take(4).map { album ->
                QuickShortcut(
                    id = "qs_alb_${album.id}",
                    title = album.title,
                    artworkUri = album.artworkUri,
                    accentIndex = album.accentIndex,
                    onClick = { onPlayAlbum(album) },
                )
            }
        } else {
            allCombinedTracks.take(4).mapIndexed { index, track ->
                QuickShortcut(
                    id = "qs_trk_${track.id}",
                    title = track.title,
                    artworkUri = track.artworkUri,
                    accentIndex = track.accentIndex,
                    onClick = { onPlayTrack(allCombinedTracks, index) },
                )
            }
        }
    }

    val madeForYouItems = remember(featuredAlbums, allCombinedTracks) {
        if (featuredAlbums.isNotEmpty()) {
            featuredAlbums.take(6).mapIndexed { idx, album ->
                HeroSlide(
                    title = "Daily Mix ${idx + 1}",
                    subtitle = album.artist,
                    artworkUri = album.artworkUri,
                    accentIndex = album.accentIndex,
                    album = album,
                )
            }
        } else {
            allCombinedTracks.take(6).mapIndexed { idx, track ->
                HeroSlide(
                    title = "Daily Mix ${idx + 1}",
                    subtitle = track.artist,
                    artworkUri = track.artworkUri,
                    accentIndex = track.accentIndex,
                    track = track,
                )
            }
        }
    }

    val pagerState = rememberPagerState(pageCount = { slides.size.coerceAtLeast(1) })
    val activePageIndex = pagerState.currentPage.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val activeSlide = slides.getOrNull(activePageIndex)

    val proceduralTint by animateColorAsState(
        targetValue = ambientTintFor(activeSlide?.accentIndex ?: 0),
        animationSpec = tween(550),
        label = "proceduralTint",
    )
    val orbShiftX by animateFloatAsState(
        targetValue = (activePageIndex - 1.5f) * 42f,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 58f),
        label = "orbShiftX",
    )
    val orbShiftY by animateFloatAsState(
        targetValue = if (activePageIndex % 2 == 0) -22f else 22f,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 58f),
        label = "orbShiftY",
    )
    val orbScale by animateFloatAsState(
        targetValue = if (activePageIndex % 2 == 0) 1.0f else 1.12f,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 58f),
        label = "orbScale",
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 185.dp),
    ) {
        // Zona Hero com Procedural Blur + Dual Orbs fundido à superfície
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            ) {
                // Procedural Blur Backdrop + Orbs atrás do cabeçalho, grid rápido e destaques
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(y = (-28).dp),
                ) {
                    if (activeSlide != null) {
                        Crossfade(
                            targetState = activeSlide.artworkUri ?: activeSlide.accentIndex.toString(),
                            animationSpec = tween(520),
                            label = "heroBlurCrossfade",
                        ) { _ ->
                            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier
                                    .fillMaxSize()
                                    .blur(56.dp, BlurredEdgeTreatment.Unbounded)
                                    .alpha(0.56f)
                            } else {
                                Modifier
                                    .fillMaxSize()
                                    .alpha(0.24f)
                            }
                            CoverArtImage(
                                artworkUri = activeSlide.artworkUri,
                                accentIndex = activeSlide.accentIndex,
                                contentDescription = null,
                                shape = RoundedCornerShape(0.dp),
                                modifier = blurModifier,
                            )
                        }
                    }

                    // Dual Procedural Orbs (orb-1: primary, orb-2: tertiary)
                    val primaryOrb = MaterialTheme.colorScheme.primary
                    val tertiaryOrb = MaterialTheme.colorScheme.tertiary
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .offset(x = (-50).dp, y = (-30).dp)
                            .graphicsLayer {
                                translationX = orbShiftX
                                translationY = orbShiftY
                                scaleX = orbScale
                                scaleY = orbScale
                            }
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        primaryOrb.copy(alpha = 0.34f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 60.dp, y = 40.dp)
                            .graphicsLayer {
                                translationX = -orbShiftX
                                translationY = -orbShiftY
                                scaleX = 1.18f - (orbScale - 1f)
                                scaleY = 1.18f - (orbScale - 1f)
                            }
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        tertiaryOrb.copy(alpha = 0.32f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )

                    // Gradiente de fusão suave para a superfície da página
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        proceduralTint.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.06f else 0.22f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.48f),
                                        MaterialTheme.colorScheme.surface,
                                    ),
                                ),
                            ),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                ) {
                    // Header limpo: Foto do usuário + Nome e ícone de Configurações
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showProfileDialog = true }
                                .padding(vertical = 4.dp)
                                .testTag("home_user_profile"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(38.dp),
                            ) {
                                UserAvatarImage(
                                    avatarUri = userAvatarUri,
                                    contentDescription = "Foto de perfil de $userName",
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Text(
                                text = userName,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Configurações",
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // M3 Expressive Filter Chips (Tudo / Músicas / Álbuns)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Tudo", "Músicas", "Álbuns").forEachIndexed { idx, label ->
                            ExpressiveFilterChip(
                                text = label,
                                selected = selectedFilter == idx,
                                onClick = { selectedFilter = idx },
                            )
                        }
                    }

                    // 2x2 Quick Shortcuts Grid
                    if (quickShortcuts.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            quickShortcuts.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    rowItems.forEach { shortcut ->
                                        Surface(
                                            onClick = shortcut.onClick,
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.08f),
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(end = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                CoverArtImage(
                                                    artworkUri = shortcut.artworkUri,
                                                    accentIndex = shortcut.accentIndex,
                                                    contentDescription = shortcut.title,
                                                    shape = RoundedCornerShape(0.dp),
                                                    modifier = Modifier.size(52.dp),
                                                )
                                                Text(
                                                    text = shortcut.title,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 15.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    SectionLabel(
                        text = "Destaques",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )

                    Spacer(Modifier.height(10.dp))

                    if (slides.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .height(200.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isAudiusLoading) {
                                    CircularProgressIndicator()
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "Conecte-se ou adicione músicas locais",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        if (audiusError != null) {
                                            TextButton(onClick = onRetryAudius) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Atualizar Audius")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Ranked Portrait Carousel (154dp x 214dp)
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(154.dp),
                            pageSpacing = 12.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_hero_carousel"),
                        ) { page ->
                            val slide = slides[page]
                            Box(
                                modifier = Modifier
                                    .width(154.dp)
                                    .height(214.dp)
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = ambientTintFor(slide.accentIndex),
                                    )
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable {
                                        when {
                                            slide.album != null -> onPlayAlbum(slide.album)
                                            slide.track != null -> onPlayTrack(listOf(slide.track), 0)
                                        }
                                    },
                            ) {
                                CoverArtImage(
                                    artworkUri = slide.artworkUri,
                                    accentIndex = slide.accentIndex,
                                    contentDescription = slide.title,
                                    shape = RoundedCornerShape(26.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Black.copy(alpha = 0.28f),
                                                    0.35f to Color.Transparent,
                                                    0.74f to Color.Black.copy(alpha = 0.56f),
                                                    1.0f to Color.Black.copy(alpha = 0.88f),
                                                ),
                                            ),
                                        )
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                ) {
                                    // Top-left large rank number
                                    Text(
                                        text = "${page + 1}",
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-1).sp,
                                        color = Color.White.copy(alpha = 0.94f),
                                        modifier = Modifier.align(Alignment.TopStart),
                                    )

                                    // Bottom-center title & artist
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = slide.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.2).sp,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = slide.subtitle,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.82f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Shelf horizontal: Feito para {userName}
        if (madeForYouItems.isNotEmpty() && selectedFilter != 1) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(
                        text = "Feito para $userName",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(madeForYouItems) { _, item ->
                            Column(
                                modifier = Modifier
                                    .width(132.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable {
                                        when {
                                            item.album != null -> onPlayAlbum(item.album)
                                            item.track != null -> onPlayTrack(listOf(item.track), 0)
                                        }
                                    },
                            ) {
                                CoverArtImage(
                                    artworkUri = item.artworkUri,
                                    accentIndex = item.accentIndex,
                                    contentDescription = item.title,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .size(132.dp)
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = RoundedCornerShape(24.dp),
                                            ambientColor = ambientTintFor(item.accentIndex),
                                        ),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Descoberta por artista: cada atalho pesquisa o catálogo gratuito do Audius.
        item {
            val internationalArtists = listOf("Post Malone", "The Weeknd")
            val brazilianArtists = listOf(
                "Anitta",
                "Emicida",
                "Djonga",
                "BK",
                "Ludmilla",
                "Marília Mendonça",
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(
                    text = "Explorar artistas",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
                Text(
                    text = "Buscas nos catálogos gratuitos Audius e Jamendo. A disponibilidade varia por artista.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
                )
                SectionLabel(
                    text = "Internacionais",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(internationalArtists) { _, artist ->
                        OutlinedButton(
                            onClick = { onExploreArtist(artist) },
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Text(artist, maxLines = 1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                SectionLabel(
                    text = "Nacionais",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(brazilianArtists) { _, artist ->
                        OutlinedButton(
                            onClick = { onExploreArtist(artist) },
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Text(artist, maxLines = 1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Banner discreto de permissão se músicas locais não estiverem liberadas
        if (!hasAudioPermission) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(22.dp),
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
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Libere os áudios locais para ver sua coleção completa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onRequestAudioPermission,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_permission_button"),
                        ) {
                            Text("Permitir")
                        }
                    }
                }
            }
        }

        // Tocadas recentemente
        item {
            SectionHeader(
                title = "Tocadas recentemente",
                actionLabel = if (!isAudiusLoading) "Atualizar" else null,
                onActionClick = onRetryAudius,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }

        if (isAudiusLoading && allCombinedTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            itemsIndexed(allCombinedTracks.take(14), key = { _, t -> "home_trk_${t.id}" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = currentTrack?.id == track.id,
                    isPlaying = isPlaying && currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(allCombinedTracks, index) },
                    onToggleLike = { onToggleLike(track) },
                )
            }
        }
    }

    if (showProfileDialog) {
        var draftName by remember(userName) { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Seu perfil") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    UserAvatarImage(
                        avatarUri = userAvatarUri,
                        contentDescription = "Foto de perfil",
                        modifier = Modifier.size(84.dp),
                    )
                    OutlinedButton(
                        onClick = onPickUserAvatar,
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Alterar foto")
                    }
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        label = { Text("Seu nome") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = draftName.isNotBlank(),
                    onClick = {
                        onUpdateUserName(draftName)
                        showProfileDialog = false
                    },
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
