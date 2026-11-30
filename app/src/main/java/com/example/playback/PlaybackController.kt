package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WaveDao
import com.example.data.repository.ArtworkColorExtractor
import com.example.data.repository.MusicRepository
import com.example.model.ArtworkPalette
import com.example.model.PlaybackUiState
import com.example.model.RepeatMode
import com.example.model.Track
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PlaybackController(
    private val context: Context,
    private val dao: WaveDao,
    private val repository: MusicRepository,
    private val prefs: UserPreferencesRepository,
    private val colorExtractor: ArtworkColorExtractor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _artworkPalette = MutableStateFlow(ArtworkPalette())
    val artworkPalette: StateFlow<ArtworkPalette> = _artworkPalette.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var lastSavedTickMs = 0L
    private var pendingAction: (() -> Unit)? = null

    init {
        connectController()
        scope.launch {
            restoreLastSession()
        }
    }

    private fun connectController() {
        val sessionToken = SessionToken(context, ComponentName(context, WavePlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                attachPlayerListener(controller)
                controller.volume = _uiState.value.volume
                pendingAction?.invoke()
                pendingAction = null
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Audio service unavailable: ${e.localizedMessage}") }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun attachPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startPositionTicker() else stopPositionTicker()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val dur = controller.duration.takeIf { it > 0 } ?: _uiState.value.currentTrack?.durationMs ?: 0L
                _uiState.update {
                    it.copy(
                        isBuffering = buffering,
                        durationMs = dur
                    )
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = controller.currentMediaItemIndex
                val queue = _uiState.value.queue
                val track = queue.getOrNull(idx)
                if (track != null) {
                    _uiState.update {
                        it.copy(
                            currentTrack = track,
                            currentIndex = idx,
                            durationMs = track.durationMs,
                            positionMs = 0L,
                            errorMessage = null
                        )
                    }
                    onTrackBecameActive(track)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "Unable to play this track (${error.errorCodeName})."
                    )
                }
            }
        })
    }

    private suspend fun restoreLastSession() {
        val snapshot = prefs.getSnapshotOnce()
        val restoredQueue = if (snapshot.queueTrackIds.isNotEmpty()) {
            repository.getTracksByIds(snapshot.queueTrackIds)
        } else emptyList()

        val restoredTrack = snapshot.trackId?.let { id ->
            restoredQueue.firstOrNull { it.id == id } ?: repository.getTrackById(id)
        } ?: restoredQueue.firstOrNull()

        val idx = if (restoredTrack != null) {
            restoredQueue.indexOfFirst { it.id == restoredTrack.id }.coerceAtLeast(0)
        } else -1

        _uiState.update {
            it.copy(
                currentTrack = restoredTrack,
                queue = if (restoredQueue.isNotEmpty()) restoredQueue else listOfNotNull(restoredTrack),
                currentIndex = idx,
                positionMs = snapshot.positionMs,
                durationMs = restoredTrack?.durationMs ?: 0L,
                shuffleEnabled = snapshot.shuffleEnabled,
                repeatMode = snapshot.repeatMode,
                volume = snapshot.volume
            )
        }

        if (restoredTrack != null) {
            updatePaletteForTrack(restoredTrack)
        }
    }

    fun playTrack(track: Track, newQueue: List<Track> = listOf(track)) {
        val cleanQueue = newQueue.ifEmpty { listOf(track) }.distinctBy { it.id }
        val startIndex = cleanQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        scope.launch {
            repository.cacheTrack(track)
            if (cleanQueue.size > 1) {
                cleanQueue.forEach { repository.cacheTrack(it) }
            }
            val startAtPosition = if (_uiState.value.currentTrack?.id == track.id && mediaController?.mediaItemCount == 0) {
                _uiState.value.positionMs
            } else 0L

            _uiState.update {
                it.copy(
                    currentTrack = track,
                    queue = cleanQueue,
                    currentIndex = startIndex,
                    positionMs = startAtPosition,
                    durationMs = track.durationMs,
                    errorMessage = null
                )
            }
            onTrackBecameActive(track)

            val execute: () -> Unit = {
                scope.launch {
                    val controller = mediaController ?: return@launch
                    val mediaItems = withContext(Dispatchers.IO) {
                        cleanQueue.map { buildMediaItem(it) }
                    }
                    controller.setMediaItems(mediaItems, startIndex, startAtPosition)
                    controller.shuffleModeEnabled = _uiState.value.shuffleEnabled
                    controller.repeatMode = mapRepeatMode(_uiState.value.repeatMode)
                    controller.volume = _uiState.value.volume
                    controller.prepare()
                    controller.play()
                }
            }

            if (mediaController != null) execute() else {
                pendingAction = execute
                connectController()
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController
        val current = _uiState.value.currentTrack
        if (controller == null || (controller.mediaItemCount == 0 && current != null)) {
            if (current != null) {
                playTrack(current, _uiState.value.queue.ifEmpty { listOf(current) })
            }
            return
        }
        if (controller.isPlaying) {
            controller.pause()
            persistCurrentState()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun skipNext() {
        val controller = mediaController
        if (controller != null && controller.mediaItemCount > 0) {
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.play()
            } else if (_uiState.value.queue.isNotEmpty()) {
                controller.seekToDefaultPosition(0)
                controller.play()
            }
        } else {
            val state = _uiState.value
            if (state.queue.isNotEmpty()) {
                val nextIdx = (state.currentIndex + 1) % state.queue.size
                playTrack(state.queue[nextIdx], state.queue)
            }
        }
    }

    fun skipPrevious() {
        val controller = mediaController
        if (controller != null && controller.mediaItemCount > 0) {
            if (controller.currentPosition > 3500L) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
                controller.play()
            } else {
                controller.seekTo(0L)
            }
        } else {
            val state = _uiState.value
            if (state.queue.isNotEmpty()) {
                val prevIdx = if (state.currentIndex > 0) state.currentIndex - 1 else state.queue.lastIndex
                playTrack(state.queue[prevIdx], state.queue)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(1L))
        _uiState.update { it.copy(positionMs = clamped) }
        mediaController?.seekTo(clamped)
        persistCurrentState()
    }

    fun seekBy(deltaMs: Long) {
        val current = mediaController?.currentPosition ?: _uiState.value.positionMs
        seekTo(current + deltaMs)
    }

    fun playNext(track: Track) {
        scope.launch {
            repository.cacheTrack(track)
            val state = _uiState.value
            if (state.currentTrack == null) {
                playTrack(track, listOf(track))
                return@launch
            }
            val currentIdx = state.currentIndex.coerceAtLeast(0)
            val updated = state.queue.toMutableList()
            val existingIdx = updated.indexOfFirst { it.id == track.id }
            val insertTarget = if (existingIdx in 0 until currentIdx) {
                updated.removeAt(existingIdx)
                currentIdx
            } else {
                if (existingIdx > currentIdx) updated.removeAt(existingIdx)
                (currentIdx + 1).coerceAtMost(updated.size)
            }
            if (existingIdx != currentIdx) {
                updated.add(insertTarget, track)
                val item = withContext(Dispatchers.IO) { buildMediaItem(track) }
                mediaController?.let { ctrl ->
                    if (existingIdx >= 0 && existingIdx != currentIdx) {
                        ctrl.removeMediaItem(existingIdx)
                    }
                    ctrl.addMediaItem(insertTarget.coerceAtMost(ctrl.mediaItemCount), item)
                }
                _uiState.update { it.copy(queue = updated) }
                persistCurrentState()
            }
        }
    }

    fun addToQueue(track: Track) {
        scope.launch {
            repository.cacheTrack(track)
            val state = _uiState.value
            if (state.currentTrack == null) {
                playTrack(track, listOf(track))
                return@launch
            }
            if (state.queue.any { it.id == track.id }) return@launch
            val updated = state.queue + track
            val item = withContext(Dispatchers.IO) { buildMediaItem(track) }
            mediaController?.addMediaItem(item)
            _uiState.update { it.copy(queue = updated) }
            persistCurrentState()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val state = _uiState.value
        val list = state.queue.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)

        val newCurrentIndex = list.indexOfFirst { it.id == state.currentTrack?.id }
        mediaController?.let { ctrl ->
            if (fromIndex < ctrl.mediaItemCount && toIndex < ctrl.mediaItemCount) {
                ctrl.moveMediaItem(fromIndex, toIndex)
            }
        }
        _uiState.update { it.copy(queue = list, currentIndex = newCurrentIndex) }
        persistCurrentState()
    }

    fun removeFromQueue(index: Int) {
        val state = _uiState.value
        if (index !in state.queue.indices) return
        if (index == state.currentIndex && state.queue.size == 1) return

        val list = state.queue.toMutableList()
        list.removeAt(index)
        val newIdx = list.indexOfFirst { it.id == state.currentTrack?.id }
        mediaController?.let { ctrl ->
            if (index < ctrl.mediaItemCount) {
                ctrl.removeMediaItem(index)
            }
        }
        _uiState.update { it.copy(queue = list, currentIndex = newIdx) }
        persistCurrentState()
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleEnabled = next) }
        persistCurrentState()
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        mediaController?.repeatMode = mapRepeatMode(next)
        _uiState.update { it.copy(repeatMode = next) }
        persistCurrentState()
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        mediaController?.volume = clamped
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (clamped * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        _uiState.update { it.copy(volume = clamped) }
        persistCurrentState()
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun onTrackBecameActive(track: Track) {
        scope.launch {
            repository.recordPlay(track)
            updatePaletteForTrack(track)
            persistCurrentState()
        }
    }

    private fun updatePaletteForTrack(track: Track) {
        scope.launch {
            val palette = colorExtractor.extract(track.artworkUrl)
            _artworkPalette.value = palette
        }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            lastSavedTickMs = System.currentTimeMillis()
            while (isActive) {
                val ctrl = mediaController
                if (ctrl != null && ctrl.isPlaying) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0 } ?: _uiState.value.durationMs
                    _uiState.update {
                        it.copy(positionMs = pos, durationMs = dur)
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastSavedTickMs >= 3000L) {
                        val delta = now - lastSavedTickMs
                        lastSavedTickMs = now
                        prefs.addListeningTime(delta)
                        persistCurrentState()
                    }
                }
                delay(350L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun persistCurrentState() {
        val state = _uiState.value
        scope.launch {
            prefs.savePlaybackState(
                trackId = state.currentTrack?.id,
                positionMs = state.positionMs,
                queueTrackIds = state.queue.map { it.id },
                shuffleEnabled = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                volume = state.volume
            )
        }
    }

    private suspend fun buildMediaItem(track: Track): MediaItem {
        val downloaded = dao.getDownloadByTrackId(track.id)
        val offlineFile = downloaded?.localFilePath?.let { File(it) }?.takeIf { it.exists() }
            ?: track.localFilePath?.let { File(it) }?.takeIf { it.exists() }

        val uri = if (offlineFile != null) {
            Uri.fromFile(offlineFile)
        } else {
            Uri.parse(track.streamUrl)
        }

        val artUri = track.artworkUrl.takeIf { it.isNotBlank() }?.let { art ->
            if (art.startsWith("/")) Uri.fromFile(File(art)) else Uri.parse(art)
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album.ifBlank { track.source.providerName })
            .setArtworkUri(artUri)
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun mapRepeatMode(mode: RepeatMode): Int = when (mode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }
}
