package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.model.ArtworkPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class ArtworkColorExtractor(
    private val context: Context,
    private val imageLoader: ImageLoader
) {
    private val cache = ConcurrentHashMap<String, ArtworkPalette>()

    suspend fun extract(artworkUrl: String): ArtworkPalette {
        if (artworkUrl.isBlank()) return ArtworkPalette()
        cache[artworkUrl]?.let { return it }

        val palette = withContext(Dispatchers.IO) {
            try {
                val data: Any = if (artworkUrl.startsWith("/")) File(artworkUrl) else artworkUrl
                val request = ImageRequest.Builder(context)
                    .data(data)
                    .allowHardware(false)
                    .size(160)
                    .build()

                val result = imageLoader.execute(request)
                val bitmap: Bitmap? = (result as? SuccessResult)
                    ?.drawable
                    ?.let { (it as? BitmapDrawable)?.bitmap }

                if (bitmap != null) {
                    val p = Palette.from(bitmap).generate()
                    val dominantInt = p.getDominantColor(0xFF26282E.toInt())
                    val vibrantInt = p.getVibrantColor(p.getMutedColor(dominantInt))
                    val mutedInt = p.getDarkMutedColor(p.getMutedColor(dominantInt))
                    ArtworkPalette(
                        dominant = Color(dominantInt),
                        vibrant = Color(vibrantInt),
                        muted = Color(mutedInt)
                    )
                } else {
                    ArtworkPalette()
                }
            } catch (_: Exception) {
                ArtworkPalette()
            }
        }
        cache[artworkUrl] = palette
        return palette
    }
}
