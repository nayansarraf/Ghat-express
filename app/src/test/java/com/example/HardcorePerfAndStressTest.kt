package com.example

import android.speech.tts.Voice
import com.example.audio.DieselEngineSynthesizer
import com.example.audio.TutorialSpeaker
import com.example.game.BiomeStyle
import com.example.game.CargoType
import com.example.game.ChapterDefinition
import com.example.game.DriveConfig
import com.example.game.DriveState
import com.example.game.GameCatalog
import com.example.game.GearMode
import com.example.game.GhatPhysicsEngine
import com.example.game.HazardType
import com.example.game.HeadlightMode
import com.example.game.PitStopType
import com.example.game.RunPhase
import com.example.game.TerrainProfile
import com.example.game.TruckSpec
import com.example.game.WeatherPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * EXTREME hardcore performance, 60 FPS frame-budget, memory/particle-bound,
 * action-spam fuzzing, full-fleet matrix, and continuous audio stress suite.
 */
class HardcorePerfAndStressTest {

    private fun buildConfig(
        ch: ChapterDefinition,
        truck: TruckSpec,
        upgrades: Map<String, Int> = emptyMap()
    ): DriveConfig = DriveConfig(
        chapterId = ch.id,
        title = ch.title,
        region = ch.region,
        lengthMeters = ch.lengthMeters,
        basePayout = ch.basePayout,
        truck = truck,
        biome = ch.biome,
        weather = ch.weather,
        cargo = ch.cargo,
        seed = ch.seed,
        mudCount = ch.mudCount,
        floodCount = ch.floodCount,
        herdCount = ch.herdCount,
        rockfallCount = ch.rockfallCount,
        trafficCount = ch.trafficCount,
        hasTollNaka = ch.hasTollNaka,
        bridgeStartFraction = ch.bridgeStartFraction,
        bridgeEndFraction = ch.bridgeEndFraction,
        coDriverIntro = ch.coDriverNote,
        upgrades = upgrades,
        paintId = "terracotta",
        slogan = "HORN OK PLEASE",
        garlandEnabled = true,
        lotusTrimEnabled = true,
        escortConvoyEnabled = false,
        missionType = ch.missionType,
        missionObjectiveLabel = ch.missionObjectiveLabel,
        missionTimeLimitSec = ch.missionTimeLimitSec,
        missionTargetInt = ch.missionTargetInt,
        missionMinPct = ch.missionMinPct,
        storyClosing = ch.storyClosing,
        terrainProfile = ch.terrainProfile,
        isHaunted = ch.isHaunted
    )

