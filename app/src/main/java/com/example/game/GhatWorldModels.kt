package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Generates authentic 3-page monochrome paper-based graphic novel briefings for all 20 Indian ghats,
 * directly tied to that chapter's cargo, weather, hazard, and mission objective.
 */
object ChapterStoryBook {

    fun pagesForChapter(ch: ChapterDefinition): List<ProloguePage> {
        val (img1, img2, img3) = artworkTripletFor(ch)
        val regionUpper = ch.region.uppercase()
        val rival = StoryLoreCatalog.getRival(ch.rivalId)
        val kmStr = String.format("%.1f km", ch.lengthMeters / 1000f)
        val hazardLine = when (ch.missionType) {
            MissionType.CONVOY_HONK ->
                "Festivals and village convoys pack every narrow bend. Sound your brass air horn early so autos, buses, and cattle step aside untouched — clear ${ch.missionTargetInt.coerceAtLeast(3)} roadblockers."
            MissionType.HEAT_COOLANT_RUN ->
                "Temperatures climb past comfort along ${ch.region}. Watch the radiator gauge closely, shift down on steep grades, and hold peak coolant at or below ${ch.missionTargetInt.coerceAtLeast(100)}°C."
            MissionType.TIMED_RELIEF ->
                "The clock waits for nobody on ${ch.title}. Push hard without losing control and reach the receiving arch inside ${ch.missionTimeLimitSec.toInt()} seconds before the route closes."
            MissionType.PRECISION_FRAGILE ->
                "Every jolt and hard slam threatens ${ch.cargo.label.lowercase()}. Keep steady throttle, feathered brakes, and deliver at least ${ch.missionMinPct}% of the load completely intact."
            MissionType.FUEL_ECONOMY ->
                "Fuel burns fast across $kmStr of rugged road. Feather your accelerator, plan both Highway Diesel pit stops wisely, and finish with at least ${ch.missionMinPct}% diesel left."
            MissionType.FOG_LIGHT_ESCORT ->
                "Zero-visibility fog swallows every marker stone along this haunted pass. Keep your FOG+ beam burning for at least ${ch.missionTargetInt.coerceAtLeast(10)} seconds, honk clear of shadows, and stay under 2 crashes."
            MissionType.ZERO_DAMAGE_HULL ->
                "Falling boulders and sheer rock walls leave no room for error. Respect every curve and reach the depot with truck hull health at or above ${ch.missionMinPct}%."
            MissionType.SPEED_SPRINT ->
                "Warning sirens echo through the gorge — the pass barrier locks soon. Carry ${ch.cargo.label.lowercase()} through at pace and beat the ${ch.missionTimeLimitSec.toInt()}-second shutdown."
            MissionType.GRAND_FINALE ->
                "Every lesson across Bharat converges right here. Bring at least ${ch.missionMinPct}% of ${ch.cargo.label.lowercase()} safely home with truck hull above 55% — alive and unbowed."
            MissionType.STANDARD_HAUL ->
                "Local merchants depend on this long $kmStr dispatch. Climb the full route and deliver at least ${ch.missionMinPct}% of ${ch.cargo.label.lowercase()} intact."
        }
        val hauntedTag = if (ch.isHaunted) " • HAUNTED CORRIDOR" else ""
        val hauntedNote = if (ch.isHaunted) " Old bells, glowing eyes in the pines, and flickering lamps haunt this stretch after dusk — blast your horn to disperse crossing phantoms!" else ""
        val loreText = ch.loreBody.ifBlank { ch.storyOpening }
        val sideText = ch.sideStoryHook.ifBlank { "${rival.name}: \"${rival.signatureQuote}\"" }

        return listOf(
            ProloguePage(
                pageNumber = 1,
                chapterStamp = "CH ${ch.id.toString().padStart(2, '0')} • $regionUpper$hauntedTag",
                title = ch.storyTitle.ifBlank { ch.title },
                narration = ch.storyOpening,
                imageRes = img1
            ),
            ProloguePage(
                pageNumber = 2,
                chapterStamp = if (ch.isHaunted) "FOLKLORE DOSSIER • CURSED PASS" else "HIGHWAY HISTORY • ${ch.biome.label.uppercase()}",
                title = ch.loreTitle.ifBlank { "Echoes of ${ch.region.substringBefore(" •")}" },
                narration = "$loreText$hauntedNote",
                imageRes = if (ch.isHaunted) R.drawable.img_prologue_3_warning else img2
            ),
            ProloguePage(
                pageNumber = 3,
                chapterStamp = "RADIO CHANNEL • ${rival.callSign}",
                title = "${rival.name} • ${rival.role}",
                narration = "$sideText — Rig: ${rival.truckName}.",
                imageRes = R.drawable.img_prologue_2_tarp
            ),
            ProloguePage(
                pageNumber = 4,
                chapterStamp = "$kmStr • ${ch.estimatedMinutesLabel.uppercase()} • ${ch.altitudeLabel}",
                title = "Road, Weather & Mechanical Brief",
                narration = "${ch.coDriverNote} Weather forecast: ${ch.weather.label} (dynamic shifts mid-route). Cargo: ${ch.cargo.label} (${ch.cargo.perkNote}). Expect 2 Chai Dhabas, 2 Diesel Pumps & workshop bays along the climb.",
                imageRes = img2
            ),
            ProloguePage(
                pageNumber = 5,
                chapterStamp = "WORK ORDER • BASE FARE ₹${ch.basePayout}",
                title = ch.missionObjectiveLabel,
                narration = "$hazardLine Remember: fuel refills, chai breaks, tolls, wear bills, and insurance are itemized on your final Delivery Ledger.",
                imageRes = img3
            )
        )
    }

