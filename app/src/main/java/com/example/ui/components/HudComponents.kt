package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.DriveState
import com.example.game.GearMode
import com.example.game.GhatPhysicsEngine
import com.example.game.HeadlightMode
import com.example.game.PitStop
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.HazardRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonsoonTealBright
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.TerracottaSandstone
import com.example.ui.theme.WarningAmber
import kotlin.math.cos
import kotlin.math.sin

private val DashSteelDark = Color(0xEE181C21)
private val DashSteelRim = Color(0xFF474E56)

@Composable
fun DrivingTopTelemetryBar(
    state: DriveState,
    engine: GhatPhysicsEngine,
    rupees: Int,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (state.truckX / state.config.lengthMeters).coerceIn(0f, 1f)
    val remainingM = (state.config.lengthMeters - state.truckX).coerceAtLeast(0f).toInt()
    val intact = state.intactCratesCount
    val total = state.crates.size

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        // Left: Compact Crates + Altitude + Mode Badge
        Row(
            modifier = Modifier
                .background(DashSteelDark, RoundedCornerShape(10.dp))
                .border(1.dp, TarnishedBrass.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                val tonnesLabel = "${(state.totalLoadTonnes * 10f).toInt() / 10f}t"
                Text("CARGO • $tonnesLabel", fontSize = 8.sp, color = SandstoneMist, letterSpacing = 0.6.sp)
                Text(
                    "$intact/$total CRATES",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = when {
                        intact == total -> SuccessJade
                        intact >= total / 2 -> WarningAmber
                        else -> HazardRed
                    }
                )
            }
            Box(Modifier.width(1.dp).height(24.dp).background(DashSteelRim))
            Column(horizontalAlignment = Alignment.Start) {
                Text(state.liveWeatherLabel.ifBlank { state.config.weather.shortLabel }, fontSize = 8.sp, color = GoldenMarigoldBright, fontWeight = FontWeight.Bold)
                Text(
                    state.currentSurface.shortLabel,
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (state.currentSurface) {
                        com.example.game.RoadSurfaceType.KACHA_DIRT -> Color(0xFFE0A46D)
                        com.example.game.RoadSurfaceType.FLOODED_CAUSEWAY -> MonsoonTealBright
                        com.example.game.RoadSurfaceType.GRAVEL_SWITCHBACK,
                        com.example.game.RoadSurfaceType.BROKEN_TAR -> WarningAmber
                        else -> ParchmentCream
                    }
                )
                Text("${state.altitudeMeters.toInt()}m • ${state.liveWindGustMs.toInt()}m/s", fontFamily = MonoFontFamily, fontSize = 9.sp, color = SandstoneMist)
            }
            Box(Modifier.width(1.dp).height(24.dp).background(DashSteelRim))
            // Compact live truck vitals micro-bars (Hull / Driver / Fuel)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.width(42.dp)) {
                MicroVitalBar("H", state.hullHealth, if (state.hullHealth < 0.4f) HazardRed else SuccessJade)
                MicroVitalBar("D", state.driverHealth, if (state.driverHealth < 0.4f) HazardRed else GoldenMarigoldBright)
                MicroVitalBar("F", state.fuel, if (state.fuel < 0.25f) WarningAmber else MonsoonTealBright)
            }
        }

        // Center: Live Mini Elevation Profile Ribbon + Actionable Hazard/Science Banner
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .background(DashSteelDark, RoundedCornerShape(10.dp))
                    .border(1.dp, DashSteelRim, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val maxLen = state.config.lengthMeters.coerceAtLeast(1f)
                val elevProfile = remember(engine, maxLen) {
                    val samples = 28
                    val elevs = FloatArray(samples + 1)
                    var minE = Float.MAX_VALUE
                    var maxE = -Float.MAX_VALUE
                    for (i in 0..samples) {
                        val e = engine.roadElevation(maxLen * (i.toFloat() / samples))
                        elevs[i] = e
                        if (e < minE) minE = e
                        if (e > maxE) maxE = e
                    }
                    val spanE = (maxE - minE).coerceAtLeast(2f)
                    val normY = FloatArray(samples + 1) { i -> (elevs[i] - minE) / spanE }
                    Triple(normY, minE, spanE)
                }
                val sparkPath = remember { Path() }
                val pitNormY = remember(engine, state.pitStops.size) {
                    FloatArray(state.pitStops.size) { i ->
                        ((engine.roadElevation(state.pitStops[i].x) - elevProfile.second) / elevProfile.third).coerceIn(0f, 1f)
                    }
                }
                val hazardNormY = remember(engine, state.hazards.size) {
                    FloatArray(state.hazards.size) { i ->
                        ((engine.roadElevation(state.hazards[i].startX) - elevProfile.second) / elevProfile.third).coerceIn(0f, 1f)
                    }
                }
                Canvas(modifier = Modifier.weight(1f).height(22.dp)) {
                    val normY = elevProfile.first
                    val minE = elevProfile.second
                    val spanE = elevProfile.third
                    val samples = normY.size - 1
                    val usableH = (size.height - 6f).coerceAtLeast(1f)

                    // Shaded tunnel spans (dark amber band) & hairpin turn markers
                    for (i in state.tunnels.indices) {
                        val tn = state.tunnels[i]
                        val x1 = (tn.startX / maxLen).coerceIn(0f, 1f) * size.width
                        val x2 = (tn.endX / maxLen).coerceIn(0f, 1f) * size.width
                        drawRect(Color(0x55E5B13A), Offset(x1, 0f), Size((x2 - x1).coerceAtLeast(2f), size.height))
                    }
                    for (i in state.hairpinZones.indices) {
                        val hp = state.hairpinZones[i]
                        val x1 = (hp.startX / maxLen).coerceIn(0f, 1f) * size.width
                        val x2 = (hp.endX / maxLen).coerceIn(0f, 1f) * size.width
                        drawRect(Color(0x44FF7043), Offset(x1, size.height - 4f), Size((x2 - x1).coerceAtLeast(2f), 4f))
                    }

                    sparkPath.reset()
                    for (idx in 0..samples) {
                        val x = (idx.toFloat() / samples) * size.width
                        val y = size.height - 3f - normY[idx] * usableH
                        if (idx == 0) sparkPath.moveTo(x, y) else sparkPath.lineTo(x, y)
                    }
                    drawPath(sparkPath, Color(0xFF9AA5B0), style = Stroke(2f, cap = StrokeCap.Round))

                    // Hazard dots along elevation profile (red herd/rockfall, brown mud, blue flood)
                    for (i in state.hazards.indices) {
                        val hz = state.hazards[i]
                        if (hz.cleared) continue
                        val hx = (hz.startX / maxLen).coerceIn(0f, 1f) * size.width
                        val ny = if (i < hazardNormY.size) hazardNormY[i] else 0.5f
                        val hy = size.height - 3f - ny * usableH
                        val hCol = when (hz.type) {
                            com.example.game.HazardType.CROSSING_HERD, com.example.game.HazardType.ROCKFALL -> HazardRed
                            com.example.game.HazardType.MUD_PIT -> Color(0xFFB57A3B)
                            com.example.game.HazardType.FLOOD_DIP -> MonsoonTealBright
                        }
                        drawCircle(hCol, 2.2f, Offset(hx, hy))
                    }

                    // Pit-stop dots along route profile
                    for (i in state.pitStops.indices) {
                        val ps = state.pitStops[i]
                        val px = (ps.x / maxLen).coerceIn(0f, 1f) * size.width
                        val ny = if (i < pitNormY.size) pitNormY[i] else 0.5f
                        val py = size.height - 3f - ny * usableH
                        drawCircle(if (ps.used) Color(0xFF55606A) else GoldenMarigoldBright, 3.2f, Offset(px, py))
                    }

                    // Active player truck pin
                    val tx = progress * size.width
                    val te = engine.roadElevation(state.truckX)
                    val ty = size.height - 3f - (((te - minE) / spanE).coerceIn(0f, 1f)) * usableH
                    drawCircle(SuccessJade, 4.5f, Offset(tx, ty))
                    drawCircle(Color.White, 2f, Offset(tx, ty))
                }
                Text("${remainingM}m", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ParchmentCream)
            }

            if (state.config.chapterId != null) {
                val (missionLive, missionOk) = when (state.config.missionType) {
                    com.example.game.MissionType.STANDARD_HAUL,
                    com.example.game.MissionType.PRECISION_FRAGILE -> {
                        val p = state.cratesPct
                        "CRATES $p% / ${state.config.missionMinPct}%" to (p >= state.config.missionMinPct)
                    }
                    com.example.game.MissionType.CONVOY_HONK ->
                        "HORN ${state.courtesyClearedCount}/${state.config.missionTargetInt}" to (state.courtesyClearedCount >= state.config.missionTargetInt)
                    com.example.game.MissionType.HEAT_COOLANT_RUN -> {
                        val pk = state.peakCoolantTempC.toInt()
                        "COOLANT PEAK ${pk}°C / <=${state.config.missionTargetInt}°C" to (pk <= state.config.missionTargetInt)
                    }
                    com.example.game.MissionType.TIMED_RELIEF,
                    com.example.game.MissionType.SPEED_SPRINT -> {
                        val left = (state.config.missionTimeLimitSec - state.elapsedTime).coerceAtLeast(0f).toInt()
                        "TIME LEFT ${left}s" to (left > 20)
                    }
                    com.example.game.MissionType.FUEL_ECONOMY -> {
                        val f = (state.fuel * 100f).toInt()
                        "DIESEL $f% / >=${state.config.missionMinPct}%" to (f >= state.config.missionMinPct)
                    }
                    com.example.game.MissionType.FOG_LIGHT_ESCORT ->
                        "FOG+ ${state.fogBeamTimeSec.toInt()}s/${state.config.missionTargetInt}s • HITS ${state.crashCount}/1" to (state.fogBeamTimeSec >= state.config.missionTargetInt && state.crashCount <= 1)
                    com.example.game.MissionType.ZERO_DAMAGE_HULL -> {
                        val h = (state.hullHealth * 100f).toInt()
                        "HULL $h% / >=${state.config.missionMinPct}%" to (h >= state.config.missionMinPct)
                    }
                    com.example.game.MissionType.GRAND_FINALE -> {
                        val h = (state.hullHealth * 100f).toInt()
                        "MEDS ${state.cratesPct}% • HULL $h%" to (state.cratesPct >= state.config.missionMinPct && h >= 50)
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .background(DashSteelDark, RoundedCornerShape(6.dp))
                        .border(0.8.dp, if (missionOk) SuccessJade else WarningAmber, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (missionOk) "✓ $missionLive" else "◎ $missionLive",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = if (missionOk) SuccessJade else WarningAmber
                    )
                }
            }

            val bannerText = when {
                state.tollBlockedAlert -> "TOLL BARRIER AHEAD • STOP & PAY (RAM FINE ₹1000–₹2500)"
                state.activeHazardLabel != null -> state.activeHazardLabel
                state.inHairpin && kotlin.math.abs(state.bodyRollRad) > 0.08f -> "ROCKY HAIRPIN • BODY ROLL ${(Math.toDegrees(kotlin.math.abs(state.bodyRollRad).toDouble())).toInt()}°"
                state.inHairpin -> "ROCKY HAIRPIN • TORSION BAR ACTIVE"
                (state.inTunnel || state.approachingTunnel) && state.headlightMode != HeadlightMode.HIGH_FOG -> "SURANG TUNNEL • LIGHTS ON (FOG+)"
                state.inTunnel -> "SURANG TUNNEL • FOG+ ACTIVE"
                else -> state.driverHint
            }
            val isHazard = state.tollBlockedAlert || state.activeHazardLabel != null || (state.inTunnel && state.headlightMode == HeadlightMode.OFF) || kotlin.math.abs(state.bodyRollRad) > 0.18f
            AnimatedVisibility(visible = bannerText != null, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(if (isHazard) HazardRed.copy(alpha = 0.92f) else Color(0xEE2B2318), RoundedCornerShape(8.dp))
                        .border(1.dp, if (isHazard) ParchmentCream.copy(alpha = 0.4f) else GoldenMarigold, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Filled.Warning, null, tint = if (isHazard) ParchmentCream else GoldenMarigoldBright, modifier = Modifier.size(13.dp))
                    Text(bannerText.orEmpty(), fontSize = 10.sp, color = ParchmentCream, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Right: Rupees + Pause
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .background(DashSteelDark, RoundedCornerShape(10.dp))
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text("₹$rupees", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GoldenMarigoldBright)
            }
            Surface(shape = CircleShape, color = DashSteelDark, border = androidx.compose.foundation.BorderStroke(1.dp, TarnishedBrass)) {
                IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = ParchmentCream)
                }
            }
        }
    }
}

