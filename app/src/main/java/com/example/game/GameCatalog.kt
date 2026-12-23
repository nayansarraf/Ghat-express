package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.PaintEmeraldKonkan
import com.example.ui.theme.PaintHimalayanSlate
import com.example.ui.theme.PaintIndigoPeacock
import com.example.ui.theme.PaintRoyalSaffron
import com.example.ui.theme.PaintTerracotta

enum class TempleStyle { NAGARA, DRAVIDIAN, GOMPA, GURDWARA, COASTAL }

enum class TerrainProfile(val label: String) {
    STEEP_MOUNTAIN("Steep Mountain Ghat"),
    FLAT_SALT_DESERT("Desert & Salt Flat"),
    COASTAL_CAUSEWAY("Coastal Sea Bridge"),
    DEEP_GORGE_CLIFF("Deep Canyon Cliff"),
    HAUNTED_RIDGE("Haunted Foggy Ridge"),
    HIGH_ALPINE_PASS("High Alpine Pass")
}

enum class MissionType {
    STANDARD_HAUL,
    CONVOY_HONK,
    HEAT_COOLANT_RUN,
    TIMED_RELIEF,
    PRECISION_FRAGILE,
    FUEL_ECONOMY,
    FOG_LIGHT_ESCORT,
    ZERO_DAMAGE_HULL,
    SPEED_SPRINT,
    GRAND_FINALE
}

data class ProloguePage(
    val pageNumber: Int,
    val chapterStamp: String,
    val title: String,
    val narration: String,
    @DrawableRes val imageRes: Int
)

data class ChapterDefinition(
    val id: Int,
    val title: String,
    val hindiTitle: String,
    val region: String,
    val altitudeLabel: String,
    val lengthMeters: Float,
    val basePayout: Int,
    val biome: BiomeStyle,
    val weather: WeatherPreset,
    val cargo: CargoType,
    @DrawableRes val backdropRes: Int,
    val coDriverNote: String,
    val seed: Int,
    val mudCount: Int,
    val floodCount: Int,
    val herdCount: Int,
    val rockfallCount: Int,
    val trafficCount: Int,
    val hasTollNaka: Boolean,
    val bridgeStartFraction: Float,
    val bridgeEndFraction: Float,
    val storyTitle: String = "",
    val storyOpening: String = "",
    val storyClosing: String = "",
    val missionType: MissionType = MissionType.STANDARD_HAUL,
    val missionObjectiveLabel: String = "Deliver >= 60% cargo intact",
    val missionTimeLimitSec: Float = 0f,
    val missionTargetInt: Int = 0,
    val missionMinPct: Int = 60,
    val terrainProfile: TerrainProfile = TerrainProfile.STEEP_MOUNTAIN,
    val isHaunted: Boolean = false,
    val rivalId: String = "raghu",
    val sideStoryHook: String = "",
    val loreTitle: String = "",
    val loreBody: String = "",
    val estimatedMinutesLabel: String = "4–5 min"
)

data class UpgradeDefinition(
    val key: String,
    val title: String,
    val subtitle: String,
    val effectPerLevel: String,
    val maxLevel: Int = 5,
    val baseCost: Int,
    val costStep: Int
) {
    fun costForNextLevel(currentLevel: Int): Int =
        if (currentLevel >= maxLevel) 0 else baseCost + (currentLevel - 1) * costStep
}

