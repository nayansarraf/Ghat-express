package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.BiomeStyle
import kotlin.math.sin

private val wildlifeScratchPath = Path()

/**
 * Renders biome-authentic Indian wildlife herds that physically trot aside
 * off the lane onto the roadside shoulder when honked — never fading or vanishing.
 */
fun DrawScope.drawRegionalIndianHerd(
    biome: BiomeStyle,
    baseX: Float,
    baseY: Float,
    secondX: Float,
    secondY: Float,
    thirdX: Float,
    thirdY: Float,
    scale: Float,
    clearProgress: Float,
    clock: Float
) {
    val p = clearProgress.coerceIn(0f, 1f)
    // Physically step/trot up onto the far grass shoulder and stay 100% visible!
    val depthScale = scale * (1f - p * 0.16f)
    val lateralShiftX = p * scale * 1.15f
    val shoulderShiftY = -p * scale * 1.48f
    val moving = p > 0.02f && p < 0.96f
    val animSpeed = if (moving) 11.5f else 2.2f
    val animAmp = if (moving) 1.45f else 0.45f

    val x1 = baseX + lateralShiftX
    val y1 = baseY + shoulderShiftY
    val x2 = secondX + lateralShiftX * 0.72f
    val y2 = secondY + shoulderShiftY * 0.95f
    val x3 = thirdX + lateralShiftX * 1.25f
    val y3 = thirdY + shoulderShiftY * 1.05f

    when (biome) {
        BiomeStyle.SANDSTONE, BiomeStyle.KUTCH, BiomeStyle.ARAVALLI_QUARRY -> {
            drawDesertCamel(x1, y1, depthScale, clock * animSpeed, animAmp)
            drawRealisticIndianCattle(x2, y2, depthScale * 0.92f, isBuffalo = false, clock = clock * animSpeed + 1.1f, strideAmp = animAmp)
            drawMountainGoat(x3, y3, depthScale * 0.70f, clock = clock * animSpeed + 0.6f, strideAmp = animAmp)
        }
        BiomeStyle.KONKAN, BiomeStyle.NILGIRI, BiomeStyle.MEGHALAYA, BiomeStyle.BACKWATERS -> {
            drawWildElephant(x1, y1, depthScale * 1.08f, clock * animSpeed, animAmp)
            drawRealisticIndianCattle(x2, y2, depthScale * 0.95f, isBuffalo = true, clock = clock * animSpeed + 1.5f, strideAmp = animAmp)
        }
        BiomeStyle.SUNDARBAN -> {
            drawSpottedChitalDeer(x1, y1, depthScale * 0.96f, clock * animSpeed, animAmp)
            drawRealisticIndianCattle(x2, y2, depthScale * 0.95f, isBuffalo = true, clock = clock * animSpeed + 1.2f, strideAmp = animAmp)
            drawSpottedChitalDeer(x3, y3, depthScale * 0.80f, clock * animSpeed + 0.9f, animAmp)
        }
        BiomeStyle.SPITI, BiomeStyle.LADAKH_PANGONG -> {
            drawHimalayanYak(x1, y1, depthScale * 1.02f, clock * animSpeed, animAmp)
            drawMountainGoat(x2, y2, depthScale * 0.82f, clock = clock * animSpeed + 1.0f, strideAmp = animAmp)
            drawMountainGoat(x3, y3, depthScale * 0.70f, clock = clock * animSpeed + 1.8f, strideAmp = animAmp)
        }
        BiomeStyle.VILLAGE, BiomeStyle.CHAMBAL -> {
            drawRealisticIndianCattle(x1, y1, depthScale, isBuffalo = false, clock = clock * animSpeed, strideAmp = animAmp)
            drawRealisticIndianCattle(x2, y2, depthScale * 0.96f, isBuffalo = true, clock = clock * animSpeed + 1.4f, strideAmp = animAmp)
            drawMountainGoat(x3, y3, depthScale * 0.72f, clock = clock * animSpeed + 0.8f, strideAmp = animAmp)
        }
    }
}

