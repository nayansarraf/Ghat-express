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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.PitStop
import com.example.game.PitStopType
import com.example.game.PropType
import com.example.game.RoadProp
import com.example.game.TempleStyle
import kotlin.math.sin

private val worldScratchPath = Path()

/**
 * Rich, region-accurate Indian roadside architecture & landmarks:
 * Nagara / Dravidian / Gompa / Gurdwara / Coastal temples, roadside shrines,
 * gnarled banyans & Himalayan conifers, bazaar stalls, festival toran arches,
 * Highway Diesel fuel plazas, Sharma Ji Chai Dhabas, Express Pass Toll Plazas,
 * and Mistry mechanic yards.
 */
fun DrawScope.drawIndianRoadProp(
    prop: RoadProp,
    sx: Float,
    sy: Float,
    scale: Float,
    clock: Float
) {
    val px = { m: Float -> m * scale }
    when (prop.type) {
        PropType.TEMPLE -> {
            val style = TempleStyle.entries.getOrElse(prop.variant) { TempleStyle.NAGARA }
            drawOval(Color(0x46000000), Offset(sx - px(2.5f), sy - px(0.24f)), Size(px(5.0f), px(0.50f)))
            when (style) {
                TempleStyle.NAGARA -> drawNagaraTemple(sx, sy, px, clock, prop.id)
                TempleStyle.DRAVIDIAN -> drawDravidianGopuram(sx, sy, px, clock, prop.id)
                TempleStyle.GOMPA -> drawHimalayanGompa(sx, sy, px, clock, prop.id)
                TempleStyle.GURDWARA -> drawGurdwara(sx, sy, px, clock, prop.id)
                TempleStyle.COASTAL -> drawCoastalTemple(sx, sy, px, clock, prop.id)
            }
        }
        PropType.SHRINE -> {
            drawOval(Color(0x3D000000), Offset(sx - px(1.1f), sy - px(0.18f)), Size(px(2.2f), px(0.36f)))
            // Stepped stone platform + carved scalloped arch
            drawRect(Color(0xFF7D6B5D), Offset(sx - px(1.05f), sy - px(0.30f)), Size(px(2.1f), px(0.30f)))
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFB34424), Color(0xFFD96436), Color(0xFF9E3A1E)),
                    sx - px(0.82f), sx + px(0.82f)
                ),
                topLeft = Offset(sx - px(0.82f), sy - px(1.72f)),
                size = Size(px(1.64f), px(1.42f))
            )
            // Small scalloped dome & brass kalash
            drawArc(
                color = Color(0xFFE08C34),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(sx - px(0.76f), sy - px(2.38f)),
                size = Size(px(1.52f), px(1.36f))
            )
            drawCircle(Color(0xFFF5C249), px(0.12f), Offset(sx, sy - px(2.44f)))
            // Dark sanctum niche + suspended brass bell
            drawRoundRect(Color(0xFF23160E), Offset(sx - px(0.36f), sy - px(1.18f)), Size(px(0.72f), px(0.88f)), CornerRadius(px(0.28f)))
            drawLine(Color(0xFFD5A65A), Offset(sx, sy - px(1.18f)), Offset(sx, sy - px(0.95f)), px(0.03f))
            drawCircle(Color(0xFFF5B841), px(0.08f), Offset(sx, sy - px(0.90f)))
            // Marigold garland across arch
            for (i in 0..4) {
                val t = i / 4f
                val gx = sx - px(0.58f) + t * px(1.16f)
                val gy = sy - px(1.54f) + sin(t * Math.PI).toFloat() * px(0.20f)
                drawCircle(if (i % 2 == 0) Color(0xFFF5A623) else Color(0xFFE05A2B), px(0.075f), Offset(gx, gy))
            }
            // Flickering diya flame & stone oil tray
            drawRect(Color(0xFF9C5230), Offset(sx - px(0.24f), sy - px(0.38f)), Size(px(0.48f), px(0.10f)))
            val glow = 0.58f + sin(clock * 7.5f + prop.id) * 0.25f
            drawCircle(Color(0xFFFFD54F).copy(alpha = glow), px(0.28f), Offset(sx, sy - px(0.48f)))
            drawCircle(Color(0xFFFFF59D), px(0.09f), Offset(sx, sy - px(0.48f)))
        }
        PropType.BANYAN_TREE -> {
            drawOval(Color(0x44000000), Offset(sx - px(2.6f), sy - px(0.28f)), Size(px(5.2f), px(0.55f)))
            if (prop.variant % 2 == 1) {
                // Layered Himalayan Deodar Pine / Cypress conifer
                drawRect(Color(0xFF473121), Offset(sx - px(0.26f), sy - px(3.0f)), Size(px(0.52f), px(3.0f)))
                drawLine(Color(0xFF2E1E14), Offset(sx - px(0.10f), sy), Offset(sx - px(0.10f), sy - px(2.8f)), px(0.08f))
                val tiers = listOf(
                    Triple(1.65f, 2.35f, Color(0xFF1F3824)),
                    Triple(2.45f, 1.95f, Color(0xFF28472E)),
                    Triple(3.20f, 1.55f, Color(0xFF2E5434)),
                    Triple(3.92f, 1.15f, Color(0xFF3A6640)),
                    Triple(4.55f, 0.72f, Color(0xFF48784E))
                )
                tiers.forEach { (yOff, halfW, col) ->
                    worldScratchPath.reset()
                    val bough = worldScratchPath.apply {
                        moveTo(sx - px(halfW), sy - px(yOff))
                        lineTo(sx - px(halfW * 0.42f), sy - px(yOff + 0.72f))
                        lineTo(sx, sy - px(yOff + 1.18f))
                        lineTo(sx + px(halfW * 0.42f), sy - px(yOff + 0.72f))
                        lineTo(sx + px(halfW), sy - px(yOff))
                        lineTo(sx + px(halfW * 0.48f), sy - px(yOff - 0.14f))
                        lineTo(sx, sy - px(yOff + 0.08f))
                        lineTo(sx - px(halfW * 0.48f), sy - px(yOff - 0.14f))
                        close()
                    }
                    drawPath(bough, col)
                }
            } else {
                // Sprawling gnarled Indian Banyan / Neem tree with buttressed roots & layered leaf clusters
                worldScratchPath.reset()
                val trunk = worldScratchPath.apply {
                    moveTo(sx - px(0.75f), sy)
                    quadraticTo(sx - px(0.42f), sy - px(1.4f), sx - px(0.48f), sy - px(2.75f))
                    lineTo(sx - px(1.65f), sy - px(3.5f))
                    lineTo(sx - px(1.45f), sy - px(3.75f))
                    lineTo(sx - px(0.15f), sy - px(3.15f))
                    lineTo(sx + px(1.55f), sy - px(3.75f))
                    lineTo(sx + px(1.75f), sy - px(3.45f))
                    lineTo(sx + px(0.50f), sy - px(2.75f))
                    quadraticTo(sx + px(0.44f), sy - px(1.4f), sx + px(0.82f), sy)
                    close()
                }
                drawPath(trunk, Color(0xFF4D3422))
                drawLine(Color(0xFF6B4C35), Offset(sx - px(0.22f), sy - px(0.2f)), Offset(sx - px(0.22f), sy - px(2.6f)), px(0.12f))
                for (rx in listOf(-1.65f, -1.05f, 0.98f, 1.58f, 2.05f)) {
                    drawLine(
                        Color(0xFF5F452E),
                        Offset(sx + px(rx), sy - px(3.15f)),
                        Offset(sx + px(rx * 0.94f), sy - px(0.05f)),
                        px(0.07f)
                    )
                }
                val darkLeaf = Color(0xFF1F4026)
                val midLeaf = Color(0xFF2D5934)
                val litLeaf = Color(0xFF437546)
                drawCircle(darkLeaf, px(1.45f), Offset(sx - px(1.75f), sy - px(3.85f)))
                drawCircle(darkLeaf, px(1.52f), Offset(sx + px(1.78f), sy - px(3.80f)))
                drawCircle(darkLeaf, px(1.68f), Offset(sx, sy - px(4.15f)))
                drawCircle(midLeaf, px(1.30f), Offset(sx - px(1.15f), sy - px(4.45f)))
                drawCircle(midLeaf, px(1.36f), Offset(sx + px(1.18f), sy - px(4.40f)))
                drawCircle(midLeaf, px(1.42f), Offset(sx, sy - px(4.85f)))
                drawCircle(litLeaf, px(0.95f), Offset(sx - px(0.65f), sy - px(5.15f)))
                drawCircle(litLeaf, px(0.88f), Offset(sx + px(0.82f), sy - px(5.05f)))
                drawCircle(litLeaf, px(0.75f), Offset(sx, sy - px(5.45f)))
            }
        }
        PropType.MARKET_STALL -> {
            drawOval(Color(0x4D000000), Offset(sx - px(2.55f), sy - px(0.24f)), Size(px(5.1f), px(0.48f)))
            val awningColor = when (prop.variant % 3) {
                0 -> Color(0xFFD14F24)
                1 -> Color(0xFF1A6B6E)
                else -> Color(0xFFC48619)
            }
            val signTitle = when (prop.variant % 3) {
                0 -> "ताज़ा मंडी • SPICES"
                1 -> "किराना स्टोर • MART"
                else -> "पूजा भंडार • FLOWERS"
            }
            // Stone plinth base under the shopfront
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF8C8277), Color(0xFF5A524A)), sy - px(0.22f), sy),
                Offset(sx - px(2.20f), sy - px(0.22f)),
                Size(px(4.40f), px(0.22f)),
                CornerRadius(px(0.04f))
            )
            // Deep recessed dark interior alcove (creates real depth instead of a flat wall!)
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF281911), Color(0xFF422A1B), Color(0xFF2B1B12)), sy - px(2.45f), sy - px(0.95f)),
                Offset(sx - px(1.88f), sy - px(2.45f)),
                Size(px(3.76f), px(1.50f))
            )
            // Rear wooden spice & jar shelves glowing dimly inside
            for (shelfRow in 0..1) {
                val shY = sy - px(1.92f - shelfRow * 0.42f)
                drawLine(Color(0xFF6B472B), Offset(sx - px(1.72f), shY), Offset(sx + px(1.72f), shY), px(0.055f))
                for (j in 0..6) {
                    val jx = sx - px(1.48f) + j * px(0.49f)
                    val jarCol = when ((j + shelfRow + prop.variant) % 4) {
                        0 -> Color(0xFFD9822B)
                        1 -> Color(0xFF9C3D28)
                        2 -> Color(0xFFE0C56E)
                        else -> Color(0xFF5B8C68)
                    }
                    drawRoundRect(jarCol, Offset(jx - px(0.11f), shY - px(0.26f)), Size(px(0.22f), px(0.25f)), CornerRadius(px(0.04f)))
                    drawRect(Color(0xFF3E291A), Offset(jx - px(0.08f), shY - px(0.30f)), Size(px(0.16f), px(0.05f)))
                }
            }
            // Side masonry pilaster walls with slight perspective
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF7D5A3E), Color(0xFFB58C64))), Offset(sx - px(2.05f), sy - px(2.55f)), Size(px(0.26f), px(2.35f)))
            drawRect(Brush.horizontalGradient(listOf(Color(0xFFB58C64), Color(0xFF6B4A30))), Offset(sx + px(1.79f), sy - px(2.55f)), Size(px(0.26f), px(2.35f)))
            // Timber support posts & diagonal eave brackets
            for (postSide in listOf(-1.85f, 1.85f)) {
                val pxPos = sx + px(postSide)
                drawLine(Color(0xFF472F1B), Offset(pxPos, sy - px(0.16f)), Offset(pxPos, sy - px(2.72f)), px(0.13f))
                val braceDir = if (postSide < 0) 1f else -1f
                drawLine(Color(0xFF5E3F24), Offset(pxPos, sy - px(2.08f)), Offset(pxPos + px(0.36f * braceDir), sy - px(2.48f)), px(0.06f))
            }
            // Sloped corrugated Mangalore-tile overhang roof with ridge ribs
            worldScratchPath.reset()
            val roof = worldScratchPath.apply {
                moveTo(sx - px(2.48f), sy - px(2.42f))
                lineTo(sx - px(2.08f), sy - px(3.26f))
                lineTo(sx + px(2.08f), sy - px(3.26f))
                lineTo(sx + px(2.48f), sy - px(2.42f))
                close()
            }
            drawPath(roof, Brush.verticalGradient(listOf(Color(0xFF9E4022), Color(0xFF7A2E16), Color(0xFF591F0D)), sy - px(3.26f), sy - px(2.42f)))
            // Tile corrugation ribs across sloped roof
            for (ri in -7..7) {
                val txTop = sx + ri * px(0.26f)
                val txBot = sx + ri * px(0.31f)
                drawLine(Color(0x442E0F06), Offset(txTop, sy - px(3.22f)), Offset(txBot, sy - px(2.43f)), px(0.045f))
            }
            // Painted timber signboard mounted above veranda
            drawRoundRect(Color(0xFF281A10), Offset(sx - px(1.58f), sy - px(3.04f)), Size(px(3.16f), px(0.42f)), CornerRadius(px(0.05f)))
            drawRoundRect(Color(0xFFE5B13A), Offset(sx - px(1.54f), sy - px(3.00f)), Size(px(3.08f), px(0.34f)), CornerRadius(px(0.04f)), style = Stroke(px(0.03f)))
            drawSignText(sx, sy - px(2.74f), signTitle, px(0.23f), 0xFFFFE59E.toInt())

            // Draped striped canvas awning extending forward with scalloped hem!
            worldScratchPath.reset()
            val awning = worldScratchPath.apply {
                moveTo(sx - px(2.26f), sy - px(2.00f))
                lineTo(sx - px(2.04f), sy - px(2.50f))
                lineTo(sx + px(2.04f), sy - px(2.50f))
                lineTo(sx + px(2.26f), sy - px(2.00f))
                close()
            }
            drawPath(awning, Brush.verticalGradient(listOf(awningColor, awningColor.copy(alpha = 0.85f)), sy - px(2.50f), sy - px(2.00f)))
            for (s in -2..2) {
                val bx = sx + s * px(0.84f)
                drawRect(Color(0xFFF6E8CE).copy(alpha = 0.82f), Offset(bx - px(0.18f), sy - px(2.48f)), Size(px(0.36f), px(0.46f)))
                drawArc(
                    color = if (s % 2 == 0) awningColor else Color(0xFFF3E2C1),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(bx - px(0.42f), sy - px(2.12f)),
                    size = Size(px(0.84f), px(0.24f))
                )
            }
            // Hanging warm bazaar bulbs with soft light pools + traditional nimbu-mirchi charm
            for (bxOff in listOf(-1.05f, 0f, 1.05f)) {
                val bx = sx + px(bxOff)
                val bGlow = 0.65f + sin(clock * 4f + prop.id + bxOff) * 0.14f
                val glowC = Color(0xFFFFD54F)
                val bulbPt = Offset(bx, sy - px(1.80f))
                drawCircle(glowC.copy(alpha = bGlow * 0.14f), px(0.76f), bulbPt)
                drawCircle(glowC.copy(alpha = bGlow * 0.26f), px(0.42f), bulbPt)
                drawCircle(Color(0xFFFFF8E1), px(0.065f), Offset(bx, sy - px(1.82f)))
            }
            // Nimbu-mirchi hanging charm on right post
            val nmX = sx + px(1.72f)
            drawLine(Color(0xFF423A2E), Offset(nmX, sy - px(2.02f)), Offset(nmX, sy - px(1.42f)), px(0.025f))
            drawCircle(Color(0xFFEBD23D), px(0.065f), Offset(nmX, sy - px(1.72f)))
            drawLine(Color(0xFF2D8A46), Offset(nmX, sy - px(1.66f)), Offset(nmX - px(0.05f), sy - px(1.48f)), px(0.04f))
            drawLine(Color(0xFF2D8A46), Offset(nmX, sy - px(1.66f)), Offset(nmX + px(0.05f), sy - px(1.48f)), px(0.04f))

            // Slatted timber counter front with overhang lip
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF8C5B34), Color(0xFF4F311B)), sy - px(0.98f), sy - px(0.16f)),
                topLeft = Offset(sx - px(1.88f), sy - px(0.98f)),
                size = Size(px(3.76f), px(0.82f))
            )
            for (slat in 1..4) {
                val slX = sx - px(1.88f) + slat * px(0.75f)
                drawLine(Color(0x441F1108), Offset(slX, sy - px(0.96f)), Offset(slX, sy - px(0.18f)), px(0.03f))
            }
            drawRoundRect(Color(0xFFAA7446), Offset(sx - px(1.98f), sy - px(1.06f)), Size(px(3.96f), px(0.12f)), CornerRadius(px(0.03f)))

            // Overflowing woven cane baskets of spices, mangoes & tomatoes
            val goods = listOf(Color(0xFFEB981E), Color(0xFFC93226), Color(0xFFE3C83B))
            goods.forEachIndexed { idx, col ->
                val bx = sx - px(1.12f) + idx * px(1.12f)
                drawArc(col, 180f, 180f, true, Offset(bx - px(0.38f), sy - px(1.38f)), Size(px(0.76f), px(0.50f)))
                // Subtle produce highlights
                drawCircle(lightenColorSimple(col), px(0.08f), Offset(bx - px(0.12f), sy - px(1.20f)))
                drawCircle(lightenColorSimple(col), px(0.07f), Offset(bx + px(0.12f), sy - px(1.22f)))
                // Woven cane rim
                drawRoundRect(Color(0xFF8C6239), Offset(bx - px(0.42f), sy - px(1.16f)), Size(px(0.84f), px(0.19f)), CornerRadius(px(0.05f)))
                drawLine(Color(0xFF4F341D), Offset(bx - px(0.38f), sy - px(1.06f)), Offset(bx + px(0.38f), sy - px(1.06f)), px(0.025f))
            }
            // Leaning burlap grain sacks on the left
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF9C7B4F), Color(0xFF6E5332))),
                Offset(sx - px(2.38f), sy - px(0.86f)),
                Size(px(0.52f), px(0.84f)),
                CornerRadius(px(0.16f))
            )
            drawLine(Color(0xFF523B20), Offset(sx - px(2.26f), sy - px(0.72f)), Offset(sx - px(1.98f), sy - px(0.72f)), px(0.04f))
            // Rounded stacked terracotta matka water pots on the right with neck rims & highlights
            for (pot in listOf(Triple(2.08f, 0.30f, Color(0xFFAD4F2C)), Triple(2.08f, 0.68f, Color(0xFFC46038)))) {
                val r = if (pot.second < 0.5f) px(0.30f) else px(0.21f)
                val py = sy - px(pot.second)
                val potC = Offset(sx + px(pot.first), py)
                drawCircle(Color(0xFF6B2B15), r, potC)
                drawCircle(pot.third, r * 0.88f, Offset(potC.x - r * 0.08f, potC.y - r * 0.08f))
                drawCircle(lightenColorSimple(pot.third), r * 0.42f, Offset(potC.x - r * 0.28f, potC.y - r * 0.24f))
                drawRoundRect(Color(0xFF8C3B1E), Offset(sx + px(pot.first) - r * 0.42f, py - r * 1.12f), Size(r * 0.84f, r * 0.26f), CornerRadius(px(0.04f)))
            }
        }
        PropType.TORAN_ARCH -> {
            val h = px(5.8f)
            drawLine(Color(0xFF6B4828), Offset(sx - px(1.25f), sy), Offset(sx - px(1.25f), sy - h), px(0.18f))
            drawLine(Color(0xFF6B4828), Offset(sx + px(1.25f), sy), Offset(sx + px(1.25f), sy - h), px(0.18f))
            drawLine(Color(0xFFB34424), Offset(sx - px(1.35f), sy - h + px(0.1f)), Offset(sx + px(1.35f), sy - h + px(0.1f)), px(0.12f))
            for (i in 0..8) {
                val t = i / 8f
                val gx = sx - px(1.2f) + t * px(2.4f)
                val gy = sy - h + px(0.24f) + sin(t * Math.PI).toFloat() * px(0.55f)
                drawCircle(if (i % 2 == 0) Color(0xFFF5A623) else Color(0xFFE05A2B), px(0.14f), Offset(gx, gy))
            }
        }
        PropType.HINDI_SIGN -> {
            drawLine(Color(0xFF3E444A), Offset(sx, sy), Offset(sx, sy - px(3.05f)), px(0.13f))
            val bw = px(3.8f)
            val bh = px(1.48f)
            drawRoundRect(
                Color(0xFF1A5942),
                Offset(sx - bw * 0.5f, sy - px(4.25f)),
                Size(bw, bh),
                CornerRadius(px(0.12f))
            )
            drawRoundRect(
                Color(0xFFF5EBDC),
                Offset(sx - bw * 0.5f, sy - px(4.25f)),
                Size(bw, bh),
                CornerRadius(px(0.12f)),
                style = Stroke(px(0.06f))
            )
            drawContext.canvas.nativeCanvas.apply {
                val p = CanvasPaintCache.signTextPaint.apply {
                    color = 0xFFFFE59E.toInt()
                    textSize = px(0.42f).coerceIn(11f, 22f)
                }
                drawText(prop.text, sx, sy - px(3.62f), p)
                val pSub = CanvasPaintCache.signSubTextPaint.apply {
                    color = 0xFFF3E6CF.toInt()
                    textSize = px(0.28f).coerceIn(8f, 14f)
                }
                drawText(prop.subText, sx, sy - px(3.16f), pSub)
            }
        }
        PropType.RUINED_CHHATRI -> {
            drawOval(Color(0x52000000), Offset(sx - px(2.1f), sy - px(0.22f)), Size(px(4.2f), px(0.44f)))
            // Crumbled sandstone plinth
            drawRect(Color(0xFF4F4238), Offset(sx - px(1.85f), sy - px(0.42f)), Size(px(3.7f), px(0.42f)))
            drawRect(Color(0xFF3A3029), Offset(sx - px(1.4f), sy - px(0.68f)), Size(px(2.8f), px(0.26f)))
            // Weathered pillars (one snapped for haunted ruin silhouette)
            drawRect(Color(0xFF6B594B), Offset(sx - px(1.15f), sy - px(2.55f)), Size(px(0.28f), px(1.87f)))
            drawRect(Color(0xFF5A4B3E), Offset(sx - px(0.14f), sy - px(2.55f)), Size(px(0.26f), px(1.87f)))
            drawRect(Color(0xFF6B594B), Offset(sx + px(0.88f), sy - px(1.88f)), Size(px(0.28f), px(1.20f)))
            // Broken chhatri dome & eaves
            drawRect(Color(0xFF463A31), Offset(sx - px(1.48f), sy - px(2.74f)), Size(px(2.35f), px(0.20f)))
            drawArc(Color(0xFF5E4E42), 180f, 148f, true, Offset(sx - px(1.18f), sy - px(3.78f)), Size(px(2.24f), px(2.08f)))
            // Swaying eerie lantern hanging under the arch (layered circles — zero radialGradient!)
            val sway = sin(clock * 2.2f + prop.id) * px(0.14f)
            val lx = sx - px(0.62f) + sway
            val ly = sy - px(1.92f)
            val pulse = 0.24f + sin(clock * 5.2f + prop.id * 1.7f) * 0.10f
            drawLine(Color(0xFF28201B), Offset(sx - px(0.62f), sy - px(2.55f)), Offset(lx, ly), px(0.04f))
            drawCircle(Color(0xFF9EE8CF).copy(alpha = pulse * 0.55f), px(0.62f), Offset(lx, ly))
            drawCircle(Color(0xFFD2FFEE).copy(alpha = pulse + 0.28f), px(0.22f), Offset(lx, ly))
            drawCircle(Color(0xFFFFFFFF), px(0.09f), Offset(lx, ly))
        }
        PropType.DEAD_TREE -> {
            drawOval(Color(0x3D000000), Offset(sx - px(1.6f), sy - px(0.18f)), Size(px(3.2f), px(0.36f)))
            val bark = Color(0xFF2E2622)
            drawLine(bark, Offset(sx, sy), Offset(sx - px(0.18f), sy - px(2.6f)), px(0.38f), StrokeCap.Round)
            drawLine(bark, Offset(sx - px(0.18f), sy - px(2.6f)), Offset(sx - px(0.10f), sy - px(4.25f)), px(0.24f), StrokeCap.Round)
            // Gnarled skeletal branches
            drawLine(bark, Offset(sx - px(0.15f), sy - px(2.85f)), Offset(sx - px(1.55f), sy - px(3.85f)), px(0.16f), StrokeCap.Round)
            drawLine(bark, Offset(sx - px(1.05f), sy - px(3.48f)), Offset(sx - px(1.42f), sy - px(4.35f)), px(0.09f), StrokeCap.Round)
            drawLine(bark, Offset(sx - px(0.12f), sy - px(3.35f)), Offset(sx + px(1.38f), sy - px(4.25f)), px(0.15f), StrokeCap.Round)
            drawLine(bark, Offset(sx + px(0.88f), sy - px(3.92f)), Offset(sx + px(1.58f), sy - px(4.65f)), px(0.08f), StrokeCap.Round)
            drawLine(bark, Offset(sx - px(0.10f), sy - px(4.20f)), Offset(sx + px(0.55f), sy - px(5.12f)), px(0.09f), StrokeCap.Round)
            // Tiny blinking crow/owl eyes hidden on variant 1
            if (prop.variant % 2 == 1) {
                val blink = sin(clock * 1.9f + prop.id * 2.3f)
                if (blink > -0.35f) {
                    val eyeCol = Color(0xFFFFCA5A).copy(alpha = (0.55f + blink * 0.35f).coerceIn(0f, 1f))
                    drawCircle(eyeCol, px(0.06f), Offset(sx + px(0.68f), sy - px(3.82f)))
                    drawCircle(eyeCol, px(0.06f), Offset(sx + px(0.90f), sy - px(3.82f)))
                }
            }
        }
        PropType.DHABA_SHED -> {
            drawOval(Color(0x46000000), Offset(sx - px(2.7f), sy - px(0.24f)), Size(px(5.4f), px(0.48f)))
            // Rustic wooden posts + tin roof
            for (pOff in listOf(-2.05f, 0f, 2.05f)) {
                drawLine(Color(0xFF523822), Offset(sx + px(pOff), sy), Offset(sx + px(pOff), sy - px(2.48f)), px(0.11f))
            }
            drawRect(Color(0xFF3E4A52), Offset(sx - px(2.42f), sy - px(2.86f)), Size(px(4.84f), px(0.42f)))
            // Painted dhaba fascia sign
            drawRect(Color(0xFFC44620), Offset(sx - px(1.8f), sy - px(2.44f)), Size(px(3.6f), px(0.50f)))
            drawSignText(sx, sy - px(2.11f), "देसी ढाबा • CHAI", px(0.24f), 0xFFFFEBAA.toInt())
            // Warm glowing clay tandoor + woven charpoy bench
            drawRoundRect(Color(0xFF8C5332), Offset(sx - px(1.65f), sy - px(0.75f)), Size(px(0.88f), px(0.75f)), CornerRadius(px(0.16f)))
            drawCircle(Color(0xFFFF8F24).copy(alpha = 0.72f), px(0.22f), Offset(sx - px(1.21f), sy - px(0.76f)))
            drawRect(Color(0xFF6B4226), Offset(sx + px(0.15f), sy - px(0.56f)), Size(px(1.55f), px(0.12f)))
            drawLine(Color(0xFF472C18), Offset(sx + px(0.25f), sy - px(0.56f)), Offset(sx + px(0.25f), sy), px(0.08f))
            drawLine(Color(0xFF472C18), Offset(sx + px(1.60f), sy - px(0.56f)), Offset(sx + px(1.60f), sy), px(0.08f))
            // Hanging warm bulb (zero radialGradient)
            drawCircle(Color(0xFFFFE082).copy(alpha = 0.34f), px(0.52f), Offset(sx + px(0.65f), sy - px(1.82f)))
            drawCircle(Color(0xFFFFF5C2), px(0.10f), Offset(sx + px(0.65f), sy - px(1.82f)))
        }
        PropType.BRO_SIGN -> {
            // Iconic yellow Border Roads Organisation warning board
            drawRect(Color(0xFF3E3A36), Offset(sx - px(0.08f), sy - px(3.05f)), Size(px(0.16f), px(3.05f)))
            val bw = px(3.6f)
            val bh = px(1.36f)
            drawRoundRect(Color(0xFFE5B828), Offset(sx - bw * 0.5f, sy - px(3.98f)), Size(bw, bh), CornerRadius(px(0.10f)))
            drawRoundRect(Color(0xFF1F1B16), Offset(sx - bw * 0.5f, sy - px(3.98f)), Size(bw, bh), CornerRadius(px(0.10f)), style = Stroke(px(0.07f)))
            drawContext.canvas.nativeCanvas.apply {
                val p = CanvasPaintCache.signTextPaint.apply {
                    color = 0xFF1A1612.toInt()
                    textSize = px(0.36f).coerceIn(10f, 18f)
                }
                drawText(prop.text, sx, sy - px(3.40f), p)
                val pSub = CanvasPaintCache.signSubTextPaint.apply {
                    color = 0xFF2B2218.toInt()
                    textSize = px(0.24f).coerceIn(8f, 12f)
                }
                drawText(prop.subText, sx, sy - px(2.96f), pSub)
            }
        }
        PropType.STUPA_ARCH -> {
            drawOval(Color(0x40000000), Offset(sx - px(1.6f), sy - px(0.18f)), Size(px(3.2f), px(0.36f)))
            // Whitewashed Himalayan chorten stupa + fluttering prayer flags
            drawRect(Color(0xFFEAE3D7), Offset(sx - px(1.05f), sy - px(0.95f)), Size(px(2.10f), px(0.95f)))
            drawRect(Color(0xFF8C2D22), Offset(sx - px(1.12f), sy - px(1.18f)), Size(px(2.24f), px(0.24f)))
            drawArc(Color(0xFFF3EEE6), 180f, 180f, true, Offset(sx - px(0.86f), sy - px(2.68f)), Size(px(1.72f), px(1.70f)))
            drawRect(Color(0xFFD99A26), Offset(sx - px(0.20f), sy - px(3.52f)), Size(px(0.40f), px(0.86f)))
            drawCircle(Color(0xFFF5C642), px(0.16f), Offset(sx, sy - px(3.64f)))
            val flagCols = listOf(Color(0xFF2B6CB0), Color(0xFFF7FAFC), Color(0xFFC53030), Color(0xFF2F855A), Color(0xFFECC94B))
            for (i in 0..4) {
                val fx = sx + px(0.18f + i * 0.44f)
                val fy = sy - px(3.38f - i * 0.16f) + sin(clock * 4.8f + i + prop.id) * px(0.10f)
                drawLine(Color(0xFF5A4E44), Offset(fx - px(0.44f), fy), Offset(fx, fy), px(0.03f))
                drawRect(flagCols[i], Offset(fx - px(0.26f), fy), Size(px(0.26f), px(0.30f)))
            }
        }
        PropType.SEMAPHORE_POST -> {
            // Classic Indian railway-era iron semaphore signal post
            drawRect(Color(0xFF3E454C), Offset(sx - px(0.10f), sy - px(4.35f)), Size(px(0.20f), px(4.35f)))
            drawRect(Color(0xFFF5F1E8), Offset(sx - px(0.10f), sy - px(2.25f)), Size(px(0.20f), px(0.55f)))
            drawRect(Color(0xFFD63B2F), Offset(sx - px(0.04f), sy - px(4.02f)), Size(px(1.22f), px(0.34f)))
            drawRect(Color(0xFFF5F1E8), Offset(sx + px(0.68f), sy - px(4.02f)), Size(px(0.22f), px(0.34f)))
            val sigCol = if (prop.variant % 2 == 0) Color(0xFF52E588) else Color(0xFFFFA93A)
            drawCircle(sigCol.copy(alpha = 0.38f), px(0.34f), Offset(sx, sy - px(3.86f)))
            drawCircle(sigCol, px(0.12f), Offset(sx, sy - px(3.86f)))
        }
        PropType.VILLAGER_NPC -> {
            // Friendly roadside villager / chai hawker waving as the convoy passes
            val robeCol = when (prop.variant % 3) {
                0 -> Color(0xFFD9642E)
                1 -> Color(0xFF2B6F6D)
                else -> Color(0xFFF0E4CA)
            }
            val wave = sin(clock * 6.5f + prop.id) * px(0.22f)
            drawOval(Color(0x3D000000), Offset(sx - px(0.36f), sy - px(0.10f)), Size(px(0.72f), px(0.18f)))
            drawLine(Color(0xFF3B2E25), Offset(sx - px(0.12f), sy - px(0.62f)), Offset(sx - px(0.16f), sy), px(0.11f))
            drawLine(Color(0xFF3B2E25), Offset(sx + px(0.12f), sy - px(0.62f)), Offset(sx + px(0.16f), sy), px(0.11f))
            drawRoundRect(robeCol, Offset(sx - px(0.24f), sy - px(1.38f)), Size(px(0.48f), px(0.80f)), CornerRadius(px(0.12f)))
            drawLine(robeCol, Offset(sx + px(0.20f), sy - px(1.26f)), Offset(sx + px(0.48f), sy - px(1.68f) + wave), px(0.09f), StrokeCap.Round)
            drawCircle(Color(0xFFC88D64), px(0.20f), Offset(sx, sy - px(1.60f)))
            // Traditional safa turban
            drawArc(Color(0xFFE6A124), 180f, 180f, true, Offset(sx - px(0.22f), sy - px(1.88f)), Size(px(0.44f), px(0.28f)))
        }
        PropType.LIGHTHOUSE_BOAT -> {
            if (prop.variant % 2 == 0) {
                // Red-and-white striped coastal beacon lighthouse
                drawRect(Color(0xFFEDE8DF), Offset(sx - px(0.65f), sy - px(4.6f)), Size(px(1.30f), px(4.6f)))
                drawRect(Color(0xFFC43B2E), Offset(sx - px(0.62f), sy - px(3.4f)), Size(px(1.24f), px(0.95f)))
                drawRect(Color(0xFFC43B2E), Offset(sx - px(0.64f), sy - px(1.4f)), Size(px(1.28f), px(0.95f)))
                drawRect(Color(0xFF282E34), Offset(sx - px(0.76f), sy - px(5.15f)), Size(px(1.52f), px(0.58f)))
                val sweep = 0.25f + (sin(clock * 2.4f + prop.id) * 0.5f + 0.5f) * 0.45f
                drawCircle(Color(0xFFFFE58A).copy(alpha = sweep * 0.45f), px(1.65f), Offset(sx, sy - px(4.92f)))
                drawCircle(Color(0xFFFFF4C2).copy(alpha = sweep + 0.2f), px(0.32f), Offset(sx, sy - px(4.92f)))
            } else {
                // Wooden Konkan / Sundarban fishing boat hull resting on the bank
                worldScratchPath.reset()
                val hull = worldScratchPath.apply {
                    moveTo(sx - px(1.9f), sy - px(0.68f))
                    lineTo(sx + px(2.0f), sy - px(0.78f))
                    lineTo(sx + px(1.35f), sy - px(0.08f))
                    lineTo(sx - px(1.45f), sy - px(0.08f))
                    close()
                }
                drawPath(hull, Color(0xFF5D3D24))
                drawLine(Color(0xFFD99A26), Offset(sx - px(1.85f), sy - px(0.64f)), Offset(sx + px(1.90f), sy - px(0.74f)), px(0.08f))
                drawLine(Color(0xFF3E2918), Offset(sx + px(0.10f), sy - px(0.72f)), Offset(sx + px(0.10f), sy - px(2.55f)), px(0.08f))
            }
        }
    }
}

