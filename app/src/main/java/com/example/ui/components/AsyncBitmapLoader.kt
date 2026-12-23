package com.example.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Decodes a drawable resource off the main thread with power-of-two downsampling
 * so UI frames and SurfaceSyncGroup transactions never stall on large JPEG assets.
 */
@Composable
fun rememberAsyncDrawableBitmap(
    resources: Resources,
    @DrawableRes resId: Int,
    maxLongEdge: Int = 1280
): State<ImageBitmap?> = produceState<ImageBitmap?>(initialValue = null, resId, maxLongEdge) {
    value = withContext(Dispatchers.IO) {
        decodeSampledResource(resources, resId, maxLongEdge)?.asImageBitmap()
    }
}

/**
 * Decodes a local poster/backdrop image file off the main thread with downsampling.
 */
@Composable
fun rememberAsyncFileBitmap(
    filePath: String?,
    maxLongEdge: Int = 1280
): State<ImageBitmap?> = produceState<ImageBitmap?>(initialValue = null, filePath, maxLongEdge) {
    value = if (filePath.isNullOrBlank()) {
        null
    } else {
        withContext(Dispatchers.IO) {
            decodeSampledFile(filePath, maxLongEdge)?.asImageBitmap()
        }
    }
}

private fun decodeSampledResource(resources: Resources, @DrawableRes resId: Int, maxLongEdge: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resId, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxLongEdge)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(resources, resId, opts)
    } catch (_: Exception) {
        null
    }
}

private fun decodeSampledFile(filePath: String, maxLongEdge: Int): Bitmap? {
    return try {
        val f = File(filePath)
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxLongEdge)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeFile(f.absolutePath, opts)
    } catch (_: Exception) {
        null
    }
}

private fun calculateSampleSize(width: Int, height: Int, maxLongEdge: Int): Int {
    if (width <= 0 || height <= 0 || maxLongEdge <= 0) return 1
    var sample = 1
    var longest = maxOf(width, height)
    while (longest / 2 >= maxLongEdge) {
        sample *= 2
        longest /= 2
    }
    return sample
}