private fun DrawScope.drawDesertCamel(cx: Float, cy: Float, scale: Float, phase: Float, amp: Float) {
    val px = { m: Float -> m * scale }
    val sand = Color(0xFFCFA56E)
    val shade = Color(0xFF967042)
    val hoof = Color(0xFF3E2D1E)
    drawOval(Color(0x4D000000), Offset(cx - px(1.05f), cy - px(0.14f)), Size(px(2.1f), px(0.28f)))
    val step = sin(phase) * px(0.09f) * amp
    for ((lx, sw, near) in listOf(
        Triple(-0.60f, step, true),
        Triple(-0.38f, -step, false),
        Triple(0.36f, -step, false),
        Triple(0.56f, step, true)
    )) {
        val c = if (near) sand else shade
        val hip = Offset(cx + px(lx), cy - px(1.18f))
        val knee = Offset(cx + px(lx) + sw * 0.45f, cy - px(0.56f))
        val foot = Offset(cx + px(lx) + sw, cy - px(0.04f))
        drawLine(c, hip, knee, px(0.11f), StrokeCap.Round)
        drawLine(c, knee, foot, px(0.085f), StrokeCap.Round)
        drawRect(hoof, Offset(foot.x - px(0.08f), cy - px(0.08f)), Size(px(0.16f), px(0.08f)))
    }
    // Single-humped Dromedary body
    wildlifeScratchPath.reset()
    val body = wildlifeScratchPath.apply {
        moveTo(cx - px(0.84f), cy - px(1.32f))
        quadraticTo(cx - px(0.50f), cy - px(1.62f), cx - px(0.26f), cy - px(1.68f))
        quadraticTo(cx + px(0.04f), cy - px(2.34f), cx + px(0.36f), cy - px(1.68f)) // tall camel hump
        quadraticTo(cx + px(0.68f), cy - px(1.64f), cx + px(0.76f), cy - px(1.26f))
        quadraticTo(cx + px(0.62f), cy - px(0.98f), cx - px(0.68f), cy - px(1.06f))
        close()
    }
    drawPath(body, sand)
    drawPath(body, shade, style = Stroke(px(0.03f)))
    // Long sweeping S-neck + sculpted muzzle
    wildlifeScratchPath.reset()
    val neck = wildlifeScratchPath.apply {
        moveTo(cx + px(0.58f), cy - px(1.42f))
        quadraticTo(cx + px(1.08f), cy - px(1.12f), cx + px(1.22f), cy - px(2.26f))
        lineTo(cx + px(1.56f), cy - px(2.20f))
        lineTo(cx + px(1.58f), cy - px(2.02f))
        lineTo(cx + px(1.28f), cy - px(1.94f))
        quadraticTo(cx + px(1.14f), cy - px(0.88f), cx + px(0.60f), cy - px(1.12f))
        close()
    }
    drawPath(neck, sand)
    // Bright Rajasthani tassel bridle accent
    drawLine(Color(0xFFC43D29), Offset(cx + px(1.28f), cy - px(2.08f)), Offset(cx + px(0.92f), cy - px(1.62f)), px(0.03f))
    drawCircle(Color(0xFF1A1410), px(0.035f), Offset(cx + px(1.36f), cy - px(2.14f)))
    drawLine(shade, Offset(cx - px(0.82f), cy - px(1.32f)), Offset(cx - px(0.96f), cy - px(0.82f)), px(0.05f), StrokeCap.Round)
}

