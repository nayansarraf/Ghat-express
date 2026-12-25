package com.example.game

import com.example.audio.SurfaceAudioKind
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * Distinct Indian road surface classes affecting traction, rolling drag, suspension bounce,
 * dust/spray particles, road visual shader, and live procedural surface audio.
 */
enum class RoadSurfaceType(
    val shortLabel: String,
    val gripMul: Float,
    val rollingDrag: Float,
    val roughnessAmp: Float,
    val tireWearMul: Float,
    val audioKind: SurfaceAudioKind,
    val crr: Float
) {
    NH_HIGHWAY("NH TARMAC", 1.00f, 0.12f, 0.00f, 1.00f, SurfaceAudioKind.ASPHALT, 0.008f),
    BROKEN_TAR("BROKEN TAR", 0.86f, 0.20f, 0.055f, 1.35f, SurfaceAudioKind.BROKEN_TAR, 0.014f),
    KACHA_DIRT("KACHA ROAD", 0.66f, 0.34f, 0.088f, 1.45f, SurfaceAudioKind.KACHA_DIRT, 0.032f),
    GHAT_COBBLE("GHAT COBBLE", 0.82f, 0.22f, 0.068f, 1.25f, SurfaceAudioKind.COBBLE_STONE, 0.016f),
    GRAVEL_SWITCHBACK("GRAVEL PASS", 0.72f, 0.28f, 0.058f, 1.55f, SurfaceAudioKind.GRAVEL, 0.024f),
    FLOODED_CAUSEWAY("FLOODED ROAD", 0.58f, 0.48f, 0.032f, 1.15f, SurfaceAudioKind.FLOOD_WATER, 0.040f),
    BAILEY_BRIDGE("BAILEY BRIDGE", 0.88f, 0.16f, 0.048f, 1.10f, SurfaceAudioKind.BAILEY_BRIDGE, 0.011f)
}

data class RoadSurfaceSegment(
    val startX: Float,
    val endX: Float,
    val type: RoadSurfaceType
)

enum class CameraMode(val shortLabel: String) {
    CHASE_25D("CHASE"),
    SIDE_25D("SIDE")
}

enum class HeadlightMode(val label: String) {
    OFF("OFF"),
    LOW("LOW"),
    HIGH_FOG("FOG+")
}

data class RoadTunnel(
    val id: Int,
    val startX: Float,
    val endX: Float,
    val name: String
)

data class HairpinZone(
    val id: Int,
    val startX: Float,
    val endX: Float,
    val direction: Float, // -1 left bend, +1 right bend
    val severity: Float   // 0.65..1.15
)

enum class GearMode(val shortCode: String, val label: String, val speedCapMul: Float, val torqueMul: Float) {
    LOW("L", "LOW", 0.36f, 2.05f),
    FIRST("1", "1ST", 0.56f, 1.62f),
    MID("2", "2ND", 0.78f, 1.28f),
    HIGH("3", "3RD", 1.0f, 0.96f),
    OD("4", "OD", 1.24f, 0.72f)
}

enum class HazardType { MUD_PIT, FLOOD_DIP, CROSSING_HERD, ROCKFALL }

enum class PitStopType(val label: String, val actionLabel: String) {
    DIESEL_PUMP("हाईवे डीजल", "DIESEL + COOLANT"),
    CHAI_DHABA("शर्मा जी ढाबा", "CHAI + REST (-₹140)"),
    TOLL_NAKA("टोल प्लाज़ा", "PAY TOLL"),
    REPAIR_YARD("मिस्त्री गैराज", "WELD, TIRES & OIL")
}

enum class TrafficType { AUTO_RICKSHAW, STATE_BUS }

enum class PropType {
    TEMPLE,
    SHRINE,
    BANYAN_TREE,
    MARKET_STALL,
    TORAN_ARCH,
    HINDI_SIGN,
    RUINED_CHHATRI,
    DEAD_TREE,
    DHABA_SHED,
    BRO_SIGN,
    STUPA_ARCH,
    SEMAPHORE_POST,
    VILLAGER_NPC,
    LIGHTHOUSE_BOAT
}

/**
 * Supernatural crossing apparition on haunted Indian highway corridors.
 * Sounding the brass air horn disperses them for a bravery bonus and temple-bell chime!
 */
data class GhostApparition(
    val id: Int,
    val x: Float,
    val kind: Int = 0, // 0 = shrouded wanderer, 1 = floating lantern spirit, 2 = pale highway figure
    val cleared: Boolean = false,
    val triggered: Boolean = false,
    val alphaPhase: Float = 0f
)

data class RoadHazard(
    val id: Int,
    val type: HazardType,
    val startX: Float,
    val length: Float,
    val cleared: Boolean = false,
    val triggered: Boolean = false,
    val clearProgress: Float = 0f,
    val laneCenter: Float = -0.44f, // -1 (left guardrail) .. +1 (right guardrail)
    val laneHalfWidth: Float = 0.42f
)

data class PitStop(
    val id: Int,
    val type: PitStopType,
    val x: Float,
    val width: Float = 18f,
    val used: Boolean = false,
    val barrierLift: Float = 0f, // 0..1 for Toll Naka
    val snappedBarrier: Boolean = false
)

data class TrafficVehicle(
    val id: Int,
    val type: TrafficType,
    val x: Float,
    val speedMs: Float,
    val yielding: Boolean = false,
    val yieldOffset: Float = 0f, // 0 = center lane, 1 = pulled left/aside
    val rewarded: Boolean = false,
    val laneX: Float = -0.42f, // authentic Indian LHT: same-dir left, oncoming right
    val isOncoming: Boolean = false
)

data class RoadProp(
    val id: Int,
    val type: PropType,
    val x: Float,
    val text: String = "",
    val subText: String = "",
    val variant: Int = 0
)

/**
 * Physical cargo crate resting/bouncing inside the slatted truck bed
 * — or ejected onto the mountain road if jolts loosen the rope strap!
 */
data class CargoCrate(
    val id: Int,
    val localX: Float, // offset relative to chassis center
    val localY: Float, // height above bed floor
    val vxLocal: Float = 0f,
    val vyLocal: Float = 0f,
    val rot: Float = 0f,
    val rotVel: Float = 0f,
    val integrity: Float = 1f,
    val fallen: Boolean = false,
    val worldX: Float = 0f,
    val worldY: Float = 0f,
    val worldVx: Float = 0f,
    val worldVy: Float = 0f
)

data class SplashParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val kind: ParticleKind
)

enum class ParticleKind { EXHAUST, MUD, WATER, DUST, MARIGOLD, STEAM, SPARK }

data class DriveConfig(
    val chapterId: Int?,
    val title: String,
    val region: String,
    val lengthMeters: Float,
    val basePayout: Int,
    val truck: TruckSpec,
    val biome: BiomeStyle,
    val weather: WeatherPreset,
    val cargo: CargoType,
    val seed: Int,
    val mudCount: Int,
    val floodCount: Int,
    val herdCount: Int,
    val rockfallCount: Int,
    val trafficCount: Int,
    val hasTollNaka: Boolean,
    val bridgeStartFraction: Float,
    val bridgeEndFraction: Float,
    val coDriverIntro: String,
    val upgrades: Map<String, Int>,
    val paintId: String,
    val slogan: String,
    val garlandEnabled: Boolean,
    val lotusTrimEnabled: Boolean,
    val escortConvoyEnabled: Boolean,
    val initialTireHealth: Float = 1.0f,
    val initialRustLevel: Float = 0.0f,
    val initialCoolantHealth: Float = 1.0f,
    val initialHullHealth: Float = 1.0f,
    val initialEngineOilHealth: Float = 1.0f,
    val difficultyPreset: String = "REALISTIC",
    val autoAssistSystems: Boolean = true,
    val missionType: MissionType = MissionType.STANDARD_HAUL,
    val missionObjectiveLabel: String = "Deliver >= 60% cargo intact",
    val missionTimeLimitSec: Float = 0f,
    val missionTargetInt: Int = 0,
    val missionMinPct: Int = 60,
    val storyClosing: String = "",
    val terrainProfile: TerrainProfile = TerrainProfile.STEEP_MOUNTAIN,
    val isHaunted: Boolean = false,
    val isTutorialRun: Boolean = false
)

enum class RunPhase { RUNNING, PAUSED, DELIVERED, FLIPPED, FAILED }

data class DeliveryResult(
    val baseFare: Int,
    val cratesBonus: Int,
    val weatherBonus: Int,
    val courtesyBonus: Int,
    val fleetBonus: Int,
    val tollPaid: Int,
    val totalEarned: Int,
    val stars: Int,
    val cratesDelivered: Int,
    val totalCrates: Int,
    val herdsOrTrafficCleared: Int,
    val timeSeconds: Float,
    val missionBonus: Int = 0,
    val missionPassed: Boolean = true,
    val missionSummary: String = "",
    val storyClosing: String = "",
    val tollFines: Int = 0,
    val dieselPaid: Int = 0,
    val chaiPaid: Int = 0,
    val repairPaid: Int = 0,
    val wearDeduction: Int = 0,
    val insuranceDeduction: Int = 0,
    val hauntedBonus: Int = 0,
    val rivalBonus: Int = 0,
    val netProfit: Int = totalEarned
)

data class DriveState(
    val config: DriveConfig,
    val phase: RunPhase = RunPhase.RUNNING,
    // Rigid-body chassis center of mass
    val truckX: Float = 20f,
    val truckY: Float = 1.1f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angle: Float = 0f, // radians, +CCW (nose up / wheelie!)
    val angVel: Float = 0f,
    val airborne: Boolean = false,
    val flippedTimer: Float = 0f,
    val wheelCompression: List<Float> = listOf(0f, 0f),
    val wheelOnGround: List<Boolean> = listOf(true, true),
    val leafDeflections: List<Float> = listOf(0.12f, 0.12f),
    val leftLeafDeflections: List<Float> = listOf(0.12f, 0.12f),
    val rightLeafDeflections: List<Float> = listOf(0.12f, 0.12f),
    val shackleAngles: List<Float> = listOf(0f, 0f),
    val shockExtensions: List<Float> = listOf(0.2f, 0.2f),
    val bodyRollRad: Float = 0f,
    val bodyRollVel: Float = 0f,
    val torsionBarStress: Float = 0f,
    val lateralG: Float = 0f,
    val antiSquatDiveRad: Float = 0f,
    val wheelAngle: Float = 0f,
    val speedKmh: Float = 0f,
    val garlandSwing: Float = 0f,
    val rpm: Float = 0.16f,
    val gearMode: GearMode = GearMode.MID,
    val diffLockOn: Boolean = false,
    val headlampOn: Boolean = false,
    val headlightMode: HeadlightMode = HeadlightMode.OFF,
    val wipersOn: Boolean = false,
    val retarderOn: Boolean = false,
    val brakeTemp: Float = 0.08f,
    val brakeOverheated: Boolean = false,
    val coolantTempC: Float = 76f,
    val coolantHeat: Float = 0.25f, // 0..1 normalized for gauge
    val coolantBoiling: Boolean = false,
    val coolantHealth: Float = 1.0f,
    val engineOilHealth: Float = 1.0f,
    val tireHealth: Float = 1.0f,
    val hullHealth: Float = 1.0f,
    val driverHealth: Float = 1.0f,
    val driverDeceased: Boolean = false,
    val rustLevel: Float = 0.0f,
    val sootIntensity: Float = 0.0f,
    val combustionEff: Float = 0.92f,
    val altitudeMeters: Float = 1200f,
    val airDensityKgM3: Float = 1.08f,
    val windSpeedMs: Float = 2.0f,
    val aeroDragN: Float = 0f,
    val fuel: Float = 1.0f,
    val driverFocus: Float = 1.0f, // refreshed at Chai Dhaba!
    val strapIntegrity: Float = 1.0f, // 0..1; when low, crates bounce & fly out!
    val crates: List<CargoCrate> = emptyList(),
    val hornWave: Float = 0f,
    val hornCooldown: Float = 0f,
    val throttlePressed: Boolean = false,
    val brakePressed: Boolean = false,
    val steerLeftPressed: Boolean = false,
    val steerRightPressed: Boolean = false,
    val cameraMode: CameraMode = CameraMode.SIDE_25D,
    val truckLaneX: Float = -0.44f, // Indian Left-Hand Traffic default (-0.44 left lane center, +0.44 oncoming lane)
    val steerVel: Float = 0f,
    val steerVisualAngle: Float = 0f,
    val onShoulder: Boolean = false,
    val roadCurve: Float = 0f,
    val worldHeadingYaw: Float = 0f,
    val screenShake: Float = 0f,
    val crashCooldown: Float = 0f,
    val crashCount: Int = 0,
    val tunnels: List<RoadTunnel> = emptyList(),
    val hairpinZones: List<HairpinZone> = emptyList(),
    val inHairpin: Boolean = false,
    val hairpinIntensity: Float = 0f,
    val inTunnel: Boolean = false,
    val approachingTunnel: Boolean = false,
    val tunnelDarkness: Float = 0f,
    val escortX: Float = 4f,
    val escortHornFlash: Float = 0f,
    val hazards: List<RoadHazard> = emptyList(),
    val pitStops: List<PitStop> = emptyList(),
    val traffic: List<TrafficVehicle> = emptyList(),
    val props: List<RoadProp> = emptyList(),
    val particles: List<SplashParticle> = emptyList(),
    val activePitStop: PitStop? = null,
    val elapsedTime: Float = 0f,
    val lightningFlash: Float = 0f,
    val rainClock: Float = 0f,
    val activeHazardLabel: String? = null,
    val driverHint: String? = null,
    val radioMessage: String? = null,
    val radioTimer: Float = 0f,
    val courtesyClearedCount: Int = 0,
    val tollPaidTotal: Int = 0,
    val pendingRupeeDelta: Int = 0, // drained by ViewModel into Room
    val failReason: String? = null,
    val deliveryResult: DeliveryResult? = null,
    val lastImpactFlash: Float = 0f,
    val fogBeamTimeSec: Float = 0f,
    val peakCoolantTempC: Float = 76f,
    val brakeAudioCooldown: Float = 0f,
    val wasBrakePressed: Boolean = false,
    val liveRain: Float = 0f,
    val liveSnow: Float = 0f,
    val liveFog: Float = 0f,
    val liveTwilight: Float = 0f,
    val liveWindGustMs: Float = 0f,
    val liveHail: Float = 0f,
    val liveDust: Float = 0f,
    val liveWeatherLabel: String = "",
    val roadSurfaces: List<RoadSurfaceSegment> = emptyList(),
    val currentSurface: RoadSurfaceType = RoadSurfaceType.NH_HIGHWAY,
    val totalLoadTonnes: Float = 12f,
    val cargoWeightRatio: Float = 0.6f,
    val rearAxleLoadShare: Float = 0.58f,
    val cargoTireSquish: Float = 0.08f,
    val tollFineTotal: Int = 0,
    val tollBlockedAlert: Boolean = false,
    val ghosts: List<GhostApparition> = emptyList(),
    val hauntedFlicker: Float = 0f,
    val hauntedEyeIntensity: Float = 0f,
    val lastMilestonePct: Int = 0,
    val activeWeatherShiftLabel: String? = null,
    val chaiPaidTotal: Int = 0,
    val dieselPaidTotal: Int = 0,
    val repairPaidTotal: Int = 0,
    val ghostsClearedCount: Int = 0
) {
    val intactCratesCount: Int get() = crates.count { !it.fallen }
    val cratesPct: Int get() = if (crates.isEmpty()) 100 else ((intactCratesCount * 100f) / crates.size).toInt()
}

enum class AudioCue {
    HORN,
    HORN_TRIPLE,
    BRAKE_HISS,
    BRAKE_SQUEAL,
    BRAKE_RELEASE_HISS,
    THUNDER,
    COURTESY_CHIME,
    BUMP_LIGHT,
    BUMP_HARD,
    CRASH_LIGHT,
    CRASH_HEAVY,
    CRATE_DROP,
    DELIVERY,
    SERVICE_CHIME,
    HAUNTED_BELL,
    GHOST_WHISPER,
    RADIO_STATIC,
    WEATHER_SHIFT
}

class GhatPhysicsEngine(private val config: DriveConfig) {
    companion object {
        /**
         * Single source of truth for toll plaza fees so the HUD banner and deduction ALWAYS match.
         */
        fun computeTollCost(truck: TruckSpec, slogan: String): Int {
            val sloganPerk = GameCatalog.getSloganPerk(slogan)
            val axleToll = (180 + truck.axleOffsets.size * 40).coerceIn(220, 380)
            return (axleToll * (1f - sloganPerk.tollDiscount)).toInt().coerceAtLeast(140)
        }
    }
    private val truck = config.truck
    private val rng = Random(config.seed)
    private var nextThunderDelay = 4f + rng.nextFloat() * 7f
    private var particleSpawnAcc = 0f
    private var overheatedWarned = false
    private var coolantWarned = false
    private var focusWarned = false
    private var lowFuelWarned = false
    private var strapWarned = false
    private var rustWarned = false
    private var tireWarned = false
    private var nextGhostCueCd = 11f
    private var nextFlickerCd = 14f
    private var flickerRemaining = 0f
    private var lastReportedWxLabel = ""
    private val emittedCues = mutableListOf<AudioCue>()

