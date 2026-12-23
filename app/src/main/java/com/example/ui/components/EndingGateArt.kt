package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.cos
import kotlin.math.sin

private val endingGateScratchPath = Path()

/**
 * Cinema-grade two-layer Heritage Indian Mandi / Finish Gateway.
 *
 * - [drawEndingGateBack] paints the reception apron, checkered threshold, weighbridge shed,
 *   far sandstone pillar, three-domed carved overhead arch, festoon lights, swaying marigold
 *   toran, volumetric spotlight cones, and cheering depot crew behind the truck.
 * - [drawEndingGateForeground] paints the near-side carved sandstone pillar, safety curb,
 *   glowing brass lantern, checkered flag mast, and celebratory marigold petal shower in FRONT
 *   of the truck so the player physically drives *through* the archway with true 2.5D depth.
 */
fun DrawScope.drawEndingGateBack(
    fx: Float,
    fy: Float,
    scale: Float,
    deckDepth: Float,
    clock: Float,
    isTutorialRun: Boolean,
    routeLabel: String
) {
    val px = { m: Float -> m * scale }
    val archW = px(7.6f)
    val archH = px(6.8f)
    val farBaseY = fy - deckDepth * 0.92f
    val leftPillarX = fx - px(0.95f)
    val rightPillarX = leftPillarX + archW - px(1.10f)
    val spanCenterX = leftPillarX + archW * 0.5f

    // 1. Warm Stone Reception Apron & Checkered Finish Threshold Strip painted on the highway
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF423730), Color(0xFF2B2420)),
            startY = fy - deckDepth * 1.15f,
            endY = fy + deckDepth * 0.45f
        ),
        topLeft = Offset(fx - px(2.6f), fy - deckDepth * 1.05f),
        size = Size(px(11.6f), deckDepth * 1.48f)
    )
    // Painted white/gold checkered finish line right beneath the archway
    val sqSize = px(0.36f)
    val checkCols = 2
    val checkRows = ((deckDepth * 1.18f) / sqSize).toInt().coerceAtLeast(3)
    for (r in 0 until checkRows) {
        for (c in 0 until checkCols) {
            val isLight = (r + c) % 2 == 0
            drawRect(
                color = if (isLight) Color(0xFFF3EAD6) else Color(0xFF1D1B19),
                topLeft = Offset(fx + c * sqSize, fy - deckDepth * 0.98f + r * sqSize),
                size = Size(sqSize, sqSize)
            )
        }
    }
    // Yellow rumble warning strips ahead of threshold
    for (s in 0..2) {
        drawRect(
            color = Color(0xFFE5B13A).copy(alpha = 0.72f),
            topLeft = Offset(fx - px(2.0f) + s * px(0.56f), fy - deckDepth * 0.85f),
            size = Size(px(0.24f), deckDepth * 0.90f)
        )
    }

    // 2. Far-side Dharamkanta (Weighbridge) & Mandi Reception Shed waiting beyond the arch
    val shedX = rightPillarX + px(1.55f)
    val shedW = px(5.4f)
    val shedH = px(3.4f)
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFCBB18E), Color(0xFF8C6B4B)), farBaseY - shedH, farBaseY),
        topLeft = Offset(shedX, farBaseY - shedH),
        size = Size(shedW, shedH)
    )
    // Corrugated emerald-green sloped tin roof with overhanging eaves
    endingGateScratchPath.reset()
    val shedRoof = endingGateScratchPath.apply {
        moveTo(shedX - px(0.45f), farBaseY - shedH + px(0.22f))
        lineTo(shedX + px(0.35f), farBaseY - shedH - px(0.82f))
        lineTo(shedX + shedW + px(0.45f), farBaseY - shedH - px(0.62f))
        lineTo(shedX + shedW + px(0.55f), farBaseY - shedH + px(0.22f))
        close()
    }
    drawPath(shedRoof, Brush.verticalGradient(listOf(Color(0xFF286950), Color(0xFF164232)), farBaseY - shedH - px(0.82f), farBaseY - shedH + px(0.22f)))
    drawPath(shedRoof, Color(0xFF102A20), style = Stroke(px(0.05f)))
    // Warm lit reception window + counter
    drawRoundRect(Color(0xFFFFD88A).copy(alpha = 0.85f), Offset(shedX + px(0.55f), farBaseY - shedH * 0.72f), Size(px(2.1f), px(1.05f)), CornerRadius(px(0.08f)))
    drawRoundRect(Color(0xFF4A2E1A), Offset(shedX + px(0.55f), farBaseY - shedH * 0.72f), Size(px(2.1f), px(1.05f)), CornerRadius(px(0.08f)), style = Stroke(px(0.08f)))
    // Stacked burlap grain sacks & mango baskets waiting for delivery
    for (sack in 0..3) {
        drawOval(
            Color(if (sack % 2 == 0) 0xFFB08A5A else 0xFF967245),
            Offset(shedX + px(3.05f) + (sack % 2) * px(0.65f), farBaseY - px(0.65f) - (sack / 2) * px(0.50f)),
            Size(px(0.78f), px(0.58f))
        )
    }
    // Small glowing signboard on weighbridge shed
    drawRoundRect(Color(0xFF1B3A2D), Offset(shedX + px(0.45f), farBaseY - shedH + px(0.18f)), Size(px(3.2f), px(0.56f)), CornerRadius(px(0.08f)))
    drawContext.canvas.nativeCanvas.drawText(
        "DHARAMKANTA",
        shedX + px(2.05f),
        farBaseY - shedH + px(0.56f),
        CanvasPaintCache.signTextPaint.apply {
            color = 0xFFFFE59E.toInt()
            textSize = px(0.26f).coerceIn(8f, 15f)
        }
    )

    // 3. Soft Volumetric Amber Spotlight Cones shining down from the archway ceiling onto the road
    for (sx in listOf(leftPillarX + archW * 0.28f, spanCenterX, leftPillarX + archW * 0.72f)) {
        endingGateScratchPath.reset()
        val cone = endingGateScratchPath.apply {
            moveTo(sx - px(0.22f), farBaseY - archH + px(0.55f))
            lineTo(sx - px(1.55f), fy + deckDepth * 0.15f)
            lineTo(sx + px(1.55f), fy + deckDepth * 0.15f)
            lineTo(sx + px(0.22f), farBaseY - archH + px(0.55f))
            close()
        }
        drawPath(
            cone,
            Brush.verticalGradient(
                listOf(Color(0x38FFD272), Color(0x16FFB946), Color.Transparent),
                startY = farBaseY - archH + px(0.55f),
                endY = fy + deckDepth * 0.15f
            )
        )
    }

    // 4. Far-side Carved Sandstone Gate Pillar (slightly recessed & shaded behind road)
    drawSandstoneGatePillar(
        x = rightPillarX,
        baseY = farBaseY + px(0.12f),
        width = px(1.12f),
        height = archH,
        px = px,
        shaded = true,
        clock = clock
    )
    drawSandstoneGatePillar(
        x = leftPillarX,
        baseY = farBaseY + px(0.12f),
        width = px(1.12f),
        height = archH,
        px = px,
        shaded = true,
        clock = clock
    )

    // 5. Cheering Depot Workers on the far kerb waving arrival flags!
    drawCheeringWorker(leftPillarX + px(1.62f), farBaseY, px, Color(0xFFFF6D00), clock, 0f)
    drawCheeringWorker(rightPillarX - px(0.65f), farBaseY, px, Color(0xFF138808), clock, 1.8f)

    // 6. Grand Carved Overhead Heritage Archway Span (Three Chhatri Domes + Brass Kalash Spires!)
    val corniceTop = farBaseY - archH - px(1.25f)
    val corniceH = px(1.65f)
    // Scalloped heritage arch soffit underside framing the road pass
    endingGateScratchPath.reset()
    val archFill = endingGateScratchPath.apply {
        moveTo(leftPillarX - px(0.22f), corniceTop)
        lineTo(leftPillarX + archW + px(0.22f), corniceTop)
        lineTo(leftPillarX + archW + px(0.22f), corniceTop + corniceH)
        lineTo(leftPillarX + archW - px(0.65f), corniceTop + corniceH)
        quadraticTo(spanCenterX, corniceTop + corniceH - px(0.82f), leftPillarX + px(0.65f), corniceTop + corniceH)
        lineTo(leftPillarX - px(0.22f), corniceTop + corniceH)
        close()
    }
    drawPath(
        archFill,
        Brush.verticalGradient(
            listOf(Color(0xFF9C4D2D), Color(0xFF1F523E), Color(0xFF15382B)),
            corniceTop,
            corniceTop + corniceH
        )
    )
    drawPath(archFill, Color(0xFFE5B13A), style = Stroke(px(0.08f)))

    // Stepped sandstone crown cornice lip
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFD98F52), Color(0xFF9E522B)), corniceTop - px(0.28f), corniceTop + px(0.12f)),
        topLeft = Offset(leftPillarX - px(0.38f), corniceTop - px(0.26f)),
        size = Size(archW + px(0.76f), px(0.38f)),
        cornerRadius = CornerRadius(px(0.08f))
    )
    drawRoundRect(
        Color(0xFFE5B13A),
        Offset(leftPillarX - px(0.38f), corniceTop - px(0.26f)),
        Size(archW + px(0.76f), px(0.38f)),
        CornerRadius(px(0.08f)),
        style = Stroke(px(0.05f))
    )

    // Three Iconic Rajasthani Chhatri Domes crowned with Golden Kalash Spires
    drawChhatriDome(spanCenterX, corniceTop - px(0.24f), px(0.92f), px(1.05f), px)
    drawChhatriDome(leftPillarX + px(0.56f), corniceTop - px(0.24f), px(0.62f), px(0.72f), px)
    drawChhatriDome(leftPillarX + archW - px(0.56f), corniceTop - px(0.24f), px(0.62f), px(0.72f), px)

    // Tricolor Indian Pride Ribbon Band tucked right beneath the crown cornice
    val triY = corniceTop + px(0.12f)
    val triW = archW - px(0.30f)
    val triX = leftPillarX + px(0.15f)
    drawRect(Color(0xFFFF9933), Offset(triX, triY), Size(triW, px(0.12f)))
    drawRect(Color(0xFFF8F8F8), Offset(triX, triY + px(0.12f)), Size(triW, px(0.12f)))
    drawRect(Color(0xFF138808), Offset(triX, triY + px(0.24f)), Size(triW, px(0.12f)))

    // Heritage Brass-Framed Signboard
    val boardW = archW * 0.68f
    val boardX = spanCenterX - boardW * 0.5f
    val boardY = corniceTop + px(0.46f)
    drawRoundRect(Color(0xFF143528), Offset(boardX, boardY), Size(boardW, px(0.78f)), CornerRadius(px(0.12f)))
    drawRoundRect(Color(0xFFF5B841), Offset(boardX, boardY), Size(boardW, px(0.78f)), CornerRadius(px(0.12f)), style = Stroke(px(0.06f)))

    val mainSign = if (isTutorialRun) "प्रशिक्षण पूर्ण • PASS" else "भारत मंडी • MANDI GATE"
    drawContext.canvas.nativeCanvas.drawText(
        mainSign,
        spanCenterX,
        boardY + px(0.44f),
        CanvasPaintCache.signTextPaint.apply {
            color = 0xFFFFEAAD.toInt()
            textSize = px(0.40f).coerceIn(11f, 22f)
        }
    )
    drawContext.canvas.nativeCanvas.drawText(
        routeLabel.uppercase().take(28),
        spanCenterX,
        boardY + px(0.68f),
        CanvasPaintCache.signTextPaint.apply {
            color = 0xFFD9C398.toInt()
            textSize = px(0.17f).coerceIn(7f, 11f)
        }
    )

    // Twinkling Festoon Edison Fairy Bulbs + Swaying Marigold Toran Garland!
    val garlands = 14
    for (gi in 0..garlands) {
        val t = gi.toFloat() / garlands
        val gx = leftPillarX + px(0.45f) + (archW - px(0.90f)) * t
        val sag = sin(t * Math.PI).toFloat() * px(0.55f)
        val sway = sin(clock * 2.2f + t * 5f) * px(0.04f)
        val gy = corniceTop + corniceH - px(0.22f) + sag
        // Lush marigold flower puff
        drawCircle(if (gi % 2 == 0) Color(0xFFFFA726) else Color(0xFFE64A19), px(0.15f), Offset(gx + sway, gy))
        drawCircle(Color(0xFFFFEE58), px(0.06f), Offset(gx + sway, gy))
        // Twinkling warm fairy bulb hanging between blooms
        if (gi % 2 == 0) {
            val twinkle = 0.65f + 0.35f * sin(clock * 5.2f + gi * 1.4f)
            drawCircle(Color(0xFFFFE599).copy(alpha = twinkle * 0.42f), px(0.24f), Offset(gx, gy + px(0.14f)))
            drawCircle(Color(0xFFFFF8E1).copy(alpha = twinkle), px(0.07f), Offset(gx, gy + px(0.14f)))
        }
    }

    // Side fluttering tricolor bunting flags
    for (b in 0..5) {
        val t = b / 5f
        val bx = leftPillarX - px(0.10f) + (archW + px(0.20f)) * t
        val by = corniceTop + px(0.08f)
        val flutter = sin(clock * 4f + b) * px(0.08f)
        val flagCol = when (b % 3) {
            0 -> Color(0xFFFF9933)
            1 -> Color(0xFFF6EFE2)
            else -> Color(0xFF138808)
        }
        endingGateScratchPath.reset()
        val pennant = endingGateScratchPath.apply {
            moveTo(bx - px(0.16f), by)
            lineTo(bx + px(0.16f), by)
            lineTo(bx + flutter, by + px(0.36f))
            close()
        }
        drawPath(pennant, flagCol)
    }
}

