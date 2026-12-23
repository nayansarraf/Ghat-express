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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.CargoCrate
import com.example.game.CargoType
import com.example.game.LiveryPattern
import com.example.game.PaintLivery
import com.example.game.TrafficType
import com.example.game.TrafficVehicle
import com.example.game.TruckBodyStyle
import com.example.game.TruckSpec
import kotlin.math.cos
import kotlin.math.sin

private val truckScratchPath = Path()

/**
 * Multi-axle Indian Truck renderer (Pahadi Chotu 4W, Ghat King 6W, Maharaja 10W)
 * with independent wheel compression, live bouncing CargoCrates, Lotus/Peacock
 * truck art motifs, marigold garland, and volumetric headlamps.
 */
fun DrawScope.drawIndianTruckRig(
    centerX: Float,
    centerY: Float,
    scale: Float,
    truck: TruckSpec,
    angleRad: Float,
    wheelCompressions: List<Float>,
    wheelAngle: Float,
    garlandSwingRad: Float,
    paint: PaintLivery,
    cargo: CargoType,
    crates: List<CargoCrate>,
    strapIntegrity: Float,
    garlandEnabled: Boolean,
    lotusTrimEnabled: Boolean,
    headlampOn: Boolean,
    hornLevel: Int,
    hornWave: Float,
    braking: Boolean,
    wiperPhase: Float,
    rainIntensity: Float,
    brakeTemp: Float = 0f,
    rustLevel: Float = 0f,
    tireHealth: Float = 1f,
    wipersOn: Boolean = false,
    leafDeflections: List<Float> = emptyList(),
    leftLeafDeflections: List<Float> = emptyList(),
    rightLeafDeflections: List<Float> = emptyList(),
    shackleAngles: List<Float> = emptyList(),
    shockExtensions: List<Float> = emptyList(),
    bodyRollRad: Float = 0f,
    torsionBarStress: Float = 0f,
    antiSquatDiveRad: Float = 0f,
    slogan: String = "HORN OK PLEASE",
    hullHealth: Float = 1f,
    driverHealth: Float = 1f,
    cargoTireSquish: Float = 0.08f,
    isThumbnail: Boolean = false
) {
    val px = { m: Float -> m * scale }
    val wheelR = px(truck.wheelRadius)
    val restWheelY = px(truck.wheelRadius + 0.62f)
    val depthX = -px(0.28f) // 2.5D oblique extrusion toward far lane
    val depthY = -px(0.22f)

    // Soft grounded ambient shadow splayed onto the tarmac deck directly beneath tires (zero radialGradient!)
    val shLeft = centerX - px(truck.bedLength * 0.72f)
    val shTop = centerY + restWheelY - px(0.32f)
    val shW = px(truck.bedLength + truck.cabLength + 1.05f)
    val shH = px(0.62f)
    drawOval(Color(0x28000000), Offset(shLeft, shTop), Size(shW, shH))
    drawOval(Color(0x42000000), Offset(shLeft + shW * 0.14f, shTop + shH * 0.18f), Size(shW * 0.72f, shH * 0.64f))

    // Real-time body roll depth shift subtly tilts upper cab & cargo deck relative to chassis
    val rollShiftY = (bodyRollRad * px(0.95f)).coerceIn(-px(0.32f), px(0.32f))
    val visualPitch = angleRad + antiSquatDiveRad * 0.45f

    withTransform({
        translate(centerX, centerY)
        rotate(degrees = -Math.toDegrees(visualPitch.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        val frameBottomY = px(0.20f)
        val bedLeft = px(truck.bedStartOffset)
        val bedW = px(truck.bedLength)
        val bedH = px(truck.bedWallHeight)
        val bedFloorY = -px(0.18f)
        val cabLeft = bedLeft + bedW + px(0.08f)
        val cabW = px(truck.cabLength)
        val cabH = px(cabHeightMetersFor(truck))

        // 0. 2.5D FAR-SIDE DEPTH SILHOUETTES (far wheels, rear wall edge, axle housing)
        truck.axleOffsets.forEachIndexed { idx, offsetM ->
            val comp = wheelCompressions.getOrElse(idx) { 0f }
            val ax = px(offsetM) + depthX * 0.9f
            val ay = restWheelY - wheelR - px(comp * 0.72f) + depthY * 0.45f
            // Rear differential axle bar linking far & near wheel
            drawLine(
                color = Color(0xFF1A1B1E),
                start = Offset(ax, ay),
                end = Offset(px(offsetM), ay - depthY * 0.45f),
                strokeWidth = px(0.16f)
            )
            // Far-side rubber tire peaking in deep shadow
            drawCircle(Color(0xFF0E0F11), wheelR * 0.94f, Offset(ax, ay))
            drawCircle(Color(0xFF202226), wheelR * 0.48f, Offset(ax, ay))
        }

        // Far-side top cargo bevel & tarpaulin back edge (only on classic wooden beds)
        if (usesStandardWoodenBed(truck.bodyStyle)) {
            val farBed = truckScratchPath
            farBed.reset()
            farBed.moveTo(bedLeft, bedFloorY - bedH)
            farBed.lineTo(bedLeft + depthX, bedFloorY - bedH + depthY + rollShiftY)
            farBed.lineTo(bedLeft + bedW + depthX, bedFloorY - bedH + depthY + rollShiftY)
            farBed.lineTo(bedLeft + bedW, bedFloorY - bedH)
            farBed.close()
            drawPath(farBed, Color(0xFF2C2621))
        }

        // Far-side cab roof depth plane tailored to COE vs bonneted hood
        val roofEdgeFrac = when (truck.bodyStyle) {
            TruckBodyStyle.MODERN_HIGHWAY_EURO, TruckBodyStyle.SLEEPER_EXPRESS -> 0.88f
            TruckBodyStyle.ALPINE_EXPEDITION -> 0.82f
            TruckBodyStyle.MINI_TEMPO, TruckBodyStyle.DAIRY_TANKER -> 0.68f
            TruckBodyStyle.QUARRY_TIPPER -> 0.72f
            else -> 0.58f
        }
        val farCabRoof = truckScratchPath
        farCabRoof.reset()
        farCabRoof.moveTo(cabLeft, bedFloorY - cabH)
        farCabRoof.lineTo(cabLeft + depthX, bedFloorY - cabH + depthY + rollShiftY)
        farCabRoof.lineTo(cabLeft + cabW * roofEdgeFrac + depthX, bedFloorY - cabH + depthY + rollShiftY)
        farCabRoof.lineTo(cabLeft + cabW * roofEdgeFrac, bedFloorY - cabH)
        farCabRoof.close()
        drawPath(farCabRoof, darkenColor(paint.bodyColor, 0.34f))

        // Far-side windshield hood depth plane
        val farHood = truckScratchPath
        farHood.reset()
        farHood.moveTo(cabLeft + cabW * roofEdgeFrac, bedFloorY - cabH)
        farHood.lineTo(cabLeft + cabW * roofEdgeFrac + depthX, bedFloorY - cabH + depthY + rollShiftY)
        farHood.lineTo(cabLeft + cabW * (roofEdgeFrac + 0.14f).coerceAtMost(0.98f) + depthX, bedFloorY - cabH * 0.56f + depthY + rollShiftY * 0.65f)
        farHood.lineTo(cabLeft + cabW * (roofEdgeFrac + 0.14f).coerceAtMost(0.98f), bedFloorY - cabH * 0.56f)
        farHood.close()
        drawPath(farHood, Color(0xFF243039))

        // 1. Heavy Steel I-Beam Chassis Rails + Underbody Crossmembers
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF2A2E33), Color(0xFF141619), Color(0xFF0D0E10)),
                startY = frameBottomY - px(0.36f),
                endY = frameBottomY + px(0.08f)
            ),
            topLeft = Offset(bedLeft + px(0.05f), frameBottomY - px(0.35f)),
            size = Size(bedW + cabW - px(0.04f), px(0.38f)),
            cornerRadius = CornerRadius(px(0.05f))
        )
        // Metallic chassis rivet dots
        var rx = bedLeft + px(0.35f)
        while (rx < cabLeft + px(0.3f)) {
            drawCircle(Color(0xFF565B62), px(0.025f), Offset(rx, frameBottomY - px(0.16f)))
            rx += px(0.46f)
        }

        // 2. Brushed-Aluminum Diesel Fuel Tank + Air Reservoir Cylinder
        val tankLeft = px(-0.32f)
        val tankTop = frameBottomY - px(0.24f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFA8B0B6), Color(0xFF5F666C), Color(0xFF2B2F33)),
                startY = tankTop,
                endY = tankTop + px(0.48f)
            ),
            topLeft = Offset(tankLeft, tankTop),
            size = Size(px(1.18f), px(0.48f)),
            cornerRadius = CornerRadius(px(0.08f))
        )
        drawRoundRect(
            Color(0xFF1A1D21),
            Offset(tankLeft, tankTop),
            Size(px(1.18f), px(0.48f)),
            CornerRadius(px(0.08f)),
            style = Stroke(px(0.03f))
        )
        // Steel mounting straps + brass cap
        drawRect(Color(0xFF23262A), Offset(tankLeft + px(0.24f), tankTop), Size(px(0.06f), px(0.48f)))
        drawRect(Color(0xFF23262A), Offset(tankLeft + px(0.86f), tankTop), Size(px(0.06f), px(0.48f)))
        drawCircle(Color(0xFFD5A65A), px(0.055f), Offset(tankLeft + px(0.56f), tankTop + px(0.09f)))
        // Pneumatic Air-Brake Reservoir Cylinder & copper feed line tucked beside diesel tank
        val airTankX = tankLeft + px(1.30f)
        val airTankY = tankTop + px(0.10f)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3A414A), Color(0xFF1F2429)), airTankY, airTankY + px(0.32f)),
            topLeft = Offset(airTankX, airTankY),
            size = Size(px(0.68f), px(0.32f)),
            cornerRadius = CornerRadius(px(0.14f))
        )
        drawLine(Color(0xFFB57A3B), Offset(airTankX + px(0.16f), airTankY), Offset(airTankX + px(0.16f), frameBottomY - px(0.06f)), px(0.03f))
        drawCircle(Color(0xFFD5A65A), px(0.032f), Offset(airTankX + px(0.52f), airTankY + px(0.16f)))

        // 2B. Longitudinal Torsion / Anti-Roll Bar connecting front & rear suspension links
        val tbStress = torsionBarStress.coerceIn(0f, 1f)
        val torsionBarColor = if (tbStress > 0.6f) {
            Color(0xFFE58C2E)
        } else if (tbStress > 0.3f) {
            Color(0xFFB5A670)
        } else {
            Color(0xFF5D656D)
        }
        val rearAxX = px(truck.axleOffsets.first())
        val frontAxX = px(truck.axleOffsets.last())
        val barY = frameBottomY + px(0.11f)
        drawLine(Color(0xFF16191D), Offset(rearAxX + px(0.28f), barY), Offset(frontAxX - px(0.28f), barY), px(0.085f), StrokeCap.Round)
        drawLine(torsionBarColor, Offset(rearAxX + px(0.32f), barY), Offset(frontAxX - px(0.32f), barY), px(0.045f), StrokeCap.Round)
        // Torsion bar pivot bushings
        drawCircle(Color(0xFF2B2F34), px(0.075f), Offset(rearAxX + px(0.30f), barY))
        drawCircle(Color(0xFF2B2F34), px(0.075f), Offset(frontAxX - px(0.30f), barY))

        // 3. Mudguards (Wheel Arches) + Dynamic Flexing Multi-Link Leaf-Spring Packs + Shocks + Bolted Wheels
        truck.axleOffsets.forEachIndexed { idx, offsetM ->
            val comp = wheelCompressions.getOrElse(idx) { 0f }
            val defl = leafDeflections.getOrElse(idx) { (comp / 0.56f).coerceIn(0f, 1f) }
            val shackleAng = shackleAngles.getOrElse(idx) { defl * 0.36f }
            val ax = px(offsetM)
            val ay = restWheelY - wheelR - px(comp * 0.72f)
            val archR = wheelR + px(0.14f)

            // Dark wheel-well mudguard arc
            drawArc(
                color = Color(0xFF1C1F22),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(ax - archR, ay - archR),
                size = Size(archR * 2f, archR * 2f),
                style = Stroke(px(0.11f), cap = StrokeCap.Round)
            )
            // Rubber mud-flap trailing behind each wheel
            val flapSwing = (if (angleRad > 0f) 0.08f else -0.05f) * px(1f)
            drawLine(
                Color(0xFF121316),
                Offset(ax - archR * 0.92f, ay + px(0.02f)),
                Offset(ax - archR * 0.96f - flapSwing, ay + wheelR * 0.85f),
                px(0.08f)
            )

            // Multi-link trailing arm connecting chassis bracket to axle housing
            val armAnchorX = ax + px(0.68f)
            drawLine(
                Color(0xFF2E3339),
                Offset(armAnchorX, frameBottomY + px(0.06f)),
                Offset(ax, ay - wheelR * 0.08f),
                px(0.068f),
                StrokeCap.Round
            )

            // Dynamic Flexing Bezier Multi-Leaf Spring Pack (primary + helper overload leaves!)
            // Arch flattens and slightly inverts under heavy rocky hairpin deflection!
            val spanHalf = px(0.56f + defl * 0.09f)
            val mountY = frameBottomY + px(0.04f)
            val frontEyeX = ax + spanHalf
            val rearEyeX = ax - spanHalf
            val archSag = px(0.24f - defl * 0.34f) // + = arched down under chassis, - = flattened/inverted!
            val centerClampY = mountY + archSag
            // Pivoting rear shackle swinging rearward as the leaf elongates
            val shackleTop = Offset(rearEyeX - px(0.04f), frameBottomY - px(0.05f))
            val shackleBot = Offset(
                rearEyeX - px(0.04f) - sin(shackleAng) * px(0.18f),
                mountY + cos(shackleAng) * px(0.05f)
            )
            drawLine(Color(0xFF707880), shackleTop, shackleBot, px(0.05f), StrokeCap.Round)
            drawCircle(Color(0xFFD5A65A), px(0.042f), shackleTop)
            drawCircle(Color(0xFFD5A65A), px(0.042f), Offset(frontEyeX, mountY))

            for (leaf in 0..3) {
                val leafFrac = 1f - leaf * 0.19f
                val lx1 = ax - spanHalf * leafFrac
                val lx2 = ax + spanHalf * leafFrac
                val lyOff = leaf * px(0.042f)
                val leafPath = Path().apply {
                    moveTo(lx1, mountY + lyOff * 0.5f)
                    quadraticTo(ax, centerClampY + lyOff, lx2, mountY + lyOff * 0.5f)
                }
                val isHelperEngaged = leaf == 3 && defl > 0.52f
                val leafCol = when {
                    isHelperEngaged -> Color(0xFFD98B38)
                    leaf == 0 -> Color(0xFF7A828A)
                    else -> Color(0xFF43484E)
                }
                drawPath(leafPath, leafCol, style = Stroke(px(0.042f), cap = StrokeCap.Round))
            }
            // Center steel U-bolt axle clamp binding leaf pack to axle tube
            drawRect(Color(0xFF1F2327), Offset(ax - px(0.08f), centerClampY - px(0.04f)), Size(px(0.16f), px(0.24f)))

            // Telescopic Hydraulic Shock Absorber (outer body + sliding chrome piston!)
            val shockTop = Offset(ax + px(0.18f), frameBottomY - px(0.14f))
            val shockBot = Offset(ax + px(0.14f), ay - wheelR * 0.16f)
            drawLine(Color(0xFFB57A3B), shockTop, shockBot, px(0.095f), StrokeCap.Round)
            drawLine(
                Color(0xFFDCE2E8),
                shockTop,
                Offset(shockTop.x + (shockBot.x - shockTop.x) * 0.54f, shockTop.y + (shockBot.y - shockTop.y) * 0.54f),
                px(0.052f),
                StrokeCap.Round
            )
            val isRearAxle = offsetM < 0f
            val axleSquish = if (isRearAxle) cargoTireSquish else cargoTireSquish * 0.42f
            drawRigWheel(ax, ay, wheelR, wheelAngle, paint.trimColor, paint.secondaryTrim, lotusTrimEnabled, brakeTemp, tireHealth, axleSquish)
        }

        // 4. Cargo Body: Specialized Indian Commercial Superstructure OR Classic Slatted Painted Wood Bed
        val standardBed = usesStandardWoodenBed(truck.bodyStyle)
        if (standardBed) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1E1713), Color(0xFF2D231C)),
                    startY = bedFloorY - bedH,
                    endY = bedFloorY
                ),
                topLeft = Offset(bedLeft + px(0.06f), bedFloorY - bedH),
                size = Size(bedW - px(0.12f), bedH)
            )
        }

        if (standardBed || truck.bodyStyle == TruckBodyStyle.MINI_TEMPO) {
            crates.filter { !it.fallen }.forEach { crate ->
            val cx = px(crate.localX)
            val cy = bedFloorY - px(crate.localY + 0.34f)
            val cs = px(0.68f)
            withTransform({
                translate(cx, cy)
                rotate(-Math.toDegrees(crate.rot.toDouble()).toFloat(), Offset.Zero)
            }) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(lightenColor(cargo.crateColor, 0.16f), darkenColor(cargo.crateColor, 0.18f)),
                        startY = -cs * 0.5f,
                        endY = cs * 0.5f
                    ),
                    topLeft = Offset(-cs * 0.5f, -cs * 0.5f),
                    size = Size(cs, cs),
                    cornerRadius = CornerRadius(px(0.05f))
                )
                drawRect(cargo.bandColor, Offset(-cs * 0.5f, -cs * 0.11f), Size(cs, cs * 0.22f))
                drawLine(Color(0x66000000), Offset(-cs * 0.5f, -cs * 0.28f), Offset(cs * 0.5f, -cs * 0.28f), px(0.02f))
                drawLine(Color(0x66000000), Offset(-cs * 0.5f, cs * 0.28f), Offset(cs * 0.5f, cs * 0.28f), px(0.02f))
                // Distinct visual markings per cargo type across all 16 contracts
                when (cargo) {
                    CargoType.MEDICINE -> {
                        drawRect(Color(0xFFC0392B), Offset(-cs * 0.08f, -cs * 0.24f), Size(cs * 0.16f, cs * 0.48f))
                        drawRect(Color(0xFFC0392B), Offset(-cs * 0.24f, -cs * 0.08f), Size(cs * 0.48f, cs * 0.16f))
                    }
                    CargoType.SOLAR_PANELS -> {
                        for (g in -1..1) {
                            drawLine(Color(0x99A8D6F0), Offset(-cs * 0.42f, g * cs * 0.18f), Offset(cs * 0.42f, g * cs * 0.18f), px(0.018f))
                            drawLine(Color(0x99A8D6F0), Offset(g * cs * 0.20f, -cs * 0.42f), Offset(g * cs * 0.20f, cs * 0.42f), px(0.018f))
                        }
                    }
                    CargoType.FRESH_MILK -> {
                        drawCircle(Color(0xFF286796), cs * 0.18f, Offset.Zero, style = Stroke(px(0.03f)))
                        drawCircle(Color(0xFFF6FBFF), cs * 0.10f, Offset.Zero)
                    }
                    CargoType.ASSAM_BAMBOO -> {
                        for (g in -2..2) {
                            drawLine(Color(0xFF3E5529), Offset(g * cs * 0.16f, -cs * 0.44f), Offset(g * cs * 0.16f, cs * 0.44f), px(0.025f))
                        }
                    }
                    CargoType.COAL_LOAD -> {
                        drawCircle(Color(0xFF141517), cs * 0.16f, Offset(-cs * 0.14f, -cs * 0.18f))
                        drawCircle(Color(0xFF1C1E22), cs * 0.14f, Offset(cs * 0.16f, -cs * 0.12f))
                        drawCircle(Color(0xFF111214), cs * 0.15f, Offset(0f, cs * 0.18f))
                    }
                    CargoType.JAIPUR_MARBLE, CargoType.RELIEF_STONE -> {
                        val arch = Path().apply {
                            moveTo(-cs * 0.18f, cs * 0.24f)
                            lineTo(-cs * 0.18f, -cs * 0.06f)
                            lineTo(0f, -cs * 0.24f)
                            lineTo(cs * 0.18f, -cs * 0.06f)
                            lineTo(cs * 0.18f, cs * 0.24f)
                        }
                        drawPath(arch, cargo.bandColor, style = Stroke(px(0.032f)))
                    }
                    CargoType.VARANASI_SILK, CargoType.MARIGOLD_BASKETS -> {
                        drawCircle(Color(0xFFFFE082), cs * 0.15f, Offset.Zero)
                        drawCircle(cargo.bandColor, cs * 0.07f, Offset.Zero)
                    }
                    CargoType.KASHMIR_APPLES, CargoType.NAGPUR_ORANGES, CargoType.ALPHONSO -> {
                        drawCircle(Color(0xFFF6D29E).copy(alpha = 0.72f), cs * 0.12f, Offset(-cs * 0.14f, -cs * 0.14f))
                        drawCircle(Color(0xFFF6D29E).copy(alpha = 0.72f), cs * 0.12f, Offset(cs * 0.14f, cs * 0.12f))
                    }
                    else -> {
                        val d = cs * 0.15f
                        val dia = Path().apply {
                            moveTo(0f, -d); lineTo(d, 0f); lineTo(0f, d); lineTo(-d, 0f); close()
                        }
                        drawPath(dia, Color(0x66FFF4D2))
                    }
                }
                drawRoundRect(
                    Color(0xFF311F10),
                    Offset(-cs * 0.5f, -cs * 0.5f),
                    Size(cs, cs),
                    CornerRadius(px(0.05f)),
                    style = Stroke(px(0.04f))
                )
            }
        }
        }

        if (!standardBed) {
            drawSpecializedCargoBody(
                truck = truck,
                paint = paint,
                bedLeft = bedLeft,
                bedW = bedW,
                bedH = bedH,
                bedFloorY = bedFloorY,
                frameBottomY = frameBottomY,
                px = px,
                isThumbnail = isThumbnail
            )
        } else {
        // Slatted upper wood planks (open gaps let you inspect cargo live!)
        val plankCount = 3
        for (p in 0 until plankCount) {
            val py = bedFloorY - bedH * (0.68f + p * 0.14f)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF9C6B43), Color(0xFF6B4628)),
                    startY = py - px(0.08f),
                    endY = py + px(0.04f)
                ),
                topLeft = Offset(bedLeft, py - px(0.07f)),
                size = Size(bedW, px(0.11f))
            )
        }

        // Tension rope straps criss-crossing cargo
        val strapColor = when {
            strapIntegrity > 0.65f -> Color(0xFFD9C08B)
            strapIntegrity > 0.35f -> Color(0xFFE59824)
            else -> Color(0xFFD94436)
        }
        drawLine(strapColor.copy(alpha = 0.88f), Offset(bedLeft + px(0.08f), bedFloorY - bedH * 0.90f), Offset(bedLeft + bedW - px(0.08f), bedFloorY - bedH * 0.90f), px(0.055f))
        drawLine(strapColor.copy(alpha = 0.58f), Offset(bedLeft + px(0.25f), bedFloorY - bedH), Offset(bedLeft + bedW * 0.55f, bedFloorY - bedH * 0.55f), px(0.035f))
        drawLine(strapColor.copy(alpha = 0.58f), Offset(bedLeft + bedW * 0.55f, bedFloorY - bedH * 0.55f), Offset(bedLeft + bedW - px(0.2f), bedFloorY - bedH), px(0.035f))

        // Lower metallic painted cargo panel with realistic sheen
        val lowerPanelH = bedH * 0.60f
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(lightenColor(paint.bodyColor, 0.14f), paint.bodyColor, darkenColor(paint.bodyColor, 0.28f)),
                startY = bedFloorY - lowerPanelH,
                endY = bedFloorY
            ),
            topLeft = Offset(bedLeft, bedFloorY - lowerPanelH),
            size = Size(bedW, lowerPanelH),
            cornerRadius = CornerRadius(px(0.05f))
        )
        // Specular steel reflection streak across panel
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0x22FFFFFF), Color.Transparent),
                bedLeft + bedW * 0.1f,
                bedLeft + bedW * 0.7f
            ),
            topLeft = Offset(bedLeft + px(0.04f), bedFloorY - lowerPanelH + px(0.03f)),
            size = Size(bedW - px(0.08f), lowerPanelH * 0.36f)
        )
        // Painted trim stripes & reflective safety tape
        drawRect(paint.trimColor, Offset(bedLeft + px(0.06f), bedFloorY - lowerPanelH + px(0.08f)), Size(bedW - px(0.12f), px(0.09f)))
        drawRect(paint.secondaryTrim, Offset(bedLeft + px(0.06f), bedFloorY - px(0.16f)), Size(bedW - px(0.12f), px(0.09f)))
        drawLine(Color(0xFF14110E), Offset(bedLeft, bedFloorY - lowerPanelH), Offset(bedLeft + bedW, bedFloorY - lowerPanelH), px(0.05f))

        // Steel vertical body ribs / stanchions with bottom bolts
        val postCount = if (truck.maxCrates >= 9) 5 else 4
        for (i in 0..postCount) {
            val sx = bedLeft + (bedW * i / postCount)
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF232528), Color(0xFF474C52), Color(0xFF1A1C1F)), sx - px(0.04f), sx + px(0.04f)),
                topLeft = Offset(sx - px(0.04f), bedFloorY - bedH),
                size = Size(px(0.08f), bedH)
            )
            drawCircle(Color(0xFF8C9298), px(0.025f), Offset(sx, bedFloorY - px(0.08f)))
        }
        // Authentic Indian Folk-Art Livery Patterns painted across the cargo panel!
        if (lotusTrimEnabled) {
            val motifs = if (truck.maxCrates >= 9) 5 else if (truck.maxCrates >= 6) 4 else 3
            val midY = bedFloorY - lowerPanelH * 0.50f
            when (paint.pattern) {
                LiveryPattern.TRICOLOR_RIBBON -> {
                    val bandH = lowerPanelH * 0.22f
                    drawRect(Color(0xFFFF9933), Offset(bedLeft + px(0.04f), bedFloorY - lowerPanelH + px(0.18f)), Size(bedW - px(0.08f), bandH))
                    drawRect(Color(0xFFF9F9F9), Offset(bedLeft + px(0.04f), bedFloorY - lowerPanelH + px(0.18f) + bandH), Size(bedW - px(0.08f), bandH))
                    drawRect(Color(0xFF138808), Offset(bedLeft + px(0.04f), bedFloorY - lowerPanelH + px(0.18f) + bandH * 2f), Size(bedW - px(0.08f), bandH))
                    drawCircle(Color(0xFF000080), bandH * 0.42f, Offset(bedLeft + bedW * 0.5f, bedFloorY - lowerPanelH + px(0.18f) + bandH * 1.5f), style = Stroke(px(0.03f)))
                }
                LiveryPattern.HIGHWAY_CHEVRON -> {
                    for (i in 0 until motifs) {
                        val cx = bedLeft + bedW * ((i + 0.5f) / motifs)
                        val chPath = Path().apply {
                            moveTo(cx - px(0.28f), midY + px(0.22f))
                            lineTo(cx, midY - px(0.22f))
                            lineTo(cx + px(0.28f), midY + px(0.22f))
                        }
                        drawPath(chPath, if (i % 2 == 0) paint.trimColor else paint.secondaryTrim, style = Stroke(px(0.09f), cap = StrokeCap.Round))
                    }
                }
                LiveryPattern.MONSOON_WAVE, LiveryPattern.KERALA_CREST -> {
                    val wave = Path()
                    val steps = 28
                    for (s in 0..steps) {
                        val wx = bedLeft + px(0.06f) + (bedW - px(0.12f)) * (s.toFloat() / steps)
                        val wy = midY + sin(s * 0.9f) * px(0.20f)
                        if (s == 0) wave.moveTo(wx, wy) else wave.lineTo(wx, wy)
                    }
                    drawPath(wave, paint.trimColor, style = Stroke(px(0.065f)))
                    val wave2 = Path()
                    for (s in 0..steps) {
                        val wx = bedLeft + px(0.06f) + (bedW - px(0.12f)) * (s.toFloat() / steps)
                        val wy = midY - px(0.12f) + cos(s * 0.9f) * px(0.16f)
                        if (s == 0) wave2.moveTo(wx, wy) else wave2.lineTo(wx, wy)
                    }
                    drawPath(wave2, paint.secondaryTrim, style = Stroke(px(0.045f)))
                }
                LiveryPattern.WARLI_TRIBAL -> {
                    for (i in 0 until motifs) {
                        val mx = bedLeft + bedW * ((i + 0.5f) / motifs)
                        val t1 = Path().apply { moveTo(mx, midY); lineTo(mx - px(0.18f), midY - px(0.22f)); lineTo(mx + px(0.18f), midY - px(0.22f)); close() }
                        val t2 = Path().apply { moveTo(mx, midY); lineTo(mx - px(0.18f), midY + px(0.22f)); lineTo(mx + px(0.18f), midY + px(0.22f)); close() }
                        drawPath(t1, Color(0xFFF6EFE2))
                        drawPath(t2, Color(0xFFF6EFE2))
                        drawCircle(paint.trimColor, px(0.06f), Offset(mx, midY - px(0.28f)))
                    }
                }
                LiveryPattern.MARIGOLD_SWAG -> {
                    for (i in 0 until motifs * 2) {
                        val mx = bedLeft + bedW * ((i + 0.5f) / (motifs * 2))
                        val sag = sin((i.toFloat() / (motifs * 2)) * Math.PI * motifs).toFloat().let { kotlin.math.abs(it) } * px(0.20f)
                        drawCircle(if (i % 2 == 0) Color(0xFFFFA726) else Color(0xFFE64A19), px(0.11f), Offset(mx, bedFloorY - lowerPanelH + px(0.24f) + sag))
                        drawCircle(Color(0xFFFFEE58), px(0.045f), Offset(mx, bedFloorY - lowerPanelH + px(0.24f) + sag))
                    }
                }
                LiveryPattern.PEACOCK_ARCH, LiveryPattern.MADHUBANI_LOTUS -> {
                    for (i in 0 until motifs) {
                        val mx = bedLeft + bedW * ((i + 0.5f) / motifs)
                        val r = px(0.22f)
                        drawCircle(paint.secondaryTrim, r, Offset(mx, midY), style = Stroke(px(0.045f)))
                        for (petal in 0 until 6) {
                            val a = petal * (Math.PI / 3.0)
                            drawCircle(
                                if (petal % 2 == 0) paint.trimColor else Color(0xFFF5ECE0),
                                px(0.065f),
                                Offset(mx + cos(a).toFloat() * r * 0.66f, midY + sin(a).toFloat() * r * 0.66f)
                            )
                        }
                        drawCircle(Color(0xFF1A252C), px(0.05f), Offset(mx, midY))
                    }
                }
                LiveryPattern.KASHMIRI_PAISLEY, LiveryPattern.MUGHAL_JAALI -> {
                    for (i in 0 until motifs) {
                        val mx = bedLeft + bedW * ((i + 0.5f) / motifs)
                        val d = px(0.22f)
                        val arch = Path().apply {
                            moveTo(mx - d, midY + d * 0.8f)
                            lineTo(mx - d, midY - d * 0.1f)
                            lineTo(mx, midY - d)
                            lineTo(mx + d, midY - d * 0.1f)
                            lineTo(mx + d, midY + d * 0.8f)
                            close()
                        }
                        drawPath(arch, paint.secondaryTrim.copy(alpha = 0.82f))
                        drawPath(arch, Color(0xFFF2E6D0), style = Stroke(px(0.032f)))
                        drawCircle(paint.trimColor, px(0.07f), Offset(mx, midY))
                    }
                }
                LiveryPattern.PHULKARI_DIAMOND, LiveryPattern.KOLAM_STAR -> {
                    for (i in 0 until motifs) {
                        val mx = bedLeft + bedW * ((i + 0.5f) / motifs)
                        val d = px(0.20f)
                        val diamond = Path().apply {
                            moveTo(mx, midY - d); lineTo(mx + d, midY); lineTo(mx, midY + d); lineTo(mx - d, midY); close()
                        }
                        drawPath(diamond, Color(0xFFEBE0CC))
                        drawCircle(paint.secondaryTrim, d * 0.52f, Offset(mx, midY))
                        drawCircle(paint.trimColor, d * 0.25f, Offset(mx, midY))
                        drawPath(diamond, Color(0xFF2C1E14), style = Stroke(px(0.028f)))
                    }
                }
            }
        }
        // Monsoon oxidation rust streaks along bottom steel skirt
        if (rustLevel > 0.08f) {
            val rAlpha = (rustLevel * 0.62f).coerceAtMost(0.60f)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFF7D3316).copy(alpha = rAlpha), Color(0xFF56210C).copy(alpha = rAlpha)),
                    startY = bedFloorY - lowerPanelH * 0.55f,
                    endY = bedFloorY
                ),
                topLeft = Offset(bedLeft, bedFloorY - lowerPanelH * 0.55f),
                size = Size(bedW, lowerPanelH * 0.55f)
            )
        }

        // Visible Physical Panel Dents & Scuff Scrapes when hull is damaged!
        if (hullHealth < 0.78f) {
            val dmg = ((0.78f - hullHealth) / 0.78f).coerceIn(0f, 1f)
            val scuffColor = Color(0xFF1A1715).copy(alpha = 0.55f + dmg * 0.35f)
            val dentX = bedLeft + bedW * 0.68f
            val dentY = bedFloorY - lowerPanelH * 0.44f
            drawLine(scuffColor, Offset(dentX - px(0.45f), dentY - px(0.18f)), Offset(dentX + px(0.35f), dentY + px(0.22f)), px(0.055f + dmg * 0.04f))
            drawLine(Color(0xFFC2C8CE).copy(alpha = dmg * 0.65f), Offset(dentX - px(0.40f), dentY - px(0.22f)), Offset(dentX + px(0.32f), dentY + px(0.16f)), px(0.025f))
            if (hullHealth < 0.48f) {
                // Dark jagged hull puncture/gash + buckled crease
                val gash = Path().apply {
                    moveTo(dentX - px(0.28f), dentY + px(0.04f))
                    lineTo(dentX - px(0.05f), dentY - px(0.14f))
                    lineTo(dentX + px(0.18f), dentY + px(0.12f))
                    lineTo(dentX + px(0.42f), dentY - px(0.06f))
                }
                drawPath(gash, Color(0xFF12100E), style = Stroke(px(0.06f)))
            }
        }

        // Live Painted Truck Slogan Board on lower cargo side panel!
        if (!isThumbnail && slogan.isNotBlank()) {
            val plaqueW = (bedW * 0.74f).coerceAtLeast(px(1.8f))
            val plaqueH = px(0.34f)
            val plaqueX = bedLeft + (bedW - plaqueW) * 0.5f
            val plaqueY = bedFloorY - lowerPanelH + px(0.22f)
            drawRoundRect(Color(0xFF1A1512).copy(alpha = 0.86f), Offset(plaqueX, plaqueY), Size(plaqueW, plaqueH), CornerRadius(px(0.05f)))
            drawRoundRect(Color(0xFFF5B841), Offset(plaqueX, plaqueY), Size(plaqueW, plaqueH), CornerRadius(px(0.05f)), style = Stroke(px(0.028f)))
            drawContext.canvas.nativeCanvas.drawText(
                slogan.take(22),
                plaqueX + plaqueW * 0.5f,
                plaqueY + plaqueH * 0.72f,
                CanvasPaintCache.signTextPaint.apply {
                    color = 0xFFFFE59E.toInt()
                    textSize = px(0.20f).coerceIn(8f, 15f)
                }
            )
        }
        } // end standard wooden bed branch

        // 5. Perforated Chrome Exhaust Stack(s) tailored per Indian truck class
        val stackOffsets = when (truck.bodyStyle) {
            TruckBodyStyle.MINI_TEMPO, TruckBodyStyle.DAIRY_TANKER, TruckBodyStyle.DESERT_OVERLAND -> emptyList()
            TruckBodyStyle.PUNJABI_CROWN, TruckBodyStyle.TRIPLE_AXLE_ROYAL,
            TruckBodyStyle.ARMORED_COLOSSUS, TruckBodyStyle.ARTICULATED_FLAGSHIP -> listOf(-0.08f, -0.28f)
            else -> listOf(-0.06f)
        }
        stackOffsets.forEach { so ->
            val sx = cabLeft + px(so)
            val sTop = bedFloorY - px(truck.bedWallHeight + 1.08f)
            val sH = px(truck.bedWallHeight + 1.0f)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF5F656B), Color(0xFFDDE3E8), Color(0xFF474C52)), sx, sx + px(0.14f)),
                topLeft = Offset(sx, sTop),
                size = Size(px(0.14f), sH),
                cornerRadius = CornerRadius(px(0.04f))
            )
            // Angled exhaust flap tip
            drawLine(Color(0xFF3E4246), Offset(sx - px(0.02f), sTop + px(0.03f)), Offset(sx + px(0.16f), sTop - px(0.05f)), px(0.04f))
        }

        // 6. High-Detail Metallic Shaded Indian Truck Cab tailored per TruckBodyStyle
        val cabPath = buildTruckCabPath(truck.bodyStyle, cabLeft, bedFloorY, cabW, cabH, px)
        drawPath(
            cabPath,
            Brush.verticalGradient(
                listOf(lightenColor(paint.bodyColor, 0.20f), paint.bodyColor, darkenColor(paint.bodyColor, 0.28f)),
                startY = bedFloorY - cabH,
                endY = bedFloorY
            )
        )
        // Subtle hood top highlight
        drawLine(
            Color(0x44FFFFFF),
            Offset(cabLeft + cabW * 0.78f, bedFloorY - cabH * 0.55f),
            Offset(cabLeft + cabW * 0.97f, bedFloorY - cabH * 0.48f),
            px(0.045f)
        )
        drawPath(cabPath, Color(0xFF131518), style = Stroke(px(0.055f)))

        // Door seam, recessed door handle & boarding footsteps
        val doorX = cabLeft + cabW * 0.58f
        drawLine(Color(0x88141619), Offset(doorX, bedFloorY - cabH * 0.90f), Offset(doorX, bedFloorY - px(0.06f)), px(0.03f))
        drawRoundRect(Color(0xFFD5DBE0), Offset(cabLeft + cabW * 0.20f, bedFloorY - cabH * 0.42f), Size(px(0.16f), px(0.045f)), CornerRadius(px(0.02f)))
        drawRect(Color(0xFF282C30), Offset(cabLeft + cabW * 0.26f, bedFloorY - px(0.06f)), Size(cabW * 0.30f, px(0.10f)))

        // Classic National Permit Roof Crown (for Classic Torpedo & Triple-Axle Royal) + Unique Class Hardware
        if (truck.bodyStyle == TruckBodyStyle.CLASSIC_TORPEDO || truck.bodyStyle == TruckBodyStyle.TRIPLE_AXLE_ROYAL) {
            val crown = Path().apply {
                moveTo(cabLeft + cabW * 0.08f, bedFloorY - cabH)
                lineTo(cabLeft + cabW * 0.22f, bedFloorY - cabH - px(0.38f))
                lineTo(cabLeft + cabW * 0.54f, bedFloorY - cabH - px(0.38f))
                lineTo(cabLeft + cabW * 0.66f, bedFloorY - cabH)
                close()
            }
            drawPath(crown, Brush.verticalGradient(listOf(lightenColor(paint.trimColor, 0.16f), paint.trimColor), bedFloorY - cabH - px(0.38f), bedFloorY - cabH))
            drawPath(crown, Color(0xFF261C12), style = Stroke(px(0.04f)))
            drawLine(Color(0xFFD5A65A), Offset(cabLeft + cabW * 0.16f, bedFloorY - cabH - px(0.20f)), Offset(cabLeft + cabW * 0.58f, bedFloorY - cabH - px(0.20f)), px(0.045f))
            val fx = cabLeft + cabW * 0.36f
            val fTop = bedFloorY - cabH - px(0.92f)
            drawLine(Color(0xFFCBB178), Offset(fx, bedFloorY - cabH - px(0.38f)), Offset(fx, fTop), px(0.038f))
            val tip = sin(garlandSwingRad * 3f) * px(0.10f)
            val flag = Path().apply {
                moveTo(fx, fTop); lineTo(fx - px(0.48f), fTop + px(0.12f) + tip); lineTo(fx, fTop + px(0.26f)); close()
            }
            drawPath(flag, Color(0xFFD95A2B))
        }
        drawSpecializedCabExtras(truck, paint, cabLeft, bedFloorY, cabW, cabH, garlandSwingRad, px)
        // Roof-mounted Chrome Air-Horn Trumpets (triple trumpets on heavy rigs!)
        val hornCount = if (truck.hasTripleHorn) 3 else 2
        for (hi in 0 until hornCount) {
            val hx = cabLeft + cabW * (0.42f + hi * 0.11f)
            val hy = bedFloorY - cabH - px(0.12f)
            drawLine(Color(0xFFCFD6DC), Offset(hx - px(0.16f), hy), Offset(hx + px(0.18f), hy - px(0.02f)), px(0.045f), StrokeCap.Round)
            drawCircle(if (hornWave > 0.05f) Color(0xFFFFD54F) else Color(0xFFDDE3E8), px(0.055f), Offset(hx + px(0.20f), hy - px(0.02f)))
        }
        // Glowing Amber Roof & Bed Clearance Marker Lights
        for (mx in listOf(bedLeft + px(0.16f), bedLeft + bedW * 0.5f, bedLeft + bedW - px(0.16f), cabLeft + cabW * 0.58f)) {
            val my = if (mx < cabLeft) bedFloorY - bedH + px(0.04f) else bedFloorY - cabH + px(0.02f)
            drawCircle(Color(0xFFFFB74D).copy(alpha = if (headlampOn) 0.95f else 0.55f), px(0.05f), Offset(mx, my))
        }

        // Curved Tinted Glass Windshield + Side Window tailored to cab silhouette
        val (winTopL, winTopR, winBotR, winTopY, winBotY) = when (truck.bodyStyle) {
            TruckBodyStyle.MODERN_HIGHWAY_EURO, TruckBodyStyle.SLEEPER_EXPRESS ->
                listOf(0.18f, 0.90f, 0.95f, 0.89f, 0.49f)
            TruckBodyStyle.ALPINE_EXPEDITION ->
                listOf(0.18f, 0.84f, 0.92f, 0.88f, 0.52f)
            TruckBodyStyle.MINI_TEMPO, TruckBodyStyle.DAIRY_TANKER ->
                listOf(0.16f, 0.74f, 0.88f, 0.88f, 0.48f)
            TruckBodyStyle.ARMORED_COLOSSUS ->
                listOf(0.20f, 0.58f, 0.70f, 0.84f, 0.62f) // rugged armored slit glass
            TruckBodyStyle.DESERT_OVERLAND ->
                listOf(0.16f, 0.52f, 0.62f, 0.88f, 0.56f) // flat military windshield
            else ->
                listOf(0.12f, 0.54f, 0.72f, 0.88f, 0.53f)
        }
        val winPath = Path().apply {
            moveTo(cabLeft + cabW * winTopL, bedFloorY - cabH * winTopY)
            lineTo(cabLeft + cabW * winTopR, bedFloorY - cabH * winTopY)
            lineTo(cabLeft + cabW * winBotR, bedFloorY - cabH * winBotY)
            lineTo(cabLeft + cabW * winTopL, bedFloorY - cabH * winBotY)
            close()
        }
        drawPath(
            winPath,
            Brush.linearGradient(
                listOf(Color(0xFF1D2C38), Color(0xFF42596B), Color(0xFF1A2229)),
                Offset(cabLeft + cabW * 0.12f, bedFloorY - cabH * 0.90f),
                Offset(cabLeft + cabW * 0.72f, bedFloorY - cabH * 0.50f)
            )
        )
        // Diagonal glass specular reflection band
        val refl = Path().apply {
            moveTo(cabLeft + cabW * 0.24f, bedFloorY - cabH * 0.87f)
            lineTo(cabLeft + cabW * 0.36f, bedFloorY - cabH * 0.87f)
            lineTo(cabLeft + cabW * 0.24f, bedFloorY - cabH * 0.54f)
            lineTo(cabLeft + cabW * 0.14f, bedFloorY - cabH * 0.54f)
            close()
        }
        drawPath(refl, Color(0x33E6F2FA))
        // Inner cabin amber dome tint + Real Driver Silhouette (slumps & flashes when injured!)
        val cabInjured = driverHealth < 0.60f
        val drvBaseX = cabLeft + cabW * 0.34f
        val drvBaseY = bedFloorY - cabH * 0.56f
        val slumpDrop = if (driverHealth <= 0.01f) px(0.22f) else if (cabInjured) px(0.09f) else 0f
        val slumpFwd = if (driverHealth <= 0.01f) px(0.16f) else if (cabInjured) px(0.06f) else 0f
        drawCircle(if (cabInjured) Color(0x44FF3B2E) else Color(0x38F2B84B), px(0.22f), Offset(drvBaseX, bedFloorY - cabH * 0.66f))
        // Driver shoulders/torso
        drawOval(Color(0xFF1F2429), Offset(drvBaseX - px(0.14f), drvBaseY - px(0.16f) + slumpDrop * 0.6f), Size(px(0.28f), px(0.22f)))
        // Driver head + saffron pagri/cap hint + live steering wheel & hanging tassel
        drawCircle(Color(0xFF3E2D22), px(0.095f), Offset(drvBaseX + slumpFwd, drvBaseY - px(0.22f) + slumpDrop))
        drawArc(Color(0xFFD9642E), 180f, 180f, true, Offset(drvBaseX + slumpFwd - px(0.095f), drvBaseY - px(0.32f) + slumpDrop), Size(px(0.19f), px(0.13f)))
        // Angled steering column & wheel gripped by driver
        drawLine(Color(0xFF141618), Offset(cabLeft + cabW * 0.62f, bedFloorY - cabH * 0.52f), Offset(cabLeft + cabW * 0.48f, bedFloorY - cabH * 0.63f), px(0.045f))
        drawCircle(Color(0xFF282C30), px(0.085f), Offset(cabLeft + cabW * 0.47f, bedFloorY - cabH * 0.64f), style = Stroke(px(0.028f)))
        // Swinging gold dashboard tassel hanging inside windshield
        val tasX = cabLeft + cabW * 0.54f
        val tasTop = bedFloorY - cabH * 0.86f
        val tasSway = sin(garlandSwingRad * 2.5f) * px(0.05f)
        drawLine(Color(0xFFF5B841), Offset(tasX, tasTop), Offset(tasX + tasSway, tasTop + px(0.16f)), px(0.02f))
        drawCircle(Color(0xFFD94436), px(0.036f), Offset(tasX + tasSway, tasTop + px(0.17f)))
        drawPath(winPath, Color(0xFF111417), style = Stroke(px(0.05f)))
        // Visible windshield crack lines on cab side glass when badly damaged
        if (hullHealth < 0.58f) {
            val wx0 = cabLeft + cabW * 0.42f
            val wy0 = bedFloorY - cabH * 0.72f
            drawLine(Color(0xCCE6F2FA), Offset(wx0, wy0), Offset(wx0 + px(0.22f), wy0 + px(0.14f)), px(0.022f))
            drawLine(Color(0xCCE6F2FA), Offset(wx0, wy0), Offset(wx0 - px(0.18f), wy0 + px(0.16f)), px(0.022f))
        }
        // Wing Mirror on tubular steel arm
        drawLine(Color(0xFF282C30), Offset(cabLeft + cabW * 0.56f, bedFloorY - cabH * 0.78f), Offset(cabLeft + cabW * 0.67f, bedFloorY - cabH * 0.78f), px(0.03f))
        drawRoundRect(Color(0xFF1A1E22), Offset(cabLeft + cabW * 0.65f, bedFloorY - cabH * 0.86f), Size(px(0.08f), px(0.24f)), CornerRadius(px(0.02f)))

        // Active Windshield Wiper Blade
        if (wipersOn || rainIntensity > 0.14f) {
            val wAngle = if (wipersOn) sin(wiperPhase * 11f) * 0.65f else -0.45f
            val pv = Offset(cabLeft + cabW * 0.68f, bedFloorY - cabH * 0.54f)
            drawLine(Color(0xFF0E1012), pv, Offset(pv.x - px(0.45f) * cos(wAngle), pv.y - px(0.45f) * sin(wAngle + 1f)), px(0.045f))
        }

        // Front Chrome Grille Louvers on Hood Nose
        for (g in 0..3) {
            val gy = bedFloorY - cabH * (0.40f - g * 0.08f)
            drawLine(Color(0xFFD5DBE0), Offset(cabLeft + cabW * 0.94f, gy), Offset(cabLeft + cabW * 1.01f, gy), px(0.032f))
        }

        // Trim stripe + Rust along lower fender
        drawLine(paint.trimColor, Offset(cabLeft + px(0.04f), bedFloorY - cabH * 0.30f), Offset(cabLeft + cabW * 0.98f, bedFloorY - cabH * 0.30f), px(0.09f))
        if (rustLevel > 0.12f) {
            drawRect(
                Color(0xFF7D3316).copy(alpha = (rustLevel * 0.48f).coerceAtMost(0.48f)),
                Offset(cabLeft + px(0.04f), bedFloorY - px(0.24f)),
                Size(cabW * 0.94f, px(0.26f))
            )
        }
        // Cab door impact dents & deep oil leak streaks beneath engine bay when damaged!
        if (hullHealth < 0.72f) {
            val cDmg = ((0.72f - hullHealth) / 0.72f).coerceIn(0f, 1f)
            drawLine(Color(0xFF1A1614).copy(alpha = 0.75f), Offset(cabLeft + cabW * 0.18f, bedFloorY - cabH * 0.35f), Offset(cabLeft + cabW * 0.85f, bedFloorY - cabH * 0.18f), px(0.04f + cDmg * 0.03f))
        }
        if (hullHealth < 0.52f) {
            val oilAlpha = ((0.52f - hullHealth) / 0.52f).coerceIn(0.2f, 0.82f)
            drawLine(Color(0xFF12100E).copy(alpha = oilAlpha), Offset(cabLeft + cabW * 0.65f, frameBottomY), Offset(cabLeft + cabW * 0.62f, frameBottomY + px(0.32f)), px(0.06f))
            drawCircle(Color(0xFF12100E).copy(alpha = oilAlpha), px(0.055f), Offset(cabLeft + cabW * 0.62f, frameBottomY + px(0.36f)))
        }

        // Heavy Steel Bull-Bar Bumper with Yellow-Black Hazard Tape (crumples & bends under crash damage!)
        val bmpTop = bedFloorY - px(0.04f)
        val bmpBend = if (hullHealth < 0.76f) ((0.76f - hullHealth) / 0.76f) * 24f else 0f
        rotate(degrees = bmpBend, pivot = Offset(cabLeft + cabW * 0.88f, bmpTop + px(0.16f))) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF565B62), Color(0xFF23262A)), bmpTop, bmpTop + px(0.32f)),
                topLeft = Offset(cabLeft + cabW * 0.88f, bmpTop),
                size = Size(px(0.32f - (if (hullHealth < 0.5f) 0.06f else 0f)), px(0.32f)),
                cornerRadius = CornerRadius(px(0.04f))
            )
            drawRect(Color(0xFFE5B13A), Offset(cabLeft + cabW * 0.92f, bmpTop + px(0.11f)), Size(px(0.22f), px(0.09f)))
            // Dedicated Auxiliary Amber Fog-Lamp Pod tucked below bumper
            drawRoundRect(Color(0xFF181B1F), Offset(cabLeft + cabW * 0.94f, bmpTop + px(0.32f)), Size(px(0.16f), px(0.11f)), CornerRadius(px(0.03f)))
            drawCircle(if (headlampOn) Color(0xFFFFD54F) else Color(0xFF8C7D5A), px(0.048f), Offset(cabLeft + cabW * 1.06f, bmpTop + px(0.375f)))
        }

        if (garlandEnabled) {
            val gx = cabLeft + cabW * 1.04f
            val gy = bedFloorY + px(0.02f)
            for (i in 0..4) {
                val t = i / 4f
                val sway = sin(garlandSwingRad * 2f) * px(0.10f) * t
                drawCircle(
                    if (i % 2 == 0) Color(0xFFF2A42A) else Color(0xFFD95A2B),
                    px(0.085f),
                    Offset(gx + sway - px(0.12f) * t, gy + px(0.14f) * sin(t * Math.PI).toFloat() + px(0.13f))
                )
            }
        }

        // Glass Brake Tail-Light Pod
        val tailCol = if (braking) Color(0xFFFF3B2E) else Color(0xFF7D241C)
        drawRoundRect(Color(0xFF1A1C1F), Offset(bedLeft - px(0.04f), bedFloorY - px(0.22f)), Size(px(0.12f), px(0.20f)), CornerRadius(px(0.02f)))
        drawCircle(tailCol, if (braking) px(0.12f) else px(0.08f), Offset(bedLeft, bedFloorY - px(0.12f)))
        if (braking) {
            val bPt = Offset(bedLeft, bedFloorY - px(0.12f))
            drawCircle(Color(0x2CFF3B2E), px(0.54f), bPt)
            drawCircle(Color(0x52FF3B2E), px(0.28f), bPt)
        }

        // Recessed Chrome Headlamp + Fog Light Cone (cracks & flickers dead if hull severely smashed!)
        val lampBroken = hullHealth < 0.36f
        val lampFlicker = !lampBroken || (sin(wiperPhase * 34f) > 0.35f)
        val lp = Offset(cabLeft + cabW, bedFloorY - cabH * 0.16f)
        drawCircle(Color(0xFF282C30), px(0.19f), lp)
        drawCircle(
            when {
                lampBroken && !lampFlicker -> Color(0xFF3E3834)
                headlampOn -> Color(0xFFFFECC0)
                else -> Color(0xFF9E9484)
            },
            px(0.13f),
            lp
        )
        if (lampBroken) {
            drawLine(Color(0xFF111316), Offset(lp.x - px(0.09f), lp.y - px(0.09f)), Offset(lp.x + px(0.09f), lp.y + px(0.09f)), px(0.03f))
        }
        if (!isThumbnail && headlampOn && lampFlicker) {
            val len = px((if (lampBroken) 4.2f else 8.2f) + hornLevel * 1.4f)
            val beam = truckScratchPath
            beam.reset()
            beam.moveTo(lp.x, lp.y - px(0.12f))
            beam.lineTo(lp.x + len, lp.y - px(2.4f))
            beam.lineTo(lp.x + len, lp.y + px(1.9f))
            beam.lineTo(lp.x, lp.y + px(0.14f))
            beam.close()
            drawPath(
                beam,
                Brush.horizontalGradient(
                    listOf(Color(if (lampBroken) 0x55FFD882 else 0x99FFD882), Color(0x32FFC860), Color(0x00FFC860)),
                    lp.x, lp.x + len
                )
            )
        }

        // Subtle Horn Soundwave Arcs
        if (hornWave > 0.01f) {
            val origin = Offset(cabLeft + cabW * 0.9f, bedFloorY - cabH * 0.3f)
            repeat(if (truck.hasTripleHorn) 4 else 3) { i ->
                val p = (hornWave + i * 0.2f) % 1f
                val r = px(0.8f + p * (4.8f + hornLevel * 0.65f))
                drawArc(
                    color = Color(0xFFF2BC62).copy(alpha = (1f - p) * 0.72f),
                    startAngle = -36f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(origin.x - r * 0.45f, origin.y - r),
                    size = Size(r * 1.6f, r * 2f),
                    style = Stroke(px(0.08f), cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawRigWheel(
    cx: Float,
    cy: Float,
    radius: Float,
    angleRad: Float,
    hubAccent: Color,
    secondaryTrim: Color,
    paintedRing: Boolean,
    brakeTemp: Float = 0f,
    tireHealth: Float = 1f,
    tireSquish: Float = 0.06f
) {
    val rubberOuter = if (tireHealth > 0.42f) Color(0xFF141517) else Color(0xFF282523)
    val rubberSidewall = if (tireHealth > 0.42f) Color(0xFF26282B) else Color(0xFF433C36)
    // Visible load-squish widens the lower tire footprint & flattens height slightly when carrying heavy cargo!
    val sq = tireSquish.coerceIn(0f, 0.22f)
    if (sq > 0.03f) {
        drawOval(
            rubberOuter,
            Offset(cx - radius * (1f + sq * 0.42f), cy + radius * (0.48f - sq * 0.2f)),
            Size(radius * 2f * (1f + sq * 0.42f), radius * (0.50f + sq * 0.25f))
        )
    }
    drawCircle(rubberOuter, radius * (1f - sq * 0.14f), Offset(cx, cy + radius * sq * 0.10f))

    // Deep rotating rubber tread notches along tire circumference
    rotate(degrees = Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        val lugs = 16
        val lugColor = if (tireHealth > 0.45f) Color(0xFF33363B) else Color(0xFF3D3731)
        for (i in 0 until lugs) {
            val a = i * (2.0 * Math.PI / lugs)
            val x1 = cx + cos(a).toFloat() * radius * 0.87f
            val y1 = cy + sin(a).toFloat() * radius * 0.87f
            val x2 = cx + cos(a).toFloat() * radius * 0.99f
            val y2 = cy + sin(a).toFloat() * radius * 0.99f
            drawLine(lugColor, Offset(x1, y1), Offset(x2, y2), radius * (0.06f + tireHealth * 0.05f))
        }
    }

    drawCircle(rubberSidewall, radius * 0.82f, Offset(cx, cy), style = Stroke(radius * 0.16f))

    // Cherry-red glowing brake drum inside dished rim (zero radialGradient!)
    if (brakeTemp > 0.42f) {
        val heatAlpha = ((brakeTemp - 0.42f) / 0.58f).coerceIn(0f, 0.95f)
        val wC = Offset(cx, cy)
        drawCircle(Color(0xFFD51818).copy(alpha = heatAlpha * 0.28f), radius * 0.66f, wC)
        drawCircle(Color(0xFFFF7A18).copy(alpha = heatAlpha * 0.52f), radius * 0.46f, wC)
    }

    // Dished Steel Rim + 10 Orbiting Lug Bolts + Axle Hub Cap
    rotate(degrees = Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(cx, cy)) {
        val rimBase = if (paintedRing) secondaryTrim else Color(0xFF565B62)
        val wC = Offset(cx, cy)
        drawCircle(darkenColor(rimBase, 0.42f), radius * 0.54f, wC)
        drawCircle(rimBase, radius * 0.46f, Offset(cx - radius * 0.03f, cy - radius * 0.03f))
        drawCircle(darkenColor(rimBase, 0.20f), radius * 0.34f, Offset(cx - radius * 0.05f, cy - radius * 0.05f))
        drawCircle(Color(0xFF1A1C1E), radius * 0.54f, Offset(cx, cy), style = Stroke(radius * 0.045f))
        drawCircle(hubAccent, radius * 0.25f, Offset(cx, cy))
        drawCircle(Color(0xFF1E2124), radius * 0.12f, Offset(cx, cy))
        for (i in 0 until 8) {
            val a = i * (Math.PI / 4.0)
            drawCircle(
                Color(0xFFCFD4D9),
                radius * 0.048f,
                Offset(cx + cos(a).toFloat() * radius * 0.38f, cy + sin(a).toFloat() * radius * 0.38f)
            )
        }
    }
}

private fun lightenColor(c: Color, amt: Float): Color = Color(
    (c.red + (1f - c.red) * amt).coerceIn(0f, 1f),
    (c.green + (1f - c.green) * amt).coerceIn(0f, 1f),
    (c.blue + (1f - c.blue) * amt).coerceIn(0f, 1f),
    c.alpha
)

private fun darkenColor(c: Color, amt: Float): Color = Color(
    (c.red * (1f - amt)).coerceIn(0f, 1f),
    (c.green * (1f - amt)).coerceIn(0f, 1f),
    (c.blue * (1f - amt)).coerceIn(0f, 1f),
    c.alpha
)

/**
 * Draw a fallen CargoCrate tumbled onto the mountain road!
 */
fun DrawScope.drawFallenCrate(
    sx: Float,
    sy: Float,
    scale: Float,
    crate: CargoCrate,
    cargo: CargoType
) {
    val cs = 0.68f * scale
    withTransform({
        translate(sx, sy)
        rotate(-Math.toDegrees(crate.rot.toDouble()).toFloat(), Offset.Zero)
    }) {
        drawRoundRect(cargo.crateColor, Offset(-cs * 0.5f, -cs * 0.5f), Size(cs, cs), CornerRadius(3f))
        drawRect(cargo.bandColor, Offset(-cs * 0.5f, -cs * 0.1f), Size(cs, cs * 0.2f))
        drawRoundRect(Color(0xFF3A2312), Offset(-cs * 0.5f, -cs * 0.5f), Size(cs, cs), CornerRadius(3f), style = Stroke(2.5f))
    }
}

/**
 * Iconic yellow-green Auto-Rickshaw or realistic Indian State Transport Bus traffic!
 * Honking makes them pull slightly onto the far shoulder with flashing amber hazard lights
 * while remaining 100% solid and visible.
 */
fun DrawScope.drawTrafficVehicle(
    vehicle: TrafficVehicle,
    sx: Float,
    sy: Float,
    scale: Float,
    slopeRad: Float,
    clock: Float
) {
    val px = { m: Float -> m * scale }
    val shoulderOffset = -vehicle.yieldOffset * px(0.45f) // pulls neatly onto far shoulder while staying 100% visible
    val facingDir = if (vehicle.isOncoming) -1f else 1f
    val spinDeg = (clock * vehicle.speedMs * 95f) % 360f
    val hazardBlink = vehicle.yielding && (sin(clock * 11f) > 0f)

    withTransform({
        translate(sx, sy + shoulderOffset)
        rotate(-Math.toDegrees(slopeRad.toDouble()).toFloat(), Offset.Zero)
    }) {
        when (vehicle.type) {
            TrafficType.AUTO_RICKSHAW -> {
                val r = px(0.28f)
                // Grounded contact shadow directly beneath the auto (zero radialGradient!)
                drawOval(Color(0x32000000), Offset(px(-1.25f), -px(0.18f)), Size(px(2.50f), px(0.32f)))
                drawOval(Color(0x46000000), Offset(px(-0.92f), -px(0.13f)), Size(px(1.84f), px(0.22f)))
                withTransform({
                    if (facingDir < 0f) scale(-1f, 1f, pivot = Offset.Zero)
                }) {
                    // Ribbed golden-yellow canvas hood canopy
                    val canopy = Path().apply {
                        moveTo(px(-1.08f), -px(0.95f))
                        lineTo(px(-1.02f), -px(1.66f))
                        quadraticTo(px(-0.94f), -px(1.86f), px(-0.62f), -px(1.88f))
                        lineTo(px(0.46f), -px(1.86f))
                        quadraticTo(px(0.76f), -px(1.82f), px(0.86f), -px(1.56f))
                        lineTo(px(1.06f), -px(1.02f))
                        close()
                    }
                    drawPath(
                        canopy,
                        Brush.verticalGradient(listOf(Color(0xFFFFD147), Color(0xFFE5A419), Color(0xFFB57C0E)), -px(1.9f), -px(0.95f))
                    )
                    drawPath(canopy, Color(0xFF1F211B), style = Stroke(px(0.045f)))
                    // Hood support ribs
                    drawLine(Color(0x8842310C), Offset(px(-0.38f), -px(1.86f)), Offset(px(-0.42f), -px(1.02f)), px(0.03f))
                    drawLine(Color(0x8842310C), Offset(px(0.18f), -px(1.85f)), Offset(px(0.24f), -px(1.02f)), px(0.03f))
                    // Open passenger compartment shadow + driver silhouette
                    drawRoundRect(Color(0xFF171C19), Offset(px(-0.82f), -px(1.58f)), Size(px(1.08f), px(0.62f)), CornerRadius(px(0.06f)))
                    drawCircle(Color(0xFF2B2E30), px(0.14f), Offset(px(0.40f), -px(1.42f))) // driver head
                    drawRoundRect(Color(0xFF334756), Offset(px(0.24f), -px(1.28f)), Size(px(0.28f), px(0.32f)), CornerRadius(px(0.06f)))
                    // Raked glass windshield + wiper
                    val glass = Path().apply {
                        moveTo(px(0.54f), -px(1.66f))
                        lineTo(px(0.84f), -px(1.58f))
                        lineTo(px(1.01f), -px(1.08f))
                        lineTo(px(0.56f), -px(1.08f))
                        close()
                    }
                    drawPath(glass, Brush.linearGradient(listOf(Color(0xFF8AB5C9), Color(0xFF243946))))
                    drawLine(Color(0xAAFFFFFF), Offset(px(0.65f), -px(1.56f)), Offset(px(0.82f), -px(1.16f)), px(0.03f))
                    // Forest-green lower sheet metal body with rounded rear bumper
                    val body = Path().apply {
                        moveTo(px(-1.14f), -px(0.36f))
                        lineTo(px(-1.14f), -px(0.98f))
                        lineTo(px(1.08f), -px(0.98f))
                        lineTo(px(1.18f), -px(0.76f))
                        lineTo(px(1.16f), -px(0.34f))
                        close()
                    }
                    drawPath(
                        body,
                        Brush.verticalGradient(listOf(Color(0xFF268B59), Color(0xFF1A633E), Color(0xFF103F27)), -px(1.0f), -px(0.32f))
                    )
                    // Iconic yellow side beltline stripe + steel mudguard flare
                    drawRect(Color(0xFFF5B82E), Offset(px(-1.12f), -px(0.92f)), Size(px(2.18f), px(0.11f)))
                    drawPath(body, Color(0xFF112219), style = Stroke(px(0.04f)))
                    // Headlight + tail lamp + flashing amber yield indicator
                    drawCircle(Color(0xFFFFF4C4), px(0.09f), Offset(px(1.16f), -px(0.78f)))
                    drawCircle(Color(0xFFDD3A2E), px(0.06f), Offset(px(-1.13f), -px(0.68f)))
                    // Side mirror
                    drawLine(Color(0xFF2A2D30), Offset(px(0.86f), -px(1.36f)), Offset(px(1.02f), -px(1.42f)), px(0.03f))
                    drawCircle(Color(0xFF8AB5C9), px(0.055f), Offset(px(1.04f), -px(1.42f)))
                    if (hazardBlink) {
                        drawCircle(Color(0xFFFFB74D).copy(alpha = 0.55f), px(0.20f), Offset(px(1.10f), -px(0.60f)))
                        drawCircle(Color(0xFFFFC107), px(0.08f), Offset(px(1.10f), -px(0.60f)))
                        drawCircle(Color(0xFFFFC107), px(0.08f), Offset(px(-1.08f), -px(0.56f)))
                    }
                    // Tiny license plate
                    drawRect(Color(0xFFFFD54F), Offset(px(-0.98f), -px(0.49f)), Size(px(0.44f), px(0.14f)))
                    // Rear & front rotating wheels with hubcaps
                    for (wx in listOf(-0.68f, 0.78f)) {
                        drawCircle(Color(0xFF151618), r, Offset(px(wx), -r * 0.92f))
                        drawCircle(Color(0xFF3E4348), r * 0.66f, Offset(px(wx), -r * 0.92f), style = Stroke(px(0.03f)))
                        drawCircle(Color(0xFFD0D5DA), r * 0.42f, Offset(px(wx), -r * 0.92f))
                        val spokeRad = Math.toRadians(spinDeg.toDouble())
                        val sxSp = cos(spokeRad).toFloat() * r * 0.34f
                        val sySp = sin(spokeRad).toFloat() * r * 0.34f
                        drawLine(Color(0xFF282C30), Offset(px(wx) - sxSp, -r * 0.92f - sySp), Offset(px(wx) + sxSp, -r * 0.92f + sySp), px(0.035f))
                    }
                }
            }
            TrafficType.STATE_BUS -> {
                val r = px(0.48f)
                // Grounded wide chassis shadow (zero radialGradient!)
                drawOval(Color(0x34000000), Offset(px(-3.45f), -px(0.24f)), Size(px(6.9f), px(0.42f)))
                drawOval(Color(0x4C000000), Offset(px(-2.60f), -px(0.17f)), Size(px(5.2f), px(0.28f)))
                withTransform({
                    if (facingDir < 0f) scale(-1f, 1f, pivot = Offset.Zero)
                }) {
                    // Roof luggage rack & tarped trunks
                    drawRect(Color(0xFF5A4832), Offset(px(-2.72f), -px(2.86f)), Size(px(1.55f), px(0.28f)))
                    drawRoundRect(Color(0xFF335B75), Offset(px(-1.05f), -px(2.94f)), Size(px(1.42f), px(0.36f)), CornerRadius(px(0.06f)))
                    drawRoundRect(Color(0xFFA86A2E), Offset(px(0.55f), -px(2.82f)), Size(px(1.12f), px(0.24f)), CornerRadius(px(0.04f)))
                    drawLine(Color(0xFF2D2E30), Offset(px(-2.82f), -px(2.60f)), Offset(px(2.22f), -px(2.60f)), px(0.07f))
                    for (rx in -2..2) {
                        drawLine(Color(0xFF3A3D40), Offset(px(-0.3f + rx * 1.15f), -px(2.60f)), Offset(px(-0.3f + rx * 1.15f), -px(2.44f)), px(0.045f))
                    }
                    // Rear access ladder
                    drawLine(Color(0xFF2E3134), Offset(px(-3.16f), -px(0.55f)), Offset(px(-3.16f), -px(2.58f)), px(0.045f))
                    for (ly in 0..4) {
                        val ry = -px(0.8f + ly * 0.38f)
                        drawLine(Color(0xFF3B3F44), Offset(px(-3.16f), ry), Offset(px(-3.04f), ry), px(0.035f))
                    }
                    // Rounded metal body shell (Classic Indian State Transport Crimson + Ivory livery)
                    val busShell = Path().apply {
                        moveTo(px(-3.10f), -px(0.42f))
                        lineTo(px(-3.10f), -px(2.38f))
                        quadraticTo(px(-3.08f), -px(2.54f), px(-2.85f), -px(2.54f))
                        lineTo(px(2.74f), -px(2.54f))
                        quadraticTo(px(3.04f), -px(2.52f), px(3.08f), -px(2.22f))
                        lineTo(px(3.16f), -px(0.95f))
                        lineTo(px(3.12f), -px(0.42f))
                        close()
                    }
                    drawPath(
                        busShell,
                        Brush.verticalGradient(listOf(Color(0xFFC93E33), Color(0xFF9E261E), Color(0xFF681611)), -px(2.55f), -px(0.40f))
                    )
                    // Cream window belt band
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFFF7EBD2), Color(0xFFE3CEA8)), -px(2.26f), -px(1.30f)),
                        Offset(px(-3.06f), -px(2.24f)),
                        Size(px(6.14f), px(0.90f))
                    )
                    // Lower golden metallic livery stripe & rub-rail
                    drawRect(Color(0xFFF2B63D), Offset(px(-3.08f), -px(1.34f)), Size(px(6.18f), px(0.11f)))
                    drawRect(Color(0xFFF2E6CE), Offset(px(-3.08f), -px(1.16f)), Size(px(6.16f), px(0.06f)))
                    drawRect(Color(0xFF1F2327), Offset(px(-3.12f), -px(0.56f)), Size(px(6.26f), px(0.14f)))
                    drawPath(busShell, Color(0xFF281210), style = Stroke(px(0.05f)))
                    // Destination signboard above windshield
                    drawRoundRect(Color(0xFF12181E), Offset(px(2.22f), -px(2.44f)), Size(px(0.72f), px(0.20f)), CornerRadius(px(0.03f)))
                    drawRect(Color(0xFFFFD54F), Offset(px(2.29f), -px(2.38f)), Size(px(0.58f), px(0.08f)))
                    // Passenger windows with sliding mullions, tinted glass sheen & subtle silhouettes
                    for (i in 0..4) {
                        val wx = px(-2.82f + i * 1.00f)
                        drawRoundRect(
                            Brush.verticalGradient(listOf(Color(0xFF4F738A), Color(0xFF1B2B36)), -px(2.14f), -px(1.44f)),
                            Offset(wx, -px(2.14f)),
                            Size(px(0.84f), px(0.68f)),
                            CornerRadius(px(0.05f))
                        )
                        // Subtle passenger head shadow inside alternating windows
                        if (i % 2 == 0) {
                            drawCircle(Color(0x66121A20), px(0.12f), Offset(wx + px(0.28f), -px(1.70f)))
                        }
                        // Window frame + sliding pane reflection
                        drawLine(Color(0x44FFFFFF), Offset(wx + px(0.12f), -px(2.08f)), Offset(wx + px(0.32f), -px(1.52f)), px(0.04f))
                        drawLine(Color(0xFF2B3238), Offset(wx + px(0.42f), -px(2.14f)), Offset(wx + px(0.42f), -px(1.46f)), px(0.035f))
                        drawRoundRect(Color(0xFF21262B), Offset(wx, -px(2.14f)), Size(px(0.84f), px(0.68f)), CornerRadius(px(0.05f)), style = Stroke(px(0.035f)))
                    }
                    // Folding passenger door seam + glass
                    drawRoundRect(Color(0xFF7D1F18), Offset(px(2.18f), -px(2.16f)), Size(px(0.56f), px(1.58f)), CornerRadius(px(0.04f)))
                    drawRect(Color(0xFF283E4C), Offset(px(2.26f), -px(2.06f)), Size(px(0.40f), px(0.60f)))
                    drawLine(Color(0xFF1D1312), Offset(px(2.46f), -px(2.16f)), Offset(px(2.46f), -px(0.58f)), px(0.03f))
                    // Curved front windshield + driver silhouette
                    val frontGlass = Path().apply {
                        moveTo(px(2.80f), -px(2.16f))
                        lineTo(px(3.04f), -px(2.12f))
                        lineTo(px(3.12f), -px(1.40f))
                        lineTo(px(2.80f), -px(1.40f))
                        close()
                    }
                    drawPath(frontGlass, Brush.linearGradient(listOf(Color(0xFF9AC5D8), Color(0xFF233846))))
                    drawCircle(Color(0xAA182026), px(0.11f), Offset(px(2.90f), -px(1.74f)))
                    drawPath(frontGlass, Color(0xFF1B2024), style = Stroke(px(0.04f)))
                    // Side mirror arm
                    drawLine(Color(0xFF282C30), Offset(px(2.94f), -px(1.94f)), Offset(px(3.26f), -px(1.94f)), px(0.04f))
                    drawRoundRect(Color(0xFF1B2024), Offset(px(3.24f), -px(2.08f)), Size(px(0.10f), px(0.32f)), CornerRadius(px(0.03f)))
                    // Front grille + yellow number plate + bright headlight cone
                    drawRect(Color(0xFF1F2326), Offset(px(2.94f), -px(1.06f)), Size(px(0.20f), px(0.30f)))
                    drawRect(Color(0xFFFFD54F), Offset(px(2.74f), -px(0.68f)), Size(px(0.38f), px(0.14f)))
                    drawCircle(Color(0xFFFFF4C4), px(0.12f), Offset(px(3.12f), -px(0.84f)))
                    // Soft forward headlight glow
                    val beam = Path().apply {
                        moveTo(px(3.14f), -px(0.92f))
                        lineTo(px(5.10f), -px(1.45f))
                        lineTo(px(5.10f), -px(0.18f))
                        lineTo(px(3.14f), -px(0.74f))
                        close()
                    }
                    drawPath(beam, Brush.horizontalGradient(listOf(Color(0x44FFEBA8), Color.Transparent), px(3.14f), px(5.10f)))
                    // Rear brake/tail lamp
                    drawRoundRect(Color(0xFFDD2C24), Offset(px(-3.13f), -px(0.96f)), Size(px(0.10f), px(0.28f)), CornerRadius(px(0.03f)))
                    // Flashing amber yield/hazard turn lamps when honked
                    if (hazardBlink) {
                        drawCircle(Color(0xFFFFB74D).copy(alpha = 0.62f), px(0.26f), Offset(px(3.04f), -px(1.12f)))
                        drawCircle(Color(0xFFFFC107), px(0.10f), Offset(px(3.04f), -px(1.12f)))
                        drawCircle(Color(0xFFFFB74D).copy(alpha = 0.62f), px(0.26f), Offset(px(-3.04f), -px(1.14f)))
                        drawCircle(Color(0xFFFFC107), px(0.10f), Offset(px(-3.04f), -px(1.14f)))
                    }
                    // Heavy steel wheel-well arches & rotating rubber tires with bolted rims
                    for (wx in listOf(-1.95f, 1.85f)) {
                        drawArc(Color(0xFF15181C), 180f, 180f, false, Offset(px(wx) - r * 1.18f, -r * 2.02f), Size(r * 2.36f, r * 2.1f), style = Stroke(px(0.12f)))
                        drawCircle(Color(0xFF141518), r, Offset(px(wx), -r * 0.92f))
                        drawCircle(Color(0xFF282B30), r * 0.72f, Offset(px(wx), -r * 0.92f), style = Stroke(px(0.04f)))
                        drawCircle(Color(0xFFC2C8CE), r * 0.48f, Offset(px(wx), -r * 0.92f))
                        drawCircle(Color(0xFF6B201A), r * 0.22f, Offset(px(wx), -r * 0.92f))
                        for (bolt in 0..5) {
                            val bRad = Math.toRadians((spinDeg + bolt * 60f).toDouble())
                            drawCircle(
                                Color(0xFF23262A),
                                r * 0.065f,
                                Offset(px(wx) + cos(bRad).toFloat() * r * 0.36f, -r * 0.92f + sin(bRad).toFloat() * r * 0.36f)
                            )
                        }
                    }
                }
            }
        }
        // Subtle roof hazard beacon bar when pulling over after air horn
        if (vehicle.yielding) {
            val glow = (0.48f + sin(clock * 11f) * 0.38f).coerceIn(0.1f, 0.9f)
            val topY = if (vehicle.type == TrafficType.STATE_BUS) -px(2.96f) else -px(2.02f)
            drawCircle(Color(0xFFFFB74D).copy(alpha = glow * 0.55f), px(0.28f), Offset(0f, topY))
            drawCircle(Color(0xFFFFD54F).copy(alpha = glow), px(0.10f), Offset(0f, topY))
        }
    }
}

