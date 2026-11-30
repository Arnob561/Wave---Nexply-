package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class PlaylistTrackJoinRow(
    val playlistId: String,
    val position: Int,
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val streamUrl: String,
    val downloadUrl: String?,
    val source: String,
    val isDownloadable: Boolean,
    val isPreview: Boolean,
    val artistId: String,
    val albumId: String,
    val releaseDate: String,
    val playCount: Long,
    val lyrics: String?,
    val localFilePath: String?
)

fun PlaylistTrackJoinRow.toTrackEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    genre = genre,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    downloadUrl = downloadUrl,
    source = source,
    isDownloadable = isDownloadable,
    isPreview = isPreview,
    artistId = artistId,
    albumId = albumId,
    releaseDate = releaseDate,
    playCount = playCount,
    lyrics = lyrics,
    localFilePath = localFilePath
)

data class DownloadedTrackJoinRow(
    val trackId: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val streamUrl: String,
    val downloadUrl: String?,
    val source: String,
    val isDownloadable: Boolean,
    val isPreview: Boolean,
    val artistId: String,
    val albumId: String,
    val releaseDate: String,
    val playCount: Long,
    val lyrics: String?
)

@Dao
interface WaveDao {
    // Tracks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getTrackById(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE id IN (:ids)")
    suspend fun getTracksByIds(ids: List<String>): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' ORDER BY title ASC")
    fun observeLocalTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%'")
    suspend fun searchCachedTracks(query: String): List<TrackEntity>

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY isLikedSongs DESC, createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query(
        """
        SELECT pt.playlistId, pt.position, t.*
        FROM playlist_tracks pt
        INNER JOIN tracks t ON pt.trackId = t.id
        ORDER BY pt.position ASC, pt.addedAt ASC
        """
    )
    fun observeAllPlaylistTrackRows(): Flow<List<PlaylistTrackJoinRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: String, name: String)

    @Query("UPDATE playlists SET customCoverPath = :coverPath WHERE id = :playlistId")
    suspend fun updatePlaylistCover(playlistId: String, coverPath: String?)

    @Query("DELETE FROM playlists WHERE id = :playlistId AND isLikedSongs = 0")
    suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(crossRef: PlaylistTrackCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(crossRefs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPlaylistPosition(playlistId: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM playlist_tracks WHERE playlistId = 'liked_songs' AND trackId = :trackId)")
    suspend fun isTrackLiked(trackId: String): Boolean

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = 'liked_songs'")
    fun observeLikedTrackIds(): Flow<List<String>>

    @Transaction
    suspend fun replacePlaylistOrder(playlistId: String, orderedTrackIds: List<String>) {
        clearPlaylistTracks(playlistId)
        val refs = orderedTrackIds.mapIndexed { idx, trackId ->
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId, position = idx)
        }
        insertPlaylistTracks(refs)
    }

    // Downloads
    @Query(
        """
        SELECT d.trackId, d.localFilePath, d.fileSizeBytes, d.downloadedAt,
               t.title, t.artist, t.album, t.genre, t.durationMs, t.artworkUrl,
               t.streamUrl, t.downloadUrl, t.source, t.isDownloadable, t.isPreview,
               t.artistId, t.albumId, t.releaseDate, t.playCount, t.lyrics
        FROM downloaded_tracks d
        INNER JOIN tracks t ON d.trackId = t.id
        ORDER BY d.downloadedAt DESC
        """
    )
    fun observeDownloadedTracks(): Flow<List<DownloadedTrackJoinRow>>

    @Query("SELECT * FROM downloaded_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownloadByTrackId(trackId: String): DownloadedTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadedTrackEntity)

    @Query("DELETE FROM downloaded_tracks WHERE trackId = :trackId")
    suspend fun deleteDownload(trackId: String)

    @Query("DELETE FROM downloaded_tracks")
    suspend fun deleteAllDownloads()

    // Play History
    @Query(
        """
        SELECT t.* FROM play_history h
        INNER JOIN tracks t ON h.trackId = t.id
        ORDER BY h.playedAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentlyPlayed(limit: Int = 20): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayHistory(entry: PlayHistoryEntity)

    @Query("SELECT * FROM play_history WHERE trackId = :trackId LIMIT 1")
    suspend fun getPlayHistory(trackId: String): PlayHistoryEntity?

    // Recent Searches
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 10")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentSearch(entry: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteRecentSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    // Followed Artists
    @Query("SELECT artistId FROM followed_artists")
    fun observeFollowedArtistIds(): Flow<List<String>>

    @Query("SELECT * FROM followed_artists ORDER BY followedAt DESC")
    fun observeFollowedArtists(): Flow<List<FollowedArtistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun followArtist(artist: FollowedArtistEntity)

    @Query("DELETE FROM followed_artists WHERE artistId = :artistId")
    suspend fun unfollowArtist(artistId: String)
}