@Composable
fun RadioChatterToast(message: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = !message.isNullOrBlank(), enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Row(
            modifier = Modifier
                .background(DashSteelDark, RoundedCornerShape(10.dp))
                .border(1.dp, GoldenMarigold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Radio, null, tint = GoldenMarigoldBright, modifier = Modifier.size(16.dp))
            Text(message.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = ParchmentCream, fontSize = 11.sp, maxLines = 2)
        }
    }
}

@Composable
fun PitStopActionBanner(
    pitStop: PitStop?,
    tollCost: Int,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = pitStop != null && !pitStop.used, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        pitStop?.let { ps ->
            val isToll = ps.type == com.example.game.PitStopType.TOLL_NAKA && !ps.snappedBarrier
            Button(
                onClick = onActivate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isToll) HazardRed else GoldenMarigoldBright,
                    contentColor = if (isToll) ParchmentCream else SandstoneDusk
                ),
                border = androidx.compose.foundation.BorderStroke(if (isToll) 2.dp else 1.dp, if (isToll) GoldenMarigoldBright else SandstoneDusk),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(52.dp).testTag("pit_stop_button")
            ) {
                Icon(if (isToll) Icons.Filled.Warning else Icons.Filled.LocalGasStation, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(ps.type.label, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        if (isToll) "BARRIER CLOSED • TAP TO PAY (-₹$tollCost)" else ps.type.actionLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Clean Brushed-Metal Indian Truck Dashboard with Analog Dials, Steering Grip Pads (2.5D Chase),
 * Large Grooved Steel Pedals, Interactive H-Detent Gear Shifter (L/1/2/3/4), LED Switches, & CAM Toggle.
 */
@Composable
fun DrivingControlsOverlay(
    state: DriveState,
    onBrakeChanged: (Boolean) -> Unit,
    onThrottleChanged: (Boolean) -> Unit,
    onSelectGear: (GearMode) -> Unit,
    onToggleDiffLock: () -> Unit,
    onToggleHeadlamp: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleRetarder: () -> Unit,
    onHorn: () -> Unit,
    onUsePitStop: () -> Unit,
    metricUnits: Boolean = true,
    showScienceHud: Boolean = true,
    highlightedControlTag: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Pit-Stop Trigger directly above the steel dash rail
        val tollCost = remember(state.config.truck.id, state.config.slogan) {
            com.example.game.GhatPhysicsEngine.computeTollCost(state.config.truck, state.config.slogan)
        }
        PitStopActionBanner(
            pitStop = state.activePitStop,
            tollCost = tollCost,
            onActivate = onUsePitStop,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        // Brushed Dark Gunmetal Dashboard Console
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xF0252B31), Color(0xF815191E)))
                )
                .border(width = 1.5.dp, color = DashSteelRim)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT BAY: Large Grooved Steel Air-Brake Pedal
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetalGroovedPedal(
                    label = "BRAKE",
                    subLabel = if (state.airborne) "NOSE ↓" else if (state.brakeOverheated) "HOT!" else "AIR",
                    accentColor = HazardRed,
                    isPressed = state.brakePressed,
                    widthDp = 68,
                    testTag = "brake_pedal",
                    highlighted = highlightedControlTag == "brake_pedal",
                    onPressChanged = onBrakeChanged
                )
            }

            // CENTER-LEFT: Dual Analog Dial Gauges (KM/H & RPM) + Crisp Micro-Meters
            Row(
                modifier = Modifier
                    .background(Color(0xCC101418), RoundedCornerShape(10.dp))
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val displaySpeed = if (metricUnits) state.speedKmh else state.speedKmh * 0.621371f
                val maxSpeedRef = if (metricUnits) 100f else 65f
                AnalogDialGauge(
                    value = (displaySpeed / maxSpeedRef).coerceIn(0f, 1f),
                    readout = "${displaySpeed.toInt()}",
                    unit = if (metricUnits) "KMH" else "MPH",
                    accent = if (state.speedKmh > 78f) HazardRed else GoldenMarigoldBright
                )
                AnalogDialGauge(
                    value = state.rpm.coerceIn(0f, 1f),
                    readout = state.gearMode.shortCode,
                    unit = "RPM",
                    accent = if (state.combustionEff >= 0.8f) SuccessJade else WarningAmber,
                    showEcoBand = true
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.width(56.dp)) {
                    DashBar("FUEL", state.fuel, if (state.fuel < 0.25f) HazardRed else MonsoonTealBright)
                    DashBar(if (state.coolantBoiling) "BOIL" else "TEMP", state.coolantHeat, if (state.coolantBoiling) HazardRed else if (state.coolantHeat > 0.75f) WarningAmber else SuccessJade)
                    DashBar(if (state.brakeOverheated) "HOT!" else "BRK", state.brakeTemp, if (state.brakeOverheated) HazardRed else if (state.brakeTemp > 0.65f) WarningAmber else GoldenMarigold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.width(56.dp)) {
                    DashBar("HULL", state.hullHealth, if (state.hullHealth < 0.38f) HazardRed else if (state.hullHealth < 0.70f) WarningAmber else SuccessJade)
                    DashBar("DRV", state.driverHealth, if (state.driverHealth < 0.38f) HazardRed else if (state.driverHealth < 0.72f) WarningAmber else SuccessJade)
                    DashBar("TIRE", state.tireHealth, if (state.tireHealth < 0.40f) HazardRed else if (state.tireHealth < 0.65f) WarningAmber else SuccessJade)
                }
                if (showScienceHud) {
                    SuspensionRollGauge(
                        bodyRollRad = state.bodyRollRad,
                        torsionStress = state.torsionBarStress,
                        leftLeaf = state.leftLeafDeflections.lastOrNull() ?: 0.16f,
                        rightLeaf = state.rightLeafDeflections.lastOrNull() ?: 0.16f
                    )
                }
            }

            // CENTER-RIGHT: Vertical Gear Shifter Lever + Compact LED Toggle Switches
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                GearShifterBank(
                    currentGear = state.gearMode,
                    onSelectGear = onSelectGear,
                    highlightUp = highlightedControlTag == "gear_up_button",
                    highlightDown = highlightedControlTag == "gear_down_button"
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MetalLedSwitch("DIFF", state.diffLockOn, MonsoonTealBright, "diff_lock_toggle", onToggleDiffLock, highlighted = highlightedControlTag == "diff_lock_toggle")
                        val beamColor = when (state.headlightMode) {
                            HeadlightMode.HIGH_FOG -> Color(0xFFFFD54F)
                            HeadlightMode.LOW -> GoldenMarigoldBright
                            HeadlightMode.OFF -> SandstoneMist
                        }
                        MetalLedSwitch(
                            label = if (state.headlightMode == HeadlightMode.OFF) "BEAM" else state.headlightMode.label,
                            active = state.headlightMode != HeadlightMode.OFF,
                            ledColor = beamColor,
                            testTag = "headlamp_toggle",
                            onClick = onToggleHeadlamp,
                            highlighted = highlightedControlTag == "headlamp_toggle",
                            icon = { Icon(Icons.Filled.Highlight, "Toggle fog high-beam lights", tint = if (state.headlightMode != HeadlightMode.OFF) beamColor else SandstoneMist, modifier = Modifier.size(11.dp)) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MetalLedSwitch("WIPR", state.wipersOn, MonsoonTealBright, "wipers_toggle", onToggleWipers, highlighted = highlightedControlTag == "wipers_toggle") {
                            Icon(Icons.Filled.CleaningServices, "Wipers", tint = if (state.wipersOn) MonsoonTealBright else SandstoneMist, modifier = Modifier.size(11.dp))
                        }
                        MetalLedSwitch("RTRD", state.retarderOn, TerracottaSandstone, "retarder_toggle", onToggleRetarder, highlighted = highlightedControlTag == "retarder_toggle")
                    }
                }
            }

            // RIGHT BAY: Brass Pneumatic Air-Horn Trigger + Large Grooved Steel Accelerator Pedal
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val hornActive = state.hornWave > 0.02f
                val hornHighlighted = highlightedControlTag == "horn_button"
                Surface(
                    shape = CircleShape,
                    color = if (hornActive) GoldenMarigold else TerracottaSandstone,
                    border = androidx.compose.foundation.BorderStroke(
                        if (hornActive || hornHighlighted) 3.dp else 2.dp,
                        if (hornHighlighted) Color(0xFFFFF59D) else if (hornActive) ParchmentCream else GoldenMarigoldBright
                    ),
                    modifier = Modifier.size(50.dp).clickable(onClick = onHorn).testTag("horn_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Campaign, "Sound pneumatic air horn", tint = if (hornActive) SandstoneDusk else ParchmentCream, modifier = Modifier.size(18.dp))
                            Text("AIR", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = if (hornActive) SandstoneDusk else ParchmentCream)
                        }
                    }
                }
                MetalGroovedPedal(
                    label = "GAS",
                    subLabel = if (state.airborne) "NOSE ↑" else "GO",
                    accentColor = SuccessJade,
                    isPressed = state.throttlePressed,
                    widthDp = 70,
                    testTag = "gas_pedal",
                    highlighted = highlightedControlTag == "gas_pedal",
                    onPressChanged = onThrottleChanged
                )
            }
        }
    }
}