object GameCatalog {
    val trucks: List<TruckSpec> = listOf(
        TruckSpec(
            id = "chota_hathi", name = "Pahadi Chotu 4W", hindiName = "पहाड़ी छोटू",
            subtitle = "Nimble city-to-ghat starter tempo • Low fuel burn", regionOrigin = "Pune • Maharashtra",
            unlockCost = 0, axleOffsets = listOf(-1.32f, 1.32f), wheelRadius = 0.46f,
            bedStartOffset = -2.2f, bedLength = 2.65f, bedWallHeight = 0.78f, cabLength = 1.50f,
            maxCrates = 4, crateColumns = 2, massFactor = 0.85f, baseTorque = 1.0f,
            springStiffness = 58f, springDamping = 7.8f, fuelEfficiency = 1.28f, payoutBonusMultiplier = 1.0f,
            hasRoofCrown = false, hasTripleHorn = false, aeroDragCd = 0.62f, frontalAreaM2 = 4.6f,
            coolingCapacity = 0.94f, rustResistance = 0.92f, chassisArmor = 0.90f,
            bodyStyle = TruckBodyStyle.MINI_TEMPO,
            showroomBodyColor = Color(0xFFF0EFEA), showroomTrimColor = Color(0xFFE6A124), showroomAccentColor = Color(0xFF28557A),
            zeroToSixtySec = 5.8f, topSpeedKmh = 78f
        ),
        TruckSpec(
            id = "tempo_milk_van", name = "Deccan Dairy 4W", hindiName = "डेक्कन डेयरी वैन",
            subtitle = "Insulated stainless milk tanker • Extra cooling & light sway", regionOrigin = "Kheda • Gujarat",
            unlockCost = 11500, axleOffsets = listOf(-1.55f, 1.48f), wheelRadius = 0.51f,
            bedStartOffset = -2.45f, bedLength = 3.10f, bedWallHeight = 1.24f, cabLength = 1.72f,
            maxCrates = 5, crateColumns = 3, massFactor = 0.94f, baseTorque = 1.12f,
            springStiffness = 64f, springDamping = 8.8f, fuelEfficiency = 1.22f, payoutBonusMultiplier = 1.18f,
            hasRoofCrown = false, hasTripleHorn = false, aeroDragCd = 0.60f, frontalAreaM2 = 5.0f,
            coolingCapacity = 1.42f, rustResistance = 1.22f, chassisArmor = 1.02f,
            bodyStyle = TruckBodyStyle.DAIRY_TANKER,
            showroomBodyColor = Color(0xFF2A6FA8), showroomTrimColor = Color(0xFFF8F9FA), showroomAccentColor = Color(0xFFD63B2F),
            zeroToSixtySec = 7.4f, topSpeedKmh = 84f
        ),
        TruckSpec(
            id = "ghat_king", name = "Ghat King 6W", hindiName = "घाट किंग",
            subtitle = "Iconic 6-wheel painted lorry • Balanced mountain hauler", regionOrigin = "Jaipur • Rajasthan",
            unlockCost = 19500, axleOffsets = listOf(-2.05f, 1.92f), wheelRadius = 0.62f,
            bedStartOffset = -3.4f, bedLength = 4.15f, bedWallHeight = 1.28f, cabLength = 2.25f,
            maxCrates = 6, crateColumns = 3, massFactor = 1.15f, baseTorque = 1.20f,
            springStiffness = 68f, springDamping = 9.0f, fuelEfficiency = 1.02f, payoutBonusMultiplier = 1.28f,
            hasRoofCrown = true, hasTripleHorn = false, aeroDragCd = 0.72f, frontalAreaM2 = 6.2f,
            coolingCapacity = 1.08f, rustResistance = 1.06f, chassisArmor = 1.10f,
            bodyStyle = TruckBodyStyle.CLASSIC_TORPEDO,
            showroomBodyColor = Color(0xFFB8522E), showroomTrimColor = Color(0xFFF5B841), showroomAccentColor = Color(0xFF1F5D63),
            zeroToSixtySec = 10.5f, topSpeedKmh = 86f
        ),
        TruckSpec(
            id = "thar_camel_4x4", name = "Marwar Camel 4x4", hindiName = "मारवाड़ ऊँट 4x4",
            subtitle = "Desert canvas-hoop 4x4 • High clearance & snorkel", regionOrigin = "Jaisalmer • Rajasthan",
            unlockCost = 29000, axleOffsets = listOf(-1.68f, 1.62f), wheelRadius = 0.61f,
            bedStartOffset = -2.65f, bedLength = 3.25f, bedWallHeight = 1.18f, cabLength = 1.98f,
            maxCrates = 5, crateColumns = 3, massFactor = 0.96f, baseTorque = 1.32f,
            springStiffness = 70f, springDamping = 9.2f, fuelEfficiency = 1.18f, payoutBonusMultiplier = 1.34f,
            hasRoofCrown = false, hasTripleHorn = false, aeroDragCd = 0.64f, frontalAreaM2 = 5.2f,
            coolingCapacity = 1.62f, rustResistance = 1.32f, chassisArmor = 1.18f,
            bodyStyle = TruckBodyStyle.DESERT_OVERLAND,
            showroomBodyColor = Color(0xFFB99A6B), showroomTrimColor = Color(0xFF4F5D3A), showroomAccentColor = Color(0xFFD9642E),
            zeroToSixtySec = 6.8f, topSpeedKmh = 90f
        ),
        TruckSpec(
            id = "dakshin_express", name = "Dakshin Express 6W", hindiName = "दक्षिण एक्सप्रेस",
            subtitle = "Flat-face aero container express • Top coastal rust shield", regionOrigin = "Chennai • Tamil Nadu",
            unlockCost = 38500, axleOffsets = listOf(-2.15f, 1.95f), wheelRadius = 0.60f,
            bedStartOffset = -3.55f, bedLength = 4.45f, bedWallHeight = 1.56f, cabLength = 1.92f,
            maxCrates = 6, crateColumns = 3, massFactor = 1.12f, baseTorque = 1.26f,
            springStiffness = 72f, springDamping = 9.6f, fuelEfficiency = 1.12f, payoutBonusMultiplier = 1.38f,
            hasRoofCrown = false, hasTripleHorn = false, aeroDragCd = 0.66f, frontalAreaM2 = 5.9f,
            coolingCapacity = 1.28f, rustResistance = 1.45f, chassisArmor = 1.15f,
            bodyStyle = TruckBodyStyle.SLEEPER_EXPRESS,
            showroomBodyColor = Color(0xFF1F6E5C), showroomTrimColor = Color(0xFFF6D258), showroomAccentColor = Color(0xFFE55934),
            zeroToSixtySec = 9.4f, topSpeedKmh = 96f
        ),
        TruckSpec(
            id = "aravalli_tipper", name = "Aravalli Tipper 6W", hindiName = "अरावली टिपर",
            subtitle = "Quarry V-rib dump hopper • Hydraulic lift & armor", regionOrigin = "Makrana • Rajasthan",
            unlockCost = 48000, axleOffsets = listOf(-2.20f, 1.95f), wheelRadius = 0.64f,
            bedStartOffset = -3.60f, bedLength = 4.30f, bedWallHeight = 1.48f, cabLength = 2.08f,
            maxCrates = 7, crateColumns = 3, massFactor = 1.32f, baseTorque = 1.40f,
            springStiffness = 80f, springDamping = 10.6f, fuelEfficiency = 0.98f, payoutBonusMultiplier = 1.44f,
            hasRoofCrown = false, hasTripleHorn = false, aeroDragCd = 0.75f, frontalAreaM2 = 6.5f,
            coolingCapacity = 1.36f, rustResistance = 1.20f, chassisArmor = 1.52f,
            bodyStyle = TruckBodyStyle.QUARRY_TIPPER,
            showroomBodyColor = Color(0xFFD99A1E), showroomTrimColor = Color(0xFF282B2E), showroomAccentColor = Color(0xFFBA3A27),
            zeroToSixtySec = 13.4f, topSpeedKmh = 82f
        ),
        TruckSpec(
            id = "punjab_sher", name = "Punjab Sher 8W", hindiName = "पंजाब शेर",
            subtitle = "Ornate scalloped Maharaja crown • Twin vertical stacks", regionOrigin = "Ludhiana • Punjab",
            unlockCost = 62000, axleOffsets = listOf(-2.55f, -1.25f, 2.10f), wheelRadius = 0.63f,
            bedStartOffset = -3.85f, bedLength = 4.75f, bedWallHeight = 1.42f, cabLength = 2.38f,
            maxCrates = 8, crateColumns = 4, massFactor = 1.36f, baseTorque = 1.42f,
            springStiffness = 78f, springDamping = 10.2f, fuelEfficiency = 0.96f, payoutBonusMultiplier = 1.50f,
            hasRoofCrown = true, hasTripleHorn = true, aeroDragCd = 0.74f, frontalAreaM2 = 6.8f,
            coolingCapacity = 1.20f, rustResistance = 1.18f, chassisArmor = 1.35f,
            bodyStyle = TruckBodyStyle.PUNJABI_CROWN,
            showroomBodyColor = Color(0xFFAD2E24), showroomTrimColor = Color(0xFFFFCA28), showroomAccentColor = Color(0xFF1A6546),
            zeroToSixtySec = 14.8f, topSpeedKmh = 88f
        ),
        TruckSpec(
            id = "sundarban_cruiser", name = "Sundarban Cruiser 6W", hindiName = "सुंदरबन क्रूज़र",
            subtitle = "Elevated snorkel ferry rig • Waterproof tarp dome", regionOrigin = "Kolkata • West Bengal",
            unlockCost = 76000, axleOffsets = listOf(-2.22f, 2.02f), wheelRadius = 0.65f,
            bedStartOffset = -3.62f, bedLength = 4.55f, bedWallHeight = 1.36f, cabLength = 2.18f,
            maxCrates = 7, crateColumns = 3, massFactor = 1.24f, baseTorque = 1.38f,
            springStiffness = 76f, springDamping = 10.0f, fuelEfficiency = 1.08f, payoutBonusMultiplier = 1.56f,
            hasRoofCrown = true, hasTripleHorn = true, aeroDragCd = 0.68f, frontalAreaM2 = 6.3f,
            coolingCapacity = 1.30f, rustResistance = 1.78f, chassisArmor = 1.38f,
            bodyStyle = TruckBodyStyle.MONSOON_FERRY,
            showroomBodyColor = Color(0xFF1C5F7A), showroomTrimColor = Color(0xFFF5B841), showroomAccentColor = Color(0xFF0E3947),
            zeroToSixtySec = 12.2f, topSpeedKmh = 85f
        ),
        TruckSpec(
            id = "kerala_timber_8w", name = "Malabar Timber 8W", hindiName = "मालाबार टिम्बर",
            subtitle = "Open log-bunk flatbed • Stacked teakwood timber load", regionOrigin = "Kochi • Kerala",
            unlockCost = 92000, axleOffsets = listOf(-2.68f, -1.36f, 2.20f), wheelRadius = 0.63f,
            bedStartOffset = -3.95f, bedLength = 4.95f, bedWallHeight = 1.30f, cabLength = 2.24f,
            maxCrates = 8, crateColumns = 4, massFactor = 1.38f, baseTorque = 1.46f,
            springStiffness = 80f, springDamping = 11.2f, fuelEfficiency = 1.04f, payoutBonusMultiplier = 1.62f,
            hasRoofCrown = true, hasTripleHorn = true, aeroDragCd = 0.72f, frontalAreaM2 = 6.7f,
            coolingCapacity = 1.32f, rustResistance = 1.66f, chassisArmor = 1.40f,
            bodyStyle = TruckBodyStyle.TIMBER_FLATBED,
            showroomBodyColor = Color(0xFF28603C), showroomTrimColor = Color(0xFFF3DEC0), showroomAccentColor = Color(0xFF7A4B2A),
            zeroToSixtySec = 15.8f, topSpeedKmh = 83f
        ),
        TruckSpec(
            id = "maharaja_10", name = "Maharaja 10W", hindiName = "महाराजा 10-चक्का",
            subtitle = "Long-hood triple-axle sleeper • Twin chrome chimneys", regionOrigin = "Indore • Madhya Pradesh",
            unlockCost = 115000, axleOffsets = listOf(-2.85f, -1.45f, 2.35f), wheelRadius = 0.64f,
            bedStartOffset = -4.05f, bedLength = 5.1f, bedWallHeight = 1.40f, cabLength = 2.52f,
            maxCrates = 9, crateColumns = 3, massFactor = 1.48f, baseTorque = 1.48f,
            springStiffness = 82f, springDamping = 10.8f, fuelEfficiency = 0.88f, payoutBonusMultiplier = 1.65f,
            hasRoofCrown = true, hasTripleHorn = true, aeroDragCd = 0.78f, frontalAreaM2 = 7.4f,
            coolingCapacity = 1.26f, rustResistance = 1.24f, chassisArmor = 1.45f,
            bodyStyle = TruckBodyStyle.TRIPLE_AXLE_ROYAL,
            showroomBodyColor = Color(0xFF5E2B57), showroomTrimColor = Color(0xFFF7C948), showroomAccentColor = Color(0xFFD9642E),
            zeroToSixtySec = 17.2f, topSpeedKmh = 89f
        ),
        TruckSpec(
            id = "himalaya_tusker", name = "Himalaya Tusker 10W", hindiName = "हिमालय टस्कर",
            subtitle = "High-pass snow-plow expedition rig • Insulated arctic box", regionOrigin = "Manali • Himachal Pradesh",
            unlockCost = 145000, axleOffsets = listOf(-2.95f, -1.52f, 2.40f), wheelRadius = 0.66f,
            bedStartOffset = -4.2f, bedLength = 5.2f, bedWallHeight = 1.54f, cabLength = 2.35f,
            maxCrates = 9, crateColumns = 3, massFactor = 1.54f, baseTorque = 1.62f,
            springStiffness = 88f, springDamping = 11.6f, fuelEfficiency = 0.92f, payoutBonusMultiplier = 1.82f,
            hasRoofCrown = false, hasTripleHorn = true, aeroDragCd = 0.76f, frontalAreaM2 = 7.5f,
            coolingCapacity = 1.38f, rustResistance = 1.48f, chassisArmor = 1.60f,
            bodyStyle = TruckBodyStyle.ALPINE_EXPEDITION,
            showroomBodyColor = Color(0xFFD95826), showroomTrimColor = Color(0xFFEFF3F5), showroomAccentColor = Color(0xFF284C6E),
            zeroToSixtySec = 16.5f, topSpeedKmh = 86f
        ),
        TruckSpec(
            id = "bharat_sovereign", name = "Bharat Sovereign 12W", hindiName = "भारत सम्राट",
            subtitle = "Modern 4-axle euro sleeper cab • Full aero skirts", regionOrigin = "Jamshedpur • Jharkhand",
            unlockCost = 172000, axleOffsets = listOf(-3.25f, -2.05f, -0.85f, 2.45f), wheelRadius = 0.66f,
            bedStartOffset = -4.35f, bedLength = 5.55f, bedWallHeight = 1.64f, cabLength = 2.15f,
            maxCrates = 12, crateColumns = 4, massFactor = 1.72f, baseTorque = 1.84f,
            springStiffness = 96f, springDamping = 12.6f, fuelEfficiency = 0.84f, payoutBonusMultiplier = 2.15f,
            hasRoofCrown = false, hasTripleHorn = true, aeroDragCd = 0.80f, frontalAreaM2 = 7.9f,
            coolingCapacity = 1.46f, rustResistance = 1.55f, chassisArmor = 1.82f,
            bodyStyle = TruckBodyStyle.MODERN_HIGHWAY_EURO,
            showroomBodyColor = Color(0xFF1F3B6E), showroomTrimColor = Color(0xFFE3E9F0), showroomAccentColor = Color(0xFFE8A124),
            zeroToSixtySec = 18.8f, topSpeedKmh = 92f
        ),
        TruckSpec(
            id = "vajra_titan_14w", name = "Vajra Titan 14W", hindiName = "वज्र टाइटन 14-चक्का",
            subtitle = "5-axle armored wedge cab • External roll-cage flatbed", regionOrigin = "Nagpur • Maharashtra",
            unlockCost = 195000, axleOffsets = listOf(-3.45f, -2.35f, -1.25f, 1.45f, 2.55f), wheelRadius = 0.67f,
            bedStartOffset = -4.55f, bedLength = 5.85f, bedWallHeight = 1.38f, cabLength = 2.42f,
            maxCrates = 14, crateColumns = 4, massFactor = 1.88f, baseTorque = 2.08f,
            springStiffness = 108f, springDamping = 13.8f, fuelEfficiency = 0.80f, payoutBonusMultiplier = 2.45f,
            hasRoofCrown = false, hasTripleHorn = true, aeroDragCd = 0.82f, frontalAreaM2 = 8.4f,
            coolingCapacity = 1.60f, rustResistance = 1.68f, chassisArmor = 2.10f,
            bodyStyle = TruckBodyStyle.ARMORED_COLOSSUS,
            showroomBodyColor = Color(0xFF4B5644), showroomTrimColor = Color(0xFFD99A26), showroomAccentColor = Color(0xFF282D26),
            zeroToSixtySec = 20.4f, topSpeedKmh = 84f
        ),
        TruckSpec(
            id = "garuda_16w_titan", name = "Garuda Sovereign 16W", hindiName = "गरुड़ सम्राट 16W",
            subtitle = "Articulated tractor-trailer flagship • 5th-wheel gooseneck!", regionOrigin = "Sriperumbudur • Tamil Nadu",
            unlockCost = 215000, axleOffsets = listOf(-3.65f, -2.55f, -1.45f, 1.35f, 2.65f), wheelRadius = 0.68f,
            bedStartOffset = -4.75f, bedLength = 6.15f, bedWallHeight = 1.66f, cabLength = 2.56f,
            maxCrates = 16, crateColumns = 4, massFactor = 2.02f, baseTorque = 2.28f,
            springStiffness = 116f, springDamping = 14.8f, fuelEfficiency = 0.78f, payoutBonusMultiplier = 2.75f,
            hasRoofCrown = true, hasTripleHorn = true, aeroDragCd = 0.84f, frontalAreaM2 = 8.8f,
            coolingCapacity = 1.72f, rustResistance = 1.78f, chassisArmor = 2.35f,
            bodyStyle = TruckBodyStyle.ARTICULATED_FLAGSHIP,
            showroomBodyColor = Color(0xFF8C1D28), showroomTrimColor = Color(0xFFF6C652), showroomAccentColor = Color(0xFF1F2730),
            zeroToSixtySec = 22.0f, topSpeedKmh = 82f
        )
    )

