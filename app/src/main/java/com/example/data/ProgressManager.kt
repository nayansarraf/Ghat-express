package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight, synchronous mid-route checkpoint saved whenever the player pauses,
 * exits to the Hub, backgrounds the app, or advances along a story chapter.
 */
data class RouteCheckpoint(
    val chapterId: Int?,
    val title: String,
    val truckId: String,
    val truckX: Float,
    val truckY: Float,
    val lengthMeters: Float,
    val fuel: Float,
    val coolantTempC: Float,
    val coolantHealth: Float,
    val hullHealth: Float,
    val tireHealth: Float,
    val engineOilHealth: Float,
    val rustLevel: Float,
    val driverHealth: Float,
    val driverFocus: Float,
    val elapsedSec: Float,
    val tollPaidTotal: Int,
    val fuelPaidTotal: Int,
    val dhabaPaidTotal: Int,
    val repairPaidTotal: Int,
    val savedAtMs: Long
)

/**
 * Dedicated local ProgressManager backed by synchronous SharedPreferences so critical
 * progression flags, active chapter tracking, and mid-route checkpoints survive app
 * restarts, background kills, and quick taps before Room emits its first snapshot.
 */
class ProgressManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var introSeen: Boolean
        get() = prefs.getBoolean(KEY_INTRO_SEEN, false)
        set(value) { prefs.edit().putBoolean(KEY_INTRO_SEEN, value).commit() }

    var prologueSeen: Boolean
        get() = prefs.getBoolean(KEY_PROLOGUE_SEEN, false)
        set(value) { prefs.edit().putBoolean(KEY_PROLOGUE_SEEN, value).commit() }

    var tutorialCompleted: Boolean
        get() = prefs.getBoolean(KEY_TUTORIAL_DONE, false)
        set(value) { prefs.edit().putBoolean(KEY_TUTORIAL_DONE, value).commit() }

    var lastPlayedChapterId: Int
        get() = prefs.getInt(KEY_LAST_CHAPTER_ID, 1).coerceIn(1, MAX_CHAPTER_ID)
        set(value) { prefs.edit().putInt(KEY_LAST_CHAPTER_ID, value.coerceIn(1, MAX_CHAPTER_ID)).commit() }

    var highestUnlockedChapterId: Int
        get() = prefs.getInt(KEY_HIGHEST_UNLOCKED, 1).coerceIn(1, MAX_CHAPTER_ID)
        set(value) {
            val next = value.coerceIn(1, MAX_CHAPTER_ID)
            if (next > highestUnlockedChapterId) {
                prefs.edit().putInt(KEY_HIGHEST_UNLOCKED, next).commit()
            }
        }

    fun markChapterCompleted(chapterId: Int, maxCatalogChapters: Int) {
        val nextId = (chapterId + 1).coerceAtMost(maxCatalogChapters)
        val editor = prefs.edit()
        val curHighest = prefs.getInt(KEY_HIGHEST_UNLOCKED, 1)
        if (nextId > curHighest) {
            editor.putInt(KEY_HIGHEST_UNLOCKED, nextId)
        }
        editor.putInt(KEY_LAST_CHAPTER_ID, nextId)
        clearCheckpointFields(editor)
        editor.commit()
    }

    fun syncFromRoom(roomHighestUnlocked: Int, roomIntroSeen: Boolean, roomPrologueSeen: Boolean, roomTutorialDone: Boolean) {
        val editor = prefs.edit()
        var dirty = false
        val curHighest = prefs.getInt(KEY_HIGHEST_UNLOCKED, 1)
        if (roomHighestUnlocked > curHighest) {
            editor.putInt(KEY_HIGHEST_UNLOCKED, roomHighestUnlocked.coerceIn(1, MAX_CHAPTER_ID))
            dirty = true
        }
        if (roomIntroSeen && !prefs.getBoolean(KEY_INTRO_SEEN, false)) {
            editor.putBoolean(KEY_INTRO_SEEN, true)
            dirty = true
        }
        if (roomPrologueSeen && !prefs.getBoolean(KEY_PROLOGUE_SEEN, false)) {
            editor.putBoolean(KEY_PROLOGUE_SEEN, true)
            dirty = true
        }
        if (roomTutorialDone && !prefs.getBoolean(KEY_TUTORIAL_DONE, false)) {
            editor.putBoolean(KEY_TUTORIAL_DONE, true)
            dirty = true
        }
        if (dirty) editor.apply()
    }

    fun saveCheckpoint(cp: RouteCheckpoint, synchronous: Boolean = false) {
        // Ignore trivial start-line snapshots under 25m so fresh launches stay clean
        if (cp.truckX < 25f || cp.chapterId == null) return
        val editor = prefs.edit()
            .putBoolean(KEY_HAS_CP, true)
            .putInt(KEY_CP_CHAPTER_ID, cp.chapterId)
            .putString(KEY_CP_TITLE, cp.title)
            .putString(KEY_CP_TRUCK_ID, cp.truckId)
            .putFloat(KEY_CP_X, cp.truckX)
            .putFloat(KEY_CP_Y, cp.truckY)
            .putFloat(KEY_CP_LEN, cp.lengthMeters)
            .putFloat(KEY_CP_FUEL, cp.fuel.coerceIn(0f, 1f))
            .putFloat(KEY_CP_COOL_TEMP, cp.coolantTempC.coerceIn(20f, 160f))
            .putFloat(KEY_CP_COOL_H, cp.coolantHealth.coerceIn(0.18f, 1f))
            .putFloat(KEY_CP_HULL_H, cp.hullHealth.coerceIn(0.15f, 1f))
            .putFloat(KEY_CP_TIRE_H, cp.tireHealth.coerceIn(0.12f, 1f))
            .putFloat(KEY_CP_OIL_H, cp.engineOilHealth.coerceIn(0.20f, 1f))
            .putFloat(KEY_CP_RUST, cp.rustLevel.coerceIn(0f, 1f))
            .putFloat(KEY_CP_DRIVER_H, cp.driverHealth.coerceIn(0.05f, 1f))
            .putFloat(KEY_CP_FOCUS, cp.driverFocus.coerceIn(0.20f, 1f))
            .putFloat(KEY_CP_ELAPSED, cp.elapsedSec.coerceAtLeast(0f))
            .putInt(KEY_CP_TOLL, cp.tollPaidTotal.coerceAtLeast(0))
            .putInt(KEY_CP_FUEL_PAID, cp.fuelPaidTotal.coerceAtLeast(0))
            .putInt(KEY_CP_DHABA, cp.dhabaPaidTotal.coerceAtLeast(0))
            .putInt(KEY_CP_REPAIR, cp.repairPaidTotal.coerceAtLeast(0))
            .putLong(KEY_CP_SAVED_MS, cp.savedAtMs)
            .putInt(KEY_LAST_CHAPTER_ID, cp.chapterId.coerceIn(1, MAX_CHAPTER_ID))
        if (synchronous) editor.commit() else editor.apply()
    }

    fun loadCheckpoint(): RouteCheckpoint? {
        if (!prefs.getBoolean(KEY_HAS_CP, false)) return null
        val chId = prefs.getInt(KEY_CP_CHAPTER_ID, -1)
        if (chId !in 1..MAX_CHAPTER_ID) return null
        val x = prefs.getFloat(KEY_CP_X, 0f)
        val len = prefs.getFloat(KEY_CP_LEN, 0f)
        if (x < 25f || len <= 100f || x >= len - 25f) return null
        return RouteCheckpoint(
            chapterId = chId,
            title = prefs.getString(KEY_CP_TITLE, "Chapter $chId") ?: "Chapter $chId",
            truckId = prefs.getString(KEY_CP_TRUCK_ID, "chota_hathi") ?: "chota_hathi",
            truckX = x,
            truckY = prefs.getFloat(KEY_CP_Y, 0f),
            lengthMeters = len,
            fuel = prefs.getFloat(KEY_CP_FUEL, 1f),
            coolantTempC = prefs.getFloat(KEY_CP_COOL_TEMP, 82f),
            coolantHealth = prefs.getFloat(KEY_CP_COOL_H, 1f),
            hullHealth = prefs.getFloat(KEY_CP_HULL_H, 1f),
            tireHealth = prefs.getFloat(KEY_CP_TIRE_H, 1f),
            engineOilHealth = prefs.getFloat(KEY_CP_OIL_H, 1f),
            rustLevel = prefs.getFloat(KEY_CP_RUST, 0f),
            driverHealth = prefs.getFloat(KEY_CP_DRIVER_H, 1f),
            driverFocus = prefs.getFloat(KEY_CP_FOCUS, 1f),
            elapsedSec = prefs.getFloat(KEY_CP_ELAPSED, 0f),
            tollPaidTotal = prefs.getInt(KEY_CP_TOLL, 0),
            fuelPaidTotal = prefs.getInt(KEY_CP_FUEL_PAID, 0),
            dhabaPaidTotal = prefs.getInt(KEY_CP_DHABA, 0),
            repairPaidTotal = prefs.getInt(KEY_CP_REPAIR, 0),
            savedAtMs = prefs.getLong(KEY_CP_SAVED_MS, 0L)
        )
    }

    fun clearCheckpoint() {
        val editor = prefs.edit()
        clearCheckpointFields(editor)
        editor.commit()
    }

    fun resetAll() {
        prefs.edit().clear().commit()
    }

    private fun clearCheckpointFields(editor: SharedPreferences.Editor) {
        editor.putBoolean(KEY_HAS_CP, false)
            .remove(KEY_CP_CHAPTER_ID)
            .remove(KEY_CP_TITLE)
            .remove(KEY_CP_TRUCK_ID)
            .remove(KEY_CP_X)
            .remove(KEY_CP_Y)
            .remove(KEY_CP_LEN)
            .remove(KEY_CP_FUEL)
            .remove(KEY_CP_COOL_TEMP)
            .remove(KEY_CP_COOL_H)
            .remove(KEY_CP_HULL_H)
            .remove(KEY_CP_TIRE_H)
            .remove(KEY_CP_OIL_H)
            .remove(KEY_CP_RUST)
            .remove(KEY_CP_DRIVER_H)
            .remove(KEY_CP_FOCUS)
            .remove(KEY_CP_ELAPSED)
            .remove(KEY_CP_TOLL)
            .remove(KEY_CP_FUEL_PAID)
            .remove(KEY_CP_DHABA)
            .remove(KEY_CP_REPAIR)
            .remove(KEY_CP_SAVED_MS)
    }

    companion object {
        private const val PREFS_NAME = "ghat_express_progress"
        private const val MAX_CHAPTER_ID = 20

        private const val KEY_INTRO_SEEN = "intro_seen"
        private const val KEY_PROLOGUE_SEEN = "prologue_seen"
        private const val KEY_TUTORIAL_DONE = "tutorial_completed"
        private const val KEY_LAST_CHAPTER_ID = "last_played_chapter_id"
        private const val KEY_HIGHEST_UNLOCKED = "highest_unlocked_chapter_id"

        private const val KEY_HAS_CP = "has_checkpoint"
        private const val KEY_CP_CHAPTER_ID = "cp_chapter_id"
        private const val KEY_CP_TITLE = "cp_title"
        private const val KEY_CP_TRUCK_ID = "cp_truck_id"
        private const val KEY_CP_X = "cp_x"
        private const val KEY_CP_Y = "cp_y"
        private const val KEY_CP_LEN = "cp_len"
        private const val KEY_CP_FUEL = "cp_fuel"
        private const val KEY_CP_COOL_TEMP = "cp_cool_temp"
        private const val KEY_CP_COOL_H = "cp_cool_h"
        private const val KEY_CP_HULL_H = "cp_hull_h"
        private const val KEY_CP_TIRE_H = "cp_tire_h"
        private const val KEY_CP_OIL_H = "cp_oil_h"
        private const val KEY_CP_RUST = "cp_rust"
        private const val KEY_CP_DRIVER_H = "cp_driver_h"
        private const val KEY_CP_FOCUS = "cp_focus"
        private const val KEY_CP_ELAPSED = "cp_elapsed"
        private const val KEY_CP_TOLL = "cp_toll"
        private const val KEY_CP_FUEL_PAID = "cp_fuel_paid"
        private const val KEY_CP_DHABA = "cp_dhaba"
        private const val KEY_CP_REPAIR = "cp_repair"
        private const val KEY_CP_SAVED_MS = "cp_saved_ms"
    }
}
