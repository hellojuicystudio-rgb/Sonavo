package app.sonavo.model

import kotlinx.serialization.Serializable

@Serializable
enum class AudioSource(val label: String) {
    LOCAL("Arquivo local"),
    AUDIUS("Audius"),
    JAMENDO("Jamendo"),
    INTERNET_ARCHIVE("Internet Archive"),
}

@Serializable
data class LicenseInfo(
    val name: String,
    val originUrl: String = "",
    val downloadAllowed: Boolean = false,
    val creditText: String = "",
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val albumId: String,
    val albumTitle: String,
    val durationMs: Long,
    val streamUri: String,
    val artworkUri: String? = null,
    val genre: String = "",
    val source: AudioSource = AudioSource.LOCAL,
    val license: LicenseInfo = LicenseInfo(name = "Uso pessoal (local)", downloadAllowed = false),
    val accentIndex: Int = 0,
    val remoteArtistId: String? = null,
)

@Serializable
data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int? = null,
    val artworkUri: String? = null,
    val source: AudioSource = AudioSource.LOCAL,
    val tracks: List<Track> = emptyList(),
    val accentIndex: Int = 0,
)

@Serializable
data class Artist(
    val id: String,
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val artworkUri: String? = null,
    val accentIndex: Int = 0,
    val remoteUserId: String? = null,
    val isVerified: Boolean = false,
    val followerCount: Int = 0,
    val coverPhotoUrl: String? = null,
)

@Serializable
enum class ExternalLinkCategory {
    SOCIAL,
    SHOWS,
    OFFICIAL,
}

@Serializable
data class ExternalArtistLink(
    val label: String,
    val url: String,
    val category: ExternalLinkCategory,
)

@Serializable
data class ArtistCreatorDetails(
    val artistName: String,
    val remoteUserId: String? = null,
    val handle: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val isVerified: Boolean = false,
    val followerCount: Int = 0,
    val coverPhotoUrl: String? = null,
    val externalLinks: List<ExternalArtistLink> = emptyList(),
    val discographyTracks: List<Track> = emptyList(),
    val isLoading: Boolean = false,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    val isLikedPlaylist: Boolean = false,
)

@Serializable
enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

@Serializable
enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class ColorPalettePreset(val label: String, val seedHex: Long) {
    SAGE("Sage", 0xFF386A20),
    LAVENDER("Lavender", 0xFF6750A4),
    TERRACOTTA("Terracotta", 0xFF9C4146),
    OCEAN("Ocean", 0xFF006493),
}

@Serializable
data class AppSettings(
    val userName: String = "Jheffy",
    val userAvatarUri: String? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val colorPalette: ColorPalettePreset = ColorPalettePreset.SAGE,
    val useDynamicColor: Boolean = false,
    val coverFlowSimpleMode: Boolean = false,
    val wifiOnlyUpdates: Boolean = true,
)

data class PlaybackSnapshot(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
)