private fun DrawScope.drawWildElephant(cx: Float, cy: Float, scale: Float, phase: Float, amp: Float) {
    val px = { m: Float -> m * scale }
    val hide = Color(0xFF565558)
    val dark = Color(0xFF343336)
    val tusk = Color(0xFFEBE4D6)
    drawOval(Color(0x55000000), Offset(cx - px(1.35f), cy - px(0.18f)), Size(px(2.7f), px(0.36f)))
    val step = sin(phase) * px(0.08f) * amp
    for ((lx, sw, near) in listOf(
        Triple(-0.82f, step, true),
        Triple(-0.50f, -step, false),
        Triple(0.46f, -step, false),
        Triple(0.78f, step, true)
    )) {
        val c = if (near) hide else dark
        drawLine(c, Offset(cx + px(lx), cy - px(1.32f)), Offset(cx + px(lx) + sw, cy - px(0.06f)), px(0.28f), StrokeCap.Round)
        drawOval(dark, Offset(cx + px(lx) + sw - px(0.16f), cy - px(0.12f)), Size(px(0.32f), px(0.12f)))
    }
    // Massive arched elephant body
    wildlifeScratchPath.reset()
    val body = wildlifeScratchPath.apply {
        moveTo(cx - px(1.12f), cy - px(1.42f))
        quadraticTo(cx - px(0.92f), cy - px(2.26f), cx - px(0.05f), cy - px(2.34f))
        quadraticTo(cx + px(0.82f), cy - px(2.40f), cx + px(1.06f), cy - px(1.66f))
        quadraticTo(cx + px(0.96f), cy - px(1.04f), cx - px(0.88f), cy - px(1.10f))
        close()
    }
    drawPath(body, hide)
    // Large rounded dome head + sweeping ear + trunk + curved ivory tusk
    drawCircle(hide, px(0.56f), Offset(cx + px(1.18f), cy - px(1.88f)))
    drawOval(dark, Offset(cx + px(0.68f), cy - px(2.20f)), Size(px(0.52f), px(0.74f)))
    val trunkSway = sin(phase * 0.7f) * px(0.12f)
    wildlifeScratchPath.reset()
    val trunk = wildlifeScratchPath.apply {
        moveTo(cx + px(1.58f), cy - px(1.78f))
        quadraticTo(cx + px(1.94f) + trunkSway, cy - px(1.18f), cx + px(1.72f) + trunkSway, cy - px(0.54f))
        quadraticTo(cx + px(1.86f) + trunkSway, cy - px(0.42f), cx + px(1.94f) + trunkSway, cy - px(0.56f))
    }
    drawPath(trunk, hide, style = Stroke(px(0.22f), cap = StrokeCap.Round))
    wildlifeScratchPath.reset()
    val tuskPath = wildlifeScratchPath.apply {
        moveTo(cx + px(1.42f), cy - px(1.58f))
        quadraticTo(cx + px(1.88f), cy - px(1.54f), cx + px(2.10f), cy - px(1.78f))
    }
    drawPath(tuskPath, tusk, style = Stroke(px(0.075f), cap = StrokeCap.Round))
    drawCircle(Color(0xFF141314), px(0.045f), Offset(cx + px(1.36f), cy - px(1.98f)))
    drawLine(dark, Offset(cx - px(1.10f), cy - px(1.46f)), Offset(cx - px(1.26f), cy - px(0.84f)), px(0.06f), StrokeCap.Round)
}