fun DrawScope.drawEscortConvoyVan(
    centerX: Float,
    groundY: Float,
    scale: Float,
    pitchRad: Float,
    wheelAngle: Float,
    hornFlash: Float,
    headlampOn: Boolean
) {
    val px = { m: Float -> m * scale }
    val wheelR = px(0.42f)
    withTransform({
        translate(centerX, groundY)
        rotate(-Math.toDegrees(pitchRad.toDouble()).toFloat(), Offset.Zero)
    }) {
        val body = truckScratchPath
        body.reset()
        body.moveTo(px(-1.7f), -wheelR * 1.0f)
        body.lineTo(px(-1.7f), -px(1.75f))
        body.lineTo(px(0.55f), -px(1.75f))
        body.lineTo(px(0.95f), -px(1.18f))
        body.lineTo(px(1.7f), -px(1.05f))
        body.lineTo(px(1.7f), -wheelR * 1.0f)
        body.close()
        drawPath(body, Color(0xFF465359))
        drawPath(body, Color(0xFF1A1F22), style = Stroke(px(0.05f)))
        drawRect(Color(0xFFE89D3C), Offset(px(-1.66f), -px(0.88f)), Size(px(3.3f), px(0.14f)))
        drawRoundRect(Color(0xFF1F2E36), Offset(px(-1.42f), -px(1.58f)), Size(px(1.9f), px(0.46f)), CornerRadius(px(0.05f)))
        drawCircle(if (hornFlash > 0.1f) Color(0xFFFFD54F) else Color(0xFFD68924), px(0.12f), Offset(px(-0.2f), -px(1.86f)))
        if (headlampOn) {
            val lp = Offset(px(1.7f), -px(0.75f))
            val cone = truckScratchPath
            cone.reset()
            cone.moveTo(lp.x, lp.y)
            cone.lineTo(lp.x + px(4.0f), lp.y - px(0.95f))
            cone.lineTo(lp.x + px(4.0f), lp.y + px(0.8f))
            cone.close()
            drawPath(cone, Brush.horizontalGradient(listOf(Color(0x55FFD27A), Color(0x00FFD27A)), lp.x, lp.x + px(4.0f)))
        }
        drawRigWheel(px(-1.05f), -wheelR, wheelR, wheelAngle, Color(0xFFD5A65A), Color(0xFF4F463E), false)
        drawRigWheel(px(1.02f), -wheelR, wheelR, wheelAngle, Color(0xFFD5A65A), Color(0xFF4F463E), false)
    }
}
