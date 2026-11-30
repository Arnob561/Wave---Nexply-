package com.example.data.provider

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
data class ItunesSearchResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<ItunesItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesItem(
    @Json(name = "wrapperType") val wrapperType: String? = null,
    @Json(name = "kind") val kind: String? = null,
    @Json(name = "trackId") val trackId: Long? = null,
    @Json(name = "artistId") val artistId: Long? = null,
    @Json(name = "collectionId") val collectionId: Long? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "artworkUrl60") val artworkUrl60: String? = null,
    @Json(name = "previewUrl") val previewUrl: String? = null,
    @Json(name = "trackTimeMillis") val trackTimeMillis: Long? = null,
    @Json(name = "primaryGenreName") val primaryGenreName: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "trackCount") val trackCount: Int? = null
)

interface ItunesApiService {
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 15,
        @Query("country") country: String = "US"
    ): ItunesSearchResponse

    @GET("lookup")
    suspend fun lookup(
        @Query("id") id: String,
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25
    ): ItunesSearchResponse
}

class ItunesProvider(retrofit: Retrofit) : MusicProvider {
    override val source: TrackSource = TrackSource.ITUNES
    private val api: ItunesApiService = retrofit.create(ItunesApiService::class.java)

    override suspend fun searchTracks(query: String, limit: Int): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.search(term = query, entity = "song", limit = limit)
                response.results.mapNotNull { it.toTrackOrNull() }
            }
        }

    override suspend fun searchArtists(query: String, limit: Int): Result<List<ArtistSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.search(term = query, entity = "musicArtist", limit = limit)
                val songResponse = api.search(term = query, entity = "song", limit = limit)
                val artByArtist = songResponse.results
                    .filter { it.artistId != null && !it.artworkUrl100.isNullOrBlank() }
                    .associateBy({ it.artistId.toString() }, { highResArt(it.artworkUrl100) })

                response.results.mapNotNull { item ->
                    val id = item.artistId?.toString() ?: return@mapNotNull null
                    val name = item.artistName ?: return@mapNotNull null
                    ArtistSummary(
                        id = "itunes_$id",
                        name = name,
                        artworkUrl = artByArtist[id] ?: highResArt(item.artworkUrl100),
                        source = TrackSource.ITUNES,
                        monthlyListeners = 0L,
                        genre = item.primaryGenreName ?: "Music"
                    )
                }
            }
        }

    override suspend fun searchAlbums(query: String, limit: Int): Result<List<AlbumSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.search(term = query, entity = "album", limit = limit)
                response.results.mapNotNull { item ->
                    val id = item.collectionId?.toString() ?: return@mapNotNull null
                    val title = item.collectionName ?: return@mapNotNull null
                    AlbumSummary(
                        id = "itunes_album_$id",
                        title = title,
                        artist = item.artistName ?: "Unknown Artist",
                        artistId = item.artistId?.let { "itunes_$it" } ?: "",
                        artworkUrl = highResArt(item.artworkUrl100),
                        source = TrackSource.ITUNES,
                        releaseYear = item.releaseDate?.take(4) ?: "",
                        trackCount = item.trackCount ?: 0
                    )
                }
            }
        }

    override suspend fun getPopular(limit: Int): Result<List<Track>> =
        searchTracks(query = "top hits 2025", limit = limit)

    override suspend fun getNewReleases(limit: Int): Result<List<Track>> =
        searchTracks(query = "new electronic indie pop", limit = limit)

    override suspend fun getByGenre(genre: String, limit: Int): Result<List<Track>> =
        searchTracks(query = genre, limit = limit)

    override suspend fun getArtistTracks(artistId: String, artistName: String): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawId = artistId.removePrefix("itunes_")
                val byLookup = if (rawId.all { it.isDigit() } && rawId.isNotEmpty()) {
                    api.lookup(id = rawId, entity = "song", limit = 25).results.mapNotNull { it.toTrackOrNull() }
                } else emptyList()

                if (byLookup.isNotEmpty()) byLookup
                else searchTracks(artistName, limit = 20).getOrDefault(emptyList())
                    .filter { it.artist.contains(artistName, ignoreCase = true) }
            }
        }

    override suspend fun getAlbumTracks(albumId: String): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawId = albumId.removePrefix("itunes_album_")
                if (rawId.all { it.isDigit() } && rawId.isNotEmpty()) {
                    api.lookup(id = rawId, entity = "song", limit = 30).results.mapNotNull { it.toTrackOrNull() }
                } else emptyList()
            }
        }

    private fun ItunesItem.toTrackOrNull(): Track? {
        val id = trackId ?: return null
        val name = trackName ?: return null
        val preview = previewUrl?.takeIf { it.isNotBlank() } ?: return null
        return Track(
            id = "itunes_$id",
            title = name,
            artist = artistName ?: "Unknown Artist",
            album = collectionName ?: "",
            genre = primaryGenreName ?: "Music",
            durationMs = 30_000L,
            artworkUrl = highResArt(artworkUrl100 ?: artworkUrl60),
            streamUrl = preview,
            downloadUrl = null,
            source = TrackSource.ITUNES,
            isDownloadable = false,
            isPreview = true,
            artistId = artistId?.let { "itunes_$it" } ?: "",
            albumId = collectionId?.let { "itunes_album_$it" } ?: "",
            releaseDate = releaseDate?.take(10) ?: ""
        )
    }

    private fun highResArt(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return url.replace("100x100bb", "600x600bb")
            .replace("60x60bb", "600x600bb")
            .replace("http://", "https://")
    }
}
