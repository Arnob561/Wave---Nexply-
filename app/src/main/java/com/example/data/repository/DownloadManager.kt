package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WaveDao
import com.example.data.local.toEntity
import com.example.model.DownloadedTrack
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class DownloadManager(
    private val context: Context,
    private val dao: WaveDao,
    private val okHttpClient: OkHttpClient,
    private val prefs: UserPreferencesRepository
) {
    private val _activeProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeProgress: StateFlow<Map<String, Float>> = _activeProgress.asStateFlow()

    val downloadedTracksFlow: Flow<List<DownloadedTrack>> =
        dao.observeDownloadedTracks().map { rows ->
            rows.mapNotNull { row ->
                val file = File(row.localFilePath)
                if (!file.exists()) null
                else DownloadedTrack(
                    track = Track(
                        id = row.trackId,
                        title = row.title,
                        artist = row.artist,
                        album = row.album,
                        genre = row.genre,
                        durationMs = row.durationMs,
                        artworkUrl = row.artworkUrl,
                        streamUrl = row.streamUrl,
                        downloadUrl = row.downloadUrl,
                        source = runCatching { TrackSource.valueOf(row.source) }.getOrDefault(TrackSource.AUDIUS),
                        isDownloadable = row.isDownloadable,
                        isPreview = row.isPreview,
                        artistId = row.artistId,
                        albumId = row.albumId,
                        releaseDate = row.releaseDate,
                        playCount = row.playCount,
                        lyrics = row.lyrics,
                        localFilePath = row.localFilePath
                    ),
                    localFilePath = row.localFilePath,
                    fileSizeBytes = row.fileSizeBytes,
                    downloadedAt = row.downloadedAt
                )
            }
        }

    val downloadedTrackIdsFlow: Flow<Set<String>> =
        downloadedTracksFlow.map { list -> list.map { it.track.id }.toSet() }

    suspend fun downloadTrack(track: Track): Result<DownloadedTrack> = withContext(Dispatchers.IO) {
        if (track.isPreview || track.source == TrackSource.ITUNES || !track.isDownloadable) {
            return@withContext Result.failure(
                IllegalStateException("30-second iTunes previews cannot be downloaded offline. Try Jamendo, Audius, or Local tracks.")
            )
        }

        if (track.source == TrackSource.LOCAL && !track.localFilePath.isNullOrBlank()) {
            val existingLocal = File(track.localFilePath)
            if (existingLocal.exists()) {
                dao.upsertTrack(track.toEntity())
                val entity = DownloadedTrackEntity(
                    trackId = track.id,
                    localFilePath = existingLocal.absolutePath,
                    fileSizeBytes = existingLocal.length()
                )
                dao.upsertDownload(entity)
                return@withContext Result.success(
                    DownloadedTrack(
                        track = track,
                        localFilePath = existingLocal.absolutePath,
                        fileSizeBytes = existingLocal.length(),
                        downloadedAt = entity.downloadedAt
                    )
                )
            }
        }

        val settings = prefs.settingsFlow.first()
        if (settings.wifiOnlyDownloads && !isOnUnmeteredWifi()) {
            return@withContext Result.failure(
                IllegalStateException("Wi-Fi only downloads is enabled in Settings. Connect to Wi-Fi or disable the toggle.")
            )
        }

        val url = track.downloadUrl?.takeIf { it.isNotBlank() } ?: track.streamUrl
        if (url.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No downloadable audio URL available."))
        }

        _activeProgress.update { it + (track.id to 0.02f) }

        try {
            val dir = File(context.filesDir, "offline_audio").apply { mkdirs() }
            val destFile = File(dir, "${track.id}.mp3")
            val tempFile = File(dir, "${track.id}.tmp")

            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("Empty response body")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead
                            val progress = if (totalBytes > 0) {
                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.98f)
                            } else {
                                0.5f
                            }
                            _activeProgress.update { it + (track.id to progress) }
                        }
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            val sizeBytes = destFile.length()
            val updatedTrack = track.copy(localFilePath = destFile.absolutePath)
            dao.upsertTrack(updatedTrack.toEntity())
            val entity = DownloadedTrackEntity(
                trackId = track.id,
                localFilePath = destFile.absolutePath,
                fileSizeBytes = sizeBytes
            )
            dao.upsertDownload(entity)

            _activeProgress.update { it - track.id }
            Result.success(
                DownloadedTrack(
                    track = updatedTrack,
                    localFilePath = destFile.absolutePath,
                    fileSizeBytes = sizeBytes,
                    downloadedAt = entity.downloadedAt
                )
            )
        } catch (e: Exception) {
            _activeProgress.update { it - track.id }
            Result.failure(e)
        }
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getDownloadByTrackId(trackId)
        if (existing != null) {
            val file = File(existing.localFilePath)
            // Keep source file if it belongs to local_audio unless explicitly deleted from offline
            if (file.exists() && file.parentFile?.name == "offline_audio") {
                file.delete()
            }
            dao.deleteDownload(trackId)
        }
    }

    suspend fun deleteAllDownloads() = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "offline_audio")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
        dao.deleteAllDownloads()
    }

    suspend fun clearTempAndImageCache(): Long = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir
        val freed = calculateDirSize(cacheDir)
        cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        freed
    }

    private fun calculateDirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        var size = 0L
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) calculateDirSize(file) else file.length()
        }
        return size
    }

    private fun isOnUnmeteredWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