    private fun artworkTripletFor(ch: ChapterDefinition): Triple<Int, Int, Int> {
        val primary = ch.backdropRes
        val regional = when (ch.biome) {
            BiomeStyle.SANDSTONE, BiomeStyle.ARAVALLI_QUARRY -> R.drawable.img_chapter_sandstone
            BiomeStyle.VILLAGE, BiomeStyle.CHAMBAL -> R.drawable.img_chapter_village
            BiomeStyle.KONKAN, BiomeStyle.BACKWATERS -> R.drawable.img_chapter_konkan
            BiomeStyle.NILGIRI -> R.drawable.img_chapter_nilgiri
            BiomeStyle.SPITI, BiomeStyle.LADAKH_PANGONG -> R.drawable.img_chapter_spiti
            BiomeStyle.SUNDARBAN, BiomeStyle.MEGHALAYA -> R.drawable.img_hero_viaduct
            BiomeStyle.KUTCH -> R.drawable.img_prologue_5_dawn
        }
        val closing = when {
            ch.isHaunted -> R.drawable.img_prologue_3_warning
            ch.weather.rainIntensity >= 0.6f || ch.weather.hailIntensity > 0.2f -> R.drawable.img_prologue_1_letter
            ch.missionType == MissionType.TIMED_RELIEF || ch.missionType == MissionType.SPEED_SPRINT -> R.drawable.img_prologue_4_vow
            ch.id % 2 == 0 -> R.drawable.img_prologue_2_tarp
            else -> R.drawable.img_garage_shed
        }
        return Triple(regional, primary, closing)
    }
}

/**
 * Authentic Indian folk & highway truck-art motifs painted directly on the cargo side panel & cab.
 */
enum class LiveryPattern(val label: String) {
    PEACOCK_ARCH("Peacock Arch"),
    MADHUBANI_LOTUS("Madhubani Lotus"),
    PHULKARI_DIAMOND("Phulkari Diamond"),
    WARLI_TRIBAL("Warli Tribal"),
    TRICOLOR_RIBBON("Tricolor Pride"),
    MARIGOLD_SWAG("Marigold Festoon"),
    KASHMIRI_PAISLEY("Kashmiri Paisley"),
    KOLAM_STAR("Kolam Star"),
    KERALA_CREST("Kerala Wave"),
    MUGHAL_JAALI("Mughal Jaali"),
    HIGHWAY_CHEVRON("Highway Chevron"),
    MONSOON_WAVE("Monsoon Crest")
}

