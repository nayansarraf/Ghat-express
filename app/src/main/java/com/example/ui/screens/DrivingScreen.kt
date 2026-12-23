package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.TutorialSpeaker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BiomeStyle
import com.example.game.DeliveryResult
import com.example.game.DriveState
import com.example.game.GameCatalog
import com.example.game.GearMode
import com.example.game.GhatPhysicsEngine
import com.example.game.GhostApparition
import com.example.game.HazardType
import com.example.game.HeadlightMode
import com.example.game.ParticleKind
import com.example.game.PitStopType
import com.example.game.RoadHazard
import com.example.game.RoadSurfaceType
import com.example.game.RunPhase
import com.example.ui.components.CanvasPaintCache
import com.example.ui.components.DrivingControlsOverlay
import com.example.ui.components.DrivingTopTelemetryBar
import com.example.ui.components.RadioChatterToast
import com.example.ui.components.drawEndingGateBack
import com.example.ui.components.drawEndingGateForeground
import com.example.ui.components.drawEscortConvoyVan
import com.example.ui.components.drawFallenCrate
import com.example.ui.components.drawIndianRoadProp
import com.example.ui.components.drawIndianTruckRig
import com.example.ui.components.drawPitStop
import com.example.ui.components.drawRealisticBoulder
import com.example.ui.components.drawRegionalIndianHerd
import com.example.ui.components.drawTollForegroundBarrier
import com.example.ui.components.drawTrafficVehicle
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.HazardRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.TarnishedBrass
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DrivingScreen(
    state: DriveState,
    engine: GhatPhysicsEngine,
    rupees: Int,
    onBrakeChanged: (Boolean) -> Unit,
    onThrottleChanged: (Boolean) -> Unit,
    onSelectGear: (GearMode) -> Unit,
    onToggleDiffLock: () -> Unit,
    onToggleHeadlamp: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleRetarder: () -> Unit,
    onHorn: () -> Unit,
    onUsePitStop: () -> Unit,
    onTowUpright: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onGoGarage: () -> Unit,
    onGoHome: () -> Unit,
    onNextChapter: () -> Unit,
    metricUnits: Boolean = true,
    showScienceHud: Boolean = true,
    highParticles: Boolean = true,
    driverName: String = "Raju Sharma",
    liveStateFlow: StateFlow<DriveState?>? = null
) {
    BackHandler { onTogglePause() }
    val paint = remember(state.config.paintId) { GameCatalog.getPaint(state.config.paintId) }
    val routeLabel = remember(state.config.title, state.config.lengthMeters) {
        "${state.config.title} • ${state.config.lengthMeters.toInt()}m"
    }
    val context = LocalContext.current
    val backdropResId = remember(state.config.biome) { GameCatalog.backdropForBiome(state.config.biome) }
    val backdropBitmap by rememberAsyncDrawableBitmap(context.resources, backdropResId, maxLongEdge = 960)
    val drawCache = remember { DrivingDrawCache() }
    val camState = remember(state.config.seed, state.config.truck.id) {
        floatArrayOf(engine.roadElevation(state.truckX))
    }

    // 18-lesson Indian male ustad voice-guided playable driving school
    val speaker = remember(state.config.isTutorialRun, context) {
        if (state.config.isTutorialRun) TutorialSpeaker(context) else null
    }
    DisposableEffect(speaker) {
        onDispose { speaker?.shutdown() }
    }
    val fallbackMutedFlow = remember { MutableStateFlow(false) }
    val voiceMuted by (speaker?.muted ?: fallbackMutedFlow).collectAsState()

    var tutGasDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutLowGearDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutGaugeDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutHornDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutWipersDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutShiftUpDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutFogDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutDiffDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutRetarderDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutBrakeDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutBodyRollDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutFuelDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutThermalDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutRepairDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutTollDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutHauntedDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }
    var tutLedgerDone by remember(state.config.isTutorialRun, state.config.seed) { mutableStateOf(false) }

    if (state.config.isTutorialRun) {
        SideEffect {
            if (!tutGasDone && (state.truckX > 30f || state.speedKmh > 10f)) tutGasDone = true
            if (tutGasDone && !tutLowGearDone && state.gearMode == GearMode.LOW) tutLowGearDone = true
            if (tutLowGearDone && !tutGaugeDone && state.truckX > 78f) tutGaugeDone = true
            if (tutGaugeDone && !tutHornDone && (state.courtesyClearedCount >= 1 || state.hornWave > 0.1f)) tutHornDone = true
            if (tutHornDone && !tutWipersDone && state.wipersOn) tutWipersDone = true
            if (tutWipersDone && !tutShiftUpDone && (state.gearMode == GearMode.MID || state.gearMode == GearMode.HIGH)) tutShiftUpDone = true
            if (tutShiftUpDone && !tutFogDone && state.headlightMode == HeadlightMode.HIGH_FOG) tutFogDone = true
            if (tutFogDone && !tutDiffDone && state.diffLockOn) tutDiffDone = true
            if (tutDiffDone && !tutRetarderDone && state.retarderOn) tutRetarderDone = true
            if (tutRetarderDone && !tutBrakeDone && state.brakePressed && state.speedKmh > 4f) tutBrakeDone = true
            if (tutBrakeDone && !tutBodyRollDone && state.truckX > 460f) tutBodyRollDone = true
            if (tutBodyRollDone && !tutFuelDone && state.truckX > 590f) tutFuelDone = true
            if (tutFuelDone && !tutThermalDone && state.truckX > 720f) tutThermalDone = true
            if (tutThermalDone && !tutRepairDone && state.truckX > 850f) tutRepairDone = true
            if (tutRepairDone && !tutTollDone && (state.tollPaidTotal > 0 || state.truckX > 990f)) tutTollDone = true
            if (tutTollDone && !tutHauntedDone && state.truckX > 1120f) tutHauntedDone = true
            if (tutHauntedDone && !tutLedgerDone && state.truckX > 1250f) tutLedgerDone = true
        }
    }

    val tutorialStepIndex: Int = when {
        !tutGasDone -> 0
        !tutLowGearDone -> 1
        !tutGaugeDone -> 2
        !tutHornDone -> 3
        !tutWipersDone -> 4
        !tutShiftUpDone -> 5
        !tutFogDone -> 6
        !tutDiffDone -> 7
        !tutRetarderDone -> 8
        !tutBrakeDone -> 9
        !tutBodyRollDone -> 10
        !tutFuelDone -> 11
        !tutThermalDone -> 12
        !tutRepairDone -> 13
        !tutTollDone -> 14
        !tutHauntedDone -> 15
        !tutLedgerDone -> 16
        else -> 17
    }

    val highlightedControlTag: String? = if (state.config.isTutorialRun && state.phase == RunPhase.RUNNING) {
        when (tutorialStepIndex) {
            0 -> "gas_pedal"
            1 -> if (state.gearMode.ordinal > GearMode.LOW.ordinal) "gear_down_button" else "gear_up_button"
            3 -> "horn_button"
            4 -> "wipers_toggle"
            5 -> "gear_up_button"
            6 -> "headlamp_toggle"
            7 -> "diff_lock_toggle"
            8 -> "retarder_toggle"
            9 -> "brake_pedal"
            14 -> if (state.activePitStop?.type == PitStopType.TOLL_NAKA) "pit_stop_button" else null
            else -> null
        }
    } else null

    val spokenLesson: String = when (tutorialStepIndex) {
        0 -> "Namaste beta! I am your highway ustad. Hold the gold gas pedal on the right to start rolling smoothly."
        1 -> "Shabash! Now tap down on the gear shifter to drop into low gear. Low gear pulls heavy cargo cleanly up steep hills."
        2 -> "Keep an eye on the top strip. It tracks your rupees, cargo crates, hull, diesel, coolant temperature, and driver health."
        3 -> "Animals or autos ahead! Sound your brass air horn politely so they move aside without any crash."
        4 -> "Rain and mist reduce visibility and tire driver eyes. Switch on the wipers to keep the glass clear."
        5 -> "Good job. Shift up to second or third gear on open road so your engine runs cool and saves diesel."
        6 -> "Dark tunnels and fog lie ahead. Cycle the beam switch until fog plus glows gold for long-range sight."
        7 -> "Deep mud ahead! Turn on diff lock so every drive axle grips together and powers straight through."
        8 -> "Long downhill grades overheat drum brakes. Switch on the retarder to hold speed safely with zero brake fade."
        9 -> "Now test your pneumatic air brakes gently while rolling. Listen for the release hiss and watch your brake heat bar."
        10 -> "Feel how your leaf springs bend over bumps and the torsion bar limits body roll. Smooth driving keeps crates strapped tight."
        11 -> "Lesson twelve, fuel economy. Every truck burns diesel by weight and climbing load. Pull into Highway Diesel pumps to refill before your tank runs dry."
        12 -> "Lesson thirteen, heat and rest. If coolant nears boiling or driver health drops, stop at a Chai Dhaba for masala chai, cooling water, and rest."
        13 -> "Lesson fourteen, wear and rust. Monsoon rain, salt air, and rough stones wear tires, engine oil, and steel hulls. Visit a Mistry Repair Yard to weld, wash rust, and change oil."
        14 -> "Lesson fifteen, Express Pass toll plaza. The boom barrier locks until you tap pay for the exact rupee fee shown on screen. Smashing through triggers heavy fines and hull damage."
        15 -> "Lesson sixteen, haunted mountain passes. Keep your fog plus beam lit to stop eerie lamp flicker, and blast your air horn when pale figures cross for a bravery bonus."
        16 -> "Lesson seventeen, delivery ledger. Every finish subtracts wear bills, cargo damage, fuel, chai, tolls, and repairs from your fare. Clean driving earns maximum profit."
        else -> "Last lesson! Visit the garage to compare 14 real trucks — nimble tempos accelerate fast in about 6 seconds, while giant 16 wheelers take over 20 seconds to hit 60. Now cross the 1400 meter arch to earn your permit!"
    }

    val tutorialPillTag: String = when (tutorialStepIndex) {
        0 -> "USTAD 1/18 • GAS"
        1 -> "USTAD 2/18 • LOW GEAR"
        2 -> "USTAD 3/18 • GAUGES"
        3 -> "USTAD 4/18 • AIR HORN"
        4 -> "USTAD 5/18 • WIPERS"
        5 -> "USTAD 6/18 • SHIFT UP"
        6 -> "USTAD 7/18 • FOG+ BEAM"
        7 -> "USTAD 8/18 • DIFF LOCK"
        8 -> "USTAD 9/18 • RETARDER"
        9 -> "USTAD 10/18 • AIR BRAKE"
        10 -> "USTAD 11/18 • SPRINGS"
        11 -> "USTAD 12/18 • DIESEL"
        12 -> "USTAD 13/18 • HEAT/CHAI"
        13 -> "USTAD 14/18 • REPAIRS"
        14 -> "USTAD 15/18 • TOLL RULE"
        15 -> "USTAD 16/18 • HAUNTED"
        16 -> "USTAD 17/18 • LEDGER"
        else -> "USTAD 18/18 • 1400m ARCH"
    }

    if (state.config.isTutorialRun && state.phase == RunPhase.RUNNING && speaker != null) {
        LaunchedEffect(tutorialStepIndex) {
            delay(180L)
            speaker.speak(spokenLesson)
        }
    }

    val tutorialStepPrompt: Pair<String, String>? = if (state.config.isTutorialRun && state.phase == RunPhase.RUNNING) {
        tutorialPillTag to (if (voiceMuted) "Voice muted • tap speaker" else "Ustad speaking… tap replay anytime")
    } else null

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0E1318))) {
        DrivingCanvasLayer(
            fallbackState = state,
            liveStateFlow = liveStateFlow,
            engine = engine,
            camState = camState,
            drawCache = drawCache,
            paint = paint,
            routeLabel = routeLabel,
            backdropBitmap = backdropBitmap,
            highParticles = highParticles
        )

        // Top HUD Overlay
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            DrivingTopTelemetryBar(
                state = state,
                engine = engine,
                rupees = rupees,
                onPause = onTogglePause,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            if (tutorialStepPrompt != null && speaker != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 54.dp, start = 16.dp, end = 16.dp)
                        .background(CastIronGlass, RoundedCornerShape(16.dp))
                        .border(1.5.dp, GoldenMarigoldBright, RoundedCornerShape(16.dp))
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 4.dp)
                        .testTag("playable_tutorial_banner"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(GoldenMarigold, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = tutorialStepPrompt.first,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = SandstoneDusk
                            )
                        }
                        Text(
                            text = tutorialStepPrompt.second,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = ParchmentCream,
                            fontSize = 11.sp
                        )
                        IconButton(
                            onClick = { speaker.repeat() },
                            modifier = Modifier.size(48.dp).testTag("tutorial_voice_repeat")
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = "Repeat voice instruction", tint = GoldenMarigoldBright, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { speaker.toggleMute() },
                            modifier = Modifier.size(48.dp).testTag("tutorial_voice_mute")
                        ) {
                            Icon(
                                if (voiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (voiceMuted) "Unmute voice instructor" else "Mute voice instructor",
                                tint = if (voiceMuted) HazardRed else SuccessJade,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (i in 0 until 18) {
                            Box(
                                modifier = Modifier
                                    .size(if (i == tutorialStepIndex) 12.dp else 5.dp, 4.dp)
                                    .background(
                                        when {
                                            i < tutorialStepIndex -> SuccessJade
                                            i == tutorialStepIndex -> GoldenMarigoldBright
                                            else -> Color(0x44FFFFFF)
                                        },
                                        RoundedCornerShape(3.dp)
                                    )
                            )
                        }
                    }
                }
            } else {
                RadioChatterToast(
                    state.radioMessage,
                    Modifier.align(Alignment.TopCenter).padding(top = 66.dp, start = 160.dp, end = 160.dp)
                )
            }
        }

        // Bottom Brushed-Metal Dashboard Overlay (safe from gesture navigation bar!)
        DrivingControlsOverlay(
            state = state,
            onBrakeChanged = onBrakeChanged,
            onThrottleChanged = onThrottleChanged,
            onSelectGear = onSelectGear,
            onToggleDiffLock = onToggleDiffLock,
            onToggleHeadlamp = onToggleHeadlamp,
            onToggleWipers = onToggleWipers,
            onToggleRetarder = onToggleRetarder,
            onHorn = onHorn,
            onUsePitStop = onUsePitStop,
            metricUnits = metricUnits,
            showScienceHud = showScienceHud,
            highlightedControlTag = highlightedControlTag,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
        )

        // Pause Modal
        if (state.phase == RunPhase.PAUSED) {
            OverlayModalCard("CONVOY PAUSED", "${state.config.truck.name} • ${state.config.title}") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onTogglePause, colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk), modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("RESUME")
                    }
                    OutlinedButton(onClick = onRestart, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Filled.Refresh, null, tint = ParchmentCream); Spacer(Modifier.width(6.dp)); Text("RESTART", color = ParchmentCream)
                    }
                    OutlinedButton(onClick = onGoHome, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Filled.Home, null, tint = ParchmentCream); Spacer(Modifier.width(6.dp)); Text("HUB", color = ParchmentCream)
                    }
                }
            }
        }

        // Flip / Tip-Over Recovery Modal
        if (state.phase == RunPhase.FLIPPED) {
            OverlayModalCard("TRUCK TIPPED OVER!", "Call the mountain tow crane or restart the run") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onTowUpright, colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk), modifier = Modifier.height(48.dp).testTag("tow_upright_button")) {
                        Icon(Icons.Filled.Build, null); Spacer(Modifier.width(6.dp)); Text("TOW UPRIGHT (-₹150)")
                    }
                    OutlinedButton(onClick = onRestart, modifier = Modifier.height(48.dp)) { Text("RESTART", color = ParchmentCream) }
                    OutlinedButton(onClick = onGoHome, modifier = Modifier.height(48.dp)) { Text("HUB", color = ParchmentCream) }
                }
            }
        }

        // Failure / Fatal Crash Modal
        if (state.phase == RunPhase.FAILED) {
            val modalTitle = if (state.driverDeceased) "FATAL CRASH • DRIVER LOST" else "CONVOY HALTED"
            val modalSub = if (state.driverDeceased) {
                "$driverName was fatally injured at ${state.speedKmh.toInt()} km/h (${state.crashCount} impacts). Repair the truck & drive safely."
            } else {
                state.failReason ?: "Route incomplete"
            }
            OverlayModalCard(modalTitle, modalSub) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onRestart, colors = ButtonDefaults.buttonColors(containerColor = if (state.driverDeceased) HazardRed else GoldenMarigold, contentColor = ParchmentCream), modifier = Modifier.height(48.dp).testTag("retry_run_button")) {
                        Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(6.dp)); Text("RETRY")
                    }
                    OutlinedButton(onClick = onGoGarage, modifier = Modifier.height(48.dp)) { Text("REPAIR RIG", color = ParchmentCream) }
                    OutlinedButton(onClick = onGoHome, modifier = Modifier.height(48.dp)) { Text("HUB", color = ParchmentCream) }
                }
            }
        }

        // Delivery Complete Modal
        if (state.phase == RunPhase.DELIVERED && state.deliveryResult != null) {
            DeliveryModal(state.deliveryResult, state.config.chapterId, state.config.isTutorialRun, onNextChapter, onGoGarage, onRestart, onGoHome)
        }
    }
}

