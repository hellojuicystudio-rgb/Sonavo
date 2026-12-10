package app.sonavo

import android.app.Application
import android.app.DownloadManager
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.sonavo.data.SonavoRepository
import app.sonavo.model.Album
import app.sonavo.model.AppSettings
import app.sonavo.model.Artist
import app.sonavo.model.ArtistCreatorDetails
import app.sonavo.model.PlaybackSnapshot
import app.sonavo.model.Playlist
import app.sonavo.model.ThemePreference
import app.sonavo.model.Track
import app.sonavo.player.SonavoPlayerController
import app.sonavo.network.MusicBrainz
import app.sonavo.updater.UpdateCheckStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class SonavoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SonavoRepository(application.applicationContext)
    private val playerController = SonavoPlayerController(application.applicationContext)

    val localTracks: StateFlow<List<Track>> = repository.localTracks
    val audiusTrending: StateFlow<List<Track>> = repository.audiusTrending
    val jamendoTracks: StateFlow<List<Track>> = repository.jamendoTracks
    val audiusLoading: StateFlow<Boolean> = repository.audiusLoading
    val audiusError: StateFlow<String?> = repository.audiusError
    val likedIds: StateFlow<Set<String>> = repository.likedIds
    val followedArtistIds: StateFlow<Set<String>> = repository.followedArtistIds
    val playlists: StateFlow<List<Playlist>> = repository.playlists
    val settings: StateFlow<AppSettings> = repository.settings
    val trackCatalog: StateFlow<Map<String, Track>> = repository.trackCatalog
    val artistCreatorDetails: StateFlow<Map<String, ArtistCreatorDetails>> = repository.artistCreatorDetails
    val playbackSnapshot: StateFlow<PlaybackSnapshot> = playerController.snapshot

    val libraryTracks: StateFlow<List<Track>> = combine(
        localTracks,
        audiusTrending,
        jamendoTracks,
    ) { local, trending, jamendo ->
        if (local.isNotEmpty()) local + trending + jamendo else trending + jamendo
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<Album>> = combine(
        localTracks,
        audiusTrending,
        jamendoTracks,
    ) { local, trending, jamendo ->
        val source = (if (local.isNotEmpty()) local else emptyList()) + trending + jamendo
        repository.buildAlbums(source)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<Artist>> = combine(
        localTracks,
        audiusTrending,
        jamendoTracks,
    ) { local, trending, jamendo ->
        val source = (if (local.isNotEmpty()) local else emptyList()) + trending + jamendo
        repository.buildArtists(source)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedTracks: StateFlow<List<Track>> = combine(
        likedIds,
        trackCatalog,
    ) { ids, catalog ->
        ids.mapNotNull { catalog[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _hasAudioPermission = MutableStateFlow(false)
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _remoteSearchResults = MutableStateFlow<List<Track>>(emptyList())
    val remoteSearchResults: StateFlow<List<Track>> = _remoteSearchResults.asStateFlow()
    private val _catalogSearchResults = MutableStateFlow<List<MusicBrainz.RecordingResult>>(emptyList())
    val catalogSearchResults: StateFlow<List<MusicBrainz.RecordingResult>> = _catalogSearchResults.asStateFlow()

    private val _isSearchingRemote = MutableStateFlow(false)
    val isSearchingRemote: StateFlow<Boolean> = _isSearchingRemote.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _updateStatus = MutableStateFlow<UpdateCheckStatus>(UpdateCheckStatus.Idle)
    val updateStatus: StateFlow<UpdateCheckStatus> = _updateStatus.asStateFlow()

    init {
        refreshAudiusTrending()
        viewModelScope.launch { repository.refreshJamendoTracks() }
    }

    fun connectPlayer() {
        playerController.connect()
    }

    fun disconnectPlayer() {
        playerController.disconnect()
    }

    fun onPermissionStatusChanged(granted: Boolean) {
        _hasAudioPermission.value = granted
        if (granted) {
            viewModelScope.launch { repository.refreshLocalLibrary() }
        }
    }

    fun refreshAudiusTrending() {
        viewModelScope.launch {
            repository.refreshAudiusTrending()
            repository.refreshJamendoTracks()
        }
    }

    fun loadArtistDetails(artist: Artist) {
        viewModelScope.launch { repository.loadArtistCreatorDetails(artist) }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _remoteSearchResults.value = emptyList()
            _catalogSearchResults.value = emptyList()
            _searchError.value = null
        }
    }

    fun searchAudius(query: String) {
        viewModelScope.launch {
            _isSearchingRemote.value = true
            _searchError.value = null
            _catalogSearchResults.value = emptyList()
            val freeSearch = repository.searchAudius(query)
            val catalogSearch = runCatching {
                withContext(Dispatchers.IO) { MusicBrainz.searchRecordings(query) }
            }
            freeSearch.onSuccess { list -> _remoteSearchResults.value = list }
                .onFailure { err -> _searchError.value = "Erro nos catálogos gratuitos: ${err.message ?: "sem conexão"}" }
            catalogSearch.onSuccess { _catalogSearchResults.value = it }
                .onFailure { /* A busca de metadados é complementar; mantém os resultados de áudio. */ }
            if (_remoteSearchResults.value.isEmpty() && _catalogSearchResults.value.isEmpty() && _searchError.value == null) {
                _searchError.value = "Nenhuma correspondência encontrada nos catálogos consultados para \"$query\"."
            }
            _isSearchingRemote.value = false
        }
    }

    fun playTrack(tracks: List<Track>, index: Int) {
        playerController.playQueue(tracks, index)
    }

    fun playAlbum(album: Album, shuffle: Boolean = false) {
        val list = if (shuffle) album.tracks.shuffled() else album.tracks
        if (list.isNotEmpty()) {
            playerController.playQueue(list, 0)
        }
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun skipNext() = playerController.skipToNext()
    fun skipPrevious() = playerController.skipToPrevious()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeat() = playerController.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = playerController.jumpToQueueIndex(index)
    fun moveQueueItem(from: Int, to: Int) = playerController.moveQueueItem(from, to)
    fun removeQueueItem(index: Int) = playerController.removeQueueItem(index)

    fun toggleLike(track: Track) = repository.toggleLike(track)
    fun toggleFollowArtist(artistId: String) = repository.toggleFollowArtist(artistId)
    fun createPlaylist(name: String, desc: String) = repository.createPlaylist(name, desc)
    fun deletePlaylist(id: String) = repository.deletePlaylist(id)
    fun addTrackToPlaylist(playlistId: String, track: Track) = repository.addTrackToPlaylist(playlistId, track)
    fun removeTrackFromPlaylist(playlistId: String, trackId: String) = repository.removeTrackFromPlaylist(playlistId, trackId)
    fun moveTrackInPlaylist(playlistId: String, from: Int, to: Int) = repository.moveTrackInPlaylist(playlistId, from, to)
    fun createAndAddPlaylist(name: String, track: Track) {
        repository.createPlaylist(name)
        val created = repository.playlists.value.lastOrNull()
        if (created != null) {
            repository.addTrackToPlaylist(created.id, track)
        }
    }

    fun setUserName(name: String) = repository.setUserName(name)
    fun setUserAvatarUri(uri: android.net.Uri) = repository.setUserAvatarFromUri(uri)
    fun setThemePreference(pref: ThemePreference) = repository.setThemePreference(pref)
    fun setColorPalette(palette: app.sonavo.model.ColorPalettePreset) = repository.setColorPalette(palette)
    fun toggleDarkLight(currentlyDark: Boolean) {
        repository.setThemePreference(if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK)
    }
    fun setUseDynamicColor(enabled: Boolean) = repository.setUseDynamicColor(enabled)
    fun setCoverFlowSimpleMode(enabled: Boolean) = repository.setCoverFlowSimpleMode(enabled)
    fun setWifiOnlyUpdates(enabled: Boolean) = repository.setWifiOnlyUpdates(enabled)

    fun checkUpdates(currentVersion: String) {
        viewModelScope.launch {
            _updateStatus.value = UpdateCheckStatus.Checking
            try {
                val release = withContext(Dispatchers.IO) {
                    val connection = URL(
                        "https://api.github.com/repos/hellojuicystudio-rgb/Sonavo/releases/tags/latest",
                    ).openConnection() as HttpURLConnection
                    try {
                        connection.connectTimeout = 15_000
                        connection.readTimeout = 20_000
                        connection.setRequestProperty("Accept", "application/vnd.github+json")
                        connection.setRequestProperty("User-Agent", "Sonavo-Android")
                        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                        val assets = json.optJSONArray("assets") ?: error("A versão não contém arquivos.")
                        val apk = (0 until assets.length())
                            .map { assets.getJSONObject(it) }
                            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                            ?: error("O APK ainda não foi publicado nesta versão.")
                        val version = json.optString("name")
                            .removePrefix("Sonavo ")
                            .substringBefore(" (")
                            .ifBlank { json.optString("tag_name").removePrefix("v") }
                        ReleaseInfo(
                            versionName = version,
                            notes = json.optString("body", "Atualização disponível."),
                            sizeBytes = apk.optLong("size"),
                            downloadUrl = apk.getString("browser_download_url"),
                        )
                    } finally {
                        connection.disconnect()
                    }
                }
                if (isRemoteVersionNewer(release.versionName, currentVersion)) {
                    _updateStatus.value = UpdateCheckStatus.Available(
                        versionName = release.versionName,
                        notes = release.notes,
                        sizeBytes = release.sizeBytes,
                        downloadUrl = release.downloadUrl,
                    )
                } else {
                    _updateStatus.value = UpdateCheckStatus.UpToDate(currentVersion)
                }
            } catch (error: Exception) {
                _updateStatus.value = UpdateCheckStatus.Error(
                    "Não foi possível consultar o GitHub: ${error.message ?: "verifique sua conexão"}.",
                )
            }
        }
    }

    fun downloadUpdate() {
        val update = _updateStatus.value as? UpdateCheckStatus.Available ?: return
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val downloadManager = app.getSystemService(DownloadManager::class.java)
                val wifiOnly = repository.settings.value.wifiOnlyUpdates
                val request = DownloadManager.Request(Uri.parse(update.downloadUrl))
                    .setTitle("Sonavo ${update.versionName}")
                    .setDescription("Baixando atualização oficial do GitHub")
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setAllowedOverMetered(!wifiOnly)
                    .setAllowedOverRoaming(!wifiOnly)
                    .setDestinationInExternalFilesDir(
                        app,
                        Environment.DIRECTORY_DOWNLOADS,
                        "Sonavo-${update.versionName}.apk",
                    )
                downloadManager.enqueue(request)
                _updateStatus.value = UpdateCheckStatus.Downloading(update.versionName)
            } catch (error: Exception) {
                _updateStatus.value = UpdateCheckStatus.Error(
                    "Não foi possível iniciar o download: ${error.message ?: "tente novamente"}.",
                )
            }
        }
    }

    private fun isRemoteVersionNewer(remote: String, current: String): Boolean {
        val remoteParts = Regex("\\d+").findAll(remote).mapNotNull { it.value.toLongOrNull() }.toList()
        val currentParts = Regex("\\d+").findAll(current).mapNotNull { it.value.toLongOrNull() }.toList()
        if (remoteParts.isEmpty()) return remote != current
        for (index in 0 until maxOf(remoteParts.size, currentParts.size)) {
            val remotePart = remoteParts.getOrElse(index) { 0L }
            val currentPart = currentParts.getOrElse(index) { 0L }
            if (remotePart != currentPart) return remotePart > currentPart
        }
        return false
    }

    private data class ReleaseInfo(
        val versionName: String,
        val notes: String,
        val sizeBytes: Long,
        val downloadUrl: String,
    )

    override fun onCleared() {
        playerController.disconnect()
        super.onCleared()
    }
}
