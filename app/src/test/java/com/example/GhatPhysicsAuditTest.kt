package com.example

import com.example.game.AudioCue
import com.example.game.BiomeStyle
import com.example.game.CameraMode
import com.example.game.CargoType
import com.example.game.DriveConfig
import com.example.game.DriveState
import com.example.game.GameCatalog
import com.example.game.GearMode
import com.example.game.GhatPhysicsEngine
import com.example.game.HazardType
import com.example.game.ParticleKind
import com.example.game.PitStopType
import com.example.game.RunPhase
import com.example.game.TrafficType
import com.example.game.TrafficVehicle
import com.example.game.WeatherPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Comprehensive JVM audit suite for the pure 2D Ghat Express physics engine:
 * - Zero drift / parking hold at spawn
 * - Fixed-timestep 120Hz sub-stepping stability & smoothness across all 3 rigs & variable frame times
 * - Road elevation continuity (zero blocky steps or cliff discontinuities)
 * - Multi-link progressive leaf spring deflection vs payload mass
 * - Rocky hairpin body roll, torsion bar stress, lateral G, asymmetric left/right leaf springs & recovery
 * - Suspension upgrade damping/roll reduction
 * - Anti-squat / anti-dive geometry
 * - Real collision recoil, hull damage, sparks, crash audio, and failure state
 * - Pneumatic air horn courtesy clear
 * - Deep mountain tunnel darkness transition
 * - Mistry Repair Yard restoration
 */
class GhatPhysicsAuditTest {

    private fun makeConfig(
        truckId: String = "ghat_king",
        cargo: CargoType = CargoType.BRASS_SPICES,
        biome: BiomeStyle = BiomeStyle.SANDSTONE,
        weather: WeatherPreset = WeatherPreset.GOLDEN_HOUR,
        upgrades: Map<String, Int> = emptyMap(),
        seed: Int = 101,
        lengthMeters: Float = 1200f,
        trafficCount: Int = 0
    ): DriveConfig = DriveConfig(
        chapterId = 1,
        title = "Audit Route",
        region = "Aravalli",
        lengthMeters = lengthMeters,
        basePayout = 2100,
        truck = GameCatalog.getTruck(truckId),
        biome = biome,
        weather = weather,
        cargo = cargo,
        seed = seed,
        mudCount = 0,
        floodCount = 0,
        herdCount = 0,
        rockfallCount = 0,
        trafficCount = trafficCount,
        hasTollNaka = false,
        bridgeStartFraction = 0.25f,
        bridgeEndFraction = 0.39f,
        coDriverIntro = "Audit",
        upgrades = upgrades,
        paintId = "terracotta",
        slogan = "HORN OK PLEASE",
        garlandEnabled = true,
        lotusTrimEnabled = true,
        escortConvoyEnabled = false
    )

    private fun DriveState.assertFinite(label: String) {
        assertTrue("$label truckX finite", truckX.isFinite())
        assertTrue("$label truckY finite", truckY.isFinite())
        assertTrue("$label vx finite", vx.isFinite())
        assertTrue("$label vy finite", vy.isFinite())
        assertTrue("$label angle finite", angle.isFinite())
        assertTrue("$label angVel finite", angVel.isFinite())
        assertTrue("$label bodyRollRad finite", bodyRollRad.isFinite())
        assertTrue("$label bodyRollVel finite", bodyRollVel.isFinite())
        assertTrue("$label torsionBarStress finite", torsionBarStress.isFinite())
        assertTrue("$label lateralG finite", lateralG.isFinite())
        assertTrue("$label antiSquatDiveRad finite", antiSquatDiveRad.isFinite())
        assertTrue("$label leafDeflections finite", leafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$label leftLeafDeflections finite", leftLeafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$label rightLeafDeflections finite", rightLeafDeflections.all { it.isFinite() && it in 0f..1f })
        assertTrue("$label shackleAngles finite", shackleAngles.all { it.isFinite() })
        assertTrue("$label shockExtensions finite", shockExtensions.all { it.isFinite() && it in 0f..1f })
    }

    @Test
    fun `default camera mode is pure smooth 2D SIDE_25D`() {
        val engine = GhatPhysicsEngine(makeConfig())
        val init = engine.initialState()
        assertEquals(CameraMode.SIDE_25D, init.cameraMode)
    }

    @Test
    fun `parked truck holds completely stationary with zero drift`() {
        val engine = GhatPhysicsEngine(makeConfig())
        var state = engine.initialState()
        val startX = state.truckX
        repeat(180) {
            state = engine.step(state, 1f / 60f)
        }
        state.assertFinite("parked")
        assertEquals("Parked truck vx must remain 0", 0f, state.vx, 0.0001f)
        assertEquals("Parked truck X must not drift", startX, state.truckX, 0.0001f)
        assertEquals("Parked body roll should remain level", 0f, state.bodyRollRad, 0.01f)
    }

    @Test
    fun `substepped stability and smooth frame motion across all trucks and variable frame rates`() {
        val dts = listOf(0.008f, 0.016f, 0.033f, 0.045f)
        for (truck in GameCatalog.trucks) {
            val engine = GhatPhysicsEngine(makeConfig(truckId = truck.id, cargo = CargoType.RELIEF_STONE))
            var state = engine.initialState().copy(throttlePressed = true, gearMode = GearMode.MID)
            var prevY = state.truckY
            var prevVx = state.vx
            var maxDeltaY = 0f
            var maxDeltaVx = 0f

            for (frame in 0 until 420) {
                val dt = dts[frame % dts.size]
                val next = engine.step(state, dt)
                if (next.phase != RunPhase.RUNNING) break
                next.assertFinite("${truck.id} frame $frame")
                assertTrue("${truck.id} body roll bounded", abs(next.bodyRollRad) <= 0.281f)
                assertTrue("${truck.id} pitch angle reasonable", abs(next.angle) < 1.35f)
                val dy = abs(next.truckY - prevY)
                val dvx = abs(next.vx - prevVx)
                if (dy > maxDeltaY) maxDeltaY = dy
                if (dvx > maxDeltaVx) maxDeltaVx = dvx
                prevY = next.truckY
                prevVx = next.vx
                state = next
            }
            assertTrue("${truck.id} should accelerate forward cleanly", state.truckX > 60f)
            assertTrue("${truck.id} vertical motion must stay smooth without snapping (maxDeltaY=$maxDeltaY)", maxDeltaY < 0.85f)
            assertTrue("${truck.id} longitudinal velocity must stay smooth without spikes (maxDeltaVx=$maxDeltaVx)", maxDeltaVx < 2.5f)
        }
    }

