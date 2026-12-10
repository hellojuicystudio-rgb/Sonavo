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
import app.sonavo.model.ArtistCreatorDetails
import app.sonavo.model.AudioSource
import app.sonavo.model.ExternalArtistLink
import app.sonavo.model.ExternalLinkCategory
import app.sonavo.model.LicenseInfo
import app.sonavo.model.Playlist
import app.sonavo.model.ThemePreference
import app.sonavo.model.Track
import app.sonavo.network.Audius
import app.sonavo.network.Jamendo
import app.sonavo.network.JamendoTrack
import app.sonavo.network.MusicBrainz
import app.sonavo.network.MusicBrainzLink
import app.sonavo.network.RemoteTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

class SonavoRepository(private val context: Context) {
    private val store = SonavoLocalStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localTracks: StateFlow<List<Track>> = _localTracks.asStateFlow()

    private val _audiusTrending = MutableStateFlow<List<Track>>(emptyList())
    val audiusTrending: StateFlow<List<Track>> = _audiusTrending.asStateFlow()

    private val _jamendoTracks = MutableStateFlow<List<Track>>(emptyList())
    val jamendoTracks: StateFlow<List<Track>> = _jamendoTracks.asStateFlow()

    private val _audiusLoading = MutableStateFlow(false)
    val audiusLoading: StateFlow<Boolean> = _audiusLoading.asStateFlow()

    private val _audiusError = MutableStateFlow<String?>(null)
    val audiusError: StateFlow<String?> = _audiusError.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _followedArtistIds = MutableStateFlow<Set<String>>(emptySet())
    val followedArtistIds: StateFlow<Set<String>> = _followedArtistIds.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _trackCatalog = MutableStateFlow<Map<String, Track>>(emptyMap())
    val trackCatalog: StateFlow<Map<String, Track>> = _trackCatalog.asStateFlow()

    private val _artistCreatorDetails = MutableStateFlow<Map<String, ArtistCreatorDetails>>(emptyMap())
    val artistCreatorDetails: StateFlow<Map<String, ArtistCreatorDetails>> = _artistCreatorDetails.asStateFlow()

    init {
        scope.launch {
            val saved = store.load()
            _likedIds.value = saved.likedTrackIds.toSet()
            _followedArtistIds.value = saved.followedArtistIds.toSet()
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
            cacheCreatorSnapshots(list)
            val mapped = list.map { it.toDomain() }
            _audiusTrending.value = mapped
            indexTracks(mapped)
        }.onFailure { err ->
            if (err is kotlin.coroutines.cancellation.CancellationException) {
                _audiusLoading.value = false
                throw err
            }
            _audiusError.value = err.message ?: "Sem conexão com o Audius"
        }
        _audiusLoading.value = false
    }

    suspend fun refreshJamendoTracks() {
        if (app.sonavo.network.BuildConfig.JAMENDO_CLIENT_ID.isBlank()) return
        runCatching {
            withContext(Dispatchers.IO) { Jamendo.featured(limit = 24) }
        }.onSuccess { raw ->
            val mapped = raw.map { it.toDomain() }
            _jamendoTracks.value = mapped
            indexTracks(mapped)
        }
    }

    suspend fun searchJamendo(query: String): Result<List<Track>> {
        if (query.isBlank() || app.sonavo.network.BuildConfig.JAMENDO_CLIENT_ID.isBlank()) {
            return Result.success(emptyList())
        }
        return runCatching {
            val raw = withContext(Dispatchers.IO) { Jamendo.search(query, limit = 30) }
            val mapped = raw.map { it.toDomain() }
            indexTracks(mapped)
            mapped
        }
    }

