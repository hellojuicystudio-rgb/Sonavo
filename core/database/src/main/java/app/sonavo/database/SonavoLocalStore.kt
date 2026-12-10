package app.sonavo.database

import android.content.Context
import app.sonavo.model.AppSettings
import app.sonavo.model.Playlist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class LocalLibraryState(
    val likedTrackIds: List<String> = emptyList(),
    val followedArtistIds: List<String> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val settings: AppSettings = AppSettings(),
)

class SonavoLocalStore(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }
    private val file: File
        get() = File(context.filesDir, "sonavo_library_v1.json")

    suspend fun load(): LocalLibraryState = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) return@withContext LocalLibraryState()
            json.decodeFromString<LocalLibraryState>(file.readText())
        }.getOrDefault(LocalLibraryState())
    }

    suspend fun save(state: LocalLibraryState) = withContext(Dispatchers.IO) {
        runCatching {
            file.writeText(json.encodeToString(state))
        }
    }
}