    private val crateSize = 0.72f
    private val restRideHeight = truck.wheelRadius + 0.62f

    fun consumeAudioCues(): List<AudioCue> {
        if (emittedCues.isEmpty()) return emptyList()
        val copy = emittedCues.toList()
        emittedCues.clear()
        return copy
    }

    fun initialState(): DriveState {
        val startX = 20f
        val startY = roadElevation(startX) + restRideHeight
        val initialCrates = buildInitialCrates()
        val autoHeadlight = if (config.autoAssistSystems) when {
            config.weather == WeatherPreset.DENSE_MIST || config.weather == WeatherPreset.SNOW_SQUALL -> HeadlightMode.HIGH_FOG
            config.weather == WeatherPreset.TWILIGHT_STORM -> HeadlightMode.LOW
            else -> HeadlightMode.OFF
        } else HeadlightMode.OFF
        val autoWipers = config.autoAssistSystems && (config.weather.rainIntensity > 0.25f || config.weather.snowIntensity > 0.25f)
        val startAlt = config.biome.baseAltitudeMeters
        val startRho = (1.225f * exp(-startAlt / 8400f))
        val stops = generatePitStops()
        val tunnels = generateTunnels(stops)
        val hairpins = generateHairpinZones(stops)
        val surfaces = generateRoadSurfaces(tunnels, hairpins)
        val axleCount = truck.axleOffsets.size
        val initCargoTonnes = initialCrates.size * config.cargo.crateMass * 0.85f
        val initTonnes = (truck.massFactor * 8.5f + initCargoTonnes).coerceAtLeast(4f)
        val initWeightRatio = (initCargoTonnes / (truck.massFactor * 12f).coerceAtLeast(4f)).coerceIn(0f, 1.4f)
        val initRearShare = (0.50f + initWeightRatio * 0.22f).coerceIn(0.50f, 0.78f)
        return DriveState(
            config = config,
            truckX = startX,
            truckY = startY,
            wheelCompression = List(axleCount) { 0.12f },
            wheelOnGround = List(axleCount) { true },
            leafDeflections = List(axleCount) { 0.16f },
            leftLeafDeflections = List(axleCount) { 0.16f },
            rightLeafDeflections = List(axleCount) { 0.16f },
            shackleAngles = List(axleCount) { 0.08f },
            shockExtensions = List(axleCount) { 0.18f },
            crates = initialCrates,
            hazards = generateHazards(),
            pitStops = stops,
            tunnels = tunnels,
            hairpinZones = hairpins,
            traffic = generateTraffic(),
            props = generateRoadProps(),
            headlampOn = autoHeadlight != HeadlightMode.OFF,
            headlightMode = autoHeadlight,
            wipersOn = autoWipers,
            tireHealth = config.initialTireHealth.coerceIn(0.18f, 1f),
            hullHealth = config.initialHullHealth.coerceIn(0.20f, 1f),
            engineOilHealth = config.initialEngineOilHealth.coerceIn(0.20f, 1f),
            driverHealth = 1.0f,
            driverDeceased = false,
            rustLevel = config.initialRustLevel.coerceIn(0f, 1f),
            coolantHealth = config.initialCoolantHealth.coerceIn(0.2f, 1f),
            coolantTempC = (config.biome.ambientTempC + config.weather.tempDeltaC + 42f).coerceIn(62f, 88f),
            altitudeMeters = startAlt,
            airDensityKgM3 = startRho,
            windSpeedMs = config.biome.windSpeedMs + config.weather.windGustMs,
            liveRain = config.weather.rainIntensity,
            liveSnow = config.weather.snowIntensity,
            liveFog = config.weather.fogDensity,
            liveTwilight = config.weather.twilightFactor,
            liveWindGustMs = config.weather.windGustMs,
            liveHail = config.weather.hailIntensity,
            liveDust = config.weather.dustIntensity,
            liveWeatherLabel = config.weather.shortLabel,
            roadSurfaces = surfaces,
            currentSurface = surfaceAt(startX, surfaces),
            totalLoadTonnes = initTonnes,
            cargoWeightRatio = initWeightRatio,
            rearAxleLoadShare = initRearShare,
            cargoTireSquish = (0.04f + initWeightRatio * 0.14f).coerceIn(0.04f, 0.22f),
            ghosts = generateGhosts(),
            hauntedEyeIntensity = if (config.isHaunted) 0.55f else 0f,
            radioMessage = "Chacha Raghu: \"${config.coDriverIntro}\"",
            radioTimer = 6.5f
        )
    }

    /**
     * Builds a rich sequence of authentic Indian road surface segments across the entire route
     * so drivers encounter smooth NH tarmac, broken village tar, unpaved kacha dirt tracks,
     * cobblestone hairpins, loose gravel, monsoon flood causeways, and riveted Bailey bridges.
     */
    private fun generateRoadSurfaces(tunnels: List<RoadTunnel>, hairpins: List<HairpinZone>): List<RoadSurfaceSegment> {
        val len = config.lengthMeters
        val bStart = len * config.bridgeStartFraction
        val bEnd = len * config.bridgeEndFraction
        val list = mutableListOf<RoadSurfaceSegment>()

        if (config.isTutorialRun) {
            list.add(RoadSurfaceSegment(0f, 220f, RoadSurfaceType.NH_HIGHWAY))
            list.add(RoadSurfaceSegment(220f, 310f, RoadSurfaceType.KACHA_DIRT))
            list.add(RoadSurfaceSegment(310f, 445f, RoadSurfaceType.GHAT_COBBLE))
            list.add(RoadSurfaceSegment(445f, 560f, RoadSurfaceType.FLOODED_CAUSEWAY))
            list.add(RoadSurfaceSegment(560f, 700f, RoadSurfaceType.GRAVEL_SWITCHBACK))
            list.add(RoadSurfaceSegment(700f, len + 80f, RoadSurfaceType.NH_HIGHWAY))
            return list
        }

        val pattern = listOf(
            RoadSurfaceType.NH_HIGHWAY,
            RoadSurfaceType.BROKEN_TAR,
            RoadSurfaceType.KACHA_DIRT,
            RoadSurfaceType.GHAT_COBBLE,
            RoadSurfaceType.GRAVEL_SWITCHBACK,
            RoadSurfaceType.KACHA_DIRT,
            RoadSurfaceType.NH_HIGHWAY
        )
        var x = 0f
        var idx = abs(config.seed) % pattern.size
        while (x < len + 60f) {
            val segLen = (115f + ((idx * 37 + abs(config.seed)) % 75)).coerceAtLeast(95f)
            var nextX = (x + segLen).coerceAtMost(len + 80f)
            val mid = (x + nextX) * 0.5f
            val type = when {
                mid in bStart..bEnd -> RoadSurfaceType.BAILEY_BRIDGE
                x < 95f -> RoadSurfaceType.NH_HIGHWAY
                config.weather.rainIntensity > 0.55f && idx % 5 == 3 -> RoadSurfaceType.FLOODED_CAUSEWAY
                tunnels.any { mid in it.startX..it.endX } -> RoadSurfaceType.GHAT_COBBLE
                hairpins.any { mid in it.startX..it.endX } -> if (idx % 2 == 0) RoadSurfaceType.GRAVEL_SWITCHBACK else RoadSurfaceType.GHAT_COBBLE
                else -> pattern[idx % pattern.size]
            }
            if (x < bStart && nextX > bStart) {
                list.add(RoadSurfaceSegment(x, bStart, type))
                list.add(RoadSurfaceSegment(bStart, bEnd, RoadSurfaceType.BAILEY_BRIDGE))
                x = bEnd
                idx++
                continue
            }
            list.add(RoadSurfaceSegment(x, nextX, type))
            x = nextX
            idx++
        }
        return list
    }

    fun surfaceAt(x: Float, segments: List<RoadSurfaceSegment>): RoadSurfaceType {
        return segments.firstOrNull { x >= it.startX && x < it.endX }?.type ?: RoadSurfaceType.NH_HIGHWAY
    }

    private fun generateHairpinZones(pitStops: List<PitStop>): List<HairpinZone> {
        val len = config.lengthMeters
        val bStart = len * config.bridgeStartFraction
        val bEnd = len * config.bridgeEndFraction
        val raw = listOf(
            HairpinZone(1, len * 0.12f, len * 0.12f + 78f, direction = 1f, severity = 0.85f),
            HairpinZone(2, len * 0.42f, len * 0.42f + 92f, direction = -1f, severity = 1.05f),
            HairpinZone(3, len * 0.72f, len * 0.72f + 88f, direction = 1f, severity = 0.96f)
        )
        return raw.filter { hp ->
            hp.startX > 70f && hp.endX < len - 75f &&
                !(hp.endX > bStart - 16f && hp.startX < bEnd + 16f) &&
                pitStops.none { ps -> ps.x in (hp.startX - 18f)..(hp.endX + 18f) }
        }
    }

    private fun generateTunnels(pitStops: List<PitStop>): List<RoadTunnel> {
        if (config.isTutorialRun) {
            return listOf(
                RoadTunnel(1, 310f, 430f, "TRAINING SURANG")
            )
        }
        val len = config.lengthMeters
        val bStart = len * config.bridgeStartFraction
        val bEnd = len * config.bridgeEndFraction
        val candidates = listOf(
            RoadTunnel(1, len * 0.17f, len * 0.17f + 115f, "GHAT SURANG I"),
            RoadTunnel(2, len * 0.60f, len * 0.60f + 135f, "DEEP MOUNTAIN TUNNEL")
        )
        return candidates.filter { t ->
            t.startX > 105f && t.endX < len - 120f &&
                !(t.endX > bStart - 22f && t.startX < bEnd + 22f) &&
                pitStops.none { ps -> ps.x > t.startX - 24f && ps.x < t.endX + 24f }
        }.ifEmpty {
            listOf(RoadTunnel(1, 145f, 245f, "GHAT SURANG"))
        }
    }

    private fun buildInitialCrates(): List<CargoCrate> {
        val list = mutableListOf<CargoCrate>()
        val cols = truck.crateColumns
        val bedStart = truck.bedStartOffset + 0.48f
        val spacingX = ((truck.bedLength - 0.96f) / (cols - 1).coerceAtLeast(1)).coerceAtLeast(0.76f)
        for (i in 0 until truck.maxCrates) {
            val col = i % cols
            val row = i / cols
            val lx = if (cols == 1) truck.bedStartOffset + truck.bedLength * 0.5f else bedStart + col * spacingX
            val ly = row * crateSize
            list.add(CargoCrate(id = i + 1, localX = lx, localY = ly))
        }
        return list
    }

    private fun generatePitStops(): List<PitStop> {
        val len = config.lengthMeters
        if (config.isTutorialRun) {
            return listOf(
                PitStop(1, PitStopType.DIESEL_PUMP, 480f.coerceIn(140f, (len - 220f).coerceAtLeast(150f))),
                PitStop(2, PitStopType.CHAI_DHABA, 720f.coerceIn(220f, (len - 180f).coerceAtLeast(240f))),
                PitStop(3, PitStopType.TOLL_NAKA, 1040f.coerceIn(300f, (len - 140f).coerceAtLeast(320f)), width = 12f),
                PitStop(4, PitStopType.REPAIR_YARD, 1240f.coerceIn(380f, (len - 90f).coerceAtLeast(400f)))
            )
        }
        val stops = mutableListOf<PitStop>()
        val maxEnd = (len - 140f).coerceAtLeast(260f)
        val minStart = 180f.coerceAtMost(maxEnd)
        val candidates = mutableListOf<PitStop>()
        if (len >= 2600f) {
            // Long 4–6 minute highway runs: 2 Chai Dhabas, 2 Diesel Pumps, 1–2 Tolls, 1–2 Repair Yards
            candidates.add(PitStop(1, PitStopType.CHAI_DHABA, (len * 0.18f).coerceIn(minStart, maxEnd)))
            candidates.add(PitStop(2, PitStopType.DIESEL_PUMP, (len * 0.35f).coerceIn(minStart, maxEnd)))
            if (config.hasTollNaka) {
                candidates.add(PitStop(3, PitStopType.TOLL_NAKA, (len * 0.49f).coerceIn(minStart, maxEnd), width = 12f))
            }
            candidates.add(PitStop(4, PitStopType.REPAIR_YARD, (len * 0.57f).coerceIn(minStart, maxEnd)))
            candidates.add(PitStop(5, PitStopType.CHAI_DHABA, (len * 0.65f).coerceIn(minStart, maxEnd)))
            candidates.add(PitStop(6, PitStopType.DIESEL_PUMP, (len * 0.75f).coerceIn(minStart, maxEnd)))
            if (len >= 4400f && config.hasTollNaka) {
                candidates.add(PitStop(7, PitStopType.TOLL_NAKA, (len * 0.85f).coerceIn(minStart, maxEnd), width = 12f))
            }
            if (len >= 4200f) {
                candidates.add(PitStop(8, PitStopType.REPAIR_YARD, (len * 0.90f).coerceIn(minStart, maxEnd)))
            }
        } else {
            candidates.add(PitStop(1, PitStopType.CHAI_DHABA, (len * 0.22f).coerceIn(minStart, maxEnd)))
            candidates.add(PitStop(2, PitStopType.DIESEL_PUMP, (len * 0.36f).coerceIn(minStart, maxEnd)))
            if (config.hasTollNaka) {
                candidates.add(PitStop(3, PitStopType.TOLL_NAKA, (len * 0.54f).coerceIn(minStart, maxEnd), width = 12f))
            }
            if (len >= 1500f) {
                candidates.add(PitStop(5, PitStopType.DIESEL_PUMP, (len * 0.68f).coerceIn(minStart, maxEnd)))
            }
            candidates.add(PitStop(4, PitStopType.REPAIR_YARD, (len * 0.82f).coerceIn(minStart, maxEnd)))
        }
        val bStart = len * config.bridgeStartFraction
        val bEnd = len * config.bridgeEndFraction
        val bMid = (bStart + bEnd) * 0.5f
        val placedXs = mutableListOf<Float>()
        val minStopGap = 85f
        candidates.sortedBy { it.x }.forEach { ps ->
            var adjustedX = if (ps.x > bStart - 28f && ps.x < bEnd + 28f) {
                if (ps.x <= bMid && bStart - 48f >= 150f) bStart - 48f else bEnd + 48f
            } else ps.x
            adjustedX = adjustedX.coerceIn(140f, (len - 115f).coerceAtLeast(160f))
            // Enforce non-overlapping spacing so no pump/toll/dhaba ever stacks on top of another!
            var guard = 0
            while (placedXs.any { kotlin.math.abs(it - adjustedX) < minStopGap } && guard < 12) {
                adjustedX = (adjustedX + minStopGap * 0.85f).coerceIn(140f, (len - 115f).coerceAtLeast(160f))
                if (adjustedX > bStart - 28f && adjustedX < bEnd + 28f) {
                    adjustedX = (bEnd + 48f).coerceAtMost((len - 115f).coerceAtLeast(160f))
                }
                guard++
            }
            placedXs.add(adjustedX)
            stops.add(ps.copy(x = adjustedX))
        }
        return stops.sortedBy { it.x }
    }

    private fun generateGhosts(): List<GhostApparition> {
        if (!config.isHaunted || config.isTutorialRun) return emptyList()
        val len = config.lengthMeters
        val count = if (len >= 4500f) 7 else 5
        val list = mutableListOf<GhostApparition>()
        val usableStart = 240f
        val usableEnd = (len - 220f).coerceAtLeast(400f)
        val step = (usableEnd - usableStart) / (count + 1)
        for (i in 0 until count) {
            val gx = usableStart + step * (i + 1) + (rng.nextFloat() - 0.5f) * 80f
            list.add(
                GhostApparition(
                    id = i + 1,
                    x = gx.coerceIn(220f, len - 180f),
                    kind = (i + abs(config.seed)) % 3,
                    alphaPhase = rng.nextFloat() * 6.28f
                )
            )
        }
        return list.sortedBy { it.x }
    }

    private fun generateTraffic(): List<TrafficVehicle> {
        val list = mutableListOf<TrafficVehicle>()
        if (config.trafficCount <= 0) return list
        val step = (config.lengthMeters - 260f) / (config.trafficCount + 1)
        for (i in 0 until config.trafficCount) {
            val type = if (i % 2 == 0) TrafficType.AUTO_RICKSHAW else TrafficType.STATE_BUS
            val oncoming = type == TrafficType.STATE_BUS && i % 3 != 0
            list.add(
                TrafficVehicle(
                    id = i + 1,
                    type = type,
                    x = if (oncoming) 280f + step * (i + 1) else 140f + step * (i + 1) + rng.nextFloat() * 35f,
                    speedMs = if (oncoming) -7.8f else if (type == TrafficType.AUTO_RICKSHAW) 4.8f else 6.4f,
                    laneX = if (oncoming) 0.44f else -0.46f,
                    isOncoming = oncoming
                )
            )
        }
        return list
    }

