package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.DriveState
import com.example.game.GhatPhysicsEngine
import com.example.game.HazardType
import com.example.game.HeadlightMode
import com.example.game.PaintLivery
import com.example.game.ParticleKind
import com.example.game.PitStopType
import com.example.game.RoadHazard
import com.example.game.RoadProp
import com.example.game.TrafficType
import com.example.game.TrafficVehicle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val chaseScratchPath = Path()
private val chaseDeodarTiers = listOf(
    Triple(0.75f, 0.88f, Color(0xFF1F3824)),
    Triple(1.22f, 0.70f, Color(0xFF28472E)),
    Triple(1.66f, 0.50f, Color(0xFF315636)),
    Triple(2.04f, 0.30f, Color(0xFF3F6A44))
)

private data class ProjectedSlice(
    val zWorld: Float,
    val sx: Float,
    val sy: Float,
    val roadHalfW: Float,
    val scale: Float,
    val curve: Float,
    val onBridge: Boolean
)

/**
 * Rock-solid, mathematically locked 2.5D Rear-Chase Indian Mountain Highway renderer.
 * Uses muted 35mm documentary photographic mountain horizons (ZERO fake sine-wave vector hills),
 * smooth curving/elevating multi-lane asphalt segments, W-beam steel guardrails, yellow-black curbs,
 * lane-grounded mud/puddles/rockfall/cattle, oncoming Indian LHT traffic, and the detailed rear lorry rig.
 */
