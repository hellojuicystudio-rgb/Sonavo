package app.sonavo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.sonavo.data.SonavoRepository
import app.sonavo.model.Album
import app.sonavo.model.AppSettings
import app.sonavo.model.Artist
import app.sonavo.model.PlaybackSnapshot
import app.sonavo.model.Playlist
import app.sonavo.model.ThemePreference
import app.sonavo.model.Track
import app.sonavo.player.SonavoPlayerController
import app.sonavo.updater.UpdateCheckStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SonavoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SonavoRepository(application.applicationContext)
    private val playerController = SonavoPlayerController(application.applicationContext)

    val localTracks: StateFlow<List<Track>> = repository.localTracks
    val audiusTrending: StateFlow<List<Track>> = repository.audiusTrending
    val audiusLoading: StateFlow<Boolean> = repository.audiusLoading
    val audiusError: StateFlow<String?> = repository.audiusError
    val likedIds: StateFlow<Set<String>> = repository.likedIds
    val playlists: StateFlow<List<Playlist>> = repository.playlists
    val settings: StateFlow<AppSettings> = repository.settings
    val trackCatalog: StateFlow<Map<String, Track>> = repository.trackCatalog
    val playbackSnapshot: StateFlow<PlaybackSnapshot> = playerController.snapshot

    val libraryTracks: StateFlow<List<Track>> = combine(
        localTracks,
        audiusTrending,
    ) { local, trending ->
        if (local.isNotEmpty()) local else trending
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<Album>> = combine(
        localTracks,
        audiusTrending,
    ) { local, trending ->
        val source = if (local.isNotEmpty()) local + trending else trending
        repository.buildAlbums(source)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<Artist>> = combine(
        localTracks,
        audiusTrending,
    ) { local, trending ->
        val source = if (local.isNotEmpty()) local + trending else trending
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

    private val _isSearchingRemote = MutableStateFlow(false)
    val isSearchingRemote: StateFlow<Boolean> = _isSearchingRemote.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _updateStatus = MutableStateFlow<UpdateCheckStatus>(UpdateCheckStatus.Idle)
    val updateStatus: StateFlow<UpdateCheckStatus> = _updateStatus.asStateFlow()

    init {
        refreshAudiusTrending()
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
        viewModelScope.launch { repository.refreshAudiusTrending() }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _remoteSearchResults.value = emptyList()
            _searchError.value = null
        }
    }

    fun searchAudius(query: String) {
        viewModelScope.launch {
            _isSearchingRemote.value = true
            _searchError.value = null
            repository.searchAudius(query)
                .onSuccess { list ->
                    _remoteSearchResults.value = list
                    if (list.isEmpty()) {
                        _searchError.value = "Nenhuma faixa encontrada no Audius para \"$query\"."
                    }
                }
                .onFailure { err ->
                    _searchError.value = "Erro ao buscar no Audius: ${err.message ?: "sem conexão"}"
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
            delay(650L)
            _updateStatus.value = UpdateCheckStatus.UpToDate(currentVersion)
        }
    }

    override fun onCleared() {
        playerController.disconnect()
        super.onCleared()
    }
}