    @Test
    fun `road elevation curve is continuous with zero blocky steps across every chapter`() {
        for (ch in GameCatalog.chapters) {
            val cfg = makeConfig(
                biome = ch.biome,
                weather = ch.weather,
                cargo = ch.cargo,
                seed = ch.seed,
                lengthMeters = ch.lengthMeters
            ).copy(
                bridgeStartFraction = ch.bridgeStartFraction,
                bridgeEndFraction = ch.bridgeEndFraction
            )
            val engine = GhatPhysicsEngine(cfg)
            var x = 0f
            var prevH = engine.roadElevation(x)
            var maxStepDelta = 0f
            while (x <= ch.lengthMeters) {
                val h = engine.roadElevation(x)
                assertTrue("Chapter ${ch.id} elevation finite at x=$x", h.isFinite())
                val delta = abs(h - prevH)
                if (delta > maxStepDelta) maxStepDelta = delta
                prevH = h
                x += 0.75f
            }
            // Over a 0.75m horizontal sample step, continuous ghat road should never jump > 0.65m
            assertTrue("Chapter ${ch.id} road should be continuous (maxStep=$maxStepDelta)", maxStepDelta < 0.65f)
        }
    }

    @Test
    fun `heavy load deflects multi-link leaf springs more than light load at equilibrium`() {
        val lightEngine = GhatPhysicsEngine(makeConfig(truckId = "chota_hathi", cargo = CargoType.MARIGOLD_BASKETS))
        var lightState = lightEngine.initialState()
        repeat(150) { lightState = lightEngine.step(lightState, 1f / 60f) }

        val heavyEngine = GhatPhysicsEngine(makeConfig(truckId = "maharaja_10", cargo = CargoType.RELIEF_STONE))
        var heavyState = heavyEngine.initialState()
        repeat(150) { heavyState = heavyEngine.step(heavyState, 1f / 60f) }

        val lightAvgLeaf = lightState.leafDeflections.average().toFloat()
        val heavyAvgLeaf = heavyState.leafDeflections.average().toFloat()
        assertTrue("Light leaf equilibrium should be positive ($lightAvgLeaf)", lightAvgLeaf > 0.08f)
        assertTrue(
            "Heavy load should compress leaf springs noticeably more (heavy=$heavyAvgLeaf vs light=$lightAvgLeaf)",
            heavyAvgLeaf > lightAvgLeaf
        )
        assertTrue(
            "Shackle angle should swing positively under heavier load",
            heavyState.shackleAngles.average() > lightState.shackleAngles.average()
        )
    }

    @Test
    fun `rocky hairpin generates lateral G, body roll, torsion bar stress, asymmetric leaf springs, and recovers`() {
        val engine = GhatPhysicsEngine(makeConfig(truckId = "ghat_king", cargo = CargoType.BRASS_SPICES))
        val init = engine.initialState()
        assertTrue("Route must contain rocky hairpin zones", init.hairpinZones.isNotEmpty())
        val hp = init.hairpinZones.first()

        // Place truck right before hairpin at cruising speed
        var state = init.copy(
            truckX = hp.startX - 4f,
            truckY = engine.roadElevation(hp.startX - 4f) + 1.24f,
            vx = 13.5f,
            throttlePressed = true,
            gearMode = GearMode.HIGH
        )

        var sawHairpin = false
        var peakRoll = 0f
        var peakStress = 0f
        var peakLatG = 0f
        var maxLeafAsymmetry = 0f

        for (i in 0 until 260) {
            state = engine.step(state, 1f / 60f)
            if (state.inHairpin) sawHairpin = true
            peakRoll = maxOf(peakRoll, abs(state.bodyRollRad))
            peakStress = maxOf(peakStress, state.torsionBarStress)
            peakLatG = maxOf(peakLatG, abs(state.lateralG))
            val asym = state.leftLeafDeflections.indices.maxOf { idx ->
                abs(state.leftLeafDeflections[idx] - state.rightLeafDeflections[idx])
            }
            maxLeafAsymmetry = maxOf(maxLeafAsymmetry, asym)
            if (state.truckX > hp.endX + 18f) break
        }

        assertTrue("Truck must register inside hairpin zone", sawHairpin)
        assertTrue("Hairpin must induce lateral G ($peakLatG)", peakLatG > 0.12f)
        assertTrue("Hairpin must induce measurable body roll ($peakRoll rad)", peakRoll > 0.03f)
        assertTrue("Torsion bar must carry real stress ($peakStress)", peakStress > 0.12f)
        assertTrue("Left and right leaf springs must deflect asymmetrically ($maxLeafAsymmetry)", maxLeafAsymmetry > 0.04f)

        // Continue past hairpin on straight section and confirm torsion bar settles back down
        state = state.copy(truckX = hp.endX + 45f, truckY = engine.roadElevation(hp.endX + 45f) + 1.24f, throttlePressed = false, vx = 0f)
        repeat(150) { state = engine.step(state, 1f / 60f) }
        assertTrue(
            "Body roll must recover smoothly toward level after exiting hairpin (current=${abs(state.bodyRollRad)}, peak=$peakRoll)",
            abs(state.bodyRollRad) < peakRoll * 0.45f
        )
    }

