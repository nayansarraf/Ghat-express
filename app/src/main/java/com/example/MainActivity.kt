package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameCatalog
import com.example.ui.ArtStudioViewModel
import com.example.ui.GameViewModel
import com.example.ui.GhatScreen
import com.example.ui.screens.ArtStudioScreen
import com.example.ui.screens.CinematicIntroScreen
import com.example.ui.screens.DrivingScreen
import com.example.ui.screens.FreeDriveSetupScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HighwayLoadingScreen
import com.example.ui.screens.IntroHubScreen
import com.example.ui.screens.PrologueStoryScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.StorySelectScreen
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.GhatExpressTheme
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.MonsoonSlateDeep
import com.example.ui.theme.ParchmentCream
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()
    private val artViewModel: ArtStudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Immersive horizontal landscape presentation (deferred post-layout to avoid racing initial SurfaceSyncGroup)
        window.decorView.post {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        }

        setContent {
            GhatExpressTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MonsoonSlateDeep) {
                    val screen by gameViewModel.screen.collectAsStateWithLifecycle()
                    val profile by gameViewModel.profile.collectAsStateWithLifecycle()
                    val chapters by gameViewModel.chapters.collectAsStateWithLifecycle()
                    val allUpgrades by gameViewModel.allUpgrades.collectAsStateWithLifecycle()
                    val truckConditions by gameViewModel.truckConditions.collectAsStateWithLifecycle()
                    val loadingRequest by gameViewModel.loadingRequest.collectAsStateWithLifecycle()
                    val loadingProgress by gameViewModel.loadingProgress.collectAsStateWithLifecycle()
                    val loadingStatus by gameViewModel.loadingStatus.collectAsStateWithLifecycle()
                    val activeEngine by gameViewModel.activeEngine.collectAsStateWithLifecycle()
                    val showSettings by gameViewModel.showSettings.collectAsStateWithLifecycle()
                    val toast by gameViewModel.toastMessage.collectAsStateWithLifecycle()

                    val currentTruckUpgrades = remember(profile.selectedTruckId, allUpgrades) {
                        gameViewModel.upgradesForTruck(profile.selectedTruckId)
                    }
                    val currentTruckCondition = remember(profile.selectedTruckId, truckConditions) {
                        gameViewModel.conditionForTruck(profile.selectedTruckId)
                    }

                    LaunchedEffect(toast) {
                        if (toast != null) {
                            delay(2400L)
                            gameViewModel.dismissToast()
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (screen) {
                            GhatScreen.CinematicIntro -> {
                                CinematicIntroScreen(
                                    onEnterHub = { gameViewModel.enterHubFromIntro() },
                                    onPlayEntryChime = { gameViewModel.playIntroChime() }
                                )
                            }

                            GhatScreen.RouteLoading -> {
                                val req = loadingRequest
                                if (req != null) {
                                    HighwayLoadingScreen(
                                        request = req,
                                        progress = loadingProgress,
                                        statusLabel = loadingStatus
                                    )
                                }
                            }

                            GhatScreen.IntroHub -> {
                                val maxId = GameCatalog.chapters.size
                                val completedCount = chapters.count { it.chapterId in 1..maxId && it.bestStars > 0 }
                                val savedCheckpoint by gameViewModel.savedCheckpoint.collectAsStateWithLifecycle()
                                val nextChapterId = remember(chapters, profile.prologueSeen, savedCheckpoint) {
                                    gameViewModel.resolveNextStoryChapterId()
                                }
                                IntroHubScreen(
                                    profile = profile,
                                    completedChapters = completedCount,
                                    onContinueStory = { gameViewModel.continueStory() },
                                    onOpenStory = { gameViewModel.navigateTo(GhatScreen.StorySelect) },
                                    onOpenFreeDrive = { gameViewModel.navigateTo(GhatScreen.FreeDriveSetup) },
                                    onOpenGarage = { gameViewModel.navigateTo(GhatScreen.Garage) },
                                    onOpenArtStudio = { gameViewModel.navigateTo(GhatScreen.ArtStudio) },
                                    onOpenTutorial = { gameViewModel.startPlayableTutorial() },
                                    onToggleMute = { gameViewModel.toggleMute() },
                                    onOpenSettings = { gameViewModel.toggleSettings(true) },
                                    nextChapterId = nextChapterId,
                                    savedCheckpoint = savedCheckpoint,
                                    onResumeCheckpoint = { gameViewModel.resumeSavedRun() }
                                )
                            }

                            GhatScreen.PrologueStory -> {
                                val storyPages by gameViewModel.activeStoryPages.collectAsStateWithLifecycle()
                                val storyCta by gameViewModel.activeStoryCta.collectAsStateWithLifecycle()
                                val storyBadge by gameViewModel.activeStoryBadge.collectAsStateWithLifecycle()
                                PrologueStoryScreen(
                                    pages = storyPages,
                                    ctaLabel = storyCta,
                                    headerBadge = storyBadge,
                                    onPageTurn = { gameViewModel.playPageTurn() },
                                    onFinish = { gameViewModel.finishPrologueAndStartStory() }
                                )
                            }

                            GhatScreen.StorySelect -> {
                                StorySelectScreen(
                                    progressList = chapters,
                                    rupees = profile.rupees,
                                    onBack = { gameViewModel.navigateTo(GhatScreen.IntroHub) },
                                    onStartChapter = { gameViewModel.startChapter(it) }
                                )
                            }

                            GhatScreen.FreeDriveSetup -> {
                                FreeDriveSetupScreen(
                                    rupees = profile.rupees,
                                    onBack = { gameViewModel.navigateTo(GhatScreen.IntroHub) },
                                    onLaunch = { biome, weather, cargo ->
                                        gameViewModel.startFreeDrive(biome, weather, cargo)
                                    }
                                )
                            }

                            GhatScreen.Driving -> {
                                val hudSt by gameViewModel.hudState.collectAsStateWithLifecycle()
                                val st = hudSt
                                val eng = activeEngine
                                if (st != null && eng != null) {
                                    DrivingScreen(
                                        state = st,
                                        engine = eng,
                                        rupees = profile.rupees,
                                        onBrakeChanged = { gameViewModel.setBrake(it) },
                                        onThrottleChanged = { gameViewModel.setThrottle(it) },
                                        onSelectGear = { gameViewModel.selectGear(it) },
                                        onToggleDiffLock = { gameViewModel.toggleDiffLock() },
                                        onToggleHeadlamp = { gameViewModel.toggleHeadlamp() },
                                        onToggleWipers = { gameViewModel.toggleWipers() },
                                        onToggleRetarder = { gameViewModel.toggleRetarder() },
                                        onHorn = { gameViewModel.soundHorn() },
                                        onUsePitStop = { gameViewModel.useActivePitStop() },
                                        onTowUpright = { gameViewModel.towUpright() },
                                        onTogglePause = { gameViewModel.togglePause() },
                                        onRestart = { gameViewModel.restartCurrentRun() },
                                        onGoGarage = { gameViewModel.navigateTo(GhatScreen.Garage) },
                                        onGoHome = { gameViewModel.navigateTo(GhatScreen.IntroHub) },
                                        onNextChapter = {
                                            val nextId = ((st.config.chapterId ?: 1) + 1)
                                                .coerceAtMost(GameCatalog.chapters.size)
                                            gameViewModel.startChapter(GameCatalog.getChapter(nextId))
                                        },
                                        metricUnits = profile.metricUnits,
                                        showScienceHud = profile.showScienceHud,
                                        highParticles = profile.highParticles,
                                        driverName = profile.driverName,
                                        liveStateFlow = gameViewModel.driveState
                                    )
                                }
                            }

                            GhatScreen.Garage -> {
                                GarageScreen(
                                    profile = profile,
                                    upgrades = currentTruckUpgrades,
                                    condition = currentTruckCondition,
                                    onBack = { gameViewModel.navigateTo(GhatScreen.IntroHub) },
                                    onSelectOrUnlockTruck = { gameViewModel.selectOrUnlockTruck(it) },
                                    onBuyUpgrade = { gameViewModel.buyUpgrade(it) },
                                    onServiceTruck = { act, cost -> gameViewModel.serviceTruck(act, cost) },
                                    onSelectPaint = { gameViewModel.selectPaint(it) },
                                    onSelectSlogan = { gameViewModel.selectSlogan(it) },
                                    onToggleGarland = { gameViewModel.toggleGarland() },
                                    onToggleLotusTrim = { gameViewModel.toggleLotusTrim() },
                                    onToggleEscort = { gameViewModel.toggleEscortConvoy() },
                                    onHonkPreview = { gameViewModel.garageHonk() }
                                )
                            }

                            GhatScreen.ArtStudio -> {
                                val posterParams by artViewModel.params.collectAsStateWithLifecycle()
                                val previewBitmap by artViewModel.previewBitmap.collectAsStateWithLifecycle()
                                val savingPoster by artViewModel.saving.collectAsStateWithLifecycle()
                                val studioNotice by artViewModel.notice.collectAsStateWithLifecycle()
                                val gallery by artViewModel.gallery.collectAsStateWithLifecycle()
                                val reelItem by artViewModel.reelItem.collectAsStateWithLifecycle()

                                LaunchedEffect(studioNotice) {
                                    if (studioNotice != null) {
                                        delay(2600L)
                                        artViewModel.dismissNotice()
                                    }
                                }

                                ArtStudioScreen(
                                    params = posterParams,
                                    previewBitmap = previewBitmap,
                                    saving = savingPoster,
                                    notice = studioNotice,
                                    bundledScenes = artViewModel.engine.bundledScenes,
                                    gallery = gallery,
                                    reelItem = reelItem,
                                    onBack = { gameViewModel.navigateTo(GhatScreen.IntroHub) },
                                    onUpdateParams = { artViewModel.updateParams(it) },
                                    onPhotoPicked = { artViewModel.importPhoto(it) },
                                    onSavePoster = { artViewModel.savePoster() },
                                    onPinGarageBackdrop = { artViewModel.pinAsGarageBackdrop(it) },
                                    onPinHubBackdrop = { artViewModel.pinAsHubBackdrop(it) },
                                    onDeleteCreation = { artViewModel.deleteCreation(it) },
                                    onOpenReel = { artViewModel.openCinemaReel(it) },
                                    onCloseReel = { artViewModel.closeCinemaReel() },
                                    onDismissNotice = { artViewModel.dismissNotice() }
                                )
                            }
                        }

                        if (showSettings) {
                            SettingsDialog(
                                profile = profile,
                                onUpdateAudio = { en, sfx, amb ->
                                    gameViewModel.updateAudioSettings(en, sfx, amb)
                                },
                                onUpdateGameSettings = { name, diff, traffic, metric, assist, science, particles, haptics ->
                                    gameViewModel.updateGameSettings(name, diff, traffic, metric, assist, science, particles, haptics)
                                },
                                onResetProgress = { gameViewModel.resetProgress() },
                                onDismiss = { gameViewModel.toggleSettings(false) }
                            )
                        }

                        AnimatedVisibility(
                            visible = toast != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(CastIronGlass, RoundedCornerShape(12.dp))
                                    .border(1.dp, GoldenMarigold, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(text = toast.orEmpty(), color = ParchmentCream)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.persistProgressOnBackground()
        gameViewModel.pauseAudio()
    }

    override fun onStop() {
        super.onStop()
        gameViewModel.persistProgressOnBackground()
    }

    override fun onResume() {
        super.onResume()
        gameViewModel.resumeAudio()
    }
}
