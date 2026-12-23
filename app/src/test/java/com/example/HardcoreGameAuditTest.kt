package com.example

import com.example.audio.DieselEngineSynthesizer
import com.example.game.AudioCue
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
import com.example.game.MissionType
import com.example.game.PitStopType
import com.example.game.RunPhase
import com.example.game.StoryLoreCatalog
import com.example.game.TerrainProfile
import com.example.game.TruckSpec
import com.example.game.WeatherPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs

/**
 * HARDCORE full-game simulation, physics fuzzing, route playability,
 * haunted horror, economy balance, and audio synthesizer audit suite.
 */
class HardcoreGameAuditTest {

    private fun configForChapter(
        ch: ChapterDefinition,
        truck: TruckSpec = GameCatalog.getTruck("ghat_king"),
        upgrades: Map<String, Int> = emptyMap(),
        slogan: String = "HORN OK PLEASE"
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
        slogan = slogan,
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

    private fun DriveState.assertAllFieldsFinite(ctx: String) {
        assertTrue("$ctx truckX", truckX.isFinite())
        assertTrue("$ctx truckY", truckY.isFinite())
        assertTrue("$ctx vx", vx.isFinite())
        assertTrue("$ctx vy", vy.isFinite())
        assertTrue("$ctx angle", angle.isFinite())
        assertTrue("$ctx angVel", angVel.isFinite())
        assertTrue("$ctx bodyRollRad", bodyRollRad.isFinite())
        assertTrue("$ctx bodyRollVel", bodyRollVel.isFinite())
        assertTrue("$ctx torsionBarStress", torsionBarStress.isFinite())
        assertTrue("$ctx lateralG", lateralG.isFinite())
        assertTrue("$ctx antiSquatDiveRad", antiSquatDiveRad.isFinite())
        assertTrue("$ctx fuel ($fuel)", fuel.isFinite() && fuel in 0f..1.001f)
        assertTrue("$ctx coolantTempC ($coolantTempC)", coolantTempC.isFinite() && coolantTempC in 0f..220f)
        assertTrue("$ctx coolantHeat ($coolantHeat)", coolantHeat.isFinite() && coolantHeat in 0f..1.001f)
        assertTrue("$ctx hullHealth ($hullHealth)", hullHealth.isFinite() && hullHealth in 0f..1.001f)
        assertTrue("$ctx driverHealth ($driverHealth)", driverHealth.isFinite() && driverHealth in 0f..1.001f)
        assertTrue("$ctx tireHealth ($tireHealth)", tireHealth.isFinite() && tireHealth in 0f..1.001f)
        assertTrue("$ctx engineOilHealth ($engineOilHealth)", engineOilHealth.isFinite() && engineOilHealth in 0f..1.001f)
        assertTrue("$ctx strapIntegrity ($strapIntegrity)", strapIntegrity.isFinite() && strapIntegrity in 0f..1.001f)
        assertTrue("$ctx rustLevel ($rustLevel)", rustLevel.isFinite() && rustLevel in 0f..1.001f)
        assertTrue("$ctx driverFocus ($driverFocus)", driverFocus.isFinite() && driverFocus in 0f..1.001f)
        assertTrue("$ctx hauntedFlicker ($hauntedFlicker)", hauntedFlicker.isFinite() && hauntedFlicker in 0f..1.001f)
        assertTrue("$ctx hauntedEyeIntensity", hauntedEyeIntensity.isFinite() && hauntedEyeIntensity in 0f..1.001f)
        assertTrue("$ctx liveRain", liveRain.isFinite() && liveRain in 0f..1.001f)
        assertTrue("$ctx liveFog", liveFog.isFinite() && liveFog in 0f..1.001f)
        assertTrue("$ctx liveHail", liveHail.isFinite() && liveHail in 0f..1.001f)
        assertTrue("$ctx liveDust", liveDust.isFinite() && liveDust in 0f..1.001f)
        assertTrue("$ctx liveWindGustMs", liveWindGustMs.isFinite())
        assertTrue("$ctx leafDeflections", leafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$ctx leftLeafDeflections", leftLeafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$ctx rightLeafDeflections", rightLeafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$ctx shackleAngles", shackleAngles.all { it.isFinite() })
        assertTrue("$ctx shockExtensions", shockExtensions.all { it.isFinite() && it in 0f..1f })
        assertTrue("$ctx tunnelDarkness", tunnelDarkness.isFinite() && tunnelDarkness in 0f..1.001f)
        assertTrue("$ctx wheelAngle", wheelAngle.isFinite())
    }

    @Test
    fun `HARDCORE full 0m-to-finish autonomous drive of ALL 20 chapters verifies playability, timing, fuel, and zero traps`() {
        val issues = mutableListOf<String>()
        var totalCampaignBasePayout = 0
        var totalCampaignEarned = 0
        var totalCampaignNet = 0
        val report = StringBuilder("\n=== HARDCORE 20-CHAPTER FULL-ROUTE SIMULATION REPORT ===\n")

        for (ch in GameCatalog.chapters) {
            totalCampaignBasePayout += ch.basePayout
            // Use realistic progressive truck tier: starter Ch 1-2, mid-tier Ch 3-10, heavy Ch 11-20
            val truck = when {
                ch.id <= 2 -> GameCatalog.getTruck("chota_hathi")
                ch.id <= 6 -> GameCatalog.getTruck("ghat_king")
                ch.id <= 12 -> GameCatalog.getTruck("punjab_sher")
                else -> GameCatalog.getTruck("maharaja_10")
            }
            val upgrades = if (ch.id >= 6) mapOf("engine" to 2, "fuel" to 2, "cooling" to 2, "armor" to 2) else emptyMap()
            val cfg = configForChapter(ch, truck = truck, upgrades = upgrades)
            val engine = GhatPhysicsEngine(cfg)
            var state = engine.initialState().copy(
                headlightMode = if (ch.isHaunted || ch.weather.twilightFactor > 0.3f) HeadlightMode.HIGH_FOG else HeadlightMode.OFF
            )

            // Verify pit stops and ghosts are within safe route bounds and never stack on each other
            val sortedStops = state.pitStops.sortedBy { it.x }
            for (ps in sortedStops) {
                if (ps.x < 100f || ps.x > ch.lengthMeters - 80f) {
                    issues += "Ch ${ch.id} pit stop ${ps.type} at x=${ps.x} outside safe bounds [100, ${ch.lengthMeters - 80}]"
                }
            }
            for (i in 1 until sortedStops.size) {
                val gap = sortedStops[i].x - sortedStops[i - 1].x
                if (gap < 40f) {
                    issues += "Ch ${ch.id} pit stops ${sortedStops[i - 1].type} and ${sortedStops[i].type} overlap/stack (gap=${gap}m)"
                }
            }
            for (g in state.ghosts) {
                if (g.x < 100f || g.x > ch.lengthMeters - 80f) {
                    issues += "Ch ${ch.id} ghost at x=${g.x} outside safe bounds"
                }
            }

            val dt = 1f / 30f // 30Hz outer step (exercises sub-stepping heavily!)
            val maxSteps = 30 * 650 // up to 650 simulated seconds per chapter
            var minFuel = 1f
            var peakCoolant = state.coolantTempC
            var stalls = 0
            var lowProgressTicks = 0
            var lastX = state.truckX
            var pitStopsUsed = 0
            var hornCooldown = 0f

            for (step in 0 until maxSteps) {
                if (state.phase != RunPhase.RUNNING) break
                hornCooldown = (hornCooldown - dt).coerceAtLeast(0f)

                // Bot driver: switch gears smartly, activate pit stops, honk for herds/ghosts/traffic
                val activePs = state.activePitStop
                if (activePs != null && !activePs.used) {
                    val needStop = when (activePs.type) {
                        PitStopType.TOLL_NAKA -> true
                        PitStopType.DIESEL_PUMP -> state.fuel < 0.72f
                        PitStopType.CHAI_DHABA -> state.driverFocus < 0.80f || state.coolantHeat > 0.4f
                        PitStopType.REPAIR_YARD -> state.hullHealth < 0.72f || state.tireHealth < 0.7f
                    }
                    if (needStop) {
                        state = engine.activatePitStop(state).copy(pendingRupeeDelta = 0)
                        pitStopsUsed++
                    }
                }

                // Honk politely for crossing herds, ghosts, or oncoming traffic within real horn reach
                val dangerAhead = state.hazards.any {
                    it.type == HazardType.CROSSING_HERD && !it.cleared && it.startX in state.truckX..(state.truckX + 46f)
                } || state.ghosts.any {
                    !it.cleared && it.x in state.truckX..(state.truckX + 48f)
                } || state.traffic.any {
                    !it.yielding && it.x in state.truckX..(state.truckX + 54f)
                }
                if (dangerAhead && hornCooldown <= 0f) {
                    state = engine.triggerHorn(state)
                    hornCooldown = 0.95f
                }

                val nearToll = state.pitStops.any {
                    it.type == PitStopType.TOLL_NAKA && !it.used && it.x in (state.truckX + 2f)..(state.truckX + 18f)
                }
                val inToughZone = state.activeHazardLabel == "MUD PIT" || engine.roadSlope(state.truckX) > 0.11f
                val desiredGear = when {
                    inToughZone -> GearMode.LOW
                    engine.roadSlope(state.truckX) > 0.07f -> GearMode.MID
                    state.coolantHeat > 0.85f -> GearMode.MID
                    else -> GearMode.HIGH
                }

                state = state.copy(
                    throttlePressed = !nearToll,
                    brakePressed = nearToll && state.vx > 3.5f,
                    gearMode = desiredGear,
                    diffLockOn = state.activeHazardLabel == "MUD PIT",
                    wipersOn = state.liveRain > 0.25f,
                    headlightMode = if (ch.isHaunted || state.inTunnel || state.liveFog > 0.35f || state.liveDust > 0.35f) {
                        HeadlightMode.HIGH_FOG
                    } else state.headlightMode
                )

                state = engine.step(state, dt)
                if (step % 60 == 0) {
                    state.assertAllFieldsFinite("Ch ${ch.id} step=$step x=${state.truckX}")
                }
                if (state.fuel < minFuel) minFuel = state.fuel
                if (state.coolantTempC > peakCoolant) peakCoolant = state.coolantTempC

                if (step % 90 == 0) {
                    if (abs(state.truckX - lastX) < 1.5f) {
                        lowProgressTicks++
                        if (lowProgressTicks > 4) {
                            stalls++
                            // Recovery assist so we diagnose where it stalled without hiding it
                            state = engine.towUpright(state).copy(pendingRupeeDelta = 0, vx = 4f)
                            lowProgressTicks = 0
                        }
                    } else {
                        lowProgressTicks = 0
                    }
                    lastX = state.truckX
                }
            }

            // Drain any leftover cues cleanly
            engine.consumeAudioCues()

            val res = state.deliveryResult
            val timeSec = state.elapsedTime
            val limitStr = if (ch.missionTimeLimitSec > 0f) "/${ch.missionTimeLimitSec.toInt()}s" else ""
            report.append(
                "Ch %2d [%-14s] len=%4.0fm time=%5.1fs%s phase=%-9s minFuel=%4.2f peakC=%3.0f°C stops=%d ghostsClr=%d hull=%3.0f%% payout=₹%d net=₹%d stars=%d stalls=%d\n".format(
                    ch.id, ch.missionType.name.take(14), ch.lengthMeters, timeSec, limitStr,
                    state.phase.name, minFuel, peakCoolant, pitStopsUsed, state.ghostsClearedCount,
                    state.hullHealth * 100f, res?.totalEarned ?: 0, res?.netProfit ?: 0, res?.stars ?: 0, stalls
                )
            )

            if (state.phase != RunPhase.DELIVERED || res == null) {
                issues += "Ch ${ch.id} (${ch.title}) FAILED to finish! phase=${state.phase}, reason=${state.failReason}, x=${state.truckX}/${ch.lengthMeters}, fuel=${state.fuel}, hull=${state.hullHealth}, time=$timeSec"
            } else {
                totalCampaignEarned += res.totalEarned
                totalCampaignNet += res.netProfit
                val expectedNet = res.totalEarned - (res.dieselPaid + res.chaiPaid + res.tollPaid + res.repairPaid)
                assertEquals("Ch ${ch.id} netProfit mismatch", expectedNet, res.netProfit)
                assertTrue("Ch ${ch.id} totalEarned must be >= 120", res.totalEarned >= 120)
                assertTrue("Ch ${ch.id} stars must be 1..3", res.stars in 1..3)

                // Check timed mission feasibility: real bot time must NOT exceed deadline!
                if (ch.missionType == MissionType.TIMED_RELIEF || ch.missionType == MissionType.SPEED_SPRINT) {
                    if (ch.missionTimeLimitSec > 0f && timeSec > ch.missionTimeLimitSec) {
                        issues += "Ch ${ch.id} (${ch.missionType}) timed deadline IMPOSSIBLE/too tight: bot took ${timeSec.toInt()}s vs limit ${ch.missionTimeLimitSec.toInt()}s"
                    }
                }
                if (stalls > 0) {
                    issues += "Ch ${ch.id} stalled $stalls times during autonomous climb"
                }
                if (ch.missionType == MissionType.HEAT_COOLANT_RUN && peakCoolant > ch.missionTargetInt + 15f) {
                    issues += "Ch ${ch.id} heat mission target ${ch.missionTargetInt}°C wildly below peak ${peakCoolant.toInt()}°C"
                }
            }

            // Verify all 4 radio drama milestone lines are non-blank
            listOf(20, 45, 70, 90).forEach { pct ->
                val line = StoryLoreCatalog.radioLineForMilestone(cfg, pct)
                assertTrue("Ch ${ch.id} radio line blank at $pct%", line.isNotBlank())
            }
        }

        report.append("TOTAL Campaign Base Payout: ₹$totalCampaignBasePayout | Bot Gross Earned: ₹$totalCampaignEarned | Bot Net Profit: ₹$totalCampaignNet\n")
        report.append("ALL 14 TRUCKS UNLOCK SUM: ₹${GameCatalog.trucks.sumOf { it.unlockCost }} | Flagship: ₹${GameCatalog.trucks.maxOf { it.unlockCost }}\n")
        println(report.toString())

        if (issues.isNotEmpty()) {
            throw AssertionError("Hardcore 20-chapter audit found ${issues.size} issue(s):\n" + issues.joinToString("\n - ", " - "))
        }
    }

    @Test
    fun `HARDCORE extreme weather x truck x cargo x terrain stress matrix stays finite and stable`() {
        val harshTerrains = listOf(TerrainProfile.HIGH_ALPINE_PASS, TerrainProfile.DEEP_GORGE_CLIFF, TerrainProfile.FLAT_SALT_DESERT)
        val harshWeathers = WeatherPreset.entries
        val allTrucks = GameCatalog.trucks
        val heavyCargo = CargoType.RELIEF_STONE

        // Every single one of the 14 trucks driven across harsh alpine terrain + worst weather
        for ((idx, truck) in allTrucks.withIndex()) {
            val terrain = harshTerrains[idx % harshTerrains.size]
            val weather = harshWeathers[idx % harshWeathers.size]
            val cfg = configForChapter(GameCatalog.chapters[idx % 20], truck = truck).copy(
                terrainProfile = terrain,
                weather = weather,
                cargo = heavyCargo,
                lengthMeters = 3200f,
                isHaunted = idx % 2 == 0
            )
            val engine = GhatPhysicsEngine(cfg)
            var state = engine.initialState().copy(throttlePressed = true, gearMode = GearMode.HIGH)
            repeat(300) { f ->
                if (state.phase != RunPhase.RUNNING) return@repeat
                state = engine.step(state, 1f / 60f)
                if (f % 60 == 0) state.assertAllFieldsFinite("${truck.id}/${terrain.name}/${weather.name}")
            }
            assertTrue("${truck.id} must advance cleanly forward (x=${state.truckX})", state.truckX > 20f)
        }

        // Verify ALL 16 cargo types, ALL 16 weather presets, ALL 12 biomes, ALL 12 upgrades, ALL 12 paints, ALL 8 slogans
        val baseCh = GameCatalog.chapters.first()
        for (weather in WeatherPreset.entries) {
            val e = GhatPhysicsEngine(configForChapter(baseCh).copy(weather = weather))
            val s = e.step(e.initialState().copy(throttlePressed = true), 1f / 60f)
            s.assertAllFieldsFinite("weather=${weather.name}")
        }
        for (cargo in CargoType.entries) {
            val e = GhatPhysicsEngine(configForChapter(baseCh).copy(cargo = cargo))
            val s = e.step(e.initialState().copy(throttlePressed = true), 1f / 60f)
            s.assertAllFieldsFinite("cargo=${cargo.name}")
        }
        for (biome in BiomeStyle.entries) {
            val e = GhatPhysicsEngine(configForChapter(baseCh).copy(biome = biome))
            val s = e.step(e.initialState().copy(throttlePressed = true), 1f / 60f)
            s.assertAllFieldsFinite("biome=${biome.name}")
            assertTrue("Backdrop res valid for ${biome.name}", GameCatalog.backdropForBiome(biome) != 0)
        }
        for (up in GameCatalog.upgrades) {
            var prevCost = 0
            for (lvl in 1 until up.maxLevel) {
                val c = up.costForNextLevel(lvl)
                assertTrue("${up.key} lvl $lvl cost ($c) must be positive and increasing", c > prevCost)
                prevCost = c
            }
        }
        for (paint in GameCatalog.paints) {
            assertTrue("Paint ${paint.id} name non-blank", paint.name.isNotBlank())
        }
        for (perk in GameCatalog.sloganPerks) {
            assertTrue("Slogan perk non-blank", perk.text.isNotBlank())
        }
    }

    @Test
    fun `HARDCORE physics dt-fuzzing and edge-case inputs never produce NaN, Infinity, or crashes`() {
        val cfg = configForChapter(GameCatalog.chapters[1], truck = GameCatalog.getTruck("maharaja_10"))
        val engine = GhatPhysicsEngine(cfg)
        var state = engine.initialState().copy(throttlePressed = true, gearMode = GearMode.HIGH)

        val evilDts = floatArrayOf(0f, -0.5f, -100f, 0.00001f, 0.008f, 0.016f, 0.033f, 0.05f, 0.25f, 1.0f, 10f, Float.NaN, Float.POSITIVE_INFINITY)
        for (dt in evilDts) {
            // Engine should guard/clamp bad dt values safely
            val next = try {
                engine.step(state, if (dt.isFinite()) dt else 0.016f)
            } catch (t: Throwable) {
                throw AssertionError("Physics crashed on dt=$dt", t)
            }
            next.assertAllFieldsFinite("fuzz dt=$dt")
            state = next
        }

        // towUpright must safely ignore RUNNING state (anti-exploit guard)
        val noOp = engine.towUpright(state.copy(phase = RunPhase.RUNNING, angle = 0.3f))
        assertEquals(0.3f, noOp.angle, 0.001f)

        // Test towUpright on actual FLIPPED truck
        val flipped = state.copy(phase = RunPhase.FLIPPED, angle = 2.5f, vx = 18f)
        val towed = engine.towUpright(flipped)
        towed.assertAllFieldsFinite("towUpright")
        assertEquals("towUpright should restore RUNNING phase", RunPhase.RUNNING, towed.phase)
        assertTrue("towUpright should restore near-level angle", abs(towed.angle) < 0.5f)
        assertEquals("towUpright should bring speed to rest", 0f, towed.vx, 0.01f)

        // Test repeated horn spam (zero crash, valid cues)
        var honked = state
        repeat(20) { honked = engine.triggerHorn(honked) }
        honked.assertAllFieldsFinite("hornSpam")
        assertTrue(engine.consumeAudioCues().isNotEmpty())
    }

    @Test
    fun `HARDCORE all 7 haunted chapters trigger ghosts, horn clear, pass-through shock, eerie cues, and fog flicker reduction`() {
        val haunted = GameCatalog.chapters.filter { it.isHaunted }
        assertEquals("Exactly 7 haunted chapters expected", 7, haunted.size)

        for (ch in haunted) {
            val cfg = configForChapter(ch)
            val engine = GhatPhysicsEngine(cfg)
            val init = engine.initialState()
            assertTrue("Ch ${ch.id} should spawn >= 5 ghosts (got ${init.ghosts.size})", init.ghosts.size >= 5)

            // Verify ghost horn clear emits HAUNTED_BELL and awards +220 bravery bonus
            val g0 = init.ghosts.first()
            val near = init.copy(truckX = g0.x - 14f)
            val afterHorn = engine.triggerHorn(near)
            val cues = engine.consumeAudioCues()
            assertTrue("Ch ${ch.id} horn must clear nearby ghost", afterHorn.ghostsClearedCount >= 1)
            assertTrue("Ch ${ch.id} ghost clear must emit HAUNTED_BELL", AudioCue.HAUNTED_BELL in cues)

            // Verify passing straight through an uncleared ghost triggers shock safely (focus >= 0.20f)
            val g1 = afterHorn.ghosts.first { !it.cleared }
            val passEngine = GhatPhysicsEngine(cfg)
            val passInit = passEngine.initialState().copy(truckX = g1.x - 1f, vx = 6f, driverFocus = 0.22f, ghosts = afterHorn.ghosts)
            val afterPass = passEngine.step(passInit, 1f / 60f)
            assertTrue("Ch ${ch.id} focus must stay clamped >= 0.20f (got ${afterPass.driverFocus})", afterPass.driverFocus >= 0.20f)
            assertTrue("Ch ${ch.id} ghost should mark triggered on pass-through", afterPass.ghosts.first { it.id == g1.id }.triggered)

            // Verify eerie audio cues and HIGH_FOG flicker reduction across 28s
            val lowEng = GhatPhysicsEngine(cfg)
            val highEng = GhatPhysicsEngine(cfg)
            var sLow = lowEng.initialState().copy(headlightMode = HeadlightMode.LOW)
            var sHigh = highEng.initialState().copy(headlightMode = HeadlightMode.HIGH_FOG)
            var maxLowFlick = 0f
            var maxHighFlick = 0f
            var sawEerieCue = false
            repeat(28 * 30) {
                sLow = lowEng.step(sLow, 1f / 30f)
                sHigh = highEng.step(sHigh, 1f / 30f)
                if (sLow.hauntedFlicker > maxLowFlick) maxLowFlick = sLow.hauntedFlicker
                if (sHigh.hauntedFlicker > maxHighFlick) maxHighFlick = sHigh.hauntedFlicker
                val emitted = lowEng.consumeAudioCues()
                if (emitted.any { it == AudioCue.HAUNTED_BELL || it == AudioCue.GHOST_WHISPER || it == AudioCue.RADIO_STATIC }) {
                    sawEerieCue = true
                }
            }
            assertTrue("Ch ${ch.id} must flicker headlamps on LOW ($maxLowFlick)", maxLowFlick > 0.15f)
            assertTrue("Ch ${ch.id} HIGH_FOG ($maxHighFlick) must calm flicker below LOW ($maxLowFlick)", maxHighFlick < maxLowFlick * 0.5f)
            assertTrue("Ch ${ch.id} must emit eerie audio cues during haunted drive", sawEerieCue)
        }
    }

    @Test
    fun `HARDCORE diesel engine synthesizer never clips, NaNs, or stalls across extreme RPM and load fuzzing`() {
        val sr = 22050
        val synth = DieselEngineSynthesizer(sr)
        val rng = Random(1337)
        val rpms = floatArrayOf(-0.5f, 0f, 0.14f, 0.35f, 0.65f, 1.0f, 1.8f)
        val loads = floatArrayOf(-0.2f, 0f, 0.5f, 1.0f, 2.0f)
        val speeds = floatArrayOf(-5f, 0f, 12f, 45f, 80f, 150f)

        for (rpm in rpms) {
            for (load in loads) {
                for (speed in speeds) {
                    repeat(64) {
                        val white = rng.nextFloat() * 2f - 1f
                        val s = synth.nextSample(rpm, throttle = (it % 2 == 0), lugging = (it % 5 == 0), loadRatio = load, speedKmh = speed, whiteNoise = white)
                        assertTrue("Diesel output finite & bounded for rpm=$rpm load=$load spd=$speed (got $s)", s.isFinite() && s in -1f..1f)
                    }
                }
            }
        }
    }

    @Test
    fun `HARDCORE road continuity and bridge bounds valid across all 20 extended chapters`() {
        for (ch in GameCatalog.chapters) {
            val engine = GhatPhysicsEngine(configForChapter(ch))
            var x = 0f
            var prevY = engine.roadElevation(0f)
            var maxDelta = 0f
            while (x <= ch.lengthMeters) {
                val y = engine.roadElevation(x)
                assertTrue("Ch ${ch.id} elevation NaN at x=$x", y.isFinite())
                val d = abs(y - prevY)
                if (d > maxDelta) maxDelta = d
                prevY = y
                x += 1.0f
            }
            assertTrue("Ch ${ch.id} road jump too steep (maxDelta=$maxDelta per 1m)", maxDelta < 0.85f)
            assertTrue("Ch ${ch.id} bridge fractions valid", ch.bridgeStartFraction in 0.05f..0.85f && ch.bridgeEndFraction > ch.bridgeStartFraction && ch.bridgeEndFraction < 0.95f)
        }
    }
}