    private fun DriveState.assertSane(label: String) {
        assertTrue("$label truckX finite", truckX.isFinite())
        assertTrue("$label truckY finite", truckY.isFinite())
        assertTrue("$label vx finite", vx.isFinite())
        assertTrue("$label vy finite", vy.isFinite())
        assertTrue("$label angle finite", angle.isFinite())
        assertTrue("$label angVel finite", angVel.isFinite())
        assertTrue("$label bodyRollRad finite", bodyRollRad.isFinite())
        assertTrue("$label wheelAngle finite", wheelAngle.isFinite())
        assertTrue("$label fuel in 0..1 ($fuel)", fuel.isFinite() && fuel in 0f..1.001f)
        assertTrue("$label coolantTempC sane ($coolantTempC)", coolantTempC.isFinite() && coolantTempC in 0f..220f)
        assertTrue("$label coolantHeat in 0..1 ($coolantHeat)", coolantHeat.isFinite() && coolantHeat in 0f..1.001f)
        assertTrue("$label hullHealth in 0..1 ($hullHealth)", hullHealth.isFinite() && hullHealth in 0f..1.001f)
        assertTrue("$label driverHealth in 0..1 ($driverHealth)", driverHealth.isFinite() && driverHealth in 0f..1.001f)
        assertTrue("$label tireHealth in 0..1 ($tireHealth)", tireHealth.isFinite() && tireHealth in 0f..1.001f)
        assertTrue("$label engineOilHealth in 0..1 ($engineOilHealth)", engineOilHealth.isFinite() && engineOilHealth in 0f..1.001f)
        assertTrue("$label driverFocus in 0..1 ($driverFocus)", driverFocus.isFinite() && driverFocus in 0f..1.001f)
        assertTrue("$label hauntedFlicker in 0..1 ($hauntedFlicker)", hauntedFlicker.isFinite() && hauntedFlicker in 0f..1.001f)
        assertTrue("$label hauntedEyeIntensity finite", hauntedEyeIntensity.isFinite())
        assertTrue("$label liveRain in 0..1", liveRain.isFinite() && liveRain in 0f..1.001f)
        assertTrue("$label liveFog in 0..1", liveFog.isFinite() && liveFog in 0f..1.001f)
        assertTrue("$label liveHail in 0..1", liveHail.isFinite() && liveHail in 0f..1.001f)
        assertTrue("$label liveDust in 0..1", liveDust.isFinite() && liveDust in 0f..1.001f)
        assertTrue("$label liveWindGustMs finite", liveWindGustMs.isFinite())
        assertTrue("$label particles bounded (${particles.size})", particles.size <= 72)
        assertTrue("$label leafDeflections finite", leafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$label shackleAngles finite", shackleAngles.all { it.isFinite() })
    }

    @Test
    fun `BENCHMARK 60 FPS physics budget on heaviest haunted Chapter 20 stays far below 16_6ms`() {
        val ch20 = GameCatalog.chapters.last()
        val flagship = GameCatalog.trucks.last()
        val cfg = buildConfig(ch20, flagship, mapOf("engine" to 4, "suspension" to 4, "brakes" to 4, "tanks" to 4))
        val engine = GhatPhysicsEngine(cfg)
        var state = engine.initialState().copy(
            throttlePressed = true,
            headlightMode = HeadlightMode.HIGH_FOG,
            gearMode = GearMode.HIGH
        )

        // Warm up JIT for 600 ticks so benchmark measures steady-state gameplay
        repeat(600) {
            state = engine.step(state, 1f / 60f)
            if (state.phase != RunPhase.RUNNING) {
                state = engine.towUpright(state).copy(phase = RunPhase.RUNNING, fuel = 1f, coolantTempC = 82f)
            }
        }

        val sampleCount = 6_000
        val timingsNanos = LongArray(sampleCount)
        for (i in 0 until sampleCount) {
            val t0 = System.nanoTime()
            state = engine.step(state, 1f / 60f)
            timingsNanos[i] = System.nanoTime() - t0
            if (i % 120 == 0) {
                state = engine.triggerHorn(state)
            }
            if (state.phase == RunPhase.FLIPPED) {
                state = engine.towUpright(state)
            } else if (state.phase != RunPhase.RUNNING || state.fuel < 0.15f) {
                state = state.copy(
                    phase = RunPhase.RUNNING,
                    fuel = 1f,
                    coolantTempC = 82f,
                    driverHealth = 1f,
                    hullHealth = 1f,
                    tireHealth = 1f
                )
            }
        }

        timingsNanos.sort()
        val avgMs = timingsNanos.average() / 1_000_000.0
        val p95Ms = timingsNanos[(sampleCount * 0.95).toInt()] / 1_000_000.0
        val maxMs = timingsNanos.last() / 1_000_000.0
        println("PERF Ch20 (${flagship.id}): avg=%.4f ms, p95=%.4f ms, max=%.2f ms (60 FPS budget=16.67 ms)".format(avgMs, p95Ms, maxMs))

        assertTrue("Expected avg physics step < 2.0 ms for silky 60 FPS, got %.4f ms".format(avgMs), avgMs < 2.0)
        assertTrue("Expected p95 physics step < 5.0 ms, got %.4f ms".format(p95Ms), p95Ms < 5.0)
    }

    @Test
    fun `STRESS 10 simulated minutes verifies hard particle cap and zero collection leaks`() {
        val ch = GameCatalog.chapters.first { it.isHaunted }
        val truck = GameCatalog.trucks.first()
        val engine = GhatPhysicsEngine(buildConfig(ch, truck))
        var state = engine.initialState().copy(
            throttlePressed = true,
            headlightMode = HeadlightMode.HIGH_FOG
        )

        val initTraffic = state.traffic.size
        val initHazards = state.hazards.size
        val initGhosts = state.ghosts.size
        val initPitStops = state.pitStops.size
        val initProps = state.props.size
        val initTunnels = state.tunnels.size
        val initHairpins = state.hairpinZones.size
        var maxParticlesSeen = 0

        // 18,000 ticks at 1/30s = 10 full simulated minutes!
        val gears = GearMode.entries
        val lights = HeadlightMode.entries
        for (tick in 0 until 18_000) {
            state = state.copy(
                throttlePressed = (tick % 90) < 75,
                brakePressed = (tick % 90) in 75..85,
                gearMode = gears[(tick / 180) % gears.size],
                wipersOn = true,
                headlightMode = lights[(tick / 120) % lights.size]
            )
            if (tick % 45 == 0) state = engine.triggerHorn(state)
            if (tick % 300 == 0) state = engine.activatePitStop(state)
            state = engine.step(state, 1f / 30f)

            if (state.particles.size > maxParticlesSeen) maxParticlesSeen = state.particles.size
            assertTrue("Tick $tick particle spike: ${state.particles.size} > 72", state.particles.size <= 72)
            assertEquals("Traffic collection leaked at tick $tick", initTraffic, state.traffic.size)
            assertEquals("Hazards collection leaked at tick $tick", initHazards, state.hazards.size)
            assertEquals("Ghosts collection leaked at tick $tick", initGhosts, state.ghosts.size)
            assertEquals("PitStops collection leaked at tick $tick", initPitStops, state.pitStops.size)
            assertEquals("Props collection leaked at tick $tick", initProps, state.props.size)
            assertEquals("Tunnels collection leaked at tick $tick", initTunnels, state.tunnels.size)
            assertEquals("Hairpins collection leaked at tick $tick", initHairpins, state.hairpinZones.size)

            if (state.phase == RunPhase.FLIPPED) {
                state = engine.towUpright(state)
            } else if (state.phase != RunPhase.RUNNING) {
                state = state.copy(
                    phase = RunPhase.RUNNING,
                    truckX = 12f,
                    vx = 0f,
                    vy = 0f,
                    fuel = 1f,
                    coolantTempC = 82f,
                    driverHealth = 1f,
                    hullHealth = 1f,
                    tireHealth = 1f
                )
            }
        }
        state.assertSane("Post 10-min stress")
        println("MEMORY AUDIT (18,000 ticks / 10 sim-min): maxParticles=$maxParticlesSeen/72, all collections strictly constant")
    }

    @Test
    fun `FUZZ extreme action spam across starter, Pamban bridge, and haunted finale never crashes or emits NaN`() {
        val targetChapters = listOf(1, 10, 20).map { id -> GameCatalog.chapters.first { it.id == id } }
        val rng = Random(20261223L)
        val gears = GearMode.entries
        val lights = HeadlightMode.entries

        for (ch in targetChapters) {
            val truck = GameCatalog.trucks[rng.nextInt(GameCatalog.trucks.size)]
            val engine = GhatPhysicsEngine(buildConfig(ch, truck))
            var state = engine.initialState()

            for (tick in 0 until 2_000) {
                val steerChoice = rng.nextInt(3)
                state = state.copy(
                    throttlePressed = rng.nextBoolean(),
                    brakePressed = rng.nextBoolean(),
                    gearMode = gears[rng.nextInt(gears.size)],
                    headlightMode = lights[rng.nextInt(lights.size)],
                    diffLockOn = rng.nextBoolean(),
                    retarderOn = rng.nextBoolean(),
                    wipersOn = rng.nextBoolean(),
                    steerLeftPressed = steerChoice == 0,
                    steerRightPressed = steerChoice == 2
                )
                if (rng.nextFloat() < 0.25f) state = engine.triggerHorn(state)
                if (rng.nextFloat() < 0.20f) state = engine.activatePitStop(state)
                if (state.phase == RunPhase.FLIPPED && rng.nextFloat() < 0.5f) {
                    state = engine.towUpright(state)
                }
                state = engine.step(state, if (rng.nextBoolean()) 1f / 60f else 1f / 20f)
                state.assertSane("Fuzz Ch${ch.id} ${truck.id} t=$tick")

                if (state.phase != RunPhase.RUNNING && state.phase != RunPhase.FLIPPED) {
                    state = engine.initialState()
                }
            }
        }
    }

    @Test
    fun `MATRIX all 14 trucks spawn, drive forward cleanly, and stay finite on Ch 1, Ch 10, and Ch 20`() {
        val chapters = listOf(1, 10, 20).map { id -> GameCatalog.chapters.first { it.id == id } }
        assertTrue("Expected at least 14 trucks, found ${GameCatalog.trucks.size}", GameCatalog.trucks.size >= 14)

        for (truck in GameCatalog.trucks) {
            for (ch in chapters) {
                val engine = GhatPhysicsEngine(buildConfig(ch, truck))
                var state = engine.initialState().copy(
                    throttlePressed = true,
                    gearMode = GearMode.HIGH,
                    headlightMode = HeadlightMode.HIGH_FOG
                )
                val startX = state.truckX
                repeat(300) {
                    state = engine.step(state, 1f / 30f)
                    if (state.phase == RunPhase.FLIPPED) state = engine.towUpright(state)
                }
                state.assertSane("Matrix ${truck.id} x Ch${ch.id}")
                assertTrue(
                    "Truck ${truck.id} stalled at start of Ch${ch.id}: startX=$startX endX=${state.truckX}",
                    state.truckX > startX + 20f
                )
            }
        }
    }

    @Test
    fun `AUDIT all 20 chapters have strictly finite geometry and well-spaced pit stops`() {
        assertEquals("Story mode must keep exactly 20 chapters", 20, GameCatalog.chapters.size)
        for (ch in GameCatalog.chapters) {
            val engine = GhatPhysicsEngine(buildConfig(ch, GameCatalog.trucks.first()))
            val s = engine.initialState()
            s.assertSane("Init Ch${ch.id}")
            assertTrue("Ch${ch.id} length >= 3000m (${ch.lengthMeters})", ch.lengthMeters >= 3000f)
            assertTrue("Ch${ch.id} has pit stops", s.pitStops.isNotEmpty())

            val sorted = s.pitStops.sortedBy { it.x }
            for (i in 1 until sorted.size) {
                val gap = sorted[i].x - sorted[i - 1].x
                assertTrue(
                    "Ch${ch.id} pit stops stacked too closely: ${sorted[i - 1].type}@${sorted[i - 1].x} vs ${sorted[i].type}@${sorted[i].x} (gap=${gap}m)",
                    gap >= 40f
                )
            }
            if (ch.isHaunted) {
                assertTrue("Haunted Ch${ch.id} must spawn apparitions", s.ghosts.isNotEmpty())
            }
            for (g in s.ghosts) {
                assertTrue("Ghost X finite on Ch${ch.id}", g.x.isFinite() && g.x in 0f..ch.lengthMeters)
            }
            for (t in s.tunnels) {
                assertTrue("Tunnel valid bounds on Ch${ch.id}", t.startX.isFinite() && t.endX > t.startX)
            }
        }
    }

    @Test
    fun `AUDIO DieselEngineSynthesizer 10-second continuous extreme sweep is non-silent, finite, and drift-free`() {
        val sampleRate = 22_050
        val synth = DieselEngineSynthesizer(sampleRate)
        val rng = Random(999L)
        val totalSamples = sampleRate * 10

        var sumSq = 0.0
        var sum = 0.0
        var maxAbs = 0f

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / totalSamples
            val rpm = 0.14f + 0.86f * abs(sin(t * Math.PI * 6.0).toFloat())
            val throttle = (i / 2000) % 3 != 0
            val lugging = throttle && rpm < 0.34f
            val load = (0.2f + 1.2f * t).coerceIn(0f, 1.4f)
            val speed = t * 105f
            val white = rng.nextFloat() * 2f - 1f

            val sample = synth.nextSample(rpm, throttle, lugging, load, speed, white)
            assertTrue("Audio sample NaN/Inf at i=$i", sample.isFinite())
            val a = abs(sample)
            if (a > maxAbs) maxAbs = a
            sumSq += sample * sample
            sum += sample
        }

        val rms = sqrt(sumSq / totalSamples)
        val dcOffset = abs(sum / totalSamples)
        println("AUDIO AUDIT (220,500 samples): rms=%.4f, peak=%.4f, dc=%.6f".format(rms, maxAbs, dcOffset))

        assertTrue("Expected audible engine RMS > 0.05, got $rms", rms > 0.05)
        assertTrue("Expected bounded peak < 1.8, got $maxAbs", maxAbs < 1.8f)
        assertTrue("Expected negligible DC drift < 0.08, got $dcOffset", dcOffset < 0.08)
    }