    val chapters: List<ChapterDefinition> = listOf(
        ChapterDefinition(
            id = 1, title = "Amber Gate Dawn", hindiTitle = "अंबर घाटी",
            region = "Aravalli Fort • Rajasthan", altitudeLabel = "1,420m",
            lengthMeters = 3000f, basePayout = 1150, biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.GOLDEN_HOUR, cargo = CargoType.BRASS_SPICES,
            backdropRes = R.drawable.img_vista_sandstone,
            coDriverNote = "Steep sandstone ramparts ahead! Prove the old rig climbs cleanly with brass spices.",
            seed = 101, mudCount = 2, floodCount = 0, herdCount = 4, rockfallCount = 2, trafficCount = 4,
            hasTollNaka = true, bridgeStartFraction = 0.25f, bridgeEndFraction = 0.34f,
            storyTitle = "The First Ledger at Amber",
            storyOpening = "The dawn wholesale auction below Amber Fort waits on your father's brassware and chili sacks. Twelve shopkeepers pooled their advance after the transport strike — miss this morning bell and the old garage loses its route license for good.",
            storyClosing = "The Aravalli merchants stamp the brass ledger. The family lorry earns its first star!",
            missionType = MissionType.STANDARD_HAUL,
            missionObjectiveLabel = "Deliver >= 70% spice crates intact",
            missionMinPct = 70, terrainProfile = TerrainProfile.STEEP_MOUNTAIN,
            rivalId = "raghu",
            sideStoryHook = "Chacha Raghu slipped his rusted silver key ring onto your mirror: \"Twenty passes, Raju. Keep the receipt book dry and never skip a Chai Dhaba.\"",
            loreTitle = "Amber's Brass Caravan Toll",
            loreBody = "Before tarmac hugged the Aravalli cliffs, spice merchants carried camel loads through Suraj Pol at first light. Truckers still ring their horn thrice at the first milestone to honor the old watchtower guards.",
            estimatedMinutesLabel = "4 min"
        ),
        ChapterDefinition(
            id = 2, title = "Bhangarh Fort Midnight", hindiTitle = "भानगढ़ किला",
            region = "Haunted Ruins • Alwar, Rajasthan", altitudeLabel = "960m",
            lengthMeters = 3180f, basePayout = 1380, biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.NIGHT_FOG, cargo = CargoType.MARIGOLD_BASKETS,
            backdropRes = R.drawable.img_vista_sandstone,
            coDriverNote = "Do NOT kill your FOG+ lamps near the broken archway! Sound your horn if pale figures cross the mist.",
            seed = 122, mudCount = 2, floodCount = 1, herdCount = 3, rockfallCount = 3, trafficCount = 3,
            hasTollNaka = true, bridgeStartFraction = 0.41f, bridgeEndFraction = 0.49f,
            storyTitle = "The Cursed Gate After Sunset",
            storyOpening = "Guards lock Bhangarh's inner gate at sundown, yet the outer hillside shrine ran out of garlands before the annual night vigil. Elderly priest Pt. Hari sent a boy on a bicycle to find one driver brave enough to run the darkened ridge road.",
            storyClosing = "Your golden beam kept the cold shadows back past the ruined bastion. The shrine lamps burn bright!",
            missionType = MissionType.FOG_LIGHT_ESCORT,
            missionObjectiveLabel = "Use FOG+ beam >= 15s, <= 1 crash",
            missionTargetInt = 15, missionMinPct = 65,
            terrainProfile = TerrainProfile.HAUNTED_RIDGE, isHaunted = true,
            rivalId = "kabir",
            sideStoryHook = "Kabir \"Shadow\" Rathore left a chalk note on the gatepost: \"Your headlights blink twice at kilometer two. Blow the brass horn or watch who rides beside your mudguard.\"",
            loreTitle = "The Forbidden Dusk of Bhangarh",
            loreBody = "Stone chhatris and empty bazar arches sit silent inside Alwar's forested bowl. Local legend forbids staying past sunset; night haulers report diesel needles shivering, distant ghungroo bells, and lantern orbs drifting above dry wells.",
            estimatedMinutesLabel = "4–5 min"
        ),
        ChapterDefinition(
            id = 3, title = "Punjab GT Harvest Run", hindiTitle = "पंजाब ग्रैंड ट्रंक",
            region = "Golden Gurdwara Road • Punjab", altitudeLabel = "420m",
            lengthMeters = 3280f, basePayout = 1580, biome = BiomeStyle.VILLAGE,
            weather = WeatherPreset.BRIGHT_FESTIVAL, cargo = CargoType.MARIGOLD_BASKETS,
            backdropRes = R.drawable.img_vista_village,
            coDriverNote = "Baisakhi tractors pack the highway! Honk politely so autos, buses & cows step off onto the grass.",
            seed = 155, mudCount = 2, floodCount = 0, herdCount = 5, rockfallCount = 1, trafficCount = 6,
            hasTollNaka = true, bridgeStartFraction = 0.56f, bridgeEndFraction = 0.64f,
            storyTitle = "Clear the Baisakhi Baraat",
            storyOpening = "Wheat wagons, brass bands, and pilgrim buses choke the Grand Trunk Road toward Amritsar. Every farmer's basket of marigolds must reach the Langar kitchen before noon — without frightening a single bullock or commuter.",
            storyClosing = "Every animal and tempo waved you through at the sound of your horn. The Langar arch shines gold!",
            missionType = MissionType.CONVOY_HONK,
            missionObjectiveLabel = "Horn-clear >= 5 vehicles or herds",
            missionTargetInt = 5, missionMinPct = 60,
            terrainProfile = TerrainProfile.FLAT_SALT_DESERT,
            rivalId = "harbhajan",
            sideStoryHook = "Ustad Harbhajan rolls alongside with his gleaming triple-horn Punjab Sher, chuckling over the CB: \"Beat me to Beas bridge without rattling a single petal, chhote!\"",
            loreTitle = "Mileposts of the Grand Trunk",
            loreBody = "One of Asia's oldest highways, lined with kos-minar stone pillars and shaded banyan dhabas where tandoori rotis still feed night haulers at three in the morning.",
            estimatedMinutesLabel = "4–5 min"
        ),
        ChapterDefinition(
            id = 4, title = "Kuldhara Ghost Village", hindiTitle = "कुलधरा प्रेत ग्राम",
            region = "Abandoned Desert • Jaisalmer", altitudeLabel = "240m",
            lengthMeters = 3420f, basePayout = 1800, biome = BiomeStyle.KUTCH,
            weather = WeatherPreset.DENSE_MIST, cargo = CargoType.SOLAR_PANELS,
            backdropRes = R.drawable.img_vista_kutch,
            coDriverNote = "Desert pumps are rationed — top up wisely and keep FOG+ lit if pale dust figures appear on the sand.",
            seed = 166, mudCount = 1, floodCount = 0, herdCount = 3, rockfallCount = 3, trafficCount = 3,
            hasTollNaka = false, bridgeStartFraction = 0.30f, bridgeEndFraction = 0.38f,
            storyTitle = "Lights for the Empty Town",
            storyOpening = "Engineers are installing night-watch solar beacons across the deserted lanes of Kuldhara after thieves stripped the old copper wire. The dry wind drags cold mist over roofless mud walls, and every single drop in your tank counts.",
            storyClosing = "Warm beacons blink awake along the empty sand walls while your needle still hovers safely above reserve.",
            missionType = MissionType.FUEL_ECONOMY,
            missionObjectiveLabel = "Finish with >= 25% diesel left",
            missionMinPct = 25, terrainProfile = TerrainProfile.FLAT_SALT_DESERT, isHaunted = true,
            rivalId = "kabir",
            sideStoryHook = "Meena Didi whispers on channel 7: \"Kabir swore nobody stayed past midnight at Kuldhara without hearing shutters slam on houses that have no doors.\"",
            loreTitle = "The Village That Vanished in One Night",
            loreBody = "Around 1825, eighty-four Paliwal Brahmin villages supposedly emptied overnight to escape a tyrannical minister, leaving behind sandstone lanes, stepwells, and a curse forbidding new roofs.",
            estimatedMinutesLabel = "4–5 min"
        ),
        ChapterDefinition(
            id = 5, title = "Rann of Kutch Mirage", hindiTitle = "कच्छ रण यात्रा",
            region = "White Salt Flats • Gujarat", altitudeLabel = "180m",
            lengthMeters = 3560f, basePayout = 2050, biome = BiomeStyle.KUTCH,
            weather = WeatherPreset.HEATWAVE, cargo = CargoType.FRESH_MILK,
            backdropRes = R.drawable.img_vista_kutch,
            coDriverNote = "Blinding salt glare spikes the thermometer! Keep coolant below 102°C so the milk never spoils.",
            seed = 188, mudCount = 1, floodCount = 0, herdCount = 3, rockfallCount = 2, trafficCount = 4,
            hasTollNaka = true, bridgeStartFraction = 0.33f, bridgeEndFraction = 0.42f,
            storyTitle = "Race the White Mirage",
            storyOpening = "Two hundred village families in Bhuj woke up to a broken chilling generator in peak summer heat. Haul their stainless dairy cans across the scorching salt crust before the radiator temperature boils past the safe line.",
            storyClosing = "Chilled cans reach the cooperative dock completely fresh. Calm throttle saved the whole village's pay!",
            missionType = MissionType.HEAT_COOLANT_RUN,
            missionObjectiveLabel = "Keep peak coolant <= 102°C",
            missionTargetInt = 102, missionMinPct = 65,
            terrainProfile = TerrainProfile.FLAT_SALT_DESERT,
            rivalId = "meena",
            sideStoryHook = "Meena Didi checks her own tanker gauge: \"Salt eats steel underneath while the sun bakes your radiator on top. Hit the Chai Dhaba early!\"",
            loreTitle = "Shimmering Salt Crust of the Rann",
            loreBody = "Every winter the monsoon flood evaporates into blinding hexagonal salt mirrors stretching to Pakistan. Mirages turn distant water towers upside down and punish over-revving diesel engines.",
            estimatedMinutesLabel = "4–5 min"
        ),
        ChapterDefinition(
            id = 6, title = "Dumas Beach Black Sands", hindiTitle = "डुमास काली रेत",
            region = "Haunted Shore Road • Surat", altitudeLabel = "12m",
            lengthMeters = 3480f, basePayout = 2280, biome = BiomeStyle.KONKAN,
            weather = WeatherPreset.TWILIGHT_STORM, cargo = CargoType.VARANASI_SILK,
            backdropRes = R.drawable.img_vista_konkan,
            coDriverNote = "Black tides wash the seawall at midnight! Keep moving — cross inside 265 seconds and honk clear of shadows.",
            seed = 195, mudCount = 2, floodCount = 3, herdCount = 3, rockfallCount = 2, trafficCount = 4,
            hasTollNaka = false, bridgeStartFraction = 0.44f, bridgeEndFraction = 0.56f,
            storyTitle = "Before the Black Tide Seals",
            storyOpening = "An export weaver missed the afternoon train from Surat with wedding silk wrapped in waxed cloth. Only the low seawall track beside Dumas Black Sands remains open — and high tide swallows it while storm thunder rolls in.",
            storyClosing = "Salt spray whips your mudguards as the rear wheels clear dry pavement just ahead of the black surge!",
            missionType = MissionType.TIMED_RELIEF,
            missionObjectiveLabel = "Beat the midnight tide (<= 460s)",
            missionTimeLimitSec = 460f, missionMinPct = 60,
            terrainProfile = TerrainProfile.COASTAL_CAUSEWAY, isHaunted = true,
            rivalId = "suresh",
            sideStoryHook = "Suresh \"Nitro\" Verma scoffs on the radio: \"Even I don't kill the engine on Dumas beach. Last monsoon my mirror caught a man walking straight out into the waves.\"",
            loreTitle = "Whispers on the Black Shore",
            loreBody = "Rich iron sands give Dumas its coal-black shine. Old coastal burial lore and howling Arabian Sea squalls make even seasoned Gujarat freight drivers race past without stopping.",
            estimatedMinutesLabel = "4–5 min"
        ),
        ChapterDefinition(
            id = 7, title = "Konkan Amboli Cliffs", hindiTitle = "कोंकण मानसून",
            region = "Amboli Wet Switchbacks • Goa", altitudeLabel = "1,890m",
            lengthMeters = 3650f, basePayout = 2550, biome = BiomeStyle.KONKAN,
            weather = WeatherPreset.MONSOON, cargo = CargoType.ALPHONSO,
            backdropRes = R.drawable.img_vista_konkan,
            coDriverNote = "Monsoon waterfalls crash across steep rock curves. Beat the 280s ferry horn at Ratnagiri!",
            seed = 202, mudCount = 3, floodCount = 3, herdCount = 3, rockfallCount = 3, trafficCount = 5,
            hasTollNaka = true, bridgeStartFraction = 0.47f, bridgeEndFraction = 0.57f,
            storyTitle = "Last Barge Out of Ratnagiri",
            storyOpening = "Orchard workers picked their best Alphonso harvest through pouring rain before the storm bruised the fruit. The Mumbai coastal barge lowers its chain ramp in under eight minutes — miss it and the season's crate load rots on the pier.",
            storyClosing = "Rain pours off the crown as your bumper clears the ferry gate right before the horn echoes across the bay!",
            missionType = MissionType.TIMED_RELIEF,
            missionObjectiveLabel = "Reach dock within 460s",
            missionTimeLimitSec = 460f, missionMinPct = 60,
            terrainProfile = TerrainProfile.STEEP_MOUNTAIN,
            rivalId = "suresh",
            sideStoryHook = "Suresh challenges you to match his Amboli wet-tarmac pace, forgetting that mango crates bruise twice as fast when you slam the air brakes.",
            loreTitle = "India's Wettest Coastal Ghat",
            loreBody = "Amboli receives relentless Sahyadri rainfall that turns roadside culverts into white waterfalls. Every hairpin guard-stone is painted alternating black and yellow to catch amber fog beams.",
            estimatedMinutesLabel = "4–5 min"
        ),
        ChapterDefinition(
            id = 8, title = "Hampi Boulder Gorge", hindiTitle = "हम्पी पाषाण घाटी",
            region = "Ruined Chariot Valley • Karnataka", altitudeLabel = "640m",
            lengthMeters = 3780f, basePayout = 2820, biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.HEATWAVE, cargo = CargoType.JAIPUR_MARBLE,
            backdropRes = R.drawable.img_vista_sandstone,
            coDriverNote = "Loose granite boulders crowd this canyon drop! Keep hull health at or above 80%.",
            seed = 244, mudCount = 2, floodCount = 0, herdCount = 3, rockfallCount = 5, trafficCount = 4,
            hasTollNaka = true, bridgeStartFraction = 0.32f, bridgeEndFraction = 0.42f,
            storyTitle = "Carved Pillars for the Restoration",
            storyOpening = "Master sculptors spent eleven months chiseling replacement stone for Hampi's heritage corridor. One reckless sideswipe against the cliff wall bends your steel bed and cracks their life's work beyond repair.",
            storyClosing = "Artisans lay jasmine across your bumper beside the stone chariot. Not a single hairline crack marred the stone!",
            missionType = MissionType.ZERO_DAMAGE_HULL,
            missionObjectiveLabel = "Keep truck hull >= 80% intact",
            missionMinPct = 80, terrainProfile = TerrainProfile.DEEP_GORGE_CLIFF,
            rivalId = "meena",
            sideStoryHook = "Meena Didi spots your heavy marble manifest: \"Leave your retarder engaged downhill. One loose boulder in Hampi takes a week's earnings off your hull bill.\"",
            loreTitle = "Granite Giants of Vijayanagara",
            loreBody = "Stacked volcanic boulders loom above the Tungabhadra valley like frozen waves. Old quarry cart-tracks still run parallel to the modern heritage highway.",
            estimatedMinutesLabel = "5 min"
        ),
        ChapterDefinition(
            id = 9, title = "Nilgiri Ooty Mist Pass", hindiTitle = "नीलगिरि धुंध",
            region = "Tea & Gopuram Road • Tamil Nadu", altitudeLabel = "2,240m",
            lengthMeters = 3920f, basePayout = 3100, biome = BiomeStyle.NILGIRI,
            weather = WeatherPreset.DENSE_MIST, cargo = CargoType.DARJEELING_TEA,
            backdropRes = R.drawable.img_vista_nilgiri,
            coDriverNote = "Thirty-six misty hairpins climb ahead! Keep >= 88% prize tea chests dry and seated.",
            seed = 303, mudCount = 3, floodCount = 1, herdCount = 4, rockfallCount = 4, trafficCount = 5,
            hasTollNaka = true, bridgeStartFraction = 0.34f, bridgeEndFraction = 0.44f,
            storyTitle = "The First-Flush Auction",
            storyOpening = "An estate outside Coonoor harvested its rarest first-flush silver tea after weeks of dry fog. Buyers at the Ooty auction pay double only if the wax-sealed chests arrive unbruised and untouched by mud splash.",
            storyClosing = "Every brass tea seal rings intact. The estate manager wires auction commission straight to your ledger!",
            missionType = MissionType.PRECISION_FRAGILE,
            missionObjectiveLabel = "Keep >= 88% tea chests intact",
            missionMinPct = 88, terrainProfile = TerrainProfile.STEEP_MOUNTAIN,
            rivalId = "harbhajan",
            sideStoryHook = "Ustad Harbhajan once tipped three chests of Nilgiri tea near Kallar curve — he still keeps a brass saucer on his dashboard as a reminder to feather the brakes.",
            loreTitle = "Thirty-Six Hairpins of the Blue Mountains",
            loreBody = "Built by planters and mountain masons in the 19th century, the Mettupalayam–Ooty ghat climbs over two kilometers through eucalyptus scent, tea terraces, and sudden cloudbanks.",
            estimatedMinutesLabel = "5 min"
        ),
        ChapterDefinition(
            id = 10, title = "Pamban Sea Bridge Run", hindiTitle = "पंबन सागर सेतु",
            region = "Rameswaram Island • Tamil Nadu", altitudeLabel = "18m",
            lengthMeters = 4040f, basePayout = 3400, biome = BiomeStyle.NILGIRI,
            weather = WeatherPreset.TROPICAL_DRIZZLE, cargo = CargoType.MYSORE_SANDALWOOD,
            backdropRes = R.drawable.img_vista_sundarban,
            coDriverNote = "Ocean gusts push across the long viaduct! Use your horn cleanly to part island buses.",
            seed = 328, mudCount = 0, floodCount = 3, herdCount = 2, rockfallCount = 1, trafficCount = 6,
            hasTollNaka = true, bridgeStartFraction = 0.24f, bridgeEndFraction = 0.62f,
            storyTitle = "Across the Singing Sea",
            storyOpening = "Temple carpenters on Rameswaram Island ordered aged Mysore sandalwood for the annual chariot festival. Only a narrow sea link joins the island to the mainland, packed wall-to-wall with pilgrim coaches in crosswinds.",
            storyClosing = "Temple bells of Ramanathaswamy welcome your rig as salty gusts break behind the long concrete viaduct.",
            missionType = MissionType.CONVOY_HONK,
            missionObjectiveLabel = "Horn-clear >= 5 vehicles or herds",
            missionTargetInt = 5, missionMinPct = 65,
            terrainProfile = TerrainProfile.COASTAL_CAUSEWAY,
            rivalId = "raghu",
            sideStoryHook = "Halfway across India! Chacha Raghu marks the tenth stamp in red ink: \"Ten passes down, beta. From here north, the roads start testing your soul.\"",
            loreTitle = "Bridge Over the Palk Strait",
            loreBody = "Twin ribbons of steel and concrete leap turquoise waves toward Rameswaram. Salt mist forces every truck driver to scrub their undercarriage after crossing or watch rust swallow the leaf springs.",
            estimatedMinutesLabel = "5 min"
        ),
        ChapterDefinition(
            id = 11, title = "Chambal Ravine Mail", hindiTitle = "चंबल बीहड़ डाक",
            region = "Dusty Ravines • Morena, MP-UP", altitudeLabel = "240m",
            lengthMeters = 4180f, basePayout = 3720, biome = BiomeStyle.CHAMBAL,
            weather = WeatherPreset.DUST_STORM, cargo = CargoType.BRASS_SPICES,
            backdropRes = R.drawable.img_vista_sandstone,
            coDriverNote = "Blinding Loo dust storm sweeps the haunted gullies! Beat the 305s mail train & disperse phantoms with horn.",
            seed = 521, mudCount = 2, floodCount = 0, herdCount = 4, rockfallCount = 4, trafficCount = 5,
            hasTollNaka = true, bridgeStartFraction = 0.38f, bridgeEndFraction = 0.48f,
            storyTitle = "Before the Sorting Train Departs",
            storyOpening = "A howling dust storm halted daytime mail vans crossing the Chambal gullies. Carry sealed postal trunks and village parcel crates before the 420-second junction train leaves Agra Cantt without them.",
            storyClosing = "Brown dust coats your windshield as the postal master locks the bags onto the red mail coach with a salute!",
            missionType = MissionType.TIMED_RELIEF,
            missionObjectiveLabel = "Beat mail train (<= 420s)",
            missionTimeLimitSec = 420f, missionMinPct = 65,
            terrainProfile = TerrainProfile.DEEP_GORGE_CLIFF, isHaunted = true,
            rivalId = "kabir",
            sideStoryHook = "Kabir Rathore's static-laced voice cuts in: \"Watch the old brick kiln at half-distance. That lantern isn't a highway patrolman — keep your beam high.\"",
            loreTitle = "Shadows of the Chambal Badlands",
            loreBody = "Labyrinthine sandstone ravines carved by centuries of floods once hid outlaws and night riders. Even today, dusk haulers say ghostly hoofbeats echo beside stalled mail trucks.",
            estimatedMinutesLabel = "5 min"
        ),
        ChapterDefinition(
            id = 12, title = "Makrana Marble Quarry", hindiTitle = "मकराना संगमरमर",
            region = "White Quarry Canyon • Rajasthan", altitudeLabel = "480m",
            lengthMeters = 4280f, basePayout = 4050, biome = BiomeStyle.ARAVALLI_QUARRY,
            weather = WeatherPreset.HEATWAVE, cargo = CargoType.JAIPUR_MARBLE,
            backdropRes = R.drawable.img_vista_kutch,
            coDriverNote = "Quarry dust & blistering noon heat! Haul massive marble blocks with coolant <= 103°C.",
            seed = 543, mudCount = 2, floodCount = 0, herdCount = 3, rockfallCount = 5, trafficCount = 5,
            hasTollNaka = true, bridgeStartFraction = 0.35f, bridgeEndFraction = 0.44f,
            storyTitle = "The White Slab from Makrana",
            storyOpening = "From the same white quarry that dressed centuries of Indian domes comes a prized temple slab under noon glare. Heavy tonnage punishes your engine — climb steadily and keep radiator coolant <= 103°C.",
            storyClosing = "Quarry overseers hose down your smoking brake drums while nodding at the cool green temperature needle!",
            missionType = MissionType.HEAT_COOLANT_RUN,
            missionObjectiveLabel = "Keep peak coolant <= 103°C",
            missionTargetInt = 103, missionMinPct = 65,
            terrainProfile = TerrainProfile.DEEP_GORGE_CLIFF,
            rivalId = "harbhajan",
            sideStoryHook = "Harbhajan grins over the wireless: \"Never let a marble load push you downhill in 3rd. LOW gear and patience outlive every bragging sprinter.\"",
            loreTitle = "White Stone That Built Monuments",
            loreBody = "Makrana's deep white trenches glint like snow in 45°C heat. Generations of stone-cutters load 16-wheelers by crane before nightfall so axles cool across desert highways.",
            estimatedMinutesLabel = "5 min"
        ),
        ChapterDefinition(
            id = 13, title = "Sundarban Delta Marsh", hindiTitle = "सुंदरबन डेल्टा",
            region = "Mangrove Tidal Causeway • Bengal", altitudeLabel = "14m",
            lengthMeters = 4380f, basePayout = 4420, biome = BiomeStyle.SUNDARBAN,
            weather = WeatherPreset.MONSOON, cargo = CargoType.ASSAM_BAMBOO,
            backdropRes = R.drawable.img_vista_sundarban,
            coDriverNote = "Tidal mud drags every axle! Hit both diesel stops smartly and finish with >= 22% diesel.",
            seed = 355, mudCount = 4, floodCount = 4, herdCount = 3, rockfallCount = 1, trafficCount = 5,
            hasTollNaka = true, bridgeStartFraction = 0.42f, bridgeEndFraction = 0.52f,
            storyTitle = "The Last Diesel Drum",
            storyOpening = "A sudden river surge flooded the lower ferry landing and drowned the island's diesel drums. Ferrymen need bundled bamboo poles to brace their crumbling bank wall — balance throttle and finish with fuel to spare.",
            storyClosing = "You glide onto dry timber planks with diesel safely left as Chacha Raghu grins and taps the brass fuel dial!",
            missionType = MissionType.FUEL_ECONOMY,
            missionObjectiveLabel = "Finish with >= 22% diesel left",
            missionMinPct = 22, terrainProfile = TerrainProfile.COASTAL_CAUSEWAY,
            rivalId = "meena",
            sideStoryHook = "Meena Didi radios from the north dyke: \"Use diff-lock only inside mud pits, Raju! Leaving it on across dry tarmac drinks your diesel tank dry.\"",
            loreTitle = "Tides of the Mangrove Labyrinth",
            loreBody = "Hundreds of brackish creeks shift beneath the world's largest mangrove forest. Raised brick causeways vanish under spring tides while fishing hulls tie directly to roadside banyan roots.",
            estimatedMinutesLabel = "5–5.5 min"
        ),
        ChapterDefinition(
            id = 14, title = "Dow Hill Haunted Pines", hindiTitle = "डाउ हिल वन पथ",
            region = "Cursed Forest • Kurseong, Bengal", altitudeLabel = "1,460m",
            lengthMeters = 4500f, basePayout = 4800, biome = BiomeStyle.MEGHALAYA,
            weather = WeatherPreset.NIGHT_FOG, cargo = CargoType.MEDICINE,
            backdropRes = R.drawable.img_vista_meghalaya,
            coDriverNote = "Cursed pines swallow your lamps! Keep FOG+ high beam burning >= 18s and honk away shadowy crossings.",
            seed = 369, mudCount = 3, floodCount = 2, herdCount = 3, rockfallCount = 4, trafficCount = 4,
            hasTollNaka = false, bridgeStartFraction = 0.30f, bridgeEndFraction = 0.40f,
            storyTitle = "The Road Through Dow Hill",
            storyOpening = "A hillside clinic above Kurseong ran short of fever antibiotics after a school bus broke down in the fog. Local cabbies refuse the pine forest road after 8 PM — run your FOG+ lamps bright and bring every box through.",
            storyClosing = "Your amber high-beam carved straight through Kurseong's dread mist. The night nurse signs the receipt shaking with relief.",
            missionType = MissionType.FOG_LIGHT_ESCORT,
            missionObjectiveLabel = "Use FOG+ >= 18s, <= 1 crash",
            missionTargetInt = 18, missionMinPct = 65,
            terrainProfile = TerrainProfile.HAUNTED_RIDGE, isHaunted = true,
            rivalId = "kabir",
            sideStoryHook = "Kabir's signal crackles wildly: \"They call it the Death Road of Kurseong. When your cab lamp flickers, keep your eyes on the yellow center stripe — never look into the pines.\"",
            loreTitle = "The Mist of Kurseong's Pines",
            loreBody = "Thick Himalayan cloud pools beneath old British-era cedar trees above Darjeeling's toy-train slope. Woodcutters and truckers trade stories of glowing eyes blinking between trunks and sudden freezing gusts.",
            estimatedMinutesLabel = "5.5 min"
        ),
        ChapterDefinition(
            id = 15, title = "Munnar Ridge Hailstorm", hindiTitle = "मुन्नार ओलावृष्टि",
            region = "High Range • Idukki, Kerala", altitudeLabel = "1,650m",
            lengthMeters = 4620f, basePayout = 5200, biome = BiomeStyle.BACKWATERS,
            weather = WeatherPreset.HAILSTORM, cargo = CargoType.SOLAR_PANELS,
            backdropRes = R.drawable.img_vista_meghalaya,
            coDriverNote = "Ice pellets hammer the glass & drop tire grip hard! Keep hull >= 80% through the hail.",
            seed = 576, mudCount = 3, floodCount = 3, herdCount = 3, rockfallCount = 4, trafficCount = 5,
            hasTollNaka = true, bridgeStartFraction = 0.38f, bridgeEndFraction = 0.48f,
            storyTitle = "Solar Glass Under Falling Ice",
            storyOpening = "A freak Idukki hailstorm struck halfway through delivering solar microgrid panels to remote tribal hamlets. Feather your brakes on ice-slick tarmac and bring the truck down with hull >= 80%.",
            storyClosing = "Not a single panel shattered under the rattling ice. That evening five hillside homes glow warmly!",
            missionType = MissionType.ZERO_DAMAGE_HULL,
            missionObjectiveLabel = "Keep truck hull >= 80% intact",
            missionMinPct = 80, terrainProfile = TerrainProfile.STEEP_MOUNTAIN,
            rivalId = "suresh",
            sideStoryHook = "Suresh admits grudging respect: \"Alright, rook — nobody takes solar glass down Munnar in hail without scratching a fender. Show me how it's done.\"",
            loreTitle = "Emerald Tea Hills Under Ice",
            loreBody = "Rare pre-monsoon hailstorms sweep Kerala's Western Ghats ridge, turning winding tea-estate tarmac white in minutes and silencing every cicada across the valley.",
            estimatedMinutesLabel = "5.5 min"
        ),
        ChapterDefinition(
            id = 16, title = "Tunnel 33 Kalka-Shimla", hindiTitle = "सुरंग ३३ • शिमला",
            region = "Haunted Tunnel Pass • Himachal", altitudeLabel = "1,680m",
            lengthMeters = 4740f, basePayout = 5650, biome = BiomeStyle.SPITI,
            weather = WeatherPreset.DENSE_MIST, cargo = CargoType.RELIEF_STONE,
            backdropRes = R.drawable.img_vista_spiti,
            coDriverNote = "Cold drafts whisper inside the old mountain tunnel! Keep FOG+ lit >= 20s and watch for crossing phantoms.",
            seed = 398, mudCount = 2, floodCount = 1, herdCount = 3, rockfallCount = 5, trafficCount = 4,
            hasTollNaka = true, bridgeStartFraction = 0.36f, bridgeEndFraction = 0.46f,
            storyTitle = "The Lantern Inside Surang 33",
            storyOpening = "Railway engineers still whisper about the cold draft inside Tunnel 33 on the old Kalka-Shimla climb. Tonight's maintenance crew needs cut stone blocks before dawn to brace the leaking rock portal.",
            storyClosing = "The stone mouth fades behind your mirrors as bright Shimla pine ridges rise clearly overhead.",
            missionType = MissionType.FOG_LIGHT_ESCORT,
            missionObjectiveLabel = "Use FOG+ >= 20s, <= 1 crash",
            missionTargetInt = 20, missionMinPct = 65,
            terrainProfile = TerrainProfile.HAUNTED_RIDGE, isHaunted = true,
            rivalId = "kabir",
            sideStoryHook = "Chacha Raghu sighs: \"Barog built this pass a century ago. If your horn rings twice inside the tunnel, wait — you'll swear it echoes back a third time.\"",
            loreTitle = "Barog's Forgotten Tunnel",
            loreBody = "The longest tunnel of the UNESCO Kalka–Shimla railway carries a haunting legend of Colonel Barog, the surveyor who misjudged the two mountain faces before the portal finally opened.",
            estimatedMinutesLabel = "5.5 min"
        ),
        ChapterDefinition(
            id = 17, title = "Rohtang Glacier Climb", hindiTitle = "रोहतांग हिम दर्रा",
            region = "Manali High Alpine • Himachal", altitudeLabel = "3,978m",
            lengthMeters = 4860f, basePayout = 6150, biome = BiomeStyle.SPITI,
            weather = WeatherPreset.SNOW_SQUALL, cargo = CargoType.COAL_LOAD,
            backdropRes = R.drawable.img_vista_spiti,
            coDriverNote = "Brutal alpine climb in thin freezing air! Watch coolant temperature & torque in LOW gear.",
            seed = 444, mudCount = 3, floodCount = 2, herdCount = 2, rockfallCount = 5, trafficCount = 4,
            hasTollNaka = true, bridgeStartFraction = 0.28f, bridgeEndFraction = 0.38f,
            storyTitle = "Coal Up the Frozen Wall",
            storyOpening = "An early October freeze trapped two Lahaul hostel dormitories with empty coal bins. Every heavy sack punishes your gearbox and radiator along Rohtang's steepest switchbacks — hold coolant at or under 104°C.",
            storyClosing = "White steam curls peacefully from the hood as winter stoves spark awake across the snowbound valley!",
            missionType = MissionType.HEAT_COOLANT_RUN,
            missionObjectiveLabel = "Keep peak coolant <= 104°C",
            missionTargetInt = 104, missionMinPct = 70,
            terrainProfile = TerrainProfile.HIGH_ALPINE_PASS,
            rivalId = "harbhajan",
            sideStoryHook = "Harbhajan lights a small brass diya inside his cab: \"Thin air up past 3,900 meters steals horsepower right out of your pistons. Respect the radiator, brother.\"",
            loreTitle = "Rohtang — Pile of Corpses Pass",
            loreBody = "Border Roads snowplows carve 15-foot walls of glacier snow every May to reopen the ancient trade link between Kullu and Lahaul. Prayer-flag stupas mark safe shelter bends.",
            estimatedMinutesLabel = "5.5–6 min"
        ),
        ChapterDefinition(
            id = 18, title = "Bay of Bengal Cyclone Link", hindiTitle = "चक्रवात राहत मार्ग",
            region = "Coastal Embankment • Odisha-Bengal", altitudeLabel = "16m",
            lengthMeters = 4960f, basePayout = 6680, biome = BiomeStyle.SUNDARBAN,
            weather = WeatherPreset.CYCLONE_GALE, cargo = CargoType.ASSAM_BAMBOO,
            backdropRes = R.drawable.img_vista_sundarban,
            coDriverNote = "Cyclone crosswinds buffet every crate! Stretch your tank to finish with >= 25% diesel.",
            seed = 598, mudCount = 4, floodCount = 4, herdCount = 3, rockfallCount = 3, trafficCount = 5,
            hasTollNaka = false, bridgeStartFraction = 0.36f, bridgeEndFraction = 0.56f,
            storyTitle = "Holding Back the Surge",
            storyOpening = "With cyclone sirens wailing along the coast, emergency shelters need bundled bamboo piling across the gale-lashed dyke while conserving at least 25% fuel for the return leg.",
            storyClosing = "Villagers rope your poles straight into the leaking embankment before the main storm eye makes landfall!",
            missionType = MissionType.FUEL_ECONOMY,
            missionObjectiveLabel = "Finish with >= 25% diesel left",
            missionMinPct = 25, terrainProfile = TerrainProfile.COASTAL_CAUSEWAY,
            rivalId = "meena",
            sideStoryHook = "Meena Didi is holding the seawall checkpoint with lanterns: \"Coastline drivers don't run from cyclones — we feather the diesel and reach the shelter before the eye hits.\"",
            loreTitle = "Embankments Against the Bay",
            loreBody = "Along Odisha and Bengal's coastal rings, warning beacons pulse amber through roaring 60 km/h crosswinds while volunteers reinforce mud walls with green bamboo bundles.",
            estimatedMinutesLabel = "5.5–6 min"
        ),
        ChapterDefinition(
            id = 19, title = "Khardung La Snow Gate", hindiTitle = "लद्दाख हिम मार्ग",
            region = "World-High Pass • Ladakh", altitudeLabel = "5,359m",
            lengthMeters = 5060f, basePayout = 7220, biome = BiomeStyle.LADAKH_PANGONG,
            weather = WeatherPreset.BLIZZARD_WHITEOUT, cargo = CargoType.KASHMIR_APPLES,
            backdropRes = R.drawable.img_vista_spiti,
            coDriverNote = "Blizzard siren ringing! Reach the Leh gate inside 355s before the army seals the pass.",
            seed = 477, mudCount = 2, floodCount = 2, herdCount = 2, rockfallCount = 5, trafficCount = 4,
            hasTollNaka = true, bridgeStartFraction = 0.30f, bridgeEndFraction = 0.42f,
            storyTitle = "Before the Iron Barricade Locks",
            storyOpening = "Snowplows radioed from North Pullu: the border post will chain Khardung La shut for forty-eight hours in a whiteout. Bring fresh orchard crates over the crest within 560 seconds to feed the winter convoy camp.",
            storyClosing = "Snow dusts your hood inside the Leh gate right as the heavy iron barricade clangs shut behind you!",
            missionType = MissionType.SPEED_SPRINT,
            missionObjectiveLabel = "Beat the snow gate (<= 560s)",
            missionTimeLimitSec = 560f, missionMinPct = 60,
            terrainProfile = TerrainProfile.HIGH_ALPINE_PASS,
            rivalId = "suresh",
            sideStoryHook = "Suresh is already shivering at South Pullu: \"No glory in spinning out in a whiteout, hero. Smooth steering beats bravado above five thousand meters.\"",
            loreTitle = "Above the Clouds of Ladakh",
            loreBody = "Thin oxygen halves engine torque while multicolored prayer flags snap like whips across steel cairns. Border convoys paint yellow BRO signboards pointing home through blinding whiteout.",
            estimatedMinutesLabel = "5.5–6 min"
        ),
        ChapterDefinition(
            id = 20, title = "Kanyakumari–Leh Finale", hindiTitle = "भारत महामार्ग शिखर",
            region = "National Spine Finale • All Bharat", altitudeLabel = "4,820m",
            lengthMeters = 5200f, basePayout = 7800, biome = BiomeStyle.MEGHALAYA,
            weather = WeatherPreset.ELECTRIC_THUNDER, cargo = CargoType.MEDICINE,
            backdropRes = R.drawable.img_hero_viaduct,
            coDriverNote = "The ultimate 5.2 km run! >= 80% meds, >= 60% hull, alive through haunted mist, thunder & steep rock.",
            seed = 630, mudCount = 4, floodCount = 4, herdCount = 4, rockfallCount = 5, trafficCount = 6,
            hasTollNaka = true, bridgeStartFraction = 0.24f, bridgeEndFraction = 0.35f,
            storyTitle = "Twenty Passes, One Proud Name",
            storyOpening = "Over eighty kilometers of Indian highways brought your father's battered lorry back to life. Tonight, electric thunder cracks across the final ridge while shadows drift between the rocks — carry emergency hospital relief home and claim the National Crown.",
            storyClosing = "Twenty passes conquered. Every ledger stamped in gold. Proudly Made in India — your family name echoes forever!",
            missionType = MissionType.GRAND_FINALE,
            missionObjectiveLabel = ">= 80% meds • >= 60% hull • Alive",
            missionMinPct = 80, terrainProfile = TerrainProfile.HIGH_ALPINE_PASS, isHaunted = true,
            rivalId = "raghu",
            sideStoryHook = "Every channel lights up at once — Harbhajan, Meena Didi, Suresh, Kabir, and Chacha Raghu escort you on the radio: \"Bring Father's horn through the storm arch, Champion!\"",
            loreTitle = "The Spine of Bharat",
            loreBody = "From coastal black sands to Himalayan stone portals, generations of Indian highway crews link every shrine, hospital, and mandi together through monsoon, mirage, and midnight fog.",
            estimatedMinutesLabel = "6 min"
        )
    )

