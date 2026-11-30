package com.example.data.repository

import android.net.Uri
import com.example.data.local.FollowedArtistEntity
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SeedData
import com.example.data.local.WaveDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.local.toTrackEntity
import com.example.data.provider.LocalMusicProvider
import com.example.data.provider.MusicProvider
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.MadeForYouMix
import com.example.model.Playlist
import com.example.model.SearchResults
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.supervisorScope
import java.util.UUID

class MusicRepository(
    private val dao: WaveDao,
    private val providers: List<MusicProvider>,
    private val localProvider: LocalMusicProvider
) {

    val playlistsFlow: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTrackRows()
    ) { playlists, rows ->
        val tracksByPlaylist = rows.groupBy { it.playlistId }
        playlists.map { entity ->
            Playlist(
                id = entity.id,
                name = entity.name,
                isLikedSongs = entity.isLikedSongs,
                customCoverPath = entity.customCoverPath,
                createdAt = entity.createdAt,
                tracks = tracksByPlaylist[entity.id]
                    ?.sortedBy { it.position }
                    ?.map { it.toTrackEntity().toDomain() }
                    .orEmpty()
            )
        }
    }

    val likedTrackIdsFlow: Flow<Set<String>> =
        dao.observeLikedTrackIds().map { it.toSet() }

    val recentlyPlayedFlow: Flow<List<Track>> =
        dao.observeRecentlyPlayed(20).map { list -> list.map { it.toDomain() } }

    val localTracksFlow: Flow<List<Track>> =
        dao.observeLocalTracks().map { list -> list.map { it.toDomain() } }

    val recentSearchesFlow: Flow<List<String>> =
        dao.observeRecentSearches().map { list -> list.map { it.query } }

    val followedArtistIdsFlow: Flow<Set<String>> =
        dao.observeFollowedArtistIds().map { it.toSet() }

    suspend fun ensureSeeded() {
        SeedData.ensureSeeded(dao)
    }

    suspend fun searchAll(query: String): SearchResults = supervisorScope {
        val clean = query.trim()
        if (clean.isBlank()) return@supervisorScope SearchResults()

        val errors = mutableListOf<String>()

        val trackJobs = providers.map { provider ->
            async {
                val res = provider.searchTracks(clean, limit = 12)
                if (res.isFailure) {
                    errors.add("${provider.source.providerName}: ${res.exceptionOrNull()?.localizedMessage ?: "unavailable"}")
                }
                res.getOrDefault(emptyList())
            }
        }

        val artistJobs = providers.map { provider ->
            async { provider.searchArtists(clean, limit = 5).getOrDefault(emptyList()) }
        }

        val albumJobs = providers.map { provider ->
            async { provider.searchAlbums(clean, limit = 5).getOrDefault(emptyList()) }
        }

        val localTracksJob = async {
            dao.searchCachedTracks(clean)
                .map { it.toDomain() }
                .filter { it.source == TrackSource.LOCAL }
        }

        val matchingPlaylistsJob = async {
            playlistsFlow.first().filter {
                it.name.contains(clean, ignoreCase = true)
            }
        }

        val providerTracks = trackJobs.awaitAll()
        val mergedTracks = interleaveResults(
            listOf(localTracksJob.await()) + providerTracks
        ).distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}|${it.source}" }

        if (mergedTracks.isNotEmpty()) {
            dao.upsertTracks(mergedTracks.map { it.toEntity() })
        }

        val artists = artistJobs.awaitAll().flatten()
            .distinctBy { it.name.lowercase() }
        val albums = albumJobs.awaitAll().flatten()
            .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }

        SearchResults(
            tracks = mergedTracks,
            artists = artists,
            albums = albums,
            playlists = matchingPlaylistsJob.await(),
            providerErrors = errors
        )
    }

    suspend fun getPopularTracks(): List<Track> = supervisorScope {
        val fetched = providers.map { provider ->
            async { provider.getPopular(limit = 10).getOrDefault(emptyList()) }
        }.awaitAll()

        val merged = interleaveResults(fetched).distinctBy { it.id }
        if (merged.isNotEmpty()) {
            dao.upsertTracks(merged.map { it.toEntity() })
            merged
        } else {
            SeedData.demoTracks
        }
    }

    suspend fun getNewReleases(): List<Track> = supervisorScope {
        val fetched = providers.map { provider ->
            async { provider.getNewReleases(limit = 10).getOrDefault(emptyList()) }
        }.awaitAll()

        val merged = interleaveResults(fetched).distinctBy { it.id }
        if (merged.isNotEmpty()) {
            dao.upsertTracks(merged.map { it.toEntity() })
            merged
        } else {
            SeedData.demoTracks.reversed()
        }
    }

    suspend fun getByGenre(genre: String): List<Track> = supervisorScope {
        val fetched = providers.map { provider ->
            async { provider.getByGenre(genre, limit = 12).getOrDefault(emptyList()) }
        }.awaitAll()

        val merged = interleaveResults(fetched).distinctBy { it.id }
        if (merged.isNotEmpty()) {
            dao.upsertTracks(merged.map { it.toEntity() })
            merged
        } else {
            SeedData.demoTracks.filter { it.genre.equals(genre, ignoreCase = true) }
                .ifEmpty { SeedData.demoTracks }
        }
    }

    suspend fun getArtistTracks(artistId: String, artistName: String, source: TrackSource): List<Track> =
        supervisorScope {
            val matchingProvider = providers.firstOrNull { it.source == source }
            val primary = matchingProvider?.getArtistTracks(artistId, artistName)?.getOrDefault(emptyList()).orEmpty()
            val fallback = if (primary.isEmpty()) {
                providers.map { async { it.searchTracks(artistName, limit = 10).getOrDefault(emptyList()) } }
                    .awaitAll().flatten()
                    .filter { it.artist.contains(artistName, ignoreCase = true) }
            } else emptyList()

            val cached = dao.searchCachedTracks(artistName).map { it.toDomain() }
                .filter { it.artist.contains(artistName, ignoreCase = true) }

            val combined = (primary + fallback + cached).distinctBy { "${it.title.lowercase()}|${it.source}" }
            if (combined.isNotEmpty()) {
                dao.upsertTracks(combined.map { it.toEntity() })
            }
            combined
        }

    suspend fun getAlbumTracks(albumId: String, source: TrackSource): List<Track> {
        val provider = providers.firstOrNull { it.source == source } ?: return emptyList()
        val tracks = provider.getAlbumTracks(albumId).getOrDefault(emptyList())
        if (tracks.isNotEmpty()) {
            dao.upsertTracks(tracks.map { it.toEntity() })
        }
        return tracks
    }

    suspend fun buildMadeForYouMixes(popular: List<Track>): List<MadeForYouMix> = coroutineScope {
        val history = recentlyPlayedFlow.first()
        val liked = playlistsFlow.first().firstOrNull { it.isLikedSongs }?.tracks.orEmpty()
        val pool = (liked + history + popular + SeedData.demoTracks).distinctBy { it.id }

        val topGenre = (liked + history)
            .groupingBy { it.genre.ifBlank { "Electronic" } }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "Electronic"

        val mix1Tracks = pool.filter { it.genre.equals(topGenre, ignoreCase = true) }
            .ifEmpty { pool }.take(12)
        val mix2Tracks = (liked + pool.filter { !it.isPreview }).distinctBy { it.id }.take(12)
        val mix3Tracks = pool.shuffled().take(12)

        listOf(
            MadeForYouMix(
                id = "mix_daily_wave",
                title = "Daily Nexply",
                subtitle = "$topGenre & your recent favorites",
                tracks = mix1Tracks
            ),
            MadeForYouMix(
                id = "mix_full_stream",
                title = "Full-Length Picks",
                subtitle = "Uninterrupted full tracks",
                tracks = mix2Tracks
            ),
            MadeForYouMix(
                id = "mix_late_night",
                title = "Late Night Drift",
                subtitle = "Curated from your listening mood",
                tracks = mix3Tracks
            )
        )
    }

    suspend fun cacheTrack(track: Track) {
        dao.upsertTrack(track.toEntity())
    }

    suspend fun getTrackById(trackId: String): Track? =
        dao.getTrackById(trackId)?.toDomain()

    suspend fun getTracksByIds(trackIds: List<String>): List<Track> {
        if (trackIds.isEmpty()) return emptyList()
        val byId = dao.getTracksByIds(trackIds).associateBy { it.id }
        return trackIds.mapNotNull { byId[it]?.toDomain() }
    }

    suspend fun toggleLike(track: Track): Boolean {
        dao.upsertTrack(track.toEntity())
        val isLiked = dao.isTrackLiked(track.id)
        if (isLiked) {
            dao.removeTrackFromPlaylist(SeedData.LIKED_SONGS_PLAYLIST_ID, track.id)
            return false
        } else {
            val nextPos = dao.getMaxPlaylistPosition(SeedData.LIKED_SONGS_PLAYLIST_ID) + 1
            dao.insertPlaylistTrack(
                PlaylistTrackCrossRef(
                    playlistId = SeedData.LIKED_SONGS_PLAYLIST_ID,
                    trackId = track.id,
                    position = nextPos
                )
            )
            return true
        }
    }

    suspend fun createPlaylist(name: String, customCoverPath: String? = null): String {
        val id = "pl_${UUID.randomUUID().toString().take(10)}"
        dao.upsertPlaylist(
            PlaylistEntity(
                id = id,
                name = name.trim(),
                isLikedSongs = false,
                customCoverPath = customCoverPath
            )
        )
        return id
    }

    suspend fun renamePlaylist(playlistId: String, name: String) {
        dao.renamePlaylist(playlistId, name.trim())
    }

    suspend fun updatePlaylistCover(playlistId: String, coverPath: String?) {
        dao.updatePlaylistCover(playlistId, coverPath)
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) {
        dao.upsertTrack(track.toEntity())
        val nextPos = dao.getMaxPlaylistPosition(playlistId) + 1
        dao.insertPlaylistTrack(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = track.id,
                position = nextPos
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun reorderPlaylistTracks(playlistId: String, orderedTrackIds: List<String>) {
        dao.replacePlaylistOrder(playlistId, orderedTrackIds)
    }

    suspend fun recordPlay(track: Track) {
        dao.upsertTrack(track.toEntity())
        val prev = dao.getPlayHistory(track.id)
        dao.upsertPlayHistory(
            PlayHistoryEntity(
                trackId = track.id,
                playedAt = System.currentTimeMillis(),
                playCount = (prev?.playCount ?: 0) + 1
            )
        )
    }

    suspend fun saveRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isNotBlank()) {
            dao.upsertRecentSearch(RecentSearchEntity(clean, System.currentTimeMillis()))
        }
    }

    suspend fun deleteRecentSearch(query: String) {
        dao.deleteRecentSearch(query)
    }

    suspend fun clearRecentSearches() {
        dao.clearRecentSearches()
    }

    suspend fun importLocalAudio(uris: List<Uri>): List<Track> {
        val imported = localProvider.importAudioUris(uris)
        if (imported.isNotEmpty()) {
            dao.upsertTracks(imported.map { it.toEntity() })
        }
        return imported
    }

    suspend fun toggleFollowArtist(artist: ArtistSummary): Boolean {
        val followed = followedArtistIdsFlow.first()
        return if (artist.id in followed) {
            dao.unfollowArtist(artist.id)
            false
        } else {
            dao.followArtist(
                FollowedArtistEntity(
                    artistId = artist.id,
                    artistName = artist.name,
                    artworkUrl = artist.artworkUrl,
                    source = artist.source.name
                )
            )
            true
        }
    }

    private fun interleaveResults(lists: List<List<Track>>): List<Track> {
        val maxLen = lists.maxOfOrNull { it.size } ?: 0
        val out = ArrayList<Track>(lists.sumOf { it.size })
        for (i in 0 until maxLen) {
            for (list in lists) {
                if (i < list.size) out.add(list[i])
            }
        }
        return out
    }
}