fun DrawScope.drawChaseHighway25D(
    state: DriveState,
    engine: GhatPhysicsEngine,
    paint: PaintLivery,
    backdropBitmap: ImageBitmap?
) {
    val w = size.width
    val h = size.height
    val biome = state.config.biome
    val weather = state.config.weather
    val twilight = weather.twilightFactor
    val tunnelDark = state.tunnelDarkness.coerceIn(0f, 1f)
    val stonePalette = stonePaletteForBiome(biome)
    val rockCache = RockDrawCache()
    // Dynamic subtle FOV zoom & suspension squat on acceleration/braking + real collision camera shake!
    val speedRatio = (state.speedKmh / 95f).coerceIn(0f, 1f)
    val shakeX = if (state.screenShake > 0.02f) sin(state.rainClock * 92f) * state.screenShake * 11f else 0f
    val shakeY = if (state.screenShake > 0.02f) cos(state.rainClock * 115f) * state.screenShake * 8f else 0f
    val squatY = when {
        state.throttlePressed && state.speedKmh > 2f -> 3.5f
        state.brakePressed && state.speedKmh > 3f -> -4.5f
        else -> 0f
    }
    val horizonY = h * (0.42f + speedRatio * 0.02f) + squatY * 0.45f

    withTransform({
        translate(shakeX, shakeY)
    }) {
    // 1. Sky backdrop & Grounded 35mm Documentary Mountain Horizon Photograph (smooth yaw-integrated panning!)
    val skyTop = mixCol(biome.skyTop, Color(0xFF0A0E14), (twilight * 0.65f + tunnelDark * 0.90f).coerceIn(0f, 1f))
    val skyHor = mixCol(biome.skyHorizon, Color(0xFF1D222B), (twilight * 0.50f + tunnelDark * 0.90f).coerceIn(0f, 1f))
    drawRect(Brush.verticalGradient(listOf(skyTop, skyHor), 0f, horizonY + h * 0.14f))

    if (backdropBitmap != null && tunnelDark < 0.92f) {
        val ratio = backdropBitmap.width.toFloat() / backdropBitmap.height.toFloat()
        val drawH = (h * 0.58f).toInt()
        val drawW = (drawH * ratio).toInt().coerceAtLeast(w.toInt())
        // Smooth continuous heading yaw + gentle lateral drift (eliminates jerky snap on curves!)
        val panRaw = state.worldHeadingYaw * 165f + state.truckLaneX * 14f
        val panShift = ((panRaw % drawW) + drawW) % drawW
        val photoAlpha = ((0.94f - twilight * 0.42f) * (1f - tunnelDark)).coerceIn(0f, 0.96f)
        val topY = (horizonY - drawH * 0.72f).toInt().coerceAtMost(0)
        drawImage(backdropBitmap, dstOffset = IntOffset(-panShift.toInt(), topY), dstSize = IntSize(drawW + 2, drawH), alpha = photoAlpha)
        drawImage(backdropBitmap, dstOffset = IntOffset((drawW - panShift).toInt(), topY), dstSize = IntSize(drawW + 2, drawH), alpha = photoAlpha)
    }

    // Soft natural distance haze bridging the documentary photo horizon into the road vanishing point
    val fogTint = mixCol(biome.skyHorizon, Color(0xFFCFD6D8), 0.35f + weather.fogDensity * 0.4f)
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, fogTint.copy(alpha = 0.28f + weather.fogDensity * 0.35f), fogTint.copy(alpha = 0.52f + weather.fogDensity * 0.28f)),
            startY = horizonY - h * 0.10f,
            endY = horizonY + h * 0.12f
        ),
        topLeft = Offset(0f, horizonY - h * 0.10f),
        size = Size(w, h * 0.22f)
    )
    if (state.lightningFlash > 0.05f) {
        drawRect(Color(0xFFF3F7FF).copy(alpha = state.lightningFlash * 0.42f))
    }

    // Ground base plane beneath horizon (so hills never reveal raw sky holes)
    val baseGround = mixCol(biome.rockShadow, biome.foliageColor, 0.35f)
    drawRect(
        Brush.verticalGradient(listOf(mixCol(biome.rockPrimary, fogTint, 0.5f), baseGround), horizonY, h),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    // 2. Build 2.5D Projected Road Slices (near -> far accumulation for natural curves & hill crests!)
    val segLen = 3.2f
    val drawCount = 86
    val camDepth = 0.86f
    val camHeight = 3.15f + (if (state.airborne) 0.45f else 0f)
    val camBaseY = engine.roadElevation(state.truckX) + camHeight
    val roadWorldHalfW = 5.4f // generous 2-lane Indian National Highway + shoulder clearance!
    val baseZ = state.truckX
    val camLaneOffset = state.truckLaneX * 0.72f * roadWorldHalfW

    val slices = ArrayList<ProjectedSlice>(drawCount)
    var curveAccum = 0f
    var dxAccum = 0f

    for (i in 0 until drawCount) {
        val distZ = (i + 1) * segLen
        val wx = baseZ + distZ
        val elev = engine.roadElevation(wx)
        val c = engine.roadCurvature(wx)
        dxAccum += c * 0.042f
        curveAccum += dxAccum * 1.15f

        val pScale = camDepth / (distZ / 3.8f)
        val worldXOffset = -camLaneOffset + curveAccum * 4.4f
        val sx = w * 0.5f + worldXOffset * pScale * (w * 0.24f)
        val sy = (horizonY + (camBaseY - elev) * pScale * (h * 0.22f)).coerceIn(horizonY - h * 0.14f, h * 1.35f)
        val rw = (roadWorldHalfW * pScale * (w * 0.20f)).coerceAtLeast(2f)

        slices.add(ProjectedSlice(wx, sx, sy, rw, pScale, c, engine.isOnBridge(wx)))
    }

    // Track horizon occlusion clip from near-to-far? Wait: painters order back-to-front is clean for smooth ghats!
    val isWet = weather.rainIntensity > 0.22f
    val tarmacDark = if (isWet) Color(0xFF23272A) else Color(0xFF2D3033)
    val tarmacAlt = if (isWet) Color(0xFF292E32) else Color(0xFF35383B)
    val shoulderDark = mixCol(Color(0xFF6B5A48), biome.rockPrimary, 0.35f)
    val shoulderAlt = mixCol(Color(0xFF5A4A3A), biome.rockPrimary, 0.28f)
    val terrainA = mixCol(biome.foliageColor, biome.rockPrimary, 0.42f)
    val terrainB = mixCol(biome.rockShadow, biome.foliageColor, 0.32f)

    // Pre-index hazards, traffic, pit-stops, props for crisp back-to-front rendering
    val mandiX = state.config.lengthMeters

    // Monotonic horizon occlusion tracker eliminates flickering gaps over crests!
    var maxClipY = h + 16f
    for (i in 0 until drawCount) {
        val s = slices[i]
        if (s.sy > maxClipY) {
            slices[i] = s.copy(sy = maxClipY)
        } else {
            maxClipY = s.sy
        }
    }

    for (i in drawCount - 1 downTo 1) {
        val far = slices[i]
        val near = slices[i - 1]
        if (near.sy <= far.sy + 0.25f) continue

        val band = ((far.zWorld / segLen).toInt()) % 2 == 0
        val fogFactor = (i.toFloat() / drawCount).coerceIn(0f, 1f).let { it * it * (0.45f + weather.fogDensity * 0.45f) }

        // Outer terrain skirts extending cleanly to left & right screen edges
        val terrainCol = mixCol(if (band) terrainA else terrainB, fogTint, fogFactor)
        drawRect(
            color = terrainCol,
            topLeft = Offset(0f, far.sy - 1f),
            size = Size(w, (near.sy - far.sy + 2f).coerceAtLeast(1f))
        )

        // Gravel / earth shoulders flanking the asphalt deck
        val shMul = 1.24f
        drawQuad(
            near.sx - near.roadHalfW * shMul, near.sy,
            near.sx + near.roadHalfW * shMul, near.sy,
            far.sx + far.roadHalfW * shMul, far.sy,
            far.sx - far.roadHalfW * shMul, far.sy,
            mixCol(if (band) shoulderDark else shoulderAlt, fogTint, fogFactor)
        )

        // Weathered multi-lane dark asphalt surface (NOT pale white!)
        val roadCol = mixCol(
            if (far.onBridge) (if (band) Color(0xFF3E3B37) else Color(0xFF47433E))
            else (if (band) tarmacDark else tarmacAlt),
            fogTint,
            fogFactor
        )
        drawQuad(
            near.sx - near.roadHalfW, near.sy,
            near.sx + near.roadHalfW, near.sy,
            far.sx + far.roadHalfW, far.sy,
            far.sx - far.roadHalfW, far.sy,
            roadCol
        )

        // Alternating yellow & dark-charcoal Indian highway curb blocks
        val curbCol = mixCol(if (band) Color(0xFFC8A03E) else Color(0xFF2B2C2E), fogTint, fogFactor)
        val cIn = 0.96f
        val cOut = 1.04f
        drawQuad(
            near.sx - near.roadHalfW * cOut, near.sy, near.sx - near.roadHalfW * cIn, near.sy,
            far.sx - far.roadHalfW * cIn, far.sy, far.sx - far.roadHalfW * cOut, far.sy, curbCol
        )
        drawQuad(
            near.sx + near.roadHalfW * cIn, near.sy, near.sx + near.roadHalfW * cOut, near.sy,
            far.sx + far.roadHalfW * cOut, far.sy, far.sx + far.roadHalfW * cIn, far.sy, curbCol
        )

        // Subtle dashed muted center lane divider (authentic Indian 2-lane highway)
        if (((far.zWorld / segLen).toInt()) % 3 == 0) {
            val lw = 0.032f
            drawQuad(
                near.sx - near.roadHalfW * lw, near.sy,
                near.sx + near.roadHalfW * lw, near.sy,
                far.sx + far.roadHalfW * lw, far.sy,
                far.sx - far.roadHalfW * lw, far.sy,
                mixCol(Color(0xBBCFC8B5), fogTint, fogFactor)
            )
        }

        // Subtle faint edge rumble lines inside curbs
        val edgeColor = mixCol(if (isWet) Color(0x559EB2BE) else Color(0x66C7BC9E), fogTint, fogFactor)
        for (side in listOf(-1f, 1f)) {
            drawQuad(
                near.sx + side * near.roadHalfW * 0.88f, near.sy,
                near.sx + side * near.roadHalfW * 0.91f, near.sy,
                far.sx + side * far.roadHalfW * 0.91f, far.sy,
                far.sx + side * far.roadHalfW * 0.88f, far.sy,
                edgeColor
            )
        }

        // Lane-grounded Natural Hazards sitting FLUSH inside the asphalt segment quad!
        val segZMid = (near.zWorld + far.zWorld) * 0.5f
        state.hazards.forEach { hz ->
            if (segZMid >= hz.startX && segZMid <= hz.startX + hz.length) {
                drawChaseHazardSlice(hz, near, far, band, fogTint, fogFactor)
            }
        }

        // Galvanized W-Beam Steel Guardrail / Stone Masonry Viaduct Parapet on both sides
        if (i % 2 == 0) {
            val railHNear = near.roadHalfW * (if (near.onBridge) 0.24f else 0.16f)
            val railHFar = far.roadHalfW * (if (far.onBridge) 0.24f else 0.16f)
            val postColor = mixCol(if (near.onBridge) Color(0xFF6B5D51) else Color(0xFF3E4246), fogTint, fogFactor)
            val beamColor = mixCol(if (near.onBridge) Color(0xFF8C7A68) else Color(0xFF9EA5AB), fogTint, fogFactor)
            for (side in listOf(-1f, 1f)) {
                val nx = near.sx + side * near.roadHalfW * 1.12f
                val fx = far.sx + side * far.roadHalfW * 1.12f
                // Vertical post
                val postW = (near.roadHalfW * 0.025f).coerceAtLeast(1.2f)
                drawLine(postColor, Offset(nx, near.sy), Offset(nx, near.sy - railHNear), postW)
                // Horizontal W-beam rail connecting near -> far
                drawLine(beamColor, Offset(nx, near.sy - railHNear * 0.72f), Offset(fx, far.sy - railHFar * 0.72f), (postW * 1.4f).coerceAtLeast(1.5f))
                if (near.onBridge) {
                    drawLine(beamColor, Offset(nx, near.sy - railHNear), Offset(fx, far.sy - railHFar), (postW * 1.8f).coerceAtLeast(2f))
                }
            }
        }

        // Chevron Curve Warning Signs (`‹‹‹` / `›››`) on sharp mountain bends!
        if (abs(near.curve) > 0.35f && ((near.zWorld / segLen).toInt()) % 5 == 0) {
            val outerSide = if (near.curve > 0f) -1f else 1f
            val sx = near.sx + outerSide * near.roadHalfW * 1.24f
            val sh = near.roadHalfW * 0.28f
            val sw = sh * 0.72f
            drawLine(Color(0xFF2B2E31), Offset(sx, near.sy), Offset(sx, near.sy - sh * 1.4f), (sw * 0.16f).coerceAtLeast(1.2f))
            drawRect(mixCol(Color(0xFFE5B13A), fogTint, fogFactor), Offset(sx - sw * 0.5f, near.sy - sh * 1.6f), Size(sw, sh * 0.72f))
            drawRect(Color(0xFF1A1C1E), Offset(sx - sw * 0.5f, near.sy - sh * 1.6f), Size(sw, sh * 0.72f), style = Stroke(1f))
        }

        // Roadside Trees, Kilometers Stones, Poles & Indian Props anchored strictly on outer shoulder!
        state.props.forEach { prop ->
            if (prop.x >= near.zWorld && prop.x < far.zWorld) {
                drawChaseProp(prop, near, fogTint, fogFactor)
            }
        }

        // Roadside Pit-Stops (Highway Diesel, Sharma Ji Chai Dhaba, Toll Plaza, Mistry Repair Yard)
        state.pitStops.forEach { ps ->
            if (ps.x >= near.zWorld && ps.x < far.zWorld) {
                drawChasePitStop(ps.type, near, fogTint, fogFactor)
            }
        }

        // Mandi Destination Archway
        if (mandiX >= near.zWorld && mandiX < far.zWorld) {
            val span = near.roadHalfW * 1.18f
            val ah = near.roadHalfW * 0.96f
            drawRect(Color(0xFF8C5332), Offset(near.sx - span, near.sy - ah), Size(near.roadHalfW * 0.16f, ah))
            drawRect(Color(0xFF8C5332), Offset(near.sx + span - near.roadHalfW * 0.16f, near.sy - ah), Size(near.roadHalfW * 0.16f, ah))
            drawRect(Color(0xFFD9953B), Offset(near.sx - span - 2f, near.sy - ah - near.roadHalfW * 0.22f), Size(span * 2f + 4f, near.roadHalfW * 0.26f))
            drawRect(Color(0xFFF3E6CA), Offset(near.sx - span * 0.85f, near.sy - ah - near.roadHalfW * 0.16f), Size(span * 1.7f, near.roadHalfW * 0.14f))
        }

        // Crossing Cattle Herd sprites inside segment
        state.hazards.forEach { hz ->
            if (hz.type == HazardType.CROSSING_HERD && hz.startX >= near.zWorld && hz.startX < far.zWorld) {
                drawChaseHerd(hz, near, state.rainClock)
            }
        }

        // Rockfall Landslide Boulders sitting squarely on road lane (faceted geological stone + scree!)
        for (hIdx in state.hazards.indices) {
            val hz = state.hazards[hIdx]
            if (hz.type == HazardType.ROCKFALL && segZMid >= hz.startX && segZMid <= hz.startX + hz.length) {
                val rCenter = near.sx + hz.laneCenter * near.roadHalfW
                val rSize = (near.roadHalfW * 0.16f).coerceAtLeast(3.5f)
                val jitter = sin(segZMid * 3.1f) * near.roadHalfW * 0.11f
                drawRealisticBoulder(
                    cache = rockCache,
                    cx = rCenter + jitter,
                    groundY = near.sy,
                    radius = rSize,
                    seed = hz.id * 29 + segZMid.toInt(),
                    palette = stonePalette,
                    fogTint = fogTint,
                    fogFactor = fogFactor
                )
            }
        }

        // Deep Mountain Tunnel Carved Stone Arch Vault, Walls & Flickering Sodium Overhead Lamps!
        state.tunnels.forEach { tn ->
            if (segZMid >= tn.startX && segZMid <= tn.endX) {
                val wallHNear = near.roadHalfW * 1.48f
                val wallHFar = far.roadHalfW * 1.48f
                val innerNearW = near.roadHalfW * 1.15f
                val innerFarW = far.roadHalfW * 1.15f
                val isPortal = abs(segZMid - tn.startX) < segLen * 1.4f || abs(segZMid - tn.endX) < segLen * 1.4f
                val wallTone = if (isPortal) Color(0xFF47413B) else if (band) Color(0xFF1F1E1E) else Color(0xFF282625)
                val rockCol = mixCol(wallTone, Color(0xFF0A0B0D), (fogFactor * 0.6f).coerceIn(0f, 0.7f))

                // Left & Right carved tunnel walls expanding cleanly to screen edge
                drawQuad(
                    0f, near.sy, near.sx - innerNearW, near.sy,
                    far.sx - innerFarW, far.sy, 0f, far.sy,
                    rockCol
                )
                drawQuad(
                    near.sx + innerNearW, near.sy, w, near.sy,
                    w, far.sy, far.sx + innerFarW, far.sy,
                    rockCol
                )
                // Dark overhead rock vault slab closing sky above highway!
                drawQuad(
                    near.sx - innerNearW, near.sy - wallHNear, near.sx + innerNearW, near.sy - wallHNear,
                    far.sx + innerFarW, far.sy - wallHFar, far.sx - innerFarW, far.sy - wallHFar,
                    Color(0xFF121213)
                )
                // Solid left/right cliff mountain mass outside portal arch
                drawQuad(
                    0f, 0f, near.sx - innerNearW, near.sy - wallHNear,
                    far.sx - innerFarW, far.sy - wallHFar, 0f, 0f,
                    Color(0xFF171615)
                )
                drawQuad(
                    near.sx + innerNearW, near.sy - wallHNear, w, 0f,
                    w, 0f, far.sx + innerFarW, far.sy - wallHFar,
                    Color(0xFF171615)
                )
                // Overhead amber warning portal lintel + flickering sodium-vapor tunnel ceiling lamps
                if (isPortal) {
                    drawRect(
                        Color(0xFF574E45),
                        Offset(near.sx - innerNearW * 1.12f, near.sy - wallHNear - near.roadHalfW * 0.25f),
                        Size(innerNearW * 2.24f, near.roadHalfW * 0.28f)
                    )
                    // Hazard chevron stripes across tunnel entry lintel
                    drawRect(
                        Color(0xFFE5B13A),
                        Offset(near.sx - innerNearW * 0.72f, near.sy - wallHNear - near.roadHalfW * 0.16f),
                        Size(innerNearW * 1.44f, near.roadHalfW * 0.12f)
                    )
                } else if (((far.zWorld / segLen).toInt()) % 4 == 0) {
                    val flicker = 0.76f + sin(state.rainClock * 18f + far.zWorld) * 0.18f
                    val lampR = (near.roadHalfW * 0.08f).coerceAtLeast(2.2f)
                    val ly = near.sy - wallHNear * 0.90f
                    drawCircle(Color(0xFFFFB74D).copy(alpha = flicker * 0.34f), lampR * 3.4f, Offset(near.sx, ly))
                    drawOval(Color(0xFFFFE082).copy(alpha = flicker), Offset(near.sx - lampR * 1.5f, ly - lampR * 0.45f), Size(lampR * 3f, lampR * 0.9f))
                }
            }
        }

        // Traffic Vehicles (authentic Indian Left-Hand Traffic: Oncoming Bus RIGHT, Auto LEFT!)
        state.traffic.forEach { tv ->
            if (tv.x >= near.zWorld && tv.x < far.zWorld) {
                drawChaseTrafficVehicle(tv, near, fogTint, fogFactor, state.rainClock)
            }
        }
    }

    // 2B. Dramatic Twin High-Beam / Fog Light Cones slicing forward through darkness & deep mist!
    if (state.headlightMode != HeadlightMode.OFF) {
        val isFogHigh = state.headlightMode == HeadlightMode.HIGH_FOG
        val coneSpread = if (isFogHigh) 0.40f else 0.22f
        val coneTopY = horizonY + (if (isFogHigh) -h * 0.02f else h * 0.08f)
        val alphaBase = when {
            isFogHigh && tunnelDark > 0.2f -> 0.46f
            isFogHigh -> 0.26f + weather.fogDensity * 0.16f + twilight * 0.18f
            tunnelDark > 0.2f -> 0.28f
            else -> 0.14f + twilight * 0.12f
        }
        val beamCol = if (isFogHigh) Color(0xFFFFDF8E) else Color(0xFFFFF4D2)
        val srcX = w * 0.5f + state.steerVisualAngle * 14f
        val srcY = h * 0.88f
        for (side in listOf(-1f, 1f)) {
            val ox = srcX + side * (h * 0.105f)
            val beamPath = chaseScratchPath
            beamPath.reset()
            beamPath.moveTo(ox - side * 4f, srcY)
            beamPath.lineTo(ox + side * (w * coneSpread) - w * (if (isFogHigh) 0.08f else 0.04f), coneTopY)
            beamPath.lineTo(ox + side * (w * coneSpread) + w * (if (isFogHigh) 0.16f else 0.08f), coneTopY)
            beamPath.lineTo(ox + side * 12f, srcY)
            beamPath.close()
            drawPath(
                beamPath,
                Brush.verticalGradient(
                    listOf(Color.Transparent, beamCol.copy(alpha = alphaBase * 0.55f), beamCol.copy(alpha = alphaBase)),
                    startY = coneTopY,
                    endY = srcY
                )
            )
        }
    }

    // 3. Player's High-Detail 2.5D Rear-Chase Indian Lorry pinned cleanly to bottom tarmac!
    val truckGroundY = h * 0.945f
    val truckCenterX = w * 0.5f + state.steerVisualAngle * 14f
    val truckScale = (h / 6.9f).coerceIn(48f, 92f)
    val shoulderVib = if (state.onShoulder && state.speedKmh > 4f) sin(state.rainClock * 55f) * 2.8f else 0f
    val leanRad = (state.steerVisualAngle * 0.085f + state.roadCurve * (state.speedKmh / 90f) * 0.06f).coerceIn(-0.14f, 0.14f)
    val bounceY = (state.wheelCompression.average().toFloat() * 16f - (if (state.airborne) 18f else 0f)).coerceIn(-22f, 12f)

    drawRearChaseTruck(
        centerX = truckCenterX,
        groundY = truckGroundY,
        truckScale = truckScale,
        truck = state.config.truck,
        paint = paint,
        cargo = state.config.cargo,
        leanRad = leanRad,
        bounceY = bounceY,
        steerAngle = state.steerVisualAngle,
        speedKmh = state.speedKmh,
        braking = state.brakePressed || (state.retarderOn && state.speedKmh > 12f),
        headlampOn = state.headlampOn,
        brakeTemp = state.brakeTemp,
        rustLevel = state.rustLevel,
        tireHealth = state.tireHealth,
        strapIntegrity = state.strapIntegrity,
        lotusTrimEnabled = state.config.lotusTrimEnabled,
        clock = state.rainClock,
        hornWave = state.hornWave,
        vibrationY = shoulderVib,
        slogan = state.config.slogan
    )

    // Live Diesel Exhaust Soot & Radiator Steam drifting naturally from rear lorry
    if (state.throttlePressed || state.rpm > 0.35f) {
        val stackX = truckCenterX - truckScale * 1.02f
        val stackY = truckGroundY - truckScale * 2.55f
        for (p in 0..4) {
            val t = ((state.rainClock * 1.9f + p * 0.21f) % 1f)
            val puffCol = mixCol(Color(0xFF7D8287), Color(0xFF1A1C1F), state.sootIntensity)
            drawCircle(
                puffCol.copy(alpha = (1f - t) * (0.28f + state.sootIntensity * 0.32f)),
                truckScale * (0.14f + t * 0.28f),
                Offset(stackX - t * 24f + state.roadCurve * t * 18f, stackY - t * 52f)
            )
        }
    }
    if (state.coolantBoiling) {
        for (p in 0..4) {
            val t = ((state.rainClock * 2.2f + p * 0.20f) % 1f)
            drawCircle(
                Color(0xFFF5F2EC).copy(alpha = (1f - t) * 0.48f),
                truckScale * (0.18f + t * 0.36f),
                Offset(truckCenterX + (p - 2) * 16f, truckGroundY - truckScale * 2.3f - t * 64f)
            )
        }
    }

    // 4. Monsoon Rain Streaks, Tunnel Darkness Vignette, Crash Sparks & Cracked Windshield Overlay!
    // Render active SPARK particles in screen space around the lorry when colliding/scraping guardrails!
    state.particles.filter { it.kind == ParticleKind.SPARK }.forEach { sp ->
        val a = (sp.life / sp.maxLife).coerceIn(0f, 1f)
        val dx = (sp.x - state.truckX) * 28f
        val sx = (truckCenterX + dx).coerceIn(20f, w - 20f)
        val sy = (truckGroundY - sp.y * 44f).coerceIn(40f, h - 20f)
        drawCircle(Color(0xFFFFD54F).copy(alpha = a), (sp.size * 22f).coerceAtLeast(2.2f), Offset(sx, sy))
        drawCircle(Color.White.copy(alpha = a * 0.85f), (sp.size * 10f).coerceAtLeast(1.2f), Offset(sx, sy))
    }

    drawChaseAtmosphere(state, w, h)
    }
}

