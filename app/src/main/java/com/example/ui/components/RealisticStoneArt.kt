package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.BiomeStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable zero-allocation Path buffers for drawing jagged faceted geological boulders
 * and scree clusters smoothly at 60 FPS.
 */
class RockDrawCache {
    val outer = Path()
    val shadowFace = Path()
    val litFace = Path()
    val cap = Path()
    val pebble = Path()
}

data class BiomeStonePalette(
    val base: Color,
    val shadow: Color,
    val lit: Color,
    val crack: Color,
    val cap: Color?,
    val scree: Color
)

fun stonePaletteForBiome(biome: BiomeStyle): BiomeStonePalette {
    val base = biome.rockPrimary
    val shadow = biome.rockShadow
    val lit = Color(
        red = (base.red + (1f - base.red) * 0.34f).coerceIn(0f, 1f),
        green = (base.green + (1f - base.green) * 0.31f).coerceIn(0f, 1f),
        blue = (base.blue + (1f - base.blue) * 0.28f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val crack = Color(
        red = (shadow.red * 0.65f).coerceIn(0f, 1f),
        green = (shadow.green * 0.65f).coerceIn(0f, 1f),
        blue = (shadow.blue * 0.65f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val scree = Color(
        red = (base.red * 0.65f + shadow.red * 0.35f).coerceIn(0f, 1f),
        green = (base.green * 0.65f + shadow.green * 0.35f).coerceIn(0f, 1f),
        blue = (base.blue * 0.65f + shadow.blue * 0.35f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val cap: Color? = when {
        biome.ambientTempC <= 12f -> Color(0xDDEAF1F6) // high-altitude frost / snow cap
        biome.rustMultiplier >= 1.25f -> Color(0x943C5A34) // damp monsoon moss cap
        else -> null
    }
    return BiomeStonePalette(
        base = base,
        shadow = shadow,
        lit = lit,
        crack = crack,
        cap = cap,
        scree = scree
    )
}

/**
 * Draws a richly faceted, grounded boulder with contact shadow, fractured side planes,
 * top-left sunlit bevel, dark strata cracks, optional snow/moss cap, and angular scree pebbles.
 * Allocates zero Path objects per call when given a cached [RockDrawCache].
 */
fun DrawScope.drawRealisticBoulder(
    cache: RockDrawCache,
    cx: Float,
    groundY: Float,
    radius: Float,
    seed: Int,
    palette: BiomeStonePalette,
    fogTint: Color? = null,
    fogFactor: Float = 0f
) {
    if (radius < 1.5f) return

    fun tint(c: Color): Color {
        if (fogTint == null || fogFactor <= 0.01f) return c
        val f = fogFactor.coerceIn(0f, 0.85f)
        return Color(
            red = c.red + (fogTint.red - c.red) * f,
            green = c.green + (fogTint.green - c.green) * f,
            blue = c.blue + (fogTint.blue - c.blue) * f,
            alpha = c.alpha
        )
    }

    // Deterministic angular offsets for 7 fractured vertices
    val s1 = sin(seed * 1.73f)
    val s2 = cos(seed * 2.91f)
    val s3 = sin(seed * 4.17f)
    val s4 = cos(seed * 5.31f)
    val w = radius * (1.16f + abs(s1) * 0.24f)
    val h = radius * (0.86f + abs(s2) * 0.26f)

    // 1. Soft grounded contact shadow + tight occlusion ellipse directly under the stone
    drawOval(
        color = Color(0x4A000000),
        topLeft = Offset(cx - w * 1.06f, groundY - radius * 0.14f),
        size = Size(w * 2.22f, radius * 0.42f)
    )
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(cx - w * 0.78f, groundY - radius * 0.08f),
        size = Size(w * 1.62f, radius * 0.24f)
    )

    // Vertices around an asymmetric fractured geological silhouette
    val x0 = cx - w * 0.96f; val y0 = groundY + radius * 0.04f
    val x1 = cx - w * (0.88f - s3 * 0.08f); val y1 = groundY - h * (0.58f + s1 * 0.10f)
    val x2 = cx - w * (0.34f + s4 * 0.10f); val y2 = groundY - h * (1.02f + abs(s3) * 0.14f)
    val x3 = cx + w * (0.28f + s1 * 0.12f); val y3 = groundY - h * (0.94f - s4 * 0.10f)
    val x4 = cx + w * (0.84f - s2 * 0.06f); val y4 = groundY - h * (0.54f + abs(s4) * 0.12f)
    val x5 = cx + w * 0.98f; val y5 = groundY + radius * 0.05f
    val x6 = cx + w * 0.12f; val y6 = groundY + radius * 0.12f

    // 2. Core polygonal boulder body
    val outer = cache.outer
    outer.reset()
    outer.moveTo(x0, y0)
    outer.lineTo(x1, y1)
    outer.lineTo(x2, y2)
    outer.lineTo(x3, y3)
    outer.lineTo(x4, y4)
    outer.lineTo(x5, y5)
    outer.lineTo(x6, y6)
    outer.close()
    drawPath(outer, tint(palette.base))

    // Inner ridge spine vertex for crisp 3D chisel planes
    val rxMid = cx + s2 * w * 0.14f
    val ryMid = groundY - h * (0.44f + s3 * 0.08f)

    // 3. Shadowed lower-right fractured plane
    val sf = cache.shadowFace
    sf.reset()
    sf.moveTo(x3, y3)
    sf.lineTo(x4, y4)
    sf.lineTo(x5, y5)
    sf.lineTo(x6, y6)
    sf.lineTo(rxMid, ryMid)
    sf.close()
    drawPath(sf, tint(palette.shadow))

    // 4. Sunlit top-left beveled stone face
    val lf = cache.litFace
    lf.reset()
    lf.moveTo(x1, y1)
    lf.lineTo(x2, y2)
    lf.lineTo(x3, y3)
    lf.lineTo(rxMid, ryMid)
    lf.close()
    drawPath(lf, tint(palette.lit))

    // 5. Optional moss or frost/snow cap clinging to the upper crest
    val capColor = palette.cap
    if (capColor != null) {
        val cap = cache.cap
        cap.reset()
        cap.moveTo(x1 + (x2 - x1) * 0.25f, y1 + (y2 - y1) * 0.25f)
        cap.lineTo(x2, y2)
        cap.lineTo(x3, y3)
        cap.lineTo(x3 + (x4 - x3) * 0.28f, y3 + (y4 - y3) * 0.28f)
        cap.lineTo(rxMid, ryMid - h * 0.22f)
        cap.close()
        drawPath(cap, tint(capColor))
    }

    // 6. Sharp geological fracture hairlines & subtle rim outline
    val crackCol = tint(palette.crack)
    drawLine(crackCol.copy(alpha = 0.65f), Offset(x2, y2), Offset(rxMid, ryMid), (radius * 0.055f).coerceAtLeast(0.8f))
    drawLine(crackCol.copy(alpha = 0.50f), Offset(rxMid, ryMid), Offset(x6, y6), (radius * 0.045f).coerceAtLeast(0.7f))
    drawLine(crackCol.copy(alpha = 0.42f), Offset(x1, y1), Offset(rxMid, ryMid), (radius * 0.04f).coerceAtLeast(0.6f))
    drawPath(outer, crackCol.copy(alpha = 0.58f), style = Stroke(width = (radius * 0.05f).coerceAtLeast(0.8f)))

    // 7. Tiny angular scree chips scattered at the foot of the boulder (zero circles!)
    val screeCol = tint(palette.scree)
    for (p in 0..2) {
        val side = if (p % 2 == 0) -1f else 1f
        val px = cx + side * w * (0.98f + p * 0.22f) + s1 * radius * 0.14f
        val py = groundY + radius * (0.04f + (p % 2) * 0.05f)
        val pr = radius * (0.16f + ((seed + p) % 3) * 0.05f)
        val pb = cache.pebble
        pb.reset()
        pb.moveTo(px - pr, py)
        pb.lineTo(px - pr * 0.35f, py - pr * 0.72f)
        pb.lineTo(px + pr * 0.45f, py - pr * 0.56f)
        pb.lineTo(px + pr, py + pr * 0.05f)
        pb.close()
        drawPath(pb, if (p == 1) tint(palette.shadow) else screeCol)
    }
}
