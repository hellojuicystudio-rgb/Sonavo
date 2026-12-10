package app.sonavo.network

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

data class RemoteTrack(val title: String, val artist: String, val url: String)

object Audius {
    private const val BASE = "https://api.audius.co/v1/tracks"

    /** Chamada bloqueante: usar fora da thread principal. */
    fun search(query: String): List<RemoteTrack> {
        val q = URLEncoder.encode(query, "UTF-8")
        val con = URL("$BASE/search?query=$q&app_name=Sonavo").openConnection() as HttpURLConnection
        con.connectTimeout = 10_000
        con.readTimeout = 10_000
        try {
            val data = JSONObject(con.inputStream.bufferedReader().readText()).getJSONArray("data")
            return (0 until data.length()).map {
                val t = data.getJSONObject(it)
                RemoteTrack(
                    t.getString("title"),
                    t.getJSONObject("user").getString("name"),
                    "$BASE/${t.getString("id")}/stream?app_name=Sonavo",
                )
            }
        } finally {
            con.disconnect()
        }
    }
}