    @Test
    fun `SHADER_GUARD driving and world Canvas sources contain zero radialGradient allocations`() {
        val hotFiles = listOf(
            "app/src/main/java/com/example/ui/screens/DrivingScreen.kt",
            "app/src/main/java/com/example/ui/components/IndianWorldArt.kt",
            "app/src/main/java/com/example/ui/components/TruckCanvasArt.kt",
            "app/src/main/java/com/example/ui/components/RearTruckChaseArt.kt",
            "app/src/main/java/com/example/ui/screens/IntroAndLoadingScreens.kt"
        )
        val existing = hotFiles.map { File(it) }.filter { it.exists() }
        val files = if (existing.isNotEmpty()) existing else hotFiles.map { File(it.removePrefix("app/")) }.filter { it.exists() }
        assertFalse("Could not locate UI Canvas source files for shader guard", files.isEmpty())

        for (f in files) {
            val codeHits = f.readLines().withIndex().filter { (_, line) ->
                val trimmed = line.trim()
                !trimmed.startsWith("//") && !trimmed.startsWith("*") && trimmed.contains("Brush.radialGradient")
            }
            assertTrue(
                "Found per-frame Brush.radialGradient in ${f.name}: ${codeHits.map { it.index + 1 }}",
                codeHits.isEmpty()
            )
        }
    }