private fun DrawScope.drawNagaraTemple(sx: Float, sy: Float, px: (Float) -> Float, clock: Float, id: Int) {
    // Stepped sandstone jagati plinth
    drawRect(Color(0xFF8C5B38), Offset(sx - px(2.35f), sy - px(0.45f)), Size(px(4.7f), px(0.45f)))
    // Carved mandapa base
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF9C6038), Color(0xFFD18E56), Color(0xFF9C6038)),
            sx - px(1.85f), sx + px(1.85f)
        ),
        topLeft = Offset(sx - px(1.85f), sy - px(2.25f)),
        size = Size(px(3.7f), px(1.8f))
    )
    // Sanctum carved doorway + brass glow
    drawRoundRect(Color(0xFF361F10), Offset(sx - px(0.55f), sy - px(1.55f)), Size(px(1.1f), px(1.10f)), CornerRadius(px(0.18f)))
    drawCircle(Color(0x55FFD54F), px(0.42f), Offset(sx, sy - px(0.95f)))
    // Curvilinear Rekha-Prasada shikhara spire with horizontal urushringa ribs
    worldScratchPath.reset()
    val spire = worldScratchPath.apply {
        moveTo(sx - px(1.55f), sy - px(2.25f))
        quadraticTo(sx - px(1.38f), sy - px(4.1f), sx - px(0.46f), sy - px(5.15f))
        lineTo(sx + px(0.46f), sy - px(5.15f))
        quadraticTo(sx + px(1.38f), sy - px(4.1f), sx + px(1.55f), sy - px(2.25f))
        close()
    }
    drawPath(spire, Brush.horizontalGradient(listOf(Color(0xFF9E562C), Color(0xFFD4884E), Color(0xFF8C4A24)), sx - px(1.55f), sx + px(1.55f)))
    drawPath(spire, Color(0xFFF5B841), style = Stroke(px(0.05f)))
    for (r in 1..4) {
        val t = r / 5f
        val rw = px(1.45f * (1f - t * 0.65f))
        val ry = sy - px(2.25f + t * 2.85f)
        drawLine(Color(0x664A2714), Offset(sx - rw, ry), Offset(sx + rw, ry), px(0.05f))
    }
    // Amalaka ribbed disc & golden kalash
    drawRoundRect(Color(0xFFD49E48), Offset(sx - px(0.58f), sy - px(5.38f)), Size(px(1.16f), px(0.24f)), CornerRadius(px(0.12f)))
    drawCircle(Color(0xFFF5C249), px(0.22f), Offset(sx, sy - px(5.58f)))
    // Saffron dhwaja flag
    val fTop = sy - px(6.55f)
    drawLine(Color(0xFFD9B26F), Offset(sx, sy - px(5.78f)), Offset(sx, fTop), px(0.055f))
    val flutter = sin(clock * 5.2f + id) * px(0.16f)
    worldScratchPath.reset()
    val dhwaja = worldScratchPath.apply {
        moveTo(sx, fTop)
        lineTo(sx + px(1.15f), fTop + px(0.24f) + flutter)
        lineTo(sx, fTop + px(0.52f))
        close()
    }
    drawPath(dhwaja, Color(0xFFEB6B17))
}