    @Test
    fun `level 5 suspension upgrade reduces peak body roll in identical hairpin turn`() {
        fun peakRollForLevel(level: Int): Float {
            val engine = GhatPhysicsEngine(
                makeConfig(truckId = "ghat_king", upgrades = mapOf("suspension" to level))
            )
            val init = engine.initialState()
            val hp = init.hairpinZones.first()
            var state = init.copy(
                truckX = hp.startX,
                truckY = engine.roadElevation(hp.startX) + 1.24f,
                vx = 14f,
                throttlePressed = true,
                gearMode = GearMode.HIGH
            )
            var peak = 0f
            repeat(180) {
                state = engine.step(state, 1f / 60f)
                peak = maxOf(peak, abs(state.bodyRollRad))
            }
            return peak
        }

        val lvl1Peak = peakRollForLevel(1)
        val lvl5Peak = peakRollForLevel(5)
        assertTrue(
            "Level 5 suspension torsion bar should limit body roll below Level 1 (lvl5=$lvl5Peak vs lvl1=$lvl1Peak)",
            lvl5Peak < lvl1Peak
        )
    }

    @Test
    fun `anti-squat accelerates nose up and anti-dive brakes nose down`() {
        val engine = GhatPhysicsEngine(makeConfig())
        var accel = engine.initialState().copy(vx = 5f, throttlePressed = true, gearMode = GearMode.FIRST)
        repeat(40) { accel = engine.step(accel, 1f / 60f) }
        assertTrue("Accelerating should produce positive anti-squat (${accel.antiSquatDiveRad})", accel.antiSquatDiveRad > 0.01f)

        var brake = accel.copy(throttlePressed = false, brakePressed = true, vx = 10f)
        repeat(45) { brake = engine.step(brake, 1f / 60f) }
        assertTrue("Braking should produce negative anti-dive (${brake.antiSquatDiveRad})", brake.antiSquatDiveRad < -0.01f)
    }

    @Test
    fun `head-on bus collision causes recoil, hull damage, sparks, audio, and eventual failure`() {
        val engine = GhatPhysicsEngine(makeConfig(truckId = "ghat_king", trafficCount = 0))
        val init = engine.initialState()
        val oncomingBus = TrafficVehicle(
            id = 99,
            type = TrafficType.STATE_BUS,
            x = init.truckX + 4.0f,
            speedMs = -8f,
            isOncoming = true,
            laneX = 0.44f
        )
        var state = init.copy(
            vx = 13f,
            throttlePressed = true,
            traffic = listOf(oncomingBus)
        )
        val startVx = state.vx
        var sawSpark = false
        var sawCrashCue = false
        repeat(20) {
            state = engine.step(state, 1f / 60f)
            if (state.particles.any { it.kind == ParticleKind.SPARK }) sawSpark = true
            if (engine.consumeAudioCues().any { it == AudioCue.CRASH_HEAVY || it == AudioCue.CRASH_LIGHT }) sawCrashCue = true
        }
        assertTrue("Hull health must drop on bus collision (${state.hullHealth})", state.hullHealth < 0.85f)
        assertTrue("Velocity must recoil on collision (after=${state.vx} vs before=$startVx)", state.vx < startVx * 0.7f)
        assertTrue("Screen shake must fire on collision", state.screenShake > 0.2f)
        assertTrue("Collision must spawn spark particles", sawSpark)
        assertTrue("Collision must emit crash audio cue", sawCrashCue)

        // Repeated impacts drain hull to 0 and fail the run cleanly
        var failing = state.copy(hullHealth = 0.08f, crashCooldown = 0f, vx = 13f, traffic = listOf(oncomingBus.copy(x = state.truckX + 2.5f)))
        repeat(10) {
            failing = engine.step(failing, 1f / 60f)
        }
        assertEquals(0f, failing.hullHealth, 0.001f)
        assertEquals(RunPhase.FAILED, failing.phase)
    }

    @Test
    fun `air horn emits cue and clears nearby herd with courtesy reward`() {
        val engine = GhatPhysicsEngine(makeConfig(truckId = "maharaja_10"))
        val init = engine.initialState()
        val herd = com.example.game.RoadHazard(
            id = 7,
            type = HazardType.CROSSING_HERD,
            startX = init.truckX + 22f,
            length = 10f
        )
        val withHerd = init.copy(hazards = listOf(herd))
        val afterHorn = engine.triggerHorn(withHerd)
        val cues = engine.consumeAudioCues()

        assertTrue("Triple horn should emit HORN_TRIPLE for Maharaja 10W", AudioCue.HORN_TRIPLE in cues)
        assertTrue("Courtesy chime should play when clearing herd", AudioCue.COURTESY_CHIME in cues)
        assertTrue("Herd should be marked cleared", afterHorn.hazards.first().cleared)
        assertEquals(1, afterHorn.courtesyClearedCount)
    }

    @Test
    fun `entering deep mountain tunnel triggers inTunnel and darkness buildup`() {
        val engine = GhatPhysicsEngine(makeConfig())
        val init = engine.initialState()
        assertTrue("Route must generate mountain tunnels", init.tunnels.isNotEmpty())
        val tunnel = init.tunnels.first()
        var state = init.copy(
            truckX = tunnel.startX + 18f,
            truckY = engine.roadElevation(tunnel.startX + 18f) + 1.24f,
            vx = 4f
        )
        repeat(90) { state = engine.step(state, 1f / 60f) }
        assertTrue("Must detect truck inside tunnel", state.inTunnel)
        assertTrue("Tunnel darkness must accumulate (${state.tunnelDarkness})", state.tunnelDarkness > 0.7f)
    }

    @Test
    fun `mistry repair yard restores hull, tires, straps, and cleans rust`() {
        val engine = GhatPhysicsEngine(makeConfig())
        val init = engine.initialState()
        val yard = init.pitStops.first { it.type == PitStopType.REPAIR_YARD }
        val damaged = init.copy(
            truckX = yard.x,
            activePitStop = yard,
            hullHealth = 0.32f,
            tireHealth = 0.40f,
            strapIntegrity = 0.28f,
            rustLevel = 0.85f
        )
        val repaired = engine.activatePitStop(damaged)
        assertEquals(1.0f, repaired.hullHealth, 0.001f)
        assertEquals(1.0f, repaired.tireHealth, 0.001f)
        assertEquals(1.0f, repaired.strapIntegrity, 0.001f)
        assertTrue("Repair yard should wash away rust (${repaired.rustLevel})", repaired.rustLevel < 0.05f)
        assertFalse("Used pit stop should be flagged used", !repaired.pitStops.first { it.id == yard.id }.used)
        assertEquals(1.0f, repaired.engineOilHealth, 0.001f)
        assertTrue("Repair yard restores driver health", repaired.driverHealth > 0.9f)
    }