    @Test
    fun `SPEED_SMOOTH coasting after releasing throttle decreases gently with zero chunk drops`() {
        val ch1 = GameCatalog.chapters.first()
        val truck = GameCatalog.trucks.first()
        val engine = GhatPhysicsEngine(buildConfig(ch1, truck))
        var state = engine.initialState().copy(
            throttlePressed = true,
            gearMode = GearMode.HIGH
        )
        // Accelerate cleanly up to cruising speed
        repeat(360) {
            state = engine.step(state, 1f / 60f)
        }
        val peakSpeedKmh = state.speedKmh
        assertTrue("Expected truck to reach cruising speed > 45 km/h, got $peakSpeedKmh", peakSpeedKmh > 45f)

        // Release throttle and coast for 3 seconds at 60 FPS
        state = state.copy(throttlePressed = false)
        var maxSingleFrameDropKmh = 0f
        var prevKmh = state.speedKmh
        repeat(180) {
            state = engine.step(state, 1f / 60f)
            val drop = prevKmh - state.speedKmh
            if (drop > maxSingleFrameDropKmh) maxSingleFrameDropKmh = drop
            prevKmh = state.speedKmh
        }
        val after3sKmh = state.speedKmh
        println("COAST AUDIT: peak=%.1f km/h -> after 3s=%.1f km/h, maxSingleFrameDrop=%.3f km/h".format(peakSpeedKmh, after3sKmh, maxSingleFrameDropKmh))
        assertTrue("Single-frame coast drop too chunky: $maxSingleFrameDropKmh km/h", maxSingleFrameDropKmh < 1.2f)
        assertTrue("Expected gentle coasting rather than instant stop: after 3s=$after3sKmh km/h", after3sKmh > peakSpeedKmh * 0.25f)
    }