private fun DrawScope.drawDravidianGopuram(sx: Float, sy: Float, px: (Float) -> Float, clock: Float, id: Int) {
    val tierColors = listOf(Color(0xFFB33E2B), Color(0xFF1F6E75), Color(0xFFD98B28), Color(0xFFB33E2B), Color(0xFF286E4E))
    // Wide granite gateway base
    drawRect(Color(0xFF5D534A), Offset(sx - px(2.35f), sy - px(1.85f)), Size(px(4.7f), px(1.85f)))
    drawRect(Color(0xFF1F1711), Offset(sx - px(0.68f), sy - px(1.45f)), Size(px(1.36f), px(1.45f)))
    // Pillared side accents
    for (p in listOf(-1.65f, -1.05f, 1.05f, 1.65f)) {
        drawRect(Color(0xFFC4B39B), Offset(sx + px(p - 0.1f), sy - px(1.75f)), Size(px(0.2f), px(1.55f)))
    }
    // Colorful stepped pyramidal Gopuram tiers
    var curY = sy - px(1.85f)
    tierColors.forEachIndexed { idx, col ->
        val w = px(4.4f - idx * 0.62f)
        val h = px(0.76f - idx * 0.05f)
        drawRect(col, Offset(sx - w * 0.5f, curY - h), Size(w, h))
        // Cream sculpted band highlights
        drawRect(Color(0xFFF3E2C1).copy(alpha = 0.72f), Offset(sx - w * 0.5f, curY - h), Size(w, px(0.11f)))
        val niches = (5 - idx).coerceAtLeast(2)
        for (n in 0 until niches) {
            val nx = sx - w * 0.36f + (w * 0.72f) * (n.toFloat() / (niches - 1).coerceAtLeast(1))
            drawCircle(Color(0xFFF5C249), px(0.09f), Offset(nx, curY - h * 0.45f))
        }
        curY -= h
    }
    // Barrel-vaulted shala roof crest with 5 golden kalasams
    drawRoundRect(Color(0xFFD98B28), Offset(sx - px(0.95f), curY - px(0.55f)), Size(px(1.9f), px(0.55f)), CornerRadius(px(0.25f)))
    for (k in -2..2) {
        val shimmer = 0.85f + sin(clock * 4f + k + id) * 0.15f
        drawCircle(Color(0xFFFFD54F).copy(alpha = shimmer), px(0.11f), Offset(sx + px(k * 0.32f), curY - px(0.68f)))
    }
}