    @Test
    fun `catalog expansion covers all of India with rich variety`() {
        assertEquals("Should have 14 trucks in fleet", 14, GameCatalog.trucks.size)
        assertEquals("Should have 12 All-India biomes", 12, BiomeStyle.entries.size)
        assertEquals("Should have 16 universal weather presets", 16, WeatherPreset.entries.size)
        assertEquals("Should have 20 curated famous and haunted story chapters", 20, GameCatalog.chapters.size)
        assertEquals("Should have 16 cargo contracts", 16, CargoType.entries.size)
        assertEquals("Should have 12 tuning upgrades", 12, GameCatalog.upgrades.size)
        assertEquals("Should have 12 patterned folk-art liveries", 12, GameCatalog.paints.size)
        assertEquals("Should have 8 slogan perks", 8, GameCatalog.sloganPerks.size)
    }

    @Test
    fun `hitting crossing cattle herd inflicts real heavy hull and driver damage`() {
        val engine = GhatPhysicsEngine(makeConfig(truckId = "chota_hathi"))
        val init = engine.initialState()
        val herd = com.example.game.RoadHazard(
            id = 42,
            type = HazardType.CROSSING_HERD,
            startX = init.truckX + 1.5f,
            length = 8f
        )
        var state = init.copy(vx = 14f, throttlePressed = true, hazards = listOf(herd))
        repeat(15) { state = engine.step(state, 1f / 60f) }
        assertTrue("Hitting herd must visibly damage truck hull (${state.hullHealth})", state.hullHealth < 0.78f)
        assertTrue("Hitting herd must injure driver (${state.driverHealth})", state.driverHealth < 0.92f)
        assertTrue("Crash counter must increment", state.crashCount >= 1)
    }

    @Test
    fun `severe crash kills driver and sets driverDeceased with FAILED phase`() {
        val engine = GhatPhysicsEngine(makeConfig(truckId = "chota_hathi"))
        val init = engine.initialState()
        val oncomingBus = TrafficVehicle(
            id = 88,
            type = TrafficType.STATE_BUS,
            x = init.truckX + 2.6f,
            speedMs = -10f,
            isOncoming = true,
            laneX = 0.44f
        )
        var state = init.copy(
            driverHealth = 0.12f,
            hullHealth = 0.65f,
            vx = 16f,
            crashCooldown = 0f,
            traffic = listOf(oncomingBus)
        )
        repeat(12) { state = engine.step(state, 1f / 60f) }
        assertEquals("Driver health should hit 0", 0f, state.driverHealth, 0.001f)
        assertTrue("driverDeceased flag must be true", state.driverDeceased)
        assertEquals(RunPhase.FAILED, state.phase)
    }

    @Test
    fun `armor upgrade reduces hull and driver damage and torsion reduces roll`() {
        fun crashHullRemaining(armorLvl: Int): Float {
            val engine = GhatPhysicsEngine(makeConfig(truckId = "ghat_king", upgrades = mapOf("armor" to armorLvl)))
            val init = engine.initialState()
            val bus = TrafficVehicle(
                id = 77,
                type = TrafficType.STATE_BUS,
                x = init.truckX + 2.8f,
                speedMs = -8f,
                isOncoming = true,
                laneX = 0.44f
            )
            var st = init.copy(vx = 14f, traffic = listOf(bus))
            repeat(15) { st = engine.step(st, 1f / 60f) }
            return st.hullHealth
        }
        assertTrue("Armor Lv 5 must protect hull better than Lv 1", crashHullRemaining(5) > crashHullRemaining(1))

        fun peakRollForTorsion(torsionLvl: Int): Float {
            val engine = GhatPhysicsEngine(makeConfig(truckId = "ghat_king", upgrades = mapOf("torsion" to torsionLvl)))
            val init = engine.initialState()
            val hp = init.hairpinZones.first()
            var st = init.copy(truckX = hp.startX, truckY = engine.roadElevation(hp.startX) + 1.24f, vx = 14f, throttlePressed = true, gearMode = GearMode.HIGH)
            var peak = 0f
            repeat(160) {
                st = engine.step(st, 1f / 60f)
                peak = maxOf(peak, abs(st.bodyRollRad))
            }
            return peak
        }
        assertTrue("Torsion Lv 5 must limit body roll below Lv 1", peakRollForTorsion(5) < peakRollForTorsion(1))
    }

    @Test
    fun `slogan perks affect toll discount and delivery bonus`() {
        val normalPerk = GameCatalog.getSloganPerk("HORN OK PLEASE")
        val permitPerk = GameCatalog.getSloganPerk("PROUDLY MADE IN INDIA")
        val payoutPerk = GameCatalog.getSloganPerk("शुभ लाभ • SHUBH LAABH")
        assertTrue("HORN OK PLEASE must boost horn reach", normalPerk.hornReachBonus > 0f)
        assertTrue("PROUDLY MADE IN INDIA must discount toll fees", permitPerk.tollDiscount > 0.1f)
        assertTrue("SHUBH LAABH must boost delivery payout", payoutPerk.payoutBonus > 0.05f)

        val engine = GhatPhysicsEngine(makeConfig().copy(slogan = "शुभ लाभ • SHUBH LAABH", hasTollNaka = false))
        val init = engine.initialState()
        val endState = init.copy(truckX = init.config.lengthMeters + 1f, vx = 6f)
        val delivered = engine.step(endState, 1f / 60f)
        assertEquals(RunPhase.DELIVERED, delivered.phase)
        assertTrue("Delivery result should calculate positive payout", (delivered.deliveryResult?.totalEarned ?: 0) > 2000)
    }

