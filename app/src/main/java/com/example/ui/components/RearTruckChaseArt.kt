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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.CargoType
import com.example.game.PaintLivery
import com.example.game.TruckSpec
import kotlin.math.sin

/**
 * High-detail 2.5D Rear-Chase Indian Lorry renderer (classic bonneted highway lorry inspired).
 * Draws dual rear tires, live differential housing, swinging rubber mud flaps, steel chevron
 * bumper, glass brake/tail lamps, painted "HORN OK PLEASE" tailgate, tarpaulin dome,
 * exhaust pipe, rust oxidation patina, and road-pinned ambient shadow.
 */
private val rearBeamL = Path()
private val rearBeamR = Path()
private val rearScratchPath = Path()

fun DrawScope.drawRearChaseTruck(
    centerX: Float,
    groundY: Float,
    truckScale: Float,
    truck: TruckSpec,
    paint: PaintLivery,
    cargo: CargoType,
    leanRad: Float,
    bounceY: Float,
    steerAngle: Float,
    speedKmh: Float,
    braking: Boolean,
    headlampOn: Boolean,
    brakeTemp: Float,
    rustLevel: Float,
    tireHealth: Float,
    strapIntegrity: Float,
    lotusTrimEnabled: Boolean,
    clock: Float,
    hornWave: Float,
    vibrationY: Float = 0f,
    slogan: String = "HORN OK PLEASE"
) {
    val s = truckScale
    val isHeavy = truck.maxCrates >= 9
    val halfW = (if (isHeavy) 1.06f else if (truck.maxCrates >= 6) 0.96f else 0.78f) * s
    val bodyH = (if (isHeavy) 2.22f else if (truck.maxCrates >= 6) 1.98f else 1.56f) * s
    val wheelR = 0.44f * s
    val tireW = (if (isHeavy) 0.40f else 0.34f) * s

    // 1. Soft Grounded Ambient Contact Shadow pinned strictly onto tarmac surface (zero radialGradient!)
    drawOval(Color(0x38000000), Offset(centerX - halfW * 1.28f, groundY - wheelR * 0.40f), Size(halfW * 2.56f, wheelR * 0.62f))
    drawOval(Color(0x52000000), Offset(centerX - halfW * 0.94f, groundY - wheelR * 0.30f), Size(halfW * 1.88f, wheelR * 0.40f))

    // Forward headlamp glow halo spilling onto the highway tarmac ahead of the truck
    if (headlampOn) {
        val beamL = rearBeamL.apply {
            reset()
            moveTo(centerX - halfW * 0.78f, groundY - wheelR * 0.35f)
            lineTo(centerX - halfW * 2.1f, groundY - s * 2.6f)
            lineTo(centerX - halfW * 0.3f, groundY - s * 2.6f)
            close()
        }
        val beamR = rearBeamR.apply {
            reset()
            moveTo(centerX + halfW * 0.78f, groundY - wheelR * 0.35f)
            lineTo(centerX + halfW * 2.1f, groundY - s * 2.6f)
            lineTo(centerX + halfW * 0.3f, groundY - s * 2.6f)
            close()
        }
        val glow = Brush.verticalGradient(
            listOf(Color.Transparent, Color(0x28FFE29A), Color(0x55FFE29A)),
            startY = groundY - s * 2.6f,
            endY = groundY
        )
        drawPath(beamL, glow)
        drawPath(beamR, glow)
    }

    val idleVib = sin(clock * 28f) * (if (speedKmh > 3f) 0.008f else 0.015f) * s
    val pivotY = groundY - wheelR * 0.72f + bounceY + vibrationY + idleVib

    withTransform({
        translate(centerX, pivotY)
        rotate(degrees = Math.toDegrees(leanRad.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        val chassisY = -wheelR * 0.16f
        val mudSway = -steerAngle * 0.14f * s + sin(clock * (4f + speedKmh * 0.18f)) * (0.015f * s)

        // 2. Dual Rear Tires (Left & Right) + Tread Grooves + Hot Brake Drum Glow
        val tireColor = if (tireHealth > 0.42f) Color(0xFF141517) else Color(0xFF282420)
        val grooveCol = if (tireHealth > 0.45f) Color(0xFF2E3136) else Color(0xFF3E3833)
        for (sideIdx in 0..1) {
            val side = if (sideIdx == 0) -1f else 1f
            val outerX = side * (halfW - tireW * 0.42f)
            val innerX = side * (halfW - tireW * 1.15f)
            val tireTop = -wheelR * 0.62f
            val tireH = wheelR * 1.38f

            // Inner dual tire (deeper shadow)
            if (truck.maxCrates >= 6) {
                drawRoundRect(
                    Color(0xFF0E0F11),
                    Offset(innerX - tireW * 0.38f, tireTop),
                    Size(tireW * 0.76f, tireH),
                    CornerRadius(s * 0.08f)
                )
            }
            // Outer tire with tread bands
            drawRoundRect(
                tireColor,
                Offset(outerX - tireW * 0.46f, tireTop),
                Size(tireW * 0.92f, tireH),
                CornerRadius(s * 0.09f)
            )
            // Rotating tread ribs
            val phase = (clock * (speedKmh * 0.9f)) % 1f
            for (g in 0..3) {
                val gy = tireTop + tireH * (((g / 4f) + phase * 0.25f) % 1f)
                drawLine(
                    grooveCol,
                    Offset(outerX - tireW * 0.38f, gy),
                    Offset(outerX + tireW * 0.38f, gy),
                    s * 0.032f
                )
            }
            // Brake heat amber/red glow emanating inside inner rim (zero radialGradient!)
            if (brakeTemp > 0.45f) {
                val alpha = ((brakeTemp - 0.45f) / 0.55f).coerceIn(0f, 0.85f)
                val bPt = Offset(side * (halfW - tireW * 0.95f), tireTop + tireH * 0.45f)
                drawCircle(Color(0xFFFF6D00).copy(alpha = alpha * 0.28f), s * 0.34f, bPt)
                drawCircle(Color(0xFFFF9100).copy(alpha = alpha * 0.48f), s * 0.18f, bPt)
            }

            // Rubber swinging Mud Flap
            val flapPath = rearScratchPath.apply {
                reset()
                moveTo(outerX - tireW * 0.45f, chassisY + s * 0.02f)
                lineTo(outerX + tireW * 0.45f, chassisY + s * 0.02f)
                lineTo(outerX + tireW * 0.44f + mudSway, chassisY + wheelR * 1.18f)
                lineTo(outerX - tireW * 0.44f + mudSway, chassisY + wheelR * 1.18f)
                close()
            }
            drawPath(flapPath, Color(0xFF17191C))
            drawLine(
                Color(0xFFD9B24A).copy(alpha = 0.7f),
                Offset(outerX - tireW * 0.34f + mudSway * 0.9f, chassisY + wheelR * 1.06f),
                Offset(outerX + tireW * 0.34f + mudSway * 0.9f, chassisY + wheelR * 1.06f),
                s * 0.028f
            )
        }

        // 3. Rear Differential Axle Beam, Pumpkin Housing & Leaf Springs
        val axleY = -wheelR * 0.05f
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3E4246), Color(0xFF181A1D)), axleY - s * 0.09f, axleY + s * 0.09f),
            topLeft = Offset(-halfW * 0.78f, axleY - s * 0.08f),
            size = Size(halfW * 1.56f, s * 0.16f)
        )
        drawCircle(Color(0xFF23262A), s * 0.22f, Offset(0f, axleY))
        drawCircle(Color(0xFF3A3E44), s * 0.14f, Offset(0f, axleY))
        // Twin angled leaf-spring shackles
        drawLine(Color(0xFF4A4640), Offset(-halfW * 0.56f, chassisY - s * 0.14f), Offset(-halfW * 0.56f, axleY), s * 0.07f)
        drawLine(Color(0xFF4A4640), Offset(halfW * 0.56f, chassisY - s * 0.14f), Offset(halfW * 0.56f, axleY), s * 0.07f)

        // 4. Heavy Galvanized Rear Steel Bumper + Caution Chevrons + License Plate
        val bmpTop = chassisY - s * 0.28f
        val bmpH = s * 0.26f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF4F545A), Color(0xFF22252A)), bmpTop, bmpTop + bmpH),
            topLeft = Offset(-halfW * 0.98f, bmpTop),
            size = Size(halfW * 1.96f, bmpH),
            cornerRadius = CornerRadius(s * 0.03f)
        )
        // Yellow/black hazard chevrons on outer wings
        for (i in 0..3) {
            drawRect(Color(0xFFE5B13A), Offset(-halfW * 0.92f + i * s * 0.10f, bmpTop + s * 0.05f), Size(s * 0.055f, bmpH - s * 0.10f))
            drawRect(Color(0xFFE5B13A), Offset(halfW * 0.92f - (i + 1) * s * 0.10f, bmpTop + s * 0.05f), Size(s * 0.055f, bmpH - s * 0.10f))
        }
        // Commercial yellow Indian License Plate ("MH 12 BP 1968")
        val plateW = s * 0.62f
        val plateH = s * 0.17f
        drawRoundRect(Color(0xFFF2C230), Offset(-plateW * 0.5f, bmpTop + s * 0.045f), Size(plateW, plateH), CornerRadius(s * 0.02f))
        drawRoundRect(Color(0xFF1A1C1F), Offset(-plateW * 0.5f, bmpTop + s * 0.045f), Size(plateW, plateH), CornerRadius(s * 0.02f), style = Stroke(s * 0.015f))

        // 5. Recessed Glass Tail-Light Pods (Brake, Amber Turn, White Reverse)
        for (sideIdx in 0..1) {
            val side = if (sideIdx == 0) -1f else 1f
            val podX = side * (halfW * 0.72f)
            val podY = bmpTop - s * 0.06f
            drawRoundRect(Color(0xFF141618), Offset(podX - s * 0.19f, podY - s * 0.11f), Size(s * 0.38f, s * 0.13f), CornerRadius(s * 0.02f))
            val brakeCol = if (braking) Color(0xFFFF362B) else Color(0xFF7D211B)
            drawCircle(brakeCol, s * 0.055f, Offset(podX - side * s * 0.08f, podY - s * 0.045f))
            drawCircle(Color(0xFFE89D24), s * 0.045f, Offset(podX + side * s * 0.07f, podY - s * 0.045f))
            if (braking) {
                val tPt = Offset(podX - side * s * 0.08f, podY - s * 0.045f)
                drawCircle(Color(0x30FF362B), s * 0.36f, tPt)
                drawCircle(Color(0x58FF362B), s * 0.19f, tPt)
            }
        }

        // 6. Vertical Chrome Exhaust Stack on Left Side (slightly foreshortened)
        val exX = -halfW - s * 0.06f
        val exTop = bmpTop - bodyH * 0.96f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF474C52), Color(0xFFD5DBE0), Color(0xFF3E4246)), exX - s * 0.04f, exX + s * 0.05f),
            topLeft = Offset(exX - s * 0.04f, exTop),
            size = Size(s * 0.09f, bodyH * 0.88f),
            cornerRadius = CornerRadius(s * 0.03f)
        )

        // 7. 2.5D Rear Cargo Body (slightly wider base -> narrower roof for perspective depth!)
        val bedBottom = bmpTop - s * 0.10f
        val bedTop = bedBottom - bodyH
        val topHalfW = halfW * 0.93f
        val bodyShiftX = steerAngle * s * 0.12f // slight yaw depth shift on steering!

        // Top rounded canvas tarpaulin dome receding slightly forward
        val tarpPath = rearScratchPath.apply {
            reset()
            moveTo(-topHalfW + bodyShiftX, bedTop + s * 0.18f)
            quadraticTo(bodyShiftX, bedTop - s * 0.24f, topHalfW + bodyShiftX, bedTop + s * 0.18f)
            lineTo(topHalfW + bodyShiftX, bedTop + s * 0.42f)
            lineTo(-topHalfW + bodyShiftX, bedTop + s * 0.42f)
            close()
        }
        drawPath(
            tarpPath,
            Brush.verticalGradient(
                listOf(Color(0xFF5D6659), Color(0xFF3D453B), Color(0xFF282E28)),
                startY = bedTop - s * 0.24f,
                endY = bedTop + s * 0.42f
            )
        )
        // Rope tie-downs across tarpaulin crest
        val ropeCol = when {
            strapIntegrity > 0.65f -> Color(0xFFCBB282)
            strapIntegrity > 0.35f -> Color(0xFFE59824)
            else -> Color(0xFFD94436)
        }
        for (r in -2..2) {
            val rx = r * topHalfW * 0.38f + bodyShiftX
            drawLine(ropeCol.copy(alpha = 0.8f), Offset(rx, bedTop - s * 0.03f), Offset(rx, bedBottom - s * 0.08f), s * 0.022f)
        }

        // Main Hand-Painted Steel & Timber Tailgate Panel
        val gatePath = rearScratchPath.apply {
            reset()
            moveTo(-halfW, bedBottom)
            lineTo(-topHalfW + bodyShiftX, bedTop + s * 0.30f)
            lineTo(topHalfW + bodyShiftX, bedTop + s * 0.30f)
            lineTo(halfW, bedBottom)
            close()
        }
        drawPath(
            gatePath,
            Brush.verticalGradient(
                listOf(darkenColorRear(paint.bodyColor, 0.08f), paint.bodyColor, darkenColorRear(paint.bodyColor, 0.32f)),
                startY = bedTop + s * 0.30f,
                endY = bedBottom
            )
        )
        // Subtle slatted horizontal wood plank grooves in upper half
        val slatTop = bedTop + s * 0.34f
        val slatBot = bedTop + bodyH * 0.56f
        for (p in 0..3) {
            val f = p / 4f
            val py = slatTop + (slatBot - slatTop) * f
            val hw = topHalfW + (halfW - topHalfW) * f
            val sx = bodyShiftX * (1f - f)
            drawLine(Color(0x44000000), Offset(-hw + sx, py), Offset(hw + sx, py), s * 0.024f)
            drawLine(Color(0x18FFFFFF), Offset(-hw + sx, py + s * 0.02f), Offset(hw + sx, py + s * 0.02f), s * 0.015f)
        }
        // Subtle cargo box peeks just under tarpaulin hem
        drawRect(cargo.crateColor.copy(alpha = 0.55f), Offset(-topHalfW * 0.65f + bodyShiftX, bedTop + s * 0.22f), Size(topHalfW * 0.48f, s * 0.14f))
        drawRect(cargo.crateColor.copy(alpha = 0.55f), Offset(topHalfW * 0.12f + bodyShiftX, bedTop + s * 0.22f), Size(topHalfW * 0.48f, s * 0.14f))

        // Painted Decorative Steel Trim Border + Corner Vertical Posts
        drawPath(gatePath, Color(0xFF141618), style = Stroke(s * 0.045f))
        drawLine(paint.trimColor, Offset(-halfW + s * 0.12f, bedBottom - s * 0.14f), Offset(halfW - s * 0.12f, bedBottom - s * 0.14f), s * 0.075f)
        drawLine(paint.secondaryTrim, Offset(-halfW + s * 0.12f, bedBottom - s * 0.28f), Offset(halfW - s * 0.12f, bedBottom - s * 0.28f), s * 0.045f)

        // Authentic Rear Ribbon Plaque: "HORN OK PLEASE" + Lotus Motif
        val plaqueY = bedBottom - bodyH * 0.34f
        drawRoundRect(
            Color(0xFFF3E6CA),
            Offset(-halfW * 0.78f + bodyShiftX * 0.3f, plaqueY - s * 0.18f),
            Size(halfW * 1.56f, s * 0.34f),
            CornerRadius(s * 0.04f)
        )
        drawRoundRect(
            paint.secondaryTrim,
            Offset(-halfW * 0.78f + bodyShiftX * 0.3f, plaqueY - s * 0.18f),
            Size(halfW * 1.56f, s * 0.34f),
            CornerRadius(s * 0.04f),
            style = Stroke(s * 0.025f)
        )

        if (lotusTrimEnabled) {
            val lcy = plaqueY - s * 0.40f
            val lcx = bodyShiftX * 0.45f
            drawCircle(paint.trimColor, s * 0.14f, Offset(lcx, lcy))
            drawCircle(Color(0xFFF3E6CA), s * 0.07f, Offset(lcx, lcy))
            drawCircle(paint.secondaryTrim, s * 0.06f, Offset(-halfW * 0.56f + bodyShiftX * 0.4f, lcy))
            drawCircle(paint.secondaryTrim, s * 0.06f, Offset(halfW * 0.56f + bodyShiftX * 0.4f, lcy))
        }

        // Painted lettering via nativeCanvas for razor-sharp authentic look
        if (s > 24f) {
            val nc = drawContext.canvas.nativeCanvas
            val pText = CanvasPaintCache.signTextPaint.apply {
                color = 0xFF2A1B12.toInt()
                textSize = (s * 0.16f).coerceIn(8f, 34f)
            }
            val displaySlogan = slogan.take(18)
            nc.drawText(displaySlogan, bodyShiftX * 0.3f, plaqueY + s * 0.055f, pText)

            val plateText = CanvasPaintCache.monoBadgePaint.apply {
                color = 0xFF181A1D.toInt()
                textSize = (s * 0.092f).coerceIn(6f, 20f)
            }
            nc.drawText("MH 12 BP 1968", 0f, bmpTop + s * 0.165f, plateText)
        }

        // Rust oxidation patina creeping up the lower steel tailgate
        if (rustLevel > 0.08f) {
            val rAlpha = (rustLevel * 0.58f).coerceAtMost(0.55f)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFF7D3316).copy(alpha = rAlpha)),
                    startY = bedBottom - s * 0.42f,
                    endY = bedBottom
                ),
                topLeft = Offset(-halfW, bedBottom - s * 0.42f),
                size = Size(halfW * 2f, s * 0.42f)
            )
        }

        // Rear Horn Shockwave Arcs when player sounds the Air-Horn!
        if (hornWave > 0.01f) {
            repeat(2) { i ->
                val p = (hornWave + i * 0.35f) % 1f
                val r = halfW * (0.9f + p * 0.9f)
                drawCircle(
                    color = Color(0xFFF2BC62).copy(alpha = (1f - p) * 0.52f),
                    radius = r,
                    center = Offset(0f, bedTop + bodyH * 0.3f),
                    style = Stroke(s * 0.055f)
                )
            }
        }
    }
}

private fun darkenColorRear(c: Color, amt: Float): Color = Color(
    (c.red * (1f - amt)).coerceIn(0f, 1f),
    (c.green * (1f - amt)).coerceIn(0f, 1f),
    (c.blue * (1f - amt)).coerceIn(0f, 1f),
    c.alpha
)