private val WINDSHIELD_CRACK_FRACS = arrayOf(
    Offset(0.06f, 0.12f),
    Offset(0.28f, 0.14f),
    Offset(0.32f, 0.38f),
    Offset(0.11f, 0.44f)
)

private class DrivingDrawCache {
    val farEdgePath = Path()
    val nearDeckPath = Path()
    val wallPath = Path()
    val nearLipPath = Path()
    val segPath = Path()
    val crackPath = Path()
    val dashPath = Path()
    val conePath = Path()
    val wirePath = Path()
    val birdPath = Path()
    val hazardPath = Path()
    val rutPath = Path()
    val rockCache = com.example.ui.components.RockDrawCache()
    // Pre-allocated terrain sample buffers (reused every frame across wall, deck, shoulder & curb lip)
    var sxBuf = FloatArray(160)
    var syBuf = FloatArray(160)
    var sampleCount = 0

    fun ensureCapacity(needed: Int) {
        if (sxBuf.size < needed) {
            val nextCap = (needed + 32).coerceAtLeast(sxBuf.size * 2)
            sxBuf = FloatArray(nextCap)
            syBuf = FloatArray(nextCap)
        }
    }
}

private fun isInsideTunnelFast(tunnels: List<com.example.game.RoadTunnel>, x: Float, pad: Float): Boolean {
    for (i in tunnels.indices) {
        val tn = tunnels[i]
        if (x >= tn.startX - pad && x <= tn.endX + pad) return true
    }
    return false
}

@Composable
private fun DrivingCanvasLayer(
    fallbackState: DriveState,
    liveStateFlow: StateFlow<DriveState?>?,
    engine: GhatPhysicsEngine,
    camState: FloatArray,
    drawCache: DrivingDrawCache,
    paint: com.example.game.PaintLivery,
    routeLabel: String,
    backdropBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    highParticles: Boolean
) {
    val fallbackStateFlow = remember(fallbackState) { MutableStateFlow<DriveState?>(fallbackState) }
    val liveState = (liveStateFlow ?: fallbackStateFlow).collectAsStateWithLifecycle().value ?: fallbackState
    Canvas(modifier = Modifier.fillMaxSize()) {
        val targetCamY = engine.roadElevation(liveState.truckX)
        if (liveState.elapsedTime < 0.08f || kotlin.math.abs(targetCamY - camState[0]) > 4.5f) {
            camState[0] = targetCamY
        } else {
            camState[0] += (targetCamY - camState[0]) * 0.14f
        }
        drawSide25DHighway(
            state = liveState,
            engine = engine,
            smoothCamY = camState[0],
            paint = paint,
            routeLabel = routeLabel,
            drawCache = drawCache,
            backdropBitmap = backdropBitmap,
            highParticles = highParticles
        )
        // Subtle eerie moonlit violet-crimson atmospheric vignette on haunted passes (zero per-frame radialGradient!)
        if (liveState.config.isHaunted) {
            val edgeW = size.width * 0.16f
            val edgeH = size.height * 0.16f
            drawRect(Color(0x3614051F), Offset.Zero, Size(edgeW, size.height))
            drawRect(Color(0x3614051F), Offset(size.width - edgeW, 0f), Size(edgeW, size.height))
            drawRect(Color(0x2E14051F), Offset.Zero, Size(size.width, edgeH))
            drawRect(Color(0x3814051F), Offset(0f, size.height - edgeH), Size(size.width, edgeH))
            drawRect(Color(0x16240B36), Offset.Zero, size)
        }
    }
}

/**
 * Grounded 2.5D Oblique Side-Depth Indian Highway renderer:
 * - Unedited 35mm documentary photo mountain horizon (ZERO fake light/dark vector sine waves!)
 * - Extruded multi-lane asphalt deck with far gravel edge, yellow-black curb blocks, W-beam steel guardrail,
 *   and stone masonry retaining wall below
 * - Exact wheel-to-road contact anchor so trucks never float above or sink below the highway!
 */
