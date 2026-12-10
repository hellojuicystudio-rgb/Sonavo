package app.sonavo.feature.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.shadow
import android.os.Build
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.common.formatDuration
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.SpinningVinylDisc
import app.sonavo.designsystem.components.SquigglySeekBar
import app.sonavo.designsystem.components.ambientTintFor
import app.sonavo.model.PlaybackSnapshot
import app.sonavo.model.Playlist
import app.sonavo.model.RepeatMode
import app.sonavo.model.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    snapshot: PlaybackSnapshot,
    isLiked: Boolean,
    playlists: List<Playlist>,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onAddToPlaylist: (String, Track) -> Unit,
    onCreateAndAddPlaylist: (String, Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = snapshot.currentTrack ?: return
    var showVinylMode by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLicenseSheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }

    val ambientColor by animateColorAsState(
        targetValue = ambientTintFor(track.accentIndex),
        label = "nowPlayingAmbient",
    )

    // Escala fluida do protótipo (.playing .cover-art { transform: scale(1.045); })
    val artScale by animateFloatAsState(
        targetValue = if (snapshot.isPlaying) 1.045f else 0.97f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "artScale",
    )

    // Borda morfológica da capa (30dp pausado -> 38dp tocando)
    val coverCorner by animateDpAsState(
        targetValue = if (snapshot.isPlaying) 38.dp else 30.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "coverCorner",
    )

    // Morfismo do botão Play/Pause do protótipo (26dp pausado -> círculo 37dp tocando)
    val playButtonCorner by animateDpAsState(
        targetValue = if (snapshot.isPlaying) 37.dp else 26.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f),
        label = "playCorner",
    )

    Box(modifier = modifier.fillMaxSize()) {
        NowPlayingBackdrop(track = track, ambientColor = ambientColor)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimizar player",
                        modifier = Modifier.size(28.dp),
                    )
                }

                Text(
                    text = "TOCANDO DA PLAYLIST",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                IconButton(
                    onClick = { showLicenseSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_info"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Créditos e opções",
                    )
                }
            }

            // Seletor discreto Capa / Vinil
            SingleChoiceSegmentedButtonRow(modifier = Modifier.height(36.dp)) {
                SegmentedButton(
                    selected = !showVinylMode,
                    onClick = { showVinylMode = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text("Capa", style = MaterialTheme.typography.labelMedium) },
                )
                SegmentedButton(
                    selected = showVinylMode,
                    onClick = { showVinylMode = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text("Vinil", style = MaterialTheme.typography.labelMedium) },
                )
            }

            // Cover Wrapper (aspect-ratio 1/1, radius 28dp)
            AnimatedContent(
                targetState = showVinylMode,
                label = "artworkVinylSwitch",
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    },
            ) { vinyl ->
                if (vinyl) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        SpinningVinylDisc(
                            isSpinning = snapshot.isPlaying,
                            labelColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxSize(0.94f),
                        )
                        CoverArtImage(
                            artworkUri = track.artworkUri,
                            accentIndex = track.accentIndex,
                            contentDescription = "Centro do vinil de ${track.title}",
                            shape = CircleShape,
                            modifier = Modifier.fillMaxSize(0.34f),
                        )
                    }
                } else {
                    CoverArtImage(
                        artworkUri = track.artworkUri,
                        accentIndex = track.accentIndex,
                        contentDescription = "Capa de ${track.title}",
                        shape = RoundedCornerShape(coverCorner),
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(coverCorner),
                                ambientColor = ambientColor,
                            ),
                    )
                }
            }

            // Bloco inferior: título, barra de progresso, controles e ações extras
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${track.artist} · ${track.source.label}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = { onToggleLike(track) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_like"),
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Remover curtida" else "Curtir faixa",
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SquigglySeekBar(
                    positionMs = snapshot.positionMs,
                    durationMs = snapshot.durationMs,
                    isPlaying = snapshot.isPlaying,
                    onSeek = onSeek,
                    activeColor = MaterialTheme.colorScheme.primary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(snapshot.positionMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDuration(snapshot.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Controles do protótipo: SpaceBetween, tonal squircle 52dp (18dp radius) + play morph 74dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_shuffle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Alternar aleatório",
                            tint = if (snapshot.shuffleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onSkipPrevious,
                        shape = RoundedCornerShape(18.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("now_playing_prev"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Faixa anterior",
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        shape = RoundedCornerShape(playButtonCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .size(74.dp)
                            .testTag("now_playing_play_pause"),
                    ) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pausar" else "Tocar",
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onSkipNext,
                        shape = RoundedCornerShape(18.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("now_playing_next"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Próxima faixa",
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_repeat"),
                    ) {
                        Icon(
                            imageVector = if (snapshot.repeatMode == RepeatMode.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Modo repetir",
                            tint = if (snapshot.repeatMode != RepeatMode.OFF) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TextButton(
                                onClick = { showQueueSheet = true },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Fila (${snapshot.queue.size})")
                            }
                            TextButton(
                                onClick = { showPlaylistSheet = true },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Playlist")
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Fila de reprodução",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                if (snapshot.queue.isEmpty()) {
                    Text(
                        text = "Nenhuma faixa na fila.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        itemsIndexed(snapshot.queue, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                            val isActive = index == snapshot.currentIndex
                            ListItem(
                                modifier = Modifier
                                    .clickable { onJumpToQueueIndex(index) }
                                    .padding(horizontal = 8.dp),
                                leadingContent = {
                                    CoverArtImage(
                                        artworkUri = item.artworkUri,
                                        accentIndex = item.accentIndex,
                                        contentDescription = null,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(44.dp),
                                    )
                                },
                                headlineContent = {
                                    Text(
                                        text = item.title,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = item.artist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (index > 0) {
                                            IconButton(
                                                onClick = { onMoveQueueItem(index, index - 1) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Mover para cima")
                                            }
                                        }
                                        if (index < snapshot.queue.lastIndex) {
                                            IconButton(
                                                onClick = { onMoveQueueItem(index, index + 1) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Mover para baixo")
                                            }
                                        }
                                        if (snapshot.queue.size > 1) {
                                            IconButton(
                                                onClick = { onRemoveQueueItem(index) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover da fila")
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLicenseSheet) {
        ModalBottomSheet(onDismissRequest = { showLicenseSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text("Créditos e licença", style = MaterialTheme.typography.headlineSmall)
                }
                Text("Faixa: ${track.title}", style = MaterialTheme.typography.titleMedium)
                Text("Artista: ${track.artist}", style = MaterialTheme.typography.bodyMedium)
                Text("Fonte: ${track.source.label}", style = MaterialTheme.typography.bodyMedium)
                Text("Licença: ${track.license.name}", style = MaterialTheme.typography.bodyMedium)
                if (track.license.originUrl.isNotBlank()) {
                    Text(
                        text = "Origem: ${track.license.originUrl}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }

    if (showPlaylistSheet) {
        ModalBottomSheet(onDismissRequest = { showPlaylistSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Adicionar à playlist",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "Você ainda não criou nenhuma playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    TextButton(
                        onClick = {
                            onCreateAndAddPlaylist("Night Vibes", track)
                            showPlaylistSheet = false
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Criar \"Night Vibes\" e adicionar")
                    }
                } else {
                    playlists.forEach { pl ->
                        ListItem(
                            headlineContent = { Text(pl.name) },
                            supportingContent = { Text("${pl.trackIds.size} faixa(s)") },
                            modifier = Modifier.clickable {
                                onAddToPlaylist(pl.id, track)
                                showPlaylistSheet = false
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fundo do player: a própria capa, ampliada e desfocada (API 31+), coberta por um véu
 * da cor da superfície para manter o contraste. Abaixo do Android 12 cai para o degradê ambiente.
 */
@Composable
private fun NowPlayingBackdrop(
    track: Track,
    ambientColor: Color,
) {
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surface),
    ) {
        if (canBlur) {
            CoverArtImage(
                artworkUri = track.artworkUri,
                accentIndex = track.accentIndex,
                contentDescription = null,
                shape = RectangleShape,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.35f
                        scaleY = 1.35f
                    }
                    .blur(72.dp, BlurredEdgeTreatment.Unbounded),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ambientColor.copy(alpha = 0.18f),
                            surface.copy(alpha = if (canBlur) 0.74f else 1f),
                            surface.copy(alpha = if (canBlur) 0.90f else 1f),
                        ),
                    ),
                ),
        )
    }
}
