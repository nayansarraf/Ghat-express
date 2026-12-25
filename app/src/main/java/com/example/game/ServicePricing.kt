package com.example.game

import com.example.data.local.TruckConditionEntity
import kotlin.math.roundToInt

/**
 * Quote for a single truck maintenance item calculated strictly from real wear/damage.
 */
data class PartServiceQuote(
    val actionKey: String,
    val label: String,
    val health: Float,
    val wearPct: Int,
    val needsService: Boolean,
    val cost: Int
)

/**
 * Complete itemized workshop estimate for a truck.
 * Charging only happens for parts that actually have wear (> 4%).
 */
data class TruckServiceQuote(
    val truckName: String,
    val tierScale: Float,
    val hull: PartServiceQuote,
    val wash: PartServiceQuote,
    val tires: PartServiceQuote,
    val coolant: PartServiceQuote,
    val oil: PartServiceQuote
) {
    val allParts: List<PartServiceQuote> = listOf(hull, wash, tires, coolant, oil)
    val wornParts: List<PartServiceQuote> = allParts.filter { it.needsService }
    val wornCount: Int = wornParts.size
    val rawWornSubtotal: Int = wornParts.sumOf { it.cost }
    val bundleDiscountPct: Int = if (wornCount >= 2) 15 else 0
    val smartBundleCost: Int = when {
        wornCount == 0 -> 0
        wornCount == 1 -> rawWornSubtotal
        else -> {
            val discounted = (rawWornSubtotal * (100 - bundleDiscountPct) / 100f)
            ((discounted / 10f).roundToInt() * 10).coerceAtLeast(40)
        }
    }
    val hasAnyWork: Boolean = wornCount > 0

    fun costForAction(action: String): Int = when (action) {
        "hull" -> hull.cost
        "wash" -> wash.cost
        "tires" -> tires.cost
        "coolant" -> coolant.cost
        "oil" -> oil.cost
        "all" -> smartBundleCost
        else -> smartBundleCost
    }

    fun buttonLabelForBundle(): String = when {
        wornCount == 0 -> "ALL FRESH • NO SERVICE NEEDED"
        wornCount == 1 -> "FIX 1 WORN PART • ₹$smartBundleCost"
        else -> "SERVICE $wornCount WORN PARTS • ₹$smartBundleCost ($bundleDiscountPct% OFF)"
    }
}

object ServicePricing {
    const val WEAR_THRESHOLD = 0.04f

    private fun roundToTen(value: Float): Int = ((value / 10f).roundToInt() * 10)

    private fun quotePart(
        actionKey: String,
        label: String,
        healthRaw: Float,
        fullCostAtZero: Float
    ): PartServiceQuote {
        val health = healthRaw.coerceIn(0f, 1f)
        val wear = (1f - health).coerceIn(0f, 1f)
        val wearPct = (wear * 100f).roundToInt()
        val needsService = wear > WEAR_THRESHOLD
        val cost = if (!needsService) {
            0
        } else {
            // Strictly proportional to actual damage (e.g., 10% wear = ~10% of full repair bill, min ₹40)
            roundToTen(fullCostAtZero * wear).coerceAtLeast(40)
        }
        return PartServiceQuote(
            actionKey = actionKey,
            label = label,
            health = health,
            wearPct = wearPct,
            needsService = needsService,
            cost = cost
        )
    }

    fun calculate(truck: TruckSpec, condition: TruckConditionEntity): TruckServiceQuote {
        val tierScale = truck.massFactor.coerceIn(0.85f, 2.05f)
        val fullHull = (560f * tierScale).coerceIn(480f, 1600f)
        val fullWash = (360f * tierScale).coerceIn(300f, 960f)
        val fullTires = (600f * tierScale).coerceIn(520f, 1680f)
        val fullCoolant = (400f * tierScale).coerceIn(340f, 1080f)
        val fullOil = (460f * tierScale).coerceIn(380f, 1240f)

        return TruckServiceQuote(
            truckName = truck.name,
            tierScale = tierScale,
            hull = quotePart("hull", "Hull Body", condition.hullHealth, fullHull),
            wash = quotePart("wash", "Rust Wash", 1f - condition.rustLevel, fullWash),
            tires = quotePart("tires", "Tires", condition.tireHealth, fullTires),
            coolant = quotePart("coolant", "Coolant", condition.coolantHealth, fullCoolant),
            oil = quotePart("oil", "Engine Oil", condition.engineOilHealth, fullOil)
        )
    }
}
