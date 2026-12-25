package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProgressManager
import com.example.data.RouteCheckpoint
import com.example.data.local.GhatDatabase
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckConditionEntity
import com.example.data.repository.GhatRepository
import com.example.game.BiomeStyle
import com.example.game.CargoType
import com.example.game.DriveConfig
import com.example.game.GameCatalog
import com.example.game.GhatPhysicsEngine
import com.example.game.PitStop
import com.example.game.PitStopType
import com.example.game.ServicePricing
import com.example.game.WeatherPreset
import com.example.ui.screens.IntroHubScreen
import com.example.ui.theme.GhatExpressTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "land-xxhdpi")
class ProgressAndServiceAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: GhatDatabase
    private lateinit var repo: GhatRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ProgressManager(context).resetAll()
        db = Room.inMemoryDatabaseBuilder(context, GhatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GhatRepository(db.ghatDao())
    }

    @After
    fun tearDown() {
        db.close()
        ProgressManager(context).resetAll()
    }

    @Test
    fun `ServicePricing charges zero when truck is fresh`() {
        val truck = GameCatalog.trucks.first()
        val fresh = TruckConditionEntity(
            truckId = truck.id,
            tireHealth = 1f,
            rustLevel = 0f,
            coolantHealth = 1f,
            hullHealth = 1f,
            engineOilHealth = 1f
        )
        val quote = ServicePricing.calculate(truck, fresh)
        assertFalse(quote.hasAnyWork)
        assertEquals(0, quote.wornCount)
        assertEquals(0, quote.smartBundleCost)
        assertEquals(0, quote.costForAction("all"))
        assertEquals("ALL FRESH • NO SERVICE NEEDED", quote.buttonLabelForBundle())
    }

    @Test
    fun `ServicePricing calculates proportional single-part cost with no flat minimum bundle`() {
        val truck = GameCatalog.trucks.first()
        val lightHullWear = TruckConditionEntity(
            truckId = truck.id,
            tireHealth = 1f,
            rustLevel = 0f,
            coolantHealth = 1f,
            hullHealth = 0.90f,
            engineOilHealth = 1f
        )
        val quote = ServicePricing.calculate(truck, lightHullWear)
        assertTrue(quote.hasAnyWork)
        assertEquals(1, quote.wornCount)
        assertEquals(0, quote.bundleDiscountPct)
        assertTrue("10% hull wear should be well under ₹120, got ${quote.hull.cost}", quote.hull.cost in 40..120)
        assertEquals(quote.hull.cost, quote.smartBundleCost)
        assertEquals(0, quote.tires.cost)
        assertEquals(0, quote.wash.cost)
        assertEquals(0, quote.coolant.cost)
        assertEquals(0, quote.oil.cost)
        assertTrue(quote.buttonLabelForBundle().startsWith("FIX 1 WORN PART"))
    }

    @Test
    fun `ServicePricing bundles only worn parts with 15 percent discount and scales by truck tier`() {
        val lightTruck = GameCatalog.trucks.first()
        val heavyTruck = GameCatalog.trucks.maxBy { it.massFactor }

        val twoWorn = TruckConditionEntity(
            truckId = lightTruck.id,
            hullHealth = 0.50f,
            tireHealth = 0.50f,
            rustLevel = 0f,
            coolantHealth = 1f,
            engineOilHealth = 1f
        )
        val lightQuote = ServicePricing.calculate(lightTruck, twoWorn)
        val heavyQuote = ServicePricing.calculate(heavyTruck, twoWorn.copy(truckId = heavyTruck.id))

        assertEquals(2, lightQuote.wornCount)
        assertEquals(15, lightQuote.bundleDiscountPct)
        assertTrue("Bundle must be strictly cheaper than raw worn sum", lightQuote.smartBundleCost < lightQuote.rawWornSubtotal)
        assertTrue("Heavy rig repair must cost more than light rig", heavyQuote.smartBundleCost > lightQuote.smartBundleCost)
        assertTrue(lightQuote.buttonLabelForBundle().contains("15% OFF"))
    }

    @Test
    fun `GhatRepository serviceTruck enforces authoritative cost and refuses fresh truck`() = runBlocking {
        repo.ensureSeeded()
        val truck = GameCatalog.trucks.first()

        // Fresh truck must be refused with zero charge
        val beforeFresh = repo.profile.first().rupees
        assertFalse(repo.serviceTruck(truck.id, "all", 999))
        assertEquals(beforeFresh, repo.profile.first().rupees)

        // Damaged hull only: caller passes bogus cost=1, repo must deduct authoritative hull quote
        repo.saveTruckCondition(truck.id, tireHealth = 1f, rustLevel = 0f, coolantHealth = 1f, hullHealth = 0.60f, engineOilHealth = 1f)
        val expected = ServicePricing.calculate(truck, repo.conditions.first()[truck.id]!!).hull.cost
        assertTrue(expected > 100)
        val beforeRepair = repo.profile.first().rupees
        assertTrue(repo.serviceTruck(truck.id, "hull", cost = 1))
        assertEquals(beforeRepair - expected, repo.profile.first().rupees)
        assertEquals(1.0f, repo.conditions.first()[truck.id]!!.hullHealth, 0.001f)
    }

    @Test
    fun `Roadside Repair Yard and Diesel Pump charge zero when truck is already fresh and full`() {
        val truck = GameCatalog.trucks.first()
        val cfg = DriveConfig(
            chapterId = 1,
            title = "Test",
            region = "TEST",
            lengthMeters = 1200f,
            basePayout = 1000,
            truck = truck,
            biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.entries.first(),
            cargo = CargoType.BRASS_SPICES,
            seed = 42,
            mudCount = 1,
            floodCount = 0,
            herdCount = 1,
            rockfallCount = 0,
            trafficCount = 0,
            hasTollNaka = false,
            bridgeStartFraction = 0.45f,
            bridgeEndFraction = 0.55f,
            coDriverIntro = "Test run",
            upgrades = emptyMap(),
            paintId = "terracotta",
            slogan = "HORN OK PLEASE",
            garlandEnabled = true,
            lotusTrimEnabled = true,
            escortConvoyEnabled = false
        )
        val eng = GhatPhysicsEngine(cfg)
        val base = eng.initialState()

        val repairStop = PitStop(id = 91, type = PitStopType.REPAIR_YARD, x = 200f)
        val freshAfterRepair = eng.activatePitStop(base.copy(activePitStop = repairStop, pitStops = listOf(repairStop)))
        assertEquals("Fresh truck at repair yard must cost ₹0", 0, freshAfterRepair.repairPaidTotal)
        assertEquals(0, freshAfterRepair.pendingRupeeDelta)

        val dieselStop = PitStop(id = 92, type = PitStopType.DIESEL_PUMP, x = 400f)
        val fullAfterDiesel = eng.activatePitStop(base.copy(fuel = 0.99f, activePitStop = dieselStop, pitStops = listOf(dieselStop)))
        assertEquals("Full truck at diesel pump must cost ₹0", 0, fullAfterDiesel.dieselPaidTotal)

        val damagedAfterRepair = eng.activatePitStop(
            base.copy(
                hullHealth = 0.40f,
                tireHealth = 0.50f,
                activePitStop = repairStop,
                pitStops = listOf(repairStop)
            )
        )
        assertTrue("Worn truck at repair yard must pay proportional fee", damagedAfterRepair.repairPaidTotal > 0)
    }

    @Test
    fun `ProgressManager persists flags, chapter unlocks, and mid-route checkpoints across restarts`() {
        val pm1 = ProgressManager(context)
        pm1.introSeen = true
        pm1.prologueSeen = true
        pm1.tutorialCompleted = true
        pm1.markChapterCompleted(chapterId = 3, maxCatalogChapters = GameCatalog.chapters.size)

        // Fresh instance simulates app cold restart
        val pm2 = ProgressManager(context)
        assertTrue(pm2.introSeen)
        assertTrue(pm2.prologueSeen)
        assertTrue(pm2.tutorialCompleted)
        assertEquals(4, pm2.highestUnlockedChapterId)
        assertEquals(4, pm2.lastPlayedChapterId)

        // Trivial start-line checkpoint (< 25m) is ignored
        pm2.saveCheckpoint(
            RouteCheckpoint(
                chapterId = 4, title = "Ch 4", truckId = "chota_hathi",
                truckX = 12f, truckY = 0f, lengthMeters = 1500f,
                fuel = 1f, coolantTempC = 80f, coolantHealth = 1f, hullHealth = 1f,
                tireHealth = 1f, engineOilHealth = 1f, rustLevel = 0f,
                driverHealth = 1f, driverFocus = 1f, elapsedSec = 1f,
                tollPaidTotal = 0, fuelPaidTotal = 0, dhabaPaidTotal = 0, repairPaidTotal = 0,
                savedAtMs = 1000L
            ),
            synchronous = true
        )
        assertNull(ProgressManager(context).loadCheckpoint())

        // Real mid-route checkpoint persists across fresh instance
        pm2.saveCheckpoint(
            RouteCheckpoint(
                chapterId = 4, title = "Konkan Mist", truckId = "chota_hathi",
                truckX = 640f, truckY = 12f, lengthMeters = 1800f,
                fuel = 0.62f, coolantTempC = 91f, coolantHealth = 0.85f, hullHealth = 0.78f,
                tireHealth = 0.81f, engineOilHealth = 0.76f, rustLevel = 0.14f,
                driverHealth = 0.90f, driverFocus = 0.88f, elapsedSec = 54.5f,
                tollPaidTotal = 220, fuelPaidTotal = 180, dhabaPaidTotal = 140, repairPaidTotal = 0,
                savedAtMs = 2000L
            ),
            synchronous = true
        )
        val loaded = ProgressManager(context).loadCheckpoint()
        assertNotNull(loaded)
        assertEquals(4, loaded!!.chapterId)
        assertEquals(640f, loaded.truckX, 0.01f)
        assertEquals(0.62f, loaded.fuel, 0.001f)
        assertEquals(220, loaded.tollPaidTotal)

        // Completing chapter advances unlock & clears checkpoint
        ProgressManager(context).markChapterCompleted(4, GameCatalog.chapters.size)
        val pm3 = ProgressManager(context)
        assertEquals(5, pm3.highestUnlockedChapterId)
        assertEquals(5, pm3.lastPlayedChapterId)
        assertNull(pm3.loadCheckpoint())

        // resetAll wipes everything cleanly
        pm3.resetAll()
        val pm4 = ProgressManager(context)
        assertFalse(pm4.introSeen)
        assertFalse(pm4.prologueSeen)
        assertFalse(pm4.tutorialCompleted)
        assertEquals(1, pm4.highestUnlockedChapterId)
        assertEquals(1, pm4.lastPlayedChapterId)
    }

    @Test
    fun `IntroHubScreen displays Continue chapter label and fires Resume checkpoint button`() {
        var resumed = false
        val cp = RouteCheckpoint(
            chapterId = 5, title = "Western Ghat", truckId = GameCatalog.trucks.first().id,
            truckX = 420f, truckY = 5f, lengthMeters = 1600f,
            fuel = 0.7f, coolantTempC = 84f, coolantHealth = 0.9f, hullHealth = 0.9f,
            tireHealth = 0.9f, engineOilHealth = 0.9f, rustLevel = 0.05f,
            driverHealth = 1f, driverFocus = 0.9f, elapsedSec = 32f,
            tollPaidTotal = 0, fuelPaidTotal = 0, dhabaPaidTotal = 0, repairPaidTotal = 0,
            savedAtMs = 5000L
        )
        composeRule.setContent {
            GhatExpressTheme {
                IntroHubScreen(
                    profile = PlayerProfileEntity(prologueSeen = true, tutorialCompleted = true),
                    completedChapters = 4,
                    onContinueStory = {},
                    onOpenStory = {},
                    onOpenFreeDrive = {},
                    onOpenGarage = {},
                    onOpenArtStudio = {},
                    onOpenTutorial = {},
                    onToggleMute = {},
                    onOpenSettings = {},
                    nextChapterId = 5,
                    savedCheckpoint = cp,
                    onResumeCheckpoint = { resumed = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("CONTINUE CH 5", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("resume_checkpoint_button").assertIsDisplayed().performClick()
        assertTrue(resumed)
    }
}