    suspend fun searchAudius(query: String): Result<List<Track>> {
        if (query.isBlank()) return Result.success(emptyList())
        return runCatching {
            val raw = withContext(Dispatchers.IO) { Audius.search(query) }
            cacheCreatorSnapshots(raw)
            val audiusMapped = raw.map { it.toDomain() }
            val jamendoMapped = searchJamendo(query).getOrDefault(emptyList())
            // A busca dos catálogos pode retornar correspondências em tags/álbuns.
            // Só exibimos faixas cujo título OU artista contenha todos os termos digitados.
            val terms = normalizeSearchText(query).split(Regex("\\s+")).filter { it.isNotBlank() }
            val mapped = (audiusMapped + jamendoMapped)
                .distinctBy { it.id }
                .filter { track ->
                    val metadata = normalizeSearchText("${track.title} ${track.artist}")
                    terms.isNotEmpty() && terms.all { term -> metadata.contains(term) }
                }
            indexTracks(mapped)
            mapped
        }
    }

    private fun normalizeSearchText(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    suspend fun loadArtistCreatorDetails(artist: Artist) {
        val existing = _artistCreatorDetails.value[artist.name]
        if (existing != null && !existing.isLoading && existing.externalLinks.any { it.category == ExternalLinkCategory.SHOWS }) {
            // Já carregado anteriormente com redes e fontes de shows
            if (artist.remoteUserId == null || existing.discographyTracks.isNotEmpty()) return
        }

        _artistCreatorDetails.update { current ->
            val seed = existing ?: ArtistCreatorDetails(
                artistName = artist.name,
                remoteUserId = artist.remoteUserId,
                isVerified = artist.isVerified,
                followerCount = artist.followerCount,
                coverPhotoUrl = artist.coverPhotoUrl,
            )
            current + (artist.name to seed.copy(isLoading = true))
        }

        coroutineScope {
            val profileDeferred = async(Dispatchers.IO) {
                artist.remoteUserId?.let { Audius.fetchUserProfile(it) }
            }
            val tracksDeferred = async(Dispatchers.IO) {
                artist.remoteUserId?.let { Audius.fetchUserTracks(it, limit = 25) }.orEmpty()
            }
            val mbDeferred = async(Dispatchers.IO) {
                MusicBrainz.lookupArtist(artist.name)
            }

            val audiusProfile = profileDeferred.await()
            val audiusRemoteTracks = tracksDeferred.await()
            val mbInfo = mbDeferred.await()

            val discography = audiusRemoteTracks.map { it.toDomain() }
            indexTracks(discography)

            val prev = _artistCreatorDetails.value[artist.name]
            val links = buildList {
                // Links do perfil Audius (se aplicável)
                val handle = audiusProfile?.handle?.takeIf { it.isNotBlank() } ?: prev?.handle
                if (!handle.isNullOrBlank()) {
                    add(
                        ExternalArtistLink(
                            label = "Perfil Audius (@$handle)",
                            url = "https://audius.co/$handle",
                            category = ExternalLinkCategory.OFFICIAL,
                        ),
                    )
                }
                audiusProfile?.website?.takeIf { it.startsWith("http") }?.let {
                    add(ExternalArtistLink("Site oficial", it, ExternalLinkCategory.OFFICIAL))
                }
                audiusProfile?.instagramHandle?.takeIf { it.isNotBlank() }?.let {
                    add(
                        ExternalArtistLink(
                            label = "Instagram (@$it)",
                            url = "https://instagram.com/${it.removePrefix("@")}",
                            category = ExternalLinkCategory.SOCIAL,
                        ),
                    )
                }
                audiusProfile?.twitterHandle?.takeIf { it.isNotBlank() }?.let {
                    add(
                        ExternalArtistLink(
                            label = "X / Twitter (@$it)",
                            url = "https://x.com/${it.removePrefix("@")}",
                            category = ExternalLinkCategory.SOCIAL,
                        ),
                    )
                }
                audiusProfile?.tiktokHandle?.takeIf { it.isNotBlank() }?.let {
                    add(
                        ExternalArtistLink(
                            label = "TikTok (@$it)",
                            url = "https://tiktok.com/@${it.removePrefix("@")}",
                            category = ExternalLinkCategory.SOCIAL,
                        ),
                    )
                }

                // Links já cacheados dos metadados da faixa Audius
                prev?.externalLinks?.forEach { add(it) }

                // Links oficiais verificados no MusicBrainz
                mbInfo?.links?.forEach { link ->
                    val cat = when (link.kind) {
                        MusicBrainzLink.LinkKind.SOCIAL -> ExternalLinkCategory.SOCIAL
                        MusicBrainzLink.LinkKind.SHOWS -> ExternalLinkCategory.SHOWS
                        MusicBrainzLink.LinkKind.OFFICIAL -> ExternalLinkCategory.OFFICIAL
                    }
                    add(ExternalArtistLink(link.label, link.url, cat))
                }

                // Fontes oficiais de agenda e shows ao vivo (consulta direta pelo nome do artista)
                val encodedArtist = URLEncoder.encode(artist.name, "UTF-8")
                if (none { "bandsintown" in it.url.lowercase() }) {
                    add(
                        ExternalArtistLink(
                            label = "Bandsintown · Agenda e shows",
                            url = "https://www.bandsintown.com/search?query=$encodedArtist",
                            category = ExternalLinkCategory.SHOWS,
                        ),
                    )
                }
                if (none { "songkick" in it.url.lowercase() }) {
                    add(
                        ExternalArtistLink(
                            label = "Songkick · Datas e turnês",
                            url = "https://www.songkick.com/search?query=$encodedArtist&type=artists",
                            category = ExternalLinkCategory.SHOWS,
                        ),
                    )
                }
                if (none { "setlist.fm" in it.url.lowercase() }) {
                    add(
                        ExternalArtistLink(
                            label = "Setlist.fm · Histórico de shows",
                            url = "https://www.setlist.fm/search?query=$encodedArtist",
                            category = ExternalLinkCategory.SHOWS,
                        ),
                    )
                }
            }.distinctBy { it.url.trimEnd('/').lowercase() }

            val mergedBio = audiusProfile?.bio?.takeIf { it.isNotBlank() }
                ?: prev?.bio?.takeIf { it.isNotBlank() }
                ?: mbInfo?.disambiguation?.takeIf { it.isNotBlank() }

            val mergedLocation = audiusProfile?.location?.takeIf { it.isNotBlank() }
                ?: prev?.location?.takeIf { it.isNotBlank() }
                ?: mbInfo?.country?.takeIf { it.isNotBlank() }

            val updated = ArtistCreatorDetails(
                artistName = artist.name,
                remoteUserId = artist.remoteUserId ?: prev?.remoteUserId,
                handle = audiusProfile?.handle?.takeIf { it.isNotBlank() } ?: prev?.handle,
                bio = mergedBio,
                location = mergedLocation,
                isVerified = (audiusProfile?.isVerified ?: false) || (prev?.isVerified ?: false) || artist.isVerified,
                followerCount = maxOf(audiusProfile?.followerCount ?: 0, prev?.followerCount ?: 0, artist.followerCount),
                coverPhotoUrl = audiusProfile?.coverPhotoUrl ?: prev?.coverPhotoUrl ?: artist.coverPhotoUrl,
                externalLinks = links,
                discographyTracks = discography,
                isLoading = false,
            )

            _artistCreatorDetails.update { it + (artist.name to updated) }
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
        val detailsMap = _artistCreatorDetails.value
        return tracks
            .groupBy { it.artist }
            .values
            .map { group ->
                val first = group.first()
                val cached = detailsMap[first.artist]
                val remoteId = group.firstNotNullOfOrNull { it.remoteArtistId } ?: cached?.remoteUserId
                Artist(
                    id = "artist_${abs(first.artist.hashCode())}",
                    name = first.artist,
                    albumCount = group.map { it.albumId }.distinct().size,
                    trackCount = group.size,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri },
                    accentIndex = first.accentIndex,
                    remoteUserId = remoteId,
                    isVerified = cached?.isVerified ?: (remoteId != null),
                    followerCount = cached?.followerCount ?: 0,
                    coverPhotoUrl = cached?.coverPhotoUrl,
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

    fun toggleFollowArtist(artistId: String) {
        _followedArtistIds.update { current ->
            if (artistId in current) current - artistId else current + artistId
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
            followedArtistIds = _followedArtistIds.value.toList(),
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

    private fun cacheCreatorSnapshots(tracks: List<RemoteTrack>) {
        if (tracks.isEmpty()) return
        _artistCreatorDetails.update { current ->
            val mutable = current.toMutableMap()
            tracks.forEach { raw ->
                if (raw.artist.isBlank()) return@forEach
                val prev = mutable[raw.artist]
                val links = buildList {
                    if (raw.artistHandle.isNotBlank()) {
                        add(
                            ExternalArtistLink(
                                label = "Perfil Audius (@${raw.artistHandle})",
                                url = "https://audius.co/${raw.artistHandle}",
                                category = ExternalLinkCategory.OFFICIAL,
                            ),
                        )
                    }
                    if (raw.artistWebsite.startsWith("http")) {
                        add(ExternalArtistLink("Site oficial", raw.artistWebsite, ExternalLinkCategory.OFFICIAL))
                    }
                    if (raw.artistInstagram.isNotBlank()) {
                        add(
                            ExternalArtistLink(
                                label = "Instagram (@${raw.artistInstagram})",
                                url = "https://instagram.com/${raw.artistInstagram.removePrefix("@")}",
                                category = ExternalLinkCategory.SOCIAL,
                            ),
                        )
                    }
                    if (raw.artistTwitter.isNotBlank()) {
                        add(
                            ExternalArtistLink(
                                label = "X / Twitter (@${raw.artistTwitter})",
                                url = "https://x.com/${raw.artistTwitter.removePrefix("@")}",
                                category = ExternalLinkCategory.SOCIAL,
                            ),
                        )
                    }
                    if (raw.artistTiktok.isNotBlank()) {
                        add(
                            ExternalArtistLink(
                                label = "TikTok (@${raw.artistTiktok})",
                                url = "https://tiktok.com/@${raw.artistTiktok.removePrefix("@")}",
                                category = ExternalLinkCategory.SOCIAL,
                            ),
                        )
                    }
                    prev?.externalLinks?.forEach { add(it) }
                }.distinctBy { it.url.trimEnd('/').lowercase() }

                mutable[raw.artist] = ArtistCreatorDetails(
                    artistName = raw.artist,
                    remoteUserId = raw.artistId.takeIf { it.isNotBlank() } ?: prev?.remoteUserId,
                    handle = raw.artistHandle.takeIf { it.isNotBlank() } ?: prev?.handle,
                    bio = raw.artistBio.takeIf { it.isNotBlank() } ?: prev?.bio,
                    location = raw.artistLocation.takeIf { it.isNotBlank() } ?: prev?.location,
                    isVerified = raw.artistVerified || (prev?.isVerified ?: false),
                    followerCount = maxOf(raw.artistFollowerCount, prev?.followerCount ?: 0),
                    coverPhotoUrl = raw.artistCoverPhotoUrl ?: prev?.coverPhotoUrl,
                    externalLinks = links,
                    discographyTracks = prev?.discographyTracks ?: emptyList(),
                    isLoading = prev?.isLoading ?: false,
                )
            }
            mutable
        }
    }

    private fun JamendoTrack.toDomain(): Track {
        val albumKey = albumId.ifBlank { "jamendo_album_$id" }
        return Track(
            id = "jamendo_$id",
            title = title,
            artist = artist,
            albumId = albumKey,
            albumTitle = albumTitle.ifBlank { artist },
            durationMs = durationSeconds * 1000L,
            streamUri = streamUrl,
            artworkUri = artworkUrl,
            genre = genre,
            source = AudioSource.JAMENDO,
            license = LicenseInfo(
                name = licenseUrl.substringAfterLast('/').ifBlank { "Licença não informada" },
                originUrl = licenseUrl,
                downloadAllowed = downloadAllowed,
                creditText = "$artist via Jamendo",
            ),
            accentIndex = abs((title + artist).hashCode()) % 3,
        )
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
                name = license.ifBlank { "Não informada pelo Audius" },
                originUrl = permalink,
                downloadAllowed = false,
                creditText = "$artist via Audius",
            ),
            accentIndex = abs((title + artist).hashCode()) % 3,
            remoteArtistId = artistId.takeIf { it.isNotBlank() },
        )
    }
}