private fun DrawScope.drawChaseHazardSlice(
    hz: RoadHazard,
    near: ProjectedSlice,
    far: ProjectedSlice,
    band: Boolean,
    fogTint: Color,
    fogFactor: Float
) {
    val l = hz.laneCenter - hz.laneHalfWidth
    val r = hz.laneCenter + hz.laneHalfWidth
    when (hz.type) {
        HazardType.MUD_PIT -> {
            val mudCol = mixCol(if (band) Color(0xFF422E1E) else Color(0xFF4E3724), fogTint, fogFactor)
            drawQuad(
                near.sx + l * near.roadHalfW, near.sy,
                near.sx + r * near.roadHalfW, near.sy,
                far.sx + r * far.roadHalfW, far.sy,
                far.sx + l * far.roadHalfW, far.sy,
                mudCol.copy(alpha = 0.88f)
            )
            // Darker wet tire ruts inside mud patch
            for (rut in listOf(-0.18f, 0.18f)) {
                val rc = hz.laneCenter + rut * hz.laneHalfWidth * 2f
                drawQuad(
                    near.sx + (rc - 0.05f) * near.roadHalfW, near.sy,
                    near.sx + (rc + 0.05f) * near.roadHalfW, near.sy,
                    far.sx + (rc + 0.05f) * far.roadHalfW, far.sy,
                    far.sx + (rc - 0.05f) * far.roadHalfW, far.sy,
                    Color(0xFF281A10).copy(alpha = 0.65f)
                )
            }
        }
        HazardType.FLOOD_DIP -> {
            // Natural translucent slate-blue shallow rainwater puddle reflecting overcast sky (NO white bar!)
            val waterCol = mixCol(Color(0xFF2C4852), fogTint, fogFactor * 0.65f + 0.18f)
            drawQuad(
                near.sx + l * near.roadHalfW, near.sy,
                near.sx + r * near.roadHalfW, near.sy,
                far.sx + r * far.roadHalfW, far.sy,
                far.sx + l * far.roadHalfW, far.sy,
                waterCol.copy(alpha = if (band) 0.56f else 0.48f)
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawChaseProp(prop: RoadProp, sl: ProjectedSlice, fogTint: Color, fogFactor: Float) {
    val side = if (prop.id % 2 == 0) -1f else 1f
    val px = sl.sx + side * sl.roadHalfW * 1.48f
    val py = sl.sy
    val sz = (sl.roadHalfW * 0.44f).coerceAtLeast(3f)
    if (sz < 4.5f) return

    // Soft grounded shadow
    drawOval(Color(0x4A000000), Offset(px - sz * 0.72f, py - sz * 0.12f), Size(sz * 1.44f, sz * 0.25f))

    val style = prop.id % 4
    when (style) {
        0 -> {
            // Layered Himalayan Deodar Pine / Cypress conifer (jagged boughs, NOT a circle on a stick!)
            val trunkCol = mixCol(Color(0xFF3E2D1F), fogTint, fogFactor)
            drawLine(trunkCol, Offset(px, py), Offset(px, py - sz * 1.35f), (sz * 0.14f).coerceAtLeast(1.4f))
            for (ti in chaseDeodarTiers.indices) {
                val (yOff, hw, c) = chaseDeodarTiers[ti]
                val bough = chaseScratchPath
                bough.reset()
                bough.moveTo(px - sz * hw, py - sz * yOff)
                bough.lineTo(px, py - sz * (yOff + 0.68f))
                bough.lineTo(px + sz * hw, py - sz * yOff)
                bough.lineTo(px, py - sz * (yOff - 0.10f))
                bough.close()
                drawPath(bough, mixCol(c, fogTint, fogFactor))
            }
        }
        1 -> {
            // Sprawling Indian Banyan / Neem tree with buttress roots & multi-cluster canopy
            val trunkCol = mixCol(Color(0xFF473120), fogTint, fogFactor)
            drawLine(trunkCol, Offset(px, py), Offset(px, py - sz * 1.45f), (sz * 0.24f).coerceAtLeast(2f))
            drawLine(trunkCol, Offset(px - sz * 0.42f, py - sz * 1.25f), Offset(px - sz * 0.40f, py), (sz * 0.06f).coerceAtLeast(1f))
            drawLine(trunkCol, Offset(px + sz * 0.44f, py - sz * 1.25f), Offset(px + sz * 0.42f, py), (sz * 0.06f).coerceAtLeast(1f))
            val dLeaf = mixCol(Color(0xFF1F3E25), fogTint, fogFactor)
            val mLeaf = mixCol(Color(0xFF2E5934), fogTint, fogFactor)
            val lLeaf = mixCol(Color(0xFF447647), fogTint, fogFactor)
            drawCircle(dLeaf, sz * 0.54f, Offset(px - sz * 0.50f, py - sz * 1.42f))
            drawCircle(dLeaf, sz * 0.56f, Offset(px + sz * 0.52f, py - sz * 1.38f))
            drawCircle(mLeaf, sz * 0.62f, Offset(px, py - sz * 1.78f))
            drawCircle(lLeaf, sz * 0.36f, Offset(px - sz * 0.25f, py - sz * 1.98f))
            drawCircle(lLeaf, sz * 0.30f, Offset(px + sz * 0.28f, py - sz * 1.90f))
        }
        2 -> {
            // Authentic Yellow-Top / White-Body Indian National Highway Kilometer Milestone (`NH-48`)
            val mw = (sz * 0.46f).coerceAtLeast(4f)
            val mh = (sz * 0.72f).coerceAtLeast(6f)
            drawRoundRect(
                mixCol(Color(0xFFECE6D8), fogTint, fogFactor),
                Offset(px - mw * 0.5f, py - mh * 0.72f),
                Size(mw, mh * 0.72f),
                CornerRadius(mw * 0.1f)
            )
            drawRoundRect(
                mixCol(Color(0xFFE8B42E), fogTint, fogFactor),
                Offset(px - mw * 0.5f, py - mh),
                Size(mw, mh * 0.36f),
                CornerRadius(mw * 0.28f)
            )
        }
        else -> {
            // Natural stratified mountain boulder outcrop + hillside grass tuft
            val rock = mixCol(Color(0xFF564B41), fogTint, fogFactor)
            val hi = mixCol(Color(0xFF7D7063), fogTint, fogFactor)
            val bush = mixCol(Color(0xFF2D4B2F), fogTint, fogFactor)
            drawOval(rock, Offset(px - sz * 0.65f, py - sz * 0.55f), Size(sz * 1.3f, sz * 0.58f))
            drawOval(hi, Offset(px - sz * 0.45f, py - sz * 0.50f), Size(sz * 0.75f, sz * 0.28f))
            drawCircle(bush, sz * 0.32f, Offset(px + sz * 0.55f, py - sz * 0.24f))
        }
    }
}

private fun DrawScope.drawChasePitStop(type: PitStopType, sl: ProjectedSlice, fogTint: Color, fogFactor: Float) {
    val px = sl.sx - sl.roadHalfW * 1.56f
    val py = sl.sy
    val sz = (sl.roadHalfW * 0.42f).coerceAtLeast(4f)
    if (sz < 6f) return
    val roofCol = when (type) {
        PitStopType.DIESEL_PUMP -> Color(0xFFB53B2F)
        PitStopType.CHAI_DHABA -> Color(0xFFD9953B)
        PitStopType.TOLL_NAKA -> Color(0xFF476370)
        PitStopType.REPAIR_YARD -> Color(0xFF2D6E6B)
    }
    drawRect(mixCol(Color(0xFF3E3A36), fogTint, fogFactor), Offset(px - sz * 0.9f, py - sz * 1.5f), Size(sz * 1.8f, sz * 1.5f))
    drawRect(mixCol(roofCol, fogTint, fogFactor), Offset(px - sz * 1.15f, py - sz * 1.95f), Size(sz * 2.3f, sz * 0.48f))
}

private fun DrawScope.drawChaseHerd(hz: RoadHazard, sl: ProjectedSlice, clock: Float) {
    val shift = hz.clearProgress * 0.9f
    val alpha = (1f - hz.clearProgress * 0.72f).coerceIn(0f, 1f)
    val sz = (sl.roadHalfW * 0.14f).coerceAtLeast(3f)
    for (i in 0..1) {
        val cx = sl.sx + (hz.laneCenter + shift + i * 0.24f) * sl.roadHalfW
        val cy = sl.sy
        drawOval(Color(0x44000000).copy(alpha = alpha), Offset(cx - sz, cy - sz * 0.2f), Size(sz * 2f, sz * 0.4f))
        drawOval((if (i == 0) Color(0xFFE5DAC6) else Color(0xFF5A4536)).copy(alpha = alpha), Offset(cx - sz * 0.85f, cy - sz * 1.1f), Size(sz * 1.7f, sz * 0.85f))
        drawLine(Color(0xFF2B211A).copy(alpha = alpha), Offset(cx - sz * 0.45f, cy - sz * 0.4f), Offset(cx - sz * 0.45f, cy + sin(clock * 6f + i) * 1.5f), (sz * 0.18f).coerceAtLeast(1f))
        drawLine(Color(0xFF2B211A).copy(alpha = alpha), Offset(cx + sz * 0.45f, cy - sz * 0.4f), Offset(cx + sz * 0.45f, cy), (sz * 0.18f).coerceAtLeast(1f))
    }
}

private fun DrawScope.drawChaseTrafficVehicle(tv: TrafficVehicle, sl: ProjectedSlice, fogTint: Color, fogFactor: Float, clock: Float) {
    val effectiveLane = if (tv.isOncoming) tv.laneX + tv.yieldOffset * 0.24f else tv.laneX - tv.yieldOffset * 0.30f
    val cx = sl.sx + effectiveLane * sl.roadHalfW
    val cy = sl.sy
    val sz = (sl.roadHalfW * (if (tv.type == TrafficType.STATE_BUS) 0.34f else 0.19f)).coerceAtLeast(4f)
    if (sz < 5f) return

    // Grounded contact shadow
    drawOval(Color(0x66000000), Offset(cx - sz * 1.05f, cy - sz * 0.18f), Size(sz * 2.1f, sz * 0.4f))

    if (tv.type == TrafficType.AUTO_RICKSHAW) {
        // Rear of Indian Green-and-Yellow Auto-Rickshaw
        drawRoundRect(mixCol(Color(0xFF1F5D3A), fogTint, fogFactor), Offset(cx - sz * 0.72f, cy - sz * 1.32f), Size(sz * 1.44f, sz * 1.05f), CornerRadius(sz * 0.14f))
        drawRoundRect(mixCol(Color(0xFF3E3B36), fogTint, fogFactor), Offset(cx - sz * 0.68f, cy - sz * 1.66f), Size(sz * 1.36f, sz * 0.46f), CornerRadius(sz * 0.18f))
        drawRect(mixCol(Color(0xFFE8B42E), fogTint, fogFactor), Offset(cx - sz * 0.70f, cy - sz * 0.75f), Size(sz * 1.40f, sz * 0.24f))
        // Rear tires & glowing red tail lights
        drawRect(Color(0xFF121417), Offset(cx - sz * 0.72f, cy - sz * 0.36f), Size(sz * 0.26f, sz * 0.38f))
        drawRect(Color(0xFF121417), Offset(cx + sz * 0.46f, cy - sz * 0.36f), Size(sz * 0.26f, sz * 0.38f))
        drawCircle(Color(0xFFE03E2E), sz * 0.09f, Offset(cx - sz * 0.48f, cy - sz * 0.56f))
        drawCircle(Color(0xFFE03E2E), sz * 0.09f, Offset(cx + sz * 0.48f, cy - sz * 0.56f))
    } else {
        // Oncoming / Same-dir Indian State ST Bus
        val bodyCol = mixCol(if (tv.isOncoming) Color(0xFFB53B2F) else Color(0xFFD9953B), fogTint, fogFactor)
        drawRoundRect(bodyCol, Offset(cx - sz * 0.85f, cy - sz * 2.1f), Size(sz * 1.7f, sz * 1.85f), CornerRadius(sz * 0.12f))
        drawRect(mixCol(Color(0xFFEAE2CF), fogTint, fogFactor), Offset(cx - sz * 0.85f, cy - sz * 1.45f), Size(sz * 1.7f, sz * 0.28f))
        drawRoundRect(Color(0xFF1D2C36), Offset(cx - sz * 0.72f, cy - sz * 1.92f), Size(sz * 1.44f, sz * 0.52f), CornerRadius(sz * 0.06f))
        drawRect(Color(0xFF121417), Offset(cx - sz * 0.82f, cy - sz * 0.34f), Size(sz * 0.32f, sz * 0.36f))
        drawRect(Color(0xFF121417), Offset(cx + sz * 0.50f, cy - sz * 0.34f), Size(sz * 0.32f, sz * 0.36f))
        if (tv.isOncoming) {
            // Warm glowing front headlamps coming down the right lane!
            val glow = 0.72f + sin(clock * 8f) * 0.12f
            drawCircle(Color(0xFFFFE59E).copy(alpha = glow), sz * 0.16f, Offset(cx - sz * 0.56f, cy - sz * 0.58f))
            drawCircle(Color(0xFFFFE59E).copy(alpha = glow), sz * 0.16f, Offset(cx + sz * 0.56f, cy - sz * 0.58f))
        } else {
            drawCircle(Color(0xFFE03E2E), sz * 0.12f, Offset(cx - sz * 0.56f, cy - sz * 0.58f))
            drawCircle(Color(0xFFE03E2E), sz * 0.12f, Offset(cx + sz * 0.56f, cy - sz * 0.58f))
        }
    }
}

private fun DrawScope.drawChaseAtmosphere(state: DriveState, w: Float, h: Float) {
    val weather = state.config.weather
    if (weather.rainIntensity > 0.05f) {
        val count = (42 + weather.rainIntensity * 90).toInt()
        val tilt = 12f + state.speedKmh * 0.25f
        val len = 18f + weather.rainIntensity * 24f
        for (i in 0 until count) {
            val x = ((((i * 0.1371f) - state.rainClock * 0.22f) % 1f) + 1f) % 1f * (w + 60f) - 30f
            val y = (((i * 0.3193f) + state.rainClock * 1.55f) % 1f) * h
            drawLine(Color(0xFFD8E6EE).copy(alpha = 0.18f + weather.rainIntensity * 0.20f), Offset(x, y), Offset(x - tilt, y + len), 1.4f)
        }
        if (!state.wipersOn) {
            drawRect(Color(0xFF96ACB8).copy(alpha = weather.rainIntensity * 0.16f))
            for (d in 0..14) {
                val dx = (d * 137f + state.rainClock * 8f) % w
                val dy = (d * 83f + state.rainClock * 20f) % h
                drawCircle(Color(0x3FEAF6FF), 3f + (d % 4) * 2.2f, Offset(dx, dy))
            }
        }
    }
    // Deep Mountain Tunnel Darkness Overlay (dramatically rewards toggling FOG+ High-Beam Fog Lights!)
    if (state.tunnelDarkness > 0.04f) {
        val beamRelief = when (state.headlightMode) {
            HeadlightMode.HIGH_FOG -> 0.56f
            HeadlightMode.LOW -> 0.30f
            HeadlightMode.OFF -> 0.0f
        }
        val darkAlpha = (state.tunnelDarkness * (0.78f - beamRelief)).coerceIn(0f, 0.78f)
        drawRect(Color(0xFF060709).copy(alpha = darkAlpha))
    }

    if (state.driverFocus < 0.48f) {
        val fAlpha = ((0.48f - state.driverFocus) / 0.23f).coerceIn(0f, 1f)
        val blink = (sin(state.elapsedTime * 2.1f) * 0.5f + 0.5f) * 0.32f + 0.14f
        drawRect(Color(0xFF0A0C0F).copy(alpha = fAlpha * blink))
    }

    // Cracked Windshield Glass Spiderweb Overlay after real collisions (hullHealth < 0.72f)!
    if (state.hullHealth < 0.72f) {
        val severity = ((0.72f - state.hullHealth) / 0.72f).coerceIn(0f, 1f)
        val crackAlpha = (0.28f + severity * 0.52f).coerceIn(0f, 0.80f)
        val ox = w * 0.18f
        val oy = h * 0.26f
        val rays = listOf(
            Offset(0.06f, 0.12f), Offset(0.28f, 0.14f), Offset(0.32f, 0.38f),
            Offset(0.11f, 0.44f), Offset(0.04f, 0.29f), Offset(0.26f, 0.06f)
        )
        rays.forEachIndexed { idx, pt ->
            if (idx <= (severity * 6).toInt() + 1) {
                drawLine(Color(0xFFEAF3F7).copy(alpha = crackAlpha), Offset(ox, oy), Offset(w * pt.x, h * pt.y), 1.6f)
            }
        }
        drawCircle(Color(0xFFEAF3F7).copy(alpha = crackAlpha * 0.7f), 14f + severity * 18f, Offset(ox, oy), style = Stroke(1.2f))
    }

    if (state.lastImpactFlash > 0.05f) {
        drawRect(Color(0xFFD94436).copy(alpha = state.lastImpactFlash * 0.38f), style = Stroke(24f))
    }
}

private fun DrawScope.drawQuad(
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
    x4: Float, y4: Float,
    color: Color
) {
    val path = chaseScratchPath
    path.reset()
    path.moveTo(x1, y1); path.lineTo(x2, y2); path.lineTo(x3, y3); path.lineTo(x4, y4); path.close()
    drawPath(path, color)
}

private fun mixCol(a: Color, b: Color, tRaw: Float): Color {
    val t = tRaw.coerceIn(0f, 1f)
    return Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)
}
