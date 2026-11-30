package com.example.data.provider

import com.example.BuildConfig
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.Track
import com.example.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class JamendoTracksResponse(
    @Json(name = "results") val results: List<JamendoTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class JamendoArtistsResponse(
    @Json(name = "results") val results: List<JamendoArtistDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class JamendoAlbumsResponse(
    @Json(name = "results") val results: List<JamendoAlbumDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class JamendoTrackDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "duration") val duration: Long = 0L,
    @Json(name = "artist_id") val artistId: String = "",
    @Json(name = "artist_name") val artistName: String = "",
    @Json(name = "album_name") val albumName: String? = null,
    @Json(name = "album_id") val albumId: String? = null,
    @Json(name = "releasedate") val releaseDate: String? = null,
    @Json(name = "audio") val audio: String? = null,
    @Json(name = "audiodownload") val audioDownload: String? = null,
    @Json(name = "audiodownload_allowed") val audioDownloadAllowed: Boolean = false,
    @Json(name = "image") val image: String? = null,
    @Json(name = "album_image") val albumImage: String? = null
)

@JsonClass(generateAdapter = true)
data class JamendoArtistDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "image") val image: String? = null
)

@JsonClass(generateAdapter = true)
data class JamendoAlbumDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "artist_id") val artistId: String = "",
    @Json(name = "artist_name") val artistName: String = "",
    @Json(name = "releasedate") val releaseDate: String? = null,
    @Json(name = "image") val image: String? = null
)

interface JamendoApiService {
    @GET("tracks/")
    suspend fun getTracks(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 15,
        @Query("search") search: String? = null,
        @Query("tags") tags: String? = null,
        @Query("order") order: String? = null,
        @Query("artist_id") artistId: String? = null,
        @Query("album_id") albumId: String? = null,
        @Query("audioformat") audioFormat: String = "mp32"
    ): JamendoTracksResponse

    @GET("artists/")
    suspend fun searchArtists(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 8,
        @Query("namesearch") nameSearch: String
    ): JamendoArtistsResponse

    @GET("albums/")
    suspend fun searchAlbums(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 8,
        @Query("namesearch") nameSearch: String
    ): JamendoAlbumsResponse
}

class JamendoProvider(retrofit: Retrofit) : MusicProvider {
    override val source: TrackSource = TrackSource.JAMENDO
    private val api: JamendoApiService = retrofit.create(JamendoApiService::class.java)

    private val clientId: String
        get() = BuildConfig.JAMENDO_CLIENT_ID.trim()

    private fun hasValidKey(): Boolean =
        clientId.isNotBlank() && clientId != "MY_JAMENDO_CLIENT_ID"

    override suspend fun searchTracks(query: String, limit: Int): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                api.getTracks(clientId = clientId, limit = limit, search = query)
                    .results.mapNotNull { it.toTrackOrNull() }
            }
        }

    override suspend fun searchArtists(query: String, limit: Int): Result<List<ArtistSummary>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                api.searchArtists(clientId = clientId, limit = limit, nameSearch = query)
                    .results.map {
                        ArtistSummary(
                            id = "jamendo_${it.id}",
                            name = it.name,
                            artworkUrl = it.image.orEmpty(),
                            source = TrackSource.JAMENDO,
                            genre = "Creative Commons"
                        )
                    }
            }
        }

    override suspend fun searchAlbums(query: String, limit: Int): Result<List<AlbumSummary>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                api.searchAlbums(clientId = clientId, limit = limit, nameSearch = query)
                    .results.map {
                        AlbumSummary(
                            id = "jamendo_album_${it.id}",
                            title = it.name,
                            artist = it.artistName,
                            artistId = "jamendo_${it.artistId}",
                            artworkUrl = it.image.orEmpty(),
                            source = TrackSource.JAMENDO,
                            releaseYear = it.releaseDate?.take(4).orEmpty()
                        )
                    }
            }
        }

    override suspend fun getPopular(limit: Int): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                api.getTracks(clientId = clientId, limit = limit, order = "popularity_week")
                    .results.mapNotNull { it.toTrackOrNull() }
            }
        }

    override suspend fun getNewReleases(limit: Int): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                api.getTracks(clientId = clientId, limit = limit, order = "releasedate_desc")
                    .results.mapNotNull { it.toTrackOrNull() }
            }
        }

    override suspend fun getByGenre(genre: String, limit: Int): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                api.getTracks(clientId = clientId, limit = limit, tags = genre.lowercase())
                    .results.mapNotNull { it.toTrackOrNull() }
            }
        }

    override suspend fun getArtistTracks(artistId: String, artistName: String): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                val rawId = artistId.removePrefix("jamendo_")
                api.getTracks(clientId = clientId, limit = 25, artistId = rawId)
                    .results.mapNotNull { it.toTrackOrNull() }
            }
        }

    override suspend fun getAlbumTracks(albumId: String): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            if (!hasValidKey()) return@withContext Result.success(emptyList())
            runCatching {
                val rawId = albumId.removePrefix("jamendo_album_")
                api.getTracks(clientId = clientId, limit = 25, albumId = rawId)
                    .results.mapNotNull { it.toTrackOrNull() }
            }
        }

    private fun JamendoTrackDto.toTrackOrNull(): Track? {
        val stream = audio?.takeIf { it.isNotBlank() } ?: return null
        val dl = audioDownload?.takeIf { it.isNotBlank() && audioDownloadAllowed }
        return Track(
            id = "jamendo_$id",
            title = name,
            artist = artistName,
            album = albumName.orEmpty(),
            genre = "Licensed",
            durationMs = duration * 1000L,
            artworkUrl = image?.ifBlank { albumImage.orEmpty() } ?: albumImage.orEmpty(),
            streamUrl = stream,
            downloadUrl = dl ?: stream,
            source = TrackSource.JAMENDO,
            isDownloadable = audioDownloadAllowed || dl != null,
            isPreview = false,
            artistId = "jamendo_$artistId",
            albumId = albumId?.let { "jamendo_album_$it" }.orEmpty(),
            releaseDate = releaseDate.orEmpty()
        )
    }
}