    val prologuePages: List<ProloguePage> = listOf(
        ProloguePage(
            pageNumber = 1,
            chapterStamp = "KALKA DEPOT • 11:42 PM",
            title = "The Monsoon Night Letter",
            narration = "Rain slashed the cracked glass when the soaked telegram arrived. Father's mountain route license stood suspended — twenty legendary and haunted ghats across Bharat, one final promise, and no one left to answer.",
            imageRes = R.drawable.img_prologue_1_letter
        ),
        ProloguePage(
            pageNumber = 2,
            chapterStamp = "OLD SHED • MIDNIGHT",
            title = "Dust Under the Tarpaulin",
            narration = "Behind the rusting tin shed waited the silent giant hidden since the landslide of ninety-eight. Pulling back the heavy canvas woke the scent of diesel, brass, and unfinished promises.",
            imageRes = R.drawable.img_prologue_2_tarp
        ),
        ProloguePage(
            pageNumber = 3,
            chapterStamp = "BAY FOUR • 2:10 AM",
            title = "Chacha Raghu's Warning",
            narration = "Old Raghu pressed a cracked compass and worn route ledger into Raju's hands. \"Twenty passes, beta — Bhangarh ruins, Chambal dust, flooded bridges, dark tunnels, and whiteouts. Respect the horn, protect the cargo, and never let fear touch the brakes.\"",
            imageRes = R.drawable.img_prologue_3_warning
        ),
        ProloguePage(
            pageNumber = 4,
            chapterStamp = "BEFORE DAWN • 4:55 AM",
            title = "The Vow at Dawn",
            narration = "A fresh marigold garland hung over the glass. An incense lamp flickered against steel dials. One palm gripped the wheel, the other locked the brass gear stick — this truck would come home intact.",
            imageRes = R.drawable.img_prologue_4_vow
        ),
        ProloguePage(
            pageNumber = 5,
            chapterStamp = "HIGHWAY ZERO • DAYBREAK",
            title = "Twenty Passes, One Name",
            narration = "Twin beams sliced the valley mist as the old lorry cleared the stone hilltop arch. Every famous and haunted road across India waited ahead — each one carrying its own real story.",
            imageRes = R.drawable.img_prologue_5_dawn
        )
    )

