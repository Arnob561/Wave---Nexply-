package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.WaveAppContainer
import com.example.model.AlbumSummary
import com.example.model.AppSettings
import com.example.model.ArtistSummary
import com.example.model.AudioQuality
import com.example.model.PlayerStyle
import com.example.model.ThemeAccent
import com.example.model.Track
import com.example.model.TrackSource
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArtistDetailUiState(
    val artist: ArtistSummary? = null,
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = true,
    val isFollowing: Boolean = false
)

data class AlbumDetailUiState(
    val album: AlbumSummary? = null,
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = true
)

class DetailAndProfileViewModel(private val container: WaveAppContainer) : ViewModel() {

    private val repository = container.musicRepository
    private val prefs = container.userPreferences
    private val downloadManager = container.downloadManager

    val profile: StateFlow<UserProfile> = prefs.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val totalListeningTimeMs: StateFlow<Long> = prefs.listeningTimeMsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 4_320_000L)

    private val _artistState = MutableStateFlow(ArtistDetailUiState())
    val artistState: StateFlow<ArtistDetailUiState> = _artistState.asStateFlow()

    private val _albumState = MutableStateFlow(AlbumDetailUiState())
    val albumState: StateFlow<AlbumDetailUiState> = _albumState.asStateFlow()

    fun loadArtist(
        artistId: String,
        artistName: String,
        artworkUrl: String,
        source: TrackSource,
        monthlyListeners: Long = 0L
    ) {
        val summary = ArtistSummary(
            id = artistId,
            name = artistName,
            artworkUrl = artworkUrl,
            source = source,
            monthlyListeners = if (monthlyListeners > 0L) monthlyListeners else 348_210L
        )
        _artistState.value = ArtistDetailUiState(artist = summary, isLoading = true)
        viewModelScope.launch {
            val tracks = repository.getArtistTracks(artistId, artistName, source)
            val resolvedArt = artworkUrl.ifBlank { tracks.firstOrNull { it.artworkUrl.isNotBlank() }?.artworkUrl.orEmpty() }
            _artistState.update {
                it.copy(
                    artist = summary.copy(artworkUrl = resolvedArt),
                    tracks = tracks,
                    isLoading = false
                )
            }
        }
    }

    fun toggleFollowArtist(artist: ArtistSummary, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val followed = repository.toggleFollowArtist(artist)
            onResult(followed)
        }
    }

    fun loadAlbum(album: AlbumSummary) {
        _albumState.value = AlbumDetailUiState(album = album, isLoading = true)
        viewModelScope.launch {
            val tracks = repository.getAlbumTracks(album.id, album.source)
            _albumState.update { it.copy(tracks = tracks, isLoading = false) }
        }
    }

    // Profile & Settings mutations
    fun updateProfile(displayName: String, bio: String, onDone: (Boolean, String) -> Unit) {
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            onDone(false, "Display name must be at least 2 characters.")
            return
        }
        viewModelScope.launch {
            prefs.updateProfile(cleanName, bio)
            onDone(true, "Profile updated")
        }
    }

    fun updateAvatarPath(path: String?) {
        viewModelScope.launch { prefs.updateAvatarPath(path) }
    }

    fun updateBannerPath(path: String?) {
        viewModelScope.launch { prefs.updateBannerPath(path) }
    }

    fun setPlayerStyle(style: PlayerStyle) {
        viewModelScope.launch { prefs.setPlayerStyle(style) }
    }

    fun setThemeAccent(accent: ThemeAccent) {
        viewModelScope.launch { prefs.setThemeAccent(accent) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch { prefs.setAudioQuality(quality) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { prefs.setWifiOnlyDownloads(enabled) }
    }

    fun clearCache(onCleared: (Long) -> Unit) {
        viewModelScope.launch {
            val freed = downloadManager.clearTempAndImageCache()
            onCleared(freed)
        }
    }

    companion object {
        fun factory(container: WaveAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DetailAndProfileViewModel(container) as T
                }
            }
    }
}