    @Test
    fun `TOLL_EXACT_MATCH banner fee equals actual deducted rupees for every fleet truck`() {
        val ch = GameCatalog.chapters.first { it.hasTollNaka }
        val slogans = listOf("HORN OK PLEASE", "SAVE WATER", "KEEP DISTANCE")

        for (truck in GameCatalog.trucks) {
            for (slogan in slogans) {
                val cfg = buildConfig(ch, truck).copy(slogan = slogan)
                val engine = GhatPhysicsEngine(cfg)
                val base = engine.initialState()
                val tollStop = base.pitStops.firstOrNull { it.type == com.example.game.PitStopType.TOLL_NAKA }
                    ?: continue
                val expected = GhatPhysicsEngine.computeTollCost(truck, slogan)
                val paid = engine.activatePitStop(base.copy(activePitStop = tollStop))

                assertEquals("Toll ledger mismatch for ${truck.id} ($slogan)", expected, paid.tollPaidTotal)
                assertEquals("Pending rupee deduction mismatch for ${truck.id} ($slogan)", -expected, paid.pendingRupeeDelta)
                assertTrue(
                    "Toll radio text must match exact deducted amount (-₹$expected), got: ${paid.radioMessage}",
                    paid.radioMessage?.contains("-₹$expected") == true
                )
            }
        }
    }

    @Test
    fun `WORDING_GUARD user-facing strings contain no # dispatch label or trademarked brand names`() {
        val paths = listOf(
            "app/src/main/java/com/example/ui/components/HudComponents.kt",
            "app/src/main/java/com/example/ui/components/IndianWorldArt.kt",
            "app/src/main/java/com/example/ui/screens/RouteSelectScreens.kt",
            "app/src/main/java/com/example/game/GhatPhysicsEngine.kt",
            "app/src/main/java/com/example/game/GhatWorldModels.kt",
            "app/src/main/java/com/example/game/GameCatalog.kt"
        )
        val banned = listOf("Sealed Dispatch #", "FASTag", "Amul", "Bharat Diesel", "भारत डीजल", "-₹120")
        for (raw in paths) {
            val f = File(raw).takeIf { it.exists() } ?: File(raw.removePrefix("app/"))
            assertTrue("Missing source file $raw", f.exists())
            val hits = f.readLines().withIndex().filter { (_, line) ->
                val t = line.trim()
                !t.startsWith("//") && !t.startsWith("*") && banned.any { line.contains(it) }
            }
            assertTrue("Banned label/brand/hardcoded fee in ${f.name}: ${hits.map { it.index + 1 to it.value.trim() }}", hits.isEmpty())
        }
    }

