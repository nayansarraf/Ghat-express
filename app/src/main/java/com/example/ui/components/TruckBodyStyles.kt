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
import com.example.game.PaintLivery
import com.example.game.TruckBodyStyle
import com.example.game.TruckSpec
import kotlin.math.cos
import kotlin.math.sin

internal fun lightenTruckColor(c: Color, amt: Float): Color = Color(
    (c.red + (1f - c.red) * amt).coerceIn(0f, 1f),
    (c.green + (1f - c.green) * amt).coerceIn(0f, 1f),
    (c.blue + (1f - c.blue) * amt).coerceIn(0f, 1f),
    c.alpha
)

internal fun darkenTruckColor(c: Color, amt: Float): Color = Color(
    (c.red * (1f - amt)).coerceIn(0f, 1f),
    (c.green * (1f - amt)).coerceIn(0f, 1f),
    (c.blue * (1f - amt)).coerceIn(0f, 1f),
    c.alpha
)

/**
 * Returns the visual cab roof height (in meters above bed floor) tailored to each Indian truck class.
 */
internal fun cabHeightMetersFor(truck: TruckSpec): Float = when (truck.bodyStyle) {
    TruckBodyStyle.MINI_TEMPO -> 1.48f
    TruckBodyStyle.DAIRY_TANKER -> 1.72f
    TruckBodyStyle.DESERT_OVERLAND -> 1.88f
    TruckBodyStyle.SLEEPER_EXPRESS -> 2.18f
    TruckBodyStyle.QUARRY_TIPPER -> 1.98f
    TruckBodyStyle.CLASSIC_TORPEDO -> 2.08f
    TruckBodyStyle.PUNJABI_CROWN -> 2.16f
    TruckBodyStyle.MONSOON_FERRY -> 2.06f
    TruckBodyStyle.TIMBER_FLATBED -> 2.02f
    TruckBodyStyle.TRIPLE_AXLE_ROYAL -> 2.20f
    TruckBodyStyle.ALPINE_EXPEDITION -> 2.14f
    TruckBodyStyle.MODERN_HIGHWAY_EURO -> 2.48f
    TruckBodyStyle.ARMORED_COLOSSUS -> 2.04f
    TruckBodyStyle.ARTICULATED_FLAGSHIP -> 2.38f
}

/**
 * Builds the unmistakable outer side silhouette for each of the 14 Indian commercial vehicle cabs.
 */
internal fun buildTruckCabPath(
    style: TruckBodyStyle,
    cabLeft: Float,
    bedFloorY: Float,
    cabW: Float,
    cabH: Float,
    px: (Float) -> Float
): Path = Path().apply {
    val base = bedFloorY + px(0.06f)
    when (style) {
        TruckBodyStyle.MINI_TEMPO -> {
            // Snub-nose compact forward-control mini tempo cab
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH + px(0.14f))
            quadraticTo(cabLeft, bedFloorY - cabH, cabLeft + px(0.16f), bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.68f, bedFloorY - cabH)
            quadraticTo(cabLeft + cabW * 0.84f, bedFloorY - cabH * 0.94f, cabLeft + cabW * 0.94f, bedFloorY - cabH * 0.44f)
            lineTo(cabLeft + cabW * 1.03f, bedFloorY - cabH * 0.34f)
            lineTo(cabLeft + cabW * 1.03f, base)
            close()
        }
        TruckBodyStyle.DAIRY_TANKER -> {
            // Sleek rounded forward-cab van front
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH + px(0.12f))
            quadraticTo(cabLeft + px(0.06f), bedFloorY - cabH, cabLeft + px(0.24f), bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.62f, bedFloorY - cabH)
            quadraticTo(cabLeft + cabW * 0.86f, bedFloorY - cabH * 0.92f, cabLeft + cabW * 0.95f, bedFloorY - cabH * 0.46f)
            quadraticTo(cabLeft + cabW * 1.05f, bedFloorY - cabH * 0.36f, cabLeft + cabW * 1.03f, base)
            close()
        }
        TruckBodyStyle.SLEEPER_EXPRESS, TruckBodyStyle.MODERN_HIGHWAY_EURO -> {
            // Towering vertical flat-face cab-over highway sleeper cab
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH + px(0.10f))
            quadraticTo(cabLeft + px(0.08f), bedFloorY - cabH, cabLeft + px(0.24f), bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.86f, bedFloorY - cabH)
            quadraticTo(cabLeft + cabW * 0.96f, bedFloorY - cabH, cabLeft + cabW * 0.98f, bedFloorY - cabH * 0.82f)
            lineTo(cabLeft + cabW * 1.02f, bedFloorY - cabH * 0.45f)
            lineTo(cabLeft + cabW * 1.02f, base)
            close()
        }
        TruckBodyStyle.DESERT_OVERLAND -> {
            // Squared high-clearance desert 4x4 cab with flat bonnet
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.56f, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.68f, bedFloorY - cabH * 0.54f)
            lineTo(cabLeft + cabW * 1.04f, bedFloorY - cabH * 0.50f)
            lineTo(cabLeft + cabW * 1.04f, base)
            close()
        }
        TruckBodyStyle.QUARRY_TIPPER -> {
            // Rugged heavy-duty tilted-front mining cab
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.72f, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.88f, bedFloorY - cabH * 0.55f)
            lineTo(cabLeft + cabW * 1.04f, bedFloorY - cabH * 0.46f)
            lineTo(cabLeft + cabW * 1.02f, base)
            close()
        }
        TruckBodyStyle.ARMORED_COLOSSUS -> {
            // Angular chamfered heavy-duty wedge cab
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH + px(0.16f))
            lineTo(cabLeft + cabW * 0.16f, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.60f, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.82f, bedFloorY - cabH * 0.58f)
            lineTo(cabLeft + cabW * 1.08f, bedFloorY - cabH * 0.40f)
            lineTo(cabLeft + cabW * 1.00f, base)
            close()
        }
        TruckBodyStyle.ALPINE_EXPEDITION -> {
            // Flat-front insulated mountain expedition cab
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.82f, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.96f, bedFloorY - cabH * 0.58f)
            lineTo(cabLeft + cabW * 1.03f, bedFloorY - cabH * 0.42f)
            lineTo(cabLeft + cabW * 1.03f, base)
            close()
        }
        TruckBodyStyle.ARTICULATED_FLAGSHIP -> {
            // Swept long-nose aerodynamic semi-tractor cab
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH + px(0.12f))
            lineTo(cabLeft + cabW * 0.14f, bedFloorY - cabH)
            lineTo(cabLeft + cabW * 0.54f, bedFloorY - cabH)
            quadraticTo(cabLeft + cabW * 0.68f, bedFloorY - cabH * 0.86f, cabLeft + cabW * 0.72f, bedFloorY - cabH * 0.54f)
            quadraticTo(cabLeft + cabW * 0.98f, bedFloorY - cabH * 0.49f, cabLeft + cabW * 1.06f, bedFloorY - cabH * 0.34f)
            lineTo(cabLeft + cabW * 1.04f, base)
            close()
        }
        else -> {
            // Classic Indian bonneted lorry cabs (Ghat King / Punjabi Sher / Maharaja)
            val hoodKnee = when (style) {
                TruckBodyStyle.TRIPLE_AXLE_ROYAL -> 0.56f
                TruckBodyStyle.PUNJABI_CROWN -> 0.58f
                TruckBodyStyle.TIMBER_FLATBED -> 0.64f
                else -> 0.60f
            }
            moveTo(cabLeft, base)
            lineTo(cabLeft, bedFloorY - cabH + px(0.08f))
            lineTo(cabLeft + px(0.10f), bedFloorY - cabH)
            lineTo(cabLeft + cabW * hoodKnee, bedFloorY - cabH)
            lineTo(cabLeft + cabW * (hoodKnee + 0.18f), bedFloorY - cabH * 0.56f)
            lineTo(cabLeft + cabW * 0.96f, bedFloorY - cabH * 0.49f)
            lineTo(cabLeft + cabW * 1.02f, bedFloorY - cabH * 0.40f)
            lineTo(cabLeft + cabW * 1.02f, base)
            close()
        }
    }
}