private fun DrawScope.drawHimalayanGompa(sx: Float, sy: Float, px: (Float) -> Float, clock: Float, id: Int) {
    // Whitewashed inward-sloping stone monastery walls
    worldScratchPath.reset()
    val wall = worldScratchPath.apply {
        moveTo(sx - px(2.35f), sy)
        lineTo(sx - px(2.0f), sy - px(3.05f))
        lineTo(sx + px(2.0f), sy - px(3.05f))
        lineTo(sx + px(2.35f), sy)
        close()
    }
    drawPath(wall, Brush.verticalGradient(listOf(Color(0xFFF2ECE1), Color(0xFFD8D0C3)), sy - px(3.05f), sy))
    // Deep crimson parapet frieze band
    drawRect(Color(0xFF8C1E1E), Offset(sx - px(2.1f), sy - px(3.55f)), Size(px(4.2f), px(0.55f)))
    drawRect(Color(0xFFE0A42B), Offset(sx - px(2.1f), sy - px(3.62f)), Size(px(4.2f), px(0.12f)))
    // Black-framed recessed Himalayan windows
    for (wx in listOf(-1.25f, 0f, 1.25f)) {
        drawRect(Color(0xFF211C19), Offset(sx + px(wx - 0.30f), sy - px(2.45f)), Size(px(0.60f), px(0.75f)))
        drawRect(Color(0xFF523C28), Offset(sx + px(wx - 0.20f), sy - px(2.35f)), Size(px(0.40f), px(0.55f)))
    }
    // Red-framed temple doorway
    drawRect(Color(0xFF6E1A1A), Offset(sx - px(0.48f), sy - px(1.22f)), Size(px(0.96f), px(1.22f)))
    // Golden dharma wheel crest on roof
    drawCircle(Color(0xFFF5C249), px(0.32f), Offset(sx, sy - px(4.02f)), style = Stroke(px(0.08f)))
    drawCircle(Color(0xFFD98B28), px(0.10f), Offset(sx, sy - px(4.02f)))
    // Fluttering multicolored prayer flags string
    val flagCols = listOf(Color(0xFF1E5C9E), Color(0xFFF5F5F5), Color(0xFFC9342B), Color(0xFF2B7A4B), Color(0xFFF2B824))
    for (i in 0..4) {
        val fx = sx - px(1.8f) + i * px(0.9f)
        val sway = sin(clock * 6f + i + id) * px(0.10f)
        drawRect(flagCols[i], Offset(fx + sway, sy - px(4.55f)), Size(px(0.38f), px(0.48f)))
    }
    drawLine(Color(0xFFE0D6C5), Offset(sx - px(2.0f), sy - px(4.55f)), Offset(sx + px(2.0f), sy - px(4.55f)), px(0.03f))
}