    @Test
    fun `MALE_VOICE_RANKING strictly prefers offline Indian male voices over female defaults`() {
        val maleLocal = TutorialSpeaker.scoreIndianMaleVoice(
            name = "en-in-x-end-local",
            isCountryIn = true,
            quality = Voice.QUALITY_HIGH
        )
        val maleRishi = TutorialSpeaker.scoreIndianMaleVoice(
            name = "en-in-rishi-enhanced",
            isCountryIn = true,
            quality = Voice.QUALITY_VERY_HIGH
        )
        val femaleDefault = TutorialSpeaker.scoreIndianMaleVoice(
            name = "en-in-x-ena-local",
            isCountryIn = true,
            quality = Voice.QUALITY_HIGH
        )
        val femaleNeerja = TutorialSpeaker.scoreIndianMaleVoice(
            name = "en-in-neerja-neural",
            isCountryIn = true,
            quality = Voice.QUALITY_VERY_HIGH
        )
        val maleForeign = TutorialSpeaker.scoreIndianMaleVoice(
            name = "en-us-x-iom-local",
            isCountryIn = false,
            quality = Voice.QUALITY_HIGH
        )

        println("VOICE RANKING: end-local=$maleLocal, rishi=$maleRishi, ena-female=$femaleDefault, neerja-female=$femaleNeerja, us-male=$maleForeign")
        assertTrue("Indian male voice must outrank Indian female default", maleLocal > femaleDefault)
        assertTrue("Enhanced Indian male must outrank neural female", maleRishi > femaleNeerja)
        assertTrue("Indian male must outrank non-Indian male", maleLocal > maleForeign)
        assertTrue(TutorialSpeaker.isLikelyMaleVoice("en-in-x-end-local"))
        assertTrue(TutorialSpeaker.isLikelyMaleVoice("en-in-rishi-enhanced"))
        assertFalse(TutorialSpeaker.isLikelyMaleVoice("en-in-x-ena-local"))
        assertFalse(TutorialSpeaker.isLikelyMaleVoice("en-in-neerja-neural"))
        assertFalse(TutorialSpeaker.isLikelyMaleVoice("en-in-x-female-standard"))
    }

    @Test
    fun `TRUCK_0_TO_60_SPREAD realistic acceleration varies cleanly across mini tempo to 16W titan`() {
        val flatConfig = { truck: TruckSpec ->
            DriveConfig(
                chapterId = null,
                title = "0-60 Dyno Flat",
                region = "TEST TRACK",
                lengthMeters = 2500f,
                basePayout = 0,
                truck = truck,
                biome = BiomeStyle.SANDSTONE,
                weather = WeatherPreset.SUNNY_CLEAR,
                cargo = CargoType.BRASS_SPICES,
                seed = 101,
                mudCount = 0,
                floodCount = 0,
                herdCount = 0,
                rockfallCount = 0,
                trafficCount = 0,
                hasTollNaka = false,
                bridgeStartFraction = 0.90f,
                bridgeEndFraction = 0.92f,
                coDriverIntro = "",
                upgrades = emptyMap(),
                paintId = "terracotta",
                slogan = "HORN OK PLEASE",
                garlandEnabled = false,
                lotusTrimEnabled = false,
                escortConvoyEnabled = false,
                terrainProfile = TerrainProfile.FLAT_SALT_DESERT,
                isHaunted = false
            )
        }

        fun measure0To60(truckId: String): Float {
            val truck = GameCatalog.trucks.first { it.id == truckId }
            val engine = GhatPhysicsEngine(flatConfig(truck))
            var state = engine.initialState().copy(
                throttlePressed = true,
                gearMode = GearMode.FIRST
            )
            var t = 0f
            val dt = 1f / 60f
            while (t < 45f && state.speedKmh < 60f) {
                // Realistic driver upshifts: FIRST -> MID at 20 km/h -> HIGH at 38 km/h
                val gear = when {
                    state.speedKmh < 20f -> GearMode.FIRST
                    state.speedKmh < 38f -> GearMode.MID
                    else -> GearMode.HIGH
                }
                state = engine.step(state.copy(gearMode = gear, throttlePressed = true), dt)
                t += dt
            }
            println("0-60 DYNO ${truck.id} (spec=${truck.zeroToSixtySec}s, top=${truck.topSpeedKmh} km/h): measured=%.2fs (endSpeed=%.1f km/h)".format(t, state.speedKmh))
            assertTrue("${truck.id} failed to reach 60 km/h within 45s (got ${state.speedKmh})", state.speedKmh >= 60f)
            return t
        }

        val chota = measure0To60("chota_hathi")
        val ghatKing = measure0To60("ghat_king")
        val maharaja = measure0To60("maharaja_10")
        val garuda = measure0To60("garuda_16w_titan")

        assertTrue("Expected chota_hathi (%.2fs) faster than ghat_king (%.2fs)".format(chota, ghatKing), chota < ghatKing)
        assertTrue("Expected ghat_king (%.2fs) faster than maharaja_10 (%.2fs)".format(ghatKing, maharaja), ghatKing < maharaja)
        assertTrue("Expected maharaja_10 (%.2fs) faster than garuda_16w_titan (%.2fs)".format(maharaja, garuda), maharaja < garuda)
        assertTrue("Light mini tempo 0-60 should be realistic (4.5..9.5s), got %.2fs".format(chota), chota in 4.5f..9.5f)
        assertTrue("Classic 6W ghat_king 0-60 should be realistic (8.5..15.0s), got %.2fs".format(ghatKing), ghatKing in 8.5f..15.0f)
        assertTrue("Flagship 16W titan 0-60 should be heavy (16.5..29.0s), got %.2fs".format(garuda), garuda in 16.5f..29.0f)
    }

