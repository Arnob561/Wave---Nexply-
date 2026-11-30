package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Track
import com.example.model.TrackSource

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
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

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    genre = genre,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    downloadUrl = downloadUrl,
    source = source.name,
    isDownloadable = isDownloadable,
    isPreview = isPreview,
    artistId = artistId,
    albumId = albumId,
    releaseDate = releaseDate,
    playCount = playCount,
    lyrics = lyrics,
    localFilePath = localFilePath
)

fun TrackEntity.toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    genre = genre,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    downloadUrl = downloadUrl,
    source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.AUDIUS),
    isDownloadable = isDownloadable,
    isPreview = isPreview,
    artistId = artistId,
    albumId = albumId,
    releaseDate = releaseDate,
    playCount = playCount,
    lyrics = lyrics,
    localFilePath = localFilePath
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isLikedSongs: Boolean = false,
    val customCoverPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val trackId: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val trackId: String,
    val playedAt: Long = System.currentTimeMillis(),
    val playCount: Int = 1
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey val artistId: String,
    val artistName: String,
    val artworkUrl: String,
    val source: String,
    val followedAt: Long = System.currentTimeMillis()
)
