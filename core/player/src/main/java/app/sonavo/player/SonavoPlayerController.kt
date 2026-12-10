package app.sonavo.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.sonavo.model.PlaybackSnapshot
import app.sonavo.model.RepeatMode
import app.sonavo.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SonavoPlayerController(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null

    private var activeQueue: List<Track> = emptyList()

    // Fila pedida antes de o MediaController conectar; aplicada assim que a conexão termina.
    private var pendingQueue: Pair<List<Track>, Int>? = null

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            if (!future.isCancelled) {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(playerListener)
                    pendingQueue?.let { (tracks, index) ->
                        pendingQueue = null
                        mc.setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
                        mc.prepare()
                        mc.play()
                    }
                    syncFromPlayer(mc)
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        pendingQueue = null
        tickerJob?.cancel()
        tickerJob = null
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(tracks.indices)
        activeQueue = tracks
        val mc = controller
        if (mc != null) {
            mc.setMediaItems(tracks.map { it.toMediaItem() }, safeIndex, 0L)
            mc.prepare()
            mc.play()
            syncFromPlayer(mc)
        } else {
            // Atualiza estado imediato enquanto MediaController conecta e guarda a fila para tocar depois
            pendingQueue = tracks to safeIndex
            _snapshot.update {
                it.copy(
                    currentTrack = tracks[safeIndex],
                    queue = tracks,
                    currentIndex = safeIndex,
                    isPlaying = true,
                    positionMs = 0L,
                    durationMs = tracks[safeIndex].durationMs,
                )
            }
            connect()
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun skipToNext() {
        controller?.seekToNext()
    }

    fun skipToPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else {
            mc.seekToPrevious()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _snapshot.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun jumpToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    fun removeQueueItem(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount && mc.mediaItemCount > 1) {
            if (index in activeQueue.indices) {
                activeQueue = activeQueue.toMutableList().apply { removeAt(index) }
            }
            mc.removeMediaItem(index)
            syncFromPlayer(mc)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex in 0 until mc.mediaItemCount && toIndex in 0 until mc.mediaItemCount) {
            if (fromIndex in activeQueue.indices && toIndex in activeQueue.indices) {
                activeQueue = activeQueue.toMutableList().apply {
                    val item = removeAt(fromIndex)
                    add(toIndex, item)
                }
            }
            mc.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer(mc)
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncFromPlayer(mc)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromPlayer(mc)
    }

    private fun syncFromPlayer(player: Player) {
        val index = player.currentMediaItemIndex
        val current = activeQueue.getOrNull(index) ?: player.currentMediaItem?.let { item ->
            Track(
                id = item.mediaId,
                title = item.mediaMetadata.title?.toString() ?: "Faixa",
                artist = item.mediaMetadata.artist?.toString() ?: "Artista",
                albumId = "queue_album",
                albumTitle = item.mediaMetadata.albumTitle?.toString() ?: "",
                durationMs = player.duration.coerceAtLeast(0L),
                streamUri = item.mediaId,
                artworkUri = item.mediaMetadata.artworkUri?.toString(),
            )
        }
        val duration = player.duration.takeIf { it > 0L } ?: current?.durationMs ?: 0L
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        _snapshot.value = PlaybackSnapshot(
            currentTrack = current,
            queue = activeQueue,
            currentIndex = index,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeat,
        )
        updateTicker(player.isPlaying)
    }

    private fun updateTicker(playing: Boolean) {
        if (playing && tickerJob == null) {
            tickerJob = scope.launch {
                while (isActive) {
                    val mc = controller
                    if (mc != null && mc.isPlaying) {
                        val pos = mc.currentPosition.coerceAtLeast(0L)
                        val dur = mc.duration.takeIf { it > 0L } ?: _snapshot.value.durationMs
                        _snapshot.update { it.copy(positionMs = pos, durationMs = dur) }
                    }
                    delay(250L)
                }
            }
        } else if (!playing) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private fun Track.toMediaItem(): MediaItem {
        val metaBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(albumTitle)
        artworkUri?.let { runCatching { Uri.parse(it) }.getOrNull() }?.let {
            metaBuilder.setArtworkUri(it)
        }
        return MediaItem.Builder()
            .setMediaId(id)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(streamUri)).build())
            .setMediaMetadata(metaBuilder.build())
            .build()
    }
}
