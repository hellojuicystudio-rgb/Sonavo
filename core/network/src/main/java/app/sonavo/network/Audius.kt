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
    val license: String = "",
    val permalink: String = "",
    val artistId: String = "",
    val artistHandle: String = "",
    val artistBio: String = "",
    val artistLocation: String = "",
    val artistVerified: Boolean = false,
    val artistFollowerCount: Int = 0,
    val artistCoverPhotoUrl: String? = null,
    val artistTwitter: String = "",
    val artistInstagram: String = "",
    val artistTiktok: String = "",
    val artistWebsite: String = "",
)

data class RemoteArtistProfile(
    val id: String,
    val name: String,
    val handle: String,
    val bio: String,
    val location: String,
    val isVerified: Boolean,
    val followerCount: Int,
    val trackCount: Int,
    val albumCount: Int,
    val coverPhotoUrl: String?,
    val profilePictureUrl: String?,
    val twitterHandle: String,
    val instagramHandle: String,
    val tiktokHandle: String,
    val website: String,
)

object Audius {
    private const val BASE_TRACKS = "https://api.audius.co/v1/tracks"
    private const val BASE_USERS = "https://api.audius.co/v1/users"

    /** Chamada bloqueante: usar fora da thread principal. */
    fun search(query: String): List<RemoteTrack> {
        val q = URLEncoder.encode(query, "UTF-8")
        return fetchTracks("$BASE_TRACKS/search?query=$q&app_name=Sonavo")
    }

    /** Faixas em destaque no Audius para a Home e descobertas. */
    fun trending(limit: Int = 18): List<RemoteTrack> {
        return fetchTracks("$BASE_TRACKS/trending?limit=$limit&app_name=Sonavo")
    }

    /** Perfil completo de um criador no Audius (bio, redes, capa, seguidores). */
    fun fetchUserProfile(userId: String): RemoteArtistProfile? {
        if (userId.isBlank()) return null
        val con = URL("$BASE_USERS/$userId?app_name=Sonavo").openConnection() as HttpURLConnection
        con.connectTimeout = 8_000
        con.readTimeout = 8_000
        con.setRequestProperty("User-Agent", "Sonavo/0.1.0 (Android; https://sonavo.app)")
        return try {
            val data = JSONObject(con.inputStream.bufferedReader().readText()).optJSONObject("data")
                ?: return null
            parseUserObject(data)
        } catch (_: Throwable) {
            null
        } finally {
            con.disconnect()
        }
    }

    /** Faixas publicadas por um criador específico no Audius para montar sua discografia. */
    fun fetchUserTracks(userId: String, limit: Int = 25): List<RemoteTrack> {
        if (userId.isBlank()) return emptyList()
        return runCatching {
            fetchTracks("$BASE_USERS/$userId/tracks?limit=$limit&app_name=Sonavo")
        }.getOrDefault(emptyList())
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
                val userProfile = user?.let { parseUserObject(it) }
                val artworkObj = t.optJSONObject("artwork")
                val artwork = artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                    ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }
                    ?: artworkObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                val permalink = t.optString("permalink", "")
                val originUrl = if (permalink.isNotBlank()) "https://audius.co$permalink" else "https://audius.co"
                RemoteTrack(
                    id = id,
                    title = t.optString("title", "Sem título"),
                    artist = userProfile?.name?.ifBlank { null } ?: "Artista desconhecido",
                    url = "$BASE_TRACKS/$id/stream?app_name=Sonavo",
                    artworkUrl = artwork,
                    durationMs = t.optLong("duration", 0L) * 1000L,
                    genre = t.optString("genre", ""),
                    license = t.optString("license", "").trim(),
                    permalink = originUrl,
                    artistId = userProfile?.id.orEmpty(),
                    artistHandle = userProfile?.handle.orEmpty(),
                    artistBio = userProfile?.bio.orEmpty(),
                    artistLocation = userProfile?.location.orEmpty(),
                    artistVerified = userProfile?.isVerified ?: false,
                    artistFollowerCount = userProfile?.followerCount ?: 0,
                    artistCoverPhotoUrl = userProfile?.coverPhotoUrl,
                    artistTwitter = userProfile?.twitterHandle.orEmpty(),
                    artistInstagram = userProfile?.instagramHandle.orEmpty(),
                    artistTiktok = userProfile?.tiktokHandle.orEmpty(),
                    artistWebsite = userProfile?.website.orEmpty(),
                )
            }
        } finally {
            con.disconnect()
        }
    }

    private fun parseUserObject(user: JSONObject): RemoteArtistProfile {
        val coverObj = user.optJSONObject("cover_photo")
        val cover = coverObj?.optString("2000x")?.takeIf { it.isNotBlank() }
            ?: coverObj?.optString("640x")?.takeIf { it.isNotBlank() }
        val picObj = user.optJSONObject("profile_picture")
        val pic = picObj?.optString("480x480")?.takeIf { it.isNotBlank() }
            ?: picObj?.optString("150x150")?.takeIf { it.isNotBlank() }
        return RemoteArtistProfile(
            id = user.optString("id", ""),
            name = user.optString("name", "Artista desconhecido"),
            handle = user.optString("handle", ""),
            bio = user.optString("bio", ""),
            location = user.optString("location", ""),
            isVerified = user.optBoolean("is_verified", false),
            followerCount = user.optInt("follower_count", 0),
            trackCount = user.optInt("track_count", 0),
            albumCount = user.optInt("album_count", 0),
            coverPhotoUrl = cover,
            profilePictureUrl = pic,
            twitterHandle = user.optString("twitter_handle", ""),
            instagramHandle = user.optString("instagram_handle", ""),
            tiktokHandle = user.optString("tiktok_handle", ""),
            website = user.optString("website", ""),
        )
    }
}
