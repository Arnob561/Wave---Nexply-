package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.ArtistSummary
import com.example.model.PlaybackUiState
import com.example.model.Playlist
import com.example.model.Track
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.PlaylistCoverGrid
import com.example.ui.components.ShimmerTrackSkeleton
import com.example.ui.components.TrackRow
import com.example.ui.components.WaveArtwork
import com.example.ui.components.formatCount
import com.example.ui.components.formatMinutesSummary
import com.example.ui.theme.WaveBgTop
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveDanger
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary
import com.example.ui.viewmodel.AlbumDetailUiState
import com.example.ui.viewmodel.ArtistDetailUiState

@Composable
fun ArtistDetailScreen(
    uiState: ArtistDetailUiState,
    isFollowing: Boolean,
    likedTrackIds: Set<String>,
    playbackState: PlaybackUiState,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    onBack: () -> Unit,
    onShareArtist: (ArtistSummary) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFollow: (ArtistSummary) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val artist = uiState.artist ?: return
    val likedCountInArtist = uiState.tracks.count { it.id in likedTrackIds }
    val displayLikes = 12_480L + likedCountInArtist
    val latestTrack = uiState.tracks.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("artist_detail_screen"),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        // Hero Banner matching Image 1 left phone
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                WaveArtwork(
                    model = artist.artworkUrl,
                    contentDescription = artist.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.35f),
                                0.55f to Color.Transparent,
                                1f to WaveBgTop
                            )
                        )
                )

                // Top floating back & share buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .minimumInteractiveComponentSize()
                            .testTag("artist_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                    }
                    IconButton(
                        onClick = { onShareArtist(artist) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .minimumInteractiveComponentSize()
                            .testTag("artist_share")
                    ) {
                        Icon(Icons.Rounded.Share, "Share artist", tint = Color.White)
                    }
                }

                // Bottom artist title & monthly listeners
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = WaveTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${formatCount(artist.monthlyListeners)} monthly listeners",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WaveTextSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = WaveTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Action Pills Row: Play (white pill), Likes (dark pill), Follow (dark/white pill)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { if (uiState.tracks.isNotEmpty()) onPlayAll(uiState.tracks) },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    contentColor = Color.Black,
                    modifier = Modifier.testTag("artist_play_all")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Surface(
                    onClick = { latestTrack?.let { onPlayTrack(it, uiState.tracks) } },
                    shape = RoundedCornerShape(50),
                    color = WaveCard,
                    contentColor = WaveTextPrimary,
                    border = androidx.compose.foundation.BorderStroke(1.dp, WaveBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.FavoriteBorder, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formatCount(displayLikes), style = MaterialTheme.typography.labelLarge)
                    }
                }

                Surface(
                    onClick = { onToggleFollow(artist) },
                    shape = RoundedCornerShape(50),
                    color = if (isFollowing) Color.White.copy(alpha = 0.2f) else WaveCard,
                    contentColor = WaveTextPrimary,
                    border = androidx.compose.foundation.BorderStroke(1.dp, WaveBorder),
                    modifier = Modifier.testTag("artist_follow_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isFollowing) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFollowing) "Following" else "Follow", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // New Release card matching Image 1
        if (latestTrack != null) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(title = "New Release")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(WaveCard)
                        .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
                        .clickable { onPlayTrack(latestTrack, uiState.tracks) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WaveArtwork(
                        model = latestTrack.artworkUrl,
                        contentDescription = latestTrack.title,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = latestTrack.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = WaveTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = latestTrack.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = WaveTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = WaveTextSecondary)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(title = "All Tracks")
        }

        if (uiState.isLoading) {
            items(4) { ShimmerTrackSkeleton() }
        } else if (uiState.tracks.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text("No tracks found for this artist.", color = WaveTextSecondary)
                }
            }
        } else {
            items(uiState.tracks, key = { "art_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isDownloaded = track.id in downloadedIds,
                    downloadProgress = downloadProgress[track.id],
                    onClick = { onPlayTrack(track, uiState.tracks) },
                    onMoreClick = { onMoreTrackClick(track) },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    playbackState: PlaybackUiState,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onRenamePlaylist: (String) -> Unit,
    onUpdateCover: (String?) -> Unit,
    onDeletePlaylist: () -> Unit,
    onReorderTrack: (Int, Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingCropUri = uri
    }

    val density = LocalDensity.current
    val itemHeightPx = with(density) { 68.dp.toPx() }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("playlist_detail_screen"),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = WaveTextPrimary)
                }
                if (!playlist.isLikedSongs) {
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.MoreVert, "Playlist options", tint = WaveTextPrimary)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = WaveCardElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename playlist", color = WaveTextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = WaveTextPrimary) },
                                onClick = { showMenu = false; showRenameDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Upload custom cover", color = WaveTextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Image, null, tint = WaveTextPrimary) },
                                onClick = {
                                    showMenu = false
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                            if (playlist.customCoverPath != null) {
                                DropdownMenuItem(
                                    text = { Text("Reset to 4-track collage", color = WaveTextSecondary) },
                                    onClick = { showMenu = false; onUpdateCover(null) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete playlist", color = WaveDanger) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = WaveDanger) },
                                onClick = { showMenu = false; onDeletePlaylist(); onBack() }
                            )
                        }
                    }
                }
            }
        }

        // Cover & Metadata Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlaylistCoverGrid(
                    playlist = playlist,
                    modifier = Modifier.size(196.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = WaveTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${playlist.tracks.size} tracks • ${formatMinutesSummary(playlist.totalDurationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaveTextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onPlayAll,
                        enabled = playlist.tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = onShuffleAll,
                        enabled = playlist.tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, WaveBorder)
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = WaveTextPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle", color = WaveTextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        if (playlist.tracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tracks yet. Add songs from Search or the Player menu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WaveTextSecondary
                    )
                }
            }
        } else {
            itemsIndexed(playlist.tracks, key = { _, t -> "pltrack_${t.id}" }) { index, track ->
                val isDragging = index == draggedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            if (isDragging) translationY = dragOffsetY
                        }
                        .pointerInput(index, playlist.tracks.size) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggedIndex = index
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetY += dragAmount.y
                                    if (dragOffsetY > itemHeightPx * 0.65f && draggedIndex < playlist.tracks.lastIndex) {
                                        onReorderTrack(draggedIndex, draggedIndex + 1)
                                        draggedIndex += 1
                                        dragOffsetY -= itemHeightPx
                                    } else if (dragOffsetY < -itemHeightPx * 0.65f && draggedIndex > 0) {
                                        onReorderTrack(draggedIndex, draggedIndex - 1)
                                        draggedIndex -= 1
                                        dragOffsetY += itemHeightPx
                                    }
                                },
                                onDragEnd = {
                                    draggedIndex = -1
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    draggedIndex = -1
                                    dragOffsetY = 0f
                                }
                            )
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag to reorder",
                        tint = WaveTextMuted,
                        modifier = Modifier.padding(start = 6.dp).size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        TrackRow(
                            track = track,
                            isCurrent = playbackState.currentTrack?.id == track.id,
                            isDownloaded = track.id in downloadedIds,
                            downloadProgress = downloadProgress[track.id],
                            onClick = { onPlayTrack(track) },
                            onMoreClick = { onMoreTrackClick(track) }
                        )
                    }
                    IconButton(onClick = { onRemoveTrack(track.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, "Remove from playlist", tint = WaveTextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(playlist.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = WaveCard,
            title = { Text("Rename Playlist", color = WaveTextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Playlist name") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.trim().length >= 2) {
                            onRenamePlaylist(newName.trim())
                            showRenameDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                ) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = WaveTextPrimary) }
            }
        )
    }

    pendingCropUri?.let { uri ->
        ImageCropDialog(
            sourceUri = uri,
            isCircular = false,
            aspectRatio = 1f,
            outputFileName = "playlist_cover_${playlist.id}",
            onDismiss = { pendingCropUri = null },
            onCropped = { path ->
                onUpdateCover(path)
                pendingCropUri = null
            }
        )
    }
}

