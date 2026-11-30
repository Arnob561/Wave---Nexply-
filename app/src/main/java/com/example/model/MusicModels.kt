package com.example.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class TrackSource(val badgeLabel: String, val providerName: String) {
    JAMENDO("Full", "Jamendo"),
    AUDIUS("Full", "Audius"),
    ITUNES("Preview", "iTunes"),
    LOCAL("Local", "Device")
}

@Serializable
enum class PlayerStyle(val title: String, val subtitle: String) {
    APPLE("Apple Style", "Minimalist artwork glow & clean transport"),
    ANDROID("Android Style", "Material You dynamic tint & wavy slider")
}

@Serializable
enum class ThemeAccent(val displayName: String) {
    MONOCHROME("Monochrome"),
    AMBER("Warm Amber"),
    SAGE("Mint Sage"),
    LAVENDER("Soft Lavender")
}

@Serializable
enum class AudioQuality(val label: String, val detail: String) {
    STANDARD("Standard", "128 kbps • Data saver"),
    HIGH("High", "320 kbps • Balanced"),
    LOSSLESS("Lossless Priority", "Best available source")
}

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists")
}

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val genre: String = "Electronic",
    val durationMs: Long = 0L,
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val downloadUrl: String? = null,
    val source: TrackSource = TrackSource.AUDIUS,
    val isDownloadable: Boolean = false,
    val isPreview: Boolean = false,
    val artistId: String = "",
    val albumId: String = "",
    val releaseDate: String = "",
    val playCount: Long = 0L,
    val lyrics: String? = null,
    val localFilePath: String? = null
)

@Serializable
data class ArtistSummary(
    val id: String,
    val name: String,
    val artworkUrl: String,
    val source: TrackSource,
    val monthlyListeners: Long = 0L,
    val followerCount: Long = 0L,
    val genre: String = "Music"
)

@Serializable
data class AlbumSummary(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String = "",
    val artworkUrl: String,
    val source: TrackSource,
    val releaseYear: String = "",
    val trackCount: Int = 0
)

data class Playlist(
    val id: String,
    val name: String,
    val isLikedSongs: Boolean = false,
    val customCoverPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val tracks: List<Track> = emptyList()
) {
    val coverArtworks: List<String>
        get() = tracks.mapNotNull { it.artworkUrl.takeIf { url -> url.isNotBlank() } }
            .distinct()
            .take(4)

    val totalDurationMs: Long
        get() = tracks.sumOf { it.durationMs }
}

data class DownloadedTrack(
    val track: Track,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long
)

data class UserProfile(
    val displayName: String = "Alex Rivera",
    val bio: String = "Late-night listener • Electronic, Indie & Ambient",
    val avatarPath: String? = null,
    val bannerPath: String? = null
)

data class AppSettings(
    val playerStyle: PlayerStyle = PlayerStyle.APPLE,
    val themeAccent: ThemeAccent = ThemeAccent.MONOCHROME,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val wifiOnlyDownloads: Boolean = true
)

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val volume: Float = 0.85f,
    val errorMessage: String? = null
)

data class ArtworkPalette(
    val dominant: Color = Color(0xFF282B30),
    val vibrant: Color = Color(0xFF545B66),
    val muted: Color = Color(0xFF1F2126)
)

data class MadeForYouMix(
    val id: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>
)

data class GenreCardItem(
    val genre: String,
    val subtitle: String = "Your mix adapts to:"
)

data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val providerErrors: List<String> = emptyList()
)
