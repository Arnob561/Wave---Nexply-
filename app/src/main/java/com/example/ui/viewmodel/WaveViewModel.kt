package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.WaveAppContainer
import com.example.data.local.SeedData
import com.example.model.AppSettings
import com.example.model.ArtworkPalette
import com.example.model.DownloadedTrack
import com.example.model.GenreCardItem
import com.example.model.MadeForYouMix
import com.example.model.PlaybackUiState
import com.example.model.Playlist
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val popularTracks: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList(),
    val madeForYouMixes: List<MadeForYouMix> = emptyList(),
    val genres: List<GenreCardItem> = listOf(
        GenreCardItem("Electronic"),
        GenreCardItem("Techno"),
        GenreCardItem("Indie"),
        GenreCardItem("Ambient"),
        GenreCardItem("Lo-Fi"),
        GenreCardItem("Hip-Hop")
    ),
    val selectedHomeChip: String = "Popular",
    val selectedGenreTracks: List<Track> = emptyList(),
    val activeGenre: String? = null
)

class WaveViewModel(private val container: WaveAppContainer) : ViewModel() {

    private val repository = container.musicRepository
    private val playback = container.playbackController
    private val downloadManager = container.downloadManager
    private val prefs = container.userPreferences

    val playbackState: StateFlow<PlaybackUiState> = playback.uiState
    val artworkPalette: StateFlow<ArtworkPalette> = playback.artworkPalette
    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val playlists: StateFlow<List<Playlist>> = repository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedTrackIds: StateFlow<Set<String>> = repository.likedTrackIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentlyPlayed: StateFlow<List<Track>> = repository.recentlyPlayedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localTracks: StateFlow<List<Track>> = repository.localTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTracks: StateFlow<List<DownloadedTrack>> = downloadManager.downloadedTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTrackIds: StateFlow<Set<String>> = downloadManager.downloadedTrackIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val downloadProgress: StateFlow<Map<String, Float>> = downloadManager.activeProgress

    val totalDownloadBytes: StateFlow<Long> = downloadedTracks
        .map { list -> list.sumOf { it.fileSizeBytes } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val followedArtistIds: StateFlow<Set<String>> = repository.followedArtistIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        refreshHome()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true) }
            repository.ensureSeeded()
            val popular = repository.getPopularTracks()
            val releases = repository.getNewReleases()
            val mixes = repository.buildMadeForYouMixes(popular)
            _homeState.update {
                it.copy(
                    isLoading = false,
                    popularTracks = popular,
                    newReleases = releases,
                    madeForYouMixes = mixes
                )
            }
        }
    }

    fun selectHomeChip(chip: String) {
        _homeState.update { it.copy(selectedHomeChip = chip) }
    }

    fun openGenre(genre: String) {
        viewModelScope.launch {
            _homeState.update { it.copy(activeGenre = genre, selectedGenreTracks = emptyList()) }
            val tracks = repository.getByGenre(genre)
            _homeState.update { it.copy(selectedGenreTracks = tracks) }
        }
    }

    fun closeGenre() {
        _homeState.update { it.copy(activeGenre = null, selectedGenreTracks = emptyList()) }
    }

    // Playback actions
    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        playback.playTrack(track, queue)
    }

    fun shuffleAndPlay(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        playback.playTrack(shuffled.first(), shuffled)
    }

    fun togglePlayPause() = playback.togglePlayPause()
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()
    fun seekTo(ms: Long) = playback.seekTo(ms)
    fun seekBy(deltaMs: Long) = playback.seekBy(deltaMs)
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun setVolume(volume: Float) = playback.setVolume(volume)
    fun moveQueueItem(from: Int, to: Int) = playback.moveQueueItem(from, to)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun clearPlaybackError() = playback.clearError()

    fun playNext(track: Track) {
        playback.playNext(track)
        emitToast("Playing \"${track.title}\" next")
    }

    fun addToQueue(track: Track) {
        playback.addToQueue(track)
        emitToast("Added \"${track.title}\" to queue")
    }

    // Likes & Playlists
    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val liked = repository.toggleLike(track)
            emitToast(if (liked) "Added to Liked Songs" else "Removed from Liked Songs")
        }
    }

    fun createPlaylist(name: String, customCoverPath: String? = null) {
        val clean = name.trim()
        if (clean.isBlank()) {
            emitToast("Playlist name cannot be empty")
            return
        }
        viewModelScope.launch {
            repository.createPlaylist(clean, customCoverPath)
            emitToast("Created playlist \"$clean\"")
        }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) {
            emitToast("Playlist name cannot be empty")
            return
        }
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, clean)
            emitToast("Playlist renamed")
        }
    }

    fun updatePlaylistCover(playlistId: String, coverPath: String?) {
        viewModelScope.launch {
            repository.updatePlaylistCover(playlistId, coverPath)
            emitToast("Updated playlist cover")
        }
    }

    fun deletePlaylist(playlistId: String) {
        if (playlistId == SeedData.LIKED_SONGS_PLAYLIST_ID) return
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            emitToast("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            val plName = playlists.first().firstOrNull { it.id == playlistId }?.name ?: "Playlist"
            emitToast("Added to $plName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            emitToast("Removed from playlist")
        }
    }

    fun reorderPlaylistTracks(playlistId: String, from: Int, to: Int) {
        val pl = playlists.value.firstOrNull { it.id == playlistId } ?: return
        val list = pl.tracks.toMutableList()
        if (from !in list.indices || to !in list.indices || from == to) return
        val moved = list.removeAt(from)
        list.add(to, moved)
        viewModelScope.launch {
            repository.reorderPlaylistTracks(playlistId, list.map { it.id })
        }
    }

    // Downloads
    fun downloadTrack(track: Track) {
        if (track.isPreview || track.source == TrackSource.ITUNES || !track.isDownloadable) {
            emitToast("30-second iTunes previews cannot be downloaded offline.")
            return
        }
        viewModelScope.launch {
            emitToast("Downloading \"${track.title}\"...")
            val result = downloadManager.downloadTrack(track)
            if (result.isSuccess) {
                emitToast("Downloaded \"${track.title}\" for offline playback")
            } else {
                emitToast(result.exceptionOrNull()?.localizedMessage ?: "Download failed")
            }
        }
    }

    fun deleteDownload(trackId: String) {
        viewModelScope.launch {
            downloadManager.deleteDownload(trackId)
            emitToast("Removed offline download")
        }
    }

    fun deleteAllDownloads() {
        viewModelScope.launch {
            downloadManager.deleteAllDownloads()
            emitToast("Cleared all offline downloads")
        }
    }

    // Local audio import
    fun importLocalAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = repository.importLocalAudio(uris)
            if (imported.isNotEmpty()) {
                emitToast("Imported ${imported.size} local track(s) to Library")
            } else {
                emitToast("Could not import selected audio file(s)")
            }
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    companion object {
        fun factory(container: WaveAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WaveViewModel(container) as T
                }
            }
    }
}