@Composable
fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    playbackState: PlaybackUiState,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    onBack: () -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val album = uiState.album ?: return
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("album_detail_screen"),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        item {
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(8.dp).minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = WaveTextPrimary)
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WaveArtwork(
                    model = album.artworkUrl,
                    contentDescription = album.title,
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, WaveBorder, RoundedCornerShape(20.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(album.title, style = MaterialTheme.typography.headlineMedium, color = WaveTextPrimary)
                Text(
                    text = "${album.artist}${if (album.releaseYear.isNotBlank()) " • ${album.releaseYear}" else ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaveTextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onPlayAll(uiState.tracks) },
                        enabled = uiState.tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = { onShuffleAll(uiState.tracks) },
                        enabled = uiState.tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, WaveBorder)
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = WaveTextPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle", color = WaveTextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (uiState.isLoading) {
            items(4) { ShimmerTrackSkeleton() }
        } else {
            itemsIndexed(uiState.tracks, key = { idx, t -> "alb_${t.id}_$idx" }) { idx, track ->
                TrackRow(
                    track = track,
                    indexNumber = idx + 1,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isDownloaded = track.id in downloadedIds,
                    downloadProgress = downloadProgress[track.id],
                    onClick = { onPlayTrack(track, uiState.tracks) },
                    onMoreClick = { onMoreTrackClick(track) },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}