/**
 * Returns whether the truck uses an open wooden cargo crib (showing bouncing crates + folk art panel)
 * versus a specialized enclosed/tanker/tipper/timber superstructure.
 */
internal fun usesStandardWoodenBed(style: TruckBodyStyle): Boolean = when (style) {
    TruckBodyStyle.CLASSIC_TORPEDO,
    TruckBodyStyle.PUNJABI_CROWN,
    TruckBodyStyle.TRIPLE_AXLE_ROYAL -> true
    else -> false
}

/**
 * Draws the specialized cargo body superstructure unique to non-standard Indian trucks.
 */
internal fun DrawScope.drawSpecializedCargoBody(
    truck: TruckSpec,
    paint: PaintLivery,
    bedLeft: Float,
    bedW: Float,
    bedH: Float,
    bedFloorY: Float,
    frameBottomY: Float,
    px: (Float) -> Float,
    isThumbnail: Boolean
) {
    val bodyCol = paint.bodyColor
    val trimCol = paint.trimColor
    val secCol = paint.secondaryTrim

    when (truck.bodyStyle) {
        TruckBodyStyle.MINI_TEMPO -> {
            // Compact low dropside steel pickup bed with mesh headboard & folded latches
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(lightenTruckColor(bodyCol, 0.14f), bodyCol, darkenTruckColor(bodyCol, 0.24f)),
                    bedFloorY - bedH * 0.62f,
                    bedFloorY
                ),
                topLeft = Offset(bedLeft, bedFloorY - bedH * 0.62f),
                size = Size(bedW, bedH * 0.62f),
                cornerRadius = CornerRadius(px(0.05f))
            )
            // Front mesh headache rack
            val rackX = bedLeft + bedW - px(0.06f)
            drawLine(Color(0xFF282C30), Offset(rackX, bedFloorY), Offset(rackX, bedFloorY - bedH * 1.55f), px(0.07f))
            for (b in 1..4) {
                val ry = bedFloorY - bedH * (0.6f + b * 0.22f)
                drawLine(Color(0xFF3E444B), Offset(rackX - px(0.18f), ry), Offset(rackX, ry), px(0.04f))
            }
            // Side dropside latch bars & reflective yellow chevron strip
            drawRect(trimCol, Offset(bedLeft + px(0.06f), bedFloorY - px(0.16f)), Size(bedW - px(0.12f), px(0.09f)))
            for (i in 1..2) {
                val lx = bedLeft + bedW * (i / 3f)
                drawRect(Color(0xFF22252A), Offset(lx - px(0.03f), bedFloorY - bedH * 0.62f), Size(px(0.06f), bedH * 0.62f))
            }
            drawRoundRect(Color(0xFF15181C), Offset(bedLeft, bedFloorY - bedH * 0.62f), Size(bedW, bedH * 0.62f), CornerRadius(px(0.05f)), style = Stroke(px(0.04f)))
        }

        TruckBodyStyle.DAIRY_TANKER -> {
            // Classic Indian cylindrical stainless-steel insulated milk tanker!
            val tankH = bedH * 1.12f
            val tankTop = bedFloorY - tankH - px(0.12f)
            val tankW = bedW - px(0.08f)
            val tankX = bedLeft + px(0.04f)
            // Tank saddle cradles
            for (s in listOf(0.20f, 0.50f, 0.80f)) {
                drawRect(Color(0xFF1F3854), Offset(tankX + tankW * s - px(0.10f), bedFloorY - px(0.28f)), Size(px(0.20f), px(0.32f)))
            }
            // Brushed stainless horizontal cylinder with metallic sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFF5F8FA), Color(0xFFD0D9E2), Color(0xFFFAFBFD), Color(0xFF8C9AA8), Color(0xFF566370)),
                    tankTop,
                    tankTop + tankH
                ),
                topLeft = Offset(tankX, tankTop),
                size = Size(tankW, tankH),
                cornerRadius = CornerRadius(tankH * 0.44f)
            )
            // Signature dairy blue & red band wrapped around middle
            drawRect(Color(0xFF1F639C), Offset(tankX + tankH * 0.22f, tankTop + tankH * 0.34f), Size(tankW - tankH * 0.44f, tankH * 0.22f))
            drawRect(Color(0xFFD93B2F), Offset(tankX + tankH * 0.22f, tankTop + tankH * 0.56f), Size(tankW - tankH * 0.44f, tankH * 0.08f))
            // Chrome reinforcement rings
            for (r in listOf(0.26f, 0.50f, 0.74f)) {
                val rx = tankX + tankW * r
                drawLine(Color(0xFF6B7785), Offset(rx, tankTop + px(0.03f)), Offset(rx, tankTop + tankH - px(0.03f)), px(0.06f))
            }
            // Twin top inspection manway domes + rear valve pipe
            for (mx in listOf(0.34f, 0.66f)) {
                drawRoundRect(Color(0xFFD8E0E8), Offset(tankX + tankW * mx - px(0.16f), tankTop - px(0.14f)), Size(px(0.32f), px(0.18f)), CornerRadius(px(0.06f)))
                drawLine(Color(0xFF282E35), Offset(tankX + tankW * mx - px(0.18f), tankTop - px(0.14f)), Offset(tankX + tankW * mx + px(0.18f), tankTop - px(0.14f)), px(0.04f))
            }
            drawRoundRect(Color(0xFF2D343B), Offset(tankX, tankTop), Size(tankW, tankH), CornerRadius(tankH * 0.44f), style = Stroke(px(0.045f)))
            if (!isThumbnail) {
                // Side catwalk access ladder
                val lx = tankX + px(0.34f)
                drawLine(Color(0xFF454E57), Offset(lx, tankTop + px(0.12f)), Offset(lx, bedFloorY), px(0.035f))
                drawLine(Color(0xFF454E57), Offset(lx + px(0.22f), tankTop + px(0.12f)), Offset(lx + px(0.22f), bedFloorY), px(0.035f))
                for (step in 1..4) {
                    val sy = tankTop + (bedFloorY - tankTop) * (step / 5f)
                    drawLine(Color(0xFF454E57), Offset(lx, sy), Offset(lx + px(0.22f), sy), px(0.025f))
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "MILK TANKER",
                    tankX + tankW * 0.5f,
                    tankTop + tankH * 0.51f,
                    CanvasPaintCache.signTextPaint.apply {
                        color = 0xFFFFFFFF.toInt()
                        textSize = px(0.22f).coerceIn(8f, 15f)
                    }
                )
            }
        }

        TruckBodyStyle.DESERT_OVERLAND -> {
            // Military-desert canvas hoop canopy over high-clearance steel dropside bed
            val lowerH = bedH * 0.52f
            drawRect(
                brush = Brush.verticalGradient(listOf(lightenTruckColor(bodyCol, 0.08f), darkenTruckColor(bodyCol, 0.25f)), bedFloorY - lowerH, bedFloorY),
                topLeft = Offset(bedLeft, bedFloorY - lowerH),
                size = Size(bedW, lowerH)
            )
            // Slatted olive-sand canvas canopy arch
            val canopy = Path().apply {
                moveTo(bedLeft + px(0.04f), bedFloorY - lowerH)
                lineTo(bedLeft + px(0.06f), bedFloorY - bedH * 1.18f)
                quadraticTo(bedLeft + bedW * 0.5f, bedFloorY - bedH * 1.38f, bedLeft + bedW - px(0.06f), bedFloorY - bedH * 1.18f)
                lineTo(bedLeft + bedW - px(0.04f), bedFloorY - lowerH)
                close()
            }
            drawPath(
                canopy,
                Brush.verticalGradient(
                    listOf(Color(0xFFCBB88B), Color(0xFF9E8A5E), Color(0xFF7B6B44)),
                    bedFloorY - bedH * 1.38f,
                    bedFloorY - lowerH
                )
            )
            // Hoop ribs & tie-down canvas straps
            for (h in 1..4) {
                val hx = bedLeft + bedW * (h / 5f)
                drawLine(Color(0x44000000), Offset(hx, bedFloorY - bedH * 1.24f), Offset(hx, bedFloorY - lowerH), px(0.05f))
                drawLine(Color(0xFF3E3422), Offset(hx, bedFloorY - lowerH), Offset(hx, bedFloorY - px(0.05f)), px(0.04f))
            }
            drawPath(canopy, Color(0xFF383020), style = Stroke(px(0.045f)))
            drawRect(trimCol, Offset(bedLeft + px(0.04f), bedFloorY - px(0.18f)), Size(bedW - px(0.08f), px(0.08f)))
            // Side spare wheel/jerry-can mount
            if (!isThumbnail) {
                drawRoundRect(Color(0xFFD9642E), Offset(bedLeft + px(0.18f), bedFloorY - lowerH + px(0.12f)), Size(px(0.26f), px(0.32f)), CornerRadius(px(0.03f)))
                drawRoundRect(Color(0xFF3D4D2E), Offset(bedLeft + px(0.48f), bedFloorY - lowerH + px(0.12f)), Size(px(0.26f), px(0.32f)), CornerRadius(px(0.03f)))
            }
        }

        TruckBodyStyle.SLEEPER_EXPRESS -> {
            // Tall corrugated South Indian highway express container box
            val boxH = bedH * 1.18f
            val boxTop = bedFloorY - boxH
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(lightenTruckColor(bodyCol, 0.14f), bodyCol, darkenTruckColor(bodyCol, 0.24f)),
                    boxTop,
                    bedFloorY
                ),
                topLeft = Offset(bedLeft, boxTop),
                size = Size(bedW, boxH),
                cornerRadius = CornerRadius(px(0.06f))
            )
            // Vertical corrugated container ribs
            var rx = bedLeft + px(0.22f)
            while (rx < bedLeft + bedW - px(0.16f)) {
                drawLine(Color(0x28000000), Offset(rx, boxTop + px(0.12f)), Offset(rx, bedFloorY - px(0.22f)), px(0.045f))
                drawLine(Color(0x18FFFFFF), Offset(rx + px(0.04f), boxTop + px(0.12f)), Offset(rx + px(0.04f), bedFloorY - px(0.22f)), px(0.025f))
                rx += px(0.28f)
            }
            // Angled express speed ribbon across side
            val ribbon = Path().apply {
                moveTo(bedLeft + px(0.06f), bedFloorY - boxH * 0.40f)
                lineTo(bedLeft + bedW - px(0.06f), bedFloorY - boxH * 0.56f)
                lineTo(bedLeft + bedW - px(0.06f), bedFloorY - boxH * 0.34f)
                lineTo(bedLeft + px(0.06f), bedFloorY - boxH * 0.18f)
                close()
            }
            drawPath(ribbon, trimCol)
            drawLine(secCol, Offset(bedLeft + px(0.06f), bedFloorY - boxH * 0.15f), Offset(bedLeft + bedW - px(0.06f), bedFloorY - boxH * 0.31f), px(0.08f))
            // Rear vertical lock bars
            drawLine(Color(0xFFD5DBE0), Offset(bedLeft + px(0.10f), boxTop + px(0.12f)), Offset(bedLeft + px(0.10f), bedFloorY - px(0.06f)), px(0.04f))
            drawRoundRect(Color(0xFF14181D), Offset(bedLeft, boxTop), Size(bedW, boxH), CornerRadius(px(0.06f)), style = Stroke(px(0.05f)))
        }

        TruckBodyStyle.QUARRY_TIPPER -> {
            // Heavy trapezoidal V-ribbed mining dumper hopper + rock guard overhang + hydraulic lift ram!
            val hopper = Path().apply {
                moveTo(bedLeft - px(0.10f), bedFloorY - bedH * 0.12f)
                lineTo(bedLeft + px(0.32f), bedFloorY - bedH * 1.12f) // sloped tailgate
                lineTo(bedLeft + bedW - px(0.06f), bedFloorY - bedH * 1.12f)
                // Cab-protecting angled steel overhang visor!
                lineTo(bedLeft + bedW + px(0.76f), bedFloorY - bedH * 1.48f)
                lineTo(bedLeft + bedW + px(0.84f), bedFloorY - bedH * 1.38f)
                lineTo(bedLeft + bedW + px(0.06f), bedFloorY - bedH * 0.96f)
                lineTo(bedLeft + bedW + px(0.06f), bedFloorY - px(0.02f))
                close()
            }
            drawPath(
                hopper,
                Brush.verticalGradient(
                    listOf(lightenTruckColor(bodyCol, 0.16f), bodyCol, darkenTruckColor(bodyCol, 0.28f)),
                    bedFloorY - bedH * 1.45f,
                    bedFloorY
                )
            )
            // Aggressive angled quarry reinforcing ribs across hopper wall
            for (r in 0..3) {
                val xTop = bedLeft + px(0.55f) + bedW * (r * 0.22f)
                val xBot = xTop - px(0.24f)
                drawLine(Color(0xFF282C30), Offset(xTop, bedFloorY - bedH * 1.08f), Offset(xBot, bedFloorY - px(0.06f)), px(0.12f))
                drawLine(Color(0x44FFFFFF), Offset(xTop + px(0.04f), bedFloorY - bedH * 1.08f), Offset(xBot + px(0.04f), bedFloorY - px(0.06f)), px(0.03f))
            }
            // Visible telescopic chrome hydraulic tipper cylinder behind cab!
            val cylX = bedLeft + bedW + px(0.08f)
            drawLine(Color(0xFF1F2327), Offset(cylX, frameBottomY), Offset(cylX - px(0.10f), bedFloorY - bedH * 0.56f), px(0.16f))
            drawLine(Color(0xFFD5DCE2), Offset(cylX - px(0.10f), bedFloorY - bedH * 0.56f), Offset(cylX - px(0.18f), bedFloorY - bedH * 0.98f), px(0.09f))
            // Hazard chevron rear stripe
            drawRect(Color(0xFFF5B841), Offset(bedLeft + px(0.08f), bedFloorY - px(0.22f)), Size(bedW - px(0.12f), px(0.10f)))
            drawPath(hopper, Color(0xFF181A1D), style = Stroke(px(0.055f)))
        }

        TruckBodyStyle.MONSOON_FERRY -> {
            // Elevated ferry cargo deck with waterproof sloped tarp dome & flood-depth hazard ruler
            val lowerH = bedH * 0.62f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(lightenTruckColor(bodyCol, 0.12f), darkenTruckColor(bodyCol, 0.25f)), bedFloorY - lowerH, bedFloorY),
                topLeft = Offset(bedLeft, bedFloorY - lowerH),
                size = Size(bedW, lowerH),
                cornerRadius = CornerRadius(px(0.05f))
            )
            val tarp = Path().apply {
                moveTo(bedLeft - px(0.04f), bedFloorY - lowerH + px(0.06f))
                lineTo(bedLeft + px(0.26f), bedFloorY - bedH * 1.24f)
                lineTo(bedLeft + bedW * 0.50f, bedFloorY - bedH * 1.38f)
                lineTo(bedLeft + bedW - px(0.22f), bedFloorY - bedH * 1.24f)
                lineTo(bedLeft + bedW + px(0.04f), bedFloorY - lowerH + px(0.06f))
                close()
            }
            drawPath(tarp, Brush.verticalGradient(listOf(Color(0xFF287FA3), Color(0xFF174F68)), bedFloorY - bedH * 1.38f, bedFloorY - lowerH))
            // Crisscross nylon tarp lash ropes down to side hooks
            val ties = 6
            for (i in 0..ties) {
                val tx = bedLeft + bedW * (i.toFloat() / ties)
                drawLine(Color(0xFFF5B841), Offset(tx, bedFloorY - bedH * 1.20f), Offset(tx, bedFloorY - px(0.06f)), px(0.035f))
            }
            drawPath(tarp, Color(0xFF0E2936), style = Stroke(px(0.045f)))
            // Yellow/black flood-depth gauge ruler bar along bottom skirt
            for (i in 0..7) {
                val gx = bedLeft + px(0.10f) + i * (bedW - px(0.20f)) / 8f
                drawRect(if (i % 2 == 0) Color(0xFFF5B841) else Color(0xFF15181C), Offset(gx, bedFloorY - px(0.18f)), Size((bedW - px(0.20f)) / 8f, px(0.12f)))
            }
        }

        TruckBodyStyle.TIMBER_FLATBED -> {
            // Iconic Kerala flat steel log carrier with U-cradle bunks & massive stacked teakwood logs!
            drawRect(Color(0xFF2B2E33), Offset(bedLeft, bedFloorY - px(0.22f)), Size(bedW, px(0.26f)))
            drawRect(trimCol, Offset(bedLeft + px(0.06f), bedFloorY - px(0.14f)), Size(bedW - px(0.12f), px(0.07f)))
            // Stacked rounded teakwood logs with bark texture & pale wood-grain rings
            val logLevels = listOf(0.28f to 0.36f, 0.56f to 0.34f, 0.82f to 0.30f)
            logLevels.forEachIndexed { lvl, (offsetH, diam) ->
                val inset = lvl * px(0.22f)
                val logTop = bedFloorY - px(0.20f) - bedH * offsetH - px(diam * 0.5f)
                val logW = bedW - inset * 1.4f - px(0.10f)
                val lx = bedLeft + inset * 0.6f
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF8C5A34), Color(0xFF5D3A1F), Color(0xFF3E2614)), logTop, logTop + px(diam)),
                    topLeft = Offset(lx, logTop),
                    size = Size(logW, px(diam)),
                    cornerRadius = CornerRadius(px(diam * 0.42f))
                )
                // Pale cut timber end grain on rear end
                drawOval(Color(0xFFD5B07A), Offset(lx - px(0.06f), logTop + px(0.02f)), Size(px(diam * 0.48f), px(diam - 0.04f)))
                drawOval(Color(0xFF7D542E), Offset(lx + px(0.01f), logTop + px(diam * 0.25f)), Size(px(diam * 0.22f), px(diam * 0.50f)), style = Stroke(px(0.02f)))
            }
            // Tall curved steel log-bunk stanchions + steel binder chains
            for (b in listOf(0.18f, 0.50f, 0.82f)) {
                val bx = bedLeft + bedW * b
                drawRect(Color(0xFF1F2327), Offset(bx - px(0.06f), bedFloorY - bedH * 1.24f), Size(px(0.12f), bedH * 1.24f))
                drawRect(Color(0xFFE58C2E), Offset(bx - px(0.04f), bedFloorY - bedH * 1.20f), Size(px(0.08f), px(0.22f)))
                drawLine(Color(0xFFBDC6CF), Offset(bx, bedFloorY - bedH * 1.08f), Offset(bx, bedFloorY - px(0.16f)), px(0.032f))
            }
        }

        TruckBodyStyle.ALPINE_EXPEDITION -> {
            // Insulated white & international-orange Manali-Leh expedition cabin box
            val boxH = bedH * 1.20f
            val boxTop = bedFloorY - boxH
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF6F8FA), Color(0xFFDCE3E8), Color(0xFFBAC4CC)), boxTop, bedFloorY),
                topLeft = Offset(bedLeft, boxTop),
                size = Size(bedW, boxH),
                cornerRadius = CornerRadius(px(0.16f))
            )
            // Bold orange rescue band across insulated module
            drawRect(bodyCol, Offset(bedLeft + px(0.04f), boxTop + boxH * 0.34f), Size(bedW - px(0.08f), boxH * 0.28f))
            // Insulated porthole vents + equipment locker doors
            for (hx in listOf(0.22f, 0.52f, 0.80f)) {
                drawRoundRect(Color(0xFF283A4B), Offset(bedLeft + bedW * hx - px(0.24f), boxTop + px(0.24f)), Size(px(0.48f), px(0.22f)), CornerRadius(px(0.06f)))
                drawRoundRect(Color(0xFF8FA0AE), Offset(bedLeft + bedW * hx - px(0.28f), bedFloorY - boxH * 0.34f), Size(px(0.56f), boxH * 0.28f), CornerRadius(px(0.04f)), style = Stroke(px(0.03f)))
            }
            // Roof expedition crate rack & rear access ladder
            drawLine(Color(0xFF282C30), Offset(bedLeft + px(0.14f), boxTop - px(0.16f)), Offset(bedLeft + bedW - px(0.14f), boxTop - px(0.16f)), px(0.05f))
            drawRect(Color(0xFF455A64), Offset(bedLeft + px(0.40f), boxTop - px(0.32f)), Size(px(0.85f), px(0.24f)))
            drawRect(Color(0xFFD9642E), Offset(bedLeft + px(1.45f), boxTop - px(0.28f)), Size(px(0.65f), px(0.20f)))
            drawRoundRect(Color(0xFF1F272E), Offset(bedLeft, boxTop), Size(bedW, boxH), CornerRadius(px(0.16f)), style = Stroke(px(0.05f)))
        }

        TruckBodyStyle.MODERN_HIGHWAY_EURO -> {
            // Sleek riveted high-cube Euro dry-freight box with FULL lower aerodynamic chassis skirts!
            val boxH = bedH * 1.26f
            val boxTop = bedFloorY - boxH
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(lightenTruckColor(bodyCol, 0.16f), bodyCol, darkenTruckColor(bodyCol, 0.22f)), boxTop, bedFloorY),
                topLeft = Offset(bedLeft, boxTop),
                size = Size(bedW, boxH),
                cornerRadius = CornerRadius(px(0.08f))
            )
            // Brushed metallic upper trim + gold aero spear
            drawRect(trimCol, Offset(bedLeft + px(0.06f), boxTop + px(0.12f)), Size(bedW - px(0.12f), px(0.14f)))
            val spear = Path().apply {
                moveTo(bedLeft + px(0.12f), boxTop + boxH * 0.62f)
                lineTo(bedLeft + bedW - px(0.10f), boxTop + boxH * 0.44f)
                lineTo(bedLeft + bedW - px(0.10f), boxTop + boxH * 0.56f)
                lineTo(bedLeft + px(0.12f), boxTop + boxH * 0.72f)
                close()
            }
            drawPath(spear, secCol)
            // Riveted panel seams
            for (i in 1..5) {
                val pxX = bedLeft + bedW * (i / 6f)
                drawLine(Color(0x33FFFFFF), Offset(pxX, boxTop + px(0.22f)), Offset(pxX, bedFloorY - px(0.12f)), px(0.025f))
            }
            // Sleek horizontal lower aerodynamic side-skirt between axles
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(trimCol, darkenTruckColor(bodyCol, 0.30f)), frameBottomY - px(0.12f), frameBottomY + px(0.32f)),
                topLeft = Offset(bedLeft + bedW * 0.48f, frameBottomY - px(0.12f)),
                size = Size(bedW * 0.48f, px(0.42f)),
                cornerRadius = CornerRadius(px(0.06f))
            )
            drawRoundRect(Color(0xFF10141A), Offset(bedLeft, boxTop), Size(bedW, boxH), CornerRadius(px(0.08f)), style = Stroke(px(0.05f)))
        }

        TruckBodyStyle.ARMORED_COLOSSUS -> {
            // Heavy armored defense flatbed carrying bolted steel girder crate modules + rear loading ramp!
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF454E3E), Color(0xFF282E24)), bedFloorY - bedH * 0.36f, bedFloorY),
                topLeft = Offset(bedLeft, bedFloorY - bedH * 0.36f),
                size = Size(bedW, bedH * 0.36f),
                cornerRadius = CornerRadius(px(0.04f))
            )
            // Bolted angled armor cargo pods chained onto deck
            for (m in 0..2) {
                val mx = bedLeft + px(0.32f) + m * (bedW - px(0.82f)) / 3f
                val mw = (bedW - px(1.05f)) / 3f
                val mh = bedH * (if (m == 1) 0.92f else 0.72f)
                val pod = Path().apply {
                    moveTo(mx, bedFloorY - bedH * 0.32f)
                    lineTo(mx + px(0.12f), bedFloorY - bedH * 0.32f - mh)
                    lineTo(mx + mw - px(0.12f), bedFloorY - bedH * 0.32f - mh)
                    lineTo(mx + mw, bedFloorY - bedH * 0.32f)
                    close()
                }
                drawPath(pod, if (m == 1) Color(0xFF5A6650) else Color(0xFF3E4738))
                drawPath(pod, Color(0xFF1C2019), style = Stroke(px(0.045f)))
                // Hazard stencil stripe
                drawRect(trimCol, Offset(mx + px(0.18f), bedFloorY - bedH * 0.32f - mh * 0.55f), Size(mw - px(0.36f), px(0.09f)))
            }
            // Angled rear hydraulic ramp folded upright at tail
            val ramp = Path().apply {
                moveTo(bedLeft - px(0.06f), bedFloorY)
                lineTo(bedLeft - px(0.24f), bedFloorY - bedH * 0.92f)
                lineTo(bedLeft - px(0.08f), bedFloorY - bedH * 0.98f)
                lineTo(bedLeft + px(0.12f), bedFloorY)
                close()
            }
            drawPath(ramp, Color(0xFF30352C))
            drawPath(ramp, Color(0xFFD99A26), style = Stroke(px(0.038f)))
        }

        TruckBodyStyle.ARTICULATED_FLAGSHIP -> {
            // Unmistakable tractor-trailer separation with visible 5th-wheel gooseneck hitch!
            val trailerW = bedW - px(0.58f)
            val boxH = bedH * 1.28f
            val boxTop = bedFloorY - boxH - px(0.08f)
            // Visible 5th-wheel kingpin gooseneck steel coupler between trailer & cab
            val hitchX = bedLeft + trailerW
            drawRect(Color(0xFF181C20), Offset(hitchX - px(0.08f), bedFloorY - px(0.06f)), Size(px(0.76f), px(0.22f)))
            drawCircle(Color(0xFFD5A65A), px(0.10f), Offset(hitchX + px(0.26f), bedFloorY + px(0.06f)))
            // Tall high-cube articulated flagship semi-trailer
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(lightenTruckColor(bodyCol, 0.16f), bodyCol, darkenTruckColor(bodyCol, 0.28f)), boxTop, bedFloorY - px(0.08f)),
                topLeft = Offset(bedLeft, boxTop),
                size = Size(trailerW, boxH),
                cornerRadius = CornerRadius(px(0.08f))
            )
            // Full-length chrome beltline & gold winged flagship crest
            drawRect(trimCol, Offset(bedLeft + px(0.08f), boxTop + px(0.14f)), Size(trailerW - px(0.16f), px(0.13f)))
            drawRect(trimCol, Offset(bedLeft + px(0.08f), bedFloorY - px(0.32f)), Size(trailerW - px(0.16f), px(0.13f)))
            val midY = boxTop + boxH * 0.50f
            val wing = Path().apply {
                moveTo(bedLeft + trailerW * 0.16f, midY)
                lineTo(bedLeft + trailerW * 0.50f, midY - px(0.32f))
                lineTo(bedLeft + trailerW * 0.84f, midY)
                lineTo(bedLeft + trailerW * 0.50f, midY + px(0.18f))
                close()
            }
            drawPath(wing, trimCol.copy(alpha = 0.88f))
            // Lower trailer aero skirt
            drawRoundRect(Color(0xFF1F2730), Offset(bedLeft + trailerW * 0.52f, frameBottomY - px(0.08f)), Size(trailerW * 0.44f, px(0.38f)), CornerRadius(px(0.05f)))
            drawRoundRect(Color(0xFF14181D), Offset(bedLeft, boxTop), Size(trailerW, boxH), CornerRadius(px(0.08f)), style = Stroke(px(0.055f)))
            if (!isThumbnail) {
                drawContext.canvas.nativeCanvas.drawText(
                    "GARUDA 16W FLAGSHIP",
                    bedLeft + trailerW * 0.5f,
                    midY + px(0.08f),
                    CanvasPaintCache.signTextPaint.apply {
                        color = 0xFF1A140F.toInt()
                        textSize = px(0.22f).coerceIn(8f, 15f)
                    }
                )
            }
        }

        else -> Unit
    }
}