    @Test
    fun `heatwave runs hotter than snow squall`() {
        val hotEngine = GhatPhysicsEngine(makeConfig(weather = WeatherPreset.HEATWAVE))
        val coldEngine = GhatPhysicsEngine(makeConfig(weather = WeatherPreset.SNOW_SQUALL))
        var hotState = hotEngine.initialState().copy(throttlePressed = true, gearMode = GearMode.LOW)
        var coldState = coldEngine.initialState().copy(throttlePressed = true, gearMode = GearMode.LOW)
        repeat(240) {
            hotState = hotEngine.step(hotState, 1f / 60f)
            coldState = coldEngine.step(coldState, 1f / 60f)
        }
        assertTrue("HEATWAVE coolant heat (${hotState.coolantHeat}) must exceed SNOW_SQUALL (${coldState.coolantHeat})", hotState.coolantHeat > coldState.coolantHeat)
    }

    @Test
    fun `prologue storybook has 5 monochrome pages and all 20 ghats have 5-page B&W story briefings`() {
        assertEquals("Prologue must have 5 story pages", 5, GameCatalog.prologuePages.size)
        GameCatalog.prologuePages.forEachIndexed { idx, page ->
            assertEquals(idx + 1, page.pageNumber)
            assertTrue(page.title.isNotBlank())
            assertTrue(page.narration.length > 40)
            assertTrue(page.imageRes != 0)
        }
        val missionTypes = GameCatalog.chapters.map { it.missionType }.toSet()
        assertTrue("All 20 ghats should feature diverse mission types (${missionTypes.size})", missionTypes.size >= 9)
        val hauntedCount = GameCatalog.chapters.count { it.isHaunted }
        assertTrue("Should feature at least 7 haunted Indian ghats ($hauntedCount)", hauntedCount >= 7)
        GameCatalog.chapters.forEach { ch ->
            assertTrue("Ch ${ch.id} needs storyTitle", ch.storyTitle.isNotBlank())
            assertTrue("Ch ${ch.id} needs storyOpening", ch.storyOpening.isNotBlank())
            assertTrue("Ch ${ch.id} needs storyClosing", ch.storyClosing.isNotBlank())
            assertTrue("Ch ${ch.id} needs missionObjectiveLabel", ch.missionObjectiveLabel.isNotBlank())
            val briefing = GameCatalog.chapterStoryPages(ch)
            assertEquals("Ch ${ch.id} must have 5-page B&W paper briefing", 5, briefing.size)
            briefing.forEachIndexed { idx, p ->
                assertEquals(idx + 1, p.pageNumber)
                assertTrue(p.narration.length > 35)
                assertTrue(p.imageRes != 0)
            }
        }
    }

    @Test
    fun `terrain profiles produce distinct road elevations matching geography`() {
        fun elevSwing(profile: com.example.game.TerrainProfile): Float {
            val eng = GhatPhysicsEngine(makeConfig().copy(terrainProfile = profile, seed = 42, lengthMeters = 1000f))
            var minH = Float.MAX_VALUE
            var maxH = -Float.MAX_VALUE
            var x = 0f
            while (x <= 1000f) {
                val h = eng.roadElevation(x)
                if (h < minH) minH = h
                if (h > maxH) maxH = h
                x += 5f
            }
            return maxH - minH
        }
        val flatSwing = elevSwing(com.example.game.TerrainProfile.FLAT_SALT_DESERT)
        val alpineSwing = elevSwing(com.example.game.TerrainProfile.HIGH_ALPINE_PASS)
        val gorgeSwing = elevSwing(com.example.game.TerrainProfile.DEEP_GORGE_CLIFF)
        assertTrue("High alpine pass ($alpineSwing) must swing steeper than flat desert ($flatSwing)", alpineSwing > flatSwing * 2.2f)
        assertTrue("Deep gorge cliff ($gorgeSwing) must swing steeper than flat desert ($flatSwing)", gorgeSwing > flatSwing * 1.8f)
    }

    @Test
    fun `playable tutorial spawns deterministic 1400m layout and protects driver and hull`() {
        val tutCfg = makeConfig(lengthMeters = 1400f).copy(isTutorialRun = true, herdCount = 2)
        val engine = GhatPhysicsEngine(tutCfg)
        val init = engine.initialState()
        val herdPositions = init.hazards.filter { it.type == HazardType.CROSSING_HERD }.map { it.startX }
        assertTrue("Tutorial should place crossing herds deterministically at 160m and 830m ($herdPositions)", herdPositions.contains(160f) && herdPositions.contains(830f))
        assertTrue("Tutorial should include a deterministic mud pit at 340m", init.hazards.any { it.type == HazardType.MUD_PIT && it.startX == 340f })
        assertTrue("Tutorial should include a deterministic flood dip at 580m", init.hazards.any { it.type == HazardType.FLOOD_DIP && it.startX == 580f })
        assertTrue("Tutorial should include a deterministic rockfall at 940m", init.hazards.any { it.type == HazardType.ROCKFALL && it.startX == 940f })
        assertTrue("Tutorial should include the Training Surang tunnel", init.tunnels.any { it.startX == 310f && it.endX == 430f })
        assertTrue("Tutorial should include a Diesel Pump pit stop", init.pitStops.any { it.type == com.example.game.PitStopType.DIESEL_PUMP })
        assertTrue("Tutorial should include a Chai Dhaba pit stop", init.pitStops.any { it.type == com.example.game.PitStopType.CHAI_DHABA })
        assertTrue("Tutorial should include a Toll Plaza pit stop", init.pitStops.any { it.type == com.example.game.PitStopType.TOLL_NAKA })
        assertTrue("Tutorial should include a Repair Yard pit stop", init.pitStops.any { it.type == com.example.game.PitStopType.REPAIR_YARD })

        val bus = TrafficVehicle(
            id = 55,
            type = TrafficType.STATE_BUS,
            x = init.truckX + 2.5f,
            speedMs = -10f,
            isOncoming = true,
            laneX = 0.44f
        )
        var st = init.copy(driverHealth = 0.8f, hullHealth = 0.72f, vx = 16f, traffic = listOf(bus))
        repeat(15) { st = engine.step(st, 1f / 60f) }
        assertTrue("Tutorial must protect driver health (>=0.75, got ${st.driverHealth})", st.driverHealth >= 0.75f)
        assertTrue("Tutorial must protect hull health (>=0.70, got ${st.hullHealth})", st.hullHealth >= 0.70f)
        assertFalse("Tutorial must never kill the driver", st.driverDeceased)
    }

