package app.sonavo.feature.playlists

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.ExpressiveFilterChip
import app.sonavo.designsystem.components.TrackRow
import app.sonavo.designsystem.components.ambientTintFor
import app.sonavo.model.AudioSource
import app.sonavo.model.Playlist
import app.sonavo.model.Track

@Composable
fun PlaylistsScreen(
    userName: String,
    playlists: List<Playlist>,
    likedTracks: List<Track>,
    trackCatalog: Map<String, Track>,
    requestedSelectionId: String?,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onBackToLibrary: () -> Unit,
    onClearRequestedSelection: () -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onMoveInPlaylist: (String, Int, Int) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var activeSelection by remember {
        mutableStateOf(
            requestedSelectionId ?: playlists.firstOrNull()?.id ?: "liked",
        )
    }
    var trackOptionsTarget by remember { mutableStateOf<Pair<Int, Track>?>(null) }

    LaunchedEffect(requestedSelectionId) {
        if (requestedSelectionId != null) {
            activeSelection = requestedSelectionId
            onClearRequestedSelection()
        }
    }

    val activePlaylist = if (activeSelection == "liked") {
        null
    } else {
        playlists.find { it.id == activeSelection }
    }

    // Fallback para "liked" caso a playlist ativa tenha sido excluída
    val viewingLiked = activeSelection == "liked" || activePlaylist == null
    val displayedTitle = if (viewingLiked) "Músicas Curtidas" else activePlaylist!!.name
    val displayedTracks = remember(viewingLiked, likedTracks, activePlaylist, trackCatalog) {
        if (viewingLiked) {
            likedTracks
        } else {
            activePlaylist!!.trackIds.mapNotNull { trackCatalog[it] }
        }
    }

    val totalMinutes = remember(displayedTracks) {
        (displayedTracks.sumOf { it.durationMs } / 60_000L).coerceAtLeast(if (displayedTracks.isEmpty()) 0L else 1L)
    }
    val heroTrack = displayedTracks.firstOrNull()
    val allLocalReady = displayedTracks.isNotEmpty() && displayedTracks.all { it.source == AudioSource.LOCAL }
    val isPlayingThisList = isPlaying && currentTrack != null && displayedTracks.any { it.id == currentTrack.id }

    val fabCorner by animateDpAsState(
        targetValue = if (isPlayingThisList) 27.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f),
        label = "playlistFabCorner",
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 185.dp),
    ) {
        // Barra superior (voltar + seletor/opções)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBackToLibrary,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar para Biblioteca",
                    )
                }

                Box {
                    IconButton(
                        onClick = { showHeaderMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlists_more_menu"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Opções de playlists",
                        )
                    }

                    DropdownMenu(
                        expanded = showHeaderMenu,
                        onDismissRequest = { showHeaderMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Nova playlist") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = {
                                showHeaderMenu = false
                                showCreateDialog = true
                            },
                        )
                        if (!viewingLiked && activePlaylist != null) {
                            DropdownMenuItem(
                                text = { Text("Excluir \"${activePlaylist.name}\"") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    val toDelete = activePlaylist.id
                                    showHeaderMenu = false
                                    activeSelection = "liked"
                                    onDeletePlaylist(toDelete)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Chips expressivos para alternar entre Músicas Curtidas e playlists locais
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveFilterChip(
                    text = "Curtidas (${likedTracks.size})",
                    selected = viewingLiked,
                    onClick = { activeSelection = "liked" },
                )
                playlists.forEach { pl ->
                    ExpressiveFilterChip(
                        text = pl.name,
                        selected = !viewingLiked && activePlaylist?.id == pl.id,
                        onClick = { activeSelection = pl.id },
                    )
                }
                ExpressiveFilterChip(
                    text = "+ Nova",
                    selected = false,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("playlists_create_button"),
                )
            }
        }

        // Spotify Playlist Hero centralizado (172dp capa, 28dp radius, 54dp Play FAB)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (heroTrack != null) {
                    CoverArtImage(
                        artworkUri = heroTrack.artworkUri,
                        accentIndex = heroTrack.accentIndex,
                        contentDescription = "Capa de $displayedTitle",
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .size(172.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = ambientTintFor(heroTrack.accentIndex),
                            ),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(172.dp)
                            .shadow(18.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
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
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = displayedTitle,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Criada por $userName • ${displayedTracks.size} faixa(s), $totalMinutes min",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = {
                                if (displayedTracks.isNotEmpty()) {
                                    onPlayTrack(displayedTracks, 0)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = if (allLocalReady) "Disponível offline" else "Reprodução local e streaming",
                                tint = if (allLocalReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (displayedTracks.isNotEmpty()) {
                                    onPlayTrack(displayedTracks.shuffled(), 0)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Reproduzir em ordem aleatória",
                            )
                        }
                    }

                    // Play FAB 54dp com borda morfológica (20dp -> círculo)
                    Surface(
                        onClick = {
                            if (displayedTracks.isNotEmpty()) {
                                onPlayTrack(displayedTracks, 0)
                            }
                        },
                        shape = RoundedCornerShape(fabCorner),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("playlist_play_fab"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlayingThisList) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Tocar playlist",
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
        }

        if (displayedTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (viewingLiked) {
                            "Toque no coração em qualquer faixa para salvar suas músicas favoritas aqui."
                        } else {
                            "Esta playlist ainda está vazia. Adicione faixas pelo player em tela cheia."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            itemsIndexed(displayedTracks, key = { idx, t -> "${activeSelection}_${idx}_${t.id}" }) { index, track ->
                Box {
                    TrackRow(
                        track = track,
                        isCurrentTrack = currentTrack?.id == track.id,
                        isPlaying = isPlaying && currentTrack?.id == track.id,
                        isLiked = track.id in likedIds,
                        onClick = { onPlayTrack(displayedTracks, index) },
                        onToggleLike = { onToggleLike(track) },
                        onMoreClick = if (!viewingLiked && activePlaylist != null) {
                            { trackOptionsTarget = index to track }
                        } else {
                            null
                        },
                    )

                    if (!viewingLiked && activePlaylist != null && trackOptionsTarget?.first == index) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { trackOptionsTarget = null },
                        ) {
                            if (index > 0) {
                                DropdownMenuItem(
                                    text = { Text("Subir na playlist") },
                                    leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                    onClick = {
                                        onMoveInPlaylist(activePlaylist.id, index, index - 1)
                                        trackOptionsTarget = null
                                    },
                                )
                            }
                            if (index < displayedTracks.lastIndex) {
                                DropdownMenuItem(
                                    text = { Text("Descer na playlist") },
                                    leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                    onClick = {
                                        onMoveInPlaylist(activePlaylist.id, index, index + 1)
                                        trackOptionsTarget = null
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Remover da playlist") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    onRemoveFromPlaylist(activePlaylist.id, track.id)
                                    trackOptionsTarget = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nova playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Nome da playlist") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreatePlaylist(name, "")
                        showCreateDialog = false
                    },
                ) {
                    Text("Criar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
