package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DownloadedTrack
import com.example.model.MadeForYouMix
import com.example.model.PlaybackUiState
import com.example.model.Track
import com.example.ui.components.AlbumCard
import com.example.ui.components.GenreCard
import com.example.ui.components.ShimmerTrackSkeleton
import com.example.ui.components.SourceBadge
import com.example.ui.components.TrackRow
import com.example.ui.components.WaveArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalWaveAccent
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveSurface
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary
import com.example.ui.viewmodel.HomeUiState
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeState: HomeUiState,
    playbackState: PlaybackUiState,
    recentlyPlayed: List<Track>,
    downloadedTracks: List<DownloadedTrack>,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    onSelectChip: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onOpenGenre: (String) -> Unit,
    onCloseGenre: () -> Unit,
    onImportLocalClick: () -> Unit,
    onNavigateToSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.nexply_logo),
                        contentDescription = "Nexply logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, WaveBorder, RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = WaveTextPrimary
                        )
                        Text(
                            text = "Nexply • Full tracks & offline mixes",
                            style = MaterialTheme.typography.bodySmall,
                            color = WaveTextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onImportLocalClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(WaveCard)
                        .border(1.dp, WaveBorder, CircleShape)
                        .minimumInteractiveComponentSize()
                        .testTag("home_import_audio")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = "Import local audio files",
                        tint = WaveTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Quick filter chips (Popular / My History / Downloads - inspired by Image 1)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Popular", "My History", "Downloads").forEach { chip ->
                    val selected = homeState.selectedHomeChip == chip
                    Surface(
                        onClick = { onSelectChip(chip) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) Color.White else WaveCard,
                        contentColor = if (selected) Color.Black else WaveTextPrimary,
                        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, WaveBorder),
                        modifier = Modifier.testTag("home_chip_$chip")
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Continue Listening Card
        playbackState.currentTrack?.let { current ->
            item {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = "Continue Listening")
                ContinueListeningCard(
                    track = current,
                    positionMs = playbackState.positionMs,
                    durationMs = playbackState.durationMs,
                    isPlaying = playbackState.isPlaying,
                    isDownloaded = current.id in downloadedIds,
                    onClick = onTogglePlayPause,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        // Chip-filtered list or Popular / History / Downloads spotlight
        item {
            Spacer(modifier = Modifier.height(18.dp))
            when (homeState.selectedHomeChip) {
                "Popular" -> SectionHeader(title = "Popular Right Now", onAction = onNavigateToSearch)
                "My History" -> SectionHeader(title = "Recently Played")
                else -> SectionHeader(title = "Offline Downloads")
            }
        }

        val activeChipTracks: List<Track> = when (homeState.selectedHomeChip) {
            "Popular" -> homeState.popularTracks.take(5)
            "My History" -> recentlyPlayed.take(6)
            else -> downloadedTracks.map { it.track }
        }

        if (homeState.isLoading && homeState.selectedHomeChip == "Popular" && activeChipTracks.isEmpty()) {
            items(4) { ShimmerTrackSkeleton() }
        } else if (activeChipTracks.isEmpty()) {
            item {
                EmptyInlineCard(
                    message = if (homeState.selectedHomeChip == "Downloads") {
                        "No offline downloads yet. Tap '...' on any Jamendo, Audius, or local track to save it offline."
                    } else {
                        "Start playing music to build your listening history."
                    }
                )
            }
        } else {
            itemsIndexed(activeChipTracks, key = { idx, t -> "chip_${homeState.selectedHomeChip}_${t.id}_$idx" }) { index, track ->
                TrackRow(
                    track = track,
                    indexNumber = if (homeState.selectedHomeChip == "Popular") index + 1 else null,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isDownloaded = track.id in downloadedIds,
                    downloadProgress = downloadProgress[track.id],
                    onClick = { onPlayTrack(track, activeChipTracks) },
                    onMoreClick = { onMoreTrackClick(track) },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        // Recently Played horizontal section (when not already showing My History above)
        if (homeState.selectedHomeChip != "My History" && recentlyPlayed.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(18.dp))
                SectionHeader(title = "Recently Played")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentlyPlayed.take(10), key = { "recent_${it.id}" }) { track ->
                        AlbumCard(
                            title = track.title,
                            subtitle = track.artist,
                            artworkUrl = track.artworkUrl,
                            badgeText = track.source.badgeLabel,
                            onClick = { onPlayTrack(track, recentlyPlayed) }
                        )
                    }
                }
            }
        }

        // Made For You mixes
        if (homeState.madeForYouMixes.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(title = "Made For You")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(homeState.madeForYouMixes, key = { it.id }) { mix ->
                        MadeForYouCard(
                            mix = mix,
                            onClick = {
                                mix.tracks.firstOrNull()?.let { first ->
                                    onPlayTrack(first, mix.tracks)
                                }
                            }
                        )
                    }
                }
            }
        }

        // New Releases (matching Image 1)
        if (homeState.newReleases.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(title = "New Releases", onAction = onNavigateToSearch)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(homeState.newReleases.take(10), key = { "rel_${it.id}" }) { track ->
                        AlbumCard(
                            title = track.title,
                            subtitle = track.artist,
                            artworkUrl = track.artworkUrl,
                            badgeText = if (track.isPreview) "Preview" else null,
                            onClick = { onPlayTrack(track, homeState.newReleases) }
                        )
                    }
                }
            }
        }

        // Genres For You (matching Image 1)
        item {
            Spacer(modifier = Modifier.height(22.dp))
            SectionHeader(title = "Genres For You")
            Column(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                homeState.genres.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { genre ->
                            GenreCard(
                                item = genre,
                                onClick = { onOpenGenre(genre.genre) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Genre Explorer Bottom Sheet
    homeState.activeGenre?.let { genre ->
        ModalBottomSheet(
            onDismissRequest = onCloseGenre,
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
                    Column {
                        Text("$genre Mix", style = MaterialTheme.typography.headlineMedium)
                        Text("Tracks tailored for $genre", style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                    }
                    if (homeState.selectedGenreTracks.isNotEmpty()) {
                        Surface(
                            onClick = {
                                onPlayTrack(homeState.selectedGenreTracks.first(), homeState.selectedGenreTracks)
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            contentColor = Color.Black
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play All", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (homeState.selectedGenreTracks.isEmpty()) {
                    ShimmerTrackSkeleton()
                    ShimmerTrackSkeleton()
                    ShimmerTrackSkeleton()
                } else {
                    LazyColumn(modifier = Modifier.height(360.dp)) {
                        items(homeState.selectedGenreTracks, key = { "genre_${it.id}" }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = playbackState.currentTrack?.id == track.id,
                                isDownloaded = track.id in downloadedIds,
                                downloadProgress = downloadProgress[track.id],
                                onClick = { onPlayTrack(track, homeState.selectedGenreTracks) },
                                onMoreClick = { onMoreTrackClick(track) },
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = WaveTextPrimary
        )
        if (onAction != null) {
            IconButton(onClick = onAction, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "See more $title",
                    tint = WaveTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(
    track: Track,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("continue_listening_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WaveArtwork(
                model = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SourceBadge(source = track.source, isDownloaded = isDownloaded)
                    Text(
                        text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WaveTextMuted
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = WaveTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = WaveTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Resume",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = LocalWaveAccent.current,
            trackColor = Color.White.copy(alpha = 0.1f)
        )
    }
}

@Composable
private fun MadeForYouCard(
    mix: MadeForYouMix,
    onClick: () -> Unit
) {
    val arts = mix.tracks.mapNotNull { it.artworkUrl.takeIf { url -> url.isNotBlank() } }.distinct().take(4)
    Column(
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("made_for_you_${mix.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(WaveCardElevated)
        ) {
            if (arts.size >= 4) {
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
            } else {
                WaveArtwork(arts.firstOrNull(), mix.title, Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, "Play ${mix.title}", tint = Color.Black, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(mix.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = WaveTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(mix.subtitle, style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EmptyInlineCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
            .padding(20.dp)
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium, color = WaveTextSecondary)
    }
}