data class SloganPerk(
    val text: String,
    val perkLabel: String,
    val hornReachBonus: Float = 0f,
    val fatigueReduction: Float = 0f,
    val payoutBonus: Float = 0f,
    val torqueBonus: Float = 0f,
    val rustReduction: Float = 0f,
    val tollDiscount: Float = 0f,
    val speedBonus: Float = 0f,
    val herdShockReduction: Float = 0f
)

/**
 * Distinct commercial vehicle silhouettes inspired by real Indian highway trucks.
 * Every rig in the 14-truck fleet maps to a unique TruckBodyStyle so no two vehicles look alike.
 */
enum class TruckBodyStyle(val badge: String) {
    MINI_TEMPO("Mini Tempo"),
    DAIRY_TANKER("Dairy Tanker"),
    CLASSIC_TORPEDO("Painted Lorry"),
    DESERT_OVERLAND("4x4 Desert Rig"),
    SLEEPER_EXPRESS("COE Container"),
    QUARRY_TIPPER("Tipper Dumper"),
    PUNJABI_CROWN("Punjabi Crown"),
    MONSOON_FERRY("Flood Carrier"),
    TIMBER_FLATBED("Teak Log Deck"),
    TRIPLE_AXLE_ROYAL("Royal 10W Lorry"),
    ALPINE_EXPEDITION("Snow-Plow Rig"),
    MODERN_HIGHWAY_EURO("Aero Mega-Cab"),
    ARMORED_COLOSSUS("Armored Carrier"),
    ARTICULATED_FLAGSHIP("Articulated Semi")
}

data class TruckSpec(
    val id: String,
    val name: String,
    val hindiName: String,
    val subtitle: String,
    val regionOrigin: String,
    val unlockCost: Int,
    val axleOffsets: List<Float>, // meters relative to chassis center (rear -> front)
    val wheelRadius: Float,
    val bedStartOffset: Float, // meters
    val bedLength: Float, // meters
    val bedWallHeight: Float, // meters
    val cabLength: Float,
    val maxCrates: Int,
    val crateColumns: Int,
    val massFactor: Float,
    val baseTorque: Float,
    val springStiffness: Float,
    val springDamping: Float,
    val fuelEfficiency: Float,
    val payoutBonusMultiplier: Float,
    val flipAngleThreshold: Float = 1.62f,
    val hasRoofCrown: Boolean = true,
    val hasTripleHorn: Boolean = false,
    val aeroDragCd: Float = 0.72f,
    val frontalAreaM2: Float = 6.2f,
    val coolingCapacity: Float = 1.0f,
    val rustResistance: Float = 1.0f,
    val chassisArmor: Float = 1.0f,
    val bodyStyle: TruckBodyStyle = TruckBodyStyle.CLASSIC_TORPEDO,
    val showroomBodyColor: Color = Color(0xFFB8522E),
    val showroomTrimColor: Color = Color(0xFFF2B84B),
    val showroomAccentColor: Color = Color(0xFF1F5D63),
    val zeroToSixtySec: Float = 11.0f,
    val topSpeedKmh: Float = 86f
)