    @Test
    fun `crates stay firmly grounded without floating or dancing during normal mountain drive`() {
        val engine = GhatPhysicsEngine(makeConfig(truckId = "ghat_king", cargo = CargoType.SOLAR_PANELS))
        val cols = engine.initialState().config.truck.crateColumns
        var st = engine.initialState().copy(throttlePressed = true, gearMode = GearMode.HIGH)
        repeat(320) {
            st = engine.step(st, 1f / 60f)
            st.crates.filter { !it.fallen }.forEach { c ->
                val rowBase = ((c.id - 1) / cols) * 0.72f
                val lift = c.localY - rowBase
                assertTrue("Crate ${c.id} must not float/dance (lift=$lift)", lift in -0.001f..0.18f)
            }
        }
    }

    @Test
    fun `dynamic weather evolves across route progress with bounded hail dust wind and rain`() {
        val hailEngine = GhatPhysicsEngine(makeConfig(weather = WeatherPreset.HAILSTORM))
        var st1 = hailEngine.initialState().copy(truckX = 80f)
        st1 = hailEngine.step(st1, 1f / 60f)
        var st2 = st1.copy(truckX = 620f, elapsedTime = 24f)
        st2 = hailEngine.step(st2, 1f / 60f)
        assertTrue("Hailstorm must produce live hail (${st1.liveHail})", st1.liveHail > 0.3f)
        assertTrue("Hailstorm must produce wind gusts (${st1.liveWindGustMs})", st1.liveWindGustMs > 2f)
        assertTrue("Live weather should remain bounded", st2.liveRain in 0f..1f && st2.liveHail in 0f..1f && st2.liveFog in 0f..1f)

        val dustEngine = GhatPhysicsEngine(makeConfig(weather = WeatherPreset.DUST_STORM))
        var ds = dustEngine.initialState()
        ds = dustEngine.step(ds, 1f / 60f)
        assertTrue("Dust storm must produce live dust (${ds.liveDust})", ds.liveDust > 0.4f)
    }

    @Test
    fun `exhaust smoke inside mountain tunnels stays strictly below the ceiling slab`() {
        val tutCfg = makeConfig(lengthMeters = 900f).copy(isTutorialRun = true)
        val engine = GhatPhysicsEngine(tutCfg)
        val init = engine.initialState()
        val tunnel = init.tunnels.first()
        var st = init.copy(
            truckX = tunnel.startX + 35f,
            truckY = engine.roadElevation(tunnel.startX + 35f) + 1.24f,
            vx = 10f,
            throttlePressed = true,
            gearMode = GearMode.HIGH
        )
        var sawExhaust = false
        repeat(180) {
            st = engine.step(st, 1f / 60f)
            val tunnelSmoke = st.particles.filter {
                (it.kind == ParticleKind.EXHAUST || it.kind == ParticleKind.STEAM) &&
                    it.x in tunnel.startX..tunnel.endX
            }
            if (tunnelSmoke.isNotEmpty()) sawExhaust = true
            tunnelSmoke.forEach { p ->
                assertTrue(
                    "Smoke inside tunnel clipped ceiling (y=${p.y}, size=${p.size}, sum=${p.y + p.size})",
                    p.y + p.size <= 4.95f
                )
            }
        }
        assertTrue("Truck throttling inside tunnel should emit exhaust smoke", sawExhaust)
    }

    @Test
    fun `braking emits brake squeal while clamping and release hiss when lifting pedal`() {
        val engine = GhatPhysicsEngine(makeConfig())
        var st = engine.initialState().copy(vx = 12f, brakePressed = true, brakeAudioCooldown = 0f)
        st = engine.step(st, 1f / 60f)
        val brakingCues = engine.consumeAudioCues()
        assertTrue("Braking at speed must emit BRAKE_SQUEAL ($brakingCues)", com.example.game.AudioCue.BRAKE_SQUEAL in brakingCues)

        st = st.copy(brakePressed = false, wasBrakePressed = true, brakeAudioCooldown = 0f, vx = 9f)
        engine.step(st, 1f / 60f)
        val releaseCues = engine.consumeAudioCues()
        assertTrue("Releasing brake must emit BRAKE_RELEASE_HISS ($releaseCues)", com.example.game.AudioCue.BRAKE_RELEASE_HISS in releaseCues)
    }

    @Test
    fun `timed mission fails on deadline and convoy honk mission awards bonus on delivery`() {
        val timedCfg = makeConfig().copy(
            missionType = com.example.game.MissionType.TIMED_RELIEF,
            missionTimeLimitSec = 60f
        )
        val timedEngine = GhatPhysicsEngine(timedCfg)
        val lateState = timedEngine.initialState().copy(elapsedTime = 62f, truckX = 200f)
        val failed = timedEngine.step(lateState, 1f / 60f)
        assertEquals(RunPhase.FAILED, failed.phase)
        assertTrue((failed.failReason ?: "").contains("Deadline"))

        val honkCfg = makeConfig().copy(
            missionType = com.example.game.MissionType.CONVOY_HONK,
            missionTargetInt = 4,
            storyClosing = "Festival arch cleared!"
        )
        val honkEngine = GhatPhysicsEngine(honkCfg)
        val doneState = honkEngine.initialState().copy(
            truckX = honkCfg.lengthMeters + 1f,
            courtesyClearedCount = 4,
            vx = 6f
        )
        val delivered = honkEngine.step(doneState, 1f / 60f)
        assertEquals(RunPhase.DELIVERED, delivered.phase)
        assertTrue("Convoy honk mission should pass", delivered.deliveryResult?.missionPassed == true)
        assertTrue("Convoy honk mission should award bonus", (delivered.deliveryResult?.missionBonus ?: 0) > 0)
        assertEquals("Festival arch cleared!", delivered.deliveryResult?.storyClosing)
    }