private fun DrawScope.drawGurdwara(sx: Float, sy: Float, px: (Float) -> Float, clock: Float, id: Int) {
    // Ivory marble base & parapet arches
    drawRect(Color(0xFFEBE6DC), Offset(sx - px(2.25f), sy - px(2.55f)), Size(px(4.5f), px(2.55f)))
    drawRect(Color(0xFFD6CEC0), Offset(sx - px(2.4f), sy - px(0.42f)), Size(px(4.8f), px(0.42f)))
    for (ax in listOf(-1.35f, 0f, 1.35f)) {
        drawRoundRect(Color(0xFF3E342B), Offset(sx + px(ax - 0.36f), sy - px(1.55f)), Size(px(0.72f), px(1.13f)), CornerRadius(px(0.32f)))
    }
    // Marble cornice trim
    drawRect(Color(0xFFD5A65A), Offset(sx - px(2.35f), sy - px(2.65f)), Size(px(4.7f), px(0.16f)))
    // Gleaming ribbed golden onion dome (layered zero-allocation shading)
    val domeC = Offset(sx, sy - px(3.35f))
    drawCircle(Color(0xFF9E6B10), px(1.22f), domeC)
    drawCircle(Color(0xFFD99B26), px(1.06f), Offset(sx - px(0.10f), sy - px(3.45f)))
    drawCircle(Color(0xFFFFE57F), px(0.56f), Offset(sx - px(0.30f), sy - px(3.62f)))
    drawRect(Color(0xFFD99B26), Offset(sx - px(0.9f), sy - px(2.85f)), Size(px(1.8f), px(0.24f)))
    drawCircle(Color(0xFFFFE57F), px(0.18f), Offset(sx, sy - px(4.72f)))
    // Tall saffron-wrapped Nishan Sahib flagpole beside dome
    val pxPole = sx + px(2.05f)
    val topPole = sy - px(5.4f)
    drawLine(Color(0xFFEB7D17), Offset(pxPole, sy), Offset(pxPole, topPole), px(0.13f))
    val flutter = sin(clock * 4.8f + id) * px(0.18f)
    worldScratchPath.reset()
    val pennant = worldScratchPath.apply {
        moveTo(pxPole, topPole)
        lineTo(pxPole + px(1.05f), topPole + px(0.28f) + flutter)
        lineTo(pxPole, topPole + px(0.62f))
        close()
    }
    drawPath(pennant, Color(0xFFE86F1A))
}

private fun DrawScope.drawCoastalTemple(sx: Float, sy: Float, px: (Float) -> Float, clock: Float, id: Int) {
    // Whitewashed laterite shrine walls
    drawRect(Color(0xFFF2EAE0), Offset(sx - px(1.9f), sy - px(2.25f)), Size(px(3.8f), px(2.25f)))
    drawRect(Color(0xFF472F1F), Offset(sx - px(0.48f), sy - px(1.38f)), Size(px(0.96f), px(1.38f)))
    // Steep gabled terracotta Mangalore tiled roof
    worldScratchPath.reset()
    val roof = worldScratchPath.apply {
        moveTo(sx - px(2.45f), sy - px(2.15f))
        lineTo(sx, sy - px(3.95f))
        lineTo(sx + px(2.45f), sy - px(2.15f))
        close()
    }
    drawPath(roof, Brush.verticalGradient(listOf(Color(0xFF9C3F24), Color(0xFFC45533)), sy - px(3.95f), sy - px(2.15f)))
    drawLine(Color(0xFFE5B13A), Offset(sx, sy - px(3.95f)), Offset(sx, sy - px(4.32f)), px(0.08f))
    drawCircle(Color(0xFFF5C249), px(0.14f), Offset(sx, sy - px(4.42f)))
    // Tall stone Deepstambh oil-lamp pillar outside
    val lx = sx - px(2.35f)
    drawRect(Color(0xFF6B5D51), Offset(lx - px(0.12f), sy - px(2.4f)), Size(px(0.24f), px(2.4f)))
    for (ly in listOf(0.8f, 1.4f, 2.0f, 2.4f)) {
        val glow = 0.5f + sin(clock * 6.5f + ly + id) * 0.25f
        drawCircle(Color(0xFFFFD54F).copy(alpha = glow), px(0.15f), Offset(lx, sy - px(ly)))
    }
}

/**
 * High-Detail Interactive Roadside Pit-Stops:
 * Highway Diesel Pump Plaza, Sharma Ji Chai Dhaba, Express Pass Toll Plaza,
 * and Mistry Mechanic Repair Yard.
 */