    val upgrades: List<UpgradeDefinition> = listOf(
        UpgradeDefinition("engine", "Turbo Diesel", "Higher climb torque & top speed", "+15% Torque • +8% Speed / Lv", baseCost = 2900, costStep = 2400),
        UpgradeDefinition("injector", "CRDi Injector", "Cleaner fuel burn & lower black soot", "+12% Burn Eff. • -18% Soot / Lv", baseCost = 2400, costStep = 2100),
        UpgradeDefinition("cooling", "Radiator & Fan", "Prevents coolant boiling on steep ghats", "+22% Cooling • +1.4°C Boil / Lv", baseCost = 2100, costStep = 1850),
        UpgradeDefinition("brakes", "Air Brake Drums", "Stronger braking & faster cooling", "+14% Stop • +18% Cool / Lv", baseCost = 2250, costStep = 1950),
        UpgradeDefinition("suspension", "Leaf Spring Pack", "Softer crate landings & damper control", "+14% Spring • +18% Damp / Lv", baseCost = 2600, costStep = 2200),
        UpgradeDefinition("torsion", "Anti-Roll Torsion Bar", "Cuts body roll in rocky hairpin turns", "+30% Roll Stiffness / Lv", baseCost = 3000, costStep = 2500),
        UpgradeDefinition("tires", "Radial Grip Tread", "Better wet/snow grip & slower wear", "+14% Grip • +18% Tread Life / Lv", baseCost = 2550, costStep = 2150),
        UpgradeDefinition("armor", "Roll Cage & Bumper", "Protects hull AND driver in crashes", "-18% Hull & Driver Damage / Lv", baseCost = 3400, costStep = 2900),
        UpgradeDefinition("aero", "Aero & Rust Coat", "Cuts wind drag & resists salt/monsoon rust", "-8% Drag • +25% Rust Shield / Lv", baseCost = 2000, costStep = 1750),
        UpgradeDefinition("fuel", "Aux Diesel Tank", "Greater range between Highway Diesel pumps", "+22% Range / Lv", baseCost = 1850, costStep = 1650),
        UpgradeDefinition("straps", "Ropes & Air Horn", "Tighter straps & louder courtesy horn", "+22% Strap • +14m Horn / Lv", baseCost = 1800, costStep = 1600),
        UpgradeDefinition("lamps", "Halogen Fog Kit", "Brighter beam slicing tunnels & mist", "+22% Beam Relief & Range / Lv", baseCost = 1950, costStep = 1700)
    )

