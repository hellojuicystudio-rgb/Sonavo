package app.sonavo.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import app.sonavo.database.LocalLibraryState
import app.sonavo.database.SonavoLocalStore
import app.sonavo.model.Album
import app.sonavo.model.AppSettings
import app.sonavo.model.Artist
import app.sonavo.model.AudioSource
import app.sonavo.model.LicenseInfo
import app.sonavo.model.Playlist
import app.sonavo.model.ThemePreference
import app.sonavo.model.Track
import app.sonavo.network.Audius
import app.sonavo.network.RemoteTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

class SonavoRepository(private val context: Context) {
    private val store = SonavoLocalStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localTracks: StateFlow<List<Track>> = _localTracks.asStateFlow()

    private val _audiusTrending = MutableStateFlow<List<Track>>(emptyList())
    val audiusTrending: StateFlow<List<Track>> = _audiusTrending.asStateFlow()

    private val _audiusLoading = MutableStateFlow(false)
    val audiusLoading: StateFlow<Boolean> = _audiusLoading.asStateFlow()

    private val _audiusError = MutableStateFlow<String?>(null)
    val audiusError: StateFlow<String?> = _audiusError.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _trackCatalog = MutableStateFlow<Map<String, Track>>(emptyMap())
    val trackCatalog: StateFlow<Map<String, Track>> = _trackCatalog.asStateFlow()

    init {
        scope.launch {
            val saved = store.load()
            _likedIds.value = saved.likedTrackIds.toSet()
            _playlists.value = saved.playlists
            _settings.value = saved.settings
        }
    }

    suspend fun refreshLocalLibrary() {
        val tracks = withContext(Dispatchers.IO) { queryLocalTracks() }
        _localTracks.value = tracks
        indexTracks(tracks)
    }

    suspend fun refreshAudiusTrending() {
        _audiusLoading.value = true
        _audiusError.value = null
        runCatching {
            withContext(Dispatchers.IO) { Audius.trending(limit = 20) }
        }.onSuccess { list ->
            val mapped = list.map { it.toDomain() }
            _audiusTrending.value = mapped
            indexTracks(mapped)
        }.onFailure { err ->
            _audiusError.value = err.message ?: "Sem conexão com o Audius"
        }
        _audiusLoading.value = false
    }

    suspend fun searchAudius(query: String): Result<List<Track>> {
        if (query.isBlank()) return Result.success(emptyList())
        return runCatching {
            val raw = withContext(Dispatchers.IO) { Audius.search(query) }
            val mapped = raw.map { it.toDomain() }
            indexTracks(mapped)
            mapped
        }
    }

    fun buildAlbums(tracks: List<Track>): List<Album> {
        return tracks
            .groupBy { it.albumId }
            .values
            .map { group ->
                val first = group.first()
                Album(
                    id = first.albumId,
                    title = first.albumTitle,
                    artist = first.artist,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri },
                    source = first.source,
                    tracks = group,
                    accentIndex = first.accentIndex,
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    fun buildArtists(tracks: List<Track>): List<Artist> {
        return tracks
            .groupBy { it.artist }
            .values
            .map { group ->
                val first = group.first()
                Artist(
                    id = "artist_${abs(first.artist.hashCode())}",
                    name = first.artist,
                    albumCount = group.map { it.albumId }.distinct().size,
                    trackCount = group.size,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri },
                    accentIndex = first.accentIndex,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun toggleLike(track: Track) {
        indexTracks(listOf(track))
        _likedIds.update { current ->
            if (track.id in current) current - track.id else current + track.id
        }
        persist()
    }

    fun createPlaylist(name: String, description: String = "") {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val newPlaylist = Playlist(
            id = UUID.randomUUID().toString(),
            name = clean,
            description = description.trim(),
            trackIds = emptyList(),
        )
        _playlists.update { it + newPlaylist }
        persist()
    }

    fun deletePlaylist(playlistId: String) {
        _playlists.update { list -> list.filterNot { it.id == playlistId } }
        persist()
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        indexTracks(listOf(track))
        _playlists.update { list ->
            list.map { pl ->
                if (pl.id == playlistId && track.id !in pl.trackIds) {
                    pl.copy(trackIds = pl.trackIds + track.id)
                } else {
                    pl
                }
            }
        }
        persist()
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        _playlists.update { list ->
            list.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(trackIds = pl.trackIds.filterNot { it == trackId })
                } else {
                    pl
                }
            }
        }
        persist()
    }

    fun moveTrackInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) {
        _playlists.update { list ->
            list.map { pl ->
                if (pl.id == playlistId &&
                    fromIndex in pl.trackIds.indices &&
                    toIndex in pl.trackIds.indices
                ) {
                    val mutable = pl.trackIds.toMutableList()
                    val item = mutable.removeAt(fromIndex)
                    mutable.add(toIndex, item)
                    pl.copy(trackIds = mutable)
                } else {
                    pl
                }
            }
        }
        persist()
    }

    fun setUserName(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        _settings.update { it.copy(userName = clean) }
        persist()
    }

    fun setUserAvatarFromUri(uri: Uri) {
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val outFile = java.io.File(context.filesDir, "user_avatar_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    Uri.fromFile(outFile).toString()
                }.getOrNull()
            }
            if (savedPath != null) {
                _settings.update { it.copy(userAvatarUri = savedPath) }
                persist()
            }
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        _settings.update { it.copy(themePreference = pref) }
        persist()
    }