private fun DrawScope.drawSide25DHighway(
    state: DriveState,
    engine: GhatPhysicsEngine,
    smoothCamY: Float,
    paint: com.example.game.PaintLivery,
    routeLabel: String,
    drawCache: DrivingDrawCache,
    backdropBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    highParticles: Boolean
) {
    // Proportional heroic truck scale (removed hardcoded 44f ceiling so the truck feels mighty on every screen!)
    val scale = (size.height / 13.0f).coerceAtLeast(24f)
    val cameraX = state.truckX + 4.4f
    val groundAnchorY = size.height * 0.65f
    val cameraY = smoothCamY
    val wxToSx = { wx: Float -> (wx - cameraX) * scale + size.width * 0.5f }
    val wyToSy = { wy: Float -> groundAnchorY - (wy - cameraY) * scale }

    val shakeX = if (state.screenShake > 0.02f) sin(state.rainClock * 92f) * state.screenShake * 10f else 0f
    val shakeY = if (state.screenShake > 0.02f) cos(state.rainClock * 115f) * state.screenShake * 7f else 0f
    val tunnelDark = state.tunnelDarkness.coerceIn(0f, 1f)

    withTransform({
        translate(shakeX, shakeY)
    }) {
    val biome = state.config.biome
    val weather = state.config.weather
    val liveRain = state.liveRain
    val liveSnow = state.liveSnow
    val liveFog = state.liveFog
    val liveTwilight = state.liveTwilight
    val liveWind = state.liveWindGustMs
    val liveHail = state.liveHail
    val liveDust = state.liveDust
    val twilight = liveTwilight
    val skyTop = blendColor(biome.skyTop, Color(0xFF0A0E14), (twilight * 0.65f + tunnelDark * 0.88f).coerceIn(0f, 1f))
    val skyBot = blendColor(biome.skyHorizon, Color(0xFF1E242D), (twilight * 0.50f + tunnelDark * 0.88f).coerceIn(0f, 1f))
    drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)))

    // Layer 1: Seamless Mirrored Aspect-Preserving Mountain Horizon (drawn opaque for fast GPU blitting!)
    if (backdropBitmap != null) {
        val bgH = (size.height * 0.72f).toInt().coerceAtLeast(1)
        val imgRatio = backdropBitmap.width.toFloat() / backdropBitmap.height.coerceAtLeast(1).toFloat()
        val bgW = (bgH * imgRatio).toInt().coerceAtLeast(480)
        val period = bgW * 2
        val scroll = (((cameraX * 2.8f) % period) + period) % period
        val firstTileIdx = (scroll / bgW).toInt()
        val offsetX = -(scroll % bgW)
        var drawX = offsetX - bgW
        var tileIdx = firstTileIdx - 1
        while (drawX < size.width + bgW) {
            val mirrored = kotlin.math.abs(tileIdx) % 2 == 1
            withTransform({
                if (mirrored) {
                    translate(drawX + bgW.toFloat(), 0f)
                    scale(-1f, 1f, pivot = Offset.Zero)
                } else {
                    translate(drawX, 0f)
                }
            }) {
                drawImage(backdropBitmap, dstSize = IntSize(bgW + 2, bgH))
            }
            drawX += bgW
            tileIdx++
        }
        // Single flat darkening tint replaces expensive per-tile alpha blending
        val bgDim = (0.06f + twilight * 0.42f + tunnelDark * 0.50f).coerceIn(0f, 0.85f)
        if (bgDim > 0.04f) {
            drawRect(Color(0xFF0A0E14).copy(alpha = bgDim), Offset.Zero, Size(size.width, bgH.toFloat()))
        }
    }

    // Soft atmospheric valley mist blending the photo smoothly into the highway back edge
    val fogTint = blendColor(biome.skyHorizon, Color(0xFFCFD6D8), 0.35f + liveFog * 0.4f)
    val mistStartY = size.height * 0.38f
    val mistEndY = (size.height * 0.74f).coerceAtLeast(mistStartY + 1f)
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, fogTint.copy(alpha = (0.20f + liveFog * 0.38f).coerceAtMost(0.72f)), fogTint.copy(alpha = (0.48f + liveFog * 0.25f).coerceAtMost(0.82f))),
            startY = mistStartY,
            endY = mistEndY
        )
    )
    if (weather.tintHex != 0L) {
        drawRect(Color(weather.tintHex))
    }
    // Celestial Sky Details: Layered soft glows (ZERO radialGradient allocation per frame!)
    val isNightSky = twilight > 0.42f || state.config.isHaunted
    if (isNightSky && tunnelDark < 0.5f) {
        val starAlpha = ((if (state.config.isHaunted) 0.55f else 0.72f) * (1f - tunnelDark)).coerceIn(0f, 0.85f)
        for (i in 0..22) {
            val sx = ((i * 79.3f) % 100f) / 100f * size.width
            val sy = ((i * 37.7f) % 42f) / 100f * size.height
            val tw = 0.55f + sin(state.rainClock * (1.8f + (i % 4) * 0.6f) + i) * 0.40f
            drawCircle(Color(0xFFF5F7FF).copy(alpha = (starAlpha * tw).coerceIn(0.1f, 0.9f)), 1.0f + (i % 3) * 0.75f, Offset(sx, sy))
        }
        val moonX = size.width * 0.78f
        val moonY = size.height * 0.16f
        val moonCol = if (state.config.isHaunted) Color(0xFFEBD2E8) else Color(0xFFF3F6FA)
        drawCircle(moonCol.copy(alpha = 0.08f), 90f, Offset(moonX, moonY))
        drawCircle(moonCol.copy(alpha = 0.16f), 52f, Offset(moonX, moonY))
        drawCircle(moonCol.copy(alpha = 0.90f), 24f, Offset(moonX, moonY))
        drawCircle(skyTop.copy(alpha = 0.45f), 20f, Offset(moonX + 8f, moonY - 5f))
    } else if (tunnelDark < 0.4f && liveRain < 0.65f && liveSnow < 0.55f) {
        val sunX = size.width * 0.76f
        val sunY = size.height * 0.17f
        val sunAlpha = ((1f - liveFog * 0.55f) * (1f - liveRain * 0.55f)).coerceIn(0.25f, 0.92f)
        drawCircle(Color(0xFFFFB74D).copy(alpha = 0.08f * sunAlpha), 140f, Offset(sunX, sunY))
        drawCircle(Color(0xFFFFE59E).copy(alpha = 0.16f * sunAlpha), 78f, Offset(sunX, sunY))
        drawCircle(Color(0xFFFFE59E).copy(alpha = 0.30f * sunAlpha), 42f, Offset(sunX, sunY))
        drawCircle(Color(0xFFFFF8DC).copy(alpha = sunAlpha), 22f, Offset(sunX, sunY))
    }
    // Layered Drifting Mountain Clouds responding to live crosswind speed
    val cloudCount = 4 + (liveRain * 3f + liveSnow * 2f).toInt()
    val cloudBase = when {
        liveRain > 0.55f || liveHail > 0.3f -> Color(0xFF3E4852)
        twilight > 0.48f -> Color(0xFF282E3A)
        liveDust > 0.4f -> Color(0xFFC49562)
        else -> Color(0xFFF3ECE0)
    }
    for (ci in 0 until cloudCount) {
        val speed = (0.008f + liveWind * 0.0018f) * (0.7f + (ci % 3) * 0.25f)
        val cx = ((((ci * 0.237f) - state.rainClock * speed - cameraX * 0.0004f) % 1f) + 1f) % 1f * (size.width + 260f) - 130f
        val cy = (0.08f + (ci % 3) * 0.068f) * size.height
        val cw = 110f + (ci % 4) * 34f
        val alpha = (0.14f + liveRain * 0.18f + liveFog * 0.12f).coerceAtMost(0.42f)
        drawOval(cloudBase.copy(alpha = alpha), Offset(cx - cw * 0.5f, cy - 16f), Size(cw, 28f))
        drawOval(cloudBase.copy(alpha = alpha * 0.9f), Offset(cx - cw * 0.25f, cy - 28f), Size(cw * 0.6f, 28f))
    }
    // Soaring Himalayan/Ghat Eagles gliding on thermal updrafts
    if (liveRain < 0.5f && liveHail < 0.2f && tunnelDark < 0.3f) {
        val birdPath = drawCache.birdPath
        for (bi in 0..3) {
            val bx = ((((bi * 0.29f) - state.rainClock * 0.032f - cameraX * 0.001f) % 1f) + 1f) % 1f * size.width
            val by = (0.14f + bi * 0.045f + sin(state.rainClock * 1.1f + bi) * 0.015f) * size.height
            val flap = sin(state.rainClock * 5.2f + bi * 1.7f) * 5.5f
            birdPath.reset()
            birdPath.moveTo(bx - 11f, by + flap)
            birdPath.quadraticTo(bx - 4f, by - 4f, bx, by)
            birdPath.quadraticTo(bx + 4f, by - 4f, bx + 11f, by + flap)
            drawPath(birdPath, Color(0xAA1F1D1B), style = Stroke(1.8f, cap = StrokeCap.Round))
        }
    }
    if (state.lightningFlash > 0.05f) {
        drawRect(Color(0xFFF3F7FF).copy(alpha = state.lightningFlash * 0.44f))
    }

    val leftWorld = cameraX - (size.width * 0.62f) / scale
    val rightWorld = cameraX + (size.width * 0.62f) / scale

    // Sagging Catenary Power Pylons on far mountain shoulder
    val poleStep = 44f
    var pxW = (leftWorld / poleStep).toInt() * poleStep
    val wirePath = drawCache.wirePath
    while (pxW <= rightWorld + poleStep) {
        val s1 = wxToSx(pxW)
        val y1 = wyToSy(engine.roadElevation(pxW)) - 1.15f * scale
        val top1 = y1 - 4.6f * scale
        drawLine(Color(0xFF282B2E), Offset(s1, y1), Offset(s1, top1), (0.12f * scale).coerceAtLeast(2f))
        drawLine(Color(0xFF3E4246), Offset(s1 - 0.42f * scale, top1 + 0.30f * scale), Offset(s1 + 0.42f * scale, top1 + 0.30f * scale), 2f)
        val s2 = wxToSx(pxW + poleStep)
        val top2 = wyToSy(engine.roadElevation(pxW + poleStep)) - 5.75f * scale
        wirePath.reset()
        wirePath.moveTo(s1, top1 + 0.30f * scale)
        wirePath.quadraticTo((s1 + s2) * 0.5f, ((top1 + top2) * 0.5f) + 1.0f * scale, s2, top2 + 0.30f * scale)
        drawPath(wirePath, Color(0x4416181A), style = Stroke(1.3f))
        pxW += poleStep
    }

    // Roadside Landmarks & Interactive Pit-Stops grounded along far highway shoulder!
    val farShoulderOffY = -1.05f * scale
    state.props.forEach { prop ->
        if (prop.x in (leftWorld - 14f)..(rightWorld + 14f)) {
            drawIndianRoadProp(prop, wxToSx(prop.x), wyToSy(engine.roadElevation(prop.x)) + farShoulderOffY, scale * 0.92f, state.rainClock)
        }
    }
    state.pitStops.forEach { ps ->
        if (ps.x in (leftWorld - 24f)..(rightWorld + 24f)) {
            drawPitStop(ps, wxToSx(ps.x), wyToSy(engine.roadElevation(ps.x)) + farShoulderOffY * 0.65f, scale, state.rainClock)
        }
    }

    // Authentic Arched Masonry Stone Viaduct Bridge with piers, vaulted arches, keystones & parapet posts
    val bs = state.config.lengthMeters * state.config.bridgeStartFraction
    val be = state.config.lengthMeters * state.config.bridgeEndFraction
    if (be > leftWorld - 14f && bs < rightWorld + 14f) {
        var ax = bs
        val span = 12f
        while (ax < be) {
            val sx1 = wxToSx(ax)
            val sx2 = wxToSx((ax + span).coerceAtMost(be))
            val midSx = (sx1 + sx2) * 0.5f
            val topY = wyToSy(engine.roadElevation(ax + span * 0.5f)) + 0.15f * scale
            val pierW = 1.65f * scale
            drawRect(
                Brush.horizontalGradient(listOf(Color(0xFF3E3630), Color(0xFF6B5E52), Color(0xFF342E29)), sx1 - pierW * 0.5f, sx1 + pierW * 0.5f),
                Offset(sx1 - pierW * 0.5f, topY),
                Size(pierW, size.height - topY + 20f)
            )
            val archW = (sx2 - sx1 - pierW * 0.85f).coerceAtLeast(10f)
            val archH = (3.4f * scale).coerceAtLeast(24f)
            if (sx2 > sx1 + pierW) {
                drawArc(
                    color = Color(0xFF28221D),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(midSx - archW * 0.5f, topY + 0.2f * scale),
                    size = Size(archW, archH)
                )
                drawArc(
                    color = Color(0xFF8C7E70),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(midSx - archW * 0.5f, topY + 0.2f * scale),
                    size = Size(archW, archH),
                    style = Stroke(0.28f * scale)
                )
                // Carved stone keystone at crown of arch
                drawRect(Color(0xFFA89886), Offset(midSx - 0.24f * scale, topY + 0.02f * scale), Size(0.48f * scale, 0.52f * scale))
            }
            // Bridge parapet safety marker
            drawRect(Color(0xFFC8A03E), Offset(sx1 - 0.22f * scale, topY - 1.55f * scale), Size(0.44f * scale, 0.30f * scale))
            ax += span
        }
    }

    // Single-pass sampled terrain buffer reused across farEdgePath, nearDeckPath, wallPath & nearLipPath!
    val deckDepth = 1.25f * scale
    val farEdgePath = drawCache.farEdgePath
    val nearDeckPath = drawCache.nearDeckPath
    val wallPath = drawCache.wallPath
    farEdgePath.reset()
    nearDeckPath.reset()
    wallPath.reset()
    val roadStep = 1.6f
    val spanWorld = (rightWorld + 4f) - (leftWorld - 2f)
    val neededSamples = (spanWorld / roadStep).toInt() + 4
    drawCache.ensureCapacity(neededSamples)
    val sxBuf = drawCache.sxBuf
    val syBuf = drawCache.syBuf
    var sampleCount = 0
    var wx = leftWorld - 2f
    while (wx <= rightWorld + 4f) {
        sxBuf[sampleCount] = wxToSx(wx)
        syBuf[sampleCount] = wyToSy(engine.roadElevation(wx))
        sampleCount++
        wx += roadStep
    }
    drawCache.sampleCount = sampleCount
    for (i in 0 until sampleCount) {
        val sx = sxBuf[i]
        val sy = syBuf[i]
        if (i == 0) {
            farEdgePath.moveTo(sx, sy - deckDepth)
            nearDeckPath.moveTo(sx, sy - deckDepth)
            wallPath.moveTo(sx, sy + 0.35f * scale)
        } else {
            farEdgePath.lineTo(sx, sy - deckDepth)
            nearDeckPath.lineTo(sx, sy - deckDepth)
            wallPath.lineTo(sx, sy + 0.35f * scale)
        }
    }
    for (i in sampleCount - 1 downTo 0) {
        nearDeckPath.lineTo(sxBuf[i], syBuf[i] + 0.35f * scale)
    }
    nearDeckPath.close()

    if (sampleCount > 0) {
        wallPath.lineTo(sxBuf[sampleCount - 1], size.height + 60f)
        wallPath.lineTo(sxBuf[0], size.height + 60f)
    }
    wallPath.close()

    // Rocky Hairpin Turn embankments & Chevron warning signs behind far shoulder!
    state.hairpinZones.forEach { hp ->
        if (hp.endX > leftWorld - 8f && hp.startX < rightWorld + 8f) {
            var hx = (hp.startX / 8f).toInt() * 8f
            while (hx <= hp.endX) {
                if (hx in (leftWorld - 6f)..(rightWorld + 6f)) {
                    val hsx = wxToSx(hx)
                    val hsy = wyToSy(engine.roadElevation(hx)) - deckDepth * 0.96f
                    drawLine(Color(0xFF3E4246), Offset(hsx, hsy), Offset(hsx, hsy - 1.35f * scale), 3f)
                    drawRect(Color(0xFFE5B13A), Offset(hsx - 0.38f * scale, hsy - 1.78f * scale), Size(0.76f * scale, 0.56f * scale))
                    drawRect(Color(0xFF1A1C1E), Offset(hsx - 0.38f * scale, hsy - 1.78f * scale), Size(0.76f * scale, 0.56f * scale), style = Stroke(1.5f))
                }
                hx += 10f
            }
        }
    }

    // Smooth continuous stone retaining cliff wall descending below road deck
    drawPath(wallPath, Brush.verticalGradient(listOf(Color(0xFF4D4239), biome.rockShadow, Color(0xFF171310)), startY = groundAnchorY, endY = size.height.coerceAtLeast(groundAnchorY + 1f)))
    // Subtle organic horizontal stone strata line instead of blocky vertical bars
    var mx = (leftWorld / 7.5f).toInt() * 7.5f
    while (mx <= rightWorld + 7.5f) {
        val sx = wxToSx(mx)
        val sy = wyToSy(engine.roadElevation(mx)) + 0.65f * scale
        drawLine(Color(0x361E1712), Offset(sx, sy), Offset(sx + 4.8f * scale, sy + 0.12f * scale), 2f)
        mx += 7.5f
    }

    // Top 2D weathered smooth two-lane asphalt deck with drastic biome palette!
    val isWet = liveRain > 0.22f
    val deckTop = blendColor(biome.roadColor, Color(0xFF1A1E22), if (isWet) 0.35f else 0.0f)
    val deckBot = blendColor(biome.roadColor, Color(0xFF0F1215), if (isWet) 0.55f else 0.25f)
    drawPath(
        nearDeckPath,
        Brush.verticalGradient(
            listOf(deckTop, deckBot),
            startY = groundAnchorY - deckDepth - 60f,
            endY = groundAnchorY + 60f
        )
    )

    // Authentic Indian road surface overlays: Kacha dirt road, Broken Tar, Ghat Cobble, Gravel, Flooded Causeway & Bailey Bridge!
    state.roadSurfaces.forEach { seg ->
        if (seg.type != RoadSurfaceType.NH_HIGHWAY && seg.endX > leftWorld - 2f && seg.startX < rightWorld + 2f) {
            val sStart = seg.startX.coerceAtLeast(leftWorld - 2f)
            val sEnd = seg.endX.coerceAtMost(rightWorld + 2f)
            val segPath = drawCache.segPath
            segPath.reset()
            var sxStep = sStart
            var segFirst = true
            while (sxStep <= sEnd) {
                val px = wxToSx(sxStep)
                val py = wyToSy(engine.roadElevation(sxStep)) - deckDepth
                if (segFirst) { segPath.moveTo(px, py); segFirst = false } else segPath.lineTo(px, py)
                sxStep += 2.0f
            }
            segPath.lineTo(wxToSx(sEnd), wyToSy(engine.roadElevation(sEnd)) - deckDepth)
            var backStep = sEnd
            while (backStep >= sStart) {
                segPath.lineTo(wxToSx(backStep), wyToSy(engine.roadElevation(backStep)) + 0.35f * scale)
                backStep -= 2.0f
            }
            segPath.lineTo(wxToSx(sStart), wyToSy(engine.roadElevation(sStart)) + 0.35f * scale)
            segPath.close()

            val baseFill = when (seg.type) {
                RoadSurfaceType.KACHA_DIRT -> blendColor(Color(0xFF9C6944), Color(0xFF5A3820), liveRain * 0.65f)
                RoadSurfaceType.BROKEN_TAR -> Color(0xFF3E3B39)
                RoadSurfaceType.GHAT_COBBLE -> Color(0xFF5B554E)
                RoadSurfaceType.GRAVEL_SWITCHBACK -> Color(0xFF6B655B)
                RoadSurfaceType.FLOODED_CAUSEWAY -> Color(0xFF284D5B).copy(alpha = 0.88f)
                RoadSurfaceType.BAILEY_BRIDGE -> Color(0xFF594433)
                RoadSurfaceType.NH_HIGHWAY -> deckTop
            }
            drawPath(segPath, baseFill)

            // Surface-specific micro-detail texture anchored to world coordinates (never slides!)
            when (seg.type) {
                RoadSurfaceType.KACHA_DIRT -> {
                    var kx = (sStart / 3.2f).toInt() * 3.2f
                    while (kx <= sEnd) {
                        val rx = wxToSx(kx)
                        val ry = wyToSy(engine.roadElevation(kx))
                        drawLine(Color(0x664A2B15), Offset(rx, ry - deckDepth * 0.35f), Offset(rx + 2.4f * scale, ry - deckDepth * 0.28f), (0.14f * scale).coerceAtLeast(2.2f), StrokeCap.Round)
                        drawCircle(Color(0x66C79A6D), 0.08f * scale, Offset(rx + 0.9f * scale, ry - deckDepth * 0.65f))
                        kx += 3.2f
                    }
                }
                RoadSurfaceType.BROKEN_TAR -> {
                    var bxStep = (sStart / 4.8f).toInt() * 4.8f
                    while (bxStep <= sEnd) {
                        val px = wxToSx(bxStep)
                        val py = wyToSy(engine.roadElevation(bxStep)) - deckDepth * 0.45f
                        drawOval(Color(0xAA241F1B), Offset(px, py), Size(1.35f * scale, 0.36f * scale))
                        bxStep += 4.8f
                    }
                }
                RoadSurfaceType.GHAT_COBBLE -> {
                    var cxStep = (sStart / 1.8f).toInt() * 1.8f
                    while (cxStep <= sEnd) {
                        val px = wxToSx(cxStep)
                        val py = wyToSy(engine.roadElevation(cxStep)) - deckDepth * 0.85f
                        drawLine(Color(0x44322D28), Offset(px, py), Offset(px + 0.3f * scale, py + deckDepth * 1.05f), 1.5f)
                        cxStep += 1.8f
                    }
                }
                RoadSurfaceType.GRAVEL_SWITCHBACK -> {
                    var gxStep = (sStart / 2.6f).toInt() * 2.6f
                    while (gxStep <= sEnd) {
                        val px = wxToSx(gxStep)
                        val py = wyToSy(engine.roadElevation(gxStep)) - deckDepth * 0.45f
                        drawCircle(Color(0x99A0988B), 0.09f * scale, Offset(px, py))
                        drawCircle(Color(0x773C3833), 0.06f * scale, Offset(px + 0.8f * scale, py + 0.16f * scale))
                        gxStep += 2.6f
                    }
                }
                RoadSurfaceType.FLOODED_CAUSEWAY -> {
                    var fxStep = (sStart / 4.2f).toInt() * 4.2f
                    while (fxStep <= sEnd) {
                        val px = wxToSx(fxStep)
                        val py = wyToSy(engine.roadElevation(fxStep)) - deckDepth * 0.55f + sin(state.rainClock * 4f + fxStep) * 2.2f
                        drawLine(Color(0x55CBEAF4), Offset(px, py), Offset(px + 1.8f * scale, py), 2.0f, StrokeCap.Round)
                        fxStep += 4.2f
                    }
                }
                RoadSurfaceType.BAILEY_BRIDGE -> {
                    var plX = (sStart / 1.4f).toInt() * 1.4f
                    while (plX <= sEnd) {
                        val px = wxToSx(plX)
                        val py = wyToSy(engine.roadElevation(plX)) - deckDepth * 0.92f
                        drawLine(Color(0xAA2E2118), Offset(px, py), Offset(px, py + deckDepth * 1.1f), 2.2f)
                        plX += 1.4f
                    }
                }
                RoadSurfaceType.NH_HIGHWAY -> Unit
            }
        }
    }

    // Continuous biome-matched gravel shoulder edge + weathered NH-style kilometer milestones every 100m
    drawPath(farEdgePath, biome.shoulderColor, style = Stroke((0.20f * scale).coerceAtLeast(3.0f)))
    // Subtle dark asphalt tire-wear tracks & weathered tar cracks following slope
    var tarX = (leftWorld / 14f).toInt() * 14f
    val crackPath = drawCache.crackPath
    while (tarX <= rightWorld + 14f) {
        val tsx = wxToSx(tarX)
        val tsy = wyToSy(engine.roadElevation(tarX)) - deckDepth * 0.22f
        crackPath.reset()
        crackPath.moveTo(tsx, tsy)
        crackPath.lineTo(tsx + 0.55f * scale, tsy - 0.14f * scale)
        crackPath.lineTo(tsx + 0.92f * scale, tsy + 0.10f * scale)
        drawPath(crackPath, Color(0x44121417), style = Stroke(1.3f))
        if (liveRain > 0.22f) {
            // Wet highway mirror shimmer reflecting sky light
            drawLine(
                Color(0x28DCEAF4).copy(alpha = (liveRain * 0.24f).coerceAtMost(0.28f)),
                Offset(tsx - 1.2f * scale, tsy - deckDepth * 0.35f),
                Offset(tsx + 2.4f * scale, tsy - deckDepth * 0.35f),
                (0.16f * scale).coerceAtLeast(2.2f)
            )
        }
        tarX += 14f
    }

    // Authentic Indian yellow-top white NH highway kilometer stones every 100m
    var kmX = ((leftWorld / 100f).toInt().coerceAtLeast(1)) * 100f
    while (kmX <= (rightWorld + 100f).coerceAtMost(state.config.lengthMeters - 20f)) {
        val ksX = wxToSx(kmX)
        val ksY = wyToSy(engine.roadElevation(kmX)) - deckDepth * 0.98f
        val mw = 0.72f * scale
        val mh = 1.02f * scale
        drawRect(Color(0xFFF2ECE1), Offset(ksX - mw * 0.5f, ksY - mh), Size(mw, mh))
        drawArc(Color(0xFFE5B13A), 180f, 180f, true, Offset(ksX - mw * 0.5f, ksY - mh - mw * 0.42f), Size(mw, mw * 0.84f))
        drawRect(Color(0xFF282420), Offset(ksX - mw * 0.5f, ksY - mh), Size(mw, mh), style = Stroke(1.4f))
        val remKm = ((state.config.lengthMeters - kmX).coerceAtLeast(0f) / 100f).toInt() / 10f
        drawContext.canvas.nativeCanvas.drawText(
            "${remKm}km",
            ksX,
            ksY - mh * 0.36f,
            CanvasPaintCache.monoBadgePaint.apply {
                color = 0xFF1E1A16.toInt()
                textSize = (0.24f * scale).coerceIn(8f, 13f)
            }
        )
        kmX += 100f
    }

    // Subtle continuous dashed center lane divider matching true slope curve
    var dashX = (leftWorld / 9f).toInt() * 9f
    val dPath = drawCache.dashPath
    while (dashX <= rightWorld + 9f) {
        dPath.reset()
        dPath.moveTo(wxToSx(dashX), wyToSy(engine.roadElevation(dashX)) - deckDepth * 0.45f)
        dPath.lineTo(wxToSx(dashX + 1.8f), wyToSy(engine.roadElevation(dashX + 1.8f)) - deckDepth * 0.45f)
        dPath.lineTo(wxToSx(dashX + 3.6f), wyToSy(engine.roadElevation(dashX + 3.6f)) - deckDepth * 0.45f)
        drawPath(dPath, Color(0x88DFD9C7), style = Stroke(2.2f, cap = StrokeCap.Round))
        dashX += 9f
    }

    // Grand Heritage Indian Mandi Welcome Gateway (background layer — truck drives *through* the arch!)
    val finX = state.config.lengthMeters
    if (finX in (leftWorld - 24f)..(rightWorld + 24f)) {
        val fx = wxToSx(finX)
        val fy = wyToSy(engine.roadElevation(finX))
        drawEndingGateBack(
            fx = fx,
            fy = fy,
            scale = scale,
            deckDepth = deckDepth,
            clock = state.rainClock,
            isTutorialRun = state.config.isTutorialRun,
            routeLabel = routeLabel
        )
    }

    // Natural contour-following mud ruts & rainwater puddles INSIDE the asphalt plane (ZERO floating rectangles or white lines!)
    for (i in state.hazards.indices) {
        val hz = state.hazards[i]
        if (hz.startX + hz.length >= leftWorld - 12f && hz.startX <= rightWorld + 12f) {
            drawSide25DHazard(hz, biome, engine, wxToSx, wyToSy, scale, deckDepth, state.rainClock, drawCache.hazardPath, drawCache.rutPath, drawCache.rockCache)
        }
    }

    // Haunted corridor crossing phantoms, floating lantern spirit orbs & blinking treeline eyes (zero allocations!)
    if (state.config.isHaunted && !state.config.isTutorialRun) {
        val clock = state.rainClock
        for (i in state.ghosts.indices) {
            val g = state.ghosts[i]
            if (!g.cleared && g.x in (leftWorld - 16f)..(rightWorld + 16f)) {
                drawGhostApparition(
                    g = g,
                    sx = wxToSx(g.x),
                    sy = wyToSy(engine.roadElevation(g.x)) - deckDepth * 0.2f,
                    scale = scale,
                    clock = clock
                )
            }
        }
        if (state.hauntedEyeIntensity > 0.08f) {
            var eyeX = ((leftWorld / 38f).toInt().coerceAtLeast(1)) * 38f
            while (eyeX <= rightWorld + 38f) {
                val blink = sin(clock * 1.6f + eyeX * 0.13f)
                if (blink > 0.05f) {
                    val esx = wxToSx(eyeX)
                    val esy = wyToSy(engine.roadElevation(eyeX)) - (3.4f + ((eyeX.toInt() % 3) * 0.65f)) * scale
                    val alpha = (state.hauntedEyeIntensity * blink).coerceIn(0f, 0.85f)
                    val eyeCol = if ((eyeX.toInt() / 38) % 2 == 0) Color(0xFFFFCA5A) else Color(0xFF9DF7DE)
                    drawCircle(eyeCol.copy(alpha = alpha * 0.35f), 0.18f * scale, Offset(esx - 0.14f * scale, esy))
                    drawCircle(eyeCol.copy(alpha = alpha * 0.35f), 0.18f * scale, Offset(esx + 0.14f * scale, esy))
                    drawCircle(eyeCol.copy(alpha = alpha), 0.06f * scale, Offset(esx - 0.14f * scale, esy))
                    drawCircle(eyeCol.copy(alpha = alpha), 0.06f * scale, Offset(esx + 0.14f * scale, esy))
                }
                eyeX += 38f
            }
        }
    }

    // Fallen crates grounded cleanly inside the deck
    state.crates.filter { it.fallen }.forEach { c ->
        if (c.worldX in (leftWorld - 10f)..(rightWorld + 10f)) {
            drawFallenCrate(wxToSx(c.worldX), wyToSy(c.worldY), scale, c, state.config.cargo)
        }
    }

    // Biome-matched verge grass & hillside shrub tufts anchored cleanly along the far road shoulder
    var vx = ((leftWorld / 6.5f).toInt()) * 6.5f
    while (vx <= rightWorld + 6.5f) {
        val vsx = wxToSx(vx)
        val vsy = wyToSy(engine.roadElevation(vx)) - deckDepth * 1.02f
        val seed = sin(vx * 1.37f)
        if (seed > -0.15f) {
            val tuftCol = blendColor(biome.shoulderColor, Color(0xFF2B3B22), 0.42f + (seed * 0.25f).coerceAtLeast(0f))
            val h = (0.34f + (seed + 0.15f) * 0.26f) * scale
            drawLine(tuftCol, Offset(vsx, vsy), Offset(vsx - 0.18f * scale, vsy - h), (0.08f * scale).coerceAtLeast(1.8f), StrokeCap.Round)
            drawLine(tuftCol, Offset(vsx, vsy), Offset(vsx + 0.04f * scale, vsy - h * 1.18f), (0.08f * scale).coerceAtLeast(1.8f), StrokeCap.Round)
            drawLine(tuftCol, Offset(vsx, vsy), Offset(vsx + 0.24f * scale, vsy - h * 0.85f), (0.08f * scale).coerceAtLeast(1.8f), StrokeCap.Round)
        }
        vx += 6.5f
    }

    // Tunnel back granite wall & sodium lamps (drawn BEHIND traffic, truck & smoke so vehicles stay crisp!)
    state.tunnels.forEach { tn ->
        if (tn.endX > leftWorld - 8f && tn.startX < rightWorld + 8f) {
            val sx1 = wxToSx(tn.startX).coerceAtLeast(-20f)
            val sx2 = wxToSx(tn.endX).coerceAtMost(size.width + 20f)
            val midElev = engine.roadElevation((tn.startX + tn.endX) * 0.5f)
            val ceilY = (wyToSy(midElev) - 5.65f * scale).coerceAtLeast(0f)
            val botY = (wyToSy(midElev) - deckDepth * 0.85f).coerceAtLeast(ceilY + 12f)
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF141312), Color(0xFF231F1C), Color(0xFF1A1816)), ceilY, botY),
                Offset(sx1, ceilY),
                Size((sx2 - sx1).coerceAtLeast(1f), (botY - ceilY).coerceAtLeast(1f))
            )
            // Carved stone masonry ribs lining the tunnel back wall
            var ribX = tn.startX + 10f
            while (ribX < tn.endX - 6f) {
                val rsx = wxToSx(ribX)
                if (rsx in -20f..(size.width + 20f)) {
                    drawRect(Color(0xFF2E2A26), Offset(rsx - 0.35f * scale, ceilY), Size(0.70f * scale, (botY - ceilY).coerceAtLeast(1f)))
                }
                ribX += 14f
            }
            // Flickering warm sodium lamps mounted on the upper tunnel interior wall
            var lx = tn.startX + 12f
            while (lx < tn.endX - 8f) {
                val lsx = wxToSx(lx)
                if (lsx in -20f..(size.width + 20f)) {
                    val flicker = 0.72f + sin(state.rainClock * 16f + lx) * 0.18f
                    val ly = (wyToSy(engine.roadElevation(lx)) - 5.20f * scale).coerceAtLeast(12f)
                    drawCircle(Color(0xFFFFB74D).copy(alpha = flicker * 0.16f), 2.1f * scale, Offset(lsx, ly))
                    drawCircle(Color(0xFFFFCF75).copy(alpha = flicker * 0.28f), 1.0f * scale, Offset(lsx, ly))
                    drawRect(Color(0xFFFFE082).copy(alpha = flicker), Offset(lsx - 0.42f * scale, ly - 0.08f * scale), Size(0.84f * scale, 0.16f * scale))
                }
                lx += 18f
            }
        }
    }

    // Traffic & Escort Convoy grounded cleanly on far/near lane
    state.traffic.forEach { tv ->
        if (tv.x in (leftWorld - 14f)..(rightWorld + 14f)) {
            val laneYShift = if (tv.isOncoming) -deckDepth * 0.55f else -0.10f * scale
            drawTrafficVehicle(tv, wxToSx(tv.x), wyToSy(engine.roadElevation(tv.x)) + laneYShift, scale, atan(engine.roadSlope(tv.x).toDouble()).toFloat(), state.rainClock)
        }
    }
    if (state.config.escortConvoyEnabled) {
        drawEscortConvoyVan(wxToSx(state.escortX), wyToSy(engine.roadElevation(state.escortX)) - 0.08f * scale, scale * 0.92f, atan(engine.roadSlope(state.escortX).toDouble()).toFloat(), state.wheelAngle * 1.15f, state.escortHornFlash, state.headlampOn)
    }

    // Wet asphalt headlamp & tail/brake-light mirror reflections beneath the truck rig
    // (layered translucent ovals eliminate per-frame radialGradient shader allocations)
    if (liveRain > 0.20f) {
        val wetAlpha = ((liveRain - 0.15f) * 0.55f).coerceIn(0f, 0.42f)
        val truckBaseX = wxToSx(state.truckX)
        val truckBaseY = wyToSy(engine.roadElevation(state.truckX)) - deckDepth * 0.18f
        val isBrakingNow = state.brakePressed || (state.retarderOn && state.speedKmh > 12f)
        val tailCol = if (isBrakingNow) Color(0xFFFF3D32) else Color(0xFFD94A38)
        val tailA = wetAlpha * (if (isBrakingNow) 0.52f else 0.28f)
        drawOval(
            color = tailCol.copy(alpha = tailA * 0.48f),
            topLeft = Offset(truckBaseX - 6.2f * scale, truckBaseY - 0.55f * scale),
            size = Size(5.2f * scale, 1.1f * scale)
        )
        drawOval(
            color = tailCol.copy(alpha = tailA),
            topLeft = Offset(truckBaseX - 4.9f * scale, truckBaseY - 0.34f * scale),
            size = Size(2.6f * scale, 0.68f * scale)
        )
        if (state.headlampOn) {
            val headA = wetAlpha * 0.38f
            drawOval(
                color = Color(0xFFFFE59E).copy(alpha = headA * 0.45f),
                topLeft = Offset(truckBaseX + 1.6f * scale, truckBaseY - 0.75f * scale),
                size = Size(8.4f * scale, 1.5f * scale)
            )
            drawOval(
                color = Color(0xFFFFF0C2).copy(alpha = headA),
                topLeft = Offset(truckBaseX + 2.6f * scale, truckBaseY - 0.44f * scale),
                size = Size(5.2f * scale, 0.88f * scale)
            )
        }
    }

    // Player Metallic 2D Indian Lorry with live sub-stepped multi-link suspension & torsion bar!
    drawIndianTruckRig(
        centerX = wxToSx(state.truckX),
        centerY = wyToSy(state.truckY),
        scale = scale,
        truck = state.config.truck,
        angleRad = state.angle,
        wheelCompressions = state.wheelCompression,
        wheelAngle = state.wheelAngle,
        garlandSwingRad = state.garlandSwing,
        paint = paint,
        cargo = state.config.cargo,
        crates = state.crates,
        strapIntegrity = state.strapIntegrity,
        garlandEnabled = state.config.garlandEnabled,
        lotusTrimEnabled = state.config.lotusTrimEnabled,
        headlampOn = state.headlampOn,
        hornLevel = state.config.upgrades["straps"] ?: 1,
        hornWave = state.hornWave,
        braking = state.brakePressed || (state.retarderOn && state.speedKmh > 12f),
        wiperPhase = state.rainClock,
        rainIntensity = liveRain,
        brakeTemp = state.brakeTemp,
        rustLevel = state.rustLevel,
        tireHealth = state.tireHealth,
        wipersOn = state.wipersOn,
        leafDeflections = state.leafDeflections,
        leftLeafDeflections = state.leftLeafDeflections,
        rightLeafDeflections = state.rightLeafDeflections,
        shackleAngles = state.shackleAngles,
        shockExtensions = state.shockExtensions,
        bodyRollRad = state.bodyRollRad,
        torsionBarStress = state.torsionBarStress,
        antiSquatDiveRad = state.antiSquatDiveRad,
        slogan = state.config.slogan,
        hullHealth = state.hullHealth,
        driverHealth = state.driverHealth,
        cargoTireSquish = state.cargoTireSquish
    )

    // Physical Foreground Toll Plaza Boom Barrier, Stop Bar & Flashing Beacon (drawn IN FRONT of the truck nose!)
    state.pitStops.forEach { ps ->
        if (ps.type == PitStopType.TOLL_NAKA && ps.x in (leftWorld - 20f)..(rightWorld + 20f)) {
            drawTollForegroundBarrier(
                ps = ps,
                sx = wxToSx(ps.x),
                sy = wyToSy(engine.roadElevation(ps.x)) - deckDepth * 0.14f,
                scale = scale,
                clock = state.rainClock
            )
        }
    }

    // Foreground Heritage Ending Gate Pillar, Checkered Flag Mast & Celebratory Petal Shower (drawn IN FRONT of truck!)
    if (finX in (leftWorld - 24f)..(rightWorld + 24f)) {
        drawEndingGateForeground(
            fx = wxToSx(finX),
            fy = wyToSy(engine.roadElevation(finX)),
            scale = scale,
            deckDepth = deckDepth,
            clock = state.rainClock,
            truckNearFinish = state.truckX >= finX - 65f || state.phase == RunPhase.DELIVERED
        )
    }

    // Billowing dark engine damage smoke under heavy chassis damage (clamped strictly under tunnel roofs!)
    if (state.hullHealth < 0.60f && highParticles) {
        val sev = ((0.60f - state.hullHealth) / 0.60f).coerceIn(0.2f, 1f)
        val hoodWorldX = state.truckX + state.config.truck.bedStartOffset + state.config.truck.bedLength + state.config.truck.cabLength * 0.78f
        val hoodElev = engine.roadElevation(hoodWorldX)
        val inTunnelSmoke = state.tunnels.any { hoodWorldX in (it.startX - 0.8f)..(it.endX + 0.8f) }
        val hoodX = wxToSx(hoodWorldX)
        val hoodY = wyToSy(state.truckY) - 0.50f * scale
        val maxCeilSy = wyToSy(hoodElev + 4.85f)
        for (i in 0..4) {
            val cycle = ((state.rainClock * 1.4f + i * 0.22f) % 1f)
            val smCol = if (state.hullHealth < 0.25f && i % 2 == 0) Color(0xFF1D1816) else Color(0xFF52565B)
            val r = (0.22f + cycle * 0.56f) * scale
            val rawSmY = hoodY - cycle * 1.85f * scale
            val smY = if (inTunnelSmoke) rawSmY.coerceAtLeast(maxCeilSy + r * 0.4f) else rawSmY
            val smX = hoodX - cycle * (if (inTunnelSmoke) 2.9f else 1.8f) * scale
            drawCircle(
                smCol.copy(alpha = (1f - cycle) * 0.52f * sev),
                r,
                Offset(smX, smY)
            )
        }
    }

    // World Particles (clipped cleanly under tunnel ceiling slab)
    if (highParticles) {
        val particles = state.particles
        val tunnels = state.tunnels
        for (i in particles.indices) {
            val p = particles[i]
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val col = when (p.kind) {
                ParticleKind.EXHAUST -> blendColor(Color(0xFF6C6F73), Color(0xFF161618), state.sootIntensity).copy(alpha = alpha * (0.45f + state.sootIntensity * 0.35f))
                ParticleKind.MUD -> Color(0xFF4A311F).copy(alpha = alpha * 0.85f)
                ParticleKind.WATER -> Color(0xFF9EBAC6).copy(alpha = alpha * 0.62f)
                ParticleKind.DUST -> Color(0xFFCBB18A).copy(alpha = alpha * 0.50f)
                ParticleKind.MARIGOLD -> Color(0xFFF2A42A).copy(alpha = alpha)
                ParticleKind.STEAM -> Color(0xFFF5F2EC).copy(alpha = alpha * 0.72f)
                ParticleKind.SPARK -> Color(0xFFFFD54F).copy(alpha = alpha)
            }
            val safeY = if ((p.kind == ParticleKind.EXHAUST || p.kind == ParticleKind.STEAM) && isInsideTunnelFast(tunnels, p.x, 0.5f)) {
                p.y.coerceAtMost((5.15f - p.size).coerceAtLeast(3.8f))
            } else {
                p.y
            }
            drawCircle(col, p.size * scale, Offset(wxToSx(p.x), wyToSy(engine.roadElevation(p.x) + safeY)))
        }
    }

    // Continuous smooth foreground curb rail reusing pre-sampled terrain buffer!
    val nearLipPath = drawCache.nearLipPath
    nearLipPath.reset()
    for (i in 0 until sampleCount) {
        val sx = sxBuf[i]
        val sy = syBuf[i] + 0.36f * scale
        if (i == 0) nearLipPath.moveTo(sx, sy) else nearLipPath.lineTo(sx, sy)
    }
    drawPath(nearLipPath, Color(0xFF3E4246), style = Stroke((0.18f * scale).coerceAtLeast(3.5f)))
    drawPath(nearLipPath, Color(0x99C8A03E), style = Stroke((0.055f * scale).coerceAtLeast(1.4f)))
    var postX = (leftWorld / 11f).toInt() * 11f
    while (postX <= rightWorld + 11f) {
        val psx = wxToSx(postX)
        val psy = wyToSy(engine.roadElevation(postX)) + 0.36f * scale
        drawLine(Color(0xFF474E56), Offset(psx, psy), Offset(psx, psy - 0.34f * scale), 2.4f)
        drawCircle(Color(0xFFE5B13A), 2.2f, Offset(psx, psy - 0.32f * scale))
        postX += 11f
    }

    // Deep Mountain Tunnel concrete mountain roof slab, sodium ceiling lamps & portal arch beams!
    state.tunnels.forEach { tn ->
        if (tn.endX > leftWorld - 8f && tn.startX < rightWorld + 8f) {
            val sx1 = wxToSx(tn.startX).coerceAtLeast(-20f)
            val sx2 = wxToSx(tn.endX).coerceAtMost(size.width + 20f)
            val midElev = engine.roadElevation((tn.startX + tn.endX) * 0.5f)
            val ceilSoffitY = (wyToSy(midElev) - 5.65f * scale).coerceAtLeast(0f)
            val botY = (wyToSy(midElev) - deckDepth * 0.85f).coerceAtLeast(ceilSoffitY + 12f)
            // Solid mountain rock overburden strictly above ceiling soffit
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF28231E), Color(0xFF1A1714)), 0f, ceilSoffitY.coerceAtLeast(1f)),
                Offset(sx1, 0f),
                Size((sx2 - sx1).coerceAtLeast(1f), ceilSoffitY.coerceAtLeast(1f))
            )
            // Thick concrete tunnel soffit beam with subtle underside highlight
            drawRect(Color(0xFF46403A), Offset(sx1, (ceilSoffitY - 0.72f * scale).coerceAtLeast(0f)), Size((sx2 - sx1).coerceAtLeast(1f), 0.72f * scale))
            drawLine(Color(0x66A89D8E), Offset(sx1, ceilSoffitY), Offset(sx2, ceilSoffitY), 2.2f)
            // Warm recessed sodium vapor lamps glowing softly down into the tunnel bore
            var lampX = ((tn.startX + 10f) / 18f).toInt() * 18f
            while (lampX < tn.endX - 6f) {
                if (lampX in (leftWorld - 8f)..(rightWorld + 8f)) {
                    val lsx = wxToSx(lampX)
                    val lGlow = 0.24f + sin(state.rainClock * 2.5f + lampX) * 0.03f
                    drawCircle(Color(0xFFFFCF75).copy(alpha = lGlow * 0.45f), 2.5f * scale, Offset(lsx, ceilSoffitY + 0.1f * scale))
                    drawCircle(Color(0xFFFFE2A0).copy(alpha = lGlow * 0.72f), 1.25f * scale, Offset(lsx, ceilSoffitY + 0.1f * scale))
                    drawRect(Color(0xFFFFF2C2), Offset(lsx - 0.34f * scale, ceilSoffitY - 0.04f * scale), Size(0.68f * scale, 0.12f * scale))
                }
                lampX += 18f
            }
            // Left & right portal wing pillars with striped height-clearance warning gantry
            for (pillarIdx in 0..1) {
                val pxT = wxToSx(if (pillarIdx == 0) tn.startX else tn.endX)
                if (pxT in -40f..(size.width + 40f)) {
                    drawRect(Color(0xFF5A5047), Offset(pxT - 0.45f * scale, (ceilSoffitY - 1.2f * scale).coerceAtLeast(0f)), Size(0.90f * scale, (botY - ceilSoffitY + 1.2f * scale).coerceAtLeast(2f)))
                    for (st in 0..3) {
                        drawRect(
                            if (st % 2 == 0) Color(0xFFE5B13A) else Color(0xFF1A1C1E),
                            Offset(pxT - 0.45f * scale + st * 0.225f * scale, (ceilSoffitY - 0.38f * scale).coerceAtLeast(0f)),
                            Size(0.225f * scale, 0.30f * scale)
                        )
                    }
                }
            }
        }
    }

    // Forward High-Beam / Fog Light Cone boosted by Lamps upgrade!
    val lampsLvl = state.config.upgrades["lamps"] ?: 1
    if (state.headlightMode != HeadlightMode.OFF && state.hullHealth > 0.14f) {
        val isFogHigh = state.headlightMode == HeadlightMode.HIGH_FOG
        val noseX = wxToSx(state.truckX) + state.config.truck.cabLength * 0.9f * scale
        val noseY = wyToSy(state.truckY) - 0.15f * scale
        val beamLen = ((if (isFogHigh) 16.5f else 9.5f) + (lampsLvl - 1) * 2.4f) * scale
        val spreadH = (if (isFogHigh) 3.4f else 1.8f) * scale
        val beamCol = if (isFogHigh) Color(0xFFFFDF8E) else Color(0xFFFFF4D2)
        val beamAlpha = if (isFogHigh) (0.36f + tunnelDark * 0.24f) else (0.20f + tunnelDark * 0.16f)
        val cone = drawCache.conePath
        cone.reset()
        cone.moveTo(noseX, noseY - 0.3f * scale)
        cone.lineTo(noseX + beamLen, noseY - spreadH)
        cone.lineTo(noseX + beamLen, noseY + spreadH * 0.65f)
        cone.lineTo(noseX, noseY + 0.35f * scale)
        cone.close()
        drawPath(cone, Brush.horizontalGradient(listOf(beamCol.copy(alpha = beamAlpha), Color.Transparent), startX = noseX, endX = noseX + beamLen))
    }

    // Dynamic Weather Engine: Crisp tuned particle counts for silky 60 FPS!
    if (liveRain > 0.04f) {
        val count = ((if (highParticles) 28 else 16) + liveRain * 38).toInt()
        val tilt = 14f + (state.speedKmh * 0.36f) + liveWind * 2.1f
        val len = 18f + liveRain * 24f
        val rainCol = Color(0xFFD8E6EE).copy(alpha = 0.18f + liveRain * 0.24f)
        for (i in 0 until count) {
            val x = ((((i * 0.1371f) - state.rainClock * (0.30f + liveWind * 0.025f)) % 1f) + 1f) % 1f * (size.width + 100f) - 50f
            val y = (((i * 0.3193f) + state.rainClock * (1.42f + liveRain * 0.35f)) % 1f) * size.height
            drawLine(rainCol, Offset(x, y), Offset(x - tilt, y + len), 1.5f)
        }
        if (!state.wipersOn) {
            drawRect(Color(0xFF96ACB8).copy(alpha = liveRain * 0.16f))
        }
    }
    if (liveHail > 0.05f) {
        val count = ((if (highParticles) 18 else 10) + liveHail * 20).toInt()
        val hLineCol = Color(0xFFEAF6FF).copy(alpha = 0.65f)
        val hDotCol = Color.White.copy(alpha = 0.85f)
        for (i in 0 until count) {
            val x = ((((i * 0.2173f) - state.rainClock * (0.45f + liveWind * 0.03f)) % 1f) + 1f) % 1f * size.width
            val y = (((i * 0.3571f) + state.rainClock * 1.95f) % 1f) * size.height
            drawLine(hLineCol, Offset(x, y), Offset(x - 10f - liveWind * 1.2f, y + 14f), 2.8f)
            drawCircle(hDotCol, 2.6f, Offset(x, y))
        }
    }
    if (liveSnow > 0.04f) {
        val count = ((if (highParticles) 24 else 14) + liveSnow * 28).toInt()
        for (i in 0 until count) {
            val sway = sin(state.rainClock * 2.1f + i) * (16f + liveWind * 1.6f)
            val x = (((((i * 0.1937f) - state.rainClock * (0.12f + liveWind * 0.02f)) % 1f) + 1f) % 1f) * size.width + sway
            val y = (((i * 0.2813f) + state.rainClock * (0.36f + liveSnow * 0.22f)) % 1f) * size.height
            drawCircle(Color(0xFFF3F7FA).copy(alpha = 0.45f + (i % 3) * 0.18f), 2.2f + (i % 3) * 1.6f, Offset(x, y))
        }
        drawRect(Color(0xFFD8E6F0).copy(alpha = liveSnow * 0.14f))
    }
    if (liveDust > 0.05f) {
        drawRect(Color(0xFFB5824A).copy(alpha = (liveDust * 0.30f).coerceAtMost(0.36f)))
        val bands = ((if (highParticles) 10 else 6) + liveDust * 10).toInt()
        val dustCol = Color(0xFFD9B07D).copy(alpha = (0.14f + liveDust * 0.22f))
        for (i in 0 until bands) {
            val y = (((i * 0.173f) + sin(state.rainClock * 0.8f + i) * 0.04f) % 1f + 1f) % 1f * size.height
            val x = ((((i * 0.291f) - state.rainClock * (0.55f + liveWind * 0.04f)) % 1f) + 1f) % 1f * (size.width + 240f) - 120f
            drawLine(
                dustCol,
                Offset(x, y),
                Offset(x + 95f + (i % 4) * 38f, y + sin(state.rainClock + i) * 6f),
                (2.2f + (i % 3) * 1.6f)
            )
        }
    }
    if (liveWind > 8.5f) {
        for (i in 0..7) {
            val wy = (0.14f + i * 0.085f) * size.height
            val wx = ((((i * 0.37f) - state.rainClock * (0.9f + liveWind * 0.05f)) % 1f) + 1f) % 1f * (size.width + 200f) - 100f
            drawLine(Color(0x36FFFFFF), Offset(wx, wy), Offset(wx + 75f + liveWind * 3.5f, wy + 2f), 1.4f)
        }
    }
    // Tunnel darkness overlay (dramatically reduced by HIGH_FOG beam + Lamps upgrade!)
    if (tunnelDark > 0.04f) {
        val reliefBase = when (state.headlightMode) {
            HeadlightMode.HIGH_FOG -> 0.54f
            HeadlightMode.LOW -> 0.28f
            HeadlightMode.OFF -> 0.0f
        }
        val relief = (reliefBase + (lampsLvl - 1) * 0.06f).coerceAtMost(0.72f)
        drawRect(Color(0xFF060709).copy(alpha = (tunnelDark * (0.76f - relief)).coerceIn(0f, 0.76f)))
    }
    if (state.driverFocus < 0.48f) {
        val fAlpha = ((0.48f - state.driverFocus) / 0.23f).coerceIn(0f, 1f)
        val blink = (sin(state.elapsedTime * 2.1f) * 0.5f + 0.5f) * 0.32f + 0.14f
        drawRect(Color(0xFF0A0C0F).copy(alpha = fAlpha * blink))
    }
    if (state.hullHealth < 0.72f) {
        val sev = ((0.72f - state.hullHealth) / 0.72f).coerceIn(0f, 1f)
        val a = (0.26f + sev * 0.5f).coerceIn(0f, 0.78f)
        val ox = size.width * 0.18f
        val oy = size.height * 0.26f
        val crackCol = Color(0xFFEAF3F7).copy(alpha = a)
        for (i in WINDSHIELD_CRACK_FRACS.indices) {
            val pt = WINDSHIELD_CRACK_FRACS[i]
            drawLine(crackCol, Offset(ox, oy), Offset(size.width * pt.x, size.height * pt.y), 1.6f)
        }
        drawCircle(crackCol.copy(alpha = a * 0.7f), 14f + sev * 18f, Offset(ox, oy), style = Stroke(1.2f))
    }
    if (state.hauntedFlicker > 0.04f) {
        // Periodic cursed headlamp / cab darkness flicker (dramatically softened by FOG+ high beam!)
        drawRect(Color(0xFF070A0F).copy(alpha = (state.hauntedFlicker * 0.56f).coerceIn(0f, 0.58f)))
    }
    if (state.lastImpactFlash > 0.05f) {
        drawRect(HazardRed.copy(alpha = state.lastImpactFlash * 0.36f), style = Stroke(24f))
    }
    }
}