    val paints: List<PaintLivery> = listOf(
        PaintLivery("terracotta", "Rajasthani Peacock", PaintTerracotta, Color(0xFFF5B841), Color(0xFF2B6F6D), LiveryPattern.PEACOCK_ARCH),
        PaintLivery("indigo", "Madhubani Lotus", PaintIndigoPeacock, Color(0xFFF3BA4F), Color(0xFFC44536), LiveryPattern.MADHUBANI_LOTUS),
        PaintLivery("emerald", "Konkan Wave Crest", PaintEmeraldKonkan, Color(0xFFF6CB6F), Color(0xFFE05A2B), LiveryPattern.KERALA_CREST),
        PaintLivery("saffron", "Punjabi Phulkari", PaintRoyalSaffron, Color(0xFF472C1B), Color(0xFF1F7A70), LiveryPattern.PHULKARI_DIAMOND),
        PaintLivery("slate", "Kashmiri Paisley", PaintHimalayanSlate, Color(0xFFE89D3C), Color(0xFFC45D3A), LiveryPattern.KASHMIRI_PAISLEY),
        PaintLivery("marigold", "Marigold Festival", Color(0xFFD98A1F), Color(0xFF1B4F4A), Color(0xFF9E2B25), LiveryPattern.MARIGOLD_SWAG),
        PaintLivery("crimson", "Warli Tribal Red", Color(0xFF9E2A2B), Color(0xFFF5EAD6), Color(0xFF28536B), LiveryPattern.WARLI_TRIBAL),
        PaintLivery("ivory", "Mughal Jaali Ivory", Color(0xFFD6CEC0), Color(0xFFB54A2A), Color(0xFF2C5E6B), LiveryPattern.MUGHAL_JAALI),
        PaintLivery("tricolor", "Tricolor Pride", Color(0xFF1B4F4A), Color(0xFFFF9933), Color(0xFF138808), LiveryPattern.TRICOLOR_RIBBON),
        PaintLivery("kolam", "Madurai Kolam Gold", Color(0xFF3E2C47), Color(0xFFF7CA4E), Color(0xFF5FC4A8), LiveryPattern.KOLAM_STAR),
        PaintLivery("highway", "NH Highway Star", Color(0xFF213C5E), Color(0xFFFFC107), Color(0xFFE65100), LiveryPattern.HIGHWAY_CHEVRON),
        PaintLivery("monsoon", "Cherrapunji Crest", Color(0xFF214E4E), Color(0xFF80DEEA), Color(0xFFF4B942), LiveryPattern.MONSOON_WAVE)
    )