    @Test
    fun `cargo weight increases total tonnage, rear axle load share, and tire squish`() {
        val lightEngine = GhatPhysicsEngine(makeConfig(truckId = "chota_hathi", cargo = CargoType.MARIGOLD_BASKETS))
        val heavyEngine = GhatPhysicsEngine(makeConfig(truckId = "maharaja_10", cargo = CargoType.RELIEF_STONE))
        val lightInit = lightEngine.initialState()
        val heavyInit = heavyEngine.initialState()

        assertTrue("Heavy cargo truck must weigh more (${heavyInit.totalLoadTonnes}t vs ${lightInit.totalLoadTonnes}t)",
            heavyInit.totalLoadTonnes > lightInit.totalLoadTonnes + 5f)
        assertTrue("Heavy cargo must increase tire squish (${heavyInit.cargoTireSquish} vs ${lightInit.cargoTireSquish})",
            heavyInit.cargoTireSquish > lightInit.cargoTireSquish)
        assertTrue("Rear axle load share must exceed 50% when loaded (${heavyInit.rearAxleLoadShare})",
            heavyInit.rearAxleLoadShare > 0.50f)
    }

    @Test
    fun `routes generate varied Indian road surfaces including kacha dirt road and bailey bridge`() {
        val cfg = makeConfig().copy(lengthMeters = 1800f)
        val engine = GhatPhysicsEngine(cfg)
        val init = engine.initialState()
        val types = init.roadSurfaces.map { it.type }.toSet()
        assertTrue("Route must include NH_HIGHWAY", com.example.game.RoadSurfaceType.NH_HIGHWAY in types)
        assertTrue("Route must include KACHA_DIRT village track", com.example.game.RoadSurfaceType.KACHA_DIRT in types)
        assertTrue("Route must include BAILEY_BRIDGE crossing", com.example.game.RoadSurfaceType.BAILEY_BRIDGE in types)
        assertTrue("Kacha dirt must have lower grip than smooth highway",
            com.example.game.RoadSurfaceType.KACHA_DIRT.gripMul < com.example.game.RoadSurfaceType.NH_HIGHWAY.gripMul)
    }

    @Test
    fun `closed toll plaza blocks slow approach and levies 1000 to 2500 rupee fine on high speed ram`() {
        val cfg = makeConfig().copy(hasTollNaka = true, lengthMeters = 1600f)
        val engine = GhatPhysicsEngine(cfg)
        val init = engine.initialState()
        val toll = init.pitStops.first { it.type == com.example.game.PitStopType.TOLL_NAKA }
        val nose = (cfg.truck.bedStartOffset + cfg.truck.bedLength + cfg.truck.cabLength * 0.85f).coerceAtLeast(2.4f)

        // Low-speed approach stops physically before boom without snapping it
        var slowState = init.copy(
            truckX = toll.x - 1.15f - nose - 0.1f,
            truckY = engine.roadElevation(toll.x - 2f) + 1.24f,
            vx = 2.0f, // 7.2 km/h
            throttlePressed = true
        )
        repeat(20) { slowState = engine.step(slowState, 1f / 60f) }
        val slowToll = slowState.pitStops.first { it.type == com.example.game.PitStopType.TOLL_NAKA }
        assertTrue("Closed toll boom must NOT snap at slow speed", !slowToll.snappedBarrier)
        assertTrue("Closed toll must clamp truck nose ahead of boom", slowState.truckX + nose <= toll.x - 1.10f)
        assertEquals("No fine should be levied on polite slow stop", 0, slowState.tollFineTotal)

        // High-speed ram snaps barrier and levies heavy ₹1,000–₹2,500 fine + hull damage
        val fastState = init.copy(
            truckX = toll.x - 1.15f - nose + 0.05f,
            truckY = engine.roadElevation(toll.x - 2f) + 1.24f,
            vx = 12.0f, // 43.2 km/h
            throttlePressed = true
        )
        val rammed = engine.step(fastState, 1f / 60f)
        val rammedToll = rammed.pitStops.first { it.type == com.example.game.PitStopType.TOLL_NAKA }
        assertTrue("Ramming closed toll boom at speed must snap barrier", rammedToll.snappedBarrier)
        assertTrue("Ramming fine must be between 1000 and 2500 (actual=${rammed.tollFineTotal})",
            rammed.tollFineTotal in 1000..2500)
        assertTrue("Ramming barrier must damage truck hull", rammed.hullHealth < 1.0f)
    }

    @Test
    fun `heavy loaded 10-wheel truck climbs alpine kacha mud section without stalling`() {
        val cfg = makeConfig(
            truckId = "maharaja_10",
            cargo = CargoType.RELIEF_STONE,
            lengthMeters = 1400f
        ).copy(
            terrainProfile = com.example.game.TerrainProfile.HIGH_ALPINE_PASS,
            weather = WeatherPreset.MONSOON,
            mudCount = 0
        )
        val engine = GhatPhysicsEngine(cfg)
        val init = engine.initialState()
        val kachaZone = com.example.game.RoadSurfaceSegment(
            startX = 40f,
            endX = 280f,
            type = com.example.game.RoadSurfaceType.KACHA_DIRT
        )
        val mudPit = com.example.game.RoadHazard(
            id = 501,
            type = HazardType.MUD_PIT,
            startX = 95f,
            length = 28f,
            laneCenter = -0.35f,
            laneHalfWidth = 0.65f
        )
        var state = init.copy(
            truckX = 50f,
            truckY = engine.roadElevation(50f) + 1.24f,
            vx = 2.0f,
            throttlePressed = true,
            gearMode = GearMode.LOW,
            roadSurfaces = listOf(kachaZone),
            hazards = listOf(mudPit)
        )
        var sawMud = false
        repeat(1080) {
            state = engine.step(state, 1f / 60f)
            if (state.activeHazardLabel == "MUD PIT") sawMud = true
            state.assertFinite("heavy alpine mud climb")
        }
        assertTrue("Test should drive across the mud pit", sawMud)
        assertTrue(
            "Heavy 10W truck must climb past the mud pit on HIGH_ALPINE_PASS without stalling (x=${state.truckX}, vx=${state.vx})",
            state.truckX > 125f && state.vx > 0.5f
        )
    }