    @Test
    fun `TUTORIAL_1400M_SANITY spawns toll plaza, rockfall, mud, flood, and herds cleanly`() {
        val truck = GameCatalog.trucks.first()
        val cfg = DriveConfig(
            chapterId = null,
            title = "Practice Ghat • Voice Driving School",
            region = "AMBER TRAINING PASS",
            lengthMeters = 1400f,
            basePayout = 1000,
            truck = truck,
            biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.DENSE_MIST,
            cargo = CargoType.BRASS_SPICES,
            seed = 777,
            mudCount = 1,
            floodCount = 1,
            herdCount = 2,
            rockfallCount = 1,
            trafficCount = 0,
            hasTollNaka = true,
            bridgeStartFraction = 0.62f,
            bridgeEndFraction = 0.70f,
            coDriverIntro = "",
            upgrades = emptyMap(),
            paintId = "terracotta",
            slogan = "HORN OK PLEASE",
            garlandEnabled = true,
            lotusTrimEnabled = true,
            escortConvoyEnabled = false,
            difficultyPreset = "CASUAL",
            autoAssistSystems = true,
            terrainProfile = TerrainProfile.STEEP_MOUNTAIN,
            isHaunted = false,
            isTutorialRun = true
        )
        val engine = GhatPhysicsEngine(cfg)
        val state = engine.initialState()
        state.assertSane("Tutorial 1400m init")

        assertTrue("Tutorial must include a Toll Plaza", state.pitStops.any { it.type == PitStopType.TOLL_NAKA })
        assertTrue("Tutorial must include a Mud Pit", state.hazards.any { it.type == HazardType.MUD_PIT })
        assertTrue("Tutorial must include a Flood Dip", state.hazards.any { it.type == HazardType.FLOOD_DIP })
        assertTrue("Tutorial must include a Rockfall boulder", state.hazards.any { it.type == HazardType.ROCKFALL })
        assertTrue("Tutorial must include Crossing Herds", state.hazards.any { it.type == HazardType.CROSSING_HERD })
        assertTrue("Tutorial should stay un-haunted for clear training", state.ghosts.isEmpty())

        val sortedStops = state.pitStops.sortedBy { it.x }
        for (i in 1 until sortedStops.size) {
            val gap = sortedStops[i].x - sortedStops[i - 1].x
            assertTrue("Tutorial pit stops too close: gap=${gap}m", gap >= 40f)
        }
    }

