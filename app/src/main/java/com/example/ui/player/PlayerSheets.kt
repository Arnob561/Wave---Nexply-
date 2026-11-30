package com.example.ui.player

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.PlaybackUiState
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.ui.components.SourceBadge
import com.example.ui.components.WaveArtwork
import com.example.ui.theme.LocalWaveAccent
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveSurface
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playbackState: PlaybackUiState,
    onDismiss: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val density = LocalDensity.current
    val itemHeightPx = with(density) { 68.dp.toPx() }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WaveSurface,
        contentColor = WaveTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(bottom = 24.dp)
                .testTag("queue_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Playing Queue", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${playbackState.queue.size} track(s) • Long-press or use arrows to reorder",
                        style = MaterialTheme.typography.bodySmall,
                        color = WaveTextSecondary
                    )
                }
                Row {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) LocalWaveAccent.current else WaveTextMuted
                        )
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (playbackState.repeatMode != RepeatMode.OFF) LocalWaveAccent.current else WaveTextMuted
                        )
                    }
                }
            }

            HorizontalDivider(color = WaveBorder, modifier = Modifier.padding(vertical = 8.dp))

            if (playbackState.queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Queue is empty", color = WaveTextMuted)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(playbackState.queue, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
                        val isCurrent = index == playbackState.currentIndex
                        val isDragging = index == draggedIndex

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    if (isDragging) translationY = dragOffsetY
                                }
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isDragging -> WaveCardElevated
                                        isCurrent -> Color.White.copy(alpha = 0.08f)
                                        else -> WaveCard
                                    }
                                )
                                .border(
                                    width = if (isDragging) 1.dp else 0.5.dp,
                                    color = if (isDragging) Color.White.copy(alpha = 0.35f) else WaveBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .pointerInput(index, playbackState.queue.size) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedIndex = index
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            if (dragOffsetY > itemHeightPx * 0.65f && draggedIndex < playbackState.queue.lastIndex) {
                                                onMoveItem(draggedIndex, draggedIndex + 1)
                                                draggedIndex += 1
                                                dragOffsetY -= itemHeightPx
                                            } else if (dragOffsetY < -itemHeightPx * 0.65f && draggedIndex > 0) {
                                                onMoveItem(draggedIndex, draggedIndex - 1)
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
                                .clickable { onPlayTrack(track) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Drag to reorder",
                                tint = WaveTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            WaveArtwork(
                                model = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) LocalWaveAccent.current else WaveTextPrimary,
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
                            if (index > 0) {
                                IconButton(
                                    onClick = { onMoveItem(index, index - 1) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, "Move up", tint = WaveTextMuted)
                                }
                            }
                            if (index < playbackState.queue.lastIndex) {
                                IconButton(
                                    onClick = { onMoveItem(index, index + 1) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, "Move down", tint = WaveTextMuted)
                                }
                            }
                            if (!isCurrent) {
                                IconButton(
                                    onClick = { onRemoveItem(index) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, "Remove from queue", tint = WaveTextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsBottomSheet(
    track: Track,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WaveSurface,
        contentColor = WaveTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WaveArtwork(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                }
                SourceBadge(source = track.source)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = if (!track.lyrics.isNullOrBlank()) {
                    track.lyrics
                } else {
                    "No synchronized lyrics provided by ${track.source.providerName} for \"${track.title}\".\n\nAlbum: ${track.album.ifBlank { "Single" }}\nGenre: ${track.genre.ifBlank { "Music" }}\nRelease: ${track.releaseDate.ifBlank { "Recent" }}"
                },
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = MaterialTheme.typography.headlineMedium.lineHeight,
                    fontWeight = FontWeight.Medium
                ),
                color = WaveTextPrimary.copy(alpha = 0.9f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioOutputSheet(
    playbackState: PlaybackUiState,
    onVolumeChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val audioDevices = remember {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.toList().orEmpty()
            .distinctBy { it.type }
            .filter {
                it.type in setOf(
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_USB_HEADSET
                )
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WaveSurface,
        contentColor = WaveTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text("Audio Output & Playback", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onToggleShuffle,
                    shape = RoundedCornerShape(16.dp),
                    color = if (playbackState.shuffleEnabled) Color.White else WaveCard,
                    contentColor = if (playbackState.shuffleEnabled) Color.Black else WaveTextPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (playbackState.shuffleEnabled) "Shuffle On" else "Shuffle Off", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(
                    onClick = onCycleRepeat,
                    shape = RoundedCornerShape(16.dp),
                    color = if (playbackState.repeatMode != RepeatMode.OFF) Color.White else WaveCard,
                    contentColor = if (playbackState.repeatMode != RepeatMode.OFF) Color.Black else WaveTextPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Repeat: ${playbackState.repeatMode.name}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text("Volume", style = MaterialTheme.typography.labelLarge, color = WaveTextSecondary)
            Slider(
                value = playbackState.volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("Active Devices", style = MaterialTheme.typography.labelLarge, color = WaveTextSecondary)
            Spacer(modifier = Modifier.height(8.dp))

            if (audioDevices.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WaveCard)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Speaker, null, tint = WaveTextPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("This Phone Speaker", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                audioDevices.forEach { dev ->
                    val (icon, name) = when (dev.type) {
                        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> Icons.Rounded.BluetoothAudio to (dev.productName?.toString()?.ifBlank { "Bluetooth Audio" } ?: "Bluetooth Audio")
                        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET -> Icons.Rounded.Headphones to "Wired / USB Headphones"
                        else -> Icons.Rounded.Speaker to "Phone Speaker"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(WaveCard)
                            .border(1.dp, WaveBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = WaveTextPrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
