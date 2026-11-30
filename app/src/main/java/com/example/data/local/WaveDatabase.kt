package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.Track
import com.example.model.TrackSource

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        DownloadedTrackEntity::class,
        PlayHistoryEntity::class,
        RecentSearchEntity::class,
        FollowedArtistEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WaveDatabase : RoomDatabase() {
    abstract fun waveDao(): WaveDao

    companion object {
        @Volatile
        private var INSTANCE: WaveDatabase? = null

        fun getInstance(context: Context): WaveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WaveDatabase::class.java,
                    "wave_music.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object SeedData {
    const val LIKED_SONGS_PLAYLIST_ID = "liked_songs"

    val demoTracks: List<Track> = listOf(
        Track(
            id = "seed_soundhelix_1",
            title = "Midnight Skyline",
            artist = "Kiasmos & Nora",
            album = "Nocturne Sessions",
            genre = "Electronic",
            durationMs = 372_000L,
            artworkUrl = "https://picsum.photos/seed/wave1/600/600",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            downloadUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            source = TrackSource.AUDIUS,
            isDownloadable = true,
            isPreview = false,
            artistId = "seed_artist_kiasmos",
            releaseDate = "2026-09-12",
            playCount = 1_420_000L,
            lyrics = "City lights dissolve into the rain\nEchoes pulse beneath the midnight train\nHold the frequency until the dawn\nEvery static shadow carries on"
        ),
        Track(
            id = "seed_soundhelix_2",
            title = "Velvet Horizon",
            artist = "Clara Vance",
            album = "Glass Telemetry",
            genre = "Ambient",
            durationMs = 425_000L,
            artworkUrl = "https://picsum.photos/seed/wave2/600/600",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            downloadUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            source = TrackSource.AUDIUS,
            isDownloadable = true,
            isPreview = false,
            artistId = "seed_artist_clara",
            releaseDate = "2026-10-04",
            playCount = 890_000L,
            lyrics = "Drifting past the quiet harbour glow\nSlowly letting every signal go"
        ),
        Track(
            id = "seed_soundhelix_3",
            title = "Subterranean Pulse",
            artist = "Monolith Lab",
            album = "Concrete Waves",
            genre = "Techno",
            durationMs = 342_000L,
            artworkUrl = "https://picsum.photos/seed/wave3/600/600",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            downloadUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            source = TrackSource.AUDIUS,
            isDownloadable = true,
            isPreview = false,
            artistId = "seed_artist_monolith",
            releaseDate = "2026-11-01",
            playCount = 2_150_000L
        ),
        Track(
            id = "seed_soundhelix_4",
            title = "Silver Static",
            artist = "Yves & Sol",
            album = "Afterglow",
            genre = "Indie",
            durationMs = 302_000L,
            artworkUrl = "https://picsum.photos/seed/wave4/600/600",
            streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            downloadUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            source = TrackSource.JAMENDO,
            isDownloadable = true,
            isPreview = false,
            artistId = "seed_artist_yves",
            releaseDate = "2026-11-18",
            playCount = 670_000L
        )
    )

    suspend fun ensureSeeded(dao: WaveDao) {
        dao.upsertPlaylist(
            PlaylistEntity(
                id = LIKED_SONGS_PLAYLIST_ID,
                name = "Liked Songs",
                isLikedSongs = true,
                createdAt = 1L
            )
        )

        val existing = dao.getTrackById(demoTracks.first().id)
        if (existing == null) {
            dao.upsertTracks(demoTracks.map { it.toEntity() })
            val chillPlaylistId = "seed_playlist_night_drive"
            dao.upsertPlaylist(
                PlaylistEntity(
                    id = chillPlaylistId,
                    name = "Night Drive Essentials",
                    isLikedSongs = false,
                    createdAt = System.currentTimeMillis() - 10_000L
                )
            )
            demoTracks.forEachIndexed { idx, track ->
                dao.insertPlaylistTrack(
                    PlaylistTrackCrossRef(
                        playlistId = chillPlaylistId,
                        trackId = track.id,
                        position = idx
                    )
                )
                if (idx < 2) {
                    dao.insertPlaylistTrack(
                        PlaylistTrackCrossRef(
                            playlistId = LIKED_SONGS_PLAYLIST_ID,
                            trackId = track.id,
                            position = idx
                        )
                    )
                }
                dao.upsertPlayHistory(
                    PlayHistoryEntity(
                        trackId = track.id,
                        playedAt = System.currentTimeMillis() - (idx * 300_000L),
                        playCount = 3 - idx.coerceAtMost(2)
                    )
                )
            }
            dao.upsertRecentSearch(RecentSearchEntity("Electronic", System.currentTimeMillis() - 1000L))
            dao.upsertRecentSearch(RecentSearchEntity("Ambient", System.currentTimeMillis() - 2000L))
            dao.upsertRecentSearch(RecentSearchEntity("Lo-Fi", System.currentTimeMillis() - 3000L))
        }
    }
}