    @Test
    fun `DOWNHILL_MOMENTUM coasting down steep slope sustains or gains speed while retarder and brakes slow rig`() {
        val truck = GameCatalog.trucks.first { it.id == "ghat_king" }
        val steepCfg = DriveConfig(
            chapterId = null,
            title = "Downhill Physics Dyno",
            region = "TEST GHAT",
            lengthMeters = 3200f,
            basePayout = 0,
            truck = truck,
            biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.SUNNY_CLEAR,
            cargo = CargoType.BRASS_SPICES,
            seed = 42,
            mudCount = 0,
            floodCount = 0,
            herdCount = 0,
            rockfallCount = 0,
            trafficCount = 0,
            hasTollNaka = false,
            bridgeStartFraction = 0.90f,
            bridgeEndFraction = 0.92f,
            coDriverIntro = "",
            upgrades = emptyMap(),
            paintId = "terracotta",
            slogan = "HORN OK PLEASE",
            garlandEnabled = false,
            lotusTrimEnabled = false,
            escortConvoyEnabled = false,
            terrainProfile = TerrainProfile.STEEP_MOUNTAIN,
            isHaunted = false
        )
        val engine = GhatPhysicsEngine(steepCfg)
        // Find a clean downhill segment spanning at least 55m with slope <= -0.055f
        var downhillStart = -1f
        var x = 140f
        while (x < 2600f) {
            val s0 = engine.roadSlope(x)
            val s1 = engine.roadSlope(x + 20f)
            val s2 = engine.roadSlope(x + 40f)
            if (s0 < -0.055f && s1 < -0.055f && s2 < -0.045f) {
                downhillStart = x
                break
            }
            x += 5f
        }
        assertTrue("Failed to locate clean downhill segment on STEEP_MOUNTAIN", downhillStart > 0f)
        val baseY = engine.roadElevation(downhillStart)
        val launchVx = 50f / 3.6f // 50 km/h
        val startState = engine.initialState().copy(
            truckX = downhillStart,
            truckY = baseY + 1.05f,
            vx = launchVx,
            vy = 0f,
            speedKmh = 50f,
            throttlePressed = false,
            brakePressed = false,
            retarderOn = false,
            gearMode = GearMode.HIGH
        )

        var coastState = startState
        val dt = 1f / 60f
        val startKmh = coastState.speedKmh
        var minSlopeSeen = 0f
        repeat(120) {
            val sl = engine.roadSlope(coastState.truckX)
            if (sl < minSlopeSeen) minSlopeSeen = sl
            coastState = engine.step(coastState, dt)
        }
        val coastEndKmh = coastState.speedKmh

        var retarderState = startState.copy(retarderOn = true)
        repeat(120) {
            retarderState = engine.step(retarderState, dt)
        }
        val retarderEndKmh = retarderState.speedKmh

        var brakeState = startState.copy(brakePressed = true)
        repeat(120) {
            brakeState = engine.step(brakeState, dt)
        }
        val brakeEndKmh = brakeState.speedKmh

        println(
            "DOWNHILL AUDIT (x=%.0fm, minSlope=%.3f): start=%.1f km/h -> coast2s=%.1f km/h, retarder2s=%.1f km/h, brake2s=%.1f km/h"
                .format(downhillStart, minSlopeSeen, startKmh, coastEndKmh, retarderEndKmh, brakeEndKmh)
        )
        coastState.assertSane("Downhill coast")
        retarderState.assertSane("Downhill retarder")
        brakeState.assertSane("Downhill brake")
        assertTrue(
            "Downhill coasting MUST NOT slow down! start=%.1f km/h -> end=%.1f km/h".format(startKmh, coastEndKmh),
            coastEndKmh >= startKmh
        )
        assertTrue(
            "Retarder must meaningfully slow truck on descent (coast=%.1f, retarder=%.1f)".format(coastEndKmh, retarderEndKmh),
            retarderEndKmh < startKmh - 5f
        )
        assertTrue(
            "Service brakes must slow truck even stronger than retarder (retarder=%.1f, brake=%.1f)".format(retarderEndKmh, brakeEndKmh),
            brakeEndKmh < retarderEndKmh
        )
    }

    @Test
    fun `HYDROPLANING_GRIP wet monsoon high-speed braking distance exceeds dry highway cleanly`() {
        val truck = GameCatalog.trucks.first { it.id == "ghat_king" }
        fun measureStopDistance(weather: WeatherPreset): Float {
            val cfg = DriveConfig(
                chapterId = null,
                title = "Grip Test",
                region = "FLAT STRIP",
                lengthMeters = 2000f,
                basePayout = 0,
                truck = truck,
                biome = BiomeStyle.SANDSTONE,
                weather = weather,
                cargo = CargoType.BRASS_SPICES,
                seed = 77,
                mudCount = 0,
                floodCount = 0,
                herdCount = 0,
                rockfallCount = 0,
                trafficCount = 0,
                hasTollNaka = false,
                bridgeStartFraction = 0.90f,
                bridgeEndFraction = 0.92f,
                coDriverIntro = "",
                upgrades = emptyMap(),
                paintId = "terracotta",
                slogan = "HORN OK PLEASE",
                garlandEnabled = false,
                lotusTrimEnabled = false,
                escortConvoyEnabled = false,
                terrainProfile = TerrainProfile.FLAT_SALT_DESERT,
                isHaunted = false
            )
            val engine = GhatPhysicsEngine(cfg)
            val startX = 20f
            var state = engine.initialState().copy(
                truckX = startX,
                vx = 65f / 3.6f,
                throttlePressed = false,
                brakePressed = true,
                gearMode = GearMode.HIGH
            )
            val dt = 1f / 60f
            var ticks = 0
            while (ticks < 600 && state.vx > 0.6f) {
                state = engine.step(state, dt)
                ticks++
            }
            state.assertSane("Hydroplane ${weather.name}")
            return state.truckX - startX
        }

        val dryDist = measureStopDistance(WeatherPreset.SUNNY_CLEAR)
        val wetDist = measureStopDistance(WeatherPreset.MONSOON)
        println("HYDROPLANE AUDIT (65 km/h stop): dry=%.1fm, monsoon=%.1fm".format(dryDist, wetDist))
        assertTrue("Dry stop distance should be realistic (9..60m), got %.1fm".format(dryDist), dryDist in 9f..60f)
        assertTrue("Wet monsoon stop distance (%.1fm) must exceed dry stop (%.1fm)".format(wetDist, dryDist), wetDist > dryDist + 1.5f)
    }
}
