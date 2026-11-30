package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DownloadedTrack
import com.example.model.PlaybackUiState
import com.example.model.Playlist
import com.example.model.Track
import com.example.ui.components.PlaylistCard
import com.example.ui.components.TrackRow
import com.example.ui.components.formatBytes
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveDanger
import com.example.ui.theme.WaveSuccess
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary

@Composable
fun LibraryScreen(
    playlists: List<Playlist>,
    downloadedTracks: List<DownloadedTrack>,
    totalDownloadBytes: Long,
    localTracks: List<Track>,
    playbackState: PlaybackUiState,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    onPlaylistClick: (Playlist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onImportLocalClick: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onDeleteAllDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    val likedPlaylist = playlists.firstOrNull { it.isLikedSongs }
    val otherPlaylists = playlists.filter { !it.isLikedSongs }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("library_screen"),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Library", style = MaterialTheme.typography.headlineLarge, color = WaveTextPrimary)
                    Text(
                        text = "${playlists.size} playlists • ${downloadedTracks.size} offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = WaveTextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onImportLocalClick,
                        shape = RoundedCornerShape(50),
                        color = WaveCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, WaveBorder),
                        modifier = Modifier.testTag("library_import_local")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FolderOpen, null, tint = WaveTextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import", style = MaterialTheme.typography.labelLarge, color = WaveTextPrimary)
                        }
                    }
                    Surface(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        contentColor = Color.Black,
                        modifier = Modifier.testTag("library_create_playlist")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Playlist", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Liked Songs Hero Card
        likedPlaylist?.let { liked ->
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF282832), Color(0xFF17171C))
                            )
                        )
                        .border(1.dp, WaveBorder, RoundedCornerShape(22.dp))
                        .clickable { onPlaylistClick(liked) }
                        .padding(16.dp)
                        .testTag("liked_songs_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Favorite, "Liked Songs", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Liked Songs", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = WaveTextPrimary)
                        Text("${liked.tracks.size} saved tracks", style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                    }
                }
            }
        }

        // Playlists 2-col grid
        item {
            Spacer(modifier = Modifier.height(14.dp))
            SectionHeader(title = "Playlists")
        }
        if (otherPlaylists.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(WaveCard)
                        .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text("Tap '+ Playlist' to create your first mix.", style = MaterialTheme.typography.bodyMedium, color = WaveTextSecondary)
                }
            }
        } else {
            items(otherPlaylists.chunked(2)) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            onClick = { onPlaylistClick(playlist) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Offline Downloads Section
        item {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DownloadDone, null, tint = WaveSuccess, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Downloads", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = WaveTextPrimary)
                        Text(
                            text = "${formatBytes(totalDownloadBytes)} used • ${downloadedTracks.size} tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = WaveTextSecondary
                        )
                    }
                }
                if (downloadedTracks.isNotEmpty()) {
                    TextButton(onClick = { showDeleteAllConfirm = true }) {
                        Text("Delete All", color = WaveDanger)
                    }
                }
            }
        }

        if (downloadedTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(WaveCard)
                        .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "No offline tracks yet. Full tracks from Jamendo, Audius, or your device can be downloaded for internet-free listening.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WaveTextSecondary
                    )
                }
            }
        } else {
            val tracksList = downloadedTracks.map { it.track }
            items(downloadedTracks, key = { "dl_${it.track.id}" }) { dl ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        TrackRow(
                            track = dl.track,
                            isCurrent = playbackState.currentTrack?.id == dl.track.id,
                            isDownloaded = true,
                            onClick = { onPlayTrack(dl.track, tracksList) },
                            onMoreClick = { onMoreTrackClick(dl.track) },
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                    IconButton(onClick = { onDeleteDownload(dl.track.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete download", tint = WaveTextMuted)
                    }
                }
            }
        }

        // Local Device Files Section
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SectionHeader(title = "Local Audio Files (${localTracks.size})")
        }
        if (localTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(WaveCard)
                        .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
                        .clickable(onClick = onImportLocalClick)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Tap Import above to add MP3, M4A, WAV, or FLAC audio files from your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WaveTextSecondary
                    )
                }
            }
        } else {
            items(localTracks, key = { "loc_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isDownloaded = track.id in downloadedIds,
                    downloadProgress = downloadProgress[track.id],
                    onClick = { onPlayTrack(track, localTracks) },
                    onMoreClick = { onMoreTrackClick(track) },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            containerColor = WaveCard,
            title = { Text("Delete All Downloads?", color = WaveTextPrimary) },
            text = {
                Text(
                    "This will remove ${downloadedTracks.size} offline track(s) (${formatBytes(totalDownloadBytes)}) from device storage.",
                    color = WaveTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllDownloads()
                        showDeleteAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WaveDanger, contentColor = Color.Black)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteAllConfirm = false }) {
                    Text("Cancel", color = WaveTextPrimary)
                }
            }
        )
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WaveCard,
        title = { Text("New Playlist", color = WaveTextPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = WaveDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Enter at least 2 characters"
                    } else {
                        onConfirm(name.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                modifier = Modifier.testTag("confirm_create_playlist")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = WaveTextPrimary)
            }
        }
    )
}