/**
 * Foreground depth layer drawn *IN FRONT* of the truck rig as it rolls through the ending gate!
 */
fun DrawScope.drawEndingGateForeground(
    fx: Float,
    fy: Float,
    scale: Float,
    deckDepth: Float,
    clock: Float,
    truckNearFinish: Boolean
) {
    val px = { m: Float -> m * scale }
    val archH = px(6.8f)
    val nearBaseY = fy + deckDepth * 0.24f
    val nearPillarX = fx + px(0.22f)

    // Near-side foreground carved sandstone pillar (gives rich 2.5D drive-through cinema depth!)
    drawSandstoneGatePillar(
        x = nearPillarX,
        baseY = nearBaseY,
        width = px(1.06f),
        height = archH * 0.94f,
        px = px,
        shaded = false,
        clock = clock
    )

    // Yellow/black safety curb plinth stripes at road edge
    val curbY = nearBaseY - px(0.42f)
    for (i in 0..3) {
        drawRect(
            color = if (i % 2 == 0) Color(0xFFE5B13A) else Color(0xFF1A1C1E),
            topLeft = Offset(nearPillarX - px(0.06f) + i * px(0.295f), curbY),
            size = Size(px(0.295f), px(0.42f))
        )
    }

    // Checkered Finish Flag Mast waving cheerfully beside the near pillar!
    val mastX = nearPillarX + px(0.52f)
    val mastTop = nearBaseY - archH * 0.94f - px(1.85f)
    drawLine(Color(0xFFD5DBE0), Offset(mastX, nearBaseY - archH * 0.94f), Offset(mastX, mastTop), px(0.08f), StrokeCap.Round)
    val wave = sin(clock * 6f) * px(0.14f)
    val fw = px(1.25f)
    val fh = px(0.76f)
    for (r in 0..2) {
        for (c in 0..3) {
            val isWhite = (r + c) % 2 == 0
            drawRect(
                color = if (isWhite) Color(0xFFF6F4EE) else Color(0xFF1A1C1F),
                topLeft = Offset(mastX + c * (fw / 4f), mastTop + r * (fh / 3f) + wave * (c / 4f)),
                size = Size(fw / 4f + 0.5f, fh / 3f + 0.5f)
            )
        }
    }

    // Celebratory floating marigold & golden confetti petal shower as the truck arrives!
    if (truckNearFinish) {
        for (p in 0 until 22) {
            val seed = p * 1.73f
            val driftX = ((p * 0.42f - 2.6f) + sin(clock * 1.8f + seed) * 0.55f) * scale
            val fall = ((clock * 1.6f + p * 0.17f) % 1f)
            val py = nearBaseY - archH + fall * (archH * 1.05f)
            val pxPos = fx + driftX + px(1.2f)
            val petalCol = when (p % 4) {
                0 -> Color(0xFFFFA726)
                1 -> Color(0xFFE64A19)
                2 -> Color(0xFFFFD54F)
                else -> Color(0xFFF8F4EA)
            }
            drawOval(
                color = petalCol.copy(alpha = (1f - fall * 0.35f).coerceIn(0.25f, 0.95f)),
                topLeft = Offset(pxPos, py),
                size = Size(px(0.22f), px(0.12f))
            )
        }
    }
}

