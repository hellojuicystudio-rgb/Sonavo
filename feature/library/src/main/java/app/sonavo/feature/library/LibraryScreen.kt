package app.sonavo.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.sonavo.designsystem.components.CoverArtImage
import app.sonavo.designsystem.components.TrackRow
import app.sonavo.model.Album
import app.sonavo.model.Artist
import app.sonavo.model.Track

@Composable
fun LibraryScreen(
    albums: List<Album>,
    artists: List<Artist>,
    tracks: List<Track>,
    hasAudioPermission: Boolean,
    isCoverFlowMode: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onToggleCoverFlowMode: (Boolean) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onPlayAlbum: (Album, Boolean) -> Unit,
    onToggleLike: (Track) -> Unit,
    coverFlowContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Álbuns, 1=Artistas, 2=Músicas
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }

    BackHandler(enabled = selectedAlbum != null || isCoverFlowMode) {
        if (selectedAlbum != null) {
            selectedAlbum = null
        } else if (isCoverFlowMode) {
            onToggleCoverFlowMode(false)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Cabeçalho com alternador de Cover Flow (conforme docs/DESCRICAO.md)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (selectedAlbum != null && !isCoverFlowMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = { selectedAlbum = null },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar aos álbuns",
                        )
                    }
                    Text(
                        text = selectedAlbum?.title.orEmpty(),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(
                    text = if (isCoverFlowMode) "Cover Flow" else "Biblioteca",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            FilledTonalButton(
                onClick = { onToggleCoverFlowMode(!isCoverFlowMode) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("library_coverflow_toggle"),
            ) {
                Icon(
                    imageVector = if (isCoverFlowMode) Icons.Rounded.GridView else Icons.Rounded.ViewCarousel,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isCoverFlowMode) "Grade" else "Cover Flow")
            }
        }

        AnimatedContent(
            targetState = isCoverFlowMode,
            label = "libraryCoverFlowSwitch",
            modifier = Modifier.weight(1f),
        ) { coverFlowActive ->
            if (coverFlowActive) {
                coverFlowContent()
            } else if (selectedAlbum != null) {
                val album = selectedAlbum!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 148.dp),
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
                                shape = RoundedCornerShape(22.dp),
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
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Seletor segmentado Álbuns / Artistas / Músicas
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    ) {
                        listOf("Álbuns", "Artistas", "Músicas").forEachIndexed { index, title ->
                            SegmentedButton(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                                label = { Text(title, maxLines = 1) },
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
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable { selectedAlbum = album },
                                        ) {
                                            CoverArtImage(
                                                artworkUri = album.artworkUri,
                                                accentIndex = album.accentIndex,
                                                contentDescription = "Capa de ${album.title}",
                                                shape = RoundedCornerShape(20.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f),
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = album.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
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

                        1 -> {
                            if (artists.isEmpty()) {
                                EmptyLibraryPlaceholder(
                                    icon = Icons.Rounded.Person,
                                    message = "Nenhum artista encontrado ainda.",
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(top = 8.dp, bottom = 185.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(artists, key = { it.id }) { artist ->
                                        val artistTracks = tracks.filter { it.artist == artist.name }
                                        ListItem(
                                            modifier = Modifier
                                                .clickable {
                                                    if (artistTracks.isNotEmpty()) {
                                                        onPlayTrack(artistTracks, 0)
                                                    }
                                                }
                                                .padding(horizontal = 8.dp),
                                            leadingContent = {
                                                CoverArtImage(
                                                    artworkUri = artist.artworkUri,
                                                    accentIndex = artist.accentIndex,
                                                    contentDescription = artist.name,
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(52.dp),
                                                )
                                            },
                                            headlineContent = {
                                                Text(
                                                    text = artist.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            supportingContent = {
                                                Text(
                                                    text = "${artist.albumCount} álbum(ns) · ${artist.trackCount} faixa(s)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            },
                                        )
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