    private fun generateRoadProps(): List<RoadProp> {
        val list = mutableListOf<RoadProp>()
        val len = config.lengthMeters
        val signs = listOf(
            "आगे तीखा मोड़" to "SHARP BEND",
            "धीरे चलें" to "DRIVE SLOW",
            "हॉर्न बजाएं" to "USE HORN",
            "शुभ लाभ" to "SAFE JOURNEY",
            "घट मार्ग" to "GHAT PASS"
        )
        val isCoastal = config.biome == BiomeStyle.KONKAN || config.biome == BiomeStyle.SUNDARBAN || config.biome == BiomeStyle.BACKWATERS
        val isAlpine = config.biome == BiomeStyle.SPITI || config.biome == BiomeStyle.LADAKH_PANGONG || config.biome == BiomeStyle.MEGHALAYA
        var x = 58f
        var id = 1
        while (x < len - 50f) {
            if (!isOnBridge(x)) {
                val roll = rng.nextInt(100)
                when {
                    config.isHaunted && roll < 22 -> list.add(RoadProp(id++, PropType.RUINED_CHHATRI, x, variant = id % 2))
                    config.isHaunted && roll < 42 -> list.add(RoadProp(id++, PropType.DEAD_TREE, x, variant = id % 3))
                    isAlpine && roll < 18 -> list.add(RoadProp(id++, PropType.STUPA_ARCH, x, variant = id % 2))
                    isCoastal && roll < 16 -> list.add(RoadProp(id++, PropType.LIGHTHOUSE_BOAT, x, variant = id % 2))
                    roll < 20 -> list.add(RoadProp(id++, PropType.TEMPLE, x, config.biome.regionTag, variant = config.biome.templeStyle.ordinal))
                    roll < 34 -> list.add(RoadProp(id++, PropType.BANYAN_TREE, x, variant = if (isAlpine || config.biome == BiomeStyle.NILGIRI) 1 else 0))
                    roll < 46 -> list.add(RoadProp(id++, PropType.DHABA_SHED, x, variant = rng.nextInt(3)))
                    roll < 56 -> list.add(RoadProp(id++, PropType.MARKET_STALL, x, variant = rng.nextInt(3)))
                    roll < 64 -> list.add(RoadProp(id++, PropType.SHRINE, x, variant = config.biome.templeStyle.ordinal))
                    roll < 72 -> list.add(RoadProp(id++, PropType.BRO_SIGN, x, if (config.isHaunted) "सूर्यास्त बाद मना" else "BRO • धीरे चलें", if (config.isHaunted) "NO STOP AFTER DUSK" else "DRIVE GENTLY"))
                    roll < 80 -> list.add(RoadProp(id++, PropType.VILLAGER_NPC, x, variant = rng.nextInt(3)))
                    roll < 88 -> list.add(RoadProp(id++, PropType.SEMAPHORE_POST, x, variant = id % 2))
                    roll < 93 -> list.add(RoadProp(id++, PropType.TORAN_ARCH, x))
                    else -> {
                        val s = signs[id % signs.size]
                        list.add(RoadProp(id++, PropType.HINDI_SIGN, x, s.first, s.second))
                    }
                }
            }
            x += 58f + rng.nextFloat() * 52f
        }
        return list
    }

    private fun generateHazards(): List<RoadHazard> {
        if (config.isTutorialRun) {
            return listOf(
                RoadHazard(id = 1, type = HazardType.CROSSING_HERD, startX = 160f, length = 10f, laneCenter = -0.18f, laneHalfWidth = 0.62f),
                RoadHazard(id = 2, type = HazardType.MUD_PIT, startX = 340f, length = 34f, laneCenter = -0.44f, laneHalfWidth = 0.44f),
                RoadHazard(id = 3, type = HazardType.FLOOD_DIP, startX = 580f, length = 32f, laneCenter = 0.0f, laneHalfWidth = 0.90f),
                RoadHazard(id = 4, type = HazardType.CROSSING_HERD, startX = 830f, length = 10f, laneCenter = -0.18f, laneHalfWidth = 0.62f),
                RoadHazard(id = 5, type = HazardType.ROCKFALL, startX = 940f, length = 24f, laneCenter = 0.34f, laneHalfWidth = 0.46f)
            )
        }
        val list = mutableListOf<RoadHazard>()
        val usableStart = 120f
        val usableEnd = config.lengthMeters - 120f
        val bStart = config.lengthMeters * config.bridgeStartFraction
        val bEnd = config.lengthMeters * config.bridgeEndFraction

        val pool = mutableListOf<HazardType>().apply {
            repeat(config.mudCount) { add(HazardType.MUD_PIT) }
            repeat(config.floodCount) { add(HazardType.FLOOD_DIP) }
            repeat(config.herdCount) { add(HazardType.CROSSING_HERD) }
            repeat(config.rockfallCount) { add(HazardType.ROCKFALL) }
        }
        if (pool.isEmpty()) return emptyList()
        pool.shuffle(rng)

        val step = (usableEnd - usableStart) / (pool.size + 1)
        pool.forEachIndexed { idx, type ->
            var x = usableStart + step * (idx + 1) + (rng.nextFloat() - 0.5f) * (step * 0.22f)
            if (x > bStart - 22f && x < bEnd + 22f) {
                x = if (x < (bStart + bEnd) * 0.5f) bStart - 34f else bEnd + 34f
            }
            val length = when (type) {
                HazardType.MUD_PIT -> 26f + rng.nextFloat() * 14f
                HazardType.FLOOD_DIP -> 30f + rng.nextFloat() * 12f
                HazardType.CROSSING_HERD -> 10f
                HazardType.ROCKFALL -> 16f
            }
            val (laneCenter, halfW) = when (type) {
                HazardType.MUD_PIT -> (if (idx % 2 == 0) -0.46f else 0.10f) to 0.44f
                HazardType.FLOOD_DIP -> 0.0f to 0.88f
                HazardType.CROSSING_HERD -> -0.18f to 0.62f
                HazardType.ROCKFALL -> (if (idx % 2 == 0) 0.56f else -0.58f) to 0.34f
            }
            list.add(
                RoadHazard(
                    id = idx + 1,
                    type = type,
                    startX = x.coerceIn(95f, config.lengthMeters - 95f),
                    length = length,
                    laneCenter = laneCenter,
                    laneHalfWidth = halfW
                )
            )
        }
        return list.sortedBy { it.startX }
    }

    /**
     * Multi-frequency undulating Indian mountain ghat elevation (meters)
     * with real climb crests that produce genuine suspension travel & air-time!
     */
    fun roadElevation(x: Float): Float {
        if (x < 35f) return 0f
        if (x > config.lengthMeters - 28f) return roadElevationRaw(config.lengthMeters - 28f)
        val bs = config.lengthMeters * config.bridgeStartFraction
        val be = config.lengthMeters * config.bridgeEndFraction
        if (x in bs..be) {
            val h0 = roadElevationRaw(bs)
            val h1 = roadElevationRaw(be)
            val t = (x - bs) / (be - bs).coerceAtLeast(1f)
            return h0 + (h1 - h0) * t + sin(t * Math.PI).toFloat() * 2.6f
        }
        return roadElevationRaw(x)
    }

    private fun roadElevationRaw(x: Float): Float {
        val phase = config.seed * 0.17f
        val d = (x - 35f).coerceAtLeast(0f)
        val blend = (d / 75f).coerceAtMost(1f)
        val raw = when (config.terrainProfile) {
            TerrainProfile.FLAT_SALT_DESERT -> {
                // Fast open plains/salt flats with subtle wind-carved dips & mirage ripples
                sin(d * 0.008f + phase) * 2.1f +
                    sin(d * 0.028f + phase * 1.2f) * 0.9f +
                    cos(d * 0.095f + phase) * 0.28f
            }
            TerrainProfile.COASTAL_CAUSEWAY -> {
                // Gentle sea-level rolling causeway rising into arched bridge crests
                sin(d * 0.011f + phase) * 4.2f +
                    sin(d * 0.036f + phase * 1.5f) * 1.6f +
                    cos(d * 0.088f + phase) * 0.45f
            }
            TerrainProfile.HAUNTED_RIDGE -> {
                // Eerie, claustrophobic undulating dips & blind fog crests
                sin(d * 0.015f + phase) * 7.8f +
                    sin(d * 0.044f + phase * 1.8f) * 4.2f +
                    cos(d * 0.096f + phase * 0.7f) * 1.45f +
                    sin(d * 0.21f + phase) * 0.42f
            }
            TerrainProfile.DEEP_GORGE_CLIFF -> {
                // Dramatic plunging canyon drops & soaring stone ledges
                sin(d * 0.011f + phase) * 13.8f +
                    cos(d * 0.029f + phase * 1.3f) * 5.6f +
                    sin(d * 0.072f + phase * 0.6f) * 1.65f +
                    sin(d * 0.18f + phase) * 0.36f
            }
            TerrainProfile.HIGH_ALPINE_PASS -> {
                // Brutal sustained Himalayan ascent culminating in sharp switchback descents
                val climb = (d / config.lengthMeters.coerceAtLeast(100f)).coerceIn(0f, 1f)
                val ridgeArc = sin(climb * Math.PI).toFloat() * 22.0f
                ridgeArc +
                    sin(d * 0.018f + phase) * 8.6f +
                    sin(d * 0.042f + phase * 1.4f) * 3.8f +
                    cos(d * 0.095f + phase) * 1.25f
            }
            TerrainProfile.STEEP_MOUNTAIN -> {
                // Classic Indian mountain ghat switchbacks & sharp crests
                sin(d * 0.012f + phase) * 9.8f +
                    sin(d * 0.032f + phase * 1.4f) * 4.0f +
                    cos(d * 0.078f + phase * 0.6f) * 1.2f +
                    sin(d * 0.19f + phase) * 0.32f
            }
        }
        return raw * blend
    }

    fun roadSlope(x: Float): Float {
        val h1 = roadElevation(x - 1.5f)
        val h2 = roadElevation(x + 1.5f)
        return (h2 - h1) / 3.0f
    }

    /**
     * Smooth deterministic horizontal mountain highway curvature (for 2.5D Chase perspective).
     * Negative curves bend left; positive curves bend right. Zero on straight viaducts & start/end.
     */
    fun roadCurvature(x: Float): Float {
        if (x < 65f || x > config.lengthMeters - 55f) return 0f
        if (isOnBridge(x)) return 0.08f * sin(config.seed * 0.3f)
        val p = config.seed * 0.21f
        val d = x - 65f
        val c1 = sin(d * 0.0085f + p) * 0.68f
        val c2 = cos(d * 0.021f + p * 1.3f) * 0.32f
        val raw = c1 + c2
        // Gentle deadzone for natural straightaways between ghat bends
        return if (abs(raw) < 0.22f) 0f else (raw - raw.sign * 0.22f) * 1.25f
    }

    fun isOnBridge(x: Float): Boolean {
        val s = config.lengthMeters * config.bridgeStartFraction
        val e = config.lengthMeters * config.bridgeEndFraction
        return x in s..e
    }

    fun triggerHorn(state: DriveState): DriveState {
        if (state.phase != RunPhase.RUNNING || state.hornCooldown > 0f) return state
        emittedCues.add(if (truck.hasTripleHorn) AudioCue.HORN_TRIPLE else AudioCue.HORN)
        val sloganPerk = GameCatalog.getSloganPerk(config.slogan)
        val reach = (52f + ((config.upgrades["straps"] ?: 1) - 1) * 14f) * (1f + sloganPerk.hornReachBonus)

        var cleared = 0
        var msg = state.radioMessage
        var timer = state.radioTimer

        val newHazards = state.hazards.map { hz ->
            if (hz.type == HazardType.CROSSING_HERD && !hz.cleared && (hz.startX - state.truckX) in -6f..reach) {
                cleared++
                emittedCues.add(AudioCue.COURTESY_CHIME)
                msg = "Chacha Raghu: \"Shabaash! Gentle horn moved the herd cleanly (+₹180).\""
                timer = 3.2f
                hz.copy(cleared = true, clearProgress = 0.06f)
            } else hz
        }

        val newTraffic = state.traffic.map { tv ->
            if (!tv.yielding && (tv.x - state.truckX) in -4f..(reach + 14f)) {
                cleared++
                if (!tv.rewarded) emittedCues.add(AudioCue.COURTESY_CHIME)
                msg = "Chacha Raghu: \"${if (tv.type == TrafficType.AUTO_RICKSHAW) "Auto-wala" else "ST Bus"} gave us side! Horn OK Please!\""
                timer = 3.2f
                tv.copy(yielding = true, rewarded = true)
            } else tv
        }

        var ghostsClearedNow = 0
        val newGhosts = state.ghosts.map { g ->
            if (!g.cleared && (g.x - state.truckX) in -10f..(reach + 18f)) {
                ghostsClearedNow++
                emittedCues.add(AudioCue.HAUNTED_BELL)
                msg = "BRASS HORN ECHOES • Phantom dispersed in the fog! (+₹220 Bravery)"
                timer = 3.6f
                g.copy(cleared = true)
            } else g
        }

        return state.copy(
            hornWave = 0.02f,
            hornCooldown = 0.85f,
            escortHornFlash = 1.0f,
            driverFocus = (state.driverFocus + 0.04f).coerceAtMost(1f),
            hazards = newHazards,
            traffic = newTraffic,
            ghosts = newGhosts,
            ghostsClearedCount = state.ghostsClearedCount + ghostsClearedNow,
            courtesyClearedCount = state.courtesyClearedCount + cleared,
            radioMessage = msg,
            radioTimer = timer
        )
    }

    /**
     * Trigger context pit-stop action when parked or moving slowly inside a bay.
     */
    fun activatePitStop(state: DriveState): DriveState {
        val ps = state.activePitStop ?: return state
        if (ps.used) return state

        var cost = 0
        var fuel = state.fuel
        var focus = state.driverFocus
        var brakeTemp = state.brakeTemp
        var coolantTempC = state.coolantTempC
        var coolantHealth = state.coolantHealth
        var tireHealth = state.tireHealth
        var rustLevel = state.rustLevel
        var strap = state.strapIntegrity
        var tollPaid = state.tollPaidTotal
        var chaiPaid = state.chaiPaidTotal
        var dieselPaid = state.dieselPaidTotal
        var repairPaid = state.repairPaidTotal
        var msg = ""
        var driverHealth = state.driverHealth
        var engineOilHealth = state.engineOilHealth
        val sloganPerk = GameCatalog.getSloganPerk(config.slogan)
        val tierScale = truck.massFactor.coerceIn(0.85f, 2.0f)
        val crates = state.crates.map {
            if (!it.fallen && ps.type == PitStopType.REPAIR_YARD) it.copy(integrity = 1f, vxLocal = 0f, rot = 0f) else it
        }

        when (ps.type) {
            PitStopType.DIESEL_PUMP -> {
                val needed = (1f - fuel).coerceAtLeast(0f)
                val needsFluids = coolantHealth < 0.96f || engineOilHealth < 0.96f
                cost = when {
                    needed < 0.04f && !needsFluids -> 0
                    else -> (needed * 420f * tierScale.coerceAtMost(1.3f)).toInt()
                        .plus(if (needsFluids) 40 else 0)
                        .coerceIn(40, 540)
                }
                dieselPaid += cost
                fuel = 1.0f
                coolantHealth = 1.0f
                engineOilHealth = (engineOilHealth + 0.35f).coerceAtMost(1f)
                coolantTempC = (coolantTempC - 18f).coerceAtLeast(70f)
                msg = if (cost == 0) {
                    "Highway Diesel: \"Tank already full & fluids topped — drive safe!\""
                } else {
                    "Highway Diesel: \"Tank full, coolant topped & oil checked! (-₹$cost)\""
                }
            }
            PitStopType.CHAI_DHABA -> {
                cost = 140
                chaiPaid += cost
                focus = 1.0f
                driverHealth = (driverHealth + 0.35f).coerceAtMost(1f)
                brakeTemp = (brakeTemp - 0.58f).coerceAtLeast(0.08f)
                coolantTempC = (coolantTempC - 14f).coerceAtLeast(70f)
                msg = "Sharma Ji: \"Masala chai & first-aid ready! Driver refreshed (-₹$cost).\""
            }
            PitStopType.TOLL_NAKA -> {
                cost = computeTollCost(truck, config.slogan)
                tollPaid += cost
                msg = "Express Pass Toll Plaza: \"Permit verified — barrier lifting! (-₹$cost).\""
            }
            PitStopType.REPAIR_YARD -> {
                val hullWear = (1f - state.hullHealth).coerceIn(0f, 1f)
                val tireWear = (1f - state.tireHealth).coerceIn(0f, 1f)
                val rustWear = state.rustLevel.coerceIn(0f, 1f)
                val coolantWear = (1f - state.coolantHealth).coerceIn(0f, 1f)
                val oilWear = (1f - state.engineOilHealth).coerceIn(0f, 1f)
                val strapWear = (1f - state.strapIntegrity).coerceIn(0f, 1f)
                val totalWear = hullWear + tireWear + rustWear * 0.7f + coolantWear * 0.6f + oilWear * 0.7f + strapWear * 0.4f
                val damagedCrates = state.crates.count { !it.fallen && it.integrity < 0.96f }
                cost = if (totalWear < 0.08f && damagedCrates == 0) {
                    0
                } else {
                    val raw = (totalWear * 320f * tierScale.coerceAtMost(1.45f) + damagedCrates * 25f).toInt()
                    ((raw + 5) / 10 * 10).coerceIn(40, 1280)
                }
                repairPaid += cost
                strap = 1.0f
                tireHealth = 1.0f
                rustLevel = (rustLevel - 0.90f).coerceAtLeast(0f)
                coolantHealth = 1.0f
                engineOilHealth = 1.0f
                driverHealth = (driverHealth + 0.45f).coerceAtMost(1f)
                brakeTemp = (brakeTemp - 0.45f).coerceAtLeast(0.08f)
                msg = if (cost == 0) {
                    "Mistry Ji: \"Rig looks fresh — quick check done, ₹0 charged!\""
                } else {
                    "Mistry Ji: \"Only worn parts serviced & straps tightened! (-₹$cost)\""
                }
            }
        }
        val repairedHull = if (ps.type == PitStopType.REPAIR_YARD) 1.0f else state.hullHealth
        emittedCues.add(AudioCue.SERVICE_CHIME)

        val updatedStops = state.pitStops.map {
            if (it.id == ps.id) it.copy(used = true, barrierLift = if (ps.type == PitStopType.TOLL_NAKA) 0.55f else it.barrierLift)
            else it
        }
        val normCoolant = ((coolantTempC - 60f) / 48f).coerceIn(0f, 1f)
        return state.copy(
            fuel = fuel,
            driverFocus = focus,
            driverHealth = driverHealth,
            engineOilHealth = engineOilHealth,
            brakeTemp = brakeTemp,
            brakeOverheated = brakeTemp > 0.9f,
            coolantTempC = coolantTempC,
            coolantHeat = normCoolant,
            coolantBoiling = false,
            coolantHealth = coolantHealth,
            tireHealth = tireHealth,
            hullHealth = repairedHull,
            rustLevel = rustLevel,
            strapIntegrity = strap,
            crates = crates,
            tollPaidTotal = tollPaid,
            chaiPaidTotal = chaiPaid,
            dieselPaidTotal = dieselPaid,
            repairPaidTotal = repairPaid,
            pendingRupeeDelta = state.pendingRupeeDelta - cost,
            pitStops = updatedStops,
            activePitStop = updatedStops.firstOrNull { it.id == ps.id },
            radioMessage = msg,
            radioTimer = 4.0f
        )
    }