@Composable
private fun MetalGroovedPedal(
    label: String,
    subLabel: String,
    accentColor: Color,
    isPressed: Boolean,
    widthDp: Int,
    testTag: String,
    highlighted: Boolean = false,
    onPressChanged: (Boolean) -> Unit
) {
    val bgBrush = if (isPressed) {
        Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.42f), Color(0xFF12161A)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF394048), Color(0xFF1B2026)))
    }
    val borderColor = when {
        highlighted -> Color(0xFFFFF59D)
        isPressed -> accentColor
        else -> DashSteelRim
    }
    Box(
        modifier = Modifier
            .size(width = widthDp.dp, height = 66.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(if (isPressed || highlighted) 2.5.dp else 1.5.dp, borderColor, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onPressChanged(true)
                    try { awaitRelease() } finally { onPressChanged(false) }
                })
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isPressed) 2.5.dp else 3.5.dp)
        ) {
            repeat(3) {
                Box(
                    Modifier
                        .width((widthDp - 16).dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isPressed) accentColor else Color(0x66A8B2BC))
                )
            }
            Text(label, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, color = ParchmentCream)
            Text(subLabel, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = accentColor)
        }
    }
}

@Composable
private fun AnalogDialGauge(
    value: Float,
    readout: String,
    unit: String,
    accent: Color,
    showEcoBand: Boolean = false
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val r = size.minDimension * 0.46f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(Color(0xFF0E1115), r, c)
            drawCircle(TarnishedBrass.copy(alpha = 0.85f), r, c, style = Stroke(2.dp.toPx()))
            val strokeW = 2.8.dp.toPx()
            drawArc(Color(0x33FFFFFF), 135f, 270f, false, Offset(c.x - r * 0.82f, c.y - r * 0.82f), Size(r * 1.64f, r * 1.64f), style = Stroke(strokeW, cap = StrokeCap.Round))
            if (showEcoBand) {
                drawArc(SuccessJade.copy(alpha = 0.65f), 200f, 110f, false, Offset(c.x - r * 0.82f, c.y - r * 0.82f), Size(r * 1.64f, r * 1.64f), style = Stroke(strokeW))
                drawArc(HazardRed.copy(alpha = 0.72f), 340f, 65f, false, Offset(c.x - r * 0.82f, c.y - r * 0.82f), Size(r * 1.64f, r * 1.64f), style = Stroke(strokeW))
            }
            val angleDeg = 135f + value.coerceIn(0f, 1f) * 270f
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val nx = c.x + cos(angleRad).toFloat() * (r * 0.74f)
            val ny = c.y + sin(angleRad).toFloat() * (r * 0.74f)
            drawLine(accent, c, Offset(nx, ny), 2.dp.toPx(), StrokeCap.Round)
            drawCircle(TarnishedBrass, 2.5.dp.toPx(), c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 14.dp)) {
            Text(readout, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = ParchmentCream)
            Text(unit, fontSize = 6.sp, color = SandstoneMist)
        }
    }
}