private fun DrawScope.drawHimalayanYak(cx: Float, cy: Float, scale: Float, phase: Float, amp: Float) {
    val px = { m: Float -> m * scale }
    val fur = Color(0xFF2B2420)
    val fringe = Color(0xFF191412)
    val horn = Color(0xFFD5C8B2)
    drawOval(Color(0x4F000000), Offset(cx - px(1.02f), cy - px(0.14f)), Size(px(2.04f), px(0.28f)))
    val step = sin(phase) * px(0.08f) * amp
    for ((lx, sw) in listOf(-0.62f to step, -0.38f to -step, 0.36f to -step, 0.58f to step)) {
        drawLine(fringe, Offset(cx + px(lx), cy - px(0.76f)), Offset(cx + px(lx) + sw, cy - px(0.04f)), px(0.16f), StrokeCap.Round)
    }
    // Thick shaggy yak torso with hanging wool skirt
    wildlifeScratchPath.reset()
    val body = wildlifeScratchPath.apply {
        moveTo(cx - px(0.92f), cy - px(1.18f))
        quadraticTo(cx - px(0.60f), cy - px(1.56f), cx - px(0.10f), cy - px(1.58f))
        quadraticTo(cx + px(0.45f), cy - px(1.96f), cx + px(0.78f), cy - px(1.46f)) // towering shoulder hump
        lineTo(cx + px(0.84f), cy - px(0.66f))
        // Shaggy wool fringe hem
        lineTo(cx + px(0.46f), cy - px(0.56f))
        lineTo(cx + px(0.14f), cy - px(0.68f))
        lineTo(cx - px(0.22f), cy - px(0.54f))
        lineTo(cx - px(0.62f), cy - px(0.68f))
        lineTo(cx - px(0.92f), cy - px(0.62f))
        close()
    }
    drawPath(body, fur)
    // Lowered heavy head & sweeping crescent horns
    drawOval(fur, Offset(cx + px(0.66f), cy - px(1.54f)), Size(px(0.66f), px(0.46f)))
    wildlifeScratchPath.reset()
    val hornP = wildlifeScratchPath.apply {
        moveTo(cx + px(1.04f), cy - px(1.52f))
        quadraticTo(cx + px(1.26f), cy - px(1.96f), cx + px(0.84f), cy - px(2.04f))
    }
    drawPath(hornP, horn, style = Stroke(px(0.075f), cap = StrokeCap.Round))
    drawCircle(Color(0xFFEEE8DC), px(0.03f), Offset(cx + px(1.12f), cy - px(1.38f)))
    // Bushy yak tail
    drawLine(fringe, Offset(cx - px(0.90f), cy - px(1.14f)), Offset(cx - px(1.18f), cy - px(0.56f)), px(0.13f), StrokeCap.Round)
}

private fun DrawScope.drawSpottedChitalDeer(cx: Float, cy: Float, scale: Float, phase: Float, amp: Float) {
    val px = { m: Float -> m * scale }
    val coat = Color(0xFFB57B43)
    val dark = Color(0xFF6E4724)
    val belly = Color(0xFFECE2D0)
    drawOval(Color(0x40000000), Offset(cx - px(0.75f), cy - px(0.12f)), Size(px(1.5f), px(0.22f)))
    val step = sin(phase) * px(0.10f) * amp
    for ((lx, sw) in listOf(-0.46f to step, -0.32f to -step, 0.30f to -step, 0.44f to step)) {
        drawLine(dark, Offset(cx + px(lx), cy - px(0.90f)), Offset(cx + px(lx) + sw, cy - px(0.04f)), px(0.065f), StrokeCap.Round)
    }
    wildlifeScratchPath.reset()
    val torso = wildlifeScratchPath.apply {
        moveTo(cx - px(0.58f), cy - px(0.92f))
        quadraticTo(cx - px(0.2f), cy - px(1.24f), cx + px(0.48f), cy - px(1.14f))
        lineTo(cx + px(0.52f), cy - px(0.78f))
        quadraticTo(cx + px(0.0f), cy - px(0.72f), cx - px(0.50f), cy - px(0.80f))
        close()
    }
    drawPath(torso, coat)
    // White chital spots
    for ((sx, sy) in listOf(-0.28f to -0.96f, -0.06f to -1.04f, 0.14f to -0.96f, 0.28f to -1.02f, -0.14f to -0.88f)) {
        drawCircle(belly, px(0.036f), Offset(cx + px(sx), cy + px(sy)))
    }
    // Slender neck & head with branching antlers
    wildlifeScratchPath.reset()
    val head = wildlifeScratchPath.apply {
        moveTo(cx + px(0.36f), cy - px(1.10f))
        lineTo(cx + px(0.68f), cy - px(1.58f))
        lineTo(cx + px(0.98f), cy - px(1.48f))
        lineTo(cx + px(0.76f), cy - px(1.32f))
        lineTo(cx + px(0.52f), cy - px(0.86f))
        close()
    }
    drawPath(head, coat)
    drawLine(Color(0xFF423124), Offset(cx + px(0.70f), cy - px(1.56f)), Offset(cx + px(0.52f), cy - px(1.96f)), px(0.04f), StrokeCap.Round)
    drawLine(Color(0xFF423124), Offset(cx + px(0.60f), cy - px(1.76f)), Offset(cx + px(0.76f), cy - px(1.88f)), px(0.032f), StrokeCap.Round)
    drawCircle(Color(0xFF1A1410), px(0.032f), Offset(cx + px(0.78f), cy - px(1.48f)))
}

