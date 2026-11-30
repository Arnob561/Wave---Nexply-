package com.example.data.provider

import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.Track
import com.example.model.TrackSource

interface MusicProvider {
    val source: TrackSource

    suspend fun searchTracks(query: String, limit: Int = 15): Result<List<Track>>

    suspend fun searchArtists(query: String, limit: Int = 8): Result<List<ArtistSummary>>

    suspend fun searchAlbums(query: String, limit: Int = 8): Result<List<AlbumSummary>>

    suspend fun getPopular(limit: Int = 12): Result<List<Track>>

    suspend fun getNewReleases(limit: Int = 12): Result<List<Track>>

    suspend fun getByGenre(genre: String, limit: Int = 15): Result<List<Track>>

    suspend fun getArtistTracks(artistId: String, artistName: String): Result<List<Track>>

    suspend fun getAlbumTracks(albumId: String): Result<List<Track>>
}
