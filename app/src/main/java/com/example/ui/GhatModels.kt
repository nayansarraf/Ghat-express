package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.view.Choreographer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GhatSynthAudio
import com.example.data.ProgressManager
import com.example.data.RouteCheckpoint
import com.example.data.local.ArtCreationEntity
import com.example.data.local.ChapterProgressEntity
import com.example.data.local.GhatDatabase
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckConditionEntity
import com.example.data.repository.GhatRepository
import com.example.data.repository.PosterEditParams
import com.example.data.repository.PosterStudioEngine
import com.example.ui.screens.RouteLoadRequest
import com.example.game.AudioCue
import com.example.game.BiomeStyle
import com.example.game.CameraMode
import com.example.game.CargoType
import com.example.game.ChapterDefinition
import com.example.game.DriveConfig
import com.example.game.DriveState
import com.example.game.GameCatalog
import com.example.game.GearMode
import com.example.game.GhatPhysicsEngine
import com.example.game.HeadlightMode
import com.example.game.RunPhase
import com.example.game.WeatherPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

sealed interface GhatScreen {
    data object CinematicIntro : GhatScreen
    data object IntroHub : GhatScreen
    data object PrologueStory : GhatScreen
    data object StorySelect : GhatScreen
    data object FreeDriveSetup : GhatScreen
    data object RouteLoading : GhatScreen
    data object Driving : GhatScreen
    data object Garage : GhatScreen
    data object ArtStudio : GhatScreen
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GhatDatabase.getInstance(application)
    val repository = GhatRepository(db.ghatDao())
    val progressManager = ProgressManager(application)
    val audio = GhatSynthAudio()

    private val _screen = MutableStateFlow<GhatScreen>(
        if (progressManager.introSeen) GhatScreen.IntroHub else GhatScreen.CinematicIntro
    )
    val screen: StateFlow<GhatScreen> = _screen.asStateFlow()

    val profile: StateFlow<PlayerProfileEntity> = repository.profile.stateIn(
        viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity(
            introSeen = progressManager.introSeen,
            prologueSeen = progressManager.prologueSeen,
            tutorialCompleted = progressManager.tutorialCompleted
        )
    )

    val chapters: StateFlow<List<ChapterProgressEntity>> = repository.chapters.stateIn(
        viewModelScope, SharingStarted.Eagerly,
        GameCatalog.chapters.map { ChapterProgressEntity(it.id, it.id <= progressManager.highestUnlockedChapterId) }
    )

    val allUpgrades: StateFlow<Map<String, Int>> = repository.allUpgrades.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    val truckConditions: StateFlow<Map<String, TruckConditionEntity>> = repository.conditions.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    private val _savedCheckpoint = MutableStateFlow<RouteCheckpoint?>(progressManager.loadCheckpoint())
    val savedCheckpoint: StateFlow<RouteCheckpoint?> = _savedCheckpoint.asStateFlow()

