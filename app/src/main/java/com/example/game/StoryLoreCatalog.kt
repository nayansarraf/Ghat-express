package com.example.game

/**
 * Recurring Indian highway mentors, friends & rival drivers woven into
 * the 20-chapter story briefings, live mid-route radio drama, and Field Lore Journal.
 */
data class RivalProfile(
    val id: String,
    val name: String,
    val hindiName: String,
    val callSign: String,
    val role: String,
    val truckName: String,
    val homeHighway: String,
    val bio: String,
    val signatureQuote: String,
    val accentHex: Long
)

data class LoreEntry(
    val chapterId: Int,
    val title: String,
    val region: String,
    val isHaunted: Boolean,
    val body: String,
    val sideStory: String,
    val rivalName: String
)

object StoryLoreCatalog {

    val rivals: List<RivalProfile> = listOf(
        RivalProfile(
            id = "raghu",
            name = "Chacha Raghu",
            hindiName = "चाचा रघु",
            callSign = "CH-1 • OLD COMPASS",
            role = "Veteran Co-Driver & Mentor",
            truckName = "Retired Ghat King 6W",
            homeHighway = "Kalka–Shimla & NH-44",
            bio = "Drove alongside Raju's father for thirty-two monsoons before losing his left knee in the '98 landslide. Keeps every brass route ledger stamped in red ink and runs the tea-stained CB base radio.",
            signatureQuote = "Respect the horn, feather the brakes, and never let fear touch the steering.",
            accentHex = 0xFFE6A124
        ),
        RivalProfile(
            id = "harbhajan",
            name = "Ustad Harbhajan",
            hindiName = "उस्ताद हरभजन",
            callSign = "CH-4 • SHER-E-PUNJAB",
            role = "Grand Trunk Heavyweight Rival",
            truckName = "Punjab Sher 8W",
            homeHighway = "Amritsar–Rohtang GT Road",
            bio = "Famous for hauling double-stacked marigold crates through festival traffic without bruising a petal. Loud triple-horn salutes and quiet pride for careful downhill engine braking.",
            signatureQuote = "LOW gear and patience outlive every bragging sprinter on the mountain.",
            accentHex = 0xFFC94A38
        ),
        RivalProfile(
            id = "meena",
            name = "Meena Didi",
            hindiName = "मीना दीदी",
            callSign = "CH-7 • SALT QUEEN",
            role = "Coastal Tanker Captain",
            truckName = "Deccan Dairy & Sundarban Rig",
            homeHighway = "Kutch–Sundarban Coastal Link",
            bio = "One of the sharpest fuel-economy and corrosion-control drivers on the coast. Runs fresh village milk across scorching salt mirages and bamboo pilings ahead of Bengal cyclones.",
            signatureQuote = "Watch your coolant and diesel before watching your rival's bumper.",
            accentHex = 0xFF3FA08B
        ),
        RivalProfile(
            id = "suresh",
            name = "Suresh \"Nitro\" Verma",
            hindiName = "सुरेश वर्मा",
            callSign = "CH-9 • EXPRESS LINE",
            role = "Timed-Freight Challenger",
            truckName = "Dakshin Express 6W",
            homeHighway = "Surat–Ratnagiri–Leh",
            bio = "Cocky sprinter who lives by the dock ferry horn and blizzard barricade clocks. Secretly admires smooth driving after nearly losing a solar load on Munnar's hail-slick bends.",
            signatureQuote = "The clock doesn't wait for excuses — hit the pass before the barrier drops!",
            accentHex = 0xFFD97828
        ),
        RivalProfile(
            id = "kabir",
            name = "Kabir \"Shadow\" Rathore",
            hindiName = "कबीर राठौड़",
            callSign = "CH-13 • MIDNIGHT WIRE",
            role = "Haunted-Route Night Courier",
            truckName = "Black-Tarp Maharaja 10W",
            homeHighway = "Bhangarh • Kuldhara • Dow Hill • Tunnel 33",
            bio = "The only night driver besides Raju willing to haul sealed mail and clinic meds after sundown on cursed corridors. Claims his brass horn broke the silence inside Barog's tunnel twice.",
            signatureQuote = "Keep FOG+ high, never stop under dead trees, and don't look in the rear mirror twice.",
            accentHex = 0xFF8C7BD6
        )
    )

