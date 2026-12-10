package app.sonavo.feature.search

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.designsystem.components.ExpressiveFilterChip
import app.sonavo.designsystem.components.SectionLabel
import app.sonavo.designsystem.components.TrackRow
import app.sonavo.model.Track
import app.sonavo.network.MusicBrainz

private data class BrowseCategory(
    val title: String,
    val queryTerm: String,
    val color: Color,
    val icon: ImageVector,
)

@Composable
fun SearchScreen(
    query: String,
    localTracks: List<Track>,
    remoteResults: List<Track>,
    catalogResults: List<MusicBrainz.RecordingResult>,
    isSearchingRemote: Boolean,
    searchError: String?,
    currentTrack: Track?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSubmitRemoteSearch: (String) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current
    var sourceFilter by remember { mutableIntStateOf(0) } // 0=Tudo, 1=Local, 2=Audius

    val categories = remember {
        listOf(
            BrowseCategory("Lofi & Chill", "Lofi", Color(0xFF386A20), Icons.Rounded.Headphones),
            BrowseCategory("Synthwave", "Synthwave", Color(0xFF6750A4), Icons.Rounded.Album),
            BrowseCategory("Acústico", "Acoustic", Color(0xFF9C4146), Icons.Rounded.MusicNote),
            BrowseCategory("Paradas", "Electronic", Color(0xFF006493), Icons.AutoMirrored.Rounded.TrendingUp),
        )
    }

    val filteredLocal = remember(query, localTracks) {
        if (query.isBlank()) localTracks.take(8)
        else localTracks.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.albumTitle.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 185.dp),
    ) {
        // Cabeçalho Buscar + barra em pílula
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = "Buscar",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                text = "O que você quer ouvir?",
                                fontSize = 14.sp,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                if (query.isNotBlank()) onSubmitRemoteSearch(query)
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_input"),
                    )

                    if (query.isNotBlank()) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                onSubmitRemoteSearch(query)
                            },
                            enabled = !isSearchingRemote,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("search_submit"),
                        ) {
                            Text("Ir")
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                SectionLabel(text = "Navegar por seções")

                Spacer(Modifier.height(10.dp))

                // Grade 2x2 colorida com ícones rotacionados em marca d'água
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    categories.chunked(2).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowCats.forEach { cat ->
                                Surface(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onQueryChange(cat.queryTerm)
                                        onSubmitRemoteSearch(cat.queryTerm)
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    color = cat.color,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(84.dp),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = cat.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(14.dp),
                                        )
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = 6.dp, y = 8.dp)
                                                .size(56.dp)
                                                .rotate(-15f)
                                                .alpha(0.25f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Filtros expressivos
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Tudo", "Local", "Audius").forEachIndexed { index, label ->
                        ExpressiveFilterChip(
                            text = label,
                            selected = sourceFilter == index,
                            onClick = { sourceFilter = index },
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionLabel(
                    text = if (query.isBlank()) "Sugestões" else "Resultados",
                )
                Spacer(Modifier.height(6.dp))
            }
        }

        if (isSearchingRemote) {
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
        }

        if (!searchError.isNullOrBlank()) {
            item {
                Text(
                    text = searchError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }

        if (sourceFilter != 2 && filteredLocal.isNotEmpty()) {
            itemsIndexed(filteredLocal, key = { _, t -> "srch_loc_${t.id}" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = currentTrack?.id == track.id,
                    isPlaying = isPlaying && currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(filteredLocal, index) },
                    onToggleLike = { onToggleLike(track) },
                )
            }
        }

        if (sourceFilter != 1 && remoteResults.isNotEmpty()) {
            itemsIndexed(remoteResults, key = { _, t -> "srch_rem_${t.id}" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = currentTrack?.id == track.id,
                    isPlaying = isPlaying && currentTrack?.id == track.id,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(remoteResults, index) },
                    onToggleLike = { onToggleLike(track) },
                )
            }
        }

        if (catalogResults.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    SectionLabel(text = "Catálogo musical · metadados")
                    Text(
                        text = "Estas gravações foram localizadas em um catálogo aberto. Não incluem áudio para reprodução no Sonavo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            itemsIndexed(catalogResults, key = { _, item -> "mb_recording_${item.id}" }) { _, item ->
                Surface(
                    onClick = { uriHandler.openUri("https://musicbrainz.org/recording/${item.id}") },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(item.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            if (item.release.isNotBlank()) {
                                Text(item.release, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        Text("Abrir", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (!isSearchingRemote && filteredLocal.isEmpty() && remoteResults.isEmpty() && searchError == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (query.isBlank()) {
                            "Toque em uma seção acima ou digite para buscar no catálogo gratuito do Audius e nos arquivos locais."
                        } else {
                            "Nenhuma faixa encontrada. Toque em \"Ir\" para pesquisar no Audius."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