@Composable
private fun GearShifterBank(
    currentGear: GearMode,
    onSelectGear: (GearMode) -> Unit,
    highlightUp: Boolean = false,
    highlightDown: Boolean = false
) {
    val entries = GearMode.entries
    val curIdx = entries.indexOf(currentGear)
    val canUp = curIdx < entries.lastIndex
    val canDown = curIdx > 0
    Row(
        modifier = Modifier
            .background(Color(0xCC101418), RoundedCornerShape(10.dp))
            .border(1.dp, DashSteelRim, RoundedCornerShape(10.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Column(
            modifier = Modifier
                .size(width = 34.dp, height = 58.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(width = 34.dp, height = 26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (canUp) Color(0xFF28313A) else Color(0xFF161A1E))
                    .border(if (highlightUp) 2.dp else 1.dp, if (highlightUp) Color(0xFFFFF59D) else if (canUp) TarnishedBrass else DashSteelRim, RoundedCornerShape(6.dp))
                    .clickable(enabled = canUp) { onSelectGear(entries[curIdx + 1]) }
                    .testTag("gear_up_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("▲", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (canUp) GoldenMarigoldBright else Color(0xFF474E56))
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(width = 34.dp, height = 26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (canDown) Color(0xFF28313A) else Color(0xFF161A1E))
                    .border(if (highlightDown) 2.dp else 1.dp, if (highlightDown) Color(0xFFFFF59D) else if (canDown) TarnishedBrass else DashSteelRim, RoundedCornerShape(6.dp))
                    .clickable(enabled = canDown) { onSelectGear(entries[curIdx - 1]) }
                    .testTag("gear_down_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("▼", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (canDown) GoldenMarigoldBright else Color(0xFF474E56))
            }
        }
        // Brass Gear Shift Gate Readout
        Column(
            modifier = Modifier
                .size(width = 32.dp, height = 58.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.verticalGradient(listOf(GoldenMarigold, Color(0xFF8C5D22))))
                .border(1.dp, ParchmentCream.copy(alpha = 0.65f), RoundedCornerShape(7.dp)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("G", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = SandstoneDusk.copy(alpha = 0.78f))
            Text(currentGear.shortCode, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = SandstoneDusk)
            Text(currentGear.label, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = SandstoneDusk.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun MetalLedSwitch(
    label: String,
    active: Boolean,
    ledColor: Color,
    testTag: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    icon: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(29.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) ledColor.copy(alpha = 0.24f) else Color(0xFF1D2228))
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) Color(0xFFFFF59D) else if (active) ledColor else DashSteelRim, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (active) ledColor else Color(0xFF474E56))
        )
        icon?.invoke()
        Text(label, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = if (active) ParchmentCream else SandstoneMist)
    }
}

@Composable
private fun DashBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label,
            fontFamily = MonoFontFamily,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (label == "HOT!" || label == "BOIL") HazardRed else SandstoneMist,
            modifier = Modifier.width(26.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0x66000000))
                .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(3.dp))
        ) {
            Box(modifier = Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).fillMaxHeight().background(color))
        }
    }
}