    /**
     * Right the truck upright after a tip/flip!
     */
    fun towUpright(state: DriveState): DriveState {
        if (state.phase != RunPhase.FLIPPED) return state
        val slope = roadSlope(state.truckX)
        val afterDriver = (state.driverHealth - 0.22f).coerceAtLeast(0.15f)
        return state.copy(
            phase = RunPhase.RUNNING,
            truckY = roadElevation(state.truckX) + restRideHeight + 0.3f,
            angle = atan(slope.toDouble()).toFloat(),
            angVel = 0f,
            vx = 0f,
            vy = 0f,
            flippedTimer = 0f,
            driverHealth = afterDriver,
            hullHealth = (state.hullHealth - 0.16f).coerceAtLeast(0.12f),
            strapIntegrity = (state.strapIntegrity * 0.85f).coerceAtLeast(0.45f),
            pendingRupeeDelta = state.pendingRupeeDelta - 150,
            radioMessage = "Tow Crane: \"Truck upright! Driver shaken (-22% health). (-₹150)\"",
            radioTimer = 3.8f
        )
    }

    /**
     * Smooth fixed-timestep 120Hz physics accumulator wrapper so multi-link leaf springs,
     * torsion bar body roll, dampers, and chassis pitch never stutter or overshoot at any framerate.
     */
    fun step(prev: DriveState, dtRaw: Float): DriveState {
        if (prev.phase != RunPhase.RUNNING) return prev
        val frameDt = dtRaw.coerceIn(0.001f, 0.045f)
        val fixedDt = 1f / 90f
        val subSteps = ((frameDt / fixedDt).toInt() + 1).coerceIn(1, 3)
        val subDt = frameDt / subSteps
        var cur = prev
        for (s in 0 until subSteps) {
            if (cur.phase != RunPhase.RUNNING) break
            cur = stepSingle(cur, subDt)
        }
        return cur
    }

    private fun isInsideAnyTunnel(tunnels: List<RoadTunnel>, x: Float, pad: Float = 0f): Boolean {
        for (i in tunnels.indices) {
            val tn = tunnels[i]
            if (x >= tn.startX - pad && x <= tn.endX + pad) return true
        }
        return false
    }

    private fun isApproachingAnyTunnel(tunnels: List<RoadTunnel>, x: Float): Boolean {
        for (i in tunnels.indices) {
            val tn = tunnels[i]
            if (x >= tn.startX - 58f && x <= tn.startX) return true
        }
        return false
    }

    private fun isBlockedByTunnelPortal(tunnels: List<RoadTunnel>, prevX: Float, candX: Float): Boolean {
        for (i in tunnels.indices) {
            val tn = tunnels[i]
            if ((prevX < tn.startX && candX >= tn.startX - 0.4f) || (prevX > tn.endX && candX <= tn.endX + 0.4f)) {
                return true
            }
        }
        return false
    }

