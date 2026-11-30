package com.example.data.provider

import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.Track
import com.example.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

@JsonClass(generateAdapter = true)
data class AudiusDiscoveryResponse(
    @Json(name = "data") val data: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusTracksResponse(
    @Json(name = "data") val data: List<AudiusTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusUsersResponse(
    @Json(name = "data") val data: List<AudiusUserDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusPlaylistsResponse(
    @Json(name = "data") val data: List<AudiusPlaylistDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "duration") val duration: Long = 0L,
    @Json(name = "play_count") val playCount: Long = 0L,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "is_downloadable") val isDownloadable: Boolean = true,
    @Json(name = "artwork") val artwork: AudiusArtworkDto? = null,
    @Json(name = "user") val user: AudiusUserDto? = null
)

@JsonClass(generateAdapter = true)
data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null
)

@JsonClass(generateAdapter = true)
data class AudiusUserDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "handle") val handle: String = "",
    @Json(name = "follower_count") val followerCount: Long = 0L,
    @Json(name = "profile_picture") val profilePicture: AudiusArtworkDto? = null
)

@JsonClass(generateAdapter = true)
data class AudiusPlaylistDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "playlist_name") val name: String = "",
    @Json(name = "is_album") val isAlbum: Boolean = false,
    @Json(name = "artwork") val artwork: AudiusArtworkDto? = null,
    @Json(name = "user") val user: AudiusUserDto? = null,
    @Json(name = "playlist_contents") val contents: List<AudiusPlaylistTrackRef>? = null
)

@JsonClass(generateAdapter = true)
data class AudiusPlaylistTrackRef(
    @Json(name = "track_id") val trackId: String? = null
)

