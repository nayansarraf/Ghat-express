package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface GhatDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM chapter_progress ORDER BY chapterId ASC")
    fun observeChapters(): Flow<List<ChapterProgressEntity>>

    @Query("SELECT * FROM chapter_progress WHERE chapterId = :chapterId")
    suspend fun getChapterOnce(chapterId: Int): ChapterProgressEntity?

    @Query("SELECT chapterId FROM chapter_progress")
    suspend fun getAllChapterIds(): List<Int>

    @Query("DELETE FROM chapter_progress WHERE chapterId > :maxChapterId")
    suspend fun deleteChaptersAbove(maxChapterId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: ChapterProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<ChapterProgressEntity>)

    @Query("SELECT * FROM upgrade_levels")
    fun observeUpgrades(): Flow<List<UpgradeLevelEntity>>

    @Query("SELECT * FROM upgrade_levels WHERE upgradeKey = :key")
    suspend fun getUpgradeOnce(key: String): UpgradeLevelEntity?

    @Query("SELECT upgradeKey FROM upgrade_levels")
    suspend fun getAllUpgradeKeys(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpgrade(upgrade: UpgradeLevelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpgrades(upgrades: List<UpgradeLevelEntity>)

    @Query("SELECT * FROM art_creations ORDER BY createdAt DESC")
    fun observeArtCreations(): Flow<List<ArtCreationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtCreation(creation: ArtCreationEntity): Long

    @Query("DELETE FROM art_creations WHERE id = :id")
    suspend fun deleteArtCreationById(id: Long)

    @Query("UPDATE art_creations SET isPinnedBackdrop = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun pinArtBackdrop(id: Long)

    @Query("UPDATE art_creations SET isPinnedHubBackdrop = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun pinHubBackdrop(id: Long)

    @Query("UPDATE art_creations SET isPinnedBackdrop = 0")
    suspend fun clearPinnedBackdrop()

    @Query("UPDATE art_creations SET isPinnedHubBackdrop = 0")
    suspend fun clearPinnedHubBackdrop()

    @Query("SELECT * FROM truck_condition")
    fun observeTruckConditions(): Flow<List<TruckConditionEntity>>

    @Query("SELECT * FROM truck_condition WHERE truckId = :truckId")
    suspend fun getTruckConditionOnce(truckId: String): TruckConditionEntity?

    @Query("SELECT truckId FROM truck_condition")
    suspend fun getAllTruckConditionIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTruckCondition(condition: TruckConditionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTruckConditions(conditions: List<TruckConditionEntity>)

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM chapter_progress")
    suspend fun clearChapters()

    @Query("DELETE FROM upgrade_levels")
    suspend fun clearUpgrades()

    @Query("DELETE FROM truck_condition")
    suspend fun clearTruckConditions()
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        ChapterProgressEntity::class,
        UpgradeLevelEntity::class,
        ArtCreationEntity::class,
        TruckConditionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class GhatDatabase : RoomDatabase() {
    abstract fun ghatDao(): GhatDao

    companion object {
        @Volatile
        private var INSTANCE: GhatDatabase? = null

        fun getInstance(context: Context): GhatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GhatDatabase::class.java,
                    "ghat_express_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