    private fun stepSingle(prev: DriveState, dt: Float): DriveState {
        val engineLvl = config.upgrades["engine"] ?: 1
        val injectorLvl = config.upgrades["injector"] ?: 1
        val coolingLvl = config.upgrades["cooling"] ?: 1
        val suspLvl = config.upgrades["suspension"] ?: 1
        val torsionLvl = config.upgrades["torsion"] ?: 1
        val brakeLvl = config.upgrades["brakes"] ?: 1
        val tireLvl = config.upgrades["tires"] ?: 1
        val armorLvl = config.upgrades["armor"] ?: 1
        val aeroLvl = config.upgrades["aero"] ?: 1
        val fuelLvl = config.upgrades["fuel"] ?: 1
        val strapLvl = config.upgrades["straps"] ?: 1
        val sloganPerk = GameCatalog.getSloganPerk(config.slogan)
        val diffMul = when (config.difficultyPreset) {
            "EASY" -> 0.65f
            "EXTREME" -> 1.45f
            else -> 1.0f
        }
        val effectiveAmbientC = config.biome.ambientTempC + config.weather.tempDeltaC

        // Atmospheric & Altitude Laws (Barometric Air Density ρ(h) & boiling point drop!)
        val localAlt = (config.biome.baseAltitudeMeters + (prev.truckY * 2.5f)).coerceAtLeast(100f)
        val airDensity = 1.225f * exp(-localAlt / 8400f) // kg/m^3
        val altitudeOxygenRatio = (airDensity / 1.15f).coerceIn(0.76f, 1.05f)
        val boilingPointC = (100f - (localAlt / 320f)).coerceIn(88f, 102f) + (coolingLvl - 1) * 1.4f
        // Dynamic mid-route weather oscillation driven by route progress & weather preset
        val routeProg = (prev.truckX / config.lengthMeters.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val wxWave = sin(routeProg * Math.PI * 2.2 + config.seed * 0.37).toFloat()
        val squallSurge = (sin(prev.elapsedTime * 0.22f + config.seed * 0.13f) * 0.5f + 0.5f)
        val liveRain = if (config.weather.rainIntensity > 0f) {
            (config.weather.rainIntensity * (0.72f + squallSurge * 0.42f + wxWave * 0.12f)).coerceIn(0f, 1f)
        } else {
            (if (wxWave > 0.72f && config.weather.snowIntensity == 0f && config.weather.dustIntensity < 0.3f && config.weather.tempDeltaC < 10f) (wxWave - 0.72f) * 0.9f else 0f).coerceIn(0f, 0.4f)
        }
        val liveSnow = if (config.weather.snowIntensity > 0f) {
            (config.weather.snowIntensity * (0.78f + squallSurge * 0.36f)).coerceIn(0f, 1f)
        } else 0f
        val liveHail = if (config.weather.hailIntensity > 0f) {
            (config.weather.hailIntensity * (0.65f + squallSurge * 0.48f)).coerceIn(0f, 1f)
        } else 0f
        val liveDust = if (config.weather.dustIntensity > 0f) {
            (config.weather.dustIntensity * (0.70f + squallSurge * 0.45f)).coerceIn(0f, 1f)
        } else 0f
        val liveFog = (config.weather.fogDensity + wxWave * 0.14f + liveDust * 0.12f).coerceIn(0.03f, 0.92f)
        val liveTwilight = (config.weather.twilightFactor + (if (wxWave > 0.3f) 0.10f else -0.05f)).coerceIn(0f, 0.94f)
        val liveWindGustMs = (config.weather.windGustMs + config.biome.windSpeedMs * 0.35f + sin(prev.elapsedTime * 0.48f + config.seed) * (1.6f + config.weather.windGustMs * 0.25f)).coerceAtLeast(0.5f)
        val liveWeatherLabel = when {
            liveHail > 0.55f -> "HAIL SQUALL"
            liveSnow > 0.75f -> "BLIZZARD"
            liveDust > 0.55f -> "DUST GUST"
            liveRain > 0.78f -> "HEAVY RAIN"
            liveWindGustMs > 12f -> "HIGH WIND"
            liveFog > 0.65f -> "THICK FOG"
            else -> config.weather.shortLabel
        }
        val windGust = liveWindGustMs

        // Real Cargo Weight & Rear-Axle Load Distribution Physics
        // Visual sag/tire-squish/fuel use full cargo ratio, while powertrain driveMass uses a balanced curve
        // so heavy loaded trucks feel noticeably heavier & demand lower gears WITHOUT ever stalling on normal roads!
        val currentSurface = surfaceAt(prev.truckX, prev.roadSurfaces)
        val intactCrates = prev.intactCratesCount
        val cargoMassTonnes = intactCrates * config.cargo.crateMass * 0.85f
        val totalLoadTonnes = (truck.massFactor * 8.5f + cargoMassTonnes).coerceAtLeast(4f)
        val cargoWeightRatio = (cargoMassTonnes / (truck.massFactor * 12f).coerceAtLeast(4f)).coerceIn(0f, 1.4f)
        val rearAxleLoadShare = (0.50f + cargoWeightRatio * 0.22f).coerceIn(0.50f, 0.78f)
        val cargoTireSquish = (0.04f + cargoWeightRatio * 0.14f).coerceIn(0.04f, 0.22f)
        val totalMass = truck.massFactor + (intactCrates * config.cargo.crateMass * 0.09f)
        val driveMassFactor = (truck.massFactor + cargoWeightRatio * 0.42f).coerceAtLeast(0.85f)

        val springK = truck.springStiffness * (1f + (suspLvl - 1) * 0.14f)
        val springC = truck.springDamping * (1f + (suspLvl - 1) * 0.18f)
        val torsionUpgrade = max(suspLvl - 1, 0) * 0.55f + (torsionLvl - 1) * 1.35f
        val torsionK = (46f + torsionUpgrade * 18f) * (truck.massFactor.coerceAtLeast(0.85f))
        val torsionC = 9.5f + torsionUpgrade * 2.4f
        val armorReduction = (1f - (armorLvl - 1) * 0.16f).coerceIn(0.28f, 1f) / truck.chassisArmor.coerceAtLeast(0.85f)
        val aeroCd = truck.aeroDragCd * (1f - (aeroLvl - 1) * 0.08f).coerceAtLeast(0.45f)
        val rustShieldMul = truck.rustResistance * (1f + (aeroLvl - 1) * 0.25f) * (1f + sloganPerk.rustReduction)
        val oilCoolingFactor = 0.72f + prev.engineOilHealth * 0.28f
        val coolingPower = truck.coolingCapacity * (1f + (coolingLvl - 1) * 0.22f) * prev.coolantHealth.coerceAtLeast(0.45f) * oilCoolingFactor
        // Authentic power-to-weight scaling tuned so every truck can always climb steep ghats in LOW gear!
        val enginePower = (truck.baseTorque * (1f + (engineLvl - 1) * 0.15f) * (1f + sloganPerk.torqueBonus) * (0.86f + prev.engineOilHealth * 0.14f) * altitudeOxygenRatio.coerceAtLeast(0.82f)) / (0.65f + driveMassFactor * 0.35f)
        val gripMul = (1f + (tireLvl - 1) * 0.14f) * (0.76f + prev.tireHealth * 0.24f)
        val brakeCoolMul = 1f + (brakeLvl - 1) * 0.18f
        val fuelCapMul = truck.fuelEfficiency * (1f + (fuelLvl - 1) * 0.22f) * (1f + (injectorLvl - 1) * 0.10f)
        val strapStrength = 1f + (strapLvl - 1) * 0.22f

        val cosA = cos(prev.angle)
        val sinA = sin(prev.angle)

        // Active Rocky Hairpin Turn detection (drives lateral centrifugal acceleration & uneven camber!)
        val activeHairpin = prev.hairpinZones.firstOrNull { prev.truckX in it.startX..it.endX }
        val inHairpin = activeHairpin != null
        val hpBlend = if (activeHairpin != null) {
            val lenHp = (activeHairpin.endX - activeHairpin.startX).coerceAtLeast(1f)
            val tHp = ((prev.truckX - activeHairpin.startX) / lenHp).coerceIn(0f, 1f)
            (sin(tHp * Math.PI).toFloat() * activeHairpin.severity).coerceIn(0f, 1.2f)
        } else 0f
        val effectiveCurve = if (activeHairpin != null) {
            activeHairpin.direction * (0.34f + hpBlend * 0.68f)
        } else roadCurvature(prev.truckX) * 0.55f

        // Real-time lateral G-force during rocky hairpin turns (a_lat = v^2 * kappa / g)
        val lateralG = ((prev.vx * prev.vx * abs(effectiveCurve)) / 42f).coerceIn(0f, 1.35f) * effectiveCurve.sign
        // Smooth rocky cobblestone camber excitation (continuous sine, zero jagged blocks!)
        val rockyExciteLeft = if (inHairpin && abs(prev.vx) > 0.6f) {
            sin(prev.truckX * 1.45f) * 0.055f * hpBlend + sin(prev.truckX * 3.1f + 0.8f) * 0.025f * hpBlend
        } else 0f
        val rockyExciteRight = if (inHairpin && abs(prev.vx) > 0.6f) {
            sin(prev.truckX * 1.45f + 2.1f) * 0.055f * hpBlend + cos(prev.truckX * 2.9f) * 0.025f * hpBlend
        } else 0f

        // 1. Multi-Link Progressive Leaf Spring + Overload Helper + Torsion Bar Anti-Roll Dynamics!
        var totalForceY = -12.8f * totalMass // Gravity
        var totalForceX = 0f
        var totalTorque = 0f
        var groundedWheels = 0
        val axleCount = truck.axleOffsets.size
        val newComp = MutableList(axleCount) { 0f }
        val newGround = MutableList(axleCount) { false }
        val newLeaf = MutableList(axleCount) { 0f }
        val newLeftLeaf = MutableList(axleCount) { 0f }
        val newRightLeaf = MutableList(axleCount) { 0f }
        val newShackle = MutableList(axleCount) { 0f }
        val newShock = MutableList(axleCount) { 0f }
        var avgSlope = 0f
        var peakShock = 0f

        // Real-time Torsion Bar / Anti-Roll Bar restoring moment & body roll integration (with wind cross-gust!)
        val cgHeight = 1.42f + (prev.intactCratesCount * 0.06f)
        val windPushDir = sin(prev.elapsedTime * 0.65f + config.seed * 0.2f)
        val windRollTorque = windPushDir * liveWindGustMs * (0.35f + config.cargo.windCatch * 1.45f) * 0.45f
        val rollTorqueCentrifugal = -lateralG * totalMass * 12.2f * cgHeight * 0.24f
        val rollTorqueCamber = (rockyExciteRight - rockyExciteLeft) * springK * 0.42f
        val rollTorqueTorsion = -torsionK * prev.bodyRollRad - torsionC * prev.bodyRollVel
        val rollInertia = (2.15f + cgHeight * 0.6f) * totalMass
        val nextRollVel = (prev.bodyRollVel + ((rollTorqueCentrifugal + rollTorqueCamber + windRollTorque + rollTorqueTorsion) / rollInertia) * dt)
            .coerceIn(-2.8f, 2.8f)
        val nextBodyRoll = (prev.bodyRollRad + nextRollVel * dt).coerceIn(-0.28f, 0.28f)
        val torsionBarStress = (abs(nextBodyRoll) / 0.22f).coerceIn(0f, 1f)

        // Anti-squat / anti-dive longitudinal weight transfer factor (multi-link trailing arm geometry!)
        val targetSquatDive = when {
            prev.throttlePressed && prev.vx >= 0f && prev.fuel > 0f -> 0.032f * prev.gearMode.torqueMul.coerceAtMost(1.8f)
            prev.brakePressed && prev.vx > 0.8f -> -0.052f
            else -> 0f
        }
        val nextSquatDive = prev.antiSquatDiveRad + (targetSquatDive - prev.antiSquatDiveRad) * (dt * 7.5f).coerceAtMost(1f)

        truck.axleOffsets.forEachIndexed { idx, offset ->
            val wheelWorldX = prev.truckX + offset * cosA
            val wheelRestY = prev.truckY + offset * sinA - restRideHeight
            // Surface roughness excitation (kacha ruts, potholes, cobble chatter, bridge slats)
            val surfAtWheel = surfaceAt(wheelWorldX, prev.roadSurfaces)
            val surfBounce = if (abs(prev.vx) > 0.5f && surfAtWheel.roughnessAmp > 0f) {
                (sin(wheelWorldX * 1.95f) * 0.65f + sin(wheelWorldX * 4.3f + idx) * 0.35f) * surfAtWheel.roughnessAmp *
                    (abs(prev.vx) / 10f).coerceIn(0.35f, 1.25f)
            } else 0f
            // Rear-axle cargo weight sag shifts heavy load directly onto rear leaf springs!
            val loadSag = if (offset < 0f) {
                cargoWeightRatio * 0.18f * (rearAxleLoadShare / 0.60f)
            } else {
                cargoWeightRatio * 0.04f
            }
            val groundY = roadElevation(wheelWorldX) + (rockyExciteLeft + rockyExciteRight) * 0.5f + surfBounce
            val compression = (groundY - wheelRestY) + loadSag

            // Lateral weight transfer from body roll + rocky hairpin camber
            val trackHalf = 1.05f
            val leftLocalComp = (compression + nextBodyRoll * trackHalf + rockyExciteLeft).coerceIn(0f, 0.85f)
            val rightLocalComp = (compression - nextBodyRoll * trackHalf + rockyExciteRight).coerceIn(0f, 0.85f)
            val axleWeightTransfer = (offset / 2.2f).coerceIn(-1f, 1f) * (-nextSquatDive * 1.4f)

            if (compression > 0f) {
                groundedWheels++
                newGround[idx] = true
                newComp[idx] = (compression + axleWeightTransfer * 0.15f).coerceIn(0f, 0.78f)
                val wheelVy = prev.vy + prev.angVel * offset * cosA
                // Progressive dual-stage leaf spring (soft primary + stiff helper overload > 52%!)
                val overloadMul = if (compression > 0.34f) 1f + (compression - 0.34f) * 1.65f else 1f
                val springForce = compression * springK * overloadMul
                val dampForce = wheelVy * springC * (1f + hpBlend * 0.18f)
                val normalForce = (springForce - dampForce).coerceAtLeast(0f)
                totalForceY += normalForce
                // Torque around CoM: positive offset lifted => positive angle (nose-up!)
                totalTorque += offset * cosA * normalForce * 0.62f

                // Hard landing detection
                if (!prev.wheelOnGround.getOrElse(idx) { true } && prev.vy < -2.6f) {
                    peakShock = max(peakShock, abs(prev.vy))
                }
                avgSlope += roadSlope(wheelWorldX)
            }
            val normDefl = (newComp[idx] / 0.56f).coerceIn(0f, 1f)
            val prevLeaf = prev.leafDeflections.getOrElse(idx) { normDefl }
            newLeaf[idx] = prevLeaf + (normDefl - prevLeaf) * (dt * 24f).coerceAtMost(1f)
            newLeftLeaf[idx] = (leftLocalComp / 0.64f).coerceIn(0f, 1f)
            newRightLeaf[idx] = (rightLocalComp / 0.64f).coerceIn(0f, 1f)
            // Rear leaf spring eye elongates as it flattens -> shackle swings rearward naturally!
            newShackle[idx] = (newLeaf[idx] * 0.44f - 0.08f)
            newShock[idx] = (1f - newLeaf[idx]).coerceIn(0f, 1f)
        }
        val airborne = groundedWheels == 0
        if (groundedWheels > 0) avgSlope /= groundedWheels

        // 2. Active Hazard Overlaps
        var inMud = false
        var inFlood = false
        var inRockfall = false
        var activeHazardLabel: String? = null
        var radioMsg = prev.radioMessage
        var radioTimer = (prev.radioTimer - dt).coerceAtLeast(0f)
        if (radioTimer <= 0f) radioMsg = null
        var impactFlash = (prev.lastImpactFlash - dt * 2.2f).coerceAtLeast(0f)
        var screenShake = (prev.screenShake - dt * 1.65f).coerceAtLeast(0f)
        var crashCooldown = (prev.crashCooldown - dt).coerceAtLeast(0f)
        var crashCount = prev.crashCount
        var hullHealth = prev.hullHealth
        var driverHealth = prev.driverHealth
        var driverDeceased = prev.driverDeceased
        var recoilVxDelta = 0f
        var strapIntegrity = prev.strapIntegrity
        val sparkBurstQueue = mutableListOf<SplashParticle>()

        fun registerCrash(severity: Float, damage: Float, recoil: Float, msgText: String, heavy: Boolean, driverRisk: Float = 0.85f) {
            val scaledHullDmg = damage * armorReduction * diffMul
            val scaledDriverDmg = damage * driverRisk * armorReduction * diffMul * (0.75f + severity * 0.45f)
            impactFlash = max(impactFlash, (0.55f + severity * 0.45f).coerceAtMost(1f))
            screenShake = max(screenShake, (0.45f + severity * 0.55f).coerceAtMost(1f))
            peakShock = max(peakShock, 3.6f + severity * 4.5f)
            hullHealth = (hullHealth - scaledHullDmg).coerceIn(0f, 1f)
            driverHealth = (driverHealth - scaledDriverDmg).coerceIn(0f, 1f)
            if (driverHealth <= 0f) driverDeceased = true
            recoilVxDelta -= recoil
            crashCount++
            crashCooldown = 0.65f
            radioMsg = msgText
            radioTimer = 3.2f
            emittedCues.add(if (heavy) AudioCue.CRASH_HEAVY else AudioCue.CRASH_LIGHT)
            val nSparks = if (heavy) 14 else 8
            repeat(nSparks) { k ->
                sparkBurstQueue.add(
                    SplashParticle(
                        prev.truckX + 2.2f,
                        1.15f + (rng.nextFloat() * 0.7f),
                        -prev.vx * 0.25f + (rng.nextFloat() - 0.5f) * 8f,
                        2.5f + rng.nextFloat() * 4.2f,
                        0.45f + rng.nextFloat() * 0.28f,
                        0.73f,
                        0.15f + (k % 2) * 0.08f,
                        ParticleKind.SPARK
                    )
                )
            }
        }

        val updatedHazards = prev.hazards.map { hz ->
            var cur = hz
            if (hz.cleared && hz.clearProgress < 1f) {
                cur = cur.copy(clearProgress = (hz.clearProgress + dt * 1.15f).coerceAtMost(1f))
            }
            val dist = hz.startX - prev.truckX
            if (dist in 16f..60f && !hz.cleared && activeHazardLabel == null) {
                activeHazardLabel = when (hz.type) {
                    HazardType.MUD_PIT -> "MUD PIT • USE LOW + DIFF"
                    HazardType.FLOOD_DIP -> "FLOODED CAUSEWAY • SLOW"
                    HazardType.CROSSING_HERD -> "HERD AHEAD • HONK!"
                    HazardType.ROCKFALL -> "SCREE ROCKS • STEER CLEAR"
                }
            }
            val laneOverlap = if (prev.cameraMode == CameraMode.CHASE_25D) {
                abs(prev.truckLaneX - hz.laneCenter) < (hz.laneHalfWidth + 0.22f)
            } else true
            if (prev.truckX in (hz.startX - 3f)..(hz.startX + hz.length + 3f) && laneOverlap) {
                when (hz.type) {
                    HazardType.MUD_PIT -> { inMud = true; activeHazardLabel = "MUD PIT" }
                    HazardType.FLOOD_DIP -> { inFlood = true; activeHazardLabel = "FLOODED DIP" }
                    HazardType.ROCKFALL -> {
                        inRockfall = true
                        activeHazardLabel = "ROCKFALL IMPACT!"
                        if (!hz.triggered && abs(prev.vx) > 4.2f) {
                            val sev = (abs(prev.vx) / 14f).coerceIn(0.3f, 0.9f)
                            totalForceY += 10.5f
                            totalTorque += (rng.nextFloat() - 0.5f) * 16f
                            if (crashCooldown <= 0f) {
                                registerCrash(
                                    severity = sev,
                                    damage = 0.08f + sev * 0.08f,
                                    recoil = abs(prev.vx) * 0.34f,
                                    msgText = "Chacha Raghu: \"Boulder strike! Steer around rockfall debris!\"",
                                    heavy = sev > 0.65f
                                )
                            }
                            cur = cur.copy(triggered = true)
                        }
                    }
                    HazardType.CROSSING_HERD -> {
                        if (!hz.cleared) {
                            activeHazardLabel = "ANIMALS ON ROAD • HONK!"
                            if (!hz.triggered && prev.vx > 2.4f && crashCooldown <= 0f) {
                                val sev = (prev.vx / 13f).coerceIn(0.45f, 1.0f)
                                val herdDmg = (0.16f + sev * 0.14f) * (1f - sloganPerk.herdShockReduction)
                                registerCrash(
                                    severity = sev,
                                    damage = herdDmg,
                                    recoil = prev.vx * 0.55f + 1.5f,
                                    msgText = "Chacha Raghu: \"CATTLE STRIKE! Huge hull & driver shock — use AIR HORN!\"",
                                    heavy = sev > 0.58f,
                                    driverRisk = 0.95f
                                )
                                cur = cur.copy(triggered = true, cleared = true, clearProgress = 0.45f)
                            }
                        }
                    }
                }
            }
            cur
        }

        // 3. Highway Traffic Interaction & REAL Collisions (Indian LHT Auto-Rickshaws & Oncoming State Buses!)
        val updatedTraffic = prev.traffic.map { tv ->
            val targetYield = if (tv.yielding) 1f else 0f
            val nextYieldOff = tv.yieldOffset + (targetYield - tv.yieldOffset) * dt * 2.2f
            val activeSpeed = if (tv.isOncoming) {
                tv.speedMs * (if (tv.yielding) 0.55f else 1f)
            } else {
                tv.speedMs * (if (tv.yielding) 0.45f else 1f)
            }
            val nextX = (tv.x + activeSpeed * dt).coerceIn(10f, config.lengthMeters - 25f)
            val effectiveLane = if (tv.isOncoming) tv.laneX + nextYieldOff * 0.28f else tv.laneX - nextYieldOff * 0.36f
            val laneClose = if (prev.cameraMode == CameraMode.CHASE_25D) abs(prev.truckLaneX - effectiveLane) < 0.38f else !tv.yielding
            val relSpeed = abs(prev.vx - activeSpeed)
            if (laneClose && abs(prev.truckX - nextX) < 5.0f && relSpeed > 2.2f && prev.vx > 0.8f && crashCooldown <= 0f) {
                val isBus = tv.type == TrafficType.STATE_BUS
                val sev = (relSpeed / 14f).coerceIn(0.42f, 1.0f)
                val dmg = (if (isBus) 0.18f else 0.12f) + sev * (if (isBus) 0.12f else 0.06f)
                val recoil = (if (tv.isOncoming) prev.vx * 0.62f + 2.6f else prev.vx * 0.36f + 1.0f)
                registerCrash(
                    severity = sev,
                    damage = dmg,
                    recoil = recoil,
                    msgText = if (tv.isOncoming) {
                        "Chacha Raghu: \"HEAD-ON COLLISION! Keep LEFT against oncoming buses!\""
                    } else {
                        "Chacha Raghu: \"CRASH! Sound horn or steer right before passing!\""
                    },
                    heavy = isBus || sev > 0.62f
                )
            }
            tv.copy(x = nextX, yieldOffset = nextYieldOff)
        }

        // 4. Roadside Pit-Stops & Physical Blocking Foreground Toll Boom Barrier
        var activePit: PitStop? = null
        var rupeeDelta = prev.pendingRupeeDelta
        var tollFineTotal = prev.tollFineTotal
        var tollBlockedAlert = false
        var tollClampMaxX: Float? = null
        var tollStopBraked = false
        val noseOffset = (truck.bedStartOffset + truck.bedLength + truck.cabLength * 0.85f).coerceIn(2.4f, 5.2f)
        val updatedStops = prev.pitStops.map { ps ->
            var cur = ps
            if (ps.type == PitStopType.TOLL_NAKA) {
                val boomX = ps.x - 1.15f
                if (ps.used && ps.barrierLift < 1f) {
                    cur = cur.copy(barrierLift = (ps.barrierLift + dt * 2.2f).coerceAtMost(1f))
                } else if (!ps.used && !ps.snappedBarrier) {
                    val distToBoom = boomX - (prev.truckX + noseOffset)
                    if (distToBoom in -4.0f..22f) {
                        activePit = cur
                        tollBlockedAlert = true
                    }
                    // Truck nose reached the closed physical boom barrier!
                    if (prev.truckX + noseOffset >= boomX - 0.15f && prev.truckX < ps.x + 7f) {
                        if (prev.vx * 3.6f >= 15f) {
                            // Intentionally rammed through locked barrier -> heavy ₹1,000–₹2,500 RTO fine + damage!
                            val speedFactor = ((prev.vx * 3.6f - 15f) / 34f).coerceIn(0f, 1f)
                            val fineAmount = (1000 + (speedFactor * 1500f).toInt()).coerceIn(1000, 2500)
                            cur = cur.copy(snappedBarrier = true, barrierLift = 0.88f)
                            if (crashCooldown <= 0f) {
                                registerCrash(
                                    severity = 0.78f,
                                    damage = 0.14f,
                                    recoil = prev.vx * 0.40f + 1.2f,
                                    msgText = "TOLL EVASION! Barrier smashed — ₹$fineAmount RTO fine & hull damaged!",
                                    heavy = true,
                                    driverRisk = 0.55f
                                )
                            }
                            rupeeDelta -= fineAmount
                            tollFineTotal += fineAmount
                            tollBlockedAlert = false
                        } else {
                            // Low-speed approach: physically stopped at closed boom until paid!
                            tollClampMaxX = boomX - noseOffset - 0.18f
                            tollStopBraked = true
                            activePit = cur
                            if (prev.throttlePressed && prev.vx <= 0.4f && radioTimer <= 0.1f) {
                                radioMsg = "Toll Plaza closed! Tap PAY TOLL above, or back up & ram (₹1000–₹2500 fine)."
                                radioTimer = 3.0f
                            }
                        }
                    }
                }
            }
            if (ps.type != PitStopType.TOLL_NAKA && abs(prev.truckX - ps.x) <= ps.width * 0.65f && !cur.used) {
                activePit = cur
            }
            cur
        }

        // 5. Longitudinal Drive / Brake / Slope / Surface / Mud / Normal Force / Hydroplaning / Aero Drag!
        val slopeAngle = atan(avgSlope.toDouble()).toFloat()
        val cosSlope = cos(slopeAngle).coerceIn(0.60f, 1.0f)
        val normalAccel = 9.81f * cosSlope // True road normal force per unit mass: N/m = g * cos(θ)
        val maxSpeed = (truck.topSpeedKmh / 3.6f) * prev.gearMode.speedCapMul * (1f + (engineLvl - 1) * 0.08f) * (1f + sloganPerk.speedBonus)
        val speedKmhNow = abs(prev.vx) * 3.6f
        val waterFilm = (if (inFlood || currentSurface == RoadSurfaceType.FLOODED_CAUSEWAY) 0.90f else liveRain * 0.65f)
        // Real tire hydroplaning wedge builds above ~36 km/h on wet/flooded tarmac, reducing μ_eff
        val hydroLoss = ((speedKmhNow - 36f) / 60f).coerceIn(0f, 1f) * waterFilm * 0.22f
        val rainKachaBonus = if (currentSurface == RoadSurfaceType.KACHA_DIRT && liveRain > 0.2f) liveRain * 0.12f else 0f
        val dynamicGripLoss = liveRain * 0.12f + liveSnow * 0.15f + liveHail * 0.14f + liveDust * 0.05f +
            config.weather.gripPenalty * 0.35f + rainKachaBonus + hydroLoss
        val normalGripFactor = cosSlope.coerceIn(0.84f, 1.0f)
        val weatherSlip = ((1f - dynamicGripLoss / gripMul) * currentSurface.gripMul.coerceAtLeast(0.76f) * normalGripFactor).coerceIn(0.60f, 1.0f)
        val isDescending = slopeAngle < -0.015f && prev.vx > 0.8f
        // Mild driver focus effect (never unfair — slightly softer throttle when exhausted)
        val focusEff = (0.90f + prev.driverFocus * 0.10f)
        // Gentle limp-mode if radiator boils
        val thermalCap = if (prev.coolantBoiling) 0.78f else 1.0f
        // Chemistry: Lugging high gear up a steep slope lowers combustion efficiency & produces dark soot!
        val isLugging = prev.throttlePressed && slopeAngle > 0.08f && prev.gearMode.ordinal >= 2
        val injBonus = (injectorLvl - 1) * 0.055f
        val combustionEff = when {
            isLugging -> (0.62f - (prev.gearMode.ordinal - 2) * 0.08f + injBonus).coerceIn(0.48f, 0.96f)
            prev.gearMode == GearMode.LOW && prev.vx > 8.5f -> (0.74f + injBonus).coerceAtMost(0.96f)
            else -> ((0.94f + injBonus * 0.5f) * altitudeOxygenRatio).coerceIn(0.78f, 1.0f)
        }
        val sootCut = (1f - (injectorLvl - 1) * 0.16f).coerceIn(0.28f, 1f)
        val sootIntensity = (if (prev.throttlePressed) {
            if (isLugging) 0.94f else if (prev.coolantBoiling) 0.52f else 0.24f + cargoWeightRatio * 0.14f
        } else 0.06f) * sootCut

        // Quadratic Aerodynamic Drag: F_d = 0.5 * rho(h) * Cd * A * v_rel^2 (realistic highway resistance)
        val vRel = prev.vx + windGust * 0.35f
        val aeroDragForce = 0.5f * airDensity * aeroCd * truck.frontalAreaM2 * vRel * abs(vRel) * 0.00055f

        if (!airborne) {
            if (prev.throttlePressed && prev.fuel > 0f && prev.vx < maxSpeed) {
                // Realistic power-to-weight launch calibrated directly to each truck's zeroToSixtySec (5.8s..22.0s)!
                val mudGrip = if (inMud && !prev.diffLockOn) (0.72f * gripMul).coerceAtLeast(0.64f) else weatherSlip
                val base060Accel = 16.67f / truck.zeroToSixtySec.coerceIn(5.0f, 26.0f)
                val gearPullCurve = when (prev.gearMode) {
                    GearMode.LOW -> 1.42f
                    GearMode.FIRST -> 1.24f
                    GearMode.MID -> 1.06f
                    GearMode.HIGH -> 0.94f
                    GearMode.OD -> 0.78f
                }
                val engineUpMul = 1f + (engineLvl - 1) * 0.08f
                val loadInertiaMul = 1f / (1f + cargoWeightRatio * 0.14f)
                // Compensate base surface rolling + aero drag so flat-road 0–60 matches showroom specs
                // even for 22s 16-wheelers, while mud/flood/wet-kacha/rust still feel distinctly heavier!
                val kachaWetReserve = if (currentSurface == RoadSurfaceType.KACHA_DIRT) liveRain * 0.085f * prev.vx.coerceAtLeast(0f) else 0f
                val activeRollReserve = if (isDescending) {
                    (currentSurface.crr + prev.rustLevel * 0.005f) * normalAccel
                } else {
                    currentSurface.rollingDrag.coerceAtMost(0.35f) * prev.vx.coerceAtLeast(0f) + kachaWetReserve
                }
                val rollingReserve = activeRollReserve + aeroDragForce.coerceAtLeast(0f)
                val climbReserve = if (slopeAngle > 0.02f) {
                    sin(slopeAngle).coerceAtMost(0.32f) * 9.81f * (if (prev.gearMode.ordinal <= 1) 1.08f else 0.92f)
                } else 0f
                val mudReserve = if (inMud) {
                    (if (prev.diffLockOn) 0.56f else 0.30f) * prev.vx.coerceAtLeast(0f) +
                        (if (prev.diffLockOn && prev.gearMode.ordinal <= 1) 1.35f else 0.45f)
                } else 0f
                val floodReserve = if (inFlood || currentSurface == RoadSurfaceType.FLOODED_CAUSEWAY) {
                    (0.24f + abs(prev.vx) * 0.022f) * prev.vx.coerceAtLeast(0f)
                } else 0f
                val rockReserve = if (inRockfall) 0.22f * prev.vx.coerceAtLeast(0f) else 0f
                val driveAccel = (base060Accel * engineUpMul * gearPullCurve * loadInertiaMul * mudGrip * thermalCap * focusEff) +
                    rollingReserve + climbReserve + mudReserve + floodReserve + rockReserve
                val driveF = driveAccel * totalMass
                totalForceX += driveF * cosSlope
                // Dynamic rear-axle load transfer pitch torque (nose rises slightly on hard acceleration)
                totalTorque += driveF * (0.082f + cargoWeightRatio * 0.022f)
            }

            // Braking / Reverse scaled by true normal force N = m*g*cos(θ) & thermal brake fade
            val brakeEff = if (prev.brakeOverheated) 0.48f else (1f + (brakeLvl - 1) * 0.14f) * (1f - (prev.brakeTemp * 0.20f).coerceAtMost(0.22f))
            if (prev.brakePressed) {
                if (prev.vx > 0.6f) {
                    val bf = 13.8f * brakeEff * weatherSlip * cosSlope * (totalMass / (1f + cargoWeightRatio * 0.24f))
                    totalForceX -= bf
                    // Front-axle braking weight transfer pitches nose down proportionally to deceleration
                    totalTorque -= bf * (0.084f + cargoWeightRatio * 0.018f)
                } else if (prev.vx > -4.8f) {
                    totalForceX -= 5.8f * totalMass
                }
            }

            // Retarder (electromagnetic/exhaust downhill brake — NO friction heat!)
            if (prev.retarderOn && prev.vx > 3.2f) {
                totalForceX -= (4.2f + prev.vx * 0.22f) * totalMass
            } else if (!prev.throttlePressed && prev.gearMode == GearMode.LOW && slopeAngle < -0.05f && prev.vx > 5.0f) {
                // Free LOW-gear engine compression braking on steep descents!
                totalForceX -= 3.2f * totalMass
            }

            // Real Road Rolling Resistance:
            //  - On DOWNHILLS (slopeAngle < -0.015), use true Coulomb rolling resistance F_rr = C_rr * m * g * cos(θ)
            //    so gravity naturally SUSTAINS or INCREASES speed instead of dragging the rig to a halt!
            //  - On flat/uphill, blend in gentle parasitic coast-down drag for smooth progressive deceleration.
            val rustCrr = prev.rustLevel * 0.005f
            val hazardExtraDrag =
                (if (inMud) (if (prev.diffLockOn && prev.gearMode == GearMode.LOW) 0.36f else 0.68f) else 0f) +
                (if (inFlood || currentSurface == RoadSurfaceType.FLOODED_CAUSEWAY) 0.26f + abs(prev.vx) * 0.025f else 0f) +
                (if (inRockfall) 0.28f else 0f)
            if (isDescending) {
                val coulombFrr = (currentSurface.crr + rustCrr) * normalAccel * totalMass
                totalForceX -= coulombFrr
                if (hazardExtraDrag > 0f) {
                    totalForceX -= hazardExtraDrag * prev.vx * totalMass
                }
                // Heavier loaded trucks carry greater downhill inertia against aero drag
                val loadedAeroScale = (1f / (1f + cargoWeightRatio * 0.28f)).coerceIn(0.65f, 1f)
                totalForceX -= aeroDragForce * loadedAeroScale * totalMass
            } else {
                val rustDrag = prev.rustLevel * 0.10f
                val kachaWetDrag = if (currentSurface == RoadSurfaceType.KACHA_DIRT) liveRain * 0.14f else 0f
                val dragCoeff = (currentSurface.rollingDrag.coerceAtMost(0.50f) + kachaWetDrag + rustDrag + hazardExtraDrag).coerceAtMost(1.05f)
                totalForceX -= dragCoeff * prev.vx * totalMass
                totalForceX -= aeroDragForce * totalMass
            }
            // True gravity component along slope: F_g = -m * g * sin(θ)
            // Negative slopeAngle (downhill) yields POSITIVE forward gravity thrust!
            val clampedSinSlope = sin(slopeAngle).coerceIn(-0.42f, 0.30f)
            totalForceX -= clampedSinSlope * 9.81f * totalMass
        } else {
            // Mid-air manual pitch control! Holding Gas tilts nose up; Brake pitches nose down!
            if (prev.throttlePressed) totalTorque += 12.5f
            if (prev.brakePressed) totalTorque -= 12.5f
        }

        // Integrate rigid-body velocities & poses (downhill gravity overrun lets rigs roll up to 1.32x flat top speed!)
        val inertia = 3.2f * totalMass
        val speedCeiling = if (isDescending) maxSpeed * 1.32f else maxSpeed * 1.15f
        val rawNextVx = (prev.vx + (totalForceX / totalMass) * dt + recoilVxDelta).coerceIn(-5.2f, speedCeiling)
        // Smooth passive coast-down limiter: prevents jarring chunk speed drops when lifting throttle or entering rough ground
        var nextVx = if (!prev.brakePressed && recoilVxDelta == 0f && tollClampMaxX == null && prev.vx > 0f && rawNextVx < prev.vx) {
            val maxCoastDrop = (if (inMud || inFlood) 4.4f else 2.8f) * dt
            max(rawNextVx, prev.vx - maxCoastDrop)
        } else {
            rawNextVx
        }
        // Subtle low-end diesel clutch crawl only below 0.9 m/s so heavy trucks still feel weighty off the line
        if (prev.throttlePressed && !prev.brakePressed && prev.fuel > 0f && !airborne && tollClampMaxX == null && nextVx < 0.9f && !inMud) {
            nextVx = max(nextVx, prev.vx + 0.85f * dt)
        }
        // Smooth parking / hill-hold brake: holds cleanly stationary at start & rolls smoothly to zero (no jarring snap!)
        val atStartHold = !prev.throttlePressed && !prev.brakePressed && prev.truckX <= 24f && abs(nextVx) < 0.4f
        val coastStopped = !prev.throttlePressed && !prev.brakePressed && abs(nextVx) < 0.28f && abs(slopeAngle) < 0.085f
        if (atStartHold || coastStopped) nextVx = 0f

        val nextVy = (prev.vy + (totalForceY / totalMass) * dt).coerceIn(-16f, 12f)
        var nextAngVel = prev.angVel + (totalTorque / inertia) * dt
        // Rotational damping so truck settles cleanly
        nextAngVel *= (1f - (if (airborne) 1.4f else 3.8f) * dt).coerceAtLeast(0f)
        val nextAngle = prev.angle + nextAngVel * dt

        var nextX = (prev.truckX + nextVx * dt).coerceAtLeast(8f)
        val clampX = tollClampMaxX
        if (clampX != null && nextX >= clampX) {
            nextX = clampX
            if (nextVx > 0f) nextVx = 0f
            if (tollStopBraked && prev.vx > 0.7f) {
                emittedCues.add(AudioCue.BRAKE_HISS)
            }
        }
        val minAllowedY = roadElevation(nextX) + truck.wheelRadius * 0.90f
        val nextY = (prev.truckY + nextVy * dt).coerceAtLeast(minAllowedY)

        // Lateral Steering across Two-Lane Highway + W-Beam Guardrail Containment (real scrape sparks & damage!)
        val steerDir = (if (prev.steerRightPressed) 1f else 0f) - (if (prev.steerLeftPressed) 1f else 0f)
        val movingFactor = (abs(nextVx) / 9f).coerceIn(0f, 1.15f)
        // Road physics: centrifugal curve drift + subtle camber/rut lateral tug on rough mud & gravel switchbacks
        val curveDrift = if (abs(nextVx) > 0.6f) -roadCurvature(nextX) * (nextVx / 22f).coerceIn(0f, 1f) * 0.55f else 0f
        val camberRutPull = if (abs(nextVx) > 1.5f && (inMud || currentSurface == RoadSurfaceType.KACHA_DIRT || currentSurface == RoadSurfaceType.GRAVEL_SWITCHBACK)) {
            sin(nextX * 0.14f) * (if (inMud) 0.16f else 0.07f) * movingFactor
        } else 0f
        val targetSteerVel = if (prev.cameraMode == CameraMode.CHASE_25D) {
            steerDir * 1.48f * movingFactor + curveDrift + camberRutPull
        } else {
            (-0.44f - prev.truckLaneX) * 2.4f
        }
        val nextSteerVel = prev.steerVel + (targetSteerVel - prev.steerVel) * (dt * 7.5f).coerceAtMost(1f)
        var nextLaneX = prev.truckLaneX + nextSteerVel * dt
        if (nextLaneX < -0.94f) {
            nextLaneX = -0.94f
            if (abs(nextVx) > 3.5f && prev.steerVel < -0.25f) {
                impactFlash = max(impactFlash, 0.45f)
                screenShake = max(screenShake, 0.35f)
                hullHealth = (hullHealth - 0.045f * dt * 8f).coerceIn(0f, 1f)
                sparkBurstQueue.add(SplashParticle(nextX + 1.0f, 0.9f, -nextVx * 0.2f + 2f, 2.2f, 0.35f, 0.35f, 0.14f, ParticleKind.SPARK))
                if (crashCooldown <= 0f) {
                    crashCooldown = 0.55f
                    emittedCues.add(AudioCue.CRASH_LIGHT)
                }
            }
        } else if (nextLaneX > 0.94f) {
            nextLaneX = 0.94f
            if (abs(nextVx) > 3.5f && prev.steerVel > 0.25f) {
                impactFlash = max(impactFlash, 0.45f)
                screenShake = max(screenShake, 0.35f)
                hullHealth = (hullHealth - 0.045f * dt * 8f).coerceIn(0f, 1f)
                sparkBurstQueue.add(SplashParticle(nextX + 1.0f, 0.9f, -nextVx * 0.2f - 2f, 2.2f, 0.35f, 0.35f, 0.14f, ParticleKind.SPARK))
                if (crashCooldown <= 0f) {
                    crashCooldown = 0.55f
                    emittedCues.add(AudioCue.CRASH_LIGHT)
                }
            }
        }
        val onShoulder = abs(nextLaneX) > 0.74f
        val nextSteerVisual = prev.steerVisualAngle + ((steerDir * 0.58f) - prev.steerVisualAngle) * (dt * 8f).coerceAtMost(1f)
        val currentCurve = roadCurvature(nextX)
        // Smooth integrated heading yaw so mountain horizon photo pans seamlessly with travel direction!
        val nextHeadingYaw = prev.worldHeadingYaw + currentCurve * nextVx * dt * 0.085f

        // Deep Mountain Tunnel darkness tracking
        val inTunnel = isInsideAnyTunnel(prev.tunnels, nextX, 0f)
        val approachingTunnel = !inTunnel && isApproachingAnyTunnel(prev.tunnels, nextX)
        val targetDark = if (inTunnel) 1f else if (approachingTunnel) 0.22f else 0f
        val nextTunnelDark = prev.tunnelDarkness + (targetDark - prev.tunnelDarkness) * (dt * 3.8f).coerceAtMost(1f)

        if (peakShock > 2.6f) {
            emittedCues.add(if (peakShock > 5.0f) AudioCue.BUMP_HARD else AudioCue.BUMP_LIGHT)
            impactFlash = max(impactFlash, (peakShock / 7f).coerceAtMost(1f))
            strapIntegrity = (strapIntegrity - (peakShock * 0.022f) / strapStrength).coerceIn(0f, 1f)
            if (strapIntegrity < 0.35f && !strapWarned) {
                strapWarned = true
                radioMsg = "Chacha Raghu: \"Rope straps loosening! Slow down or visit Mistry Repair Yard!\""
                radioTimer = 3.8f
            }
        }

        // 6. Grounded Cargo Crates (firmly strapped on bed — zero floating or constant dancing!)
        val accelX = (nextVx - prev.vx) / dt
        val bedLeft = truck.bedStartOffset + 0.14f
        val bedRight = truck.bedStartOffset + truck.bedLength - 0.14f
        val cols = truck.crateColumns.coerceAtLeast(1)
        val bedStartSlot = truck.bedStartOffset + 0.48f
        val spacingX = ((truck.bedLength - 0.96f) / (cols - 1).coerceAtLeast(1)).coerceAtLeast(0.76f)
        val waterDmgRate = ((if (inFlood) 0.048f else 0f) + liveRain * 0.012f + liveHail * 0.018f) * config.cargo.waterSensitivity
        val updatedCrates = prev.crates.map { c ->
            if (c.fallen) {
                val gY = roadElevation(c.worldX) + crateSize * 0.35f
                val nWy = c.worldY + c.worldVy * dt
                if (nWy <= gY) {
                    c.copy(worldY = gY, worldVx = c.worldVx * 0.72f, worldVy = 0f, rotVel = c.rotVel * 0.7f)
                } else {
                    c.copy(worldX = c.worldX + c.worldVx * dt, worldY = nWy, worldVy = c.worldVy - 14f * dt, rot = c.rot + c.rotVel * dt)
                }
            } else {
                val rowBase = ((c.id - 1) / cols) * crateSize
                val colIdx = (c.id - 1) % cols
                val homeX = if (cols == 1) truck.bedStartOffset + truck.bedLength * 0.5f else bedStartSlot + colIdx * spacingX
                val strappedTight = strapIntegrity >= 0.65f && peakShock < 6.0f && abs(nextAngle) < 0.30f
                val nextIntegrity = (c.integrity - waterDmgRate * dt).coerceIn(0.15f, 1f)

                if (strappedTight) {
                    // Seat crates solidly on their bed slot with tiny realistic suspension compression settle only
                    val settledX = c.localX + (homeX - c.localX) * (dt * 9.0f).coerceAtMost(1f)
                    val swayFromWind = sin(prev.elapsedTime * 3.1f + c.id) * liveWindGustMs * config.cargo.windCatch * 0.0022f
                    val subtleTilt = ((swayFromWind + (-accelX * 0.004f) + nextBodyRoll * 0.14f) * (1f - strapIntegrity * 0.3f)).coerceIn(-0.045f, 0.045f)
                    val settledRot = c.rot + (subtleTilt - c.rot) * (dt * 12f).coerceAtMost(1f)
                    c.copy(
                        localX = settledX.coerceIn(bedLeft, bedRight),
                        localY = rowBase,
                        vxLocal = 0f,
                        vyLocal = 0f,
                        rot = settledRot,
                        integrity = nextIntegrity
                    )
                } else {
                    // Severe shock, steep tilt, or frayed straps: realistic sliding & bounded micro-hop
                    val strapHold = (0.45f + strapIntegrity * 0.85f) * strapStrength * 6.5f
                    val windPush = sin(prev.elapsedTime * 2.4f + c.id) * liveWindGustMs * config.cargo.windCatch * 0.08f
                    val pushX = (-accelX * 0.28f) - sin(nextAngle) * 5.8f + windPush
                    val netVx = (c.vxLocal + pushX * dt - c.vxLocal * strapHold * dt).coerceIn(-2.8f, 2.8f)
                    val nextLx = c.localX + netVx * dt
                    val impulseHop = if (peakShock > 6.0f && c.localY <= rowBase + 0.01f) {
                        ((peakShock - 5.5f) * 0.22f * (1f - strapIntegrity * 0.50f)).coerceIn(0f, 1.35f)
                    } else 0f
                    var nextVyL = c.vyLocal + impulseHop - 18f * dt
                    var nextLy = c.localY + nextVyL * dt
                    if (nextLy <= rowBase) {
                        nextLy = rowBase
                        nextVyL = 0f
                    } else if (nextLy > rowBase + 0.16f) {
                        nextLy = rowBase + 0.16f
                        if (nextVyL > 0f) nextVyL = 0f
                    }

                    val fallsRear = nextLx < bedLeft - 0.22f && (strapIntegrity < 0.52f || nextAngle > 0.40f || peakShock > 9.5f)
                    if (fallsRear) {
                        emittedCues.add(AudioCue.CRATE_DROP)
                        val wx = nextX + c.localX * cos(nextAngle)
                        val wy = nextY + c.localY + 0.5f
                        c.copy(
                            fallen = true,
                            worldX = wx,
                            worldY = wy,
                            worldVx = nextVx * 0.35f - 2.2f,
                            worldVy = 2.4f,
                            rotVel = -3.4f,
                            integrity = 0f
                        )
                    } else {
                        val clampedLx = nextLx.coerceIn(bedLeft, bedRight)
                        c.copy(
                            localX = clampedLx,
                            localY = nextLy,
                            vxLocal = if (clampedLx == bedLeft || clampedLx == bedRight) 0f else netVx,
                            vyLocal = nextVyL,
                            rot = (netVx * 0.055f + nextAngle * 0.08f).coerceIn(-0.18f, 0.18f),
                            integrity = nextIntegrity
                        )
                    }
                }
            }
        }

        // Brake Thermodynamics (Kinetic -> Thermal + Newton's Law of Cooling)
        var brakeTemp = prev.brakeTemp
        var overheated = prev.brakeOverheated
        if (prev.brakePressed && prev.vx > 0.8f) {
            brakeTemp += (0.20f / brakeCoolMul) * dt
        } else {
            brakeTemp -= (0.055f + abs(nextVx) * 0.0024f) * brakeCoolMul * dt
        }
        if (prev.retarderOn && prev.vx > 3.5f) brakeTemp -= 0.032f * dt
        brakeTemp = brakeTemp.coerceIn(0.06f, 1f)
        if (brakeTemp >= 0.96f && !overheated) {
            overheated = true
            if (!overheatedWarned) {
                overheatedWarned = true
                radioMsg = "Chacha Raghu: \"Brakes glowing hot! Use RETARDER or LOW gear downhill.\""
                radioTimer = 3.8f
            }
        } else if (brakeTemp < 0.6f) {
            overheated = false; overheatedWarned = false
        }

        // Engine Coolant Chemistry & Thermodynamics (balanced so smooth cruising sits ~75–94°C; lugging uphill in heatwaves boils!)
        val heatIn = (if (prev.throttlePressed) (1.35f + (if (isLugging) 2.25f else 0.35f) + slopeAngle.coerceAtLeast(0f) * 5.2f) else 0.25f) + (config.weather.tempDeltaC.coerceAtLeast(0f) * 0.036f)
        val radiatorCool = ((prev.coolantTempC - effectiveAmbientC) * (0.042f + abs(nextVx) * 0.0028f)) * coolingPower
        var nextCoolantC = (prev.coolantTempC + (heatIn - radiatorCool) * dt * 1.1f).coerceIn((effectiveAmbientC + 24f).coerceAtLeast(52f), boilingPointC + 4f)
        val coolantBoiling = nextCoolantC >= boilingPointC - 0.5f
        val nextCoolantHealth = if (coolantBoiling) (prev.coolantHealth - 0.012f * dt).coerceAtLeast(0.2f) else prev.coolantHealth
        val nextOilHealth = (prev.engineOilHealth - (if (prev.throttlePressed) 0.00045f else 0.0001f) * (if (coolantBoiling) 3.0f else 1.0f) * dt).coerceIn(0.20f, 1f)
        if (coolantBoiling && !coolantWarned) {
            coolantWarned = true
            radioMsg = "Chacha Raghu: \"Radiator steaming! Ease off gas or shift to LOW gear.\""
            radioTimer = 4.0f
        } else if (nextCoolantC < boilingPointC - 5f) {
            coolantWarned = false
        }
        val coolantHeatNorm = ((nextCoolantC - 60f) / (boilingPointC - 56f).coerceAtLeast(24f)).coerceIn(0f, 1f)

        // Moisture & Salt Oxidation Chemistry (Rust / Corrosion growth scaled by Biome!)
        val rustRate = (0.0005f + config.weather.rainIntensity * 0.0032f + (if (inMud) 0.008f else 0f) + (if (inFlood) 0.009f else 0f)) * config.biome.rustMultiplier * diffMul / rustShieldMul
        val nextRust = (prev.rustLevel + rustRate * dt).coerceIn(0f, 1f)
        if (nextRust > 0.6f && !rustWarned) {
            rustWarned = true
            radioMsg = "Chacha Raghu: \"Monsoon/salt rust building up — wash off at Mistry Yard!\""
            radioTimer = 3.8f
        }

        // Materials Science: Tire Tread Abrasion & Impact Wear (scales with surface roughness & cargo weight!)
        var tireWearRate = abs(nextVx) * 0.00018f * currentSurface.tireWearMul * (1f + cargoWeightRatio * 0.22f)
        if (inMud && !prev.diffLockOn && prev.throttlePressed) tireWearRate += 0.014f // wheelspin abrasion!
        if (prev.diffLockOn && !inMud && abs(nextVx) > 8f) tireWearRate += 0.005f // dry-pavement scrub
        if (inRockfall && abs(nextVx) > 4f) tireWearRate += 0.012f
        val tireWearMul = 1f + (tireLvl - 1) * 0.18f
        val nextTireHealth = (prev.tireHealth - (tireWearRate / tireWearMul) * dt).coerceIn(0.18f, 1f)
        if (nextTireHealth < 0.38f && !tireWarned) {
            tireWarned = true
            radioMsg = "Chacha Raghu: \"Tires wearing thin! Patch them at Mistry Yard.\""
            radioTimer = 3.6f
        }

        // Fuel Combustion Rate (distance-calibrated km/L mileage so 1 full tank covers ~55–62% of any 3–5.2 km route,
        // letting players comfortably reach Pump 1 at 35% and Pump 2 at 75% while running dry if skipping both!)
        val diffPenalty = if (prev.diffLockOn && !inMud) 1.10f else 1.0f
        val weightFuelMul = 1f + cargoWeightRatio * 0.18f
        val stepDx = (nextX - prev.truckX).coerceAtLeast(0f)
        val distBurn = (stepDx / config.lengthMeters.coerceAtLeast(1200f)) * 1.08f * weightFuelMul * diffPenalty
        val idleAndClimbBurn = if (prev.throttlePressed) {
            (0.00050f / combustionEff) * (if (prev.gearMode == GearMode.LOW) 1.08f else 1f) * dt
        } else {
            0.00015f * dt
        }
        val totalFuelBurn = ((distBurn / combustionEff.coerceAtLeast(0.72f)) + idleAndClimbBurn) / fuelCapMul
        val nextFuel = (prev.fuel - totalFuelBurn).coerceIn(0f, 1f)
        if (nextFuel < 0.2f && !lowFuelWarned) {
            lowFuelWarned = true
            radioMsg = "Chacha Raghu: \"Diesel low! Pull into the next Highway Diesel pump.\""
            radioTimer = 3.8f
        }

        // Biology: Driver Fatigue, Eye Strain (missing Beam/Wipers), and High-Altitude Hypoxia
        val darkStrain = if (config.weather.twilightFactor > 0.45f && !prev.headlampOn) 0.008f else 0f
        val rainStrain = if ((config.weather.rainIntensity > 0.3f || config.weather.snowIntensity > 0.3f) && !prev.wipersOn) 0.007f else 0f
        val altStrain = if (localAlt > 3000f) 0.003f else 0f
        val focusDrain = (0.0055f + darkStrain + rainStrain + altStrain) * (1f - sloganPerk.fatigueReduction) * diffMul
        val nextFocus = (prev.driverFocus - focusDrain * dt).coerceIn(0.25f, 1f)
        if (nextFocus < 0.42f && !focusWarned) {
            focusWarned = true
            radioMsg = "Chacha Raghu: \"Eyes getting heavy, Beta — grab hot chai at Sharma Ji Dhaba!\""
            radioTimer = 3.8f
        } else if (nextFocus > 0.72f) {
            focusWarned = false
        }

        // Helpful plain-English action hint pill when a gauge approaches a real threshold
        val driverHint = when {
            (inTunnel || approachingTunnel) && prev.headlightMode != HeadlightMode.HIGH_FOG -> "TUNNEL • TURN ON FOG+ BEAM"
            hullHealth < 0.35f -> "HULL CRITICAL • MISTRY YARD"
            coolantBoiling -> "COOLANT BOILING • SHIFT LOW"
            prev.brakeOverheated -> "BRAKES FADING • USE RETARDER"
            isLugging -> "ENGINE LUGGING • SHIFT DOWN"
            config.weather.rainIntensity > 0.35f && !prev.wipersOn -> "TURN ON WIPERS"
            config.weather.twilightFactor > 0.45f && prev.headlightMode == HeadlightMode.OFF -> "TURN ON FOG+ BEAM"
            nextFocus < 0.45f -> "LOW FOCUS • SIP CHAI"
            nextTireHealth < 0.40f -> "WORN TIRES • MISTRY YARD"
            nextFuel < 0.22f -> "LOW DIESEL • PUMP AHEAD"
            else -> null
        }

        // Flip / Tip-over Detection!
        var nextPhase = prev.phase
        var flippedTimer = prev.flippedTimer
        if (abs(nextAngle) > truck.flipAngleThreshold) {
            flippedTimer += dt
            if (flippedTimer > 0.75f) {
                nextPhase = RunPhase.FLIPPED
                emittedCues.add(AudioCue.BUMP_HARD)
            }
        } else {
            flippedTimer = 0f
        }

        // Escort convoy & particles
        val escortX = prev.escortX + ((nextX - 20f).coerceAtLeast(2f) - prev.escortX) * dt * 2.1f
        val wheelAngle = prev.wheelAngle + (nextVx / truck.wheelRadius) * dt
        val speedKmh = abs(nextVx) * 3.6f
        val rpm = if (prev.throttlePressed) max((speedKmh / (maxSpeed * 3.6f)), 0.45f).coerceAtMost(1f)
        else (speedKmh / (maxSpeed * 3.6f)).coerceIn(0.14f, 0.7f)

        var flash = (prev.lightningFlash - dt * 2.8f).coerceAtLeast(0f)
        if (config.weather.lightningChance > 0f) {
            nextThunderDelay -= dt
            if (nextThunderDelay <= 0f) {
                flash = 0.85f
                emittedCues.add(AudioCue.THUNDER)
                nextThunderDelay = (4.5f + rng.nextFloat() * 8f) / (0.6f + config.weather.rainIntensity)
            }
        }

        val particles = prev.particles.mapNotNull { p ->
            val nl = p.life - dt
            if (nl <= 0f) return@mapNotNull null
            val isRisingSmoke = p.kind == ParticleKind.EXHAUST || p.kind == ParticleKind.STEAM
            val candX = p.x + p.vx * dt
            val candY = p.y + p.vy * dt
            var nvx = p.vx
            var nvy = p.vy - (if (isRisingSmoke) -0.55f else 7.2f) * dt
            var finalY = candY
            var finalX = candX
            if (isRisingSmoke) {
                val insideTunnel = isInsideAnyTunnel(prev.tunnels, candX, 0.6f)
                if (insideTunnel) {
                    val ceilY = (4.85f - p.size).coerceAtLeast(3.9f)
                    if (finalY >= ceilY) {
                        finalY = ceilY
                        nvy = minOf(nvy, -0.05f)
                        nvx -= 1.35f * dt
                    }
                } else {
                    // Prevent rising smoke just outside a tunnel portal from drifting into the solid portal face
                    val blockedByPortal = finalY > 4.2f && isBlockedByTunnelPortal(prev.tunnels, p.x, candX)
                    if (blockedByPortal) {
                        finalX = p.x
                        nvx *= -0.3f
                    }
                }
            } else if (finalY < 0.08f) {
                finalY = 0.08f
                nvy = 0f
            }
            p.copy(
                x = finalX,
                y = finalY,
                vx = nvx,
                vy = nvy,
                life = nl
            )
        }.toMutableList()
        if (sparkBurstQueue.isNotEmpty()) {
            particles.addAll(sparkBurstQueue)
            if (particles.size > 72) {
                particles.subList(0, particles.size - 72).clear()
            }
        }

        particleSpawnAcc += dt
        if (particleSpawnAcc >= 0.05f && particles.size < 40) {
            particleSpawnAcc = 0f
            val localTruckBaseY = (nextY - roadElevation(nextX)).coerceAtLeast(0.8f)
            val truckInTunnel = isInsideAnyTunnel(prev.tunnels, nextX, 0.6f)
            if (prev.throttlePressed || rpm > 0.35f) {
                // Spawn directly at the actual chrome exhaust stack tip behind the cab
                val stackLocalX = truck.bedStartOffset + truck.bedLength + (if (truck.maxCrates >= 9) 0.0f else 0.02f)
                val stackLocalY = 0.18f + truck.bedWallHeight + 1.08f
                val cosA = cos(nextAngle)
                val sinA = sin(nextAngle)
                val spawnX = nextX + stackLocalX * cosA - stackLocalY * sinA
                val rawSpawnY = localTruckBaseY + stackLocalX * sinA + stackLocalY * cosA
                val size = 0.28f + sootIntensity * 0.18f
                val spawnY = if (truckInTunnel) rawSpawnY.coerceAtMost(4.80f - size) else rawSpawnY
                particles.add(
                    SplashParticle(
                        spawnX,
                        spawnY.coerceAtLeast(1.8f),
                        nextVx * 0.14f - 1.9f,
                        (if (truckInTunnel) 0.85f else 1.45f) + sootIntensity * 0.55f,
                        0.72f + sootIntensity * 0.22f,
                        0.92f,
                        size,
                        ParticleKind.EXHAUST
                    )
                )
            }
            if (coolantBoiling || nextCoolantC > boilingPointC - 4f) {
                // White radiator steam curling out from under the hood!
                val rawSteamY = localTruckBaseY + 0.92f
                particles.add(
                    SplashParticle(
                        nextX + truck.bedStartOffset + truck.bedLength + truck.cabLength * 0.86f,
                        if (truckInTunnel) rawSteamY.coerceAtMost(4.5f) else rawSteamY,
                        nextVx * 0.22f - 1.0f,
                        if (truckInTunnel) 1.15f else 1.95f,
                        0.68f,
                        0.72f,
                        0.26f,
                        ParticleKind.STEAM
                    )
                )
            }
            if (brakeTemp > 0.72f && prev.brakePressed && abs(nextVx) > 2f) {
                particles.add(
                    SplashParticle(
                        nextX + truck.axleOffsets.first(),
                        0.45f,
                        -nextVx * 0.2f - 1.4f,
                        1.1f,
                        0.35f,
                        0.35f,
                        0.12f,
                        ParticleKind.SPARK
                    )
                )
            }
            if (abs(nextVx) > 2.2f && !airborne) {
                val kind = when {
                    inFlood || currentSurface == RoadSurfaceType.FLOODED_CAUSEWAY -> ParticleKind.WATER
                    inMud -> ParticleKind.MUD
                    currentSurface == RoadSurfaceType.KACHA_DIRT -> if (liveRain > 0.28f) ParticleKind.MUD else ParticleKind.DUST
                    config.weather.rainIntensity > 0.35f -> ParticleKind.WATER
                    else -> ParticleKind.DUST
                }
                particles.add(SplashParticle(nextX + truck.axleOffsets.first(), 0.25f, -nextVx * 0.3f - rng.nextFloat() * 2f, 2.1f, 0.52f, 0.52f, 0.24f, kind))
            }
        }

        val nextFogBeamSec = prev.fogBeamTimeSec + if (prev.headlightMode == HeadlightMode.HIGH_FOG) dt else 0f
        val nextPeakCoolant = max(prev.peakCoolantTempC, nextCoolantC)
        var nextBrakeAudioCd = (prev.brakeAudioCooldown - dt).coerceAtLeast(0f)

        // Authentic multi-layer braking audio:
        // 1) Pneumatic squeal while actively clamping drum brakes at speed
        if (prev.brakePressed && abs(nextVx) > 3.6f && !airborne && nextBrakeAudioCd <= 0f) {
            emittedCues.add(AudioCue.BRAKE_SQUEAL)
            nextBrakeAudioCd = 0.42f + (1f - brakeTemp.coerceIn(0f, 1f)) * 0.28f
        }
        // 2) Full stop air-brake dump hiss
        if (prev.brakePressed && prev.vx > 0.8f && nextVx <= 0.2f) {
            emittedCues.add(AudioCue.BRAKE_HISS)
        }
        // 3) Crisp pneumatic relay-valve exhaust hiss whenever releasing brake pedal at speed!
        if (prev.wasBrakePressed && !prev.brakePressed && abs(prev.vx) > 1.1f) {
            emittedCues.add(AudioCue.BRAKE_RELEASE_HISS)
            nextBrakeAudioCd = 0.28f
        }

        val prog = nextX / config.lengthMeters.coerceAtLeast(1f)
        var lastMilestone = prev.lastMilestonePct
        val nextMilestone = when {
            prog >= 0.90f && lastMilestone < 90 -> 90
            prog >= 0.70f && lastMilestone < 70 -> 70
            prog >= 0.45f && lastMilestone < 45 -> 45
            prog >= 0.20f && lastMilestone < 20 -> 20
            else -> 0
        }
        if (nextMilestone > 0) {
            lastMilestone = nextMilestone
            radioMsg = StoryLoreCatalog.radioLineForMilestone(config, nextMilestone)
            radioTimer = 5.2f
            if (config.isHaunted && nextMilestone == 45) {
                emittedCues.add(AudioCue.RADIO_STATIC)
            }
        }

        // Dynamic Weather Shift Radio Notification
        var activeWeatherShiftLabel: String? = null
        if (liveWeatherLabel != lastReportedWxLabel && prev.elapsedTime > 4f) {
            lastReportedWxLabel = liveWeatherLabel
            if (liveWeatherLabel != config.weather.shortLabel) {
                activeWeatherShiftLabel = liveWeatherLabel
                emittedCues.add(AudioCue.WEATHER_SHIFT)
            }
        } else if (lastReportedWxLabel.isEmpty()) {
            lastReportedWxLabel = liveWeatherLabel
        }

        // Full Atmospheric Haunted Horror Loop (ghosts, eerie cues, headlamp flicker calmed by FOG+)
        var nextHauntedFlicker = 0f
        var nextEyeIntensity = 0f
        var nextFocusAdj = nextFocus
        var nextGhosts = prev.ghosts
        if (config.isHaunted && !config.isTutorialRun) {
            nextEyeIntensity = (0.45f + sin(prev.elapsedTime * 1.4f + config.seed) * 0.30f).coerceIn(0.18f, 0.95f)
            nextFlickerCd -= dt
            if (nextFlickerCd <= 0f) {
                flickerRemaining = 0.65f + rng.nextFloat() * 0.7f
                nextFlickerCd = 15f + rng.nextFloat() * 11f
            }
            if (flickerRemaining > 0f) {
                flickerRemaining = (flickerRemaining - dt).coerceAtLeast(0f)
                // Keeping FOG+ high-beam lit calms the eerie flicker dramatically!
                val rawFlick = (0.45f + sin(prev.elapsedTime * 29f) * 0.45f).coerceIn(0f, 1f)
                nextHauntedFlicker = if (prev.headlightMode == HeadlightMode.HIGH_FOG) rawFlick * 0.18f else rawFlick
            }
            nextGhostCueCd -= dt
            if (nextGhostCueCd <= 0f) {
                val cuePick = rng.nextInt(3)
                emittedCues.add(
                    when (cuePick) {
                        0 -> AudioCue.HAUNTED_BELL
                        1 -> AudioCue.GHOST_WHISPER
                        else -> AudioCue.RADIO_STATIC
                    }
                )
                nextGhostCueCd = 14f + rng.nextFloat() * 12f
            }
            nextGhosts = prev.ghosts.map { g ->
                var curG = g
                if (!g.cleared && !g.triggered && nextX in (g.x - 4.5f)..(g.x + 4.5f)) {
                    curG = g.copy(triggered = true)
                    val shockAmt = if (prev.headlightMode == HeadlightMode.HIGH_FOG) 0.05f else 0.12f
                    nextFocusAdj = (nextFocusAdj - shockAmt).coerceIn(0.20f, 1f)
                    screenShake = max(screenShake, 0.24f)
                    emittedCues.add(AudioCue.GHOST_WHISPER)
                    radioMsg = "COLD CHILL • A pale silhouette brushed past your cab! Sound HORN next time."
                    radioTimer = 3.2f
                }
                curG
            }
        }

        val nextElapsed = prev.elapsedTime + dt
        var deliveryResult: DeliveryResult? = null
        var failReason: String? = null
        val intact = updatedCrates.count { !it.fallen }
        val intactPct = if (updatedCrates.isEmpty()) 100 else ((intact * 100f) / updatedCrates.size).toInt()
        val hullPct = (hullHealth * 100f).toInt()
        val fuelPct = (nextFuel * 100f).toInt()

        if (nextX >= config.lengthMeters) {
            nextPhase = RunPhase.DELIVERED
            emittedCues.add(AudioCue.DELIVERY)
            val ratio = intact.toFloat() / updatedCrates.size.coerceAtLeast(1)
            val baseFare = config.basePayout
            val cratesBonus = (baseFare * 0.42f * ratio * config.cargo.payoutMultiplier.coerceAtMost(1.55f)).toInt()
            val weatherBonus = (baseFare * ((config.weather.payoutMultiplier - 1f) * 0.65f)).toInt()
            val courtesyBonus = prev.courtesyClearedCount * 140
            val hauntedBonus = prev.ghostsClearedCount * 220
            val sloganBonus = (baseFare * sloganPerk.payoutBonus).toInt()
            val fleetBonus = (baseFare * ((truck.payoutBonusMultiplier - 1f) * 0.45f)).toInt() + sloganBonus

            val (missionOk, missionSummary) = when (config.missionType) {
                MissionType.STANDARD_HAUL -> (intactPct >= config.missionMinPct) to "Cargo ${intactPct}% / ${config.missionMinPct}%"
                MissionType.CONVOY_HONK -> (prev.courtesyClearedCount >= config.missionTargetInt) to "Horn cleared ${prev.courtesyClearedCount}/${config.missionTargetInt}"
                MissionType.HEAT_COOLANT_RUN -> (nextPeakCoolant <= config.missionTargetInt.toFloat() + 0.5f) to "Peak coolant ${nextPeakCoolant.toInt()}°C (<= ${config.missionTargetInt}°C)"
                MissionType.TIMED_RELIEF, MissionType.SPEED_SPRINT -> (config.missionTimeLimitSec <= 0f || nextElapsed <= config.missionTimeLimitSec) to "${nextElapsed.toInt()}s / ${config.missionTimeLimitSec.toInt()}s"
                MissionType.PRECISION_FRAGILE -> (intactPct >= config.missionMinPct) to "Fragile intact ${intactPct}% / ${config.missionMinPct}%"
                MissionType.FUEL_ECONOMY -> (fuelPct >= config.missionMinPct) to "Diesel left ${fuelPct}% / ${config.missionMinPct}%"
                MissionType.FOG_LIGHT_ESCORT -> (nextFogBeamSec >= config.missionTargetInt.toFloat() && crashCount <= 1) to "FOG+ ${nextFogBeamSec.toInt()}s/${config.missionTargetInt}s • $crashCount hit"
                MissionType.ZERO_DAMAGE_HULL -> (hullPct >= config.missionMinPct) to "Hull ${hullPct}% / ${config.missionMinPct}%"
                MissionType.GRAND_FINALE -> (intactPct >= config.missionMinPct && hullPct >= 50 && !driverDeceased) to "Meds ${intactPct}% • Hull ${hullPct}%"
            }
            val missionBonus = if (missionOk) (baseFare * 0.24f).toInt().coerceAtLeast(250) else 0
            val rivalBonus = if (missionOk && crashCount == 0) (baseFare * 0.12f).toInt().coerceAtLeast(150) else 0

            // Realistic post-run wear & cargo insurance bills itemized on the Delivery Ledger
            val wearDmgPct = ((1f - hullHealth) + (1f - nextTireHealth) + (1f - nextOilHealth) * 0.6f + nextRust * 0.5f).coerceAtLeast(0f)
            val wearDeduction = (wearDmgPct * (260f + truck.massFactor * 160f)).toInt().coerceIn(0, (baseFare * 0.40f).toInt())
            val insuranceDeduction = ((1f - ratio) * baseFare * 0.28f).toInt().coerceAtLeast(0)
            val grossTotal = baseFare + cratesBonus + weatherBonus + courtesyBonus + hauntedBonus + fleetBonus + missionBonus + rivalBonus
            // Diesel, chai, tolls & roadside repairs were already deducted live; ledger shows full net profit & credits payout minus post-run bills!
            val payoutEarned = (grossTotal - tollFineTotal - wearDeduction - insuranceDeduction).coerceAtLeast(120)
            val netProfit = payoutEarned - prev.dieselPaidTotal - prev.chaiPaidTotal - prev.tollPaidTotal - prev.repairPaidTotal
            val stars = when {
                missionOk && ratio >= 0.80f && driverHealth > 0.45f && tollFineTotal == 0 -> 3
                missionOk || ratio >= 0.5f -> 2
                else -> 1
            }
            deliveryResult = DeliveryResult(
                baseFare = baseFare,
                cratesBonus = cratesBonus,
                weatherBonus = weatherBonus,
                courtesyBonus = courtesyBonus,
                fleetBonus = fleetBonus,
                tollPaid = prev.tollPaidTotal,
                totalEarned = payoutEarned,
                stars = stars,
                cratesDelivered = intact,
                totalCrates = updatedCrates.size,
                herdsOrTrafficCleared = prev.courtesyClearedCount,
                timeSeconds = nextElapsed,
                missionBonus = missionBonus,
                missionPassed = missionOk,
                missionSummary = missionSummary,
                storyClosing = config.storyClosing,
                tollFines = tollFineTotal,
                dieselPaid = prev.dieselPaidTotal,
                chaiPaid = prev.chaiPaidTotal,
                repairPaid = prev.repairPaidTotal,
                wearDeduction = wearDeduction,
                insuranceDeduction = insuranceDeduction,
                hauntedBonus = hauntedBonus,
                rivalBonus = rivalBonus,
                netProfit = netProfit
            )
        } else if (config.isTutorialRun) {
            // Keep practice runs forgiving so new drivers can learn every real control smoothly
            if (hullHealth < 0.70f) hullHealth = 0.70f
            if (driverHealth < 0.75f) driverHealth = 0.75f
            driverDeceased = false
        } else if (config.missionTimeLimitSec > 0f && nextElapsed > config.missionTimeLimitSec) {
            nextPhase = RunPhase.FAILED
            failReason = "Deadline missed! (${config.missionTimeLimitSec.toInt()}s expired before reaching destination.)"
        } else if (driverDeceased || driverHealth <= 0f) {
            nextPhase = RunPhase.FAILED
            driverDeceased = true
            failReason = "Driver fatally injured in severe crash! Visit garage & drive safely."
        } else if (hullHealth <= 0f) {
            nextPhase = RunPhase.FAILED
            failReason = "Truck hull severely wrecked from collisions! Repair & retry."
        } else if (nextFuel <= 0f && abs(nextVx) < 0.25f) {
            nextPhase = RunPhase.FAILED
            failReason = "Ran out of diesel before reaching the Mandi."
        } else if (intact == 0 && updatedCrates.isNotEmpty()) {
            nextPhase = RunPhase.FAILED
            failReason = "All cargo crates fell off the truck bed!"
        }

        val nextHornWave = if (prev.hornWave > 0f) {
            val w = prev.hornWave + dt * 1.6f
            if (w >= 1f) 0f else w
        } else 0f

        return prev.copy(
            phase = nextPhase,
            truckX = nextX,
            truckY = nextY,
            vx = nextVx,
            vy = nextVy,
            angle = nextAngle,
            angVel = nextAngVel,
            airborne = airborne,
            flippedTimer = flippedTimer,
            wheelCompression = newComp,
            wheelOnGround = newGround,
            leafDeflections = newLeaf,
            leftLeafDeflections = newLeftLeaf,
            rightLeafDeflections = newRightLeaf,
            shackleAngles = newShackle,
            shockExtensions = newShock,
            bodyRollRad = nextBodyRoll,
            bodyRollVel = nextRollVel,
            torsionBarStress = torsionBarStress,
            lateralG = lateralG,
            antiSquatDiveRad = nextSquatDive,
            wheelAngle = wheelAngle,
            speedKmh = speedKmh,
            garlandSwing = prev.garlandSwing + (((-nextVx * 0.018f) + sin(prev.elapsedTime * 5.8f) * 0.07f) - prev.garlandSwing) * dt * 4f,
            rpm = rpm,
            brakeTemp = brakeTemp,
            brakeOverheated = overheated,
            coolantTempC = nextCoolantC,
            coolantHeat = coolantHeatNorm,
            coolantBoiling = coolantBoiling,
            coolantHealth = nextCoolantHealth,
            engineOilHealth = nextOilHealth,
            tireHealth = nextTireHealth,
            hullHealth = hullHealth,
            driverHealth = driverHealth,
            driverDeceased = driverDeceased,
            rustLevel = nextRust,
            sootIntensity = sootIntensity,
            combustionEff = combustionEff,
            altitudeMeters = localAlt,
            airDensityKgM3 = airDensity,
            windSpeedMs = windGust,
            aeroDragN = abs(aeroDragForce * 1000f),
            fuel = nextFuel,
            driverFocus = nextFocusAdj,
            strapIntegrity = strapIntegrity,
            crates = updatedCrates,
            hornWave = nextHornWave,
            hornCooldown = (prev.hornCooldown - dt).coerceAtLeast(0f),
            escortX = escortX,
            escortHornFlash = (prev.escortHornFlash - dt * 1.4f).coerceAtLeast(0f),
            hazards = updatedHazards,
            pitStops = updatedStops,
            traffic = updatedTraffic,
            particles = particles,
            activePitStop = activePit,
            elapsedTime = prev.elapsedTime + dt,
            lightningFlash = flash,
            rainClock = prev.rainClock + dt,
            activeHazardLabel = activeHazardLabel,
            driverHint = driverHint,
            radioMessage = radioMsg,
            radioTimer = radioTimer,
            pendingRupeeDelta = rupeeDelta,
            failReason = failReason,
            deliveryResult = deliveryResult,
            lastImpactFlash = impactFlash,
            truckLaneX = nextLaneX,
            steerVel = nextSteerVel,
            steerVisualAngle = nextSteerVisual,
            onShoulder = onShoulder,
            roadCurve = effectiveCurve,
            worldHeadingYaw = nextHeadingYaw,
            screenShake = screenShake,
            crashCooldown = crashCooldown,
            crashCount = crashCount,
            inHairpin = inHairpin,
            hairpinIntensity = hpBlend,
            inTunnel = inTunnel,
            approachingTunnel = approachingTunnel,
            tunnelDarkness = nextTunnelDark,
            fogBeamTimeSec = nextFogBeamSec,
            peakCoolantTempC = nextPeakCoolant,
            brakeAudioCooldown = nextBrakeAudioCd,
            wasBrakePressed = prev.brakePressed,
            liveRain = liveRain,
            liveSnow = liveSnow,
            liveFog = liveFog,
            liveTwilight = liveTwilight,
            liveWindGustMs = liveWindGustMs,
            liveHail = liveHail,
            liveDust = liveDust,
            liveWeatherLabel = liveWeatherLabel,
            currentSurface = surfaceAt(nextX, prev.roadSurfaces),
            totalLoadTonnes = totalLoadTonnes,
            cargoWeightRatio = cargoWeightRatio,
            rearAxleLoadShare = rearAxleLoadShare,
            cargoTireSquish = cargoTireSquish,
            tollFineTotal = tollFineTotal,
            tollBlockedAlert = tollBlockedAlert,
            ghosts = nextGhosts,
            hauntedFlicker = nextHauntedFlicker,
            hauntedEyeIntensity = nextEyeIntensity,
            lastMilestonePct = lastMilestone,
            activeWeatherShiftLabel = activeWeatherShiftLabel
        )
    }

    private fun timerNote(@Suppress("UNUSED_PARAMETER") s: String?) {}
}