private fun DrawScope.drawSide25DHazard(
    hz: RoadHazard,
    biome: BiomeStyle,
    engine: GhatPhysicsEngine,
    wxToSx: (Float) -> Float,
    wyToSy: (Float) -> Float,
    scale: Float,
    deckDepth: Float,
    clock: Float,
    path: Path,
    rut: Path,
    rockCache: com.example.ui.components.RockDrawCache
) {
    when (hz.type) {
        HazardType.MUD_PIT -> {
            // Contour-following organic brown mud patch sitting flush inside asphalt deck (NO flat boxes/circles!)
            path.reset()
            val steps = 8
            for (i in 0..steps) {
                val wx = hz.startX + (hz.length * i / steps)
                val sx = wxToSx(wx)
                val sy = wyToSy(engine.roadElevation(wx)) - deckDepth * 0.52f
                if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            for (i in steps downTo 0) {
                val wx = hz.startX + (hz.length * i / steps)
                val sx = wxToSx(wx)
                val sy = wyToSy(engine.roadElevation(wx)) + 0.20f * scale
                path.lineTo(sx, sy)
            }
            path.close()
            drawPath(path, Color(0xCC4A321F))
            // Subtle darker tire rut streak
            rut.reset()
            for (i in 0..steps) {
                val wx = hz.startX + (hz.length * i / steps)
                val sx = wxToSx(wx)
                val sy = wyToSy(engine.roadElevation(wx)) - deckDepth * 0.18f
                if (i == 0) rut.moveTo(sx, sy) else rut.lineTo(sx, sy)
            }
            drawPath(rut, Color(0xAA2B1B10), style = Stroke(0.18f * scale))
        }
        HazardType.FLOOD_DIP -> {
            // Realistic dark slate-blue shallow rainwater puddle following road slope (NO white bar!)
            path.reset()
            val steps = 8
            for (i in 0..steps) {
                val wx = hz.startX + (hz.length * i / steps)
                val sx = wxToSx(wx)
                val sy = wyToSy(engine.roadElevation(wx)) - deckDepth * 0.65f
                if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            for (i in steps downTo 0) {
                val wx = hz.startX + (hz.length * i / steps)
                val sx = wxToSx(wx)
                val sy = wyToSy(engine.roadElevation(wx)) + 0.24f * scale
                path.lineTo(sx, sy)
            }
            path.close()
            drawPath(path, Color(0x8A28454F))
        }
        HazardType.ROCKFALL -> {
            val stonePalette = com.example.ui.components.stonePaletteForBiome(biome)
            val rockCount = 5
            for (i in 0..rockCount) {
                val frac = i / rockCount.toFloat()
                val wx = hz.startX + hz.length * frac
                val rx = wxToSx(wx)
                val ry = wyToSy(engine.roadElevation(wx)) - deckDepth * 0.14f
                val r = (0.28f + ((i * 7 + hz.id * 3) % 4) * 0.11f) * scale
                drawRealisticBoulder(
                    cache = rockCache,
                    cx = rx,
                    groundY = ry,
                    radius = r,
                    seed = hz.id * 31 + i * 17,
                    palette = stonePalette
                )
            }
        }
        HazardType.CROSSING_HERD -> {
            // Regional Indian fauna that physically trot onto the far shoulder when honked — NEVER vanish!
            val baseX = wxToSx(hz.startX)
            val baseY = wyToSy(engine.roadElevation(hz.startX)) - 0.10f * scale
            val secondX = wxToSx(hz.startX + 2.35f)
            val secondY = wyToSy(engine.roadElevation(hz.startX + 2.35f)) - 0.10f * scale
            val thirdX = wxToSx(hz.startX + 4.1f)
            val thirdY = wyToSy(engine.roadElevation(hz.startX + 4.1f)) - 0.08f * scale
            drawRegionalIndianHerd(
                biome = biome,
                baseX = baseX,
                baseY = baseY,
                secondX = secondX,
                secondY = secondY,
                thirdX = thirdX,
                thirdY = thirdY,
                scale = scale,
                clearProgress = hz.clearProgress,
                clock = clock
            )
        }
    }
}

private fun DrawScope.drawGhostApparition(
    g: GhostApparition,
    sx: Float,
    sy: Float,
    scale: Float,
    clock: Float
) {
    val floatY = sin(clock * 2.4f + g.alphaPhase) * 0.28f * scale
    val alpha = (0.42f + sin(clock * 3.1f + g.alphaPhase) * 0.20f).coerceIn(0.18f, 0.68f)
    when (g.kind) {
        1 -> {
            // Floating spectral lantern spirit orb drifting across the ghat
            val oy = sy - 2.35f * scale + floatY
            drawCircle(Color(0xFF7CE8CA).copy(alpha = alpha * 0.28f), 1.15f * scale, Offset(sx, oy))
            drawCircle(Color(0xFFB5FFEE).copy(alpha = alpha * 0.55f), 0.52f * scale, Offset(sx, oy))
            drawCircle(Color(0xFFF2FFF9).copy(alpha = alpha + 0.18f), 0.18f * scale, Offset(sx, oy))
        }
        else -> {
            // Shrouded pale highway silhouette crossing in the mist (layered shapes — zero radialGradient!)
            val baseY = sy - 0.15f * scale + floatY * 0.5f
            val robeCol = if (g.kind == 0) Color(0xFFD8E6EE) else Color(0xFFBDE6DD)
            drawOval(robeCol.copy(alpha = alpha * 0.22f), Offset(sx - 0.85f * scale, baseY - 3.05f * scale), Size(1.7f * scale, 3.2f * scale))
            drawOval(robeCol.copy(alpha = alpha * 0.70f), Offset(sx - 0.42f * scale, baseY - 2.15f * scale), Size(0.84f * scale, 2.05f * scale))
            drawCircle(robeCol.copy(alpha = alpha * 0.82f), 0.34f * scale, Offset(sx, baseY - 2.42f * scale))
            // Hollow staring eyes
            drawCircle(Color(0xFF0A1216).copy(alpha = alpha), 0.065f * scale, Offset(sx - 0.11f * scale, baseY - 2.45f * scale))
            drawCircle(Color(0xFF0A1216).copy(alpha = alpha), 0.065f * scale, Offset(sx + 0.11f * scale, baseY - 2.45f * scale))
        }
    }
}

@Composable
private fun DeliveryModal(
    result: DeliveryResult,
    chapterId: Int?,
    isTutorialRun: Boolean,
    onNextChapter: () -> Unit,
    onGarage: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit
) {
    val isFinale = chapterId != null && chapterId >= GameCatalog.chapters.size
    val headerTitle = when {
        isTutorialRun -> "TRAINING COMPLETE!"
        isFinale -> "TWENTY PASSES CONQUERED!"
        else -> "MANDI REACHED!"
    }
    val headerSub = when {
        isTutorialRun -> "You mastered all 12 voice-guided controls • +₹1000 Rookie Permit Bonus"
        isFinale -> "All ${GameCatalog.chapters.size} Indian ghats complete • ${result.cratesDelivered}/${result.totalCrates} crates intact"
        else -> "Delivered ${result.cratesDelivered}/${result.totalCrates} physical crates • ${result.timeSeconds.toInt()}s run"
    }
    OverlayModalCard(headerTitle, headerSub) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Icon(Icons.Filled.Star, null, tint = if (i < result.stars) GoldenMarigoldBright else Color(0x44FFFFFF), modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        if (result.storyClosing.isNotBlank()) {
            Text(
                text = "\"${result.storyClosing}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = GoldenMarigoldBright,
                fontSize = 10.5.sp,
                modifier = Modifier.fillMaxWidth(0.90f).padding(vertical = 2.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .height(146.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PayoutLine("Base Fare", "₹${result.baseFare}")
            PayoutLine("Crates Bonus (${result.cratesDelivered}/${result.totalCrates})", "+₹${result.cratesBonus}")
            if (result.missionSummary.isNotBlank()) {
                PayoutLine(
                    if (result.missionPassed) "Mission ✓ (${result.missionSummary})" else "Mission (${result.missionSummary})",
                    if (result.missionBonus > 0) "+₹${result.missionBonus}" else "₹0",
                    if (result.missionPassed) SuccessJade else SandstoneMist
                )
            }
            if (result.weatherBonus > 0) PayoutLine("Weather Hazard Bonus", "+₹${result.weatherBonus}")
            if (result.fleetBonus > 0) PayoutLine("Fleet & Slogan Bonus", "+₹${result.fleetBonus}")
            if (result.courtesyBonus > 0) PayoutLine("Horn Courtesy (${result.herdsOrTrafficCleared}x)", "+₹${result.courtesyBonus}")
            if (result.hauntedBonus > 0) PayoutLine("Bravery (Phantoms Cleared)", "+₹${result.hauntedBonus}", Color(0xFF9DF7DE))
            if (result.rivalBonus > 0) PayoutLine("Clean Run (Zero Crash)", "+₹${result.rivalBonus}", SuccessJade)
            if (result.wearDeduction > 0) PayoutLine("Wear & Maintenance Bill", "-₹${result.wearDeduction}", HazardRed)
            if (result.insuranceDeduction > 0) PayoutLine("Cargo Loss Insurance", "-₹${result.insuranceDeduction}", HazardRed)
            if (result.tollFines > 0) PayoutLine("RTO Toll Evasion Fine", "-₹${result.tollFines}", HazardRed)
            Box(Modifier.fillMaxWidth().height(1.dp).background(TarnishedBrass))
            PayoutLine("DELIVERY PAYOUT", "₹${result.totalEarned}", GoldenMarigoldBright)
            if (result.dieselPaid > 0 || result.chaiPaid > 0 || result.tollPaid > 0 || result.repairPaid > 0) {
                PayoutLine(
                    "Paid en route (Fuel ₹${result.dieselPaid} • Chai ₹${result.chaiPaid} • Toll ₹${result.tollPaid} • Fix ₹${result.repairPaid})",
                    "NET ₹${result.netProfit}",
                    if (result.netProfit >= 0) SuccessJade else HazardRed
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (chapterId != null && chapterId < GameCatalog.chapters.size) {
                Button(onClick = onNextChapter, colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk), modifier = Modifier.height(48.dp)) {
                    Text("NEXT CHAPTER")
                }
            }
            Button(onClick = onGarage, colors = ButtonDefaults.buttonColors(containerColor = SuccessJade, contentColor = SandstoneDusk), modifier = Modifier.height(48.dp)) {
                Text("FLEET")
            }
            OutlinedButton(onClick = onReplay, modifier = Modifier.height(48.dp)) { Text("REPLAY", color = ParchmentCream) }
            OutlinedButton(onClick = onHome, modifier = Modifier.height(48.dp)) { Text("HUB", color = ParchmentCream) }
        }
    }
}

@Composable
private fun PayoutLine(label: String, value: String, color: Color = ParchmentCream) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
        Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = color, fontSize = 11.sp)
    }
}

@Composable
private fun OverlayModalCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB00B0E12)), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.width(540.dp).background(CastIronGlass, RoundedCornerShape(22.dp)).border(1.5.dp, GoldenMarigold, RoundedCornerShape(22.dp)).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = GoldenMarigoldBright, letterSpacing = 2.sp)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

private fun blendColor(a: Color, b: Color, tRaw: Float): Color {
    val t = tRaw.coerceIn(0f, 1f)
    return Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)
}
