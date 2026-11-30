package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ImageCropDialog(
    sourceUri: Uri,
    isCircular: Boolean,
    aspectRatio: Float = 1f,
    outputFileName: String,
    onDismiss: () -> Unit,
    onCropped: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1.2f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }

    LaunchedEffect(sourceUri) {
        bitmap = withContext(Dispatchers.IO) {
            decodeScaledBitmap(context, sourceUri, 1200)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(24.dp),
            color = WaveCard,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (isCircular) "Crop Profile Photo" else "Crop Cover Image",
                    style = MaterialTheme.typography.titleLarge,
                    color = WaveTextPrimary
                )
                Text(
                    text = "Pinch or drag to position, adjust zoom below",
                    style = MaterialTheme.typography.bodySmall,
                    color = WaveTextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.dp, WaveBorder, RoundedCornerShape(16.dp))
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                val maxOffset = 400f * scale
                                offset = Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                                    y = (offset.y + pan.y).coerceIn(-maxOffset, maxOffset)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    bitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Crop preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (isCircular) {
                            val r = min(size.width, size.height) * 0.44f
                            val circlePath = Path().apply {
                                addOval(
                                    androidx.compose.ui.geometry.Rect(
                                        center = center,
                                        radius = r
                                    )
                                )
                            }
                            drawRect(Color.Black.copy(alpha = 0.55f))
                            drawPath(
                                path = circlePath,
                                color = Color.Transparent,
                                blendMode = BlendMode.Clear
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = r,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())
                            )
                        } else {
                            drawRect(
                                color = Color.White.copy(alpha = 0.6f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Zoom", style = MaterialTheme.typography.labelMedium, color = WaveTextSecondary)
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 1f..4f,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = WaveTextPrimary)
                    }
                    Button(
                        onClick = {
                            val bmp = bitmap ?: return@Button
                            scope.launch {
                                val savedPath = withContext(Dispatchers.IO) {
                                    saveCroppedBitmap(
                                        context = context,
                                        bitmap = bmp,
                                        scale = scale,
                                        offset = offset,
                                        viewportSize = viewportSize,
                                        outputFileName = outputFileName
                                    )
                                }
                                onCropped(savedPath)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    val raw = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it)
    } ?: return null
    val maxSide = maxOf(raw.width, raw.height)
    if (maxSide <= maxDim) return raw
    val ratio = maxDim.toFloat() / maxSide.toFloat()
    return Bitmap.createScaledBitmap(
        raw,
        (raw.width * ratio).roundToInt().coerceAtLeast(1),
        (raw.height * ratio).roundToInt().coerceAtLeast(1),
        true
    )
}

private fun saveCroppedBitmap(
    context: Context,
    bitmap: Bitmap,
    scale: Float,
    offset: Offset,
    viewportSize: IntSize,
    outputFileName: String
): String {
    val vw = viewportSize.width.coerceAtLeast(1).toFloat()
    val vh = viewportSize.height.coerceAtLeast(1).toFloat()
    val baseScale = maxOf(vw / bitmap.width, vh / bitmap.height)
    val totalScale = baseScale * scale

    val centerX = bitmap.width / 2f - offset.x / totalScale
    val centerY = bitmap.height / 2f - offset.y / totalScale
    val cropW = (vw / totalScale).roundToInt().coerceIn(1, bitmap.width)
    val cropH = (vh / totalScale).roundToInt().coerceIn(1, bitmap.height)

    val left = (centerX - cropW / 2f).roundToInt().coerceIn(0, (bitmap.width - cropW).coerceAtLeast(0))
    val top = (centerY - cropH / 2f).roundToInt().coerceIn(0, (bitmap.height - cropH).coerceAtLeast(0))

    val cropped = Bitmap.createBitmap(bitmap, left, top, cropW, cropH)
    val dir = File(context.filesDir, "user_media").apply { mkdirs() }
    val outFile = File(dir, "$outputFileName.jpg")
    FileOutputStream(outFile).use { out ->
        cropped.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    return outFile.absolutePath
}
