package app.sonavo

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.sonavo.network.Audius
import app.sonavo.player.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Song(val title: String, val artist: String, val uri: String)

private fun localSongs(context: Context): List<Song> {
    val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val cols = arrayOf("_id", "title", "artist")
    return context.contentResolver.query(base, cols, "is_music != 0", null, "title")?.use {
        buildList {
            while (it.moveToNext()) add(
                Song(it.getString(1) ?: "?", it.getString(2) ?: "?",
                    ContentUris.withAppendedId(base, it.getLong(0)).toString())
            )
        }
    } ?: emptyList()
}

private fun Song.toItem() = MediaItem.Builder()
    .setMediaId(uri)
    .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(uri)).build())
    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build())
    .build()

class MainActivity : ComponentActivity() {
    private var player by mutableStateOf<MediaController?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isSystemInDarkTheme()
            val colors = if (Build.VERSION.SDK_INT >= 31) {
                if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            } else if (dark) darkColorScheme() else lightColorScheme()
            MaterialTheme(colors) { Surface(Modifier.fillMaxSize()) { Screen(player) } }
        }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({ if (!future.isCancelled) player = future.get() }, ContextCompat.getMainExecutor(this))
    }

    override fun onStop() {
        player?.release()
        player = null
        super.onStop()
    }
}

@Composable
private fun Screen(player: MediaController?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var local by remember { mutableStateOf(emptyList<Song>()) }
    var remote by remember { mutableStateOf(emptyList<Song>()) }
    var status by remember { mutableStateOf("") }
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scope.launch { local = withContext(Dispatchers.IO) { localSongs(context) } }
        else status = "Sem permissão para ler músicas"
    }
    LaunchedEffect(Unit) { ask.launch(permission) }

    var now by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                now = p.mediaMetadata.title?.toString().orEmpty()
                playing = p.isPlaying
            }
        }
        player?.let { listener.onEvents(it, Player.Events(androidx.media3.common.FlagSet.Builder().build())); it.addListener(listener) }
        onDispose { player?.removeListener(listener) }
    }

    val songs = if (tab == 0) local.filter { "${it.title} ${it.artist}".contains(query, true) } else remote

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TabRow(tab) {
            listOf("Biblioteca", "Audius").forEachIndexed { i, name ->
                Tab(tab == i, { tab = i; status = "" }, text = { Text(name) })
            }
        }
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Buscar") })
            if (tab == 1) TextButton(enabled = query.isNotBlank(), onClick = {
                scope.launch {
                    status = "Buscando…"
                    runCatching { withContext(Dispatchers.IO) { Audius.search(query) } }
                        .onSuccess { list ->
                            remote = list.map { Song(it.title, it.artist, it.url) }
                            status = if (list.isEmpty()) "Nada encontrado" else ""
                        }
                        .onFailure { status = "Erro: ${it.message}" }
                }
            }) { Text("Ir") }
        }
        if (status.isNotEmpty()) Text(status, Modifier.padding(horizontal = 16.dp))
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(songs) { i, song ->
                ListItem(
                    headlineContent = { Text(song.title) },
                    supportingContent = { Text(if (tab == 1) "${song.artist} · via Audius" else song.artist) },
                    modifier = Modifier.clickable {
                        player?.run { setMediaItems(songs.map { it.toItem() }, i, 0L); prepare(); play() }
                    },
                )
            }
        }
        if (player != null && now.isNotEmpty()) {
            HorizontalDivider()
            Text(now, Modifier.padding(16.dp, 8.dp), maxLines = 1)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton({ player.shuffleModeEnabled = !player.shuffleModeEnabled }) { Text("Aleatório") }
                TextButton({ player.seekToPrevious() }) { Text("Anterior") }
                TextButton({ if (playing) player.pause() else player.play() }) { Text(if (playing) "Pausar" else "Tocar") }
                TextButton({ player.seekToNext() }) { Text("Próxima") }
            }
        }
    }
}
