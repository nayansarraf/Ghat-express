package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class PosterFilter(val id: String, val label: String) {
    NATURAL("natural", "Natural"),
    GOLDEN_SANDSTONE("golden", "Sandstone"),
    KONKAN_MONSOON("monsoon", "Monsoon"),
    RAJASTHANI_POSTER("poster", "Truck Art"),
    MARIGOLD_GLOW("marigold", "Festival"),
    HERITAGE_SEPIA("sepia", "Heritage"),
    NIGHT_HIGHWAY("night", "Night Lamp"),
    SNOW_ALPINE("alpine", "Ladakh Ice"),
    SALT_BLEACH("salt", "Rann Bleach")
}

enum class PosterStamp(val id: String, val label: String) {
    NONE("none", "No Stamp"),
    MADE_IN_INDIA("india", "MADE IN INDIA"),
    PROUDLY_MADE_IN_INDIA("permit", "PROUDLY MADE IN INDIA"),
    HORN_OK("horn", "HORN OK PLEASE"),
    GHAT_CHAMP("champ", "GHAT CHAMPION")
}

data class PosterEditParams(
    val sourceResId: Int = R.drawable.img_hero_viaduct,
    val sourceBitmap: Bitmap? = null,
    val filter: PosterFilter = PosterFilter.GOLDEN_SANDSTONE,
    val stamp: PosterStamp = PosterStamp.MADE_IN_INDIA,
    val warmth: Float = 0.2f, // -0.5..0.8
    val contrast: Float = 1.08f, // 0.7..1.5
    val saturation: Float = 1.05f, // 0.0..1.8
    val brightness: Float = 0f, // -40..40
    val mistHaze: Float = 0.14f, // 0..0.6
    val vignetteStrength: Float = 0.6f, // 0..1.0
    val marigoldFrame: Boolean = true,
    val sloganText: String = "HORN OK PLEASE • शुभ लाभ",
    val aspectRatio: String = "16:9",
    val imageSize: String = "1K"
)

data class SavedPosterResult(
    val bitmap: Bitmap,
    val filePath: String,
    val title: String
)

/**
 * Indian Truck-Art Poster Engine with real ColorMatrix grading, painted
 * marigold/lotus frames, permit stamps, Devanagari ribbon slogans, and multi-ratio export.
 */
class PosterStudioEngine(private val context: Context) {

    private val galleryDir: File by lazy {
        File(context.filesDir, "ghat_posters").apply { if (!exists()) mkdirs() }
    }

    val bundledScenes: List<Pair<String, Int>> = listOf(
        "Viaduct Dawn" to R.drawable.img_hero_viaduct,
        "Sandstone Pass" to R.drawable.img_vista_sandstone,
        "Village Mela" to R.drawable.img_vista_village,
        "Nilgiri Tea" to R.drawable.img_vista_nilgiri,
        "Konkan Rain" to R.drawable.img_vista_konkan,
        "Spiti Canyon" to R.drawable.img_vista_spiti,
        "Sundarban Delta" to R.drawable.img_vista_sundarban,
        "Meghalaya Falls" to R.drawable.img_vista_meghalaya,
        "Rann of Kutch" to R.drawable.img_vista_kutch,
        "Garage Bay" to R.drawable.img_garage_shed
    )

