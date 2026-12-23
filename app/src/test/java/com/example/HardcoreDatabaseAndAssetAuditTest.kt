package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ChapterProgressEntity
import com.example.data.local.GhatDatabase
import com.example.data.local.PlayerProfileEntity
import com.example.data.repository.GhatRepository
import com.example.game.BiomeStyle
import com.example.game.GameCatalog
import com.example.game.StoryLoreCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * HARDCORE Robolectric Android integration audit:
 * - Room DB seeding, legacy 30-chapter -> 20-chapter non-destructive migration
 * - Full sequential campaign Ch 1 -> Ch 20 completion without crashing after finale
 * - Economy, fleet unlocks, upgrades, garage servicing, overdraw protection, progress reset
 * - Every chapter/story/biome drawable asset resolves and decodes cleanly
 * - Zero API keys / offline app integrity verification
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardcoreDatabaseAndAssetAuditTest {

    private lateinit var context: Context
    private lateinit var db: GhatDatabase
    private lateinit var repo: GhatRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GhatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GhatRepository(db.ghatDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `HARDCORE fresh Room seed creates exact 20 chapters, 14x12 upgrades, and 14 conditions`() = runBlocking {
        repo.ensureSeeded()
        val profile = repo.profile.first()
        val chapters = repo.chapters.first()
        val upgrades = repo.allUpgrades.first()
        val conditions = repo.conditions.first()

        assertEquals(4200, profile.rupees)
        assertEquals("chota_hathi", profile.selectedTruckId)
        assertEquals(20, chapters.size)
        assertEquals(1, chapters.count { it.unlocked })
        assertEquals(1, chapters.first { it.unlocked }.chapterId)
        assertEquals(GameCatalog.trucks.size * GameCatalog.upgrades.size, upgrades.size)
        assertTrue(upgrades.values.all { it == 1 })
        assertEquals(GameCatalog.trucks.size, conditions.size)
    }

    @Test
    fun `HARDCORE legacy 30-chapter save migrates cleanly to 20 without losing rupees, trucks, or Ch 1-20 progress`() = runBlocking {
        val dao = db.ghatDao()
        dao.upsertProfile(
            PlayerProfileEntity(
                rupees = 54321,
                totalDeliveries = 18,
                unlockedTrucksCsv = "chota_hathi,ghat_king,punjab_sher",
                selectedTruckId = "punjab_sher"
            )
        )
        val legacyChapters = (1..30).map { id ->
            ChapterProgressEntity(
                chapterId = id,
                unlocked = id <= 25,
                bestStars = if (id == 12) 3 else if (id < 12) 2 else 0,
                bestScore = if (id <= 12) 3400 else 0,
                completedCount = if (id <= 12) 1 else 0
            )
        }
        dao.upsertChapters(legacyChapters)

        repo.ensureSeeded()

        val migratedProfile = repo.profile.first()
        val migratedChapters = repo.chapters.first()
        val rawIds = dao.getAllChapterIds()

        assertEquals("Rupees must be preserved", 54321, migratedProfile.rupees)
        assertEquals("Unlocked trucks must be preserved", "chota_hathi,ghat_king,punjab_sher", migratedProfile.unlockedTrucksCsv)
        assertEquals("Selected truck must be preserved", "punjab_sher", migratedProfile.selectedTruckId)
        assertEquals("Legacy chapters > 20 must be deleted from Room", 20, rawIds.size)
        assertTrue("No chapter > 20 may remain", rawIds.all { it in 1..20 })
        assertEquals(20, migratedChapters.size)
        val ch12 = migratedChapters.first { it.chapterId == 12 }
        assertEquals(3, ch12.bestStars)
        assertEquals(3400, ch12.bestScore)
    }

    @Test
    fun `HARDCORE complete sequential Ch 1 to Ch 20 campaign unlock and post-finale completion never crashes`() = runBlocking {
        repo.ensureSeeded()
        for (ch in GameCatalog.chapters) {
            repo.recordDelivery(
                chapterId = ch.id,
                distanceMeters = ch.lengthMeters,
                earnedRupees = ch.basePayout,
                stars = 3,
                cratesDelivered = 6,
                cratesPct = 100
            )
            val chapters = repo.chapters.first()
            val cur = chapters.first { it.chapterId == ch.id }
            assertEquals(3, cur.bestStars)
            assertEquals(1, cur.completedCount)
            if (ch.id < 20) {
                assertTrue("Ch ${ch.id + 1} must unlock after finishing Ch ${ch.id}", chapters.first { it.chapterId == ch.id + 1 }.unlocked)
            }
        }
        // Re-running Ch 20 finale must stay safe and never create Ch 21
        repo.recordDelivery(20, 5200f, 7800, 3, 8, 100)
        val finalChapters = repo.chapters.first()
        assertEquals(20, finalChapters.size)
        assertEquals(2, finalChapters.first { it.chapterId == 20 }.completedCount)
        assertEquals(21, repo.profile.first().totalDeliveries)
    }

    @Test
    fun `HARDCORE economy, fleet unlock, upgrade caps, garage service, overdraw guard, and reset work accurately`() = runBlocking {
        repo.ensureSeeded()

        // Cannot unlock expensive truck without funds
        val secondTruck = GameCatalog.trucks[1]
        assertFalse("Should reject unlocking ${secondTruck.id} with ₹4200", repo.unlockTruck(secondTruck.id))
        assertFalse("Cannot select locked truck", repo.selectTruck(secondTruck.id))

        // Overdraw guard
        assertFalse("spendRupees must block overdraw", repo.spendRupees(99_999))
        assertEquals(4200, repo.profile.first().rupees)

        // Earn funds, unlock truck (₹11,500), max out upgrade to Lv 5 (₹2,400+₹4,800+₹7,200+₹9,600=₹24,000), verify Lv 6 rejected
        repo.recordDelivery(1, 3200f, 40_000, 3, 6, 100)
        assertTrue("Should unlock ${secondTruck.id} after earning ₹40k", repo.unlockTruck(secondTruck.id))
        assertEquals(secondTruck.id, repo.profile.first().selectedTruckId)

        val engineUp = GameCatalog.upgrades.first()
        repeat(4) {
            assertTrue("Upgrade step ${it + 1} should succeed", repo.purchaseUpgrade(secondTruck.id, engineUp.key))
        }
        assertEquals(5, repo.allUpgrades.first()["${secondTruck.id}:${engineUp.key}"])
        assertFalse("Upgrade beyond maxLevel 5 must fail", repo.purchaseUpgrade(secondTruck.id, engineUp.key))

        // Condition clamping + garage servicing
        repo.saveTruckCondition(secondTruck.id, tireHealth = -2f, rustLevel = 9f, coolantHealth = 0.01f, hullHealth = 0.02f, engineOilHealth = 0.01f)
        val savedCond = repo.conditions.first()[secondTruck.id]!!
        assertEquals(0.12f, savedCond.tireHealth, 0.001f)
        assertEquals(1.0f, savedCond.rustLevel, 0.001f)
        assertTrue("Full overhaul service should succeed", repo.serviceTruck(secondTruck.id, "all", 900))
        val afterService = repo.conditions.first()[secondTruck.id]!!
        assertEquals(1.0f, afterService.hullHealth, 0.001f)
        assertEquals(0.0f, afterService.rustLevel, 0.001f)

        // Reset restores clean starter state
        repo.resetGameProgress()
        val resetProfile = repo.profile.first()
        assertEquals(4200, resetProfile.rupees)
        assertEquals("chota_hathi", resetProfile.selectedTruckId)
        assertEquals(1, repo.chapters.first().count { it.unlocked })
    }

    @Test
    fun `HARDCORE every chapter backdrop, biome backdrop, and story page drawable exists and decodes bounds`() {
        val res = context.resources
        val checkedIds = mutableSetOf<Int>()

        fun verifyDrawable(resId: Int, label: String) {
            if (!checkedIds.add(resId)) return
            assertTrue("$label resId must be non-zero", resId != 0)
            val entryName = res.getResourceEntryName(resId)
            assertNotNull("$label resource name null", entryName)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(res, resId, opts)
            assertTrue("$label ($entryName) failed to decode bounds (${opts.outWidth}x${opts.outHeight})", opts.outWidth > 0 && opts.outHeight > 0)
        }

        GameCatalog.prologuePages.forEach { p ->
            verifyDrawable(p.imageRes, "Prologue p${p.pageNumber}")
        }
        BiomeStyle.entries.forEach { b ->
            verifyDrawable(GameCatalog.backdropForBiome(b), "Biome ${b.name}")
        }
        GameCatalog.chapters.forEach { ch ->
            verifyDrawable(ch.backdropRes, "Ch ${ch.id} backdrop")
            GameCatalog.chapterStoryPages(ch).forEach { p ->
                verifyDrawable(p.imageRes, "Ch ${ch.id} story p${p.pageNumber}")
            }
        }
    }

    @Test
    fun `HARDCORE offline app metadata and lore integrity checks pass`() {
        val appName = context.getString(R.string.app_name)
        assertTrue("App name should be set cleanly", appName.isNotBlank() && appName != "My Application")
        assertEquals(20, StoryLoreCatalog.loreEntries().size)
        assertEquals(5, StoryLoreCatalog.rivals.size)
        assertEquals(7, StoryLoreCatalog.loreEntries().count { it.isHaunted })
    }
}
