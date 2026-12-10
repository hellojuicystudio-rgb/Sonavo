package app.sonavo.network

import app.sonavo.network.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

data class JamendoTrack(
    val id: String,
    val title: String,
    val artist: String,
    val albumId: String,
    val albumTitle: String,
    val durationSeconds: Long,
    val streamUrl: String,
    val artworkUrl: String?,
    val genre: String,
    val licenseUrl: String,
    val downloadAllowed: Boolean,
)

object Jamendo {
    private const val BASE_URL = "https://api.jamendo.com/v3.0"

    fun featured(limit: Int = 24): List<JamendoTrack> {
        return request(
            "tracks/?featured=1&limit=$limit&order=popularity_month_desc&include=licenses,musicinfo&type=single+albumtrack&audioformat=mp32",
        )
    }

    fun search(query: String, limit: Int = 30): List<JamendoTrack> {
        if (query.isBlank()) return emptyList()
        val encoded = URLEncoder.encode(query, "UTF-8")
        return request(
            "tracks/?search=$encoded&limit=$limit&order=popularity_month_desc&include=licenses,musicinfo&type=single+albumtrack&audioformat=mp32",
        )
    }

    private fun request(path: String): List<JamendoTrack> {
        val clientId = BuildConfig.JAMENDO_CLIENT_ID
        require(clientId.isNotBlank()) { "Configure JAMENDO_CLIENT_ID para ativar o Jamendo." }
        val separator = if (path.contains('?')) "&" else "?"
        val url = "$BASE_URL/$path$separator" +
            "client_id=${URLEncoder.encode(clientId, "UTF-8")}&format=json"
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.setRequestProperty("User-Agent", "Sonavo/0.1.0 (Android)")
        return try {
            val response = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val headers = response.optJSONObject("headers")
            check(headers?.optString("status") == "success") {
                headers?.optString("error_message")?.ifBlank { null } ?: "Resposta inválida do Jamendo."
            }
            val results = response.optJSONArray("results") ?: return emptyList()
            (0 until results.length()).mapNotNull { index ->
                val item = results.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val stream = item.optString("audio").takeIf { it.startsWith("http") }
                    ?: return@mapNotNull null
                val license = item.optString("license_ccurl").trim()
                JamendoTrack(
                    id = id,
                    title = item.optString("name", "Sem título"),
                    artist = item.optString("artist_name", "Artista independente"),
                    albumId = item.optString("album_id"),
                    albumTitle = item.optString("album_name"),
                    durationSeconds = item.optLong("duration", 0L),
                    streamUrl = stream,
                    artworkUrl = item.optString("album_image").takeIf { it.startsWith("http") }
                        ?: item.optString("image").takeIf { it.startsWith("http") },
                    genre = runCatching {
                        val musicInfo = item.optJSONObject("musicinfo")
                            ?: JSONObject(item.optString("musicinfo"))
                        musicInfo.optJSONObject("tags")
                            ?.optJSONArray("genres")
                            ?.optString(0)
                            .orEmpty()
                    }.getOrDefault(""),
                    licenseUrl = license,
                    downloadAllowed = item.optBoolean("audiodownload_allowed", false),
                )
            }
        } finally {
            connection.disconnect()
        }
    }
}