    fun getRival(id: String): RivalProfile =
        rivals.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: rivals.first()

    fun loreEntries(): List<LoreEntry> = GameCatalog.chapters.map { ch ->
        val rival = getRival(ch.rivalId)
        LoreEntry(
            chapterId = ch.id,
            title = ch.loreTitle.ifBlank { ch.title },
            region = ch.region,
            isHaunted = ch.isHaunted,
            body = ch.loreBody.ifBlank { ch.storyOpening },
            sideStory = ch.sideStoryHook.ifBlank { ch.storyClosing },
            rivalName = rival.name
        )
    }

    /**
     * Generates authentic mid-route live radio drama lines keyed to 20%, 45%, 70%, and 90% route progress.
     */
    fun radioLineForMilestone(config: DriveConfig, pct: Int): String {
        val ch = config.chapterId?.let { GameCatalog.getChapter(it) }
        val rival = getRival(ch?.rivalId ?: if (config.isHaunted) "kabir" else "raghu")

        if (config.isHaunted) {
            return when (pct) {
                20 -> "${rival.name} [STATIC]: \"Mile one cleared. Don't kill FOG+ — shadows gather near the ruined arches ahead.\""
                45 -> "CRACKLE ••• UNKNOWN VOICE: \"...who rings a diesel horn on this road after dusk? ...keep rolling, driver...\""
                70 -> "Chacha Raghu: \"Eyes front, Beta! Glowing eyes in the trees are just cold mist — blast the HORN if a figure crosses!\""
                else -> "${rival.name}: \"I see the shrine lights past the final bend! One last burst through the fog, hold steady!\""
            }
        }

        return when (pct) {
            20 -> "${rival.name}: \"${firstLegCall(config, rival)}\""
            45 -> "Chacha Raghu: \"Halfway stamp coming up! ${midLegCall(config)}\""
            70 -> "${rival.name}: \"${lateLegCall(config)}\""
            else -> "Chacha Raghu: \"Mandi archway in sight! Ease the air brakes, check your crates, and roll in proud.\""
        }
    }

    private fun firstLegCall(config: DriveConfig, rival: RivalProfile): String = when (config.missionType) {
        MissionType.CONVOY_HONK -> "Heavy traffic ahead — give polite horn blasts early so buses pull aside cleanly."
        MissionType.HEAT_COOLANT_RUN -> "Sun's biting hard already. Stay smooth on throttle and watch that coolant needle."
        MissionType.FUEL_ECONOMY -> "Every liter counts today! Skip wheelspin and use LOW gear only inside mud."
        MissionType.TIMED_RELIEF, MissionType.SPEED_SPRINT -> "Clock's ticking fast — carry momentum through the clear NH stretches!"
        MissionType.ZERO_DAMAGE_HULL -> "Keep both eyes on loose boulders and oncoming buses; hull bills hit hard."
        else -> "Good start out of ${config.region.substringBefore(" •")}. ${rival.signatureQuote}"
    }

    private fun midLegCall(config: DriveConfig): String = when {
        config.weather.rainIntensity >= 0.6f -> "Monsoon cell thickening! Turn wipers on and expect slick flooded dips ahead."
        config.weather.dustIntensity >= 0.5f -> "Loo wind gusting hard across the gorge — keep FOG+ ready inside the brown cloud."
        config.weather.snowIntensity >= 0.5f -> "Crosswind snow drift building up; use retarder instead of hot drum brakes."
        else -> "Swing by the next Chai Dhaba or Diesel Pump so your rig stays fresh for the final climb."
    }

    private fun lateLegCall(config: DriveConfig): String = when (config.missionType) {
        MissionType.PRECISION_FRAGILE -> "Final stretch — don't lose a single crate now after climbing this far!"
        MissionType.FUEL_ECONOMY -> "Second depot is behind you. Coast the downhills and nurse that tank home."
        MissionType.TIMED_RELIEF, MissionType.SPEED_SPRINT -> "Push steady on the straightaways — the gate crew is listening for your horn!"
        else -> "You're holding strong on the ledger. Bring ${config.cargo.shortLabel.lowercase()} cleanly to the arch!"
    }
}
