package com.example.data.repository

import com.example.data.local.ArtCreationEntity
import com.example.data.local.ChapterProgressEntity
import com.example.data.local.GhatDao
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckConditionEntity
import com.example.data.local.UpgradeLevelEntity
import com.example.game.GameCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class GhatRepository(private val dao: GhatDao) {

    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val chapters: Flow<List<ChapterProgressEntity>> = dao.observeChapters().map { list ->
        val maxId = GameCatalog.chapters.size
        list.filter { it.chapterId in 1..maxId }
    }
    val allUpgrades: Flow<Map<String, Int>> = dao.observeUpgrades().map { list ->
        val map = mutableMapOf<String, Int>()
        GameCatalog.trucks.forEach { truck ->
            GameCatalog.upgrades.forEach { up ->
                map["${truck.id}:${up.key}"] = 1
            }
        }
        list.forEach { map[it.upgradeKey] = it.level }
        map
    }
    val conditions: Flow<Map<String, TruckConditionEntity>> = dao.observeTruckConditions().map { list ->
        val map = mutableMapOf<String, TruckConditionEntity>()
        GameCatalog.trucks.forEach { map[it.id] = TruckConditionEntity(it.id) }
        list.forEach { map[it.truckId] = it }
        map
    }
    val artCreations: Flow<List<ArtCreationEntity>> = dao.observeArtCreations()

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val maxChapterId = GameCatalog.chapters.size
        dao.deleteChaptersAbove(maxChapterId)
        val existingChapterIds = dao.getAllChapterIds().toSet()
        val missingChapters = GameCatalog.chapters
            .filter { it.id !in existingChapterIds }
            .map { ChapterProgressEntity(it.id, unlocked = it.id == 1) }
        if (missingChapters.isNotEmpty()) {
            dao.upsertChapters(missingChapters)
        }
        val existingUpgradeKeys = dao.getAllUpgradeKeys().toSet()
        val seedUpgrades = buildList {
            GameCatalog.trucks.forEach { truck ->
                GameCatalog.upgrades.forEach { up ->
                    val k = "${truck.id}:${up.key}"
                    if (k !in existingUpgradeKeys) {
                        add(UpgradeLevelEntity(k, 1))
                    }
                }
            }
        }
        if (seedUpgrades.isNotEmpty()) {
            dao.upsertUpgrades(seedUpgrades)
        }
        val existingConditionIds = dao.getAllTruckConditionIds().toSet()
        val missingConditions = GameCatalog.trucks
            .filter { it.id !in existingConditionIds }
            .map { TruckConditionEntity(it.id) }
        if (missingConditions.isNotEmpty()) {
            dao.upsertTruckConditions(missingConditions)
        }
    }

    suspend fun saveTruckCondition(
        truckId: String,
        tireHealth: Float,
        rustLevel: Float,
        coolantHealth: Float,
        hullHealth: Float = 1.0f,
        engineOilHealth: Float = 1.0f
    ) {
        dao.upsertTruckCondition(
            TruckConditionEntity(
                truckId = truckId,
                tireHealth = tireHealth.coerceIn(0.12f, 1f),
                rustLevel = rustLevel.coerceIn(0f, 1f),
                coolantHealth = coolantHealth.coerceIn(0.18f, 1f),
                hullHealth = hullHealth.coerceIn(0.15f, 1f),
                engineOilHealth = engineOilHealth.coerceIn(0.20f, 1f)
            )
        )
    }

    suspend fun serviceTruck(truckId: String, action: String, cost: Int = 0): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val cond = dao.getTruckConditionOnce(truckId) ?: TruckConditionEntity(truckId)
        val quote = com.example.game.ServicePricing.calculate(GameCatalog.getTruck(truckId), cond)
        val actualCost = quote.costForAction(action)
        // Refuse charging or running service when the requested part(s) are already fresh
        if (actualCost <= 0) return false
        if (profile.rupees < actualCost) return false
        val next = when (action) {
            "wash" -> if (quote.wash.needsService) cond.copy(rustLevel = 0f) else cond
            "tires" -> if (quote.tires.needsService) cond.copy(tireHealth = 1f) else cond
            "coolant" -> if (quote.coolant.needsService) cond.copy(coolantHealth = 1f) else cond
            "hull" -> if (quote.hull.needsService) cond.copy(hullHealth = 1f) else cond
            "oil" -> if (quote.oil.needsService) cond.copy(engineOilHealth = 1f) else cond
            else -> cond.copy(
                tireHealth = if (quote.tires.needsService) 1f else cond.tireHealth,
                rustLevel = if (quote.wash.needsService) 0f else cond.rustLevel,
                coolantHealth = if (quote.coolant.needsService) 1f else cond.coolantHealth,
                hullHealth = if (quote.hull.needsService) 1f else cond.hullHealth,
                engineOilHealth = if (quote.oil.needsService) 1f else cond.engineOilHealth
            )
        }
        dao.upsertProfile(profile.copy(rupees = profile.rupees - actualCost))
        dao.upsertTruckCondition(next)
        return true
    }

    suspend fun updateAudio(soundEnabled: Boolean, sfxVolume: Float, ambientVolume: Float) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                soundEnabled = soundEnabled,
                sfxVolume = sfxVolume.coerceIn(0f, 1f),
                ambientVolume = ambientVolume.coerceIn(0f, 1f)
            )
        )
    }

    suspend fun markIntroSeen() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (!current.introSeen) {
            dao.upsertProfile(current.copy(introSeen = true))
        }
    }

    suspend fun markTutorialCompleted() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (!current.tutorialCompleted) {
            dao.upsertProfile(current.copy(tutorialCompleted = true))
        }
    }

    suspend fun markPrologueSeen() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (!current.prologueSeen) {
            dao.upsertProfile(current.copy(prologueSeen = true))
        }
    }

    suspend fun ensureChaptersUnlockedUpTo(highestUnlockedId: Int) {
        val maxId = GameCatalog.chapters.size
        val target = highestUnlockedId.coerceIn(1, maxId)
        for (id in 1..target) {
            val prev = dao.getChapterOnce(id)
            if (prev == null) {
                dao.upsertChapter(ChapterProgressEntity(id, unlocked = true))
            } else if (!prev.unlocked) {
                dao.upsertChapter(prev.copy(unlocked = true))
            }
        }
    }

    suspend fun updateGameSettings(
        driverName: String? = null,
        difficultyPreset: String? = null,
        trafficDensity: String? = null,
        metricUnits: Boolean? = null,
        autoAssistSystems: Boolean? = null,
        showScienceHud: Boolean? = null,
        highParticles: Boolean? = null,
        hapticsEnabled: Boolean? = null
    ) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                driverName = driverName?.trim()?.take(20)?.ifBlank { current.driverName } ?: current.driverName,
                difficultyPreset = difficultyPreset ?: current.difficultyPreset,
                trafficDensity = trafficDensity ?: current.trafficDensity,
                metricUnits = metricUnits ?: current.metricUnits,
                autoAssistSystems = autoAssistSystems ?: current.autoAssistSystems,
                showScienceHud = showScienceHud ?: current.showScienceHud,
                highParticles = highParticles ?: current.highParticles,
                hapticsEnabled = hapticsEnabled ?: current.hapticsEnabled
            )
        )
    }

    suspend fun updateCosmetics(
        paintId: String? = null,
        slogan: String? = null,
        garlandEnabled: Boolean? = null,
        lotusTrimEnabled: Boolean? = null,
        escortConvoyEnabled: Boolean? = null
    ) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                selectedPaintId = paintId ?: current.selectedPaintId,
                selectedSlogan = slogan ?: current.selectedSlogan,
                garlandEnabled = garlandEnabled ?: current.garlandEnabled,
                lotusTrimEnabled = lotusTrimEnabled ?: current.lotusTrimEnabled,
                escortConvoyEnabled = escortConvoyEnabled ?: current.escortConvoyEnabled
            )
        )
    }

    suspend fun selectTruck(truckId: String): Boolean {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = current.unlockedTrucksCsv.split(",").filter { it.isNotBlank() }.toSet()
        if (truckId !in unlocked) return false
        dao.upsertProfile(current.copy(selectedTruckId = truckId))
        return true
    }

    suspend fun unlockTruck(truckId: String): Boolean {
        val spec = GameCatalog.getTruck(truckId)
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = current.unlockedTrucksCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (truckId in unlocked) return true
        if (current.rupees < spec.unlockCost) return false
        unlocked.add(truckId)
        dao.upsertProfile(
            current.copy(
                rupees = current.rupees - spec.unlockCost,
                unlockedTrucksCsv = unlocked.joinToString(","),
                selectedTruckId = truckId
            )
        )
        return true
    }

    suspend fun spendRupees(amount: Int): Boolean {
        if (amount <= 0) return true
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.rupees < amount) return false
        dao.upsertProfile(current.copy(rupees = current.rupees - amount))
        return true
    }

    suspend fun purchaseUpgrade(truckId: String, upgradeKey: String): Boolean {
        val def = GameCatalog.upgrades.firstOrNull { it.key == upgradeKey } ?: return false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val compositeKey = "$truckId:$upgradeKey"
        val currentLevel = dao.getUpgradeOnce(compositeKey)?.level ?: 1
        if (currentLevel >= def.maxLevel) return false
        val cost = def.costForNextLevel(currentLevel)
        if (profile.rupees < cost) return false
        dao.upsertProfile(profile.copy(rupees = profile.rupees - cost))
        dao.upsertUpgrade(UpgradeLevelEntity(compositeKey, currentLevel + 1))
        return true
    }

    suspend fun recordDelivery(
        chapterId: Int?,
        distanceMeters: Float,
        earnedRupees: Int,
        stars: Int,
        cratesDelivered: Int,
        cratesPct: Int
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                rupees = (profile.rupees + earnedRupees).coerceAtLeast(0),
                totalDistanceKm = profile.totalDistanceKm + (distanceMeters / 1000f),
                totalDeliveries = profile.totalDeliveries + 1,
                totalCratesDelivered = profile.totalCratesDelivered + cratesDelivered
            )
        )
        if (chapterId != null) {
            val prev = dao.getChapterOnce(chapterId) ?: ChapterProgressEntity(chapterId, unlocked = true)
            dao.upsertChapter(
                prev.copy(
                    unlocked = true,
                    bestStars = max(prev.bestStars, stars),
                    bestScore = max(prev.bestScore, earnedRupees),
                    bestCratesPct = max(prev.bestCratesPct, cratesPct),
                    completedCount = prev.completedCount + 1
                )
            )
            val nextId = chapterId + 1
            if (GameCatalog.chapters.any { it.id == nextId }) {
                val nextPrev = dao.getChapterOnce(nextId) ?: ChapterProgressEntity(nextId, unlocked = false)
                if (!nextPrev.unlocked) {
                    dao.upsertChapter(nextPrev.copy(unlocked = true))
                }
            }
        }
    }

    suspend fun saveArtCreation(creation: ArtCreationEntity): Long =
        dao.insertArtCreation(creation)

    suspend fun pinGarageBackdrop(creation: ArtCreationEntity) {
        dao.pinArtBackdrop(creation.id)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(profile.copy(activeBackdropPath = creation.filePath))
    }

    suspend fun pinHubBackdrop(creation: ArtCreationEntity) {
        dao.pinHubBackdrop(creation.id)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(profile.copy(activeHubBackdropPath = creation.filePath))
    }

    suspend fun deleteArtCreation(creation: ArtCreationEntity) {
        dao.deleteArtCreationById(creation.id)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        var updated = profile
        if (profile.activeBackdropPath == creation.filePath) {
            updated = updated.copy(activeBackdropPath = null)
        }
        if (profile.activeHubBackdropPath == creation.filePath) {
            updated = updated.copy(activeHubBackdropPath = null)
        }
        if (updated != profile) dao.upsertProfile(updated)
    }

    suspend fun resetGameProgress() {
        dao.clearProfile()
        dao.clearChapters()
        dao.clearUpgrades()
        dao.clearTruckConditions()
        ensureSeeded()
    }
}
