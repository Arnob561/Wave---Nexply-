package com.example.data.provider

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class LocalMusicProvider(private val context: Context) {

    suspend fun importAudioUris(uris: List<Uri>): List<Track> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri -> importSingleUri(uri) }
    }

    private fun importSingleUri(uri: Uri): Track? {
        return try {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI; copy audio locally so it remains playable offline
            }

            val displayName = resolveDisplayName(uri)
            val ext = displayName.substringAfterLast('.', "mp3").lowercase()
                .takeIf { it in setOf("mp3", "m4a", "wav", "flac", "aac", "ogg") } ?: "mp3"

            val localAudioDir = File(context.filesDir, "local_audio").apply { mkdirs() }
            val trackId = "local_${UUID.randomUUID().toString().take(12)}"
            val targetAudioFile = File(localAudioDir, "$trackId.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetAudioFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            val retriever = MediaMetadataRetriever()
            var title = displayName.substringBeforeLast('.')
            var artist = "Local Artist"
            var album = "Device Library"
            var durationMs = 0L
            var artPath = ""

            try {
                retriever.setDataSource(targetAudioFile.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { durationMs = it }

                val embeddedPic = retriever.embeddedPicture
                if (embeddedPic != null && embeddedPic.isNotEmpty()) {
                    val artDir = File(context.filesDir, "local_art").apply { mkdirs() }
                    val artFile = File(artDir, "$trackId.jpg")
                    artFile.writeBytes(embeddedPic)
                    artPath = artFile.absolutePath
                }
            } catch (_: Exception) {
                // Use fallback filename metadata
            } finally {
                retriever.release()
            }

            val fileUri = Uri.fromFile(targetAudioFile).toString()
            Track(
                id = trackId,
                title = title,
                artist = artist,
                album = album,
                genre = "Local",
                durationMs = durationMs,
                artworkUrl = artPath,
                streamUrl = fileUri,
                downloadUrl = fileUri,
                source = TrackSource.LOCAL,
                isDownloadable = true,
                isPreview = false,
                artistId = "local_artist_${artist.lowercase().replace(" ", "_")}",
                localFilePath = targetAudioFile.absolutePath
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        var name = "Audio Track.mp3"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.let { name = it }
                    }
                }
            }
        return name
    }
}
