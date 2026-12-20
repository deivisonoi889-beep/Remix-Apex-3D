package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.SoundEngine
import com.example.data.GameScreen
import com.example.engine3d.ApexRenderer
import com.example.engine3d.ApexTextureView
import com.example.engine3d.GeoJsonTrackLoader
import com.example.engine3d.RaceEngine
import com.example.ui.GameViewModel
import com.example.ui.screens.CareerOverlay
import com.example.ui.screens.FreeRoamHudOverlay
import com.example.ui.screens.GarageOverlay
import com.example.ui.screens.GlobalLeaderboardOverlay
import com.example.ui.screens.MainMenuOverlay
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.RaceHudOverlay
import com.example.ui.screens.ResultOverlay
import com.example.ui.screens.StoryOverlay
import com.example.ui.screens.TrackSelectOverlay
import com.example.ui.theme.Apex3DTheme
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class EngineBootstrap(
    val renderer: ApexRenderer,
    val surface: ApexTextureView
)

class MainActivity : ComponentActivity(), SensorEventListener {
    private var glView: ApexTextureView? = null
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var activeViewModel: GameViewModel? = null
    private var previewSoundEngine: SoundEngine? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            Apex3DTheme {
                var bootstrap by remember { mutableStateOf<EngineBootstrap?>(null) }

                // Offload initial 3D TrackWorld creation off the UI thread so the first frame commits immediately
                LaunchedEffect(Unit) {
                    val ready = withContext(Dispatchers.Default) {
                        GeoJsonTrackLoader.preloadAll(applicationContext.assets)
                        val pSound = SoundEngine().apply { enabled = false }
                        val pEngine = RaceEngine(soundEngine = pSound, onRaceFinished = {})
                        val ren = ApexRenderer(
                            initialEngine = pEngine,
                            assets = applicationContext.assets,
                            onHudUpdate = {}
                        )
                        pSound to ren
                    }
                    previewSoundEngine = ready.first
                    val surface = ApexTextureView(this@MainActivity, ready.second)
                    glView = surface
                    bootstrap = EngineBootstrap(
                        renderer = ready.second,
                        surface = surface
                    )
                }

                val env = bootstrap
                if (env == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MidnightBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "APEX 3D",
                                color = TextPrimary,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 3.sp
                            )
                            CircularProgressIndicator(
                                color = NitroCyan,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                    return@Apex3DTheme
                }

                val vm: GameViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            GameViewModel(application)
                        }
                    }
                )
                SideEffect {
                    activeViewModel = vm
                }
                LaunchedEffect(vm, env) {
                    env.renderer.bindEngine(vm.raceEngine) { snapshot ->
                        vm.onHudSnapshot(snapshot)
                    }
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        vm.soundEngine.start()
                    }
                }

                val screen by vm.screen.collectAsStateWithLifecycle()
                val progress by vm.progress.collectAsStateWithLifecycle()
                val hud by vm.hud.collectAsStateWithLifecycle()
                val minimapTrack by vm.minimapTrack.collectAsStateWithLifecycle()
                val raceResult by vm.raceResult.collectAsStateWithLifecycle()
                val previewCarId by vm.garagePreviewCarId.collectAsStateWithLifecycle()
                val isPaused by vm.isPaused.collectAsStateWithLifecycle()
                val insufficientCoins by vm.insufficientCoinsFlag.collectAsStateWithLifecycle()
                val leaderboardTrackId by vm.leaderboardTrackId.collectAsStateWithLifecycle()
                val leaderboardEntries by vm.leaderboardEntries.collectAsStateWithLifecycle()
                val leaderboardLoading by vm.leaderboardLoading.collectAsStateWithLifecycle()
                val leaderboardError by vm.leaderboardError.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Continuous full-bleed 3D OpenGL ES world behind Game screens
                    AndroidView(
                        factory = { env.surface },
                        modifier = Modifier.fillMaxSize()
                    )

                    when (screen) {
                        GameScreen.MENU, GameScreen.ONLINE_LOBBY -> {
                            MainMenuOverlay(
                                progress = progress,
                                onCareerClick = vm::openCareer,
                                onStoryClick = vm::openStory,
                                onFreeRoamClick = vm::openFreeRoam,
                                onPlayClick = vm::startRace,
                                onGarageClick = vm::openGarage,
                                onTracksClick = vm::openTracks,
                                onGlobalRankingClick = { vm.openGlobalLeaderboard() },
                                onCycleGraphics = vm::cycleGraphicsQuality,
                                onToggleSound = vm::toggleSound,
                                onToggleControls = vm::toggleControlMode
                            )
                        }
                        GameScreen.CAREER -> {
                            CareerOverlay(
                                progress = progress,
                                onStartStage = vm::startCareerStage,
                                onOpenGarage = vm::openGarage,
                                onBack = vm::openMenu
                            )
                        }
                        GameScreen.STORY -> {
                            StoryOverlay(
                                progress = progress,
                                onStartChapter = vm::startStoryChapter,
                                onOpenFreeRoam = vm::openFreeRoam,
                                onBack = vm::openMenu
                            )
                        }
                        GameScreen.TRACKS -> {
                            TrackSelectOverlay(
                                progress = progress,
                                onSelectTrack = vm::selectTrackOnly,
                                onLaunchTrack = vm::selectAndStartTrack,
                                onBack = vm::openMenu
                            )
                        }
                        GameScreen.GARAGE -> {
                            GarageOverlay(
                                progress = progress,
                                previewCarId = previewCarId,
                                insufficientCoins = insufficientCoins,
                                onDragOrbit = vm::onGarageDrag,
                                onSelectPreviewCar = vm::previewGarageCar,
                                onBuyOrEquip = vm::buyOrEquipCar,
                                onBuyUpgrade = vm::buyUpgrade,
                                onSelectPaint = vm::selectPaint,
                                onUpdateCustomization = vm::updateCustomization,
                                onBack = vm::openMenu
                            )
                        }
                        GameScreen.RACING -> {
                            RaceHudOverlay(
                                hud = hud,
                                controlMode = progress.controlMode,
                                minimapTrack = minimapTrack,
                                input = vm.raceEngine.input,
                                interiorStyleId = progress.customization.interiorStyleId,
                                onCycleCamera = vm::cycleCameraMode,
                                onPause = vm::pauseRace
                            )
                            if (isPaused) {
                                PauseOverlay(
                                    graphicsQuality = progress.graphicsQuality,
                                    onCycleGraphics = vm::cycleGraphicsQuality,
                                    onResume = vm::resumeRace,
                                    onRestart = vm::restartCurrentRace,
                                    onMenu = vm::openMenu
                                )
                            }
                        }
                        GameScreen.FREE_ROAM -> {
                            val cw = vm.raceEngine.cityWorld
                            FreeRoamHudOverlay(
                                hud = hud,
                                controlMode = progress.controlMode,
                                input = vm.raceEngine.input,
                                cityRoads = cw?.minimapRoads ?: emptyList(),
                                cityBeacons = cw?.beacons ?: emptyList(),
                                worldHalf = cw?.worldHalf ?: 280f,
                                onCycleCamera = vm::cycleFreeRoamCamera,
                                onResetCar = vm::resetFreeRoamCar,
                                onExit = vm::openMenu
                            )
                        }
                        GameScreen.RESULT -> {
                            raceResult?.let { result ->
                                ResultOverlay(
                                    result = result,
                                    onRaceAgain = vm::restartCurrentRace,
                                    onNextStage = vm::startNextCareerStage,
                                    onNextChapter = vm::startNextStoryChapter,
                                    onOpenFreeRoam = vm::openFreeRoam,
                                    onCareer = vm::openCareer,
                                    onStory = vm::openStory,
                                    onGarage = vm::openGarage,
                                    onOpenGlobalRanking = { trackId -> vm.openGlobalLeaderboard(trackId) },
                                    onMenu = vm::openMenu
                                )
                            }
                        }
                        GameScreen.GLOBAL_LEADERBOARD -> {
                            GlobalLeaderboardOverlay(
                                progress = progress,
                                selectedTrackId = leaderboardTrackId,
                                entries = leaderboardEntries,
                                isLoading = leaderboardLoading,
                                errorMessage = leaderboardError,
                                onSelectTrack = vm::selectLeaderboardTrack,
                                onSignedIn = vm::onLeaderboardSignedIn,
                                onBack = vm::closeGlobalLeaderboard
                            )
                        }
                    }
                }
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                hideSystemBars()
            }
        }
        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                activeViewModel?.soundEngine?.start()
            }
        }, 300L)
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        glView?.onPause()
        super.onPause()
        sensorManager?.unregisterListener(this)
        activeViewModel?.let { vm ->
            vm.clearInputs()
            if (vm.screen.value == GameScreen.RACING && !vm.isPaused.value) {
                vm.pauseRace()
            }
            vm.soundEngine.release()
        }
        previewSoundEngine?.release()
    }

    override fun onDestroy() {
        glView?.onPause()
        glView = null
        previewSoundEngine?.release()
        previewSoundEngine = null
        super.onDestroy()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val tilt = (event.values[1] / 4.2f).coerceIn(-1f, 1f)
        val deadzone = if (kotlin.math.abs(tilt) < 0.08f) 0f else tilt
        activeViewModel?.updateTiltSteer(deadzone)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
