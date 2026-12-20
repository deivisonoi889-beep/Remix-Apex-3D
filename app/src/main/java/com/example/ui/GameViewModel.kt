package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.CarCustomization
import com.example.data.CarUpgrades
import com.example.data.ControlMode
import com.example.data.GameCatalog
import com.example.data.GameScreen
import com.example.data.GraphicsQuality
import com.example.data.HudSnapshot
import com.example.data.PlayerProgress
import com.example.data.RacePhase
import com.example.data.RaceResult
import com.example.data.StoryChapter
import com.example.data.StoryChoiceOption
import com.example.data.local.LocalGameRepository
import com.example.data.remote.GlobalLeaderboardEntry
import com.example.data.remote.GlobalLeaderboardRepository
import com.example.engine3d.MinimapPoint
import com.example.engine3d.RaceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class GameViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val repository = LocalGameRepository(application)
    private val leaderboardRepo = GlobalLeaderboardRepository(application)
    val soundEngine = SoundEngine()

    val raceEngine = RaceEngine(
        soundEngine = soundEngine,
        onRaceFinished = { rawResult ->
            handleRaceFinished(rawResult)
        }
    )

    private val _screen = MutableStateFlow(GameScreen.MENU)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    val progress: StateFlow<PlayerProgress> = repository.progress

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _minimapTrack = MutableStateFlow(raceEngine.world.minimapPoints)
    val minimapTrack: StateFlow<List<MinimapPoint>> = _minimapTrack.asStateFlow()

    private val _raceResult = MutableStateFlow<RaceResult?>(null)
    val raceResult: StateFlow<RaceResult?> = _raceResult.asStateFlow()

    private val _garagePreviewCarId = MutableStateFlow(GameCatalog.cars.first().id)
    val garagePreviewCarId: StateFlow<String> = _garagePreviewCarId.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _insufficientCoinsFlag = MutableStateFlow(false)
    val insufficientCoinsFlag: StateFlow<Boolean> = _insufficientCoinsFlag.asStateFlow()

    private val _leaderboardTrackId = MutableStateFlow(progress.value.selectedTrackId)
    val leaderboardTrackId: StateFlow<String> = _leaderboardTrackId.asStateFlow()

    private val _leaderboardEntries = MutableStateFlow<List<GlobalLeaderboardEntry>>(emptyList())
    val leaderboardEntries: StateFlow<List<GlobalLeaderboardEntry>> = _leaderboardEntries.asStateFlow()

    private val _leaderboardLoading = MutableStateFlow(false)
    val leaderboardLoading: StateFlow<Boolean> = _leaderboardLoading.asStateFlow()

    private val _leaderboardError = MutableStateFlow<String?>(null)
    val leaderboardError: StateFlow<String?> = _leaderboardError.asStateFlow()

    private var previousScreenForLeaderboard: GameScreen = GameScreen.MENU
    private var leaderboardJob: Job? = null

    init {
        viewModelScope.launch {
            repository.progress.collect { p ->
                soundEngine.enabled = p.soundEnabled
                raceEngine.input.useTilt = (p.controlMode == ControlMode.TILT)
                raceEngine.graphicsQuality = p.graphicsQuality
                val carIdToShow = if (_screen.value == GameScreen.GARAGE) _garagePreviewCarId.value else p.selectedCarId
                applyEngineConfig(p.selectedTrackId, carIdToShow, p.selectedPaintId, p.customization, p.upgrades)
            }
        }
    }

    fun onHudSnapshot(snapshot: HudSnapshot) {
        _hud.value = snapshot
    }

    private fun applyEngineConfig(
        trackId: String,
        carId: String,
        paintId: String,
        customization: CarCustomization = progress.value.customization,
        upgrades: CarUpgrades = progress.value.upgrades
    ) {
        val track = GameCatalog.trackById(trackId)
        val car = GameCatalog.carById(carId)
        val paint = GameCatalog.paintById(paintId)
        val prevTrackId = raceEngine.trackSpec.id
        raceEngine.configureSelection(track, car, paint, customization, upgrades)
        if (prevTrackId != track.id) {
            _minimapTrack.value = raceEngine.world.minimapPoints
        }
    }

    fun openMenu() {
        _isPaused.value = false
        _raceResult.value = null
        _screen.value = GameScreen.MENU
        val p = progress.value
        applyEngineConfig(p.selectedTrackId, p.selectedCarId, p.selectedPaintId, p.customization)
        raceEngine.setMode(RacePhase.MENU_ORBIT)
    }

    fun openTracks() {
        _isPaused.value = false
        _screen.value = GameScreen.TRACKS
        raceEngine.setMode(RacePhase.MENU_ORBIT)
    }

    fun openCareer() {
        _isPaused.value = false
        _raceResult.value = null
        _screen.value = GameScreen.CAREER
        raceEngine.setMode(RacePhase.MENU_ORBIT)
    }

    fun openStory() {
        _isPaused.value = false
        _raceResult.value = null
        _screen.value = GameScreen.STORY
        raceEngine.setMode(RacePhase.MENU_ORBIT)
    }

    fun openGlobalLeaderboard(trackId: String = progress.value.selectedTrackId) {
        if (_screen.value != GameScreen.GLOBAL_LEADERBOARD) {
            previousScreenForLeaderboard = _screen.value
        }
        _isPaused.value = false
        _leaderboardTrackId.value = trackId
        _screen.value = GameScreen.GLOBAL_LEADERBOARD
        raceEngine.setMode(RacePhase.MENU_ORBIT)
        startObservingLeaderboard(trackId)
    }

    fun closeGlobalLeaderboard() {
        leaderboardJob?.cancel()
        leaderboardJob = null
        val target = if (previousScreenForLeaderboard == GameScreen.RESULT && _raceResult.value != null) {
            GameScreen.RESULT
        } else {
            GameScreen.MENU
        }
        _screen.value = target
        if (target == GameScreen.MENU) {
            raceEngine.setMode(RacePhase.MENU_ORBIT)
        }
    }

    fun selectLeaderboardTrack(trackId: String) {
        _leaderboardTrackId.value = trackId
        startObservingLeaderboard(trackId)
    }

    fun onLeaderboardSignedIn() {
        val trackId = _leaderboardTrackId.value
        syncLocalRecordToGlobal(trackId)
        startObservingLeaderboard(trackId)
    }

    private fun startObservingLeaderboard(trackId: String) {
        leaderboardJob?.cancel()
        if (leaderboardRepo.currentUserId() == null) {
            _leaderboardEntries.value = emptyList()
            _leaderboardLoading.value = false
            _leaderboardError.value = null
            return
        }
        _leaderboardLoading.value = true
        _leaderboardError.value = null
        leaderboardJob = viewModelScope.launch {
            leaderboardRepo.observeTrackLeaderboard(trackId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _leaderboardLoading.value = false
                    _leaderboardError.value = "Não foi possível carregar o ranking agora."
                }
                .collect { list ->
                    _leaderboardEntries.value = list
                    _leaderboardLoading.value = false
                }
        }
    }

    private fun syncLocalRecordToGlobal(trackId: String) {
        val rec = progress.value.records[trackId] ?: return
        if (rec.bestRaceMs < 1000L || leaderboardRepo.currentUserId() == null) return
        val car = GameCatalog.carById(progress.value.selectedCarId)
        val track = GameCatalog.trackById(trackId)
        viewModelScope.launch {
            leaderboardRepo.submitRaceTime(
                trackId = trackId,
                carId = car.id,
                carName = car.name,
                totalTimeMs = rec.bestRaceMs,
                bestLapMs = if (rec.bestLapMs >= 500L) rec.bestLapMs else rec.bestRaceMs,
                laps = track.laps
            )
        }
    }

    fun openFreeRoam() {
        val p = progress.value
        if (!p.isFreeRoamUnlocked) {
            openStory()
            return
        }
        _isPaused.value = false
        _raceResult.value = null
        clearInputs()
        applyEngineConfig(p.selectedTrackId, p.selectedCarId, p.selectedPaintId, p.customization)
        _screen.value = GameScreen.FREE_ROAM
        raceEngine.startFreeRoamCity()
    }

    fun cycleCameraMode() {
        raceEngine.cycleCameraMode()
    }

    fun cycleFreeRoamCamera() {
        raceEngine.cycleCameraMode()
    }

    fun resetFreeRoamCar() {
        raceEngine.resetFreeRoamCar()
    }

    fun openGarage() {
        _isPaused.value = false
        _insufficientCoinsFlag.value = false
        _garagePreviewCarId.value = progress.value.selectedCarId
        _screen.value = GameScreen.GARAGE
        val p = progress.value
        applyEngineConfig(p.selectedTrackId, p.selectedCarId, p.selectedPaintId, p.customization)
        raceEngine.setMode(RacePhase.GARAGE_ORBIT)
    }

    fun previewGarageCar(carId: String) {
        _insufficientCoinsFlag.value = false
        _garagePreviewCarId.value = carId
        val p = progress.value
        applyEngineConfig(p.selectedTrackId, carId, p.selectedPaintId, p.customization)
    }

    fun buyOrEquipCar(carId: String) {
        val car = GameCatalog.carById(carId)
        val p = progress.value
        if (carId in p.unlockedCarIds) {
            repository.selectCar(carId)
        } else {
            val ok = repository.buyAndEquipCar(carId, car.price)
            if (!ok) {
                _insufficientCoinsFlag.value = true
            }
        }
    }

    fun selectPaint(paintId: String) {
        val p = progress.value
        val carId = if (_screen.value == GameScreen.GARAGE) _garagePreviewCarId.value else p.selectedCarId
        applyEngineConfig(p.selectedTrackId, carId, paintId, p.customization)
        repository.selectPaint(paintId)
    }

    fun updateCustomization(custom: CarCustomization) {
        raceEngine.updateCustomization(custom)
        repository.updateCustomization(custom)
    }

    fun buyUpgrade(upgradeId: String) {
        val ok = repository.buyUpgrade(upgradeId)
        if (ok) {
            _insufficientCoinsFlag.value = false
            raceEngine.updateUpgrades(progress.value.upgrades)
        } else {
            _insufficientCoinsFlag.value = true
        }
    }

    fun selectAndStartTrack(trackId: String) {
        val track = GameCatalog.trackById(trackId)
        if (track.storyOnly && !progress.value.isStoryComplete) {
            openStory()
            return
        }
        val p = progress.value
        repository.selectTrack(trackId)
        applyEngineConfig(trackId, p.selectedCarId, p.selectedPaintId, p.customization)
        startRace()
    }

    fun selectTrackOnly(trackId: String) {
        val p = progress.value
        repository.selectTrack(trackId)
        applyEngineConfig(trackId, p.selectedCarId, p.selectedPaintId, p.customization)
    }

    fun startRace() {
        val p = progress.value
        val track = GameCatalog.trackById(p.selectedTrackId)
        val safeTrackId = if (track.storyOnly && !p.isStoryComplete) "costa_solar" else track.id
        applyEngineConfig(safeTrackId, p.selectedCarId, p.selectedPaintId, p.customization)
        _isPaused.value = false
        _raceResult.value = null
        clearInputs()
        _screen.value = GameScreen.RACING
        raceEngine.startRace()
    }

    fun startCareerStage(stageId: String) {
        val stage = GameCatalog.careerStageById(stageId) ?: return
        val p = progress.value
        if (!p.isStageUnlocked(stage)) return
        repository.selectTrack(stage.trackId)
        applyEngineConfig(stage.trackId, p.selectedCarId, p.selectedPaintId, p.customization)
        _isPaused.value = false
        _raceResult.value = null
        clearInputs()
        _screen.value = GameScreen.RACING
        raceEngine.startCareerStage(stage)
    }

    fun startStoryChapter(chapter: StoryChapter, choice: StoryChoiceOption?) {
        val p = progress.value
        if (!p.isStoryChapterUnlocked(chapter)) return
        if (choice != null) {
            repository.saveStoryChoice(chapter.id, choice.id)
        }
        applyEngineConfig(chapter.trackId, p.selectedCarId, p.selectedPaintId, p.customization)
        _isPaused.value = false
        _raceResult.value = null
        clearInputs()
        _screen.value = GameScreen.RACING
        raceEngine.startStoryChapter(chapter, choice)
    }

    fun startNextStoryChapter(afterChapterId: String) {
        val next = GameCatalog.nextStoryChapter(afterChapterId)
        if (next != null) {
            startStoryChapter(next, next.choices.firstOrNull())
        } else {
            openStory()
        }
    }

    fun restartCurrentRace() {
        val activeChapter = raceEngine.activeStoryChapter
        val activeStage = raceEngine.activeCareerStage
        when {
            activeChapter != null -> startStoryChapter(activeChapter, raceEngine.activeStoryChoice)
            activeStage != null -> startCareerStage(activeStage.id)
            else -> startRace()
        }
    }

    fun startNextCareerStage(afterStageId: String) {
        val next = GameCatalog.nextCareerStage(afterStageId)
        if (next != null) {
            startCareerStage(next.id)
        } else {
            openCareer()
        }
    }

    fun pauseRace() {
        if (_screen.value != GameScreen.RACING) return
        _isPaused.value = true
        clearInputs()
        raceEngine.setMode(RacePhase.PAUSED)
    }

    fun resumeRace() {
        if (_screen.value != GameScreen.RACING) return
        _isPaused.value = false
        raceEngine.setMode(RacePhase.RACING)
    }

    fun toggleSound() {
        val next = !progress.value.soundEnabled
        soundEngine.enabled = next
        repository.setSoundEnabled(next)
    }

    fun toggleControlMode() {
        val next = if (progress.value.controlMode == ControlMode.BUTTONS) {
            ControlMode.TILT
        } else {
            ControlMode.BUTTONS
        }
        raceEngine.input.useTilt = (next == ControlMode.TILT)
        repository.setControlMode(next)
    }

    fun cycleGraphicsQuality() {
        val next = progress.value.graphicsQuality.next()
        setGraphicsQuality(next)
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        raceEngine.graphicsQuality = quality
        repository.setGraphicsQuality(quality)
    }

    fun updateTiltSteer(value: Float) {
        raceEngine.input.tiltSteer = value.coerceIn(-1f, 1f)
    }

    fun onGarageDrag(dxRad: Float, dyRad: Float) {
        raceEngine.addGarageDrag(dxRad, dyRad)
    }

    fun clearInputs() {
        raceEngine.input.steerLeft = false
        raceEngine.input.steerRight = false
        raceEngine.input.brakeDrift = false
        raceEngine.input.throttlePressed = false
        raceEngine.input.reversePressed = false
        raceEngine.input.nitroPressed = false
    }

    private fun handleRaceFinished(rawResult: RaceResult) {
        val prevBestRaceMs = progress.value.records[rawResult.trackId]?.bestRaceMs ?: 0L
        val choiceBonus = if (rawResult.storyObjectiveMet) {
            raceEngine.activeStoryChoice?.bonusCoins ?: 0
        } else 0

        val summary = repository.recordRaceCompletion(
            trackId = rawResult.trackId,
            position = rawResult.position,
            totalTimeMs = rawResult.totalTimeMs,
            bestLapMs = rawResult.bestLapMs,
            baseCoinsEarned = rawResult.coinsCollected + rawResult.positionBonus + rawResult.driftBonusCoins,
            careerStageId = rawResult.careerStageId,
            storyChapterId = rawResult.storyChapterId,
            storyObjectiveMet = rawResult.storyObjectiveMet,
            driftPoints = rawResult.driftPoints,
            storyChoiceBonusCoins = choiceBonus
        )
        _raceResult.value = rawResult.copy(
            isNewRaceRecord = summary.isNewRaceRecord,
            isNewLapRecord = summary.isNewLapRecord,
            starsEarned = summary.starsEarned,
            careerBonusCoins = summary.careerBonusCoins,
            unlockedNextStageName = summary.unlockedNextStageName,
            unlockedCarNames = summary.unlockedCarNames,
            storyRewardCoins = summary.storyRewardCoins,
            unlockedNextChapterTitle = summary.unlockedNextChapterTitle,
            storyCompletedNow = summary.storyCompletedNow,
            previousBestRaceMs = prevBestRaceMs
        )
        if (leaderboardRepo.currentUserId() != null && rawResult.totalTimeMs >= 1000L) {
            val car = GameCatalog.carById(progress.value.selectedCarId)
            val laps = raceEngine.activeLaps
            viewModelScope.launch {
                leaderboardRepo.submitRaceTime(
                    trackId = rawResult.trackId,
                    carId = car.id,
                    carName = car.name,
                    totalTimeMs = rawResult.totalTimeMs,
                    bestLapMs = if (rawResult.bestLapMs >= 500L) rawResult.bestLapMs else rawResult.totalTimeMs,
                    laps = laps
                )
            }
        }
        _screen.value = GameScreen.RESULT
    }

    override fun onCleared() {
        super.onCleared()
        leaderboardJob?.cancel()
        soundEngine.release()
    }
}

fun formatRaceTime(ms: Long): String {
    if (ms <= 0L) return "00:00.00"
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val centis = (ms % 1000L) / 10L
    return "%02d:%02d.%02d".format(mins, secs, centis)
}
