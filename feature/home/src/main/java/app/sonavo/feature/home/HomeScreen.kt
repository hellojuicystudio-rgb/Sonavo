package app.sonavo.feature.home

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.designsystem.components.CoverArtImage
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
    val badge: String,
    val artworkUri: String?,
    val accentIndex: Int,
    val album: Album? = null,
    val track: Track? = null,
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
    onPlayTrack: (List<Track>, Int) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showProfileDialog by remember { mutableStateOf(false) }

    val slides = if (featuredAlbums.isNotEmpty()) {
        featuredAlbums.take(6).mapIndexed { index, album ->
            HeroSlide(
                title = album.title,
                subtitle = album.artist,
                badge = when (index) {
                    0 -> "Em alta"
                    1 -> "Novo Álbum"
                    2 -> "Seleção"
                    else -> album.source.label
                },
                artworkUri = album.artworkUri,
                accentIndex = album.accentIndex,
                album = album,
            )
        }
    } else {
        trendingTracks.take(6).mapIndexed { index, track ->
            HeroSlide(
                title = track.title,
                subtitle = track.artist,
                badge = if (index == 0) "Em alta" else track.source.label,
                artworkUri = track.artworkUri,
                accentIndex = track.accentIndex,
                track = track,
            )
        }
    }

    val pagerState = rememberPagerState(pageCount = { slides.size.coerceAtLeast(1) })
    val activeSlide = slides.getOrNull(pagerState.currentPage)
    val proceduralTint by animateColorAsState(
        targetValue = ambientTintFor(activeSlide?.accentIndex ?: 0),
        animationSpec = tween(500),
        label = "proceduralTint",
    )

    val combinedRecent = (localTracks + trendingTracks).distinctBy { it.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 185.dp),
    ) {
        // Zona Hero com Procedural Blur Backdrop fundido à página
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                // Procedural Blur Backdrop atrás do cabeçalho + carrossel
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(y = (-24).dp),
                ) {
                    if (activeSlide != null) {
                        Crossfade(
                            targetState = activeSlide.artworkUri ?: activeSlide.accentIndex.toString(),
                            animationSpec = tween(600),
                            label = "heroBlurCrossfade",
                        ) { _ ->
                            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier
                                    .fillMaxSize()
                                    .blur(56.dp, BlurredEdgeTreatment.Unbounded)
                                    .alpha(0.45f)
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

                    // Gradiente de fusão suave para a superfície da página
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        proceduralTint.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.08f else 0.28f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.surface,
                                    ),
                                ),
                            ),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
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
                                .clip(CircleShape)
                                .clickable { showProfileDialog = true }
                                .padding(vertical = 4.dp)
                                .testTag("home_user_profile"),
                        ) {
                            Surface(
                                shape = CircleShape,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(44.dp),
                            ) {
                                UserAvatarImage(
                                    avatarUri = userAvatarUri,
                                    contentDescription = "Foto de perfil de $userName",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Text(
                                text = userName,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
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

                    Spacer(Modifier.height(14.dp))

                    SectionLabel(
                        text = "Destaques",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )

                    Spacer(Modifier.height(10.dp))

                    if (slides.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(28.dp),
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
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(298.dp),
                            pageSpacing = 14.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_hero_carousel"),
                        ) { page ->
                            val slide = slides[page]
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = RoundedCornerShape(28.dp),
                                        ambientColor = ambientTintFor(slide.accentIndex),
                                    )
                                    .clip(RoundedCornerShape(28.dp))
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
                                    shape = RoundedCornerShape(28.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.14f),
                                                    Color.Black.copy(alpha = 0.76f),
                                                ),
                                            ),
                                        )
                                        .padding(18.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.align(Alignment.BottomStart),
                                    ) {
                                        Surface(
                                            color = Color.White.copy(alpha = 0.22f),
                                            shape = CircleShape,
                                        ) {
                                            Text(
                                                text = slide.badge.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.6.sp,
                                                ),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = slide.title,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = slide.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                            color = Color.White.copy(alpha = 0.85f),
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

        // Tocadas recentemente / Faixas em alta
        item {
            SectionHeader(
                title = "Tocadas recentemente",
                actionLabel = if (!isAudiusLoading) "Atualizar" else null,
                onActionClick = onRetryAudius,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }

        if (isAudiusLoading && combinedRecent.isEmpty()) {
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
            itemsIndexed(combinedRecent.take(12), key = { _, t -> "home_trk_${t.id}" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = currentTrack?.id == track.id,
                    isPlaying = isPlaying && currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(combinedRecent, index) },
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