class AudiusProvider(
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi
) : MusicProvider {

    override val source: TrackSource = TrackSource.AUDIUS

    private val hostMutex = Mutex()
    @Volatile
    private var cachedHost: String? = null

    private val fallbackHosts = listOf(
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://discoveryprovider3.audius.co"
    )

    private suspend fun getHost(): String {
        cachedHost?.let { return it }
        return hostMutex.withLock {
            cachedHost?.let { return@withLock it }
            val resolved = withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder().url("https://api.audius.co").build()
                    okHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            val parsed = moshi.adapter(AudiusDiscoveryResponse::class.java).fromJson(body)
                            parsed?.data?.firstOrNull { it.startsWith("https://") }
                        } else null
                    }
                } catch (_: Exception) {
                    null
                }
            } ?: fallbackHosts.first()
            cachedHost = resolved.trimEnd('/')
            cachedHost!!
        }
    }

    private suspend fun <T> executeGet(
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        adapterClass: Class<T>
    ): T = withContext(Dispatchers.IO) {
        val primaryHost = getHost()
        val hostsToTry = listOf(primaryHost) + fallbackHosts.filter { it != primaryHost }
        var lastException: Exception? = null

        for (host in hostsToTry) {
            try {
                val urlBuilder = "$host$path".toHttpUrl().newBuilder()
                    .addQueryParameter("app_name", "Nexply")
                queryParams.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }

                val request = Request.Builder().url(urlBuilder.build()).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Audius HTTP ${response.code}")
                    }
                    val body = response.body?.string() ?: throw IOException("Empty Audius response")
                    val parsed = moshi.adapter(adapterClass).fromJson(body)
                        ?: throw IOException("Failed to parse Audius JSON")
                    cachedHost = host
                    return@withContext parsed
                }
            } catch (e: Exception) {
                lastException = e
            }
        }
        throw lastException ?: IOException("Audius unavailable")
    }

    override suspend fun searchTracks(query: String, limit: Int): Result<List<Track>> = runCatching {
        val host = getHost()
        val resp = executeGet(
            path = "/v1/tracks/search",
            queryParams = mapOf("query" to query, "limit" to limit.toString()),
            adapterClass = AudiusTracksResponse::class.java
        )
        resp.data.mapNotNull { it.toTrackOrNull(host) }
    }

    override suspend fun searchArtists(query: String, limit: Int): Result<List<ArtistSummary>> = runCatching {
        val resp = executeGet(
            path = "/v1/users/search",
            queryParams = mapOf("query" to query, "limit" to limit.toString()),
            adapterClass = AudiusUsersResponse::class.java
        )
        resp.data.map { user ->
            ArtistSummary(
                id = "audius_${user.id}",
                name = user.name.ifBlank { user.handle },
                artworkUrl = user.profilePicture?.large ?: user.profilePicture?.medium ?: user.profilePicture?.small.orEmpty(),
                source = TrackSource.AUDIUS,
                monthlyListeners = user.followerCount * 6L,
                followerCount = user.followerCount,
                genre = "Independent"
            )
        }
    }

    override suspend fun searchAlbums(query: String, limit: Int): Result<List<AlbumSummary>> = runCatching {
        val resp = executeGet(
            path = "/v1/playlists/search",
            queryParams = mapOf("query" to query, "limit" to limit.toString()),
            adapterClass = AudiusPlaylistsResponse::class.java
        )
        resp.data.map { pl ->
            AlbumSummary(
                id = "audius_album_${pl.id}",
                title = pl.name,
                artist = pl.user?.name.orEmpty().ifBlank { "Independent Artist" },
                artistId = pl.user?.id?.let { "audius_$it" }.orEmpty(),
                artworkUrl = pl.artwork?.large ?: pl.artwork?.medium ?: pl.artwork?.small.orEmpty(),
                source = TrackSource.AUDIUS,
                trackCount = pl.contents?.size ?: 0
            )
        }
    }

    override suspend fun getPopular(limit: Int): Result<List<Track>> = runCatching {
        val host = getHost()
        val resp = executeGet(
            path = "/v1/tracks/trending",
            queryParams = mapOf("limit" to limit.toString(), "time" to "week"),
            adapterClass = AudiusTracksResponse::class.java
        )
        resp.data.mapNotNull { it.toTrackOrNull(host) }
    }

    override suspend fun getNewReleases(limit: Int): Result<List<Track>> = runCatching {
        val host = getHost()
        val resp = executeGet(
            path = "/v1/tracks/trending",
            queryParams = mapOf("limit" to limit.toString(), "time" to "month"),
            adapterClass = AudiusTracksResponse::class.java
        )
        resp.data.mapNotNull { it.toTrackOrNull(host) }
    }

    override suspend fun getByGenre(genre: String, limit: Int): Result<List<Track>> = runCatching {
        val host = getHost()
        val resp = executeGet(
            path = "/v1/tracks/trending",
            queryParams = mapOf("genre" to genre, "limit" to limit.toString()),
            adapterClass = AudiusTracksResponse::class.java
        )
        resp.data.mapNotNull { it.toTrackOrNull(host) }
    }

    override suspend fun getArtistTracks(artistId: String, artistName: String): Result<List<Track>> = runCatching {
        val host = getHost()
        val rawId = artistId.removePrefix("audius_")
        val resp = executeGet(
            path = "/v1/users/$rawId/tracks",
            queryParams = mapOf("limit" to "25"),
            adapterClass = AudiusTracksResponse::class.java
        )
        resp.data.mapNotNull { it.toTrackOrNull(host) }
    }

    override suspend fun getAlbumTracks(albumId: String): Result<List<Track>> = runCatching {
        val host = getHost()
        val rawId = albumId.removePrefix("audius_album_")
        val resp = executeGet(
            path = "/v1/playlists/$rawId/tracks",
            adapterClass = AudiusTracksResponse::class.java
        )
        resp.data.mapNotNull { it.toTrackOrNull(host) }
    }

    private fun AudiusTrackDto.toTrackOrNull(host: String): Track? {
        if (id.isBlank() || title.isBlank()) return null
        val stream = "$host/v1/tracks/$id/stream?app_name=Nexply"
        val art = artwork?.large ?: artwork?.medium ?: artwork?.small
            ?: user?.profilePicture?.medium ?: ""
        return Track(
            id = "audius_$id",
            title = title,
            artist = user?.name?.ifBlank { user.handle } ?: "Audius Artist",
            album = "",
            genre = genre?.ifBlank { "Electronic" } ?: "Electronic",
            durationMs = duration * 1000L,
            artworkUrl = art,
            streamUrl = stream,
            downloadUrl = stream,
            source = TrackSource.AUDIUS,
            isDownloadable = isDownloadable,
            isPreview = false,
            artistId = user?.id?.let { "audius_$it" } ?: "",
            releaseDate = releaseDate?.take(10) ?: "",
            playCount = playCount
        )
    }
}