    val sloganPerks: List<SloganPerk> = listOf(
        SloganPerk("HORN OK PLEASE", "+25% Horn Reach", hornReachBonus = 0.25f),
        SloganPerk("शुभ लाभ • SHUBH LAABH", "+10% Delivery Fare", payoutBonus = 0.10f),
        SloganPerk("MAA KA AASHIRWAD", "-22% Driver Fatigue", fatigueReduction = 0.22f),
        SloganPerk("GHAT KING • घाट किंग", "+8% Climb Torque", torqueBonus = 0.08f),
        SloganPerk("BURAA NA MAANO", "-20% Herd Crash Shock", herdShockReduction = 0.20f),
        SloganPerk("PROUDLY MADE IN INDIA", "-30% Toll Plaza Fee", tollDiscount = 0.30f),
        SloganPerk("BHARAT EXPRESS", "+6% Top Cruise Speed", speedBonus = 0.06f),
        SloganPerk("JAI HIND • जय हिन्द", "-20% Rust Growth", rustReduction = 0.20f)
    )

    val slogans: List<String> = sloganPerks.map { it.text }

    fun getSloganPerk(slogan: String): SloganPerk =
        sloganPerks.firstOrNull { it.text.equals(slogan, ignoreCase = true) }
            ?: sloganPerks.firstOrNull { it.text.contains(slogan, ignoreCase = true) && slogan.isNotBlank() }
            ?: sloganPerks.first()

