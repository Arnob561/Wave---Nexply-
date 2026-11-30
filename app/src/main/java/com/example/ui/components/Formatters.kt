package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveTextMuted
import java.io.File
import java.text.NumberFormat
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatRemaining(positionMs: Long, durationMs: Long): String {
    val rem = (durationMs - positionMs).coerceAtLeast(0L)
    return "-${formatDuration(rem)}"
}

fun formatMinutesSummary(totalMs: Long): String {
    val mins = (totalMs / 60_000L).coerceAtLeast(0L)
    return if (mins >= 60) {
        val h = mins / 60
        val m = mins % 60
        "${h}h ${m}m"
    } else {
        "${mins}m"
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1000.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

fun formatCount(value: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(value)
}

@Composable
fun WaveArtwork(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val resolvedData: Any? = when {
        model.isNullOrBlank() -> null
        model.startsWith("/") -> File(model)
        else -> model
    }

    if (resolvedData == null) {
        Box(
            modifier = modifier.background(WaveCardElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = contentDescription,
                tint = WaveTextMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    } else {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(resolvedData)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
            loading = {
                Box(modifier = Modifier.fillMaxSize().background(WaveCardElevated))
            },
            error = {
                Box(
                    modifier = Modifier.fillMaxSize().background(WaveCardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = contentDescription,
                        tint = WaveTextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )
    }
}
