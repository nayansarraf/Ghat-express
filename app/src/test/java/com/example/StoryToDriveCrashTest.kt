package com.example

import androidx.compose.ui.graphics.Color
import com.example.game.DriveConfig
import com.example.game.GameCatalog
import com.example.game.GhatPhysicsEngine
import com.example.game.WeatherPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression test covering the story-to-drive crash across all 20 curated chapters and weather presets:
 * - WeatherPreset.tintHex must be interpreted via Color(Long), never Color(ULong), which
 *   indexes invalid ColorSpace slots and throws ArrayIndexOutOfBoundsException on frame 1.
 * - Story Mode contains exactly 20 sequentially numbered chapters covering every biome.
 * - Every campaign chapter must initialize and advance cleanly in GhatPhysicsEngine (including
 *   Chapter 2 haunted night fog, dust storm, hailstorm, cyclone, blizzard, and Chapter 20 finale).
 */
class StoryToDriveCrashTest {

    @Test
    fun `all weather preset tint colors construct validly from Long`() {
        for (weather in WeatherPreset.entries) {
            if (weather.tintHex == 0L) continue
            val color = Color(weather.tintHex)
            assertTrue("${weather.name} alpha out of range", color.alpha in 0f..1f)
            assertTrue("${weather.name} red out of range", color.red in 0f..1f)
            assertTrue("${weather.name} green out of range", color.green in 0f..1f)
            assertTrue("${weather.name} blue out of range", color.blue in 0f..1f)
            assertTrue(
                "${weather.name} color space should be sRGB",
                color.colorSpace.isSrgb
            )
        }
    }

    @Test
    fun `story catalog has exactly 20 sequential chapters covering all biomes`() {
        assertEquals(20, GameCatalog.chapters.size)
        assertEquals((1..20).toList(), GameCatalog.chapters.map { it.id })
        val coveredBiomes = GameCatalog.chapters.map { it.biome }.toSet()
        assertEquals(
            "Expected all 12 biomes covered across 20 chapters",
            com.example.game.BiomeStyle.entries.toSet(),
            coveredBiomes
        )
    }

    @Test
    fun `all 20 chapters initialize and step cleanly without errors or NaN`() {
        val defaultTruck = GameCatalog.getTruck("ghat_king")
        for (chapter in GameCatalog.chapters) {
            val config = DriveConfig(
                chapterId = chapter.id,
                title = chapter.title,
                region = chapter.region,
                lengthMeters = chapter.lengthMeters,
                basePayout = chapter.basePayout,
                truck = defaultTruck,
                biome = chapter.biome,
                weather = chapter.weather,
                cargo = chapter.cargo,
                seed = chapter.seed,
                mudCount = chapter.mudCount,
                floodCount = chapter.floodCount,
                herdCount = chapter.herdCount,
                rockfallCount = chapter.rockfallCount,
                trafficCount = chapter.trafficCount,
                hasTollNaka = chapter.hasTollNaka,
                bridgeStartFraction = chapter.bridgeStartFraction,
                bridgeEndFraction = chapter.bridgeEndFraction,
                coDriverIntro = chapter.coDriverNote,
                upgrades = emptyMap(),
                paintId = "terracotta",
                slogan = "HORN OK PLEASE",
                garlandEnabled = true,
                lotusTrimEnabled = true,
                escortConvoyEnabled = false,
                missionType = chapter.missionType,
                missionObjectiveLabel = chapter.missionObjectiveLabel,
                missionTimeLimitSec = chapter.missionTimeLimitSec,
                missionTargetInt = chapter.missionTargetInt,
                missionMinPct = chapter.missionMinPct,
                storyClosing = chapter.storyClosing,
                terrainProfile = chapter.terrainProfile,
                isHaunted = chapter.isHaunted
            )
            val engine = GhatPhysicsEngine(config)
            var state = engine.initialState()
            repeat(90) {
                state = engine.step(state, dtRaw = 1f / 60f)
                assertTrue("Ch ${chapter.id} truckX NaN", state.truckX.isFinite())
                assertTrue("Ch ${chapter.id} truckY NaN", state.truckY.isFinite())
                assertTrue("Ch ${chapter.id} vx NaN", state.vx.isFinite())
                assertTrue("Ch ${chapter.id} angle NaN", state.angle.isFinite())
            }
            // Verify story pages build cleanly for every chapter
            val pages = GameCatalog.chapterStoryPages(chapter)
            assertEquals("Ch ${chapter.id} should have 5 story pages", 5, pages.size)
        }
    }

