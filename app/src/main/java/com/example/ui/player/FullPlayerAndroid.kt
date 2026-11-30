package com.example.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ArtworkPalette
import com.example.model.PlaybackUiState
import com.example.model.RepeatMode
import com.example.ui.components.AndroidSquigglyProgressBar
import com.example.ui.components.SourceBadge
import com.example.ui.components.WaveArtwork
import com.example.ui.theme.WaveBgTop
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary

@Composable
fun FullPlayerAndroid(
    playbackState: PlaybackUiState,
    palette: ArtworkPalette,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onArtistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return

    val dynamicAccent by animateColorAsState(
        targetValue = if (palette.vibrant.luminance() > 0.22f) palette.vibrant else Color(0xFFD6DCE8),
        animationSpec = tween(600),
        label = "m3Accent"
    )
    val surfaceTop by animateColorAsState(
        targetValue = palette.muted.copy(alpha = 0.65f),
        animationSpec = tween(600),
        label = "m3SurfaceTop"
    )
    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 24.dp else 40.dp,
        animationSpec = tween(260),
        label = "playCorner"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WaveBgTop)
            .background(
                Brush.verticalGradient(
                    listOf(surfaceTop, Color(0xFF15161B), Color(0xFF0D0D10))
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 28f) onDismiss()
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("full_player_android"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top M3 header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_player_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = WaveTextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = WaveTextSecondary
                    )
                    SourceBadge(source = track.source, isDownloaded = isDownloaded)
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = WaveTextPrimary
                    )
                }
            }

            // Wide rounded artwork card
            WaveArtwork(
                model = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .aspectRatio(1.06f)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, WaveBorder, RoundedCornerShape(28.dp))
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Bold expressive title + artist + Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onArtistClick)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        color = WaveTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = dynamicAccent.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_like_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like track",
                        tint = if (isLiked) dynamicAccent else WaveTextSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Material You Squiggly progress slider
            AndroidSquigglyProgressBar(
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                isPlaying = playbackState.isPlaying,
                accentColor = dynamicAccent,
                onSeek = onSeek
            )

            // Transport controls: Prev + Tonal Squircle Play/Pause + Next
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPrevious,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.size(56.dp).testTag("android_prev_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = WaveTextPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(22.dp))

                Surface(
                    onClick = onTogglePlayPause,
                    shape = RoundedCornerShape(playCorner),
                    color = dynamicAccent,
                    contentColor = if (dynamicAccent.luminance() > 0.45f) Color(0xFF0B0B0D) else Color.White,
                    modifier = Modifier.size(76.dp).testTag("android_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(22.dp))

                Surface(
                    onClick = onNext,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.size(56.dp).testTag("android_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = WaveTextPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // Shuffle / Repeat / Utility M3 Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = playbackState.shuffleEnabled,
                    onClick = onToggleShuffle,
                    label = { Text("Shuffle") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = dynamicAccent.copy(alpha = 0.24f),
                        selectedLabelColor = WaveTextPrimary,
                        selectedLeadingIconColor = dynamicAccent,
                        containerColor = Color.White.copy(alpha = 0.06f),
                        labelColor = WaveTextSecondary
                    ),
                    modifier = Modifier.testTag("android_shuffle_chip")
                )

                FilterChip(
                    selected = playbackState.repeatMode != RepeatMode.OFF,
                    onClick = onCycleRepeat,
                    label = {
                        Text(
                            when (playbackState.repeatMode) {
                                RepeatMode.OFF -> "Repeat"
                                RepeatMode.ALL -> "Repeat All"
                                RepeatMode.ONE -> "Repeat 1"
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = dynamicAccent.copy(alpha = 0.24f),
                        selectedLabelColor = WaveTextPrimary,
                        selectedLeadingIconColor = dynamicAccent,
                        containerColor = Color.White.copy(alpha = 0.06f),
                        labelColor = WaveTextSecondary
                    ),
                    modifier = Modifier.testTag("android_repeat_chip")
                )

                Row {
                    IconButton(onClick = onOpenLyrics, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = "Lyrics", tint = WaveTextSecondary)
                    }
                    IconButton(onClick = onDownloadClick, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download", tint = WaveTextSecondary)
                    }
                    IconButton(onClick = onOpenQueue, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = WaveTextSecondary)
                    }
                }
            }
        }
    }
}