private fun DrawScope.drawSandstoneGatePillar(
    x: Float,
    baseY: Float,
    width: Float,
    height: Float,
    px: (Float) -> Float,
    shaded: Boolean,
    clock: Float
) {
    val light = if (shaded) Color(0xFFAD5D3B) else Color(0xFFD67B47)
    val mid = if (shaded) Color(0xFF7D3D24) else Color(0xFFA8522E)
    val dark = if (shaded) Color(0xFF4F2415) else Color(0xFF6B311B)

    // Stepped bevel plinth
    drawRect(dark, Offset(x - px(0.14f), baseY - px(0.55f)), Size(width + px(0.28f), px(0.55f)))
    // Main sandstone shaft
    drawRect(
        brush = Brush.horizontalGradient(listOf(light, mid, dark), x, x + width),
        topLeft = Offset(x, baseY - height),
        size = Size(width, height - px(0.55f))
    )
    drawRect(Color(0xFF3E1C10), Offset(x, baseY - height), Size(width, height - px(0.55f)), style = Stroke(px(0.05f)))

    // Carved arched jharokha niche recessed into pillar face
    val nw = width * 0.56f
    val nx = x + (width - nw) * 0.5f
    val nicheBot = baseY - height * 0.32f
    val nicheTop = baseY - height * 0.62f
    endingGateScratchPath.reset()
    val niche = endingGateScratchPath.apply {
        moveTo(nx, nicheBot)
        lineTo(nx, nicheTop + nw * 0.45f)
        quadraticTo(nx + nw * 0.5f, nicheTop - nw * 0.1f, nx + nw, nicheTop + nw * 0.45f)
        lineTo(nx + nw, nicheBot)
        close()
    }
    drawPath(niche, Color(0xFF281611))
    drawPath(niche, Color(0xFFE5B13A), style = Stroke(px(0.04f)))

    // Glowing brass hanging lantern glowing gently inside the carved niche (layered circles = 0 shader alloc)
    val glow = 0.72f + 0.28f * sin(clock * 3.8f + x * 0.05f)
    val lCenter = Offset(x + width * 0.5f, (nicheBot + nicheTop) * 0.55f)
    drawCircle(Color(0xFFFFD873).copy(alpha = 0.14f * glow), px(0.68f).coerceAtLeast(1f), lCenter)
    drawCircle(Color(0xFFFFD873).copy(alpha = 0.28f * glow), px(0.38f).coerceAtLeast(1f), lCenter)
    drawCircle(Color(0xFFFFF3C4), px(0.12f).coerceAtLeast(1f), lCenter)

    // Gold decorative capital collar rings
    drawRect(Color(0xFFE5B13A), Offset(x - px(0.10f), baseY - height + px(0.12f)), Size(width + px(0.20f), px(0.16f)))
    drawRect(Color(0xFFE5B13A), Offset(x - px(0.08f), baseY - height * 0.25f), Size(width + px(0.16f), px(0.12f)))
}