    private fun computeInSampleSize(rawW: Int, rawH: Int, maxLongEdge: Int): Int {
        var sample = 1
        val longEdge = maxOf(rawW, rawH)
        while (longEdge / sample > maxLongEdge * 2) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    suspend fun importPhoto(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val maxSide = 1400
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext null
            val maxDim = maxOf(decoded.width, decoded.height)
            if (maxDim > maxSide && decoded.width > 0 && decoded.height > 0) {
                val scale = maxSide.toFloat() / maxDim
                val nw = (decoded.width * scale).toInt().coerceAtLeast(1)
                val nh = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, nw, nh, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun renderPreview(params: PosterEditParams, maxLongEdge: Int = 720): Bitmap =
        withContext(Dispatchers.Default) {
            val (w, h) = dimensionsFor(params.aspectRatio, maxLongEdge)
            renderPosterBitmap(params, w, h)
        }

    suspend fun renderAndSave(params: PosterEditParams): SavedPosterResult =
        withContext(Dispatchers.IO) {
            val longEdge = when (params.imageSize) {
                "4K" -> 1920
                "2K" -> 1440
                else -> 1080
            }
            val (w, h) = dimensionsFor(params.aspectRatio, longEdge)
            val bitmap = renderPosterBitmap(params, w, h)
            val file = File(galleryDir, "poster_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            val title = params.sloganText.trim().take(24).ifBlank { params.filter.label }
            SavedPosterResult(bitmap, file.absolutePath, title)
        }

    private fun renderPosterBitmap(params: PosterEditParams, w: Int, h: Int): Bitmap {
        val safeW = w.coerceAtLeast(1)
        val safeH = h.coerceAtLeast(1)
        val out = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val src = params.sourceBitmap ?: run {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, params.sourceResId, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxOf(safeW, safeH))
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeResource(context.resources, params.sourceResId, opts)
            } catch (_: Throwable) {
                null
            }
        }
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(
                buildColorMatrix(params.filter, params.warmth, params.contrast, params.saturation, params.brightness)
            )
        }
        if (src != null && !src.isRecycled && src.width > 0 && src.height > 0) {
            drawCenterCrop(canvas, src, safeW, safeH, filterPaint)
        }

        // Atmospheric mist haze overlay
        if (params.mistHaze > 0.01f) {
            val mistPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        0x00F3E6CF,
                        (((params.mistHaze * 180).toInt().coerceIn(0, 180)) shl 24) or 0x00E8D7BE,
                        (((params.mistHaze * 110).toInt().coerceIn(0, 120)) shl 24) or 0x0012171D
                    ),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), mistPaint)
        }

        // Adjustable dark corner vignette
        if (params.vignetteStrength > 0.02f) {
            val topA = (params.vignetteStrength * 110).toInt().coerceIn(0, 180)
            val botA = (params.vignetteStrength * 195).toInt().coerceIn(0, 230)
            val vig = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf((topA shl 24) or 0x000E1318, 0x00000000, (botA shl 24) or 0x000E1318),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vig)
        }

        // Hand-painted Indian Truck-Art Marigold & Brass Frame
        if (params.marigoldFrame) {
            val pad = (minOf(w, h) * 0.035f).coerceAtLeast(10f)
            val outerStroke = (minOf(w, h) * 0.012f).coerceAtLeast(3f)
            val brassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE89D3C.toInt()
                style = Paint.Style.STROKE
                strokeWidth = outerStroke
            }
            val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFC44536.toInt()
                style = Paint.Style.STROKE
                strokeWidth = outerStroke * 0.55f
            }
            canvas.drawRect(pad, pad, w - pad, h - pad, brassPaint)
            canvas.drawRect(pad + outerStroke * 1.4f, pad + outerStroke * 1.4f, w - pad - outerStroke * 1.4f, h - pad - outerStroke * 1.4f, innerPaint)

            // Marigold blossoms at corners
            val corners = listOf(
                pad to pad,
                (w - pad) to pad,
                pad to (h - pad),
                (w - pad) to (h - pad)
            )
            val petalR = (minOf(w, h) * 0.032f).coerceIn(10f, 32f)
            corners.forEach { (cx, cy) ->
                val outerFlower = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE05A2B.toInt() }
                val innerFlower = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5B841.toInt() }
                canvas.drawCircle(cx, cy, petalR, outerFlower)
                canvas.drawCircle(cx, cy, petalR * 0.62f, innerFlower)
                canvas.drawCircle(cx, cy, petalR * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8C2D19.toInt() })
            }
        }

        // Painted Hindi/English Truck-Art Slogan Ribbon
        val slogan = params.sloganText.trim()
        if (slogan.isNotEmpty()) {
            val ribbonH = (h * 0.13f).coerceIn(42f, 118f)
            val ribbonW = (w * 0.72f).coerceAtLeast(220f)
            val rx = (w - ribbonW) / 2f
            val ry = h - ribbonH - (minOf(w, h) * 0.06f)

            val ribbonPath = Path().apply {
                moveTo(rx, ry)
                lineTo(rx + ribbonW, ry)
                lineTo(rx + ribbonW - ribbonH * 0.22f, ry + ribbonH * 0.5f)
                lineTo(rx + ribbonW, ry + ribbonH)
                lineTo(rx, ry + ribbonH)
                lineTo(rx + ribbonH * 0.22f, ry + ribbonH * 0.5f)
                close()
            }
            canvas.drawPath(ribbonPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDD8C391F.toInt() })
            canvas.drawPath(
                ribbonPath,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFF5B841.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = (h * 0.006f).coerceAtLeast(2f)
                }
            )
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF9EEDB.toInt()
                textSize = (ribbonH * 0.44f).coerceIn(16f, 48f)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                slogan.take(36),
                w / 2f,
                ry + ribbonH * 0.64f,
                textPaint
            )
        }

        // Corner Heritage Stamp Seal
        if (params.stamp != PosterStamp.NONE) {
            val pad = (minOf(w, h) * 0.06f).coerceAtLeast(18f)
            val badgeH = (h * 0.075f).coerceIn(28f, 64f)
            val badgeW = badgeH * 4.1f
            val bx = w - badgeW - pad
            val by = pad
            val rect = RectF(bx, by, bx + badgeW, by + badgeH)
            canvas.drawRoundRect(rect, badgeH * 0.25f, badgeH * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC161C22.toInt() })
            canvas.drawRoundRect(rect, badgeH * 0.25f, badgeH * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF5B841.toInt()
                style = Paint.Style.STROKE
                strokeWidth = (badgeH * 0.07f).coerceAtLeast(2f)
            })
            canvas.drawText(
                params.stamp.label,
                bx + badgeW * 0.5f,
                by + badgeH * 0.65f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFE59E.toInt()
                    textSize = (badgeH * 0.36f).coerceIn(11f, 24f)
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )
        }

        return out
    }

    private fun buildColorMatrix(
        filter: PosterFilter,
        warmth: Float,
        contrast: Float,
        saturation: Float,
        brightness: Float
    ): ColorMatrix {
        val cm = ColorMatrix()
        when (filter) {
            PosterFilter.NATURAL -> {}
            PosterFilter.GOLDEN_SANDSTONE -> cm.setSaturation(1.22f)
            PosterFilter.KONKAN_MONSOON -> {
                cm.setSaturation(0.95f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    0.86f, 0f, 0f, 0f, -8f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 1.18f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            PosterFilter.RAJASTHANI_POSTER -> {
                cm.setSaturation(1.52f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    1.12f, 0f, 0f, 0f, 12f,
                    0f, 1.0f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            PosterFilter.MARIGOLD_GLOW -> {
                cm.setSaturation(1.38f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    1.16f, 0.06f, 0f, 0f, 16f,
                    0f, 1.04f, 0f, 0f, 8f,
                    0f, 0f, 0.78f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            PosterFilter.HERITAGE_SEPIA -> {
                cm.setSaturation(0.28f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    1.15f, 0.1f, 0f, 0f, 16f,
                    0f, 0.98f, 0.05f, 0f, 6f,
                    0f, 0f, 0.75f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            PosterFilter.NIGHT_HIGHWAY -> {
                cm.setSaturation(0.85f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    0.74f, 0f, 0f, 0f, -22f,
                    0f, 0.82f, 0f, 0f, -18f,
                    0f, 0f, 1.08f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            PosterFilter.SNOW_ALPINE -> {
                cm.setSaturation(0.76f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    0.96f, 0f, 0f, 0f, 8f,
                    0f, 1.02f, 0f, 0f, 12f,
                    0f, 0f, 1.18f, 0f, 22f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            PosterFilter.SALT_BLEACH -> {
                cm.setSaturation(0.45f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    1.18f, 0f, 0f, 0f, 18f,
                    0f, 1.14f, 0f, 0f, 14f,
                    0f, 0f, 1.08f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
        }
        val satM = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2f)) }
        cm.postConcat(satM)
        // Apply warmth, contrast & brightness sliders
        val rW = 1f + warmth * 0.24f
        val bW = 1f - warmth * 0.20f
        val t = (1f - contrast) * 128f + brightness
        cm.postConcat(ColorMatrix(floatArrayOf(
            contrast * rW, 0f, 0f, 0f, t,
            0f, contrast, 0f, 0f, t,
            0f, 0f, contrast * bW, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )))
        return cm
    }

    private fun dimensionsFor(aspectRatio: String, longEdge: Int): Pair<Int, Int> {
        return when (aspectRatio) {
            "1:1" -> (longEdge * 0.8f).toInt() to (longEdge * 0.8f).toInt()
            "2:3" -> (longEdge * 0.66f).toInt() to longEdge
            "3:2" -> longEdge to (longEdge * 0.66f).toInt()
            "3:4" -> (longEdge * 0.75f).toInt() to longEdge
            "4:3" -> longEdge to (longEdge * 0.75f).toInt()
            "9:16" -> (longEdge * 0.56f).toInt() to longEdge
            "21:9" -> longEdge to (longEdge * 0.43f).toInt()
            else -> longEdge to (longEdge * 0.56f).toInt()
        }
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int, paint: Paint) {
        if (src.width <= 0 || src.height <= 0 || dstW <= 0 || dstH <= 0) return
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = dstW.toFloat() / dstH.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt().coerceIn(1, src.width)
            val xOff = ((src.width - cropW) / 2).coerceAtLeast(0)
            Rect(xOff, 0, xOff + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt().coerceIn(1, src.height)
            val yOff = ((src.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, yOff, src.width, yOff + cropH)
        }
        canvas.drawBitmap(src, srcRect, RectF(0f, 0f, dstW.toFloat(), dstH.toFloat()), paint)
    }
}