/**
 * Draws signature roof, front-nose, snorkel, snowplow, and exhaust hardware unique to each Indian truck style.
 */
internal fun DrawScope.drawSpecializedCabExtras(
    truck: TruckSpec,
    paint: PaintLivery,
    cabLeft: Float,
    bedFloorY: Float,
    cabW: Float,
    cabH: Float,
    garlandSwingRad: Float,
    px: (Float) -> Float
) {
    val sway = sin(garlandSwingRad * 3f) * px(0.10f)
    when (truck.bodyStyle) {
        TruckBodyStyle.PUNJABI_CROWN -> {
            // Iconic ornate scalloped Punjabi Maharaja wooden crown with brass mirror fringes & hanging bell!
            val crown = Path().apply {
                moveTo(cabLeft - px(0.04f), bedFloorY - cabH)
                lineTo(cabLeft + cabW * 0.08f, bedFloorY - cabH - px(0.62f))
                quadraticTo(cabLeft + cabW * 0.24f, bedFloorY - cabH - px(0.84f), cabLeft + cabW * 0.40f, bedFloorY - cabH - px(0.62f))
                quadraticTo(cabLeft + cabW * 0.54f, bedFloorY - cabH - px(0.82f), cabLeft + cabW * 0.68f, bedFloorY - cabH - px(0.46f))
                lineTo(cabLeft + cabW * 0.72f, bedFloorY - cabH)
                close()
            }
            drawPath(crown, Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFE65100), Color(0xFF9C1F14)), bedFloorY - cabH - px(0.84f), bedFloorY - cabH))
            drawPath(crown, Color(0xFF2B120C), style = Stroke(px(0.045f)))
            // Mirror dots along scalloped crown
            for (d in 0..4) {
                drawCircle(Color(0xFFFFF8E1), px(0.065f), Offset(cabLeft + cabW * (0.12f + d * 0.12f), bedFloorY - cabH - px(0.30f)))
            }
            // Temple pennant mast
            val fx = cabLeft + cabW * 0.36f
            drawLine(Color(0xFFFFD54F), Offset(fx, bedFloorY - cabH - px(0.62f)), Offset(fx, bedFloorY - cabH - px(1.22f)), px(0.04f))
            val flag = Path().apply {
                moveTo(fx, bedFloorY - cabH - px(1.22f))
                lineTo(fx - px(0.56f), bedFloorY - cabH - px(1.06f) + sway)
                lineTo(fx, bedFloorY - cabH - px(0.90f))
                close()
            }
            drawPath(flag, Color(0xFFFF6D00))
        }

        TruckBodyStyle.SLEEPER_EXPRESS -> {
            // Swept aerodynamic fiberglass roof wind-deflector pod
            val fairing = Path().apply {
                moveTo(cabLeft + px(0.04f), bedFloorY - cabH)
                lineTo(cabLeft + px(0.04f), bedFloorY - cabH - px(0.56f))
                quadraticTo(cabLeft + cabW * 0.45f, bedFloorY - cabH - px(0.46f), cabLeft + cabW * 0.86f, bedFloorY - cabH)
                close()
            }
            drawPath(fairing, Brush.verticalGradient(listOf(lightenTruckColor(paint.trimColor, 0.12f), paint.bodyColor), bedFloorY - cabH - px(0.56f), bedFloorY - cabH))
            drawPath(fairing, Color(0xFF14181D), style = Stroke(px(0.04f)))
        }

        TruckBodyStyle.MODERN_HIGHWAY_EURO -> {
            // Towering sculpted European highway mega-spoiler + waterfall chrome grille
            val fairing = Path().apply {
                moveTo(cabLeft, bedFloorY - cabH)
                lineTo(cabLeft, bedFloorY - cabH - px(0.58f))
                lineTo(cabLeft + cabW * 0.28f, bedFloorY - cabH - px(0.58f))
                quadraticTo(cabLeft + cabW * 0.72f, bedFloorY - cabH - px(0.38f), cabLeft + cabW * 0.90f, bedFloorY - cabH)
                close()
            }
            drawPath(fairing, Brush.verticalGradient(listOf(paint.trimColor, paint.bodyColor), bedFloorY - cabH - px(0.58f), bedFloorY - cabH))
            drawPath(fairing, Color(0xFF10141A), style = Stroke(px(0.04f)))
            // Tall chrome Euro radiator grille
            drawRoundRect(Color(0xFFE0E6EC), Offset(cabLeft + cabW * 0.92f, bedFloorY - cabH * 0.50f), Size(px(0.14f), cabH * 0.44f), CornerRadius(px(0.03f)))
        }

        TruckBodyStyle.DESERT_OVERLAND -> {
            // Black external desert snorkel + expedition roof rack with spare wheel
            val sx = cabLeft + cabW * 0.64f
            drawLine(Color(0xFF1C1E20), Offset(sx, bedFloorY - cabH * 0.46f), Offset(sx - px(0.08f), bedFloorY - cabH - px(0.34f)), px(0.09f), StrokeCap.Round)
            drawCircle(Color(0xFF282C30), px(0.075f), Offset(sx - px(0.08f), bedFloorY - cabH - px(0.36f)))
            // Roof luggage rack
            drawRect(Color(0xFF2E3328), Offset(cabLeft + cabW * 0.08f, bedFloorY - cabH - px(0.14f)), Size(cabW * 0.46f, px(0.14f)))
            drawRoundRect(Color(0xFF1A1C1E), Offset(cabLeft + cabW * 0.14f, bedFloorY - cabH - px(0.30f)), Size(px(0.56f), px(0.16f)), CornerRadius(px(0.05f)))
        }

        TruckBodyStyle.QUARRY_TIPPER -> {
            // Amber quarry strobe beacon on cab roof
            val bx = cabLeft + cabW * 0.46f
            val by = bedFloorY - cabH - px(0.16f)
            drawRect(Color(0xFF282C30), Offset(bx - px(0.12f), by + px(0.08f)), Size(px(0.24f), px(0.09f)))
            drawRoundRect(Color(0xFFFFB300), Offset(bx - px(0.09f), by - px(0.06f)), Size(px(0.18f), px(0.16f)), CornerRadius(px(0.06f)))
        }

        TruckBodyStyle.MONSOON_FERRY -> {
            // Tall flood snorkel pipe + 4-pod roof fog-bar
            val sx = cabLeft + cabW * 0.06f
            drawLine(Color(0xFF1A2228), Offset(sx, bedFloorY - cabH * 0.4f), Offset(sx, bedFloorY - cabH - px(0.52f)), px(0.09f), StrokeCap.Round)
            drawLine(Color(0xFFF5B841), Offset(cabLeft + cabW * 0.22f, bedFloorY - cabH - px(0.16f)), Offset(cabLeft + cabW * 0.62f, bedFloorY - cabH - px(0.16f)), px(0.05f))
            for (l in 0..3) {
                drawCircle(Color(0xFFFFE082), px(0.065f), Offset(cabLeft + cabW * (0.24f + l * 0.12f), bedFloorY - cabH - px(0.24f)))
            }
        }

        TruckBodyStyle.ALPINE_EXPEDITION -> {
            // Bold angled steel V-shaped snowplow blade mounted ahead of front bumper!
            val px0 = cabLeft + cabW * 1.06f
            val blade = Path().apply {
                moveTo(px0, bedFloorY - px(0.38f))
                lineTo(px0 + px(0.66f), bedFloorY - px(0.56f))
                quadraticTo(px0 + px(0.92f), bedFloorY + px(0.10f), px0 + px(0.58f), bedFloorY + px(0.46f))
                lineTo(px0 - px(0.04f), bedFloorY + px(0.32f))
                close()
            }
            drawPath(blade, Brush.verticalGradient(listOf(Color(0xFFE65100), Color(0xFFBF360C), Color(0xFF3E2723)), bedFloorY - px(0.56f), bedFloorY + px(0.46f)))
            drawPath(blade, Color(0xFFF5B841), style = Stroke(px(0.04f)))
            // Heavy plow steel push-arms
            drawLine(Color(0xFF282C30), Offset(px0 - px(0.18f), bedFloorY + px(0.06f)), Offset(px0 + px(0.48f), bedFloorY + px(0.14f)), px(0.08f))
            // Twin high-altitude LED lightbar on roof
            drawRoundRect(Color(0xFF1F2429), Offset(cabLeft + cabW * 0.36f, bedFloorY - cabH - px(0.20f)), Size(px(0.72f), px(0.14f)), CornerRadius(px(0.04f)))
            drawRect(Color(0xFFE0F7FA), Offset(cabLeft + cabW * 0.40f, bedFloorY - cabH - px(0.16f)), Size(px(0.64f), px(0.06f)))
        }

        TruckBodyStyle.ARMORED_COLOSSUS -> {
            // External welded steel roll-cage exoskeleton + amber warning beacons
            val cage = Path().apply {
                moveTo(cabLeft + px(0.02f), bedFloorY)
                lineTo(cabLeft + px(0.02f), bedFloorY - cabH - px(0.18f))
                lineTo(cabLeft + cabW * 0.64f, bedFloorY - cabH - px(0.18f))
                lineTo(cabLeft + cabW * 0.88f, bedFloorY - cabH * 0.56f)
            }
            drawPath(cage, Color(0xFF1E221B), style = Stroke(px(0.09f), cap = StrokeCap.Round))
            drawCircle(Color(0xFFFFB300), px(0.075f), Offset(cabLeft + cabW * 0.24f, bedFloorY - cabH - px(0.26f)))
            drawCircle(Color(0xFFFFB300), px(0.075f), Offset(cabLeft + cabW * 0.52f, bedFloorY - cabH - px(0.26f)))
        }

        TruckBodyStyle.ARTICULATED_FLAGSHIP -> {
            // Sculpted flagship spoiler wing + dual amber strobes + chrome rear deck railing
            val wing = Path().apply {
                moveTo(cabLeft - px(0.06f), bedFloorY - cabH)
                lineTo(cabLeft + cabW * 0.14f, bedFloorY - cabH - px(0.56f))
                lineTo(cabLeft + cabW * 0.46f, bedFloorY - cabH - px(0.46f))
                lineTo(cabLeft + cabW * 0.58f, bedFloorY - cabH)
                close()
            }
            drawPath(wing, Brush.verticalGradient(listOf(paint.trimColor, paint.bodyColor), bedFloorY - cabH - px(0.56f), bedFloorY - cabH))
            drawPath(wing, Color(0xFF14181D), style = Stroke(px(0.045f)))
            drawCircle(Color(0xFFFFD54F), px(0.07f), Offset(cabLeft + cabW * 0.30f, bedFloorY - cabH - px(0.56f)))
        }

        TruckBodyStyle.TIMBER_FLATBED -> {
            // Classic retro curved metal sun-visor eyebrow above windshield
            drawLine(
                paint.trimColor,
                Offset(cabLeft + cabW * 0.56f, bedFloorY - cabH + px(0.08f)),
                Offset(cabLeft + cabW * 0.78f, bedFloorY - cabH + px(0.16f)),
                px(0.07f),
                StrokeCap.Round
            )
            // Dual amber roof clearance lamps
            drawCircle(Color(0xFFFFB74D), px(0.055f), Offset(cabLeft + cabW * 0.28f, bedFloorY - cabH - px(0.06f)))
            drawCircle(Color(0xFFFFB74D), px(0.055f), Offset(cabLeft + cabW * 0.48f, bedFloorY - cabH - px(0.06f)))
        }

        TruckBodyStyle.DAIRY_TANKER -> {
            // Rounded illuminated dairy route header pill on cab brow
            drawRoundRect(
                Color(0xFFF8FAFC),
                Offset(cabLeft + cabW * 0.16f, bedFloorY - cabH - px(0.22f)),
                Size(cabW * 0.48f, px(0.20f)),
                CornerRadius(px(0.06f))
            )
            drawRoundRect(
                Color(0xFF1F639C),
                Offset(cabLeft + cabW * 0.16f, bedFloorY - cabH - px(0.22f)),
                Size(cabW * 0.48f, px(0.20f)),
                CornerRadius(px(0.06f)),
                style = Stroke(px(0.03f))
            )
        }

        else -> Unit
    }
}
