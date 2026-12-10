package app.sonavo.network

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

data class RemoteTrack(
    val id: String = "",
    val title: String,
    val artist: String,
    val url: String,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val genre: String = "",
    val permalink: String = "",
)

object Audius {
    private const val BASE = "https://api.audius.co/v1/tracks"

    /** Chamada bloqueante: usar fora da thread principal. */
    fun search(query: String): List<RemoteTrack> {
        val q = URLEncoder.encode(query, "UTF-8")
        return fetchTracks("$BASE/search?query=$q&app_name=Sonavo")
    }

    /** Faixas em destaque no Audius para a Home e descobertas. */
    fun trending(limit: Int = 18): List<RemoteTrack> {
        return fetchTracks("$BASE/trending?limit=$limit&app_name=Sonavo")
    }

    private fun fetchTracks(endpoint: String): List<RemoteTrack> {
        val con = URL(endpoint).openConnection() as HttpURLConnection
        con.connectTimeout = 10_000
        con.readTimeout = 10_000
        con.setRequestProperty("User-Agent", "Sonavo/0.1.0 (Android; https://sonavo.app)")
        try {
            val data: JSONArray = JSONObject(con.inputStream.bufferedReader().readText()).getJSONArray("data")
            return (0 until data.length()).mapNotNull { idx ->
                val t = data.optJSONObject(idx) ?: return@mapNotNull null
                val id = t.optString("id", "")
                if (id.isEmpty()) return@mapNotNull null
                val user = t.optJSONObject("user")
                val artworkObj = t.optJSONObject("artwork")
                val artwork = artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                    ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }
                    ?: artworkObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                val permalink = t.optString("permalink", "")
                val originUrl = if (permalink.isNotBlank()) "https://audius.co$permalink" else "https://audius.co"
                RemoteTrack(
                    id = id,
                    title = t.optString("title", "Sem título"),
                    artist = user?.optString("name", "Artista desconhecido") ?: "Artista desconhecido",
                    url = "$BASE/$id/stream?app_name=Sonavo",
                    artworkUrl = artwork,
                    durationMs = t.optLong("duration", 0L) * 1000L,
                    genre = t.optString("genre", ""),
                    permalink = originUrl,
                )
            }
        } finally {
            con.disconnect()
        }
    }
}