    @Test
    fun `extended routes and rebalanced economy meet multi-chapter pacing targets`() {
        for (ch in GameCatalog.chapters) {
            assertTrue(
                "Ch ${ch.id} length (${ch.lengthMeters}m) must be in 3000..5200m",
                ch.lengthMeters in 3000f..5200f
            )
            assertTrue(
                "Ch ${ch.id} basePayout (${ch.basePayout}) must stay balanced in 1150..8500",
                ch.basePayout in 1150..8500
            )
        }
        val ch1 = GameCatalog.chapters.first()
        val ch20 = GameCatalog.chapters.last()
        assertTrue("Ch 20 payout should exceed Ch 1", ch20.basePayout > ch1.basePayout)
        assertTrue("Flagship truck should cost >= 200000", GameCatalog.trucks.maxOf { it.unlockCost } >= 200_000)
        assertTrue("All upgrades should start at >= 1800", GameCatalog.upgrades.all { it.baseCost >= 1800 })
    }

    @Test
    fun `all 20 extended chapters spawn at least 2 diesel pumps and 2 chai dhabas`() {
        val truck = GameCatalog.getTruck("ghat_king")
        for (ch in GameCatalog.chapters) {
            val cfg = DriveConfig(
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
                upgrades = emptyMap(),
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
            val init = GhatPhysicsEngine(cfg).initialState()
            val dieselCount = init.pitStops.count { it.type == com.example.game.PitStopType.DIESEL_PUMP }
            val chaiCount = init.pitStops.count { it.type == com.example.game.PitStopType.CHAI_DHABA }
            assertTrue("Ch ${ch.id} should have >= 2 Diesel Pumps (got $dieselCount)", dieselCount >= 2)
            assertTrue("Ch ${ch.id} should have >= 2 Chai Dhabas (got $chaiCount)", chaiCount >= 2)
        }
    }

    @Test
    fun `haunted routes spawn ghosts, horn disperses them, and high fog calms headlamp flicker`() {
        val hauntedChapters = GameCatalog.chapters.filter { it.isHaunted }
        assertEquals("Expected exactly 7 haunted chapters", 7, hauntedChapters.size)

        val ch = hauntedChapters.first()
        val cfg = DriveConfig(
            chapterId = ch.id,
            title = ch.title,
            region = ch.region,
            lengthMeters = ch.lengthMeters,
            basePayout = ch.basePayout,
            truck = GameCatalog.getTruck("ghat_king"),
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
            upgrades = emptyMap(),
            paintId = "terracotta",
            slogan = "HORN OK PLEASE",
            garlandEnabled = true,
            lotusTrimEnabled = true,
            escortConvoyEnabled = false,
            terrainProfile = ch.terrainProfile,
            isHaunted = true
        )
        val engine = GhatPhysicsEngine(cfg)
        val init = engine.initialState()
        assertTrue("Haunted route must spawn ghosts", init.ghosts.size >= 5)

        val firstGhost = init.ghosts.first()
        val nearGhost = init.copy(truckX = firstGhost.x - 16f)
        val afterHorn = engine.triggerHorn(nearGhost)
        assertTrue("Horn should disperse nearby ghost", afterHorn.ghostsClearedCount >= 1)
        assertTrue("Dispersed ghost should be marked cleared", afterHorn.ghosts.first().cleared)

        // Compare flicker intensity with fog lights LOW vs HIGH_FOG across real 16s flicker window
        val engineLow = GhatPhysicsEngine(cfg)
        val engineHigh = GhatPhysicsEngine(cfg)
        var offFlickerMax = 0f
        var highFlickerMax = 0f
        var sOff = engineLow.initialState().copy(headlightMode = com.example.game.HeadlightMode.LOW)
        var sHigh = engineHigh.initialState().copy(headlightMode = com.example.game.HeadlightMode.HIGH_FOG)
        repeat(960) {
            sOff = engineLow.step(sOff, 1f / 60f)
            sHigh = engineHigh.step(sHigh, 1f / 60f)
            if (sOff.hauntedFlicker > offFlickerMax) offFlickerMax = sOff.hauntedFlicker
            if (sHigh.hauntedFlicker > highFlickerMax) highFlickerMax = sHigh.hauntedFlicker
        }
        assertTrue("Headlamp flicker must trigger on haunted routes (got $offFlickerMax)", offFlickerMax > 0.2f)
        assertTrue(
            "HIGH_FOG ($highFlickerMax) should calm flicker dramatically relative to LOW ($offFlickerMax)",
            highFlickerMax < offFlickerMax * 0.5f
        )
    }

    @Test
    fun `lore catalog, rival profiles, radio milestones, and itemized ledger compute cleanly`() {
        val entries = com.example.game.StoryLoreCatalog.loreEntries()
        assertEquals(20, entries.size)
        assertEquals(5, com.example.game.StoryLoreCatalog.rivals.size)
        entries.forEach { e ->
            assertTrue("Lore title blank for ch ${e.chapterId}", e.title.isNotBlank())
            assertTrue("Lore body blank for ch ${e.chapterId}", e.body.isNotBlank())
        }

        val ch = GameCatalog.chapters.first()
        val cfg = DriveConfig(
            chapterId = ch.id,
            title = ch.title,
            region = ch.region,
            lengthMeters = ch.lengthMeters,
            basePayout = ch.basePayout,
            truck = GameCatalog.getTruck("ghat_king"),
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
            upgrades = emptyMap(),
            paintId = "terracotta",
            slogan = "HORN OK PLEASE",
            garlandEnabled = true,
            lotusTrimEnabled = true,
            escortConvoyEnabled = false,
            terrainProfile = ch.terrainProfile,
            isHaunted = true
        )
        listOf(20, 45, 70, 90).forEach { pct ->
            val line = com.example.game.StoryLoreCatalog.radioLineForMilestone(cfg, pct)
            assertTrue("Radio line for $pct% must not be blank", line.isNotBlank())
        }

        val engine = GhatPhysicsEngine(cfg)
        val initFinish = engine.initialState()
        val damagedCrates = initFinish.crates.mapIndexed { idx, c -> if (idx == 0) c.copy(fallen = true) else c }
        val finishState = initFinish.copy(
            truckX = cfg.lengthMeters + 1f,
            vx = 6f,
            dieselPaidTotal = 320,
            chaiPaidTotal = 140,
            tollPaidTotal = 260,
            repairPaidTotal = 540,
            ghostsClearedCount = 2,
            hullHealth = 0.85f,
            crates = damagedCrates
        )
        val delivered = engine.step(finishState, 1f / 60f)
        val res = delivered.deliveryResult!!
        assertEquals(440, res.hauntedBonus)
        assertTrue("Wear deduction should be positive on damaged hull", res.wearDeduction > 0)
        assertTrue("Insurance deduction should apply on dropped crate", res.insuranceDeduction > 0)
        val expectedNet = res.totalEarned - (res.dieselPaid + res.chaiPaid + res.tollPaid + res.repairPaid)
        assertEquals("Net profit must equal payout minus en-route expenses", expectedNet, res.netProfit)
    }
}