fun DrawScope.drawPitStop(
    ps: PitStop,
    sx: Float,
    sy: Float,
    scale: Float,
    clock: Float
) {
    val px = { m: Float -> m * scale }

    // Grounded shadow + painted asphalt stopping bay strip
    drawRect(
        color = (if (ps.used) Color(0xFF4FA872) else Color(0xFFE89D3C)).copy(alpha = 0.45f),
        topLeft = Offset(sx - px(ps.width * 0.44f), sy - px(0.10f)),
        size = Size(px(ps.width * 0.88f), px(0.24f))
    )

    when (ps.type) {
        PitStopType.DIESEL_PUMP -> {
            // Soft asphalt forecourt pad & oil-stained concrete apron
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF42474D), Color(0xFF2B2F34)), sy - px(0.34f), sy + px(0.12f)),
                Offset(sx - px(4.6f), sy - px(0.34f)),
                Size(px(9.2f), px(0.46f)),
                CornerRadius(px(0.08f))
            )
            // Rear attendant glazed cabin with AC unit & warm interior light
            drawRoundRect(Color(0xFFD9DEE3), Offset(sx - px(3.95f), sy - px(2.58f)), Size(px(1.75f), px(2.42f)), CornerRadius(px(0.06f)))
            drawRect(Color(0xFF1A4B7A), Offset(sx - px(4.02f), sy - px(2.68f)), Size(px(1.90f), px(0.28f)))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF88B4CC), Color(0xFF33556B))), Offset(sx - px(3.72f), sy - px(2.14f)), Size(px(1.28f), px(0.92f)), CornerRadius(px(0.04f)))
            drawCircle(Color(0x66FFE082), px(0.42f), Offset(sx - px(3.08f), sy - px(1.68f)))
            drawRect(Color(0xFFC2C9D0), Offset(sx - px(3.98f), sy - px(1.62f)), Size(px(0.38f), px(0.28f)))

            // Warm downward canopy soffit LED light cones over the fuel bay!
            for (lx in listOf(-2.0f, 0f, 2.0f)) {
                worldScratchPath.reset()
                val cone = worldScratchPath.apply {
                    moveTo(sx + px(lx - 0.55f), sy - px(3.92f))
                    lineTo(sx + px(lx + 0.55f), sy - px(3.92f))
                    lineTo(sx + px(lx + 1.45f), sy - px(0.18f))
                    lineTo(sx + px(lx - 1.45f), sy - px(0.18f))
                    close()
                }
                drawPath(cone, Brush.verticalGradient(listOf(Color(0x40FFF3C4), Color(0x05FFF3C4)), sy - px(3.92f), sy - px(0.18f)))
            }
            // Heavy H-beam steel canopy columns with raised plinths & yellow-black crash guards
            for (cx in listOf(-2.75f, 2.45f)) {
                val colX = sx + px(cx)
                drawRect(
                    Brush.horizontalGradient(listOf(Color(0xFF383E46), Color(0xFF6B737D), Color(0xFF282C32)), colX, colX + px(0.36f)),
                    Offset(colX, sy - px(4.02f)),
                    Size(px(0.36f), px(3.86f))
                )
                // Raised concrete base plinth
                drawRoundRect(Color(0xFF9EA4AA), Offset(colX - px(0.14f), sy - px(0.36f)), Size(px(0.64f), px(0.36f)), CornerRadius(px(0.05f)))
                // Yellow/black safety stripes around column base
                for (st in 0..3) {
                    val syStripe = sy - px(1.18f - st * 0.22f)
                    drawRect(if (st % 2 == 0) Color(0xFFF5B82E) else Color(0xFF1F2226), Offset(colX - px(0.03f), syStripe), Size(px(0.42f), px(0.22f)))
                }
            }
            // 3D-perspective cantilevered canopy roof soffit + sloped fascia
            worldScratchPath.reset()
            val soffit = worldScratchPath.apply {
                moveTo(sx - px(3.92f), sy - px(4.06f))
                lineTo(sx - px(3.52f), sy - px(3.82f))
                lineTo(sx + px(3.52f), sy - px(3.82f))
                lineTo(sx + px(3.92f), sy - px(4.06f))
                close()
            }
            drawPath(soffit, Color(0xFF202A34))
            // Recessed glowing LED soffit light panels
            for (lx in listOf(-2.0f, 0f, 2.0f)) {
                drawRoundRect(Color(0xFFFFF8DC), Offset(sx + px(lx - 0.56f), sy - px(3.96f)), Size(px(1.12f), px(0.12f)), CornerRadius(px(0.04f)))
            }
            // Modern Highway Diesel cantilevered fascia with bevel highlight
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF246099), Color(0xFF143C63)), sy - px(5.05f), sy - px(4.02f)),
                Offset(sx - px(4.02f), sy - px(5.05f)),
                Size(px(8.04f), px(1.03f)),
                CornerRadius(px(0.09f))
            )
            // White pinstripe + crisp saffron band
            drawRect(Color(0xFFF2F5F8), Offset(sx - px(4.00f), sy - px(4.38f)), Size(px(8.00f), px(0.09f)))
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF59E22), Color(0xFFD9641A))), Offset(sx - px(4.00f), sy - px(4.29f)), Size(px(8.00f), px(0.28f)))
            drawSignText(sx, sy - px(4.52f), "हाईवे डीजल • HIGHWAY FUEL", px(0.36f), 0xFFF7F1E5.toInt())

            // Raised chamfered concrete fuel island with safety curb & yellow-black crash bollards
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFB5BBC0), Color(0xFF7D838A)), sy - px(0.34f), sy),
                Offset(sx - px(2.15f), sy - px(0.34f)),
                Size(px(4.30f), px(0.34f)),
                CornerRadius(px(0.07f))
            )
            drawRect(Color(0xFFF2B62D), Offset(sx - px(2.10f), sy - px(0.34f)), Size(px(4.20f), px(0.08f)))
            for (bolX in listOf(-2.05f, 2.05f)) {
                val bx = sx + px(bolX)
                drawRoundRect(Color(0xFFF2B62D), Offset(bx - px(0.09f), sy - px(1.08f)), Size(px(0.18f), px(0.76f)), CornerRadius(px(0.08f)))
                drawRect(Color(0xFF1F2226), Offset(bx - px(0.09f), sy - px(0.84f)), Size(px(0.18f), px(0.18f)))
                drawRect(Color(0xFF1F2226), Offset(bx - px(0.09f), sy - px(0.52f)), Size(px(0.18f), px(0.14f)))
            }

            // Twin realistic Multi-Product Dispensers (MPD) with backlit screens, fuel grade bars & sagging hoses
            for ((idx, dx) in listOf(-0.98f, 0.98f).withIndex()) {
                val baseX = sx + px(dx)
                // Metallic cabinet body + slight side depth
                drawRoundRect(
                    Brush.horizontalGradient(listOf(Color(0xFFBEC5CC), Color(0xFFECEFF1), Color(0xFF9EA6AD)), baseX - px(0.50f), baseX + px(0.50f)),
                    Offset(baseX - px(0.50f), sy - px(2.18f)),
                    Size(px(1.00f), px(1.86f)),
                    CornerRadius(px(0.08f))
                )
                drawRoundRect(
                    Color(0xFF1A4B7A),
                    Offset(baseX - px(0.54f), sy - px(2.26f)),
                    Size(px(1.08f), px(0.34f)),
                    CornerRadius(px(0.06f))
                )
                drawRect(if (idx == 0) Color(0xFFE56A1E) else Color(0xFF1E8750), Offset(baseX - px(0.50f), sy - px(1.92f)), Size(px(1.00f), px(0.12f)))
                // Backlit LCD price & litre meter panel
                drawRoundRect(Color(0xFF10161C), Offset(baseX - px(0.38f), sy - px(1.74f)), Size(px(0.76f), px(0.62f)), CornerRadius(px(0.04f)))
                drawRect(Color(0xFF4FFF8A), Offset(baseX - px(0.30f), sy - px(1.65f)), Size(px(0.60f), px(0.16f)))
                drawRect(Color(0xFFFFD54F), Offset(baseX - px(0.30f), sy - px(1.42f)), Size(px(0.46f), px(0.12f)))
                // Fuel-grade lower skirt & nozzle holster
                drawRoundRect(Color(0xFF1A4B7A), Offset(baseX - px(0.46f), sy - px(0.98f)), Size(px(0.92f), px(0.62f)), CornerRadius(px(0.05f)))
                drawRoundRect(Color(0xFF282D32), Offset(baseX + px(0.34f), sy - px(1.44f)), Size(px(0.20f), px(0.38f)), CornerRadius(px(0.04f)))
                // Draped sagging rubber fuel hoses with brass nozzle tips
                worldScratchPath.reset()
                val hose1 = worldScratchPath.apply {
                    moveTo(baseX + px(0.48f), sy - px(1.80f))
                    cubicTo(baseX + px(0.86f), sy - px(1.18f), baseX + px(0.78f), sy - px(0.52f), baseX + px(0.46f), sy - px(1.18f))
                }
                drawPath(hose1, Color(0xFF141618), style = Stroke(px(0.065f), cap = StrokeCap.Round))
                // Nozzle handle highlight
                drawLine(Color(if (idx == 0) 0xFFE56A1E else 0xFF2FA866), Offset(baseX + px(0.46f), sy - px(1.36f)), Offset(baseX + px(0.48f), sy - px(1.16f)), px(0.09f), StrokeCap.Round)
            }

            // Red fire-sand bucket rack on steel stand (classic Indian petrol bunk detail!)
            drawLine(Color(0xFF3E444A), Offset(sx + px(2.85f), sy - px(1.08f)), Offset(sx + px(3.65f), sy - px(1.08f)), px(0.06f))
            drawLine(Color(0xFF3E444A), Offset(sx + px(2.90f), sy - px(1.08f)), Offset(sx + px(2.90f), sy - px(0.10f)), px(0.05f))
            drawLine(Color(0xFF3E444A), Offset(sx + px(3.60f), sy - px(1.08f)), Offset(sx + px(3.60f), sy - px(0.10f)), px(0.05f))
            for (bi in 0..1) {
                val bkx = sx + px(3.06f + bi * 0.36f)
                worldScratchPath.reset()
                val bkt = worldScratchPath.apply {
                    moveTo(bkx - px(0.13f), sy - px(1.04f))
                    lineTo(bkx + px(0.13f), sy - px(1.04f))
                    lineTo(bkx + px(0.09f), sy - px(0.68f))
                    lineTo(bkx - px(0.09f), sy - px(0.68f))
                    close()
                }
                drawPath(bkt, Color(0xFFC92A2A))
            }

            // Vertical Air & Water tire inflation tower
            drawRoundRect(Color(0xFF1A4B7A), Offset(sx - px(2.26f), sy - px(2.02f)), Size(px(0.32f), px(1.70f)), CornerRadius(px(0.06f)))
            drawCircle(Color(0xFFF5F7FA), px(0.11f), Offset(sx - px(2.10f), sy - px(1.72f)))

            // Tall illuminated monolith price totem pylon
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF133A5E), Color(0xFF215B92), Color(0xFF0E2B47)), sx + px(3.85f), sx + px(5.15f)),
                Offset(sx + px(3.85f), sy - px(4.10f)),
                Size(px(1.30f), px(4.10f)),
                CornerRadius(px(0.12f))
            )
            drawRect(Color(0xFFE56A1E), Offset(sx + px(3.85f), sy - px(3.52f)), Size(px(1.30f), px(0.24f)))
            // Digital LED price rows
            val rows = listOf(
                Triple(3.08f, "D ₹94.2", 0xFF7BFF9B.toInt()),
                Triple(2.42f, "P ₹103.8", 0xFFFFE082.toInt()),
                Triple(1.76f, "CNG 76.5", 0xFF80D8FF.toInt())
            )
            rows.forEach { (hOff, txt, col) ->
                drawRoundRect(Color(0xFF0D141B), Offset(sx + px(3.98f), sy - px(hOff + 0.34f)), Size(px(1.04f), px(0.50f)), CornerRadius(px(0.04f)))
                drawSignText(sx + px(4.50f), sy - px(hOff), txt, px(0.22f), col)
            }
        }
        PitStopType.CHAI_DHABA -> {
            drawOval(Color(0x55000000), Offset(sx - px(3.65f), sy - px(0.28f)), Size(px(7.3f), px(0.52f)))
            // Raised mud-plaster courtyard plinth
            drawRoundRect(Color(0xFF6B533E), Offset(sx - px(3.45f), sy - px(0.20f)), Size(px(6.9f), px(0.22f)), CornerRadius(px(0.04f)))
            // Main weathered brick & warm lime-plaster dhaba wall
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFFA8784E), Color(0xFF7D5232), Color(0xFF593822)), sy - px(3.05f), sy - px(0.20f)),
                Offset(sx - px(3.05f), sy - px(3.05f)),
                Size(px(6.10f), px(2.85f))
            )
            // Subtle brick dado courses along lower wall
            for (br in 0..3) {
                val by = sy - px(0.45f + br * 0.22f)
                drawLine(Color(0x333B2010), Offset(sx - px(3.05f), by), Offset(sx + px(3.05f), by), px(0.03f))
            }
            // Arched open doorway revealing warm glowing kitchen interior
            worldScratchPath.reset()
            val archDoor = worldScratchPath.apply {
                moveTo(sx - px(1.02f), sy - px(0.20f))
                lineTo(sx - px(1.02f), sy - px(1.62f))
                quadraticTo(sx, sy - px(2.42f), sx + px(1.02f), sy - px(1.62f))
                lineTo(sx + px(1.02f), sy - px(0.20f))
                close()
            }
            drawPath(archDoor, Brush.verticalGradient(listOf(Color(0xFF4F2B12), Color(0xFF2B170A)), sy - px(2.2f), sy - px(0.2f)))
            drawPath(archDoor, Color(0xFF3E2212), style = Stroke(px(0.10f)))
            // Glowing pendant lamp inside doorway (zero-allocation layered halo)
            val doorLamp = Offset(sx, sy - px(1.42f))
            drawCircle(Color(0x28FFCC5C), px(1.08f), doorLamp)
            drawCircle(Color(0x3EFFCC5C), px(0.58f), doorLamp)
            drawCircle(Color(0xFFFFF8DC), px(0.09f), Offset(sx, sy - px(1.62f)))

            // Chimney stove pipe rising through corrugated roof with gentle smoke curls
            drawRect(Color(0xFF3B3F42), Offset(sx + px(1.68f), sy - px(4.65f)), Size(px(0.26f), px(1.25f)))
            drawRect(Color(0xFF232628), Offset(sx + px(1.60f), sy - px(4.70f)), Size(px(0.42f), px(0.10f)))
            for (i in 0..2) {
                val py = ((clock * 0.95f + i * 0.34f) % 1f) * px(1.9f)
                drawCircle(
                    Color(0xFFEAE3D5).copy(alpha = (1f - py / px(1.9f)) * 0.36f),
                    px(0.20f + i * 0.08f),
                    Offset(sx + px(1.81f) - py * 0.35f + sin(clock * 2.5f + i) * px(0.12f), sy - px(4.76f) - py)
                )
            }

            // Pitched corrugated GI sheet veranda roof with exposed timber rafters
            worldScratchPath.reset()
            val roof = worldScratchPath.apply {
                moveTo(sx - px(3.55f), sy - px(2.68f))
                lineTo(sx - px(3.15f), sy - px(3.72f))
                lineTo(sx + px(3.15f), sy - px(3.72f))
                lineTo(sx + px(3.55f), sy - px(2.68f))
                close()
            }
            drawPath(roof, Brush.verticalGradient(listOf(Color(0xFF9C4224), Color(0xFF702B16), Color(0xFF4F1D0E)), sy - px(3.72f), sy - px(2.68f)))
            for (ri in -8..8) {
                drawLine(Color(0x44210B04), Offset(sx + ri * px(0.36f), sy - px(3.70f)), Offset(sx + ri * px(0.41f), sy - px(2.69f)), px(0.05f))
            }
            // Vintage painted wooden fascia signboard
            drawRoundRect(Color(0xFF281A0E), Offset(sx - px(2.25f), sy - px(3.42f)), Size(px(4.50f), px(0.56f)), CornerRadius(px(0.06f)))
            drawRoundRect(Color(0xFFF2B63D), Offset(sx - px(2.20f), sy - px(3.37f)), Size(px(4.40f), px(0.46f)), CornerRadius(px(0.04f)), style = Stroke(px(0.035f)))
            drawSignText(sx, sy - px(3.04f), "शर्मा जी ढाबा • CHAI", px(0.34f), 0xFFFFE59E.toInt())

            // Festoon string of warm Edison bulbs casting glowing light halos
            worldScratchPath.reset()
            val stringPath = worldScratchPath.apply {
                moveTo(sx - px(3.35f), sy - px(2.66f))
                quadraticTo(sx, sy - px(2.42f), sx + px(3.35f), sy - px(2.66f))
            }
            drawPath(stringPath, Color(0xFF261C14), style = Stroke(px(0.035f)))
            for (i in 0..6) {
                val t = i / 6f
                val lx = sx - px(3.0f) + t * px(6.0f)
                val ly = sy - px(2.58f) + sin(t * Math.PI).toFloat() * px(0.14f)
                val glow = 0.62f + sin(clock * 4.2f + i) * 0.18f
                val lPt = Offset(lx, ly)
                drawCircle(Color(0xFFFFD54F).copy(alpha = glow * 0.16f), px(0.66f), lPt)
                drawCircle(Color(0xFFFFD54F).copy(alpha = glow * 0.30f), px(0.34f), lPt)
                drawCircle(Color(0xFFFFF8E1), px(0.075f), lPt)
            }

            // Classic woven wooden charpai cot + low stool with stainless steel chai tumblers
            val cotLeft = sx - px(2.95f)
            val cotRight = sx - px(1.38f)
            val cotTop = sy - px(0.62f)
            drawLine(Color(0xFF4F3019), Offset(cotLeft + px(0.08f), cotTop), Offset(cotLeft + px(0.08f), sy - px(0.08f)), px(0.10f))
            drawLine(Color(0xFF4F3019), Offset(cotRight - px(0.08f), cotTop), Offset(cotRight - px(0.08f), sy - px(0.08f)), px(0.10f))
            drawRoundRect(Color(0xFF8C5B32), Offset(cotLeft, cotTop - px(0.07f)), Size(cotRight - cotLeft, px(0.14f)), CornerRadius(px(0.04f)))
            // Cross-woven jute charpai webbing
            for (w in 0..5) {
                val wx = cotLeft + px(0.14f) + w * px(0.24f)
                drawLine(Color(0xFFD6B982), Offset(wx, cotTop - px(0.05f)), Offset(wx + px(0.12f), cotTop + px(0.05f)), px(0.03f))
            }
            // Low stool with tiny gleaming tea tumblers
            drawLine(Color(0xFF6B4423), Offset(sx - px(1.18f), sy - px(0.46f)), Offset(sx - px(0.66f), sy - px(0.46f)), px(0.07f))
            drawLine(Color(0xFF472C16), Offset(sx - px(1.10f), sy - px(0.46f)), Offset(sx - px(1.10f), sy - px(0.08f)), px(0.06f))
            drawLine(Color(0xFF472C16), Offset(sx - px(0.74f), sy - px(0.46f)), Offset(sx - px(0.74f), sy - px(0.08f)), px(0.06f))
            drawRect(Color(0xFFD9DEE3), Offset(sx - px(1.00f), sy - px(0.64f)), Size(px(0.10f), px(0.16f)))
            drawRect(Color(0xFFD9DEE3), Offset(sx - px(0.84f), sy - px(0.64f)), Size(px(0.10f), px(0.16f)))

            // Stone clay tandoor hearth + brass tea kettle + glowing amber coals + rising steam
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF8C4223), Color(0xFFB55D37), Color(0xFF6E3119)), sx + px(1.15f), sx + px(2.35f)),
                Offset(sx + px(1.15f), sy - px(1.22f)),
                Size(px(1.20f), px(1.08f)),
                CornerRadius(px(0.16f))
            )
            drawOval(Color(0xFF28120A), Offset(sx + px(1.38f), sy - px(1.18f)), Size(px(0.74f), px(0.28f)))
            val coalPt = Offset(sx + px(1.75f), sy - px(1.05f))
            drawCircle(Color(0x44FF5A10), px(0.42f), coalPt)
            drawCircle(Color(0xCCFFA024), px(0.24f), coalPt)
            // Brass tea kettle on side burner
            drawCircle(Color(0xFFD9A641), px(0.20f), Offset(sx + px(2.58f), sy - px(0.86f)))
            drawRect(Color(0xFF593822), Offset(sx + px(2.38f), sy - px(0.66f)), Size(px(0.42f), px(0.56f)))
            for (i in 0..2) {
                val py = ((clock * 1.15f + i * 0.35f) % 1f) * px(1.65f)
                drawCircle(
                    Color(0xFFF3E6CF).copy(alpha = (1f - py / px(1.65f)) * 0.44f),
                    px(0.22f + i * 0.08f),
                    Offset(sx + px(2.58f) + sin(clock * 3f + i) * px(0.18f), sy - px(1.08f) - py)
                )
            }
            // Stacked firewood logs next to tandoor
            for (ly in 0..1) {
                for (lx in 0..(2 - ly)) {
                    drawCircle(Color(0xFF5A3B23), px(0.11f), Offset(sx + px(2.96f + lx * 0.21f + ly * 0.10f), sy - px(0.22f + ly * 0.18f)))
                    drawCircle(Color(0xFF9C7650), px(0.06f), Offset(sx + px(2.96f + lx * 0.21f + ly * 0.10f), sy - px(0.22f + ly * 0.18f)))
                }
            }
        }
        PitStopType.TOLL_NAKA -> {
            // Left chamfered concrete safety bullnose & reflective chevrons
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF3E444A), Color(0xFF6B727A))),
                Offset(sx - px(3.65f), sy - px(1.08f)),
                Size(px(0.84f), px(1.08f)),
                CornerRadius(px(0.18f))
            )
            for (st in 0..2) {
                drawRect(if (st % 2 == 0) Color(0xFFF5B82E) else Color(0xFF1D2024), Offset(sx - px(3.58f), sy - px(0.88f - st * 0.22f)), Size(px(0.70f), px(0.20f)))
            }
            // Heavy steel canopy columns with bases
            for (colX in listOf(-3.28f, 2.86f)) {
                drawRect(Brush.horizontalGradient(listOf(Color(0xFF30363C), Color(0xFF59626B), Color(0xFF23282D)), sx + px(colX), sx + px(colX + 0.36f)), Offset(sx + px(colX), sy - px(4.65f)), Size(px(0.36f), px(4.65f)))
            }
            // Diagonal steel-truss overhead gantry above fascia
            drawLine(Color(0xFF3B434B), Offset(sx - px(3.6f), sy - px(5.48f)), Offset(sx + px(3.6f), sy - px(5.48f)), px(0.09f))
            for (tr in -3..2) {
                val tx = sx + tr * px(1.18f)
                drawLine(Color(0xFF47505A), Offset(tx, sy - px(4.85f)), Offset(tx + px(0.58f), sy - px(5.48f)), px(0.055f))
                drawLine(Color(0xFF47505A), Offset(tx + px(0.58f), sy - px(5.48f)), Offset(tx + px(1.18f), sy - px(4.85f)), px(0.055f))
            }
            // Octagonal glazed operator toll booth cabin with cantilevered hood & AC unit
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF213646), Color(0xFF34566E), Color(0xFF1A2B38)), sx + px(1.00f), sx + px(3.22f)),
                Offset(sx + px(1.00f), sy - px(3.22f)),
                Size(px(2.22f), px(3.22f)),
                CornerRadius(px(0.10f))
            )
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9AC6DB), Color(0xFF46738A))), Offset(sx + px(1.22f), sy - px(2.68f)), Size(px(1.78f), px(0.98f)), CornerRadius(px(0.05f)))
            drawCircle(Color(0x55FFF5D6), px(0.45f), Offset(sx + px(2.10f), sy - px(2.18f)))
            drawRect(Color(0xFFCFD6DC), Offset(sx + px(2.68f), sy - px(1.90f)), Size(px(0.54f), px(0.36f)))
            drawRoundRect(Color(0xFF1A4B7A), Offset(sx + px(0.84f), sy - px(3.38f)), Size(px(2.54f), px(0.24f)), CornerRadius(px(0.04f)))

            // Express Pass overhead portal canopy with bevel highlight
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF215E96), Color(0xFF133B61)), sy - px(4.92f), sy - px(3.84f)),
                Offset(sx - px(3.92f), sy - px(4.92f)),
                Size(px(7.84f), px(1.08f)),
                CornerRadius(px(0.08f))
            )
            drawRect(Color(0xFFF5A623), Offset(sx - px(3.90f), sy - px(4.14f)), Size(px(7.80f), px(0.30f)))
            // Overhead green/red lane arrow LED housing (boom barrier itself renders in foreground across lane!)
            val laneGreen = ps.used || ps.barrierLift > 0.35f
            drawRoundRect(Color(0xFF12161A), Offset(sx - px(2.22f), sy - px(3.82f)), Size(px(0.74f), px(0.54f)), CornerRadius(px(0.05f)))
            drawCircle(if (laneGreen) Color(0xFF4BFF84) else Color(0xFFFF4A3D), px(0.22f), Offset(sx - px(1.85f), sy - px(3.55f)))
            drawSignText(sx + px(0.25f), sy - px(4.36f), "EXPRESS PASS • टोल प्लाज़ा", px(0.34f), 0xFFF3E6CF.toInt())
        }
        PitStopType.REPAIR_YARD -> {
            drawOval(Color(0x55000000), Offset(sx - px(3.45f), sy - px(0.26f)), Size(px(6.9f), px(0.48f)))
            // Pitched rusted corrugated-tin workshop shed with structural frame
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF4F4A44), Color(0xFF332F2B)), sy - px(3.32f), sy),
                Offset(sx - px(2.95f), sy - px(3.32f)),
                Size(px(5.90f), px(3.32f))
            )
            // Sloped shed roof overhang
            worldScratchPath.reset()
            val shedRoof = worldScratchPath.apply {
                moveTo(sx - px(3.45f), sy - px(3.26f))
                lineTo(sx - px(3.05f), sy - px(4.10f))
                lineTo(sx + px(3.05f), sy - px(4.10f))
                lineTo(sx + px(3.45f), sy - px(3.26f))
                close()
            }
            drawPath(shedRoof, Brush.verticalGradient(listOf(Color(0xFF1F6E6A), Color(0xFF134845)), sy - px(4.10f), sy - px(3.26f)))
            for (ri in -6..6) {
                drawLine(Color(0x330B2624), Offset(sx + ri * px(0.46f), sy - px(4.08f)), Offset(sx + ri * px(0.51f), sy - px(3.27f)), px(0.045f))
            }
            // Half-rolled metal shutter revealing glowing warm interior bay & workbench
            drawRect(Brush.verticalGradient(listOf(Color(0xFF28221D), Color(0xFF1A1612))), Offset(sx - px(1.68f), sy - px(2.38f)), Size(px(2.50f), px(2.38f)))
            // Glowing workshop lamp pool inside bay (zero-allocation layered halo)
            val shopLamp = Offset(sx - px(0.43f), sy - px(1.45f))
            drawCircle(Color(0x1CFFD180), px(1.30f), shopLamp)
            drawCircle(Color(0x2EFFD180), px(0.70f), shopLamp)
            // Partially rolled corrugated shutter at top of bay
            drawRect(Color(0xFF565E66), Offset(sx - px(1.68f), sy - px(2.38f)), Size(px(2.50f), px(0.82f)))
            for (r in 0..3) {
                val ry = sy - px(2.28f - r * 0.18f)
                drawLine(Color(0xFF333940), Offset(sx - px(1.66f), ry), Offset(sx + px(0.80f), ry), px(0.04f))
            }
            // Leaning heavy-tread truck tires with bolted steel rims
            for (t in 0..1) {
                val tx = sx + px(1.48f + t * 0.56f)
                val tr = px(0.48f)
                drawCircle(Color(0xFF141618), tr, Offset(tx, sy - tr))
                drawCircle(Color(0xFF2E3236), tr * 0.80f, Offset(tx, sy - tr), style = Stroke(px(0.05f)))
                drawCircle(Color(0xFF9EA5AC), tr * 0.44f, Offset(tx, sy - tr))
                drawCircle(Color(0xFF1A1C1F), tr * 0.16f, Offset(tx, sy - tr))
            }
            // Ribbed blue & red 200L oil drums + red hydraulic trolley jack
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF143C6E), Color(0xFF266BB8), Color(0xFF0E2C52)), sx - px(2.68f), sx - px(1.94f)), Offset(sx - px(2.68f), sy - px(1.18f)), Size(px(0.74f), px(1.18f)), CornerRadius(px(0.06f)))
            drawLine(Color(0xFF0B2240), Offset(sx - px(2.68f), sy - px(0.82f)), Offset(sx - px(1.94f), sy - px(0.82f)), px(0.04f))
            drawLine(Color(0xFF0B2240), Offset(sx - px(2.68f), sy - px(0.40f)), Offset(sx - px(1.94f), sy - px(0.40f)), px(0.04f))
            drawLine(Color(0xFFC9342B), Offset(sx - px(1.0f), sy - px(0.18f)), Offset(sx - px(0.25f), sy - px(0.18f)), px(0.12f))
            drawCircle(Color(0xFF1B1E22), px(0.08f), Offset(sx - px(0.95f), sy - px(0.08f)))
            drawCircle(Color(0xFF1B1E22), px(0.08f), Offset(sx - px(0.32f), sy - px(0.08f)))
            // Animated welding arc spark flash inside bay!
            if ((clock * 5f).toInt() % 3 == 0) {
                val sparkPt = Offset(sx - px(0.45f), sy - px(0.92f))
                drawCircle(Color(0x4480D8FF), px(0.56f), sparkPt)
                drawCircle(Color(0xAAFFFFFF), px(0.24f), sparkPt)
            }
            // Vintage garage signboard
            drawRoundRect(Color(0xFF123836), Offset(sx - px(2.45f), sy - px(3.86f)), Size(px(4.90f), px(0.52f)), CornerRadius(px(0.05f)))
            drawRoundRect(Color(0xFFF2B63D), Offset(sx - px(2.40f), sy - px(3.81f)), Size(px(4.80f), px(0.42f)), CornerRadius(px(0.04f)), style = Stroke(px(0.03f)))
            drawSignText(sx, sy - px(3.50f), "मिस्त्री गैराज • TYRE & WELDING", px(0.32f), 0xFFF3E6CF.toInt())
        }
    }
}

