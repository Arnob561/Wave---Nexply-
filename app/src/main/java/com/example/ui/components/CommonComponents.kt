package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GenreCardItem
import com.example.model.Playlist
import com.example.model.Track
import com.example.model.TrackSource
import com.example.ui.theme.LocalWaveAccent
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveDanger
import com.example.ui.theme.WaveSuccess
import com.example.ui.theme.WaveSurface
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary
import com.example.ui.theme.WaveWarning
import com.example.ui.theme.waveBackgroundBrush

@Composable
fun WaveBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(waveBackgroundBrush()),
        content = content
    )
}

@Composable
fun SourceBadge(
    source: TrackSource,
    isDownloaded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val label = if (isDownloaded) "Downloaded" else source.badgeLabel
    val tint = when {
        isDownloaded -> WaveSuccess
        source == TrackSource.ITUNES -> WaveWarning
        source == TrackSource.LOCAL -> Color(0xFF93C5FD)
        else -> WaveTextSecondary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(0.5.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontSize = 10.sp
        )
    }
}

@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    indexNumber: Int? = null,
    isCurrent: Boolean = false,
    isDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    showBadge: Boolean = true
) {
    val accent = LocalWaveAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) Color.White.copy(alpha = 0.06f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indexNumber != null) {
            Text(
                text = indexNumber.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) accent else WaveTextMuted,
                modifier = Modifier.width(24.dp)
            )
        }

        WaveArtwork(
            model = track.artworkUrl,
            contentDescription = "${track.title} artwork",
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(0.5.dp, WaveBorder, RoundedCornerShape(10.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isCurrent) accent else WaveTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showBadge) {
                    SourceBadge(source = track.source, isDownloaded = isDownloaded)
                }
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = WaveTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (downloadProgress != null) {
            CircularProgressIndicator(
                progress = { downloadProgress },
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(20.dp),
                strokeWidth = 2.dp,
                color = accent
            )
        } else if (isDownloaded) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Downloaded offline",
                tint = WaveSuccess,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(16.dp)
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("track_more_${track.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = "More options for ${track.title}",
                tint = WaveTextSecondary
            )
        }
    }
}

@Composable
fun AlbumCard(
    title: String,
    subtitle: String,
    artworkUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    Box(
        modifier = modifier
            .width(154.dp)
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(20.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("album_card_$title")
    ) {
        WaveArtwork(
            model = artworkUrl,
            contentDescription = title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.86f)
                    )
                )
        )
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = WaveTextPrimary
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = WaveTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WaveTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play $title",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistCoverGrid(
    playlist: Playlist,
    modifier: Modifier = Modifier
) {
    val customPath = playlist.customCoverPath
    val arts = playlist.coverArtworks
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(WaveCardElevated)
            .border(1.dp, WaveBorder, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            !customPath.isNullOrBlank() -> {
                WaveArtwork(
                    model = customPath,
                    contentDescription = playlist.name,
                    modifier = Modifier.fillMaxSize()
                )
            }
            playlist.isLikedSongs && arts.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF33333D), Color(0xFF1A1A22))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Liked Songs",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            arts.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WaveArtwork(arts[0], null, Modifier.weight(1f).fillMaxSize())
                        WaveArtwork(arts[1], null, Modifier.weight(1f).fillMaxSize())
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WaveArtwork(arts[2], null, Modifier.weight(1f).fillMaxSize())
                        WaveArtwork(arts[3], null, Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
            arts.isNotEmpty() -> {
                WaveArtwork(
                    model = arts.first(),
                    contentDescription = playlist.name,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = playlist.name,
                    tint = WaveTextMuted,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("playlist_card_${playlist.id}")
    ) {
        PlaylistCoverGrid(
            playlist = playlist,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = WaveTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.tracks.size} tracks • ${formatMinutesSummary(playlist.totalDurationMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = WaveTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GenreCard(
    item: GenreCardItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag("genre_card_${item.genre}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = WaveTextMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = WaveTextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = item.genre,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = WaveTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShimmerTrackSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(WaveCardElevated.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(WaveCardElevated.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(WaveCardElevated.copy(alpha = alpha))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: Track,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadOrDelete: () -> Unit,
    onGoToArtist: () -> Unit,
    onShare: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WaveSurface,
        contentColor = WaveTextPrimary
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaveArtwork(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = WaveTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SourceBadge(source = track.source, isDownloaded = isDownloaded)
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = WaveTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = WaveBorder, modifier = Modifier.padding(vertical = 8.dp))

            SheetActionRow(
                icon = Icons.Rounded.PlaylistPlay,
                label = "Play next",
                onClick = { onPlayNext(); onDismiss() }
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Add to queue",
                onClick = { onAddToQueue(); onDismiss() }
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = "Add to playlist",
                onClick = { onDismiss(); onAddToPlaylist() }
            )
            SheetActionRow(
                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                label = if (isLiked) "Remove from Liked Songs" else "Save to Liked Songs",
                onClick = { onToggleLike(); onDismiss() }
            )

            val canDownload = !track.isPreview && track.source != TrackSource.ITUNES && track.isDownloadable
            if (isDownloaded) {
                SheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Remove offline download",
                    tint = WaveDanger,
                    onClick = { onDownloadOrDelete(); onDismiss() }
                )
            } else {
                SheetActionRow(
                    icon = if (canDownload) Icons.Rounded.Download else Icons.Rounded.Info,
                    label = if (canDownload) "Download for offline" else "Download unavailable (30s Preview)",
                    subtitle = if (!canDownload) "iTunes 30-second previews cannot be saved offline." else null,
                    tint = if (canDownload) WaveTextPrimary else WaveTextMuted,
                    onClick = { onDownloadOrDelete(); onDismiss() }
                )
            }

            SheetActionRow(
                icon = Icons.Rounded.Person,
                label = "Go to artist",
                onClick = { onDismiss(); onGoToArtist() }
            )
            SheetActionRow(
                icon = Icons.Rounded.Share,
                label = "Share track",
                onClick = { onShare(); onDismiss() }
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: Color = WaveTextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = WaveTextMuted)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WaveSurface,
        contentColor = WaveTextPrimary
    ) {
        Column(modifier = Modifier.padding(bottom = 28.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add to Playlist", style = MaterialTheme.typography.titleLarge)
                Surface(
                    onClick = { onDismiss(); onCreateNewPlaylist() },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    contentColor = Color.Black
                ) {
                    Text(
                        text = "+ New",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            HorizontalDivider(color = WaveBorder, modifier = Modifier.padding(vertical = 8.dp))
            playlists.forEach { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectPlaylist(playlist)
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaylistCoverGrid(
                        playlist = playlist,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(playlist.name, style = MaterialTheme.typography.titleSmall, color = WaveTextPrimary)
                        Text("${playlist.tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                    }
                }
            }
        }
    }
}
