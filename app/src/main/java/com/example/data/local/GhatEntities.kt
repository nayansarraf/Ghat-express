package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val rupees: Int = 4200,
    val totalDistanceKm: Float = 0f,
    val totalDeliveries: Int = 0,
    val totalCratesDelivered: Int = 0,
    val selectedTruckId: String = "chota_hathi",
    val unlockedTrucksCsv: String = "chota_hathi",
    val selectedPaintId: String = "terracotta",
    val selectedSlogan: String = "HORN OK PLEASE",
    val garlandEnabled: Boolean = true,
    val lotusTrimEnabled: Boolean = true,
    val escortConvoyEnabled: Boolean = true,
    val activeBackdropPath: String? = null,
    val activeHubBackdropPath: String? = null,
    val soundEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val ambientVolume: Float = 0.65f,
    val introSeen: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val prologueSeen: Boolean = false,
    // Expanded practical Settings
    val driverName: String = "Raju Sharma",
    val difficultyPreset: String = "REALISTIC", // EASY, REALISTIC, EXTREME
    val trafficDensity: String = "NORMAL",      // LOW, NORMAL, HEAVY
    val metricUnits: Boolean = true,            // km/h vs mph
    val autoAssistSystems: Boolean = true,      // auto-wipers/lamps in storms
    val showScienceHud: Boolean = true,         // show live roll/aero/combustion readouts
    val highParticles: Boolean = true,          // extra rain/smoke/spark VFX
    val hapticsEnabled: Boolean = true
)

@Entity(tableName = "chapter_progress")
data class ChapterProgressEntity(
    @PrimaryKey val chapterId: Int,
    val unlocked: Boolean,
    val bestStars: Int = 0,
    val bestScore: Int = 0,
    val bestCratesPct: Int = 0,
    val completedCount: Int = 0
)

@Entity(tableName = "upgrade_levels")
data class UpgradeLevelEntity(
    @PrimaryKey val upgradeKey: String, // formatted "$truckId:$key"
    val level: Int = 1
)

@Entity(tableName = "art_creations")
data class ArtCreationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filterPreset: String,
    val sloganOverlay: String,
    val aspectRatio: String,
    val imageSize: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isPinnedBackdrop: Boolean = false,
    val isPinnedHubBackdrop: Boolean = false
)

@Entity(tableName = "truck_condition")
data class TruckConditionEntity(
    @PrimaryKey val truckId: String,
    val tireHealth: Float = 1.0f,     // 0..1 (1 = brand new tread)
    val rustLevel: Float = 0.0f,      // 0..1 (0 = spotless, 1 = heavily rusted)
    val coolantHealth: Float = 1.0f,  // 0..1 (1 = fresh radiator fluid)
    val hullHealth: Float = 1.0f,     // 0..1 (1 = pristine body, <0.7 = dented/smoking)
    val engineOilHealth: Float = 1.0f // 0..1 (1 = clean oil, affects torque & heat)
)