    fun setColorPalette(palette: app.sonavo.model.ColorPalettePreset) {
        _settings.update { it.copy(colorPalette = palette, useDynamicColor = false) }
        persist()
    }

    fun setUseDynamicColor(enabled: Boolean) {
        _settings.update { it.copy(useDynamicColor = enabled) }
        persist()
    }

    fun setCoverFlowSimpleMode(enabled: Boolean) {
        _settings.update { it.copy(coverFlowSimpleMode = enabled) }
        persist()
    }

    fun setWifiOnlyUpdates(enabled: Boolean) {
        _settings.update { it.copy(wifiOnlyUpdates = enabled) }
        persist()
    }

    private fun indexTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        _trackCatalog.update { current ->
            val mutable = current.toMutableMap()
            tracks.forEach { mutable[it.id] = it }
            mutable
        }
    }

    private fun persist() {
        val snapshot = LocalLibraryState(
            likedTrackIds = _likedIds.value.toList(),
            playlists = _playlists.value,
            settings = _settings.value,
        )
        scope.launch { store.save(snapshot) }
    }

    private fun queryLocalTracks(): List<Track> {
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val artBase = Uri.parse("content://media/external/audio/albumart")
        val cols = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
        )
        return runCatching {
            context.contentResolver.query(
                base,
                cols,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val title = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: "Faixa sem título"
                        val artist = cursor.getString(2)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                            ?: "Artista desconhecido"
                        val albumTitle = cursor.getString(3)?.takeIf { it.isNotBlank() } ?: "Singles locais"
                        val albumIdNum = cursor.getLong(4)
                        val duration = cursor.getLong(5)
                        val streamUri = ContentUris.withAppendedId(base, id).toString()
                        val artUri = ContentUris.withAppendedId(artBase, albumIdNum).toString()
                        add(
                            Track(
                                id = "local_$id",
                                title = title,
                                artist = artist,
                                albumId = "local_album_$albumIdNum",
                                albumTitle = albumTitle,
                                durationMs = duration,
                                streamUri = streamUri,
                                artworkUri = artUri,
                                source = AudioSource.LOCAL,
                                license = LicenseInfo(
                                    name = "Arquivo pessoal no dispositivo",
                                    downloadAllowed = false,
                                    creditText = artist,
                                ),
                                accentIndex = abs(albumTitle.hashCode()) % 3,
                            )
                        )
                    }
                }
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun RemoteTrack.toDomain(): Track {
        val trackId = if (id.isNotBlank()) "audius_$id" else "audius_${abs(url.hashCode())}"
        val albumKey = "audius_album_${abs((artist + genre).hashCode())}"
        val albumName = if (genre.isNotBlank()) "$artist · $genre" else artist
        return Track(
            id = trackId,
            title = title,
            artist = artist,
            albumId = albumKey,
            albumTitle = albumName,
            durationMs = durationMs,
            streamUri = url,
            artworkUri = artworkUrl,
            genre = genre,
            source = AudioSource.AUDIUS,
            license = LicenseInfo(
                name = "Streaming via Audius · Direitos do artista",
                originUrl = permalink,
                downloadAllowed = false,
                creditText = "$artist via Audius",
            ),
            accentIndex = abs((title + artist).hashCode()) % 3,
        )
    }
}