private fun DrawScope.drawChhatriDome(
    cx: Float,
    baseY: Float,
    radius: Float,
    height: Float,
    px: (Float) -> Float
) {
    // Octagonal mini-chhatri neck pillars
    val neckH = height * 0.42f
    drawRect(Color(0xFF7D3D24), Offset(cx - radius * 0.78f, baseY - neckH), Size(radius * 1.56f, neckH))
    drawRect(Color(0xFF2C150E), Offset(cx - radius * 0.52f, baseY - neckH * 0.85f), Size(radius * 1.04f, neckH * 0.85f))
    // Curved fluted sandstone-and-gold dome
    endingGateScratchPath.reset()
    val dome = endingGateScratchPath.apply {
        moveTo(cx - radius, baseY - neckH)
        quadraticTo(cx - radius * 0.92f, baseY - height * 0.92f, cx, baseY - height)
        quadraticTo(cx + radius * 0.92f, baseY - height * 0.92f, cx + radius, baseY - neckH)
        close()
    }
    drawPath(
        dome,
        Brush.verticalGradient(
            listOf(Color(0xFFF6D28B), Color(0xFFD67B47), Color(0xFF8C3B1E)),
            baseY - height,
            baseY - neckH
        )
    )
    drawPath(dome, Color(0xFF421F12), style = Stroke(px(0.045f)))
    // Golden brass Kalash spire finial atop dome
    val spireTop = baseY - height - px(0.46f)
    drawLine(Color(0xFFFFD54F), Offset(cx, baseY - height), Offset(cx, spireTop), px(0.07f), StrokeCap.Round)
    drawCircle(Color(0xFFFFD54F), px(0.13f), Offset(cx, baseY - height - px(0.12f)))
    drawCircle(Color(0xFFFFE59E), px(0.08f), Offset(cx, baseY - height - px(0.30f)))
    drawCircle(Color(0xFFFFD54F), px(0.05f), Offset(cx, spireTop))
}

