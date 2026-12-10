package app.sonavo.feature.coverflow

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.SpinningVinylDisc
import app.sonavo.designsystem.components.TrackRow
import app.sonavo.designsystem.components.ambientTintFor
import app.sonavo.model.Album
import app.sonavo.model.Track
import kotlin.math.absoluteValue

@Composable
fun CoverFlowScreen(
    albums: List<Album>,
    currentTrack: Track?,
    isPlaying: Boolean,
    simpleMode: Boolean,
    likedIds: Set<String>,
    onToggleSimpleMode: (Boolean) -> Unit,
    onPlayAlbum: (Album, Boolean) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    onNavigateToSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Pausa animações quando o app vai para segundo plano (requisito de bateria/desempenho)
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) isForeground = false
            if (event == Lifecycle.Event.ON_RESUME) isForeground = true
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (albums.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ViewCarousel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Text(
                    text = "Nenhum álbum para o Cover Flow",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Adicione músicas ao aparelho ou busque faixas livres no Audius para girar suas capas aqui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onNavigateToSearch,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Explorar no Audius")
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { albums.size })
    val activeAlbum = albums[pagerState.currentPage.coerceIn(albums.indices)]
    val isActiveAlbumPlaying = isPlaying && activeAlbum.tracks.any { it.id == currentTrack?.id }

    val ambientColor by animateColorAsState(
        targetValue = ambientTintFor(activeAlbum.accentIndex),
        label = "coverFlowAmbient",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ambientColor.copy(alpha = if (simpleMode) 0.08f else 0.24f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        // Barra superior do Cover Flow com seletor de Modo simples
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${pagerState.currentPage + 1} de ${albums.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilterChip(
                selected = simpleMode,
                onClick = { onToggleSimpleMode(!simpleMode) },
                label = { Text("Modo simples") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("coverflow_simple_mode_chip"),
            )
        }

        // Carrossel Cover Flow com HorizontalPager + graphicsLayer (sem OpenGL)
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 76.dp),
            pageSpacing = if (simpleMode) 16.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp)
                .testTag("coverflow_pager"),
        ) { page ->
            val album = albums[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1.5f)
            val isCentered = page == pagerState.currentPage
            val spinDisc = !simpleMode && isForeground && isCentered && isActiveAlbumPlaying

            val vinylPeekOffset by animateDpAsState(
                targetValue = if (!simpleMode && isCentered && absOffset < 0.18f) {
                    if (isActiveAlbumPlaying) 44.dp else 28.dp
                } else {
                    0.dp
                },
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
                label = "vinylPeek",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = lerp(1f, if (simpleMode) 0.90f else 0.78f, absOffset.coerceIn(0f, 1f))
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, 0.56f, absOffset.coerceIn(0f, 1f))
                        if (!simpleMode) {
                            cameraDistance = 12f * density
                            rotationY = (pageOffset * -28f).coerceIn(-36f, 36f)
                            translationX = pageOffset * -18f
                        }
                    }
                    .clickable {
                        if (isCentered) {
                            onPlayAlbum(album, false)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (!simpleMode) {
                    SpinningVinylDisc(
                        isSpinning = spinDisc,
                        labelColor = ambientTintFor(album.accentIndex),
                        modifier = Modifier
                            .size(196.dp)
                            .offset(x = vinylPeekOffset),
                    )
                }

                CoverArtImage(
                    artworkUri = album.artworkUri,
                    accentIndex = album.accentIndex,
                    contentDescription = "Capa do álbum ${album.title}",
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .size(214.dp)
                        .aspectRatio(1f)
                        .shadow(
                            elevation = if (isCentered) 18.dp else 6.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = ambientTintFor(album.accentIndex),
                            spotColor = ambientTintFor(album.accentIndex),
                        ),
                )
            }
        }

        // Informações do álbum selecionado + controles
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = activeAlbum.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${activeAlbum.artist} · ${activeAlbum.tracks.size} faixa(s)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onPlayAlbum(activeAlbum, false) },
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("coverflow_play_album"),
                ) {
                    Icon(
                        imageVector = if (isActiveAlbumPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isActiveAlbumPlaying) "Tocando" else "Tocar álbum")
                }
                FilledTonalIconButton(
                    onClick = { onPlayAlbum(activeAlbum, true) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("coverflow_shuffle_album"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Tocar álbum em modo aleatório",
                    )
                }
            }
        }

        // Lista de faixas do álbum selecionado
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp),
        ) {
            itemsIndexed(activeAlbum.tracks, key = { _, t -> t.id }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = currentTrack?.id == track.id,
                    isPlaying = isPlaying && currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(activeAlbum.tracks, index) },
                    onToggleLike = { onToggleLike(track) },
                )
            }
        }
    }
}