fun DrawScope.drawRealisticIndianCattle(
    cx: Float,
    cy: Float,
    scale: Float,
    isBuffalo: Boolean,
    clock: Float,
    strideAmp: Float = 1f
) {
    val px = { m: Float -> m * scale }
    val coat = if (isBuffalo) Color(0xFF282628) else Color(0xFFDFD2BE)
    val shade = if (isBuffalo) Color(0xFF171517) else Color(0xFFAA9A82)
    val hoof = Color(0xFF1E1A16)
    val horn = if (isBuffalo) Color(0xFF3E3834) else Color(0xFFB59F7D)
    drawOval(Color(0x4A000000), Offset(cx - px(1.05f), cy - px(0.14f)), Size(px(2.1f), px(0.30f)))
    val step = sin(clock) * px(0.08f) * strideAmp
    for ((lx, sw, isNear) in listOf(
        Triple(-0.62f, step, true),
        Triple(-0.42f, -step, false),
        Triple(0.38f, -step, false),
        Triple(0.58f, step, true)
    )) {
        val lc = if (isNear) coat else shade
        val hip = Offset(cx + px(lx), cy - px(0.88f))
        val knee = Offset(cx + px(lx) + sw * 0.4f, cy - px(0.42f))
        val foot = Offset(cx + px(lx) + sw, cy - px(0.06f))
        drawLine(lc, hip, knee, px(0.14f), StrokeCap.Round)
        drawLine(lc, knee, foot, px(0.11f), StrokeCap.Round)
        drawRect(hoof, Offset(foot.x - px(0.07f), cy - px(0.08f)), Size(px(0.14f), px(0.09f)))
    }
    wildlifeScratchPath.reset()
    val body = wildlifeScratchPath.apply {
        moveTo(cx - px(0.85f), cy - px(1.12f))
        quadraticTo(cx - px(0.75f), cy - px(1.52f), cx - px(0.28f), cy - px(1.48f))
        if (isBuffalo) {
            quadraticTo(cx + px(0.25f), cy - px(1.62f), cx + px(0.68f), cy - px(1.42f))
        } else {
            lineTo(cx + px(0.18f), cy - px(1.54f))
            quadraticTo(cx + px(0.45f), cy - px(1.94f), cx + px(0.72f), cy - px(1.48f))
        }
        quadraticTo(cx + px(0.85f), cy - px(1.22f), cx + px(0.76f), cy - px(0.86f))
        quadraticTo(cx + px(0.62f), cy - px(0.68f), cx + px(0.32f), cy - px(0.80f))
        quadraticTo(cx - px(0.18f), cy - px(0.74f), cx - px(0.68f), cy - px(0.82f))
        quadraticTo(cx - px(0.92f), cy - px(0.90f), cx - px(0.85f), cy - px(1.12f))
        close()
    }
    drawPath(body, coat)
    drawPath(body, shade, style = Stroke(px(0.03f)))
    wildlifeScratchPath.reset()
    val neckHead = wildlifeScratchPath.apply {
        moveTo(cx + px(0.55f), cy - px(1.46f))
        lineTo(cx + px(0.96f), cy - px(1.62f))
        lineTo(cx + px(1.28f), cy - px(1.38f))
        lineTo(cx + px(1.32f), cy - px(1.18f))
        lineTo(cx + px(1.06f), cy - px(1.12f))
        lineTo(cx + px(0.76f), cy - px(0.96f))
        close()
    }
    drawPath(neckHead, coat)
    drawCircle(Color(0xFF1A1614), px(0.04f), Offset(cx + px(1.04f), cy - px(1.42f)))
    drawCircle(Color(0xFF28201E), px(0.055f), Offset(cx + px(1.28f), cy - px(1.24f)))
    drawLine(shade, Offset(cx + px(0.94f), cy - px(1.56f)), Offset(cx + px(0.82f), cy - px(1.30f)), px(0.08f), StrokeCap.Round)
    wildlifeScratchPath.reset()
    val hornPath = wildlifeScratchPath.apply {
        moveTo(cx + px(0.95f), cy - px(1.62f))
        if (isBuffalo) {
            quadraticTo(cx + px(0.68f), cy - px(1.94f), cx + px(0.45f), cy - px(1.74f))
        } else {
            quadraticTo(cx + px(1.02f), cy - px(1.96f), cx + px(0.86f), cy - px(2.08f))
        }
    }
    drawPath(hornPath, horn, style = Stroke(px(0.075f), cap = StrokeCap.Round))
    val tailSway = sin(clock * 1.4f) * px(0.14f)
    wildlifeScratchPath.reset()
    val tail = wildlifeScratchPath.apply {
        moveTo(cx - px(0.84f), cy - px(1.18f))
        quadraticTo(cx - px(1.04f), cy - px(0.82f), cx - px(0.98f) + tailSway, cy - px(0.46f))
    }
    drawPath(tail, shade, style = Stroke(px(0.05f), cap = StrokeCap.Round))
    drawCircle(hoof, px(0.065f), Offset(cx - px(0.98f) + tailSway, cy - px(0.44f)))
}