enum class WeatherPreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val rainIntensity: Float,
    val snowIntensity: Float,
    val fogDensity: Float,
    val twilightFactor: Float,
    val lightningChance: Float,
    val tempDeltaC: Float,
    val gripPenalty: Float,
    val payoutMultiplier: Float,
    val windGustMs: Float = 0f,
    val hailIntensity: Float = 0f,
    val dustIntensity: Float = 0f,
    val tintHex: Long = 0x00000000
) {
    SUNNY_CLEAR("sunny_clear", "Clear Mountain Daylight", "CLEAR DAY", 0.0f, 0.0f, 0.04f, 0.0f, 0.0f, 2f, 0.0f, 1.0f, windGustMs = 1.2f),
    GOLDEN_HOUR("golden_hour", "Golden Hour Sandstone", "GOLDEN HOUR", 0.0f, 0.0f, 0.14f, 0.12f, 0.0f, 0f, 0.0f, 1.0f, windGustMs = 2.0f, tintHex = 0x18E8A24A),
    BRIGHT_FESTIVAL("festival", "Bright Festival Noon", "FESTIVAL", 0.0f, 0.0f, 0.06f, 0.0f, 0.0f, 4f, 0.0f, 1.12f, windGustMs = 1.5f),
    TROPICAL_DRIZZLE("drizzle", "Warm Tropical Drizzle", "DRIZZLE", 0.36f, 0.0f, 0.24f, 0.20f, 0.0f, -2f, 0.08f, 1.18f, windGustMs = 3.2f),
    MONSOON("monsoon", "Heavy Monsoon Rain", "MONSOON", 0.82f, 0.0f, 0.34f, 0.42f, 0.018f, -4f, 0.18f, 1.38f, windGustMs = 6.2f),
    TWILIGHT_STORM("twilight_storm", "Cloudburst Storm", "CLOUDBURST", 1.0f, 0.0f, 0.50f, 0.78f, 0.06f, -7f, 0.24f, 1.70f, windGustMs = 9.5f),
    ELECTRIC_THUNDER("thunderstorm", "Electric Thunderstorm", "THUNDER", 0.92f, 0.0f, 0.44f, 0.86f, 0.12f, -6f, 0.22f, 1.78f, windGustMs = 11.2f, tintHex = 0x261B2945),
    CYCLONE_GALE("cyclone_gale", "Bay Cyclone Gale", "CYCLONE", 0.96f, 0.0f, 0.48f, 0.68f, 0.08f, -5f, 0.26f, 1.88f, windGustMs = 15.8f, tintHex = 0x241B353D),
    DENSE_MIST("dense_mist", "Nilgiri Dense Mist", "DENSE MIST", 0.24f, 0.0f, 0.72f, 0.34f, 0.0f, -6f, 0.09f, 1.28f, windGustMs = 3.0f, tintHex = 0x22C8D1CF),
    NIGHT_FOG("night_fog", "Midnight Valley Fog", "NIGHT FOG", 0.08f, 0.0f, 0.80f, 0.88f, 0.0f, -9f, 0.10f, 1.52f, windGustMs = 2.4f, tintHex = 0x3A101824),
    HEATWAVE("heatwave", "Deccan Heatwave Mirage", "HEATWAVE", 0.0f, 0.0f, 0.22f, 0.05f, 0.0f, 16f, 0.03f, 1.28f, windGustMs = 4.0f, dustIntensity = 0.22f, tintHex = 0x22E89238),
    DUST_STORM("dust_storm", "Thar Loo Dust Storm", "DUST STORM", 0.0f, 0.0f, 0.62f, 0.32f, 0.0f, 12f, 0.12f, 1.48f, windGustMs = 12.6f, dustIntensity = 0.92f, tintHex = 0x3CA87542),
    HAILSTORM("hailstorm", "Alpine Hailstorm", "HAILSTORM", 0.42f, 0.25f, 0.42f, 0.48f, 0.03f, -12f, 0.30f, 1.72f, windGustMs = 8.4f, hailIntensity = 0.88f, tintHex = 0x2299B4C6),
    DAWN_FROST("dawn_frost", "High-Pass Dawn Frost", "FROST", 0.0f, 0.22f, 0.46f, 0.30f, 0.0f, -14f, 0.20f, 1.40f, windGustMs = 4.5f, tintHex = 0x22BBD9EC),
    SNOW_SQUALL("snow_squall", "Himalayan Snow Squall", "SNOW", 0.0f, 0.88f, 0.48f, 0.36f, 0.0f, -18f, 0.28f, 1.55f, windGustMs = 8.8f, tintHex = 0x26D0E2EE),
    BLIZZARD_WHITEOUT("blizzard", "Glacier Blizzard Whiteout", "BLIZZARD", 0.0f, 1.0f, 0.82f, 0.56f, 0.02f, -25f, 0.36f, 1.95f, windGustMs = 16.4f, tintHex = 0x38DCE8F0)
}