private fun lightenColorSimple(c: Color): Color = Color(
    red = (c.red + (1f - c.red) * 0.34f).coerceIn(0f, 1f),
    green = (c.green + (1f - c.green) * 0.34f).coerceIn(0f, 1f),
    blue = (c.blue + (1f - c.blue) * 0.34f).coerceIn(0f, 1f),
    alpha = c.alpha
)

private fun DrawScope.drawSignText(x: Float, y: Float, text: String, textSizePx: Float, colorInt: Int) {
    drawContext.canvas.nativeCanvas.drawText(
        text,
        x,
        y,
        CanvasPaintCache.signTextPaint.apply {
            color = colorInt
            textSize = textSizePx.coerceIn(10f, 22f)
        }
    )
}

/**
 * Draws the physical blocking toll boom barrier, yellow stop box, stanchion housing,
 * flashing red/green beacon, and snapped splinters directly IN FRONT of the truck lane.
 */
fun DrawScope.drawTollForegroundBarrier(
    ps: PitStop,
    sx: Float,
    sy: Float,
    scale: Float,
    clock: Float
) {
    val px = { m: Float -> m * scale }
    val stopX = sx - px(1.15f)
    val laneOpen = ps.used || ps.barrierLift > 0.45f
    val blink = ((sin(clock * 7.5f) + 1f) * 0.5f)

    // Bold painted yellow-white stop bar on asphalt directly ahead of the boom
    drawRect(Color(0xCCF5B82E), Offset(stopX - px(2.35f), sy - px(0.08f)), Size(px(2.15f), px(0.16f)))
    drawRect(Color(0xCCFFFFFF), Offset(stopX - px(0.15f), sy - px(0.18f)), Size(px(0.28f), px(0.36f)))

    // Foreground steel boom pedestal stanchion & safety bollards anchored at near curb
    val postX = stopX + px(0.12f)
    drawOval(Color(0x55000000), Offset(postX - px(0.48f), sy - px(0.14f)), Size(px(0.96f), px(0.30f)))
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF1F2429), Color(0xFF47505A), Color(0xFF1A1E22)), postX - px(0.28f), postX + px(0.28f)),
        Offset(postX - px(0.28f), sy - px(1.78f)),
        Size(px(0.56f), px(1.78f)),
        CornerRadius(px(0.06f))
    )
    drawRect(Color(0xFFF5B82E), Offset(postX - px(0.26f), sy - px(1.52f)), Size(px(0.52f), px(0.30f)))
    // Pedestal beacon light
    val beaconCol = when {
        ps.snappedBarrier -> Color(0xFFFF3D32).copy(alpha = 0.45f + blink * 0.55f)
        laneOpen -> Color(0xFF4BFF84)
        else -> Color(0xFFFF4A3D).copy(alpha = 0.55f + blink * 0.45f)
    }
    drawCircle(beaconCol.copy(alpha = 0.35f), px(0.36f), Offset(postX, sy - px(1.94f)))
    drawCircle(beaconCol, px(0.16f), Offset(postX, sy - px(1.94f)))

    // Physical striped red/white lowering boom arm spanning directly across vehicle path!
    val pivot = Offset(postX, sy - px(1.42f))
    if (ps.snappedBarrier) {
        // Broken snapped boom splintered downward & hanging off pedestal!
        rotate(degrees = 26f, pivot = pivot) {
            drawLine(Color(0xFFF3E6CF), pivot, Offset(pivot.x - px(1.65f), pivot.y), px(0.20f), StrokeCap.Round)
            drawLine(Color(0xFFD94A38), Offset(pivot.x - px(0.45f), pivot.y), Offset(pivot.x - px(1.05f), pivot.y), px(0.20f))
        }
        // Fallen broken half lying on roadside
        drawLine(Color(0xFFF3E6CF), Offset(stopX + px(1.2f), sy - px(0.08f)), Offset(stopX + px(3.15f), sy - px(0.22f)), px(0.18f), StrokeCap.Round)
        drawLine(Color(0xFFD94A38), Offset(stopX + px(1.75f), sy - px(0.12f)), Offset(stopX + px(2.35f), sy - px(0.16f)), px(0.18f))
        drawSignText(stopX - px(0.4f), sy - px(2.35f), "BARRIER BROKEN • RTO FINE", px(0.28f), 0xFFFF7A6B.toInt())
    } else {
        val liftDeg = ps.barrierLift * 84f
        rotate(degrees = liftDeg, pivot = pivot) {
            val armLen = px(4.65f)
            drawLine(Color(0x33000000), Offset(pivot.x, pivot.y + px(0.08f)), Offset(pivot.x - armLen, pivot.y + px(0.08f)), px(0.24f), StrokeCap.Round)
            drawLine(Color(0xFFF5EFE6), pivot, Offset(pivot.x - armLen, pivot.y), px(0.22f), StrokeCap.Round)
            for (i in 0..4) {
                val rx = pivot.x - px(0.55f + i * 0.88f)
                drawLine(Color(0xFFD9382E), Offset(rx, pivot.y), Offset(rx - px(0.44f), pivot.y), px(0.22f))
            }
            // Reflective LED warning nodes along boom arm
            if (!laneOpen) {
                for (i in 1..3) {
                    val lx = pivot.x - px(i * 1.25f)
                    drawCircle(Color(0xFFFF4A3D).copy(alpha = 0.45f + blink * 0.55f), px(0.11f), Offset(lx, pivot.y))
                }
            }
        }
        if (!laneOpen) {
            drawSignText(stopX - px(0.95f), sy - px(2.15f), "STOP • TOLL AHEAD", px(0.29f), 0xFFFFE59E.toInt())
        }
    }
}