    private val _loadingRequest = MutableStateFlow<RouteLoadRequest?>(null)
    val loadingRequest: StateFlow<RouteLoadRequest?> = _loadingRequest.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0f)
    val loadingProgress: StateFlow<Float> = _loadingProgress.asStateFlow()

    private val _loadingStatus = MutableStateFlow("Preparing highway...")
    val loadingStatus: StateFlow<String> = _loadingStatus.asStateFlow()

    private var physicsEngine: GhatPhysicsEngine? = null
    private var loopJob: Job? = null
    private var loadingJob: Job? = null
    private var deliveryRecorded = false
    private var pendingChapterAfterPrologue: ChapterDefinition? = null
    private var pendingChapterIsOriginPrologue: Boolean = false
    private var lastCheckpointSaveNs: Long = 0L

    private val _activeStoryPages = MutableStateFlow(GameCatalog.prologuePages)
    val activeStoryPages: StateFlow<List<com.example.game.ProloguePage>> = _activeStoryPages.asStateFlow()

    private val _activeStoryCta = MutableStateFlow("BEGIN JOURNEY")
    val activeStoryCta: StateFlow<String> = _activeStoryCta.asStateFlow()

    private val _activeStoryBadge = MutableStateFlow<String?>(null)
    val activeStoryBadge: StateFlow<String?> = _activeStoryBadge.asStateFlow()

    private val _driveState = MutableStateFlow<DriveState?>(null)
    val driveState: StateFlow<DriveState?> = _driveState.asStateFlow()

    // Throttled (~12 Hz + instant discrete events) HUD snapshot so gauges/text don't recompose 60x/sec
    private val _hudState = MutableStateFlow<DriveState?>(null)
    val hudState: StateFlow<DriveState?> = _hudState.asStateFlow()

    private val _activeEngine = MutableStateFlow<GhatPhysicsEngine?>(null)
    val activeEngine: StateFlow<GhatPhysicsEngine?> = _activeEngine.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.ensureSeeded()
                    // Heal Room if ProgressManager recorded a higher unlocked chapter or seen flag before process exit
                    if (progressManager.highestUnlockedChapterId > 1) {
                        repository.ensureChaptersUnlockedUpTo(progressManager.highestUnlockedChapterId)
                    }
                    if (progressManager.introSeen) repository.markIntroSeen()
                    if (progressManager.prologueSeen) repository.markPrologueSeen()
                    if (progressManager.tutorialCompleted) repository.markTutorialCompleted()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Loaded with safe local defaults."
            }
            launch {
                try {
                    repository.chapters.collect { list ->
                        val maxId = GameCatalog.chapters.size
                        val roomHighest = list.filter { it.unlocked && it.chapterId in 1..maxId }
                            .maxOfOrNull { it.chapterId } ?: 1
                        val p = profile.value
                        progressManager.syncFromRoom(
                            roomHighestUnlocked = roomHighest,
                            roomIntroSeen = p.introSeen,
                            roomPrologueSeen = p.prologueSeen,
                            roomTutorialDone = p.tutorialCompleted
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
            try {
                repository.profile.collect { p ->
                    audio.configure(p.soundEnabled, p.sfxVolume, p.ambientVolume)
                    val maxId = GameCatalog.chapters.size
                    val roomHighest = chapters.value.filter { it.unlocked && it.chapterId in 1..maxId }
                        .maxOfOrNull { it.chapterId } ?: 1
                    progressManager.syncFromRoom(
                        roomHighestUnlocked = roomHighest,
                        roomIntroSeen = p.introSeen,
                        roomPrologueSeen = p.prologueSeen,
                        roomTutorialDone = p.tutorialCompleted
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        try {
            audio.startAmbientLoop()
        } catch (_: Throwable) {
        }
    }

    fun upgradesForTruck(truckId: String): Map<String, Int> =
        GameCatalog.upgrades.associate { up ->
            up.key to (allUpgrades.value["$truckId:${up.key}"] ?: 1)
        }

    fun conditionForTruck(truckId: String): TruckConditionEntity =
        truckConditions.value[truckId] ?: TruckConditionEntity(truckId)

    fun enterHubFromIntro() {
        audio.playCourtesyChime()
        progressManager.introSeen = true
        viewModelScope.launch {
            try {
                repository.markIntroSeen()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        _screen.value = GhatScreen.IntroHub
    }

    fun playIntroChime() {
        audio.playCourtesyChime()
    }

    fun playPageTurn() {
        audio.playPageTurn()
    }

    fun startPlayableTutorial() {
        if (profile.value.tutorialCompleted || progressManager.tutorialCompleted) return
        val p = profile.value
        val truck = GameCatalog.getTruck(p.selectedTruckId)
        val cfg = DriveConfig(
            chapterId = null,
            title = "Practice Ghat • Voice Driving School",
            region = "AMBER TRAINING PASS",
            lengthMeters = 1400f,
            basePayout = 1000,
            truck = truck,
            biome = BiomeStyle.SANDSTONE,
            weather = WeatherPreset.DENSE_MIST,
            cargo = CargoType.BRASS_SPICES,
            seed = 777,
            mudCount = 1,
            floodCount = 1,
            herdCount = 2,
            rockfallCount = 1,
            trafficCount = 0,
            hasTollNaka = true,
            bridgeStartFraction = 0.62f,
            bridgeEndFraction = 0.70f,
            coDriverIntro = "Master every truck control, gauges, fuel, coolant, rust repairs, toll plaza rules, air horn & haunted pass tips!",
            upgrades = upgradesForTruck(truck.id),
            paintId = p.selectedPaintId,
            slogan = p.selectedSlogan,
            garlandEnabled = p.garlandEnabled,
            lotusTrimEnabled = p.lotusTrimEnabled,
            escortConvoyEnabled = false,
            difficultyPreset = "CASUAL",
            autoAssistSystems = true,
            storyClosing = "Permit stamped! You mastered every system — your real highway journey begins now.",
            terrainProfile = com.example.game.TerrainProfile.STEEP_MOUNTAIN,
            isHaunted = false,
            isTutorialRun = true
        )
        launchDriveWithLoading(
            cfg,
            RouteLoadRequest(
                title = "Voice Driving School",
                subtitle = "AMBER PRACTICE PASS • 1400m",
                biome = BiomeStyle.SANDSTONE,
                weather = WeatherPreset.DENSE_MIST,
                cargo = CargoType.BRASS_SPICES,
                altitudeLabel = "1,200m"
            )
        )
    }

    fun finishPrologueAndStartStory() {
        val targetChapter = pendingChapterAfterPrologue ?: GameCatalog.getChapter(1)
        if (pendingChapterIsOriginPrologue) {
            pendingChapterIsOriginPrologue = false
            progressManager.prologueSeen = true
            viewModelScope.launch {
                try {
                    repository.markPrologueSeen()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
                openChapterBriefing(targetChapter)
            }
        } else {
            pendingChapterAfterPrologue = null
            startChapter(targetChapter, bypassPrologue = true)
        }
    }

    private fun openChapterBriefing(chapter: ChapterDefinition) {
        pendingChapterAfterPrologue = chapter
        pendingChapterIsOriginPrologue = false
        _activeStoryPages.value = GameCatalog.chapterStoryPages(chapter)
        _activeStoryCta.value = "ROLL OUT • CH ${chapter.id}"
        _activeStoryBadge.value = "CH ${chapter.id.toString().padStart(2, '0')} • ${chapter.region.uppercase()}"
        audio.playPageTurn()
        _screen.value = GhatScreen.PrologueStory
    }

    fun navigateTo(destination: GhatScreen) {
        if (destination != GhatScreen.Driving) {
            persistCurrentConditionIfAny()
            stopDrivingLoop()
            audio.setDrivingTelemetry(false, 0.15f, 0f)
        }
        if (destination != GhatScreen.RouteLoading) {
            loadingJob?.cancel()
            loadingJob = null
        }
        _screen.value = destination
    }

    private fun saveCheckpointNow(synchronous: Boolean = false) {
        val st = _driveState.value ?: return
        val chId = st.config.chapterId ?: return
        if (st.phase != RunPhase.RUNNING && st.phase != RunPhase.PAUSED) return
        if (st.truckX < 25f || st.truckX >= st.config.lengthMeters - 25f) return
        val cp = RouteCheckpoint(
            chapterId = chId,
            title = st.config.title,
            truckId = st.config.truck.id,
            truckX = st.truckX,
            truckY = st.truckY,
            lengthMeters = st.config.lengthMeters,
            fuel = st.fuel,
            coolantTempC = st.coolantTempC,
            coolantHealth = st.coolantHealth,
            hullHealth = st.hullHealth,
            tireHealth = st.tireHealth,
            engineOilHealth = st.engineOilHealth,
            rustLevel = st.rustLevel,
            driverHealth = st.driverHealth,
            driverFocus = st.driverFocus,
            elapsedSec = st.elapsedTime,
            tollPaidTotal = st.tollPaidTotal,
            fuelPaidTotal = st.dieselPaidTotal,
            dhabaPaidTotal = st.chaiPaidTotal,
            repairPaidTotal = st.repairPaidTotal,
            savedAtMs = System.currentTimeMillis()
        )
        progressManager.saveCheckpoint(cp, synchronous = synchronous)
        _savedCheckpoint.value = cp
    }

    private fun persistCurrentConditionIfAny(synchronousCheckpoint: Boolean = false) {
        val st = _driveState.value ?: return
        saveCheckpointNow(synchronous = synchronousCheckpoint)
        val tid = st.config.truck.id
        viewModelScope.launch {
            try {
                repository.saveTruckCondition(tid, st.tireHealth, st.rustLevel, st.coolantHealth, st.hullHealth, st.engineOilHealth)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun persistProgressOnBackground() {
        persistCurrentConditionIfAny(synchronousCheckpoint = true)
    }

    fun toggleSettings(show: Boolean) { _showSettings.value = show }
    fun dismissToast() { _toastMessage.value = null }

    fun toggleMute() {
        viewModelScope.launch {
            val p = profile.value
            repository.updateAudio(!p.soundEnabled, p.sfxVolume, p.ambientVolume)
        }
    }

    fun updateAudioSettings(enabled: Boolean, sfx: Float, ambient: Float) {
        viewModelScope.launch { repository.updateAudio(enabled, sfx, ambient) }
    }

    fun updateGameSettings(
        driverName: String,
        difficultyPreset: String,
        trafficDensity: String,
        metricUnits: Boolean,
        autoAssistSystems: Boolean,
        showScienceHud: Boolean,
        highParticles: Boolean,
        hapticsEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateGameSettings(
                driverName = driverName,
                difficultyPreset = difficultyPreset,
                trafficDensity = trafficDensity,
                metricUnits = metricUnits,
                autoAssistSystems = autoAssistSystems,
                showScienceHud = showScienceHud,
                highParticles = highParticles,
                hapticsEnabled = hapticsEnabled
            )
        }
    }

    fun resolveNextStoryChapterId(): Int {
        val maxId = GameCatalog.chapters.size
        val roomHighest = chapters.value
            .filter { it.unlocked && it.chapterId in 1..maxId }
            .maxOfOrNull { it.chapterId } ?: 1
        val highest = maxOf(roomHighest, progressManager.highestUnlockedChapterId).coerceIn(1, maxId)
        val last = progressManager.lastPlayedChapterId.coerceIn(1, maxId)
        return if (last in 1..highest) last else highest
    }

    fun continueStory() {
        val next = resolveNextStoryChapterId()
        startChapter(GameCatalog.getChapter(next))
    }

    fun discardSavedCheckpoint() {
        progressManager.clearCheckpoint()
        _savedCheckpoint.value = null
    }

    fun resumeSavedRun() {
        val cp = progressManager.loadCheckpoint() ?: run {
            _savedCheckpoint.value = null
            continueStory()
            return
        }
        val chId = cp.chapterId ?: run {
            discardSavedCheckpoint()
            continueStory()
            return
        }
        val maxId = GameCatalog.chapters.size
        val chapter = GameCatalog.getChapter(chId.coerceIn(1, maxId))
        val p = profile.value
        val truck = GameCatalog.getTruck(cp.truckId)
        val cfg = DriveConfig(
            chapterId = chapter.id,
            title = chapter.title,
            region = chapter.region,
            lengthMeters = chapter.lengthMeters,
            basePayout = chapter.basePayout,
            truck = truck,
            biome = chapter.biome,
            weather = chapter.weather,
            cargo = chapter.cargo,
            seed = chapter.seed,
            mudCount = chapter.mudCount,
            floodCount = chapter.floodCount,
            herdCount = chapter.herdCount,
            rockfallCount = chapter.rockfallCount,
            trafficCount = scaleTrafficCount(chapter.trafficCount, p.trafficDensity),
            hasTollNaka = chapter.hasTollNaka,
            bridgeStartFraction = chapter.bridgeStartFraction,
            bridgeEndFraction = chapter.bridgeEndFraction,
            coDriverIntro = chapter.coDriverNote,
            upgrades = upgradesForTruck(truck.id),
            paintId = p.selectedPaintId,
            slogan = p.selectedSlogan,
            garlandEnabled = p.garlandEnabled,
            lotusTrimEnabled = p.lotusTrimEnabled,
            escortConvoyEnabled = p.escortConvoyEnabled,
            initialTireHealth = cp.tireHealth,
            initialRustLevel = cp.rustLevel,
            initialCoolantHealth = cp.coolantHealth,
            initialHullHealth = cp.hullHealth,
            initialEngineOilHealth = cp.engineOilHealth,
            difficultyPreset = p.difficultyPreset,
            autoAssistSystems = p.autoAssistSystems,
            missionType = chapter.missionType,
            missionObjectiveLabel = chapter.missionObjectiveLabel,
            missionTimeLimitSec = chapter.missionTimeLimitSec,
            missionTargetInt = chapter.missionTargetInt,
            missionMinPct = chapter.missionMinPct,
            storyClosing = chapter.storyClosing,
            terrainProfile = chapter.terrainProfile,
            isHaunted = chapter.isHaunted
        )
        progressManager.lastPlayedChapterId = chapter.id
        stopDrivingLoop()
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            try {
                val (eng, restored) = withContext(Dispatchers.Default) {
                    val e = GhatPhysicsEngine(cfg)
                    val base = e.initialState()
                    val rx = cp.truckX.coerceIn(25f, cfg.lengthMeters - 40f)
                    val ry = e.roadElevation(rx) + truck.wheelRadius + 0.62f
                    val st = base.copy(
                        truckX = rx,
                        truckY = ry,
                        fuel = cp.fuel.coerceIn(0.08f, 1f),
                        coolantTempC = cp.coolantTempC.coerceIn(60f, 118f),
                        coolantHealth = cp.coolantHealth.coerceIn(0.18f, 1f),
                        hullHealth = cp.hullHealth.coerceIn(0.15f, 1f),
                        tireHealth = cp.tireHealth.coerceIn(0.12f, 1f),
                        engineOilHealth = cp.engineOilHealth.coerceIn(0.20f, 1f),
                        rustLevel = cp.rustLevel.coerceIn(0f, 1f),
                        driverHealth = cp.driverHealth.coerceIn(0.15f, 1f),
                        driverFocus = cp.driverFocus.coerceIn(0.20f, 1f),
                        elapsedTime = cp.elapsedSec.coerceAtLeast(0f),
                        tollPaidTotal = cp.tollPaidTotal.coerceAtLeast(0),
                        dieselPaidTotal = cp.fuelPaidTotal.coerceAtLeast(0),
                        chaiPaidTotal = cp.dhabaPaidTotal.coerceAtLeast(0),
                        repairPaidTotal = cp.repairPaidTotal.coerceAtLeast(0),
                        currentSurface = e.surfaceAt(rx, base.roadSurfaces),
                        pitStops = base.pitStops.map { ps -> if (ps.x < rx - 8f) ps.copy(used = true) else ps },
                        radioMessage = "Resumed Ch ${chapter.id} at ${rx.toInt()}m!",
                        radioTimer = 4.5f
                    )
                    e to st
                }
                deliveryRecorded = false
                lastCheckpointSaveNs = 0L
                physicsEngine = eng
                _activeEngine.value = eng
                _driveState.value = restored
                _hudState.value = restored
                _screen.value = GhatScreen.Driving
                audio.setDrivingTelemetry(true, 0.2f, cfg.weather.rainIntensity)
                startDrivingLoop()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not resume checkpoint. Starting fresh."
                discardSavedCheckpoint()
                startChapter(chapter)
            }
        }
    }

    private fun scaleTrafficCount(base: Int, density: String): Int = when (density) {
        "LOW" -> (base * 0.5f).toInt().coerceAtLeast(1)
        "HEAVY" -> (base * 1.7f).toInt().coerceAtLeast(base + 2)
        else -> base
    }

    fun startChapter(chapter: ChapterDefinition, bypassPrologue: Boolean = false) {
        val p = profile.value
        progressManager.lastPlayedChapterId = chapter.id
        if (!bypassPrologue) {
            if (!p.prologueSeen && !progressManager.prologueSeen) {
                pendingChapterAfterPrologue = chapter
                pendingChapterIsOriginPrologue = true
                _activeStoryPages.value = GameCatalog.prologuePages
                _activeStoryCta.value = "OPEN CH ${chapter.id} BRIEFING"
                _activeStoryBadge.value = "ORIGIN ARCHIVE • BHARAT PARIVAHAN"
                audio.playPageTurn()
                _screen.value = GhatScreen.PrologueStory
                return
            }
            openChapterBriefing(chapter)
            return
        }
        val truck = GameCatalog.getTruck(p.selectedTruckId)
        val cond = conditionForTruck(truck.id)
        val cfg = DriveConfig(
            chapterId = chapter.id,
            title = chapter.title,
            region = chapter.region,
            lengthMeters = chapter.lengthMeters,
            basePayout = chapter.basePayout,
            truck = truck,
            biome = chapter.biome,
            weather = chapter.weather,
            cargo = chapter.cargo,
            seed = chapter.seed,
            mudCount = chapter.mudCount,
            floodCount = chapter.floodCount,
            herdCount = chapter.herdCount,
            rockfallCount = chapter.rockfallCount,
            trafficCount = scaleTrafficCount(chapter.trafficCount, p.trafficDensity),
            hasTollNaka = chapter.hasTollNaka,
            bridgeStartFraction = chapter.bridgeStartFraction,
            bridgeEndFraction = chapter.bridgeEndFraction,
            coDriverIntro = chapter.coDriverNote,
            upgrades = upgradesForTruck(truck.id),
            paintId = p.selectedPaintId,
            slogan = p.selectedSlogan,
            garlandEnabled = p.garlandEnabled,
            lotusTrimEnabled = p.lotusTrimEnabled,
            escortConvoyEnabled = p.escortConvoyEnabled,
            initialTireHealth = cond.tireHealth,
            initialRustLevel = cond.rustLevel,
            initialCoolantHealth = cond.coolantHealth,
            initialHullHealth = cond.hullHealth,
            initialEngineOilHealth = cond.engineOilHealth,
            difficultyPreset = p.difficultyPreset,
            autoAssistSystems = p.autoAssistSystems,
            missionType = chapter.missionType,
            missionObjectiveLabel = chapter.missionObjectiveLabel,
            missionTimeLimitSec = chapter.missionTimeLimitSec,
            missionTargetInt = chapter.missionTargetInt,
            missionMinPct = chapter.missionMinPct,
            storyClosing = chapter.storyClosing,
            terrainProfile = chapter.terrainProfile,
            isHaunted = chapter.isHaunted
        )
        launchDriveWithLoading(
            cfg,
            RouteLoadRequest(
                title = chapter.title,
                subtitle = "CH ${chapter.id} • ${chapter.region}",
                biome = chapter.biome,
                weather = chapter.weather,
                cargo = chapter.cargo,
                altitudeLabel = chapter.altitudeLabel
            )
        )
    }

    fun startFreeDrive(biome: BiomeStyle, weather: WeatherPreset, cargo: CargoType) {
        val p = profile.value
        val truck = GameCatalog.getTruck(p.selectedTruckId)
        val cond = conditionForTruck(truck.id)
        val cfg = DriveConfig(
            chapterId = null,
            title = "Free Drive • ${biome.label}",
            region = biome.regionTag,
            lengthMeters = 1600f,
            basePayout = (2000 * cargo.payoutMultiplier).toInt(),
            truck = truck,
            biome = biome,
            weather = weather,
            cargo = cargo,
            seed = (System.currentTimeMillis() % 10000).toInt() + 31,
            mudCount = if (weather.rainIntensity > 0.35f) 3 else 1,
            floodCount = if (weather.rainIntensity > 0.55f) 2 else 1,
            herdCount = 2,
            rockfallCount = 2,
            trafficCount = scaleTrafficCount(3, p.trafficDensity),
            hasTollNaka = true,
            bridgeStartFraction = 0.38f,
            bridgeEndFraction = 0.52f,
            coDriverIntro = "Open road across ${biome.regionTag} with your ${truck.name}! Watch hull, oil, coolant & crates.",
            upgrades = upgradesForTruck(truck.id),
            paintId = p.selectedPaintId,
            slogan = p.selectedSlogan,
            garlandEnabled = p.garlandEnabled,
            lotusTrimEnabled = p.lotusTrimEnabled,
            escortConvoyEnabled = p.escortConvoyEnabled,
            initialTireHealth = cond.tireHealth,
            initialRustLevel = cond.rustLevel,
            initialCoolantHealth = cond.coolantHealth,
            initialHullHealth = cond.hullHealth,
            initialEngineOilHealth = cond.engineOilHealth,
            difficultyPreset = p.difficultyPreset,
            autoAssistSystems = p.autoAssistSystems
        )
        launchDriveWithLoading(
            cfg,
            RouteLoadRequest(
                title = biome.label,
                subtitle = biome.regionTag,
                biome = biome,
                weather = weather,
                cargo = cargo,
                altitudeLabel = "${biome.baseAltitudeMeters.toInt()}m"
            )
        )
    }

    private fun launchDriveWithLoading(config: DriveConfig, req: RouteLoadRequest) {
        stopDrivingLoop()
        loadingJob?.cancel()
        _loadingRequest.value = req
        _loadingProgress.value = 0f
        _loadingStatus.value = "Checking terrain & altitude..."
        _screen.value = GhatScreen.RouteLoading

        loadingJob = viewModelScope.launch {
            try {
                val stages = listOf(
                    0.22f to "Building mountain elevation & viaduct...",
                    0.48f to "Initializing weather, wind & road grip...",
                    0.72f to "Loading crates, pit-stops & highway traffic...",
                    0.92f to "Tuning engine, coolant & brake sensors...",
                    1.00f to "Proudly Made in India — rolling out!"
                )
                var preparedEngine: GhatPhysicsEngine? = null
                var preparedState: DriveState? = null
                for ((idx, stage) in stages.withIndex()) {
                    _loadingStatus.value = stage.second
                    if (idx == 2) {
                        val built = withContext(Dispatchers.Default) {
                            val eng = GhatPhysicsEngine(config)
                            eng to eng.initialState()
                        }
                        preparedEngine = built.first
                        preparedState = built.second
                    }
                    val startP = _loadingProgress.value
                    val endP = stage.first
                    val steps = 8
                    for (s in 1..steps) {
                        _loadingProgress.value = startP + (endP - startP) * (s / steps.toFloat())
                        delay(40L)
                    }
                }
                val (eng, st) = if (preparedEngine != null && preparedState != null) {
                    preparedEngine to preparedState
                } else {
                    withContext(Dispatchers.Default) {
                        val e = GhatPhysicsEngine(config)
                        e to e.initialState()
                    }
                }
                deliveryRecorded = false
                lastCheckpointSaveNs = 0L
                if (config.chapterId != null) {
                    progressManager.clearCheckpoint()
                    _savedCheckpoint.value = null
                }
                physicsEngine = eng
                _activeEngine.value = eng
                _driveState.value = st
                _hudState.value = st
                _screen.value = GhatScreen.Driving
                audio.setDrivingTelemetry(true, 0.2f, config.weather.rainIntensity)
                audio.playAirHorn(config.truck.hasTripleHorn)
                startDrivingLoop()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not load route. Returning to Hub."
                _screen.value = GhatScreen.IntroHub
            }
        }
    }

    private fun launchDrive(config: DriveConfig) {
        stopDrivingLoop()
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            try {
                val (engine, initial) = withContext(Dispatchers.Default) {
                    val eng = GhatPhysicsEngine(config)
                    eng to eng.initialState()
                }
                deliveryRecorded = false
                physicsEngine = engine
                _activeEngine.value = engine
                _driveState.value = initial
                _hudState.value = initial
                _screen.value = GhatScreen.Driving
                audio.setDrivingTelemetry(true, 0.2f, config.weather.rainIntensity)
                startDrivingLoop()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not restart route. Returning to Hub."
                _screen.value = GhatScreen.IntroHub
            }
        }
    }

    fun restartCurrentRun() {
        val cur = _driveState.value?.config ?: return
        progressManager.clearCheckpoint()
        _savedCheckpoint.value = null
        val p = profile.value
        val truck = GameCatalog.getTruck(p.selectedTruckId)
        val cond = conditionForTruck(truck.id)
        launchDrive(
            cur.copy(
                truck = truck,
                upgrades = upgradesForTruck(truck.id),
                paintId = p.selectedPaintId,
                slogan = p.selectedSlogan,
                garlandEnabled = p.garlandEnabled,
                lotusTrimEnabled = p.lotusTrimEnabled,
                escortConvoyEnabled = p.escortConvoyEnabled,
                initialTireHealth = cond.tireHealth,
                initialRustLevel = cond.rustLevel,
                initialCoolantHealth = cond.coolantHealth,
                initialHullHealth = cond.hullHealth,
                initialEngineOilHealth = cond.engineOilHealth,
                difficultyPreset = p.difficultyPreset,
                autoAssistSystems = p.autoAssistSystems
            )
        )
    }

    private suspend fun awaitNextFrameNanos(): Long = suspendCancellableCoroutine { cont ->
        val choreographer = Choreographer.getInstance()
        val callback = Choreographer.FrameCallback { frameTimeNanos ->
            if (cont.isActive) cont.resume(frameTimeNanos)
        }
        choreographer.postFrameCallback(callback)
        cont.invokeOnCancellation { choreographer.removeFrameCallback(callback) }
    }

    private fun startDrivingLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = 0L
            var lastHudNs = 0L
            while (isActive) {
                val frameNs = awaitNextFrameNanos()
                if (lastNs == 0L) {
                    lastNs = frameNs
                    lastHudNs = frameNs
                    continue
                }
                val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.045f)
                lastNs = frameNs

                val engine = physicsEngine ?: continue
                val current = _driveState.value ?: continue
                if (current.phase != RunPhase.RUNNING) {
                    audio.setDrivingTelemetry(
                        driving = false,
                        rpm = 0.14f,
                        rainIntensity = current.liveRain * 0.4f,
                        windMs = current.liveWindGustMs * 0.5f,
                        hailIntensity = current.liveHail * 0.3f,
                        dustIntensity = current.liveDust * 0.3f
                    )
                    continue
                }

                val nextRaw = try {
                    engine.step(current, dt)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    _toastMessage.value = "Route paused for safety. Returning to Hub."
                    audio.setDrivingTelemetry(false, 0.14f, 0f)
                    _screen.value = GhatScreen.IntroHub
                    break
                }
                val next = if (nextRaw.pendingRupeeDelta != 0) {
                    val delta = nextRaw.pendingRupeeDelta
                    viewModelScope.launch {
                        try {
                            repository.spendRupees(-delta)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                    nextRaw.copy(pendingRupeeDelta = 0)
                } else {
                    nextRaw
                }
                _driveState.value = next

                val hudUrgent = next.phase != current.phase ||
                    next.activePitStop?.id != current.activePitStop?.id ||
                    next.tollBlockedAlert != current.tollBlockedAlert ||
                    next.activeHazardLabel != current.activeHazardLabel ||
                    next.radioMessage != current.radioMessage
                if (hudUrgent || (frameNs - lastHudNs) >= 32_000_000L) {
                    lastHudNs = frameNs
                    _hudState.value = next
                }

                // Periodically persist mid-route checkpoint every ~5s so forced exits don't lose progress
                if (next.config.chapterId != null && (frameNs - lastCheckpointSaveNs) >= 5_000_000_000L) {
                    lastCheckpointSaveNs = frameNs
                    saveCheckpointNow(synchronous = false)
                }

                val isLuggingNow = next.throttlePressed && engine.roadSlope(next.truckX) > 0.07f && next.gearMode.ordinal >= 2
                audio.setDrivingTelemetry(
                    driving = true,
                    rpm = next.rpm,
                    rainIntensity = next.liveRain,
                    speedKmh = next.speedKmh,
                    throttle = next.throttlePressed,
                    lugging = isLuggingNow,
                    braking = next.brakePressed,
                    windMs = next.liveWindGustMs,
                    hailIntensity = next.liveHail,
                    dustIntensity = next.liveDust,
                    loadRatio = next.cargoWeightRatio,
                    surface = next.currentSurface.audioKind,
                    haunted = next.config.isHaunted
                )
                drainAudioCues(engine)

                if (next.phase == RunPhase.DELIVERED && !deliveryRecorded) {
                    deliveryRecorded = true
                    val truckId = next.config.truck.id
                    val tireH = next.tireHealth
                    val rustL = next.rustLevel
                    val coolH = next.coolantHealth
                    val hullH = next.hullHealth
                    val oilH = next.engineOilHealth
                    val isTut = next.config.isTutorialRun
                    val chId = next.config.chapterId
                    val dist = next.config.lengthMeters
                    val cratesPct = next.cratesPct
                    val res = next.deliveryResult
                    if (isTut) {
                        progressManager.tutorialCompleted = true
                        _toastMessage.value = "Tutorial complete! +₹500 Rookie Permit Bonus earned."
                    }
                    if (chId != null) {
                        progressManager.markChapterCompleted(chId, GameCatalog.chapters.size)
                        _savedCheckpoint.value = null
                    }
                    viewModelScope.launch {
                        try {
                            repository.saveTruckCondition(truckId, tireH, rustL, coolH, hullH, oilH)
                            if (isTut) repository.markTutorialCompleted()
                            res?.let { r ->
                                repository.recordDelivery(
                                    chapterId = chId,
                                    distanceMeters = dist,
                                    earnedRupees = r.totalEarned,
                                    stars = r.stars,
                                    cratesDelivered = r.cratesDelivered,
                                    cratesPct = cratesPct
                                )
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
                if (next.phase == RunPhase.FAILED && !deliveryRecorded) {
                    deliveryRecorded = true
                    progressManager.clearCheckpoint()
                    _savedCheckpoint.value = null
                    val truckId = next.config.truck.id
                    val tireH = next.tireHealth
                    val rustL = next.rustLevel
                    val coolH = next.coolantHealth
                    val hullH = next.hullHealth
                    val oilH = next.engineOilHealth
                    viewModelScope.launch {
                        try {
                            repository.saveTruckCondition(truckId, tireH, rustL, coolH, hullH, oilH)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        }
    }

    private fun drainAudioCues(engine: GhatPhysicsEngine) {
        engine.consumeAudioCues().forEach { cue ->
            when (cue) {
                AudioCue.HORN -> audio.playAirHorn(false)
                AudioCue.HORN_TRIPLE -> audio.playAirHorn(true)
                AudioCue.BRAKE_HISS -> audio.playAirBrakeHiss(heavy = true)
                AudioCue.BRAKE_SQUEAL -> audio.playBrakeSqueal(0.72f)
                AudioCue.BRAKE_RELEASE_HISS -> audio.playAirBrakeHiss(heavy = false)
                AudioCue.THUNDER -> audio.playThunder()
                AudioCue.COURTESY_CHIME, AudioCue.SERVICE_CHIME -> audio.playCourtesyChime()
                AudioCue.BUMP_LIGHT -> audio.playBumpThud(0.45f)
                AudioCue.BUMP_HARD, AudioCue.CRATE_DROP -> audio.playBumpThud(0.95f)
                AudioCue.CRASH_LIGHT -> audio.playCrashImpact(0.55f)
                AudioCue.CRASH_HEAVY -> audio.playCrashImpact(1.0f)
                AudioCue.DELIVERY -> audio.playDeliveryFanfare()
                AudioCue.HAUNTED_BELL -> audio.playHauntedBell()
                AudioCue.GHOST_WHISPER -> audio.playGhostWhisper()
                AudioCue.RADIO_STATIC -> audio.playRadioStatic()
                AudioCue.WEATHER_SHIFT -> audio.playWeatherShiftChime()
            }
        }
    }

    private fun stopDrivingLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    private inline fun updateDriveAndHud(transform: (DriveState) -> DriveState) {
        var updated: DriveState? = null
        _driveState.update { st ->
            val next = st?.let(transform)
            updated = next
            next
        }
        updated?.let { _hudState.value = it }
    }

    fun setThrottle(pressed: Boolean) { updateDriveAndHud { it.copy(throttlePressed = pressed) } }
    fun setBrake(pressed: Boolean) { updateDriveAndHud { it.copy(brakePressed = pressed) } }
    fun setSteerLeft(pressed: Boolean) { updateDriveAndHud { it.copy(steerLeftPressed = pressed) } }
    fun setSteerRight(pressed: Boolean) { updateDriveAndHud { it.copy(steerRightPressed = pressed) } }

    fun selectGear(gear: GearMode) {
        updateDriveAndHud { it.copy(gearMode = gear) }
        audio.playUpgradeClank()
    }

    fun toggleCameraMode() {
        updateDriveAndHud { st ->
            val next = if (st.cameraMode == CameraMode.CHASE_25D) CameraMode.SIDE_25D else CameraMode.CHASE_25D
            st.copy(cameraMode = next, steerLeftPressed = false, steerRightPressed = false)
        }
        audio.playCourtesyChime()
    }

    fun cycleGear() {
        updateDriveAndHud { st ->
            val vals = GearMode.entries
            val next = vals[(vals.indexOf(st.gearMode) + 1) % vals.size]
            st.copy(gearMode = next)
        }
        audio.playUpgradeClank()
    }

    fun toggleDiffLock() { updateDriveAndHud { it.copy(diffLockOn = !it.diffLockOn) } }
    fun toggleHeadlamp() {
        updateDriveAndHud { st ->
            val nextMode = when (st.headlightMode) {
                HeadlightMode.OFF -> HeadlightMode.LOW
                HeadlightMode.LOW -> HeadlightMode.HIGH_FOG
                HeadlightMode.HIGH_FOG -> HeadlightMode.OFF
            }
            st.copy(headlightMode = nextMode, headlampOn = nextMode != HeadlightMode.OFF)
        }
        audio.playUpgradeClank()
    }
    fun toggleWipers() { updateDriveAndHud { it.copy(wipersOn = !it.wipersOn) } }
    fun toggleRetarder() { updateDriveAndHud { it.copy(retarderOn = !it.retarderOn) } }

    fun soundHorn() {
        val eng = physicsEngine ?: return
        val cur = _driveState.value ?: return
        val updated = eng.triggerHorn(cur)
        _driveState.value = updated
        _hudState.value = updated
        drainAudioCues(eng)
    }

    fun useActivePitStop() {
        val eng = physicsEngine ?: return
        val cur = _driveState.value ?: return
        val updated = eng.activatePitStop(cur)
        val delta = updated.pendingRupeeDelta
        val clean = updated.copy(pendingRupeeDelta = 0)
        _driveState.value = clean
        _hudState.value = clean
        if (delta != 0) {
            viewModelScope.launch {
                try {
                    repository.spendRupees(-delta)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
        drainAudioCues(eng)
    }

    fun towUpright() {
        val eng = physicsEngine ?: return
        val cur = _driveState.value ?: return
        val updated = eng.towUpright(cur)
        val delta = updated.pendingRupeeDelta
        val clean = updated.copy(pendingRupeeDelta = 0)
        _driveState.value = clean
        _hudState.value = clean
        if (delta != 0) {
            viewModelScope.launch {
                try {
                    repository.spendRupees(-delta)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
        audio.playUpgradeClank()
    }

    fun togglePause() {
        var nowPaused = false
        updateDriveAndHud { st ->
            when (st.phase) {
                RunPhase.RUNNING -> {
                    nowPaused = true
                    st.copy(phase = RunPhase.PAUSED, throttlePressed = false, brakePressed = false)
                }
                RunPhase.PAUSED -> st.copy(phase = RunPhase.RUNNING)
                else -> st
            }
        }
        if (nowPaused) {
            persistCurrentConditionIfAny(synchronousCheckpoint = true)
        }
    }

    fun selectOrUnlockTruck(truckId: String) {
        viewModelScope.launch {
            try {
                val unlocked = profile.value.unlockedTrucksCsv.split(",").filter { it.isNotBlank() }
                if (truckId in unlocked) {
                    repository.selectTruck(truckId)
                    _toastMessage.value = "${GameCatalog.getTruck(truckId).name} rolled into the bay!"
                } else {
                    val ok = repository.unlockTruck(truckId)
                    if (ok) {
                        audio.playDeliveryFanfare()
                        _toastMessage.value = "Unlocked ${GameCatalog.getTruck(truckId).name}!"
                    } else {
                        _toastMessage.value = "Earn more ₹ on Ghat runs to unlock this truck."
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not update truck selection."
            }
        }
    }

    fun buyUpgrade(upgradeKey: String) {
        viewModelScope.launch {
            try {
                val ok = repository.purchaseUpgrade(profile.value.selectedTruckId, upgradeKey)
                if (ok) {
                    audio.playUpgradeClank()
                    _toastMessage.value = "Upgrade fitted on ${GameCatalog.getTruck(profile.value.selectedTruckId).name}!"
                } else {
                    _toastMessage.value = "Not enough ₹ or max tier reached."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not fit upgrade."
            }
        }
    }

    fun serviceTruck(action: String, cost: Int) {
        viewModelScope.launch {
            try {
                val tid = profile.value.selectedTruckId
                val quote = com.example.game.ServicePricing.calculate(
                    GameCatalog.getTruck(tid),
                    conditionForTruck(tid)
                )
                val actualCost = quote.costForAction(action)
                if (actualCost <= 0) {
                    _toastMessage.value = "Already fresh — no service needed."
                    return@launch
                }
                val ok = repository.serviceTruck(tid, action, actualCost)
                if (ok) {
                    audio.playCourtesyChime()
                    _toastMessage.value = when (action) {
                        "hull" -> "Dents pulled, bumper straightened & hull painted (₹$actualCost)!"
                        "oil" -> "Fresh diesel oil & injectors cleaned (₹$actualCost)!"
                        "wash" -> "Rust blasted & protective coat applied (₹$actualCost)!"
                        "tires" -> "Fresh high-grip rubber fitted (₹$actualCost)!"
                        "coolant" -> "Radiator flushed with fresh coolant (₹$actualCost)!"
                        else -> if (quote.wornCount == 1) {
                            "Workshop fixed ${quote.wornParts.first().label} (₹$actualCost)!"
                        } else {
                            "Workshop serviced ${quote.wornCount} worn parts (₹$actualCost)!"
                        }
                    }
                } else {
                    _toastMessage.value = "Need ₹$actualCost for this workshop service."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not complete maintenance service."
            }
        }
    }

    private fun safeUpdateCosmetics(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun selectPaint(paintId: String) = safeUpdateCosmetics { repository.updateCosmetics(paintId = paintId) }
    fun selectSlogan(slogan: String) = safeUpdateCosmetics { repository.updateCosmetics(slogan = slogan) }
    fun toggleGarland() = safeUpdateCosmetics { repository.updateCosmetics(garlandEnabled = !profile.value.garlandEnabled) }
    fun toggleLotusTrim() = safeUpdateCosmetics { repository.updateCosmetics(lotusTrimEnabled = !profile.value.lotusTrimEnabled) }
    fun toggleEscortConvoy() = safeUpdateCosmetics { repository.updateCosmetics(escortConvoyEnabled = !profile.value.escortConvoyEnabled) }
    fun garageHonk() { audio.playAirHorn(GameCatalog.getTruck(profile.value.selectedTruckId).hasTripleHorn) }

    fun resetProgress() {
        viewModelScope.launch {
            try {
                progressManager.resetAll()
                _savedCheckpoint.value = null
                repository.resetGameProgress()
                _toastMessage.value = "Progress reset cleanly."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _toastMessage.value = "Could not reset progress."
            }
        }
    }

    fun pauseAudio() = audio.pause()
    fun resumeAudio() = audio.resume()

    override fun onCleared() {
        super.onCleared()
        stopDrivingLoop()
        audio.release()
    }
}

class ArtStudioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GhatDatabase.getInstance(application)
    private val ghatRepo = GhatRepository(db.ghatDao())
    val engine = PosterStudioEngine(application)

    val gallery: StateFlow<List<ArtCreationEntity>> = ghatRepo.artCreations.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _params = MutableStateFlow(PosterEditParams())
    val params: StateFlow<PosterEditParams> = _params.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _reelItem = MutableStateFlow<ArtCreationEntity?>(null)
    val reelItem: StateFlow<ArtCreationEntity?> = _reelItem.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var previewJob: Job? = null

    init {
        refreshPreview()
    }

    fun updateParams(transform: (PosterEditParams) -> PosterEditParams) {
        _params.update(transform)
        refreshPreview()
    }

    fun importPhoto(uri: Uri) {
        viewModelScope.launch {
            try {
                val bmp = engine.importPhoto(uri)
                if (bmp != null) {
                    _params.update { it.copy(sourceBitmap = bmp) }
                    refreshPreview()
                    _notice.value = "Photo loaded! Pick a Truck-Art filter & save."
                } else {
                    _notice.value = "Could not open selected photo."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notice.value = e.localizedMessage ?: "Failed to import photo."
            }
        }
    }

    fun savePoster() {
        viewModelScope.launch {
            _saving.value = true
            try {
                val p = _params.value
                val res = engine.renderAndSave(p)
                ghatRepo.saveArtCreation(
                    ArtCreationEntity(
                        title = res.title,
                        filterPreset = p.filter.label,
                        sloganOverlay = p.sloganText,
                        aspectRatio = p.aspectRatio,
                        imageSize = p.imageSize,
                        filePath = res.filePath
                    )
                )
                _notice.value = "Saved ${p.aspectRatio} • ${p.imageSize} poster to gallery!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notice.value = e.localizedMessage ?: "Save failed."
            } finally {
                _saving.value = false
            }
        }
    }

    fun dismissNotice() { _notice.value = null }
    fun pinAsGarageBackdrop(c: ArtCreationEntity) {
        viewModelScope.launch {
            try {
                ghatRepo.pinGarageBackdrop(c)
                _notice.value = "Pinned as Garage backdrop!"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _notice.value = "Could not pin backdrop."
            }
        }
    }

    fun pinAsHubBackdrop(c: ArtCreationEntity) {
        viewModelScope.launch {
            try {
                ghatRepo.pinHubBackdrop(c)
                _notice.value = "Pinned as Intro Hub backdrop!"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _notice.value = "Could not pin backdrop."
            }
        }
    }

    fun deleteCreation(c: ArtCreationEntity) {
        viewModelScope.launch {
            try {
                ghatRepo.deleteArtCreation(c)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _notice.value = "Could not delete poster."
            }
        }
    }

    fun openCinemaReel(c: ArtCreationEntity) { _reelItem.value = c }
    fun closeCinemaReel() { _reelItem.value = null }

    private fun refreshPreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            try {
                _previewBitmap.value = engine.renderPreview(_params.value, maxLongEdge = 680)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _notice.value = "Preview unavailable for this image."
            }
        }
    }
}
