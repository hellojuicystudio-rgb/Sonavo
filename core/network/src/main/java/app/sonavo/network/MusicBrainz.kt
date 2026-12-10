package app.sonavo.network

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

data class MusicBrainzLink(
    val label: String,
    val url: String,
    val kind: LinkKind,
) {
    enum class LinkKind {
        SOCIAL,
        SHOWS,
        OFFICIAL,
    }
}

data class MusicBrainzArtistInfo(
    val mbid: String,
    val disambiguation: String,
    val country: String,
    val links: List<MusicBrainzLink>,
)

object MusicBrainz {
    private const val BASE = "https://musicbrainz.org/ws/2/artist"
    private const val RECORDING_BASE = "https://musicbrainz.org/ws/2/recording"

    data class RecordingResult(
        val id: String,
        val title: String,
        val artist: String,
        val release: String,
        val score: Int,
    )

    /** Busca metadados de gravações comerciais/independentes; não fornece áudio. */
    fun searchRecordings(query: String, limit: Int = 20): List<RecordingResult> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val json = fetchJson("$RECORDING_BASE/?query=$encoded&limit=$limit&fmt=json")
            ?: return emptyList()
        val recordings = json.optJSONArray("recordings") ?: return emptyList()
        return (0 until recordings.length()).mapNotNull { index ->
            val item = recordings.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val credits = item.optJSONArray("artist-credit")
            val artist = buildString {
                if (credits != null) for (i in 0 until credits.length()) {
                    val credit = credits.optJSONObject(i) ?: continue
                    append(credit.optJSONObject("artist")?.optString("name").orEmpty())
                    append(credit.optString("joinphrase"))
                }
            }.trim()
            val title = item.optString("title").trim()
            if (title.isBlank() || artist.isBlank()) return@mapNotNull null
            val releases = item.optJSONArray("releases")
            val release = releases?.optJSONObject(0)?.optString("title").orEmpty()
            RecordingResult(id, title, artist, release, item.optInt("score"))
        }
    }

    /** Consulta aberta ao MusicBrainz para obter links oficiais, redes sociais e fontes de shows. */
    fun lookupArtist(artistName: String): MusicBrainzArtistInfo? {
        val clean = artistName.trim()
        if (clean.isEmpty() || clean.equals("Artista desconhecido", ignoreCase = true)) {
            return null
        }

        return runCatching {
            val q = URLEncoder.encode("artist:\"$clean\"", "UTF-8")
            val searchJson = fetchJson("$BASE/?query=$q&limit=1&fmt=json") ?: return null
            val artists = searchJson.optJSONArray("artists") ?: return null
            if (artists.length() == 0) return null
            val first = artists.optJSONObject(0) ?: return null
            val score = first.optInt("score", 0)
            if (score < 70) return null

            val mbid = first.optString("id", "")
            if (mbid.isBlank()) return null

            val disambiguation = first.optString("disambiguation", "")
            val country = first.optString("country", "")

            val detailJson = fetchJson("$BASE/$mbid?inc=url-rels&fmt=json")
            val relations = detailJson?.optJSONArray("relations")
            val discovered = buildList {
                add(
                    MusicBrainzLink(
                        label = "MusicBrainz",
                        url = "https://musicbrainz.org/artist/$mbid",
                        kind = MusicBrainzLink.LinkKind.OFFICIAL,
                    ),
                )
                if (relations != null) {
                    for (i in 0 until relations.length()) {
                        val rel = relations.optJSONObject(i) ?: continue
                        val urlObj = rel.optJSONObject("url") ?: continue
                        val resource = urlObj.optString("resource", "")
                        if (!resource.startsWith("http")) continue
                        val type = rel.optString("type", "").lowercase()
                        val mapped = classifyUrl(type, resource)
                        if (mapped != null) add(mapped)
                    }
                }
            }.distinctBy { it.url }

            MusicBrainzArtistInfo(
                mbid = mbid,
                disambiguation = disambiguation,
                country = country,
                links = discovered,
            )
        }.getOrNull()
    }

    private fun classifyUrl(relType: String, url: String): MusicBrainzLink? {
        val lower = url.lowercase()
        return when {
            "bandsintown" in lower -> MusicBrainzLink("Bandsintown (Shows)", url, MusicBrainzLink.LinkKind.SHOWS)
            "songkick" in lower -> MusicBrainzLink("Songkick (Shows)", url, MusicBrainzLink.LinkKind.SHOWS)
            "setlist.fm" in lower -> MusicBrainzLink("Setlist.fm (Shows)", url, MusicBrainzLink.LinkKind.SHOWS)
            "instagram.com" in lower -> MusicBrainzLink("Instagram", url, MusicBrainzLink.LinkKind.SOCIAL)
            "twitter.com" in lower || "x.com" in lower -> MusicBrainzLink("X / Twitter", url, MusicBrainzLink.LinkKind.SOCIAL)
            "tiktok.com" in lower -> MusicBrainzLink("TikTok", url, MusicBrainzLink.LinkKind.SOCIAL)
            "youtube.com" in lower || "youtu.be" in lower -> MusicBrainzLink("YouTube", url, MusicBrainzLink.LinkKind.SOCIAL)
            "facebook.com" in lower -> MusicBrainzLink("Facebook", url, MusicBrainzLink.LinkKind.SOCIAL)
            "soundcloud.com" in lower -> MusicBrainzLink("SoundCloud", url, MusicBrainzLink.LinkKind.SOCIAL)
            "bandcamp.com" in lower -> MusicBrainzLink("Bandcamp", url, MusicBrainzLink.LinkKind.OFFICIAL)
            "discogs.com" in lower -> MusicBrainzLink("Discogs", url, MusicBrainzLink.LinkKind.OFFICIAL)
            relType == "official homepage" -> MusicBrainzLink("Site oficial", url, MusicBrainzLink.LinkKind.OFFICIAL)
            else -> null
        }
    }

    private fun fetchJson(endpoint: String): JSONObject? {
        val con = URL(endpoint).openConnection() as HttpURLConnection
        con.connectTimeout = 4_500
        con.readTimeout = 4_500
        con.setRequestProperty("User-Agent", "Sonavo/0.1.0 (https://sonavo.app)")
        return try {
            if (con.responseCode !in 200..299) return null
            JSONObject(con.inputStream.bufferedReader().readText())
        } finally {
            con.disconnect()
        }
    }
}