    @Test
    fun `paying unpaid toll plaza lifts barrier immediately, clears alert, and lets truck accelerate past boom`() {
        val cfg = makeConfig().copy(hasTollNaka = true, lengthMeters = 1600f)
        val engine = GhatPhysicsEngine(cfg)
        val init = engine.initialState()
        val toll = init.pitStops.first { it.type == PitStopType.TOLL_NAKA }
        val nose = (cfg.truck.bedStartOffset + cfg.truck.bedLength + cfg.truck.cabLength * 0.85f).coerceIn(2.4f, 5.2f)

        var blocked = init.copy(
            truckX = toll.x - 1.15f - nose - 0.15f,
            truckY = engine.roadElevation(toll.x - 2f) + 1.24f,
            vx = 1.5f,
            throttlePressed = true
        )
        repeat(25) { blocked = engine.step(blocked, 1f / 60f) }
        assertTrue("Closed toll should flag tollBlockedAlert when approached", blocked.tollBlockedAlert)
        assertTrue("Active pit stop should lock onto unpaid Toll Naka", blocked.activePitStop?.id == toll.id)

        val paid = engine.activatePitStop(blocked)
        val paidToll = paid.pitStops.first { it.id == toll.id }
        assertTrue("Paying toll must mark it used", paidToll.used)
        assertTrue("Paying toll must lift barrier immediately to >= 0.55 (actual=${paidToll.barrierLift})", paidToll.barrierLift >= 0.55f)

        var moving = paid.copy(throttlePressed = true, brakePressed = false)
        repeat(150) { moving = engine.step(moving, 1f / 60f) }
        assertFalse("Paid toll must clear tollBlockedAlert", moving.tollBlockedAlert)
        assertTrue(
            "Truck must accelerate cleanly past paid toll boom (nose=${moving.truckX + nose}, tollX=${toll.x})",
            moving.truckX + nose > toll.x + 2f
        )
    }

    @Test
    fun `releasing brake at moderate speed emits pneumatic brake release hiss`() {
        val engine = GhatPhysicsEngine(makeConfig())
        val st = engine.initialState().copy(
            vx = 2.0f,
            brakePressed = false,
            wasBrakePressed = true,
            brakeAudioCooldown = 0.5f
        )
        engine.step(st, 1f / 60f)
        val cues = engine.consumeAudioCues()
        assertTrue(
            "Releasing brake at 2.0 m/s must emit BRAKE_RELEASE_HISS ($cues)",
            AudioCue.BRAKE_RELEASE_HISS in cues
        )
    }

    @Test
    fun `all 14 fleet trucks have unique Indian body styles and distinct showroom colors`() {
        val styles = GameCatalog.trucks.map { it.bodyStyle }.toSet()
        val colors = GameCatalog.trucks.map { it.showroomBodyColor }.toSet()
        assertEquals(
            "Every vehicle in the 14-truck fleet must have a unique TruckBodyStyle silhouette",
            GameCatalog.trucks.size,
            styles.size
        )
        assertEquals(
            "Every TruckBodyStyle entry must be represented in the fleet",
            com.example.game.TruckBodyStyle.entries.size,
            styles.size
        )
        assertEquals(
            "Every truck must have a distinct factory showroom body color",
            GameCatalog.trucks.size,
            colors.size
        )
    }

    @Test
    fun `diesel engine synthesizer produces impulsive combustion pulses distinct from smooth sine wave`() {
        val sr = 22050
        val idleSynth = com.example.audio.DieselEngineSynthesizer(sr)
        val revSynth = com.example.audio.DieselEngineSynthesizer(sr)
        val lugSynth = com.example.audio.DieselEngineSynthesizer(sr)
        val rng = java.util.Random(42)

        fun measure(synth: com.example.audio.DieselEngineSynthesizer, rpm: Float, throttle: Boolean, lugging: Boolean, speed: Float): Pair<Double, Double> {
            var sumSq = 0.0
            var peak = 0.0
            val count = sr // 1 full second
            for (i in 0 until count) {
                val n = rng.nextFloat() * 2f - 1f
                val s = synth.nextSample(rpm, throttle, lugging, 0.8f, speed, n)
                assertTrue("Diesel sample must stay finite & bounded ($s)", s.isFinite() && s in -1f..1f)
                val d = s.toDouble()
                sumSq += d * d
                if (abs(d) > peak) peak = abs(d)
            }
            val rms = kotlin.math.sqrt(sumSq / count)
            return rms to (peak / rms.coerceAtLeast(1e-6))
        }

        val (idleRms, idleCrest) = measure(idleSynth, 0.16f, false, false, 0f)
        val (revRms, _) = measure(revSynth, 0.90f, true, false, 58f)
        val (lugRms, _) = measure(lugSynth, 0.48f, true, true, 16f)

        assertTrue("Idle diesel must be clearly audible (rms=$idleRms)", idleRms > 0.08)
        assertTrue("Idle diesel must have high impulsive crest factor vs smooth sine 1.41 (actual=$idleCrest)", idleCrest > 1.85)
        assertTrue("Full throttle diesel ($revRms) must be louder than idle ($idleRms)", revRms > idleRms * 1.15)
        assertTrue("Uphill lugging diesel ($lugRms) must knock louder than idle ($idleRms)", lugRms > idleRms * 1.15)
    }
}