enum class BiomeStyle(
    val id: String,
    val label: String,
    val regionTag: String,
    val templeStyle: TempleStyle,
    val rockPrimary: Color,
    val rockShadow: Color,
    val foliageColor: Color,
    val roadColor: Color,
    val shoulderColor: Color,
    val skyTop: Color,
    val skyHorizon: Color,
    val baseAltitudeMeters: Float,
    val ambientTempC: Float,
    val windSpeedMs: Float,
    val rustMultiplier: Float
) {
    SANDSTONE(
        "sandstone", "Amber Sandstone Ghat", "WEST • RAJASTHAN", TempleStyle.NAGARA,
        Color(0xFFB56C43), Color(0xFF5A3321), Color(0xFF475736),
        Color(0xFF342E2A), Color(0xFF8B6A49), Color(0xFF283A4E), Color(0xFFE7A154),
        baseAltitudeMeters = 1200f, ambientTempC = 32f, windSpeedMs = 2.6f, rustMultiplier = 0.75f
    ),
    VILLAGE(
        "village", "Punjab Heritage GT Road", "NORTH • PUNJAB", TempleStyle.GURDWARA,
        Color(0xFFC87D4B), Color(0xFF6B3A24), Color(0xFF4D6B36),
        Color(0xFF38322E), Color(0xFFA0855B), Color(0xFF2E6A94), Color(0xFFF3C677),
        baseAltitudeMeters = 420f, ambientTempC = 34f, windSpeedMs = 1.9f, rustMultiplier = 0.68f
    ),
    KONKAN(
        "konkan", "Konkan Monsoon Cliffs", "WEST COAST • GOA", TempleStyle.COASTAL,
        Color(0xFF4A5054), Color(0xFF21292C), Color(0xFF244D36),
        Color(0xFF20262A), Color(0xFF5E4738), Color(0xFF1A2835), Color(0xFF9C7A52),
        baseAltitudeMeters = 1650f, ambientTempC = 25f, windSpeedMs = 5.4f, rustMultiplier = 1.45f
    ),
    NILGIRI(
        "nilgiri", "Nilgiri Tea Mist Pass", "SOUTH • TAMIL NADU", TempleStyle.DRAVIDIAN,
        Color(0xFF4A5854), Color(0xFF232E2B), Color(0xFF2D6044),
        Color(0xFF282E2D), Color(0xFF4E6053), Color(0xFF2E434B), Color(0xFFC2BFB1),
        baseAltitudeMeters = 2240f, ambientTempC = 17f, windSpeedMs = 3.8f, rustMultiplier = 1.15f
    ),
    SPITI(
        "spiti", "Spiti Red-Rock Canyon", "NORTH • HIMALAYAS", TempleStyle.GOMPA,
        Color(0xFFA64F33), Color(0xFF4D2118), Color(0xFF6B5334),
        Color(0xFF3C2D26), Color(0xFF8C5B42), Color(0xFF1E2D45), Color(0xFFD98146),
        baseAltitudeMeters = 3680f, ambientTempC = 9f, windSpeedMs = 6.4f, rustMultiplier = 0.65f
    ),
    SUNDARBAN(
        "sundarban", "Sundarban Delta Causeway", "EAST • BENGAL", TempleStyle.COASTAL,
        Color(0xFF3D5047), Color(0xFF1B2923), Color(0xFF1D4F35),
        Color(0xFF262E2B), Color(0xFF5C6050), Color(0xFF2C4D59), Color(0xFFCCBAA0),
        baseAltitudeMeters = 140f, ambientTempC = 31f, windSpeedMs = 4.6f, rustMultiplier = 1.75f
    ),
    MEGHALAYA(
        "meghalaya", "Meghalaya Cloud Highway", "NORTH-EAST • SHILLONG", TempleStyle.GOMPA,
        Color(0xFF3F5949), Color(0xFF1D2B24), Color(0xFF23663E),
        Color(0xFF222926), Color(0xFF45664C), Color(0xFF344854), Color(0xFFD2DDD8),
        baseAltitudeMeters = 1920f, ambientTempC = 18f, windSpeedMs = 5.9f, rustMultiplier = 1.55f
    ),
    KUTCH(
        "kutch", "Rann of Kutch Salt Flat", "WEST • GUJARAT", TempleStyle.NAGARA,
        Color(0xFFD6CEC2), Color(0xFF8C7E6A), Color(0xFF7D6B4B),
        Color(0xFF3E3B37), Color(0xFFE5DFD5), Color(0xFF3B6B91), Color(0xFFF6D29E),
        baseAltitudeMeters = 180f, ambientTempC = 39f, windSpeedMs = 7.2f, rustMultiplier = 1.90f
    ),
    BACKWATERS(
        "backwaters", "Kerala Backwater Dyke", "SOUTH • KERALA", TempleStyle.COASTAL,
        Color(0xFF3C5C4E), Color(0xFF1A2B26), Color(0xFF1F663B),
        Color(0xFF242D2B), Color(0xFF4D6852), Color(0xFF1F5470), Color(0xFFD5CBAF),
        baseAltitudeMeters = 28f, ambientTempC = 29f, windSpeedMs = 4.4f, rustMultiplier = 1.62f
    ),
    CHAMBAL(
        "chambal", "Chambal Dust Ravines", "CENTRAL • MP-UP", TempleStyle.NAGARA,
        Color(0xFFB38654), Color(0xFF5A3F26), Color(0xFF5E5A35),
        Color(0xFF3B332B), Color(0xFF9C7B52), Color(0xFF4A5B6B), Color(0xFFE0B479),
        baseAltitudeMeters = 240f, ambientTempC = 38f, windSpeedMs = 5.6f, rustMultiplier = 0.72f
    ),
    ARAVALLI_QUARRY(
        "aravalli_quarry", "Makrana Marble Quarry", "WEST • RAJASTHAN", TempleStyle.NAGARA,
        Color(0xFFCFCAC2), Color(0xFF6B6660), Color(0xFF586042),
        Color(0xFF3B3936), Color(0xFFB8B0A6), Color(0xFF365578), Color(0xFFF0D5B2),
        baseAltitudeMeters = 480f, ambientTempC = 37f, windSpeedMs = 4.2f, rustMultiplier = 0.68f
    ),
    LADAKH_PANGONG(
        "ladakh_pangong", "Pangong Turquoise High-Pass", "NORTH • LADAKH", TempleStyle.GOMPA,
        Color(0xFF8C735B), Color(0xFF3E332A), Color(0xFF4E6064),
        Color(0xFF2F3338), Color(0xFF7D6C5A), Color(0xFF143563), Color(0xFF87C2D9),
        baseAltitudeMeters = 4350f, ambientTempC = 2f, windSpeedMs = 8.4f, rustMultiplier = 0.58f
    )
}