    fun getTruck(id: String): TruckSpec =
        trucks.firstOrNull { it.id == id } ?: trucks.first()

    fun getPaint(paintId: String): PaintLivery =
        paints.firstOrNull { it.id == paintId } ?: paints.first()

    fun getChapter(id: Int): ChapterDefinition =
        chapters.firstOrNull { it.id == id } ?: chapters.first()

    fun chapterStoryPages(chapter: ChapterDefinition): List<ProloguePage> =
        ChapterStoryBook.pagesForChapter(chapter)

    fun backdropForBiome(biome: BiomeStyle): Int = when (biome) {
        BiomeStyle.SANDSTONE, BiomeStyle.ARAVALLI_QUARRY -> R.drawable.img_vista_sandstone
        BiomeStyle.VILLAGE, BiomeStyle.CHAMBAL -> R.drawable.img_vista_village
        BiomeStyle.KONKAN, BiomeStyle.BACKWATERS -> R.drawable.img_vista_konkan
        BiomeStyle.NILGIRI -> R.drawable.img_vista_nilgiri
        BiomeStyle.SPITI, BiomeStyle.LADAKH_PANGONG -> R.drawable.img_vista_spiti
        BiomeStyle.SUNDARBAN -> R.drawable.img_vista_sundarban
        BiomeStyle.MEGHALAYA -> R.drawable.img_vista_meghalaya
        BiomeStyle.KUTCH -> R.drawable.img_vista_kutch
    }
}