@Composable
private fun SuspensionRollGauge(
    bodyRollRad: Float,
    torsionStress: Float,
    leftLeaf: Float,
    rightLeaf: Float
) {
    val deg = Math.toDegrees(bodyRollRad.toDouble()).toFloat()
    val accent = when {
        torsionStress > 0.65f -> HazardRed
        torsionStress > 0.35f -> WarningAmber
        else -> MonsoonTealBright
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .width(56.dp)
            .background(Color(0x66000000), RoundedCornerShape(6.dp))
            .border(0.75.dp, DashSteelRim, RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        Text("ROLL ${deg.toInt()}°", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, color = accent)
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.52f
            // Horizon base line
            drawLine(Color(0x44FFFFFF), Offset(2f, cy), Offset(w - 2f, cy), 1.2f)
            // Tilted torsion bar indicator line showing live roll angle!
            val halfSpan = w * 0.36f
            val dy = sin(bodyRollRad) * halfSpan * 1.6f
            drawLine(accent, Offset(cx - halfSpan, cy - dy), Offset(cx + halfSpan, cy + dy), 3f, StrokeCap.Round)
            drawCircle(TarnishedBrass, 2.5f, Offset(cx, cy))
            // Left & Right leaf spring deflection bars
            val lH = (leftLeaf.coerceIn(0f, 1f) * (h - 2f)).coerceAtLeast(2f)
            val rH = (rightLeaf.coerceIn(0f, 1f) * (h - 2f)).coerceAtLeast(2f)
            drawLine(SuccessJade, Offset(3f, h), Offset(3f, h - lH), 3f, StrokeCap.Round)
            drawLine(SuccessJade, Offset(w - 3f, h), Offset(w - 3f, h - rH), 3f, StrokeCap.Round)
        }
        Text("TORSION", fontSize = 5.5.sp, color = SandstoneMist)
    }
}

@Composable
private fun MicroVitalBar(tag: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(tag, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.sp, color = SandstoneMist, modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x44FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}