private fun DrawScope.drawCheeringWorker(
    x: Float,
    baseY: Float,
    px: (Float) -> Float,
    turbanColor: Color,
    clock: Float,
    phaseOffset: Float
) {
    val wave = sin(clock * 7.5f + phaseOffset) * 0.45f
    // Legs & kurta silhouette
    drawLine(Color(0xFF1F2429), Offset(x - px(0.12f), baseY), Offset(x - px(0.06f), baseY - px(0.75f)), px(0.12f))
    drawLine(Color(0xFF1F2429), Offset(x + px(0.12f), baseY), Offset(x + px(0.06f), baseY - px(0.75f)), px(0.12f))
    drawRoundRect(Color(0xFFEDE6D6), Offset(x - px(0.22f), baseY - px(1.42f)), Size(px(0.44f), px(0.78f)), CornerRadius(px(0.12f)))
    // Head + colorful Indian turban
    drawCircle(Color(0xFF6B442A), px(0.19f), Offset(x, baseY - px(1.62f)))
    drawArc(turbanColor, 175f, 190f, true, Offset(x - px(0.21f), baseY - px(1.88f)), Size(px(0.42f), px(0.30f)))
    // Waving right arm holding green welcome flag
    val handX = x + px(0.44f) * cos(wave - 0.9f)
    val handY = baseY - px(1.30f) + px(0.55f) * sin(wave - 0.9f)
    drawLine(Color(0xFFEDE6D6), Offset(x + px(0.16f), baseY - px(1.26f)), Offset(handX, handY), px(0.10f), StrokeCap.Round)
    drawLine(Color(0xFF5D4037), Offset(handX, handY), Offset(handX + px(0.36f), handY - px(0.42f)), px(0.04f))
    drawRect(Color(0xFF138808), Offset(handX + px(0.24f), handY - px(0.52f)), Size(px(0.38f), px(0.22f)))
}