enum class CargoType(
    val id: String,
    val label: String,
    val shortLabel: String,
    val perkNote: String,
    val crateMass: Float,
    val fragility: Float,
    val heatSensitivity: Float,
    val payoutMultiplier: Float,
    val crateColor: Color,
    val bandColor: Color,
    val waterSensitivity: Float = 0.1f,
    val windCatch: Float = 0.15f,
    val glyphTag: String = "STD"
) {
    BRASS_SPICES("brass_spices", "Brassware & Spices", "SPICES", "Balanced classic haul • steady straps", 1.0f, 0.85f, 0.1f, 1.0f, Color(0xFFB37D3B), Color(0xFFF5B841), 0.25f, 0.15f, "SPC"),
    ALPHONSO("alphonso", "Alphonso Mangoes", "MANGOES", "Fragile + bruises on heat & hard bumps", 0.88f, 1.25f, 0.55f, 1.28f, Color(0xFFD69A2F), Color(0xFF7B3D24), 0.22f, 0.18f, "MNG"),
    DARJEELING_TEA("tea", "Nilgiri Tea Chests", "TEA", "Moisture sensitive • keep out of floods", 0.85f, 1.1f, 0.15f, 1.22f, Color(0xFF8C6239), Color(0xFF2D4F40), 0.68f, 0.22f, "TEA"),
    MARIGOLD_BASKETS("marigolds", "Festival Marigolds", "FLOWERS", "Ultra-light • wind gusts sway baskets", 0.68f, 1.32f, 0.7f, 1.34f, Color(0xFFE8861E), Color(0xFFC43D29), 0.35f, 0.48f, "FLR"),
    RELIEF_STONE("stone", "Carved Sandstone", "STONE", "Heavy axle load • high braking distance", 1.38f, 0.80f, 0.0f, 1.38f, Color(0xFF9C5B3F), Color(0xFF4A423C), 0.0f, 0.08f, "STN"),
    MEDICINE("medicine", "Monsoon Relief Meds", "MEDS", "Critical clinic priority • top payout", 0.84f, 1.48f, 0.85f, 1.68f, Color(0xFFE2DCD1), Color(0xFFC0392B), 0.55f, 0.20f, "MED"),
    KASHMIR_APPLES("apples", "Kashmir Apple Crates", "APPLES", "Cool-climate bonus • bruises on jolts", 0.96f, 1.22f, 0.65f, 1.35f, Color(0xFFC44234), Color(0xFF4E7A3E), 0.20f, 0.18f, "APL"),
    FRESH_MILK("milk", "Fresh Dairy Milk Cans", "DAIRY", "Heavy slosh inertia • keep engine cool", 1.18f, 1.15f, 0.95f, 1.48f, Color(0xFFDDE4E8), Color(0xFF286796), 0.12f, 0.14f, "MLK"),
    SOLAR_PANELS("solar", "Solar Microgrid Kits", "SOLAR", "Ultra fragile glass • high wind catch", 1.05f, 1.62f, 0.0f, 1.78f, Color(0xFF2A4C6E), Color(0xFFE5B84B), 0.15f, 0.52f, "SLR"),
    COAL_LOAD("coal", "Thermal Coal Sacks", "COAL", "Extreme weight • stress-tests brakes & engine", 1.58f, 0.55f, 0.0f, 1.44f, Color(0xFF2B2D30), Color(0xFFB56A2C), 0.18f, 0.08f, "COL"),
    VARANASI_SILK("silk", "Varanasi Silk Bales", "SILK", "Light luxury • rain & mud ruin bales", 0.72f, 1.36f, 0.25f, 1.56f, Color(0xFF8B2E4E), Color(0xFFF2C14E), 0.85f, 0.36f, "SLK"),
    ASSAM_BAMBOO("bamboo", "Assam Bamboo Crafts", "BAMBOO", "Tall springy load • low fuel burn", 0.64f, 1.18f, 0.10f, 1.18f, Color(0xFF6B8A4E), Color(0xFFD6B56E), 0.28f, 0.58f, "BMB"),
    NAGPUR_ORANGES("oranges", "Nagpur Orange Crates", "ORANGES", "Fresh citrus • heat spoils crates fast", 0.92f, 1.24f, 0.68f, 1.26f, Color(0xFFE0701E), Color(0xFF3E6B38), 0.22f, 0.20f, "ORG"),
    MYSORE_SANDALWOOD("sandalwood", "Mysore Sandalwood", "SANDALWOOD", "Heavy royal timber • top highway fare", 1.44f, 0.95f, 0.15f, 1.72f, Color(0xFF7D5332), Color(0xFFE8B458), 0.30f, 0.12f, "WD"),
    JAIPUR_MARBLE("marble", "Jaipur Marble Idols", "MARBLE", "Ultra heavy + ultra fragile • master haul", 1.52f, 1.58f, 0.0f, 1.88f, Color(0xFFE8E2D8), Color(0xFFC47A53), 0.0f, 0.10f, "MRB"),
    SIKKIM_GINGER("ginger", "Sikkim Organic Ginger", "GINGER", "Steep-grade spice contract • balanced grip", 1.08f, 0.92f, 0.35f, 1.32f, Color(0xFF9C7644), Color(0xFF476A4B), 0.35f, 0.16f, "GNG")
}

data class PaintLivery(
    val id: String,
    val name: String,
    val bodyColor: Color,
    val trimColor: Color,
    val secondaryTrim: Color,
    val pattern: LiveryPattern = LiveryPattern.PEACOCK_ARCH
)