fun DrawScope.drawMountainGoat(cx: Float, cy: Float, scale: Float, clock: Float, strideAmp: Float = 1f) {
    val px = { m: Float -> m * scale }
    val fur = Color(0xFFB5ABA0)
    val dark = Color(0xFF474039)
    drawOval(Color(0x3D000000), Offset(cx - px(0.55f), cy - px(0.1f)), Size(px(1.1f), px(0.18f)))
    val step = sin(clock) * px(0.06f) * strideAmp
    for ((lx, sw) in listOf(-0.34f to step, -0.22f to -step, 0.22f to -step, 0.34f to step)) {
        drawLine(dark, Offset(cx + px(lx), cy - px(0.62f)), Offset(cx + px(lx) + sw, cy - px(0.04f)), px(0.075f), StrokeCap.Round)
    }
    wildlifeScratchPath.reset()
    val torso = wildlifeScratchPath.apply {
        moveTo(cx - px(0.46f), cy - px(0.68f))
        lineTo(cx - px(0.32f), cy - px(0.94f))
        lineTo(cx + px(0.34f), cy - px(0.90f))
        lineTo(cx + px(0.52f), cy - px(1.22f))
        lineTo(cx + px(0.76f), cy - px(1.10f))
        lineTo(cx + px(0.62f), cy - px(0.94f))
        lineTo(cx + px(0.42f), cy - px(0.62f))
        lineTo(cx - px(0.36f), cy - px(0.58f))
        close()
    }
    drawPath(torso, fur)
    drawLine(dark, Offset(cx + px(0.56f), cy - px(1.22f)), Offset(cx + px(0.32f), cy - px(1.44f)), px(0.055f), StrokeCap.Round)
    drawLine(dark, Offset(cx + px(0.66f), cy - px(0.96f)), Offset(cx + px(0.68f), cy - px(0.80f)), px(0.04f))
}
